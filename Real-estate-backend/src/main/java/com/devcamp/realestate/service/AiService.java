package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.AiChatResponse;
import com.devcamp.realestate.dto.AiListingDraftRequest;
import com.devcamp.realestate.dto.AiListingDraftResponse;
import com.devcamp.realestate.dto.AiListingParseResponse;
import com.devcamp.realestate.dto.AiSearchResponse;
import com.devcamp.realestate.dto.ListingCard;
import com.devcamp.realestate.dto.ListingFilter;
import com.devcamp.realestate.dto.PageResponse;
import com.devcamp.realestate.entity.District;
import com.devcamp.realestate.entity.Project;
import com.devcamp.realestate.entity.Province;
import com.devcamp.realestate.entity.RealEstate;
import com.devcamp.realestate.repository.DistrictRepository;
import com.devcamp.realestate.repository.ProjectRepository;
import com.devcamp.realestate.repository.ProvinceRepository;
import com.devcamp.realestate.repository.RealEstateRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Điều phối các tính năng AI:
 *  - Tìm kiếm bằng ngôn ngữ tự nhiên (công khai)
 *  - Bóc tách tin rao và gợi ý tiêu đề/mô tả (đã đăng nhập)
 * Luôn kiểm chứng lại ID/giá trị với database thật để tránh AI bịa dữ liệu,
 * và tự động fallback sang VietnameseListingParser khi chưa có GEMINI_API_KEY hoặc API tạm lỗi.
 */
@Service
public class AiService {

    private static final Set<Integer> VALID_REQUESTS = Set.of(0, 2, 3, 4);
    private static final Set<Integer> VALID_TYPES = Set.of(0, 1, 2, 3, 4, 5);
    private static final Set<Integer> VALID_DIRECTIONS = Set.of(0, 1, 2, 3, 4, 5, 6, 7);
    private static final Set<Integer> VALID_FURNITURE = Set.of(0, 1, 3);
    private static final Set<String> VALID_SORTS = Set.of("newest", "price_asc", "price_desc", "acreage_desc", "view_desc");

    private final GeminiClient gemini;
    private final VietnameseListingParser parser;
    private final AiRateLimiter rateLimiter;
    private final ProvinceRepository provinces;
    private final DistrictRepository districts;
    private final ProjectRepository projects;
    private final RealEstateRepository realEstates;
    private final ListingService listingService;
    private final ListingMapper listingMapper;

    public AiService(GeminiClient gemini, VietnameseListingParser parser, AiRateLimiter rateLimiter,
                     ProvinceRepository provinces, DistrictRepository districts, ProjectRepository projects,
                     RealEstateRepository realEstates, ListingService listingService, ListingMapper listingMapper) {
        this.gemini = gemini;
        this.parser = parser;
        this.rateLimiter = rateLimiter;
        this.provinces = provinces;
        this.districts = districts;
        this.projects = projects;
        this.realEstates = realEstates;
        this.listingService = listingService;
        this.listingMapper = listingMapper;
    }

    public AiChatResponse chat(String message, Integer listingId, String clientKey) {
        rateLimiter.check(clientKey);
        String trimmed = message == null ? "" : message.trim();
        String f = VietnameseListingParser.fold(trimmed);

        // Trường hợp A: lời chào, hướng dẫn sử dụng hoặc hỏi tổng số tin.
        boolean isGreeting = Pattern.compile(
                "^(?:xin chao|chao|hello|hi|hey|alo|help|huong dan|gioi thieu)\\b"
                        + "|ban lam duoc gi|co the giup gi|co bao nhieu tin|tong so tin|thong ke tin")
                .matcher(f).find();
        boolean hasPropertyFilter = Pattern.compile(
                "\\b(ty|ti|trieu|tr|pn|phong ngu|m2|m²|quan|q\\.?\\d|kingdom|akari|ricca|asiana|avenue|sga|thu duc|dong nam|dong bac|tay nam|tay bac|can ho|nha o|cho thue|mua nha|ban)\\b")
                .matcher(f).find();
        if (isGreeting && !hasPropertyFilter && listingId == null) {
            long saleCount = 0;
            long rentCount = 0;
            for (Object[] row : realEstates.countByRequest()) {
                Number req = (Number) row[0];
                Number cnt = (Number) row[1];
                if (req != null && cnt != null) {
                    if (req.intValue() == 0) saleCount = cnt.longValue();
                    if (req.intValue() == 3) rentCount = cnt.longValue();
                }
            }
            long total = saleCount + rentCount;
            String reply = String.format(Locale.forLanguageTag("vi-VN"),
                    "Chào bạn! Mình là trợ lý Home24h (hiện có %d tin đang hiển thị: %d tin bán, %d tin cho thuê).\n"
                            + "Bạn có thể nhờ mình:\n"
                            + "• Tìm nhà theo câu tự nhiên (VD: \"Căn hộ 2PN Quận 10 dưới 6 tỷ\")\n"
                            + "• Đánh giá nhanh giá và mâu thuẫn khi đang xem trang chi tiết một tin\n"
                            + "• Dán tin rao để tự điền biểu mẫu và viết mô tả ở trang Đăng tin.",
                    total, saleCount, rentCount);
            return new AiChatResponse(reply, Map.of(), List.of(), 0, List.of(), "fallback");
        }

        // Trường hợp B: đánh giá tin đang xem trên detail.html (không tăng view_num).
        boolean asksCurrentListing = listingId != null && Pattern.compile(
                "tin nay|can nay|danh gia|co dat|co re|hop ly|mau thuan|van de|kiem tra|nhan xet|phan tich|tra gop|loi gi|can hoi gi")
                .matcher(f).find();
        if (asksCurrentListing) {
            Optional<RealEstate> opt = realEstates.findByIdAndStatus(listingId, ListingService.PUBLISHED);
            if (opt.isPresent()) {
                RealEstate r = opt.get();
                ListingCard card = listingMapper.toCard(r);
                return evaluateListing(card, r, trimmed);
            }
            return new AiChatResponse(
                    "Không tìm thấy tin #" + listingId + " đang hiển thị để đánh giá. Bạn có thể hỏi mình tìm các căn hộ khác phù hợp nhé.",
                    Map.of(), List.of(), 0, List.of(), "fallback");
        }

        // Trường hợp C: tìm kiếm tin bất động sản thật từ database.
        AiSearchResponse searchRes = searchInternal(trimmed);
        Map<String, Object> filters = searchRes.filters();
        ListingFilter filter = new ListingFilter(
                asString(filters.get("keyword")),
                asInt(filters.get("type")),
                asInt(filters.get("request")),
                asInt(filters.get("provinceId")),
                asInt(filters.get("districtId")),
                asInt(filters.get("projectId")),
                asLong(filters.get("minPrice")),
                asLong(filters.get("maxPrice")),
                asDecimal(filters.get("minAcreage")),
                asDecimal(filters.get("maxAcreage")),
                asInt(filters.get("bedroom")),
                asInt(filters.get("direction")),
                null,
                null,
                asString(filters.get("sort")));
        PageResponse<ListingCard> page = listingService.search(filter, 0, 4);
        String chipSummary = searchRes.chips().isEmpty()
                ? trimmed
                : String.join(" · ", searchRes.chips());
        String reply;
        if (page.totalElements() > 0) {
            reply = String.format(Locale.forLanguageTag("vi-VN"),
                    "Mình tìm thấy %d tin phù hợp (%s). Dưới đây là %d tin nổi bật:",
                    page.totalElements(), chipSummary, page.content().size());
        } else {
            reply = "Chưa có tin nào khớp hoàn toàn với (" + chipSummary
                    + "). Bạn thử nới rộng khoảng giá, diện tích hoặc bỏ bớt một điều kiện nhé.";
        }
        return new AiChatResponse(reply, filters, page.content(), page.totalElements(), searchRes.chips(), searchRes.mode());
    }

    private AiChatResponse evaluateListing(ListingCard card, RealEstate r, String question) {
        List<String> notes = new ArrayList<>();
        List<String> conflicts = parser.checkConsistency(
                card.title(), card.request(), card.price(), card.priceRent(),
                card.bedroom(), card.furnitureType(), card.acreage());
        notes.addAll(conflicts);

        boolean rent = VietnameseListingParser.isRent(card.request());
        long amount = rent ? (card.priceRent() == null ? 0 : card.priceRent()) : (card.price() == null ? 0 : card.price());
        String marketLine = null;
        if (amount > 0 && card.acreage() != null && card.acreage().compareTo(BigDecimal.ZERO) > 0) {
            double mine = amount / card.acreage().doubleValue();
            List<Object[]> rows = card.projectId() != null
                    ? realEstates.marketPricesByProject(card.projectId(), card.request())
                    : List.of();
            String scope = "cùng dự án";
            if (rows.size() < 3 && card.districtId() != null) {
                rows = realEstates.marketPricesByDistrict(card.districtId(), card.request());
                scope = "cùng quận/huyện";
            }
            List<Double> units = new ArrayList<>();
            for (Object[] row : rows) {
                Number p = (Number) (rent ? row[1] : row[0]);
                Number a = (Number) row[2];
                if (p != null && a != null && p.doubleValue() > 0 && a.doubleValue() > 0) {
                    units.add(p.doubleValue() / a.doubleValue());
                }
            }
            if (units.size() >= 3 && conflicts.isEmpty()) {
                double avg = units.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double diffPct = Math.round(((mine - avg) / avg) * 100.0);
                String cmp = diffPct > 0 ? "cao hơn ~" + diffPct + "%" : (diffPct < 0 ? "thấp hơn ~" + Math.abs(diffPct) + "%" : "tương đương");
                marketLine = String.format(Locale.forLanguageTag("vi-VN"),
                        "Đơn giá ~%s/m² (%s so với mặt bằng %d tin %s, TB ~%s/m²).",
                        VietnameseListingParser.formatMoney(Math.round(mine)),
                        cmp, units.size(), scope,
                        VietnameseListingParser.formatMoney(Math.round(avg)));
            } else if (conflicts.isEmpty()) {
                marketLine = "Đơn giá ước tính ~" + VietnameseListingParser.formatMoney(Math.round(mine)) + "/m².";
            }
        }
        if (amount <= 0) {
            notes.add("Tin chưa có giá niêm yết dương, cần hỏi trực tiếp chủ nhà.");
        }
        if (card.acreage() == null || card.acreage().compareTo(BigDecimal.ZERO) <= 0) {
            notes.add("Tin chưa ghi diện tích chính (thông thuỷ) để tính đơn giá/m².");
        }
        if (card.description() == null || card.description().isBlank()) {
            notes.add("Tin chưa có mô tả chi tiết.");
        }
        if (card.bath() == null || card.bath() <= 0) {
            notes.add("Chưa rõ số phòng vệ sinh (WC).");
        }
        if (card.dateCreate() != null && Duration.between(card.dateCreate(), LocalDateTime.now()).toDays() >= 180) {
            notes.add("Tin đã đăng trên 180 ngày, nên xác nhận lại tình trạng còn trống và giá mới nhất.");
        }

        if (gemini.isConfigured()) {
            String sys = """
                    Bạn là trợ lý thẩm định tin bất động sản của Home24h.
                    CHỈ dựa vào các dữ liệu thực tế được cung cấp, KHÔNG bịa pháp lý/tiện ích/chủ nhà.
                    Trả về duy nhất JSON: {"reply": "nội dung trả lời tiếng Việt ngắn gọn, rõ ràng, tối đa 120 từ"}.
                    """;
            Map<String, Object> facts = new LinkedHashMap<>();
            facts.put("id", card.id());
            facts.put("title", card.title());
            facts.put("request", VietnameseListingParser.REQUEST_LABELS.get(card.request()));
            facts.put("price", amount > 0 ? VietnameseListingParser.formatMoney(amount) + (rent ? "/tháng" : "") : "Thoả thuận");
            facts.put("acreage", card.acreage());
            facts.put("bedroom", card.bedroom());
            facts.put("project", card.project());
            facts.put("address", card.address());
            facts.put("marketComparison", marketLine);
            facts.put("issues", notes);
            Optional<JsonNode> opt = gemini.generateJson(sys, "Câu hỏi: " + question + "\nDữ liệu tin: " + facts);
            if (opt.isPresent()) {
                String aiReply = cleanText(opt.get(), "reply", 1200);
                if (aiReply != null && !aiReply.isBlank()) {
                    return new AiChatResponse(aiReply, Map.of(), List.of(card), 1, List.of(), "ai");
                }
            }
        }

        List<String> lines = new ArrayList<>();
        lines.add("Đánh giá nhanh tin #" + card.id() + " (" + (card.title() == null ? "Chưa có tiêu đề" : card.title()) + "):");
        if (marketLine != null) {
            lines.add("• " + marketLine);
        }
        if (conflicts.isEmpty() && notes.isEmpty()) {
            lines.add("• Không phát hiện mâu thuẫn giữa tiêu đề và thông số cơ bản.");
        } else {
            for (String note : notes) {
                lines.add("• " + note);
            }
        }
        lines.add("Bạn nên liên hệ xác minh thực tế trước khi đặt cọc.");
        return new AiChatResponse(String.join("\n", lines), Map.of(), List.of(card), 1, List.of(), "fallback");
    }

    public AiSearchResponse search(String query, String clientKey) {
        rateLimiter.check(clientKey);
        return searchInternal(query);
    }

    private AiSearchResponse searchInternal(String query) {
        List<Province> allProvinces = provinces.findAll(Sort.by("id"));
        List<District> allDistricts = districts.findAll(Sort.by("name"));
        List<Project> allProjects = projects.findAll(Sort.by("name"));

        if (gemini.isConfigured()) {
            String systemPrompt = """
                    Bạn là bộ chuyển đổi câu tìm kiếm bất động sản tiếng Việt thành JSON bộ lọc cho sàn Home24h.
                    Chỉ trả về một JSON object duy nhất với các khoá tuỳ chọn (bỏ qua khoá không được nhắc tới hoặc đặt null):
                    - keyword (string): từ khoá địa chỉ/tên đường nếu không khớp projectId/districtId
                    - request (integer): 0=Cần bán/Mua nhà, 2=Cần mua, 3=Cho thuê/Thuê nhà, 4=Cần thuê
                    - type (integer): 0=Đất, 1=Nhà ở, 2=Căn hộ/chung cư, 3=Văn phòng, 4=Mặt bằng kinh doanh, 5=Phòng trọ
                    - provinceId (integer): phải nằm đúng trong danh sách tỉnh/thành cung cấp
                    - districtId (integer): phải nằm đúng trong danh sách quận/huyện cung cấp
                    - projectId (integer): phải nằm đúng trong danh sách dự án cung cấp
                    - minPrice (integer, đồng VNĐ nguyên): 1 tỷ = 1000000000, 1 triệu = 1000000
                    - maxPrice (integer, đồng VNĐ nguyên)
                    - minAcreage (number, m²)
                    - maxAcreage (number, m²)
                    - bedroom (integer): 1, 2, 3 hoặc 4 (4 nghĩa là từ 4 PN trở lên)
                    - direction (integer): 0=Tây Bắc, 1=Tây, 2=Bắc, 3=Đông, 4=Nam, 5=Tây Nam, 6=Đông Bắc, 7=Đông Nam
                    - sort (string): newest, price_asc, price_desc, acreage_desc, view_desc
                    - summary (string): tóm tắt ngắn 1 câu tiếng Việt dễ hiểu.
                    Quy tắc:
                    - Nếu người dùng nói "tầm X" hoặc "khoảng X", đặt minPrice = 0.85*X, maxPrice = 1.15*X.
                    - Nếu giá là triệu (< 200 triệu) và không ghi mua/bán thì request = 3 (cho thuê).
                    - Không tự bịa ID không có trong danh sách.
                    """;
            String userPrompt = "Câu hỏi: " + query.trim() + "\n" + buildCatalogContext(allProvinces, allDistricts, allProjects);
            Optional<JsonNode> nodeOpt = gemini.generateJson(systemPrompt, userPrompt);
            if (nodeOpt.isPresent()) {
                AiSearchResponse aiResult = validateSearchNode(nodeOpt.get(), query, allProvinces, allDistricts, allProjects);
                if (!aiResult.filters().isEmpty()) {
                    return aiResult;
                }
            }
        }
        return parser.parseSearch(query, allProvinces, allDistricts, allProjects);
    }

    public AiListingParseResponse parseListing(String rawText, String clientKey) {
        rateLimiter.check(clientKey);
        List<Province> allProvinces = provinces.findAll(Sort.by("id"));
        List<District> allDistricts = districts.findAll(Sort.by("name"));
        List<Project> allProjects = projects.findAll(Sort.by("name"));

        if (gemini.isConfigured()) {
            String systemPrompt = """
                    Bạn là trợ lý bóc tách tin rao bất động sản tiếng Việt cho sàn Home24h.
                    CHỈ dùng thông tin có trong văn bản người dùng gửi, KHÔNG bịa pháp lý, tiện ích hay giá cả.
                    Trả về duy nhất một JSON object với các trường:
                    - title (string, tối đa 180 ký tự): tiêu đề rõ ràng, trung thực
                    - request (integer): 0=Cần bán, 2=Cần mua, 3=Cho thuê, 4=Cần thuê
                    - type (integer): 0=Đất, 1=Nhà ở, 2=Căn hộ/chung cư, 3=Văn phòng, 4=Mặt bằng kinh doanh, 5=Phòng trọ
                    - provinceId (integer|null): chỉ lấy từ danh sách tỉnh/thành
                    - districtId (integer|null): chỉ lấy từ danh sách quận/huyện
                    - projectId (integer|null): chỉ lấy từ danh sách dự án
                    - address (string|null): địa chỉ ngắn gọn trích từ tin
                    - price (integer|null): giá bán bằng đồng VNĐ nguyên (chỉ điền nếu bán/cần mua)
                    - priceRent (integer|null): giá thuê/tháng bằng đồng VNĐ nguyên (chỉ điền nếu cho thuê/cần thuê)
                    - acreage (number|null): diện tích m²
                    - direction (integer|null): 0=Tây Bắc, 1=Tây, 2=Bắc, 3=Đông, 4=Nam, 5=Tây Nam, 6=Đông Bắc, 7=Đông Nam
                    - bedroom (integer|null)
                    - bath (integer|null)
                    - furnitureType (integer|null): 0=Cơ bản, 1=Đầy đủ, 3=Chưa rõ
                    - description (string): mô tả mạch lạc, tiếng Việt tự nhiên, không bịa thêm thông tin
                    """;
            String userPrompt = "Nội dung tin rao:\n" + rawText.trim() + "\n\n" + buildCatalogContext(allProvinces, allDistricts, allProjects);
            Optional<JsonNode> nodeOpt = gemini.generateJson(systemPrompt, userPrompt);
            if (nodeOpt.isPresent()) {
                return validateParseNode(nodeOpt.get(), allProvinces, allDistricts, allProjects);
            }
        }
        AiListingParseResponse parsed = parser.parseListing(rawText, allProvinces, allDistricts, allProjects);
        List<String> warnings = new ArrayList<>(parsed.warnings());
        addMarketWarning(warnings, parsed.projectId(), parsed.districtId(), parsed.request(),
                parsed.price(), parsed.priceRent(), parsed.acreage());
        return new AiListingParseResponse(
                parsed.title(), parsed.request(), parsed.type(), parsed.provinceId(), parsed.districtId(),
                parsed.wardsId(), parsed.projectId(), parsed.address(), parsed.price(), parsed.priceRent(),
                parsed.acreage(), parsed.direction(), parsed.bedroom(), parsed.bath(), parsed.furnitureType(),
                parsed.description(), warnings, parsed.mode());
    }

    public AiListingDraftResponse draftListing(AiListingDraftRequest req, String clientKey) {
        rateLimiter.check(clientKey);
        String provinceName = req.provinceId() == null ? null
                : provinces.findById(req.provinceId()).map(Province::getName).orElse(null);
        District dist = req.districtId() == null ? null : districts.findById(req.districtId()).orElse(null);
        String districtName = VietnameseListingParser.fullDistrictName(dist);
        String projectName = req.projectId() == null ? null
                : projects.findById(req.projectId()).map(Project::getName).orElse(null);

        List<String> warnings = new ArrayList<>(parser.checkConsistency(
                req.title(), req.request(), req.price(), req.priceRent(),
                req.bedroom(), req.furnitureType(), req.acreage()));
        addMarketWarning(warnings, req.projectId(), req.districtId(), req.request(),
                req.price(), req.priceRent(), req.acreage());

        if (gemini.isConfigured()) {
            String systemPrompt = """
                    Bạn là biên tập viên tin đăng bất động sản chuyên nghiệp của Home24h.
                    CHỈ sử dụng đúng các thông số được cung cấp. TUYỆT ĐỐI không bịa tiện ích, sổ hồng, nội thất, tầm nhìn, khoảng cách hay số liệu không có trong đầu vào.
                    Trả về duy nhất một JSON object:
                    - title (string, 45-120 ký tự): ngắn gọn, súc tích, đúng loại giao dịch/giá/số PN
                    - description (string, 120-900 ký tự): tiếng Việt tự nhiên, rõ ràng, chia đoạn dễ đọc, có gạch đầu dòng thông số và lời mời liên hệ qua Home24h.
                    """;
            Map<String, Object> facts = new LinkedHashMap<>();
            facts.put("currentTitle", req.title());
            facts.put("request", VietnameseListingParser.REQUEST_LABELS.get(req.request()));
            facts.put("type", VietnameseListingParser.TYPE_LABELS.get(req.type()));
            facts.put("project", projectName);
            facts.put("address", req.address());
            facts.put("district", districtName);
            facts.put("province", provinceName);
            facts.put("priceVnd", req.price());
            facts.put("priceRentVndPerMonth", req.priceRent());
            facts.put("acreageM2", req.acreage());
            facts.put("bedroom", req.bedroom());
            facts.put("bath", req.bath());
            facts.put("direction", VietnameseListingParser.DIRECTION_LABELS.get(req.direction()));
            facts.put("furniture", VietnameseListingParser.FURNITURE_LABELS.get(req.furnitureType()));
            facts.put("notes", req.notes());
            Optional<JsonNode> nodeOpt = gemini.generateJson(systemPrompt, "Thông số tin đăng: " + facts);
            if (nodeOpt.isPresent()) {
                JsonNode n = nodeOpt.get();
                String title = cleanText(n, "title", 200);
                String desc = cleanText(n, "description", 2000);
                if (desc != null && !desc.isBlank()) {
                    String finalTitle = (title != null && !title.isBlank()) ? title
                            : parser.draftListing(req, provinceName, districtName, projectName, warnings).title();
                    return new AiListingDraftResponse(finalTitle, desc, warnings, "ai");
                }
            }
        }
        return parser.draftListing(req, provinceName, districtName, projectName, warnings);
    }

    private AiSearchResponse validateSearchNode(JsonNode n, String originalQuery,
                                                List<Province> allProvinces,
                                                List<District> allDistricts,
                                                List<Project> allProjects) {
        Map<String, Object> filters = new LinkedHashMap<>();
        Map<Integer, Province> provinceMap = allProvinces.stream().collect(Collectors.toMap(Province::getId, p -> p));
        Map<Integer, District> districtMap = allDistricts.stream().collect(Collectors.toMap(District::getId, d -> d));
        Map<Integer, Project> projectMap = allProjects.stream().collect(Collectors.toMap(Project::getId, p -> p));

        Integer req = intInSet(n, "request", VALID_REQUESTS);
        if (req != null) filters.put("request", req);
        Integer type = intInSet(n, "type", VALID_TYPES);
        if (type != null) filters.put("type", type);

        Integer projectId = intOrNull(n, "projectId");
        if (projectId != null && projectMap.containsKey(projectId)) {
            filters.put("projectId", projectId);
            Project pj = projectMap.get(projectId);
            if (pj.getDistrictId() != null && districtMap.containsKey(pj.getDistrictId())) {
                filters.put("districtId", pj.getDistrictId());
            }
            if (pj.getProvinceId() != null && provinceMap.containsKey(pj.getProvinceId())) {
                filters.put("provinceId", pj.getProvinceId());
            }
        }
        Integer districtId = intOrNull(n, "districtId");
        if (districtId != null && districtMap.containsKey(districtId)) {
            filters.put("districtId", districtId);
            Integer distProv = districtMap.get(districtId).getProvinceId();
            if (distProv != null && provinceMap.containsKey(distProv)) {
                filters.put("provinceId", distProv);
            }
        }
        Integer provinceId = intOrNull(n, "provinceId");
        if (provinceId != null && provinceMap.containsKey(provinceId) && !filters.containsKey("provinceId")) {
            filters.put("provinceId", provinceId);
        }

        Long minPrice = positiveLongOrNull(n, "minPrice");
        Long maxPrice = positiveLongOrNull(n, "maxPrice");
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            long tmp = minPrice;
            minPrice = maxPrice;
            maxPrice = tmp;
        }
        if (minPrice != null) filters.put("minPrice", minPrice);
        if (maxPrice != null) filters.put("maxPrice", maxPrice);

        BigDecimal minAcr = positiveDecimalOrNull(n, "minAcreage");
        BigDecimal maxAcr = positiveDecimalOrNull(n, "maxAcreage");
        if (minAcr != null && maxAcr != null && minAcr.compareTo(maxAcr) > 0) {
            BigDecimal tmp = minAcr;
            minAcr = maxAcr;
            maxAcr = tmp;
        }
        if (minAcr != null) filters.put("minAcreage", minAcr);
        if (maxAcr != null) filters.put("maxAcreage", maxAcr);

        Integer bedroom = intOrNull(n, "bedroom");
        if (bedroom != null && bedroom >= 1) filters.put("bedroom", Math.min(bedroom, 4));
        Integer direction = intInSet(n, "direction", VALID_DIRECTIONS);
        if (direction != null) filters.put("direction", direction);

        String sort = cleanText(n, "sort", 32);
        if (sort != null && VALID_SORTS.contains(sort) && !"newest".equals(sort)) {
            filters.put("sort", sort);
        }
        String keyword = cleanText(n, "keyword", 120);
        if (keyword != null && !keyword.isBlank()) {
            filters.put("keyword", keyword);
        }

        if (filters.isEmpty()) {
            filters.put("keyword", originalQuery.trim());
        }
        List<String> chips = parser.buildChips(filters, allProvinces, allDistricts, allProjects);
        String summary = cleanText(n, "summary", 240);
        if (summary == null || summary.isBlank()) {
            summary = chips.isEmpty()
                    ? "Đang tìm theo từ khoá \"" + originalQuery.trim() + "\"."
                    : "Đã hiểu nhu cầu: " + String.join(" · ", chips) + ".";
        }
        return new AiSearchResponse(filters, summary, chips, "ai");
    }

    private AiListingParseResponse validateParseNode(JsonNode n, List<Province> allProvinces,
                                                     List<District> allDistricts, List<Project> allProjects) {
        Map<Integer, Province> provinceMap = allProvinces.stream().collect(Collectors.toMap(Province::getId, p -> p));
        Map<Integer, District> districtMap = allDistricts.stream().collect(Collectors.toMap(District::getId, d -> d));
        Map<Integer, Project> projectMap = allProjects.stream().collect(Collectors.toMap(Project::getId, p -> p));

        Integer request = intInSet(n, "request", VALID_REQUESTS);
        if (request == null) request = 0;
        Integer type = intInSet(n, "type", VALID_TYPES);
        if (type == null) type = 2;

        Integer projectId = intOrNull(n, "projectId");
        if (projectId != null && !projectMap.containsKey(projectId)) projectId = null;

        Integer districtId = intOrNull(n, "districtId");
        if (districtId != null && !districtMap.containsKey(districtId)) districtId = null;

        Integer provinceId = intOrNull(n, "provinceId");
        if (provinceId != null && !provinceMap.containsKey(provinceId)) provinceId = null;

        if (districtId != null) {
            Integer distProv = districtMap.get(districtId).getProvinceId();
            if (provinceId != null && !provinceId.equals(distProv)) {
                districtId = null;
            } else {
                provinceId = distProv;
            }
        }
        if (provinceId == null && projectId != null && projectMap.get(projectId).getProvinceId() != null) {
            provinceId = projectMap.get(projectId).getProvinceId();
        }
        if (districtId == null && projectId != null) {
            Integer pjDist = projectMap.get(projectId).getDistrictId();
            if (pjDist != null && districtMap.containsKey(pjDist)
                    && (provinceId == null || provinceId.equals(districtMap.get(pjDist).getProvinceId()))) {
                districtId = pjDist;
            }
        }

        boolean rent = VietnameseListingParser.isRent(request);
        Long price = rent ? null : positiveLongOrNull(n, "price");
        Long priceRent = rent ? positiveLongOrNull(n, "priceRent") : null;
        BigDecimal acreage = positiveDecimalOrNull(n, "acreage");
        Integer direction = intInSet(n, "direction", VALID_DIRECTIONS);
        Integer bedroom = positiveIntOrNull(n, "bedroom");
        Integer bath = positiveIntOrNull(n, "bath");
        Integer furniture = intInSet(n, "furnitureType", VALID_FURNITURE);
        String title = cleanText(n, "title", 200);
        String address = cleanText(n, "address", 500);
        String description = cleanText(n, "description", 2000);

        List<String> warnings = new ArrayList<>(parser.checkConsistency(
                title, request, price, priceRent, bedroom, furniture, acreage));
        addMarketWarning(warnings, projectId, districtId, request, price, priceRent, acreage);

        return new AiListingParseResponse(
                title, request, type, provinceId, districtId, null, projectId,
                address, price, priceRent, acreage, direction, bedroom, bath, furniture,
                description, warnings, "ai");
    }

    private void addMarketWarning(List<String> warnings, Integer projectId, Integer districtId,
                                  Integer request, Long price, Long priceRent, BigDecimal acreage) {
        if (request == null || acreage == null || acreage.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        long amount = VietnameseListingParser.isRent(request)
                ? (priceRent == null ? 0 : priceRent)
                : (price == null ? 0 : price);
        if (amount <= 0) {
            return;
        }
        List<Object[]> rows = projectId != null ? realEstates.marketPricesByProject(projectId, request) : List.of();
        String scope = "dự án";
        if (rows.size() < 3 && districtId != null) {
            rows = realEstates.marketPricesByDistrict(districtId, request);
            scope = "quận/huyện";
        }
        boolean rent = VietnameseListingParser.isRent(request);
        List<Double> unitPrices = new ArrayList<>();
        for (Object[] row : rows) {
            Number p = (Number) (rent ? row[1] : row[0]);
            Number a = (Number) row[2];
            if (p != null && a != null && p.doubleValue() > 0 && a.doubleValue() > 0) {
                unitPrices.add(p.doubleValue() / a.doubleValue());
            }
        }
        if (unitPrices.size() < 3) {
            return;
        }
        double avg = unitPrices.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double mine = amount / acreage.doubleValue();
        if (avg <= 0) {
            return;
        }
        double ratio = mine / avg;
        if (ratio < 0.55 || ratio > 1.75) {
            long pct = Math.round(Math.abs(ratio - 1.0) * 100);
            String cmp = ratio < 1.0 ? "thấp hơn" : "cao hơn";
            warnings.add(String.format(Locale.forLanguageTag("vi-VN"),
                    "Đơn giá ~%s/m² %s khoảng %d%% so với mặt bằng %d tin cùng %s (TB ~%s/m²). Hãy kiểm tra lại giá hoặc diện tích.",
                    VietnameseListingParser.formatMoney(Math.round(mine)),
                    cmp, pct, unitPrices.size(), scope,
                    VietnameseListingParser.formatMoney(Math.round(avg))));
        }
    }

    private String buildCatalogContext(List<Province> allProvinces, List<District> allDistricts, List<Project> allProjects) {
        String pj = allProjects.stream()
                .map(p -> p.getId() + ":" + p.getName())
                .collect(Collectors.joining(", "));
        Integer hcmId = allProvinces.stream()
                .filter(p -> VietnameseListingParser.fold(p.getName()).contains("ho chi minh"))
                .map(Province::getId).findFirst().orElse(null);
        String pv = allProvinces.stream()
                .limit(20)
                .map(p -> p.getId() + ":" + p.getName())
                .collect(Collectors.joining(", "));
        String dt = allDistricts.stream()
                .filter(d -> hcmId == null || hcmId.equals(d.getProvinceId()))
                .limit(40)
                .map(d -> d.getId() + ":" + VietnameseListingParser.fullDistrictName(d) + "(p" + d.getProvinceId() + ")")
                .collect(Collectors.joining(", "));
        return "Dự án: [" + pj + "]\nTỉnh/thành: [" + pv + "]\nQuận/huyện: [" + dt + "]";
    }

    private static Integer intOrNull(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull()) return null;
        if (v.isNumber()) return v.intValue();
        if (v.isTextual() && v.asText().trim().matches("-?\\d+")) return Integer.parseInt(v.asText().trim());
        return null;
    }

    private static Integer positiveIntOrNull(JsonNode n, String field) {
        Integer v = intOrNull(n, field);
        return v != null && v > 0 ? v : null;
    }

    private static Integer intInSet(JsonNode n, String field, Set<Integer> allowed) {
        Integer v = intOrNull(n, field);
        return v != null && allowed.contains(v) ? v : null;
    }

    private static Long positiveLongOrNull(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull()) return null;
        long val = v.isNumber() ? v.longValue() : -1L;
        if (v.isTextual() && v.asText().trim().matches("\\d+")) val = Long.parseLong(v.asText().trim());
        return val > 0 ? val : null;
    }

    private static BigDecimal positiveDecimalOrNull(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull()) return null;
        try {
            BigDecimal b = v.isNumber() ? v.decimalValue() : new BigDecimal(v.asText().trim());
            return b.compareTo(BigDecimal.ZERO) > 0 ? b.stripTrailingZeros() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String cleanText(JsonNode n, String field, int maxLen) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull() || !v.isTextual()) return null;
        String t = v.asText().trim();
        if (t.isEmpty()) return null;
        return t.length() > maxLen ? t.substring(0, maxLen).trim() : t;
    }

    private static String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static Integer asInt(Object o) {
        if (o instanceof Number n) return n.intValue();
        if (o instanceof String s && s.matches("-?\\d+")) return Integer.parseInt(s);
        return null;
    }

    private static Long asLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        if (o instanceof String s && s.matches("-?\\d+")) return Long.parseLong(s);
        return null;
    }

    private static BigDecimal asDecimal(Object o) {
        if (o instanceof BigDecimal b) return b;
        if (o instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        if (o instanceof String s) {
            try { return new BigDecimal(s); } catch (NumberFormatException ignored) { return null; }
        }
        return null;
    }
}
