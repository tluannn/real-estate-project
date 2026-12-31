package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.AiListingDraftRequest;
import com.devcamp.realestate.dto.AiListingDraftResponse;
import com.devcamp.realestate.dto.AiListingParseResponse;
import com.devcamp.realestate.dto.AiSearchResponse;
import com.devcamp.realestate.entity.District;
import com.devcamp.realestate.entity.Project;
import com.devcamp.realestate.entity.Province;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Bộ phân tích tiếng Việt tất định cho tìm kiếm và đăng tin.
 * Dùng làm phương án dự phòng khi chưa cấu hình Gemini API hoặc API tạm gián đoạn,
 * đồng thời cung cấp các hàm chuẩn hoá, dựng tóm tắt và kiểm tra mâu thuẫn dữ liệu.
 */
@Component
public class VietnameseListingParser {

    public static final Map<Integer, String> REQUEST_LABELS = Map.of(
            0, "Cần bán", 2, "Cần mua", 3, "Cho thuê", 4, "Cần thuê");

    public static final Map<Integer, String> TYPE_LABELS = Map.of(
            0, "Đất", 1, "Nhà ở", 2, "Căn hộ, chung cư", 3, "Văn phòng, mặt bằng",
            4, "Mặt bằng kinh doanh", 5, "Phòng trọ");

    public static final Map<Integer, String> DIRECTION_LABELS = Map.of(
            0, "Tây Bắc", 1, "Tây", 2, "Bắc", 3, "Đông",
            4, "Nam", 5, "Tây Nam", 6, "Đông Bắc", 7, "Đông Nam");

    public static final Map<Integer, String> FURNITURE_LABELS = Map.of(
            0, "Cơ bản", 1, "Đầy đủ", 3, "Chưa rõ");

    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    private static final Pattern NUMBER_RANGE_PRICE = Pattern.compile(
            "(?:tu\\s+)?(\\d+(?:[.,]\\d+)?)\\s*(?:den|-|~|–|toi)\\s*(\\d+(?:[.,]\\d+)?)\\s*(ty|ti|trieu|tr)\\b");
    private static final Pattern COMPOUND_TY = Pattern.compile(
            "\\b(\\d+)\\s*(?:ty|ti)\\s*(\\d{1,3})(?!\\s*(?:pn|phong|m2|m\\b|wc|tang|trieu|tr|ty|ti))\\b");
    private static final Pattern SINGLE_PRICE = Pattern.compile(
            "(?:(duoi|toi da|khong qua|nho hon|<=|<|tren|tu|toi thieu|it nhat|>=|>|tam|khoang|gan|quanh|gia|~)\\s*)?"
                    + "(\\d+(?:[.,]\\d+)?)\\s*(ty|ti|trieu|tr)(?!\\s*/\\s*m|\\s*moi\\s*m)");
    private static final Pattern RANGE_ACREAGE = Pattern.compile(
            "(?:tu\\s+)?(\\d+(?:[.,]\\d+)?)\\s*(?:den|-|~|–|toi)\\s*(\\d+(?:[.,]\\d+)?)\\s*(?:m2|m²|met vuong)");
    private static final Pattern SINGLE_ACREAGE = Pattern.compile(
            "(?:(duoi|toi da|nho hon|<=|<|tren|tu|toi thieu|>=|>|tam|khoang|dt|dien tich)\\s*)?"
                    + "(\\d+(?:[.,]\\d+)?)\\s*(?:m2|m²|met vuong)");
    private static final Pattern BEDROOM_PATTERN = Pattern.compile(
            "\\b(\\d+)\\s*(?:pn|p\\.n|phong ngu|phong\\b)");
    private static final Pattern BATH_PATTERN = Pattern.compile(
            "\\b(\\d+)\\s*(?:wc|toilet|ve sinh|phong tam|phong ve sinh)\\b");
    private static final Pattern SHORT_DISTRICT_PATTERN = Pattern.compile(
            "\\bq\\.?\\s*(\\d{1,2})\\b");
    private static final Pattern ADDRESS_LINE_PATTERN = Pattern.compile(
            "(?:dia chi|vi tri|tai|o)\\s*[:\\-]?\\s*([^\\n.;]{6,160})", Pattern.CASE_INSENSITIVE);
    private static final Pattern STREET_NUMBER_PATTERN = Pattern.compile(
            "(\\d+[a-zA-Z0-9/\\-]*\\s+(?:duong\\s+)?[^,\\n.;]{3,80}(?:,\\s*[^,\\n.;]{2,60}){0,3})");

    public static String fold(String input) {
        if (input == null) {
            return "";
        }
        String nfd = Normalizer.normalize(input, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replace('đ', 'd')
                .replaceAll("\\s+", " ")
                .trim();
    }

    public AiSearchResponse parseSearch(String query, List<Province> provinces,
                                        List<District> districts, List<Project> projects) {
        String f = fold(query);
        Map<String, Object> filters = new LinkedHashMap<>();

        Integer request = detectRequest(query, f);
        Integer type = detectType(f);
        Integer direction = detectDirection(f);
        Integer bedroom = detectBedroom(f);
        String sort = detectSort(f);

        PriceBounds price = parsePriceBounds(f, true);
        if (request == null && price.impliedRequest != null) {
            request = price.impliedRequest;
        }
        if (request != null) {
            filters.put("request", request);
        }
        if (type != null) {
            filters.put("type", type);
        }

        Project matchedProject = matchProject(f, projects);
        District matchedDistrict = matchDistrict(f, districts, provinces);
        Province matchedProvince = matchProvince(f, provinces);

        if (matchedProject != null) {
            filters.put("projectId", matchedProject.getId());
            if (matchedProvince == null && matchedProject.getProvinceId() != null) {
                matchedProvince = findProvince(provinces, matchedProject.getProvinceId());
            }
            if (matchedDistrict == null && matchedProject.getDistrictId() != null) {
                matchedDistrict = findDistrict(districts, matchedProject.getDistrictId());
            }
        }
        if (matchedDistrict != null) {
            filters.put("districtId", matchedDistrict.getId());
            if (matchedProvince == null && matchedDistrict.getProvinceId() != null) {
                matchedProvince = findProvince(provinces, matchedDistrict.getProvinceId());
            }
        }
        if (matchedProvince != null) {
            filters.put("provinceId", matchedProvince.getId());
        }

        if (price.min != null) {
            filters.put("minPrice", price.min);
        }
        if (price.max != null) {
            filters.put("maxPrice", price.max);
        }

        AcreageBounds acreage = parseAcreageBounds(f);
        if (acreage.min != null) {
            filters.put("minAcreage", acreage.min);
        }
        if (acreage.max != null) {
            filters.put("maxAcreage", acreage.max);
        }

        if (bedroom != null) {
            filters.put("bedroom", Math.min(bedroom, 4));
        }
        if (direction != null) {
            filters.put("direction", direction);
        }
        if (sort != null && !"newest".equals(sort)) {
            filters.put("sort", sort);
        }

        // Nếu không trích xuất được tiêu chí có cấu trúc nào, giữ nguyên câu hỏi làm keyword tìm kiếm.
        if (filters.isEmpty()) {
            filters.put("keyword", query.trim());
        }

        List<String> chips = buildChips(filters, provinces, districts, projects);
        String summary = chips.isEmpty()
                ? "Đang tìm theo từ khoá \"" + query.trim() + "\"."
                : "Đã hiểu nhu cầu: " + String.join(" · ", chips) + ".";
        return new AiSearchResponse(filters, summary, chips, "fallback");
    }

    public AiListingParseResponse parseListing(String rawText, List<Province> provinces,
                                               List<District> districts, List<Project> projects) {
        String f = fold(rawText);
        Integer request = detectRequest(rawText, f);
        Integer type = detectType(f);
        Integer direction = detectDirection(f);
        Integer bedroom = detectBedroom(f);
        Integer bath = detectBath(f);
        Integer furniture = detectFurniture(f);

        PriceBounds price = parsePriceBounds(f, false);
        Long exactPrice = null;
        Long exactPriceRent = null;
        Long amount = price.exact != null ? price.exact : (price.max != null ? price.max : price.min);

        if (request == null) {
            if (price.impliedRequest != null) {
                request = price.impliedRequest;
            } else {
                request = 0;
            }
        }
        boolean rent = request == 3 || request == 4;
        if (amount != null && amount > 0) {
            if (rent) {
                exactPriceRent = amount;
            } else {
                exactPrice = amount;
            }
        }

        AcreageBounds acr = parseAcreageBounds(f);
        BigDecimal acreage = acr.exact != null ? acr.exact : (acr.min != null ? acr.min : acr.max);

        Project matchedProject = matchProject(f, projects);
        District matchedDistrict = matchDistrict(f, districts, provinces);
        Province matchedProvince = matchProvince(f, provinces);

        if (matchedProject != null) {
            if (matchedProvince == null && matchedProject.getProvinceId() != null) {
                matchedProvince = findProvince(provinces, matchedProject.getProvinceId());
            }
            if (matchedDistrict == null && matchedProject.getDistrictId() != null) {
                matchedDistrict = findDistrict(districts, matchedProject.getDistrictId());
            }
        }
        if (matchedDistrict != null && matchedProvince == null && matchedDistrict.getProvinceId() != null) {
            matchedProvince = findProvince(provinces, matchedDistrict.getProvinceId());
        }

        String address = extractAddress(rawText, matchedProject, matchedDistrict, matchedProvince);
        String projectName = matchedProject != null ? matchedProject.getName() : null;
        String districtName = matchedDistrict != null ? fullDistrictName(matchedDistrict) : null;
        String provinceName = matchedProvince != null ? matchedProvince.getName() : null;

        String title = buildTitle(request, type, bedroom, acreage, projectName, districtName);
        String description = buildDescription(request, type, projectName, address, districtName, provinceName,
                exactPrice, exactPriceRent, acreage, bedroom, bath, direction, furniture, rawText.trim());
        List<String> warnings = checkConsistency(title, request, exactPrice, exactPriceRent, bedroom, furniture, acreage);
        if (amount == null || amount <= 0) {
            warnings.add("Chưa nhận diện được giá. Bạn hãy kiểm tra và nhập giá thủ công.");
        }
        if (matchedDistrict == null) {
            warnings.add("Chưa xác định được quận/huyện. Vui lòng chọn tỉnh/thành và quận/huyện.");
        }

        return new AiListingParseResponse(
                title,
                request,
                type != null ? type : 2,
                matchedProvince != null ? matchedProvince.getId() : null,
                matchedDistrict != null ? matchedDistrict.getId() : null,
                null,
                matchedProject != null ? matchedProject.getId() : null,
                address,
                exactPrice,
                exactPriceRent,
                acreage,
                direction,
                bedroom,
                bath,
                furniture,
                description,
                warnings,
                "fallback");
    }

    public AiListingDraftResponse draftListing(AiListingDraftRequest req, String provinceName,
                                               String districtName, String projectName,
                                               List<String> warnings) {
        String title = (req.title() != null && !req.title().isBlank())
                ? req.title().trim()
                : buildTitle(req.request(), req.type(), req.bedroom(), req.acreage(), projectName, districtName);
        String description = buildDescription(
                req.request(), req.type(), projectName, req.address(), districtName, provinceName,
                req.price(), req.priceRent(), req.acreage(), req.bedroom(), req.bath(),
                req.direction(), req.furnitureType(), req.notes());
        return new AiListingDraftResponse(title, description, warnings, "fallback");
    }

    public List<String> checkConsistency(String title, Integer request, Long price, Long priceRent,
                                         Integer bedroom, Integer furnitureType, BigDecimal acreage) {
        List<String> issues = new ArrayList<>();
        if (title != null && !title.isBlank()) {
            String t = fold(title);
            boolean rentTitle = t.contains("cho thue") || t.startsWith("thue ");
            boolean saleTitle = Pattern.compile("(?:^|\\s)bán\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                    .matcher(title).find()
                    || Pattern.compile("^ban (can ho|nha|dat)\\b").matcher(t).find();
            if (request != null && rentTitle != saleTitle) {
                int offer = rentTitle ? 3 : 0;
                if ((offer == 3 && (request == 0 || request == 2))
                        || (offer == 0 && (request == 3 || request == 4))) {
                    issues.add("Tiêu đề ghi " + REQUEST_LABELS.get(offer).toLowerCase(VI)
                            + ", nhưng nhu cầu đang chọn là " + REQUEST_LABELS.getOrDefault(request, "") + ".");
                }
            }
            Matcher beds = BEDROOM_PATTERN.matcher(t);
            if (beds.find() && bedroom != null && bedroom > 0) {
                int titleBed = Integer.parseInt(beds.group(1));
                if (titleBed != bedroom) {
                    issues.add("Tiêu đề ghi " + titleBed + " PN, nhưng thông số đang nhập là " + bedroom + " PN.");
                }
            }
            Matcher pm = Pattern.compile("\\b(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|ty|ti)\\b").matcher(t);
            long activePrice = isRent(request) ? (priceRent == null ? 0 : priceRent) : (price == null ? 0 : price);
            if (pm.find() && !pm.find()) {
                pm.reset();
                if (pm.find() && !t.contains("/m") && !t.contains("moi m")) {
                    double v = parseDecimal(pm.group(1));
                    long unit = pm.group(2).startsWith("t") && pm.group(2).length() <= 2 && !pm.group(2).equals("tr")
                            ? 1_000_000_000L : 1_000_000L;
                    if (pm.group(2).equals("trieu") || pm.group(2).equals("tr")) {
                        unit = 1_000_000L;
                    } else if (pm.group(2).equals("ty") || pm.group(2).equals("ti")) {
                        unit = 1_000_000_000L;
                    }
                    long amount = Math.round(v * unit);
                    if (activePrice > 0 && Math.abs(amount - activePrice) > 1000L) {
                        issues.add("Tiêu đề ghi " + formatMoney(amount) + ", nhưng giá đang nhập là " + formatMoney(activePrice) + ".");
                    }
                }
            }
            if (furnitureType != null && furnitureType == 0
                    && Pattern.compile("\\b(full (noi that|nt)|day du noi that|noi that day du)\\b").matcher(t).find()) {
                issues.add("Tiêu đề ghi đầy đủ nội thất, nhưng mục Nội thất đang chọn Cơ bản.");
            }
        }
        if (acreage != null && acreage.compareTo(BigDecimal.ZERO) <= 0) {
            issues.add("Diện tích cần lớn hơn 0 m² để hiển thị chính xác.");
        }
        return issues;
    }

    public List<String> buildChips(Map<String, Object> filters, List<Province> provinces,
                                   List<District> districts, List<Project> projects) {
        List<String> chips = new ArrayList<>();
        if (filters.containsKey("request")) {
            chips.add(REQUEST_LABELS.getOrDefault(toInt(filters.get("request")), "Nhu cầu"));
        }
        if (filters.containsKey("type")) {
            chips.add(TYPE_LABELS.getOrDefault(toInt(filters.get("type")), "Loại BĐS"));
        }
        if (filters.containsKey("projectId")) {
            Project p = findProject(projects, toInt(filters.get("projectId")));
            if (p != null) {
                chips.add(p.getName());
            }
        }
        if (filters.containsKey("districtId")) {
            District d = findDistrict(districts, toInt(filters.get("districtId")));
            if (d != null) {
                chips.add(fullDistrictName(d));
            }
        } else if (filters.containsKey("provinceId")) {
            Province pv = findProvince(provinces, toInt(filters.get("provinceId")));
            if (pv != null) {
                chips.add(pv.getName());
            }
        }
        if (filters.containsKey("bedroom")) {
            int b = toInt(filters.get("bedroom"));
            chips.add(b >= 4 ? "Từ 4 PN" : b + " PN");
        }
        if (filters.containsKey("direction")) {
            String dir = DIRECTION_LABELS.get(toInt(filters.get("direction")));
            if (dir != null) {
                chips.add("Hướng " + dir);
            }
        }
        Long minP = toLong(filters.get("minPrice"));
        Long maxP = toLong(filters.get("maxPrice"));
        String unitSuffix = isRent(toInt(filters.get("request"))) ? "/tháng" : "";
        if (minP != null && maxP != null) {
            chips.add(formatMoney(minP) + " – " + formatMoney(maxP) + unitSuffix);
        } else if (minP != null) {
            chips.add("Từ " + formatMoney(minP) + unitSuffix);
        } else if (maxP != null) {
            chips.add("Đến " + formatMoney(maxP) + unitSuffix);
        }
        BigDecimal minA = toDecimal(filters.get("minAcreage"));
        BigDecimal maxA = toDecimal(filters.get("maxAcreage"));
        if (minA != null && maxA != null) {
            chips.add(formatDecimal(minA) + " – " + formatDecimal(maxA) + " m²");
        } else if (minA != null) {
            chips.add("Từ " + formatDecimal(minA) + " m²");
        } else if (maxA != null) {
            chips.add("Đến " + formatDecimal(maxA) + " m²");
        }
        if (filters.containsKey("sort")) {
            String s = String.valueOf(filters.get("sort"));
            switch (s) {
                case "price_asc" -> chips.add("Giá tăng dần");
                case "price_desc" -> chips.add("Giá giảm dần");
                case "acreage_desc" -> chips.add("Diện tích lớn trước");
                case "view_desc" -> chips.add("Xem nhiều nhất");
                default -> { }
            }
        }
        if (filters.containsKey("keyword")) {
            chips.add("Từ khoá: " + filters.get("keyword"));
        }
        return chips;
    }

    public static String fullDistrictName(District d) {
        if (d == null) {
            return null;
        }
        String name = d.getName() == null ? "" : d.getName().trim();
        String prefix = d.getPrefix() == null ? "" : d.getPrefix().trim();
        if (prefix.isEmpty() || fold(name).startsWith(fold(prefix))) {
            return name;
        }
        return prefix + " " + name;
    }

    public static String formatMoney(long vnd) {
        if (vnd <= 0) {
            return "Thoả thuận";
        }
        NumberFormat nf = NumberFormat.getNumberInstance(VI);
        nf.setMaximumFractionDigits(2);
        if (vnd >= 1_000_000_000L) {
            return nf.format(vnd / 1_000_000_000.0) + " tỷ";
        }
        if (vnd >= 1_000_000L) {
            return nf.format(vnd / 1_000_000.0) + " triệu";
        }
        return nf.format(vnd) + " đ";
    }

    public static boolean isRent(Integer request) {
        return request != null && (request == 3 || request == 4);
    }

    private Integer detectRequest(String raw, String f) {
        if (f.contains("can thue") || f.contains("muon thue") || f.contains("tim thue")) {
            return 3; // Trang danh mục có nhiều tin "Cho thuê" (3) hơn "Cần thuê" (4).
        }
        if (f.contains("cho thue") || Pattern.compile("\\bthue\\b").matcher(f).find()) {
            return 3;
        }
        if (f.contains("can mua") && f.contains("dang tin")) {
            return 2;
        }
        if (f.contains("can ban") || f.contains("mua ") || f.startsWith("mua") || f.contains("muon mua")
                || Pattern.compile("(?:^|\\s)bán\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(raw).find()
                || Pattern.compile("^ban (can ho|nha|dat)\\b").matcher(f).find()) {
            return 0;
        }
        return null;
    }

    private Integer detectType(String f) {
        if (f.contains("phong tro") || f.contains("o ghep")) {
            return 5;
        }
        if (f.contains("van phong") || f.contains("office")) {
            return 3;
        }
        if (f.contains("mat bang") || f.contains("shophouse") || f.contains("cua hang") || f.contains("kinh doanh")) {
            return 4;
        }
        if (f.contains("can ho") || f.contains("chung cu") || f.contains("apartment") || f.contains("penthouse")
                || f.contains("studio") || f.contains("duplex") || f.contains("officetel")) {
            return 2;
        }
        if (f.contains("nha o") || f.contains("nha pho") || f.contains("nha rieng") || f.contains("biet thu")
                || f.contains("villa") || f.contains("nha mat tien") || f.contains("nha hem")
                || Pattern.compile("\\bnha\\b").matcher(f).find() && !f.contains("nha dat") && !f.contains("nha tro")) {
            return 1;
        }
        if (f.contains("dat nen") || f.contains("lo dat") || f.contains("dat tho cu")
                || Pattern.compile("\\bdat\\b").matcher(f).find()) {
            return 0;
        }
        return null;
    }

    private Integer detectDirection(String f) {
        // So khớp hướng ghép 2 chữ trước để tránh bắt nhầm "đông" trong "đông nam".
        if (Pattern.compile("\\bdong nam\\b").matcher(f).find()) return 7;
        if (Pattern.compile("\\bdong bac\\b").matcher(f).find()) return 6;
        if (Pattern.compile("\\btay nam\\b").matcher(f).find()) return 5;
        if (Pattern.compile("\\btay bac\\b").matcher(f).find()) return 0;
        if (Pattern.compile("\\bhuong\\s+dong\\b|\\bcua\\s+dong\\b|\\bban cong\\s+dong\\b").matcher(f).find()) return 3;
        if (Pattern.compile("\\bhuong\\s+tay\\b|\\bcua\\s+tay\\b|\\bban cong\\s+tay\\b").matcher(f).find()) return 1;
        if (Pattern.compile("\\bhuong\\s+bac\\b|\\bcua\\s+bac\\b|\\bban cong\\s+bac\\b").matcher(f).find()) return 2;
        if (Pattern.compile("\\bhuong\\s+nam\\b|\\bcua\\s+nam\\b|\\bban cong\\s+nam\\b").matcher(f).find()) return 4;
        return null;
    }

    private Integer detectFurniture(String f) {
        if (Pattern.compile("\\b(full (noi that|nt)|day du noi that|noi that day du|ntdd|xach vali|xach valy)\\b").matcher(f).find()) {
            return 1;
        }
        if (Pattern.compile("\\b(noi that co ban|ntcb|co ban|nha trong|ban giao tho)\\b").matcher(f).find()) {
            return 0;
        }
        return null;
    }

    private Integer detectBedroom(String f) {
        Matcher m = BEDROOM_PATTERN.matcher(f);
        if (m.find()) {
            int n = Integer.parseInt(m.group(1));
            if (n > 0 && n <= 20) {
                return n;
            }
        }
        return null;
    }

    private Integer detectBath(String f) {
        Matcher m = BATH_PATTERN.matcher(f);
        if (m.find()) {
            int n = Integer.parseInt(m.group(1));
            if (n > 0 && n <= 20) {
                return n;
            }
        }
        return null;
    }

    private String detectSort(String f) {
        if (f.contains("re nhat") || f.contains("gia thap") || f.contains("gia tang")) {
            return "price_asc";
        }
        if (f.contains("cao nhat") || f.contains("dat nhat") || f.contains("gia giam") || f.contains("sang nhat")) {
            return "price_desc";
        }
        if (f.contains("rong nhat") || f.contains("dien tich lon")) {
            return "acreage_desc";
        }
        if (f.contains("xem nhieu") || f.contains("pho bien") || f.contains("hot nhat")) {
            return "view_desc";
        }
        return null;
    }

    private record PriceBounds(Long min, Long max, Long exact, Integer impliedRequest) {
    }

    private PriceBounds parsePriceBounds(String f, boolean approxRange) {
        Matcher range = NUMBER_RANGE_PRICE.matcher(f);
        if (range.find()) {
            double a = parseDecimal(range.group(1));
            double b = parseDecimal(range.group(2));
            String unit = range.group(3);
            long mul = isBillionUnit(unit) ? 1_000_000_000L : 1_000_000L;
            long min = Math.round(Math.min(a, b) * mul);
            long max = Math.round(Math.max(a, b) * mul);
            return new PriceBounds(min, max, null, isBillionUnit(unit) ? 0 : (max < 200_000_000L ? 3 : null));
        }

        // Dạng "4 tỷ 5" hoặc "4 tỷ 200"
        Matcher compound = COMPOUND_TY.matcher(f);
        if (compound.find()) {
            long major = Long.parseLong(compound.group(1));
            String minorStr = compound.group(2);
            double frac = minorStr.length() == 1 ? Double.parseDouble(minorStr) / 10.0
                    : minorStr.length() == 2 ? Double.parseDouble(minorStr) / 100.0
                    : Double.parseDouble(minorStr) / 1000.0;
            long amount = Math.round((major + frac) * 1_000_000_000L);
            if (approxRange) {
                long pad = Math.round(amount * 0.15);
                return new PriceBounds(Math.max(1L, amount - pad), amount + pad, amount, 0);
            }
            return new PriceBounds(null, null, amount, 0);
        }

        Matcher single = SINGLE_PRICE.matcher(f);
        if (single.find()) {
            String op = single.group(1) == null ? "" : single.group(1).trim();
            double value = parseDecimal(single.group(2));
            String unit = single.group(3);
            boolean billion = isBillionUnit(unit);
            long mul = billion ? 1_000_000_000L : 1_000_000L;
            long amount = Math.round(value * mul);
            Integer implied = billion ? 0 : (amount > 0 && amount < 200_000_000L ? 3 : null);

            if (amount <= 0) {
                return new PriceBounds(null, null, null, null);
            }
            if (!approxRange) {
                return new PriceBounds(null, null, amount, implied);
            }
            if (op.equals("duoi") || op.equals("toi da") || op.equals("khong qua")
                    || op.equals("nho hon") || op.equals("<=") || op.equals("<")) {
                return new PriceBounds(null, amount, null, implied);
            }
            if (op.equals("tren") || op.equals("tu") || op.equals("toi thieu")
                    || op.equals("it nhat") || op.equals(">=") || op.equals(">")) {
                return new PriceBounds(amount, null, null, implied);
            }
            long pad = Math.round(amount * 0.15);
            return new PriceBounds(Math.max(1L, amount - pad), amount + pad, amount, implied);
        }
        return new PriceBounds(null, null, null, null);
    }

    private record AcreageBounds(BigDecimal min, BigDecimal max, BigDecimal exact) {
    }

    private AcreageBounds parseAcreageBounds(String f) {
        Matcher range = RANGE_ACREAGE.matcher(f);
        if (range.find()) {
            BigDecimal a = BigDecimal.valueOf(parseDecimal(range.group(1))).stripTrailingZeros();
            BigDecimal b = BigDecimal.valueOf(parseDecimal(range.group(2))).stripTrailingZeros();
            return a.compareTo(b) <= 0 ? new AcreageBounds(a, b, null) : new AcreageBounds(b, a, null);
        }
        Matcher single = SINGLE_ACREAGE.matcher(f);
        if (single.find()) {
            String op = single.group(1) == null ? "" : single.group(1).trim();
            BigDecimal value = BigDecimal.valueOf(parseDecimal(single.group(2))).setScale(2, RoundingMode.HALF_UP)
                    .stripTrailingZeros();
            if (value.compareTo(BigDecimal.ZERO) <= 0) {
                return new AcreageBounds(null, null, null);
            }
            if (op.equals("duoi") || op.equals("toi da") || op.equals("nho hon") || op.equals("<=") || op.equals("<")) {
                return new AcreageBounds(null, value, value);
            }
            if (op.equals("tren") || op.equals("tu") || op.equals("toi thieu") || op.equals(">=") || op.equals(">")) {
                return new AcreageBounds(value, null, value);
            }
            return new AcreageBounds(null, null, value);
        }
        return new AcreageBounds(null, null, null);
    }

    private Project matchProject(String f, List<Project> projects) {
        if (projects == null || projects.isEmpty()) {
            return null;
        }
        List<Project> sorted = new ArrayList<>(projects);
        sorted.sort(Comparator.comparingInt((Project p) -> fold(p.getName()).length()).reversed());
        for (Project p : sorted) {
            String name = fold(p.getName());
            if (name.length() < 3) {
                continue;
            }
            String compact = name.replace("-", " ").replaceAll("\\s+", " ").trim();
            String fCompact = f.replace("-", " ").replaceAll("\\s+", " ").trim();
            if (containsWord(fCompact, compact)) {
                return p;
            }
            if (compact.equals("sai gon avenue") && containsWord(fCompact, "sga")) {
                return p;
            }
            if (compact.equals("saigon asiana") && containsWord(fCompact, "sai gon asiana")) {
                return p;
            }
            if (compact.equals("kingdom 101") && containsWord(fCompact, "kingdom")) {
                return p;
            }
            if (compact.equals("akari city") && containsWord(fCompact, "akari")) {
                return p;
            }
            if (compact.equals("empire city") && containsWord(fCompact, "empire city")) {
                return p;
            }
            if (compact.equals("hado centrosa") && containsWord(fCompact, "hado")) {
                return p;
            }
        }
        return null;
    }

    private District matchDistrict(String f, List<District> districts, List<Province> provinces) {
        if (districts == null || districts.isEmpty()) {
            return null;
        }
        Integer hcmId = provinces.stream()
                .filter(p -> fold(p.getName()).contains("ho chi minh"))
                .map(Province::getId)
                .findFirst().orElse(null);

        // Bắt nhanh dạng "q10", "q.10", "q 6"
        Matcher shortDist = SHORT_DISTRICT_PATTERN.matcher(f);
        if (shortDist.find()) {
            String num = shortDist.group(1);
            District found = districts.stream()
                    .filter(d -> fold(d.getName()).equals(num) || fold(d.getName()).equals("quan " + num)
                            || fold(fullDistrictName(d)).equals("quan " + num))
                    .sorted(Comparator.comparingInt(d -> (hcmId != null && hcmId.equals(d.getProvinceId())) ? 0 : 1))
                    .findFirst().orElse(null);
            if (found != null) {
                return found;
            }
        }

        List<District> sorted = new ArrayList<>(districts);
        sorted.sort(Comparator.comparingInt((District d) -> fold(fullDistrictName(d)).length()).reversed()
                .thenComparingInt(d -> (hcmId != null && hcmId.equals(d.getProvinceId())) ? 0 : 1));
        for (District d : sorted) {
            String full = fold(fullDistrictName(d));
            String rawName = fold(d.getName());
            if (full.length() >= 4 && containsWord(f, full)) {
                return d;
            }
            if (rawName.length() >= 5 && !rawName.matches("\\d+") && containsWord(f, rawName)) {
                return d;
            }
        }
        return null;
    }

    private Province matchProvince(String f, List<Province> provinces) {
        if (provinces == null || provinces.isEmpty()) {
            return null;
        }
        if (containsWord(f, "tphcm") || containsWord(f, "tp hcm") || containsWord(f, "tp.hcm")
                || containsWord(f, "hcm") || containsWord(f, "sai gon") || containsWord(f, "saigon")) {
            return provinces.stream()
                    .filter(p -> fold(p.getName()).contains("ho chi minh"))
                    .findFirst().orElse(null);
        }
        if (containsWord(f, "hn") || containsWord(f, "ha noi")) {
            return provinces.stream()
                    .filter(p -> fold(p.getName()).contains("ha noi"))
                    .findFirst().orElse(null);
        }
        List<Province> sorted = new ArrayList<>(provinces);
        sorted.sort(Comparator.comparingInt((Province p) -> fold(p.getName()).length()).reversed());
        for (Province p : sorted) {
            String name = fold(p.getName());
            if (name.length() >= 4 && containsWord(f, name)) {
                return p;
            }
        }
        return null;
    }

    private String extractAddress(String rawText, Project project, District district, Province province) {
        Matcher label = ADDRESS_LINE_PATTERN.matcher(rawText);
        if (label.find()) {
            return label.group(1).trim();
        }
        Matcher street = STREET_NUMBER_PATTERN.matcher(rawText);
        if (street.find()) {
            String candidate = street.group(1).trim();
            if (!fold(candidate).matches("\\d+\\s*(pn|wc|ty|trieu|tr|m2|m²|tang).*")) {
                return candidate;
            }
        }
        List<String> parts = new ArrayList<>();
        if (project != null && project.getName() != null) {
            parts.add(project.getName());
        }
        if (district != null) {
            parts.add(fullDistrictName(district));
        }
        if (province != null) {
            parts.add(province.getName());
        }
        return String.join(", ", parts);
    }

    private String buildTitle(Integer request, Integer type, Integer bedroom, BigDecimal acreage,
                              String projectName, String districtName) {
        StringBuilder sb = new StringBuilder();
        if (isRent(request)) {
            sb.append("Cho thuê ");
        } else if (request != null && request == 2) {
            sb.append("Cần mua ");
        } else {
            sb.append("Bán ");
        }
        String typeLabel = TYPE_LABELS.getOrDefault(type, "bất động sản").toLowerCase(VI);
        if (type != null && type == 2) {
            typeLabel = "căn hộ";
        }
        sb.append(typeLabel);
        if (bedroom != null && bedroom > 0) {
            sb.append(" ").append(bedroom).append("PN");
        }
        if (projectName != null && !projectName.isBlank()) {
            sb.append(" ").append(projectName.trim());
        } else if (districtName != null && !districtName.isBlank()) {
            sb.append(" ").append(districtName.trim());
        }
        if (acreage != null && acreage.compareTo(BigDecimal.ZERO) > 0) {
            sb.append(", ").append(formatDecimal(acreage)).append(" m²");
        }
        return sb.toString().trim();
    }

    private String buildDescription(Integer request, Integer type, String projectName, String address,
                                    String districtName, String provinceName, Long price, Long priceRent,
                                    BigDecimal acreage, Integer bedroom, Integer bath, Integer direction,
                                    Integer furniture, String notes) {
        List<String> lines = new ArrayList<>();
        String deal = REQUEST_LABELS.getOrDefault(request, "Giao dịch");
        String typeName = TYPE_LABELS.getOrDefault(type, "bất động sản").toLowerCase(VI);
        StringBuilder intro = new StringBuilder(deal).append(" ").append(typeName);
        if (projectName != null && !projectName.isBlank()) {
            intro.append(" tại dự án ").append(projectName.trim());
        }
        if (address != null && !address.isBlank()) {
            intro.append(", địa chỉ: ").append(address.trim());
        } else if (districtName != null || provinceName != null) {
            intro.append(", khu vực ").append(String.join(", ",
                    List.of(districtName == null ? "" : districtName, provinceName == null ? "" : provinceName)
                            .stream().filter(s -> !s.isBlank()).toList()));
        }
        lines.add(intro.append(".").toString());

        List<String> specs = new ArrayList<>();
        if (acreage != null && acreage.compareTo(BigDecimal.ZERO) > 0) {
            specs.add("- Diện tích: " + formatDecimal(acreage) + " m²");
        }
        if (bedroom != null && bedroom > 0) {
            specs.add("- Số phòng ngủ: " + bedroom + " PN");
        }
        if (bath != null && bath > 0) {
            specs.add("- Số phòng vệ sinh: " + bath + " WC");
        }
        if (direction != null && DIRECTION_LABELS.containsKey(direction)) {
            specs.add("- Hướng: " + DIRECTION_LABELS.get(direction));
        }
        if (furniture != null && FURNITURE_LABELS.containsKey(furniture) && furniture != 3) {
            specs.add("- Nội thất: " + FURNITURE_LABELS.get(furniture));
        }
        long activePrice = isRent(request) ? (priceRent == null ? 0 : priceRent) : (price == null ? 0 : price);
        if (activePrice > 0) {
            specs.add("- Giá " + (isRent(request) ? "thuê: " + formatMoney(activePrice) + "/tháng" : "bán: " + formatMoney(activePrice)));
        }
        if (!specs.isEmpty()) {
            lines.add("Thông tin chi tiết:");
            lines.addAll(specs);
        }
        if (notes != null && !notes.isBlank()) {
            lines.add("Ghi chú từ người đăng: " + notes.trim());
        }
        lines.add("Liên hệ qua Home24h để đặt lịch xem thực tế và trao đổi chi tiết.");
        return String.join("\n", lines);
    }

    private static boolean containsWord(String text, String needle) {
        if (text == null || needle == null || needle.isEmpty()) {
            return false;
        }
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(needle) + "(?![a-z0-9])").matcher(text).find();
    }

    private static boolean isBillionUnit(String unit) {
        return "ty".equals(unit) || "ti".equals(unit);
    }

    private static double parseDecimal(String raw) {
        return Double.parseDouble(raw.replace(',', '.'));
    }

    private static String formatDecimal(BigDecimal value) {
        return NumberFormat.getNumberInstance(VI).format(value.stripTrailingZeros());
    }

    private static Province findProvince(List<Province> list, Integer id) {
        if (id == null) return null;
        return list.stream().filter(p -> id.equals(p.getId())).findFirst().orElse(null);
    }

    private static District findDistrict(List<District> list, Integer id) {
        if (id == null) return null;
        return list.stream().filter(d -> id.equals(d.getId())).findFirst().orElse(null);
    }

    private static Project findProject(List<Project> list, Integer id) {
        if (id == null) return null;
        return list.stream().filter(p -> id.equals(p.getId())).findFirst().orElse(null);
    }

    private static Integer toInt(Object o) {
        if (o instanceof Number n) return n.intValue();
        if (o instanceof String s && s.matches("-?\\d+")) return Integer.parseInt(s);
        return null;
    }

    private static Long toLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        if (o instanceof String s && s.matches("-?\\d+")) return Long.parseLong(s);
        return null;
    }

    private static BigDecimal toDecimal(Object o) {
        if (o instanceof BigDecimal b) return b;
        if (o instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        if (o instanceof String s) {
            try { return new BigDecimal(s); } catch (NumberFormatException ignored) { return null; }
        }
        return null;
    }
}
