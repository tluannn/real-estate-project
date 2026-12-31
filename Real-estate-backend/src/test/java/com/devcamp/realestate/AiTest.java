package com.devcamp.realestate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.devcamp.realestate.dto.AiListingParseResponse;
import com.devcamp.realestate.dto.AiSearchResponse;
import com.devcamp.realestate.entity.Customer;
import com.devcamp.realestate.entity.District;
import com.devcamp.realestate.entity.Employee;
import com.devcamp.realestate.entity.Project;
import com.devcamp.realestate.entity.Province;
import com.devcamp.realestate.entity.RealEstate;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.CustomerRepository;
import com.devcamp.realestate.repository.DistrictRepository;
import com.devcamp.realestate.repository.EmployeeRepository;
import com.devcamp.realestate.repository.OrderRepository;
import com.devcamp.realestate.repository.ProjectRepository;
import com.devcamp.realestate.repository.ProvinceRepository;
import com.devcamp.realestate.repository.RealEstateRepository;
import com.devcamp.realestate.service.AiRateLimiter;
import com.devcamp.realestate.service.GeminiClient;
import com.devcamp.realestate.service.VietnameseListingParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired VietnameseListingParser parser;
    @Autowired ProvinceRepository provinces;
    @Autowired DistrictRepository districts;
    @Autowired ProjectRepository projects;
    @Autowired RealEstateRepository realEstates;
    @Autowired OrderRepository orders;
    @Autowired CustomerRepository customers;
    @Autowired EmployeeRepository employees;
    @Autowired PasswordEncoder encoder;

    @MockitoBean GeminiClient geminiClient;

    Province hcm;
    District q10;
    District thuDuc;
    Project kingdom;

    @BeforeEach
    void setUp() {
        orders.deleteAll();
        realEstates.deleteAll();
        projects.deleteAll();
        districts.deleteAll();
        provinces.deleteAll();
        customers.deleteAll();
        employees.deleteAll();

        hcm = new Province();
        hcm.setName("Hồ Chí Minh");
        hcm = provinces.save(hcm);

        q10 = new District();
        q10.setName("10");
        q10.setPrefix("Quận");
        q10.setProvinceId(hcm.getId());
        q10 = districts.save(q10);

        thuDuc = new District();
        thuDuc.setName("Thủ Đức");
        thuDuc.setPrefix("Quận");
        thuDuc.setProvinceId(hcm.getId());
        thuDuc = districts.save(thuDuc);

        kingdom = new Project();
        kingdom.setName("KINGDOM 101");
        kingdom.setProvinceId(hcm.getId());
        kingdom.setDistrictId(q10.getId());
        kingdom.setNumApartment(100);
        kingdom.setInvestor(1);
        kingdom.setUtilities("");
        kingdom.setRegionLink("");
        kingdom = projects.save(kingdom);

        Customer c = new Customer();
        c.setContactName("Minh");
        c.setEmail("minh@example.com");
        c.setMobile("0901234567");
        c.setPassword(encoder.encode("123456"));
        customers.save(c);

        Employee e = new Employee();
        e.setUsername("staff1");
        e.setPassword(encoder.encode("1234"));
        e.setFirstName("An");
        e.setLastName("Le");
        e.setUserLevel(1);
        e.setActivated("Y");
        employees.save(e);

        when(geminiClient.isConfigured()).thenReturn(false);
    }

    @Test
    void parserHieuCauTimKiemTiengVietTuNhien() {
        AiSearchResponse sale = parser.parseSearch(
                "tìm căn hộ 2 phòng ngủ Quận 10 dưới 6 tỷ hướng Đông Nam từ 65m2",
                List.of(hcm), List.of(q10, thuDuc), List.of(kingdom));
        assertThat(sale.mode()).isEqualTo("fallback");
        assertThat(sale.filters())
                .containsEntry("request", 0)
                .containsEntry("type", 2)
                .containsEntry("districtId", q10.getId())
                .containsEntry("provinceId", hcm.getId())
                .containsEntry("bedroom", 2)
                .containsEntry("direction", 7)
                .containsEntry("maxPrice", 6_000_000_000L);
        assertThat((BigDecimal) sale.filters().get("minAcreage")).isEqualByComparingTo("65");

        AiSearchResponse rent = parser.parseSearch(
                "thuê căn hộ Thủ Đức 8 đến 12 triệu",
                List.of(hcm), List.of(q10, thuDuc), List.of(kingdom));
        assertThat(rent.filters())
                .containsEntry("request", 3)
                .containsEntry("districtId", thuDuc.getId())
                .containsEntry("minPrice", 8_000_000L)
                .containsEntry("maxPrice", 12_000_000L);
    }

    @Test
    void parserBocTachTinRaoVaPhatHienMauThuan() {
        String raw = "Cho thuê căn hộ 2PN dự án Kingdom 101, 77 m2, 2 WC, hướng Đông Nam, full nội thất, giá 16 triệu/tháng. Địa chỉ: 334 Tô Hiến Thành, P.14, Q.10.";
        AiListingParseResponse parsed = parser.parseListing(
                raw, List.of(hcm), List.of(q10, thuDuc), List.of(kingdom));
        assertThat(parsed.request()).isEqualTo(3);
        assertThat(parsed.type()).isEqualTo(2);
        assertThat(parsed.projectId()).isEqualTo(kingdom.getId());
        assertThat(parsed.districtId()).isEqualTo(q10.getId());
        assertThat(parsed.priceRent()).isEqualTo(16_000_000L);
        assertThat(parsed.price()).isNull();
        assertThat(parsed.bedroom()).isEqualTo(2);
        assertThat(parsed.bath()).isEqualTo(2);
        assertThat(parsed.direction()).isEqualTo(7);
        assertThat(parsed.furnitureType()).isEqualTo(1);
        assertThat(parsed.acreage()).isEqualByComparingTo("77");
        assertThat(parsed.description()).contains("KINGDOM 101");

        List<String> conflicts = parser.checkConsistency(
                "Cho thuê căn 2PN full nội thất giá ưu đãi 15 triệu",
                0, 4_000_000_000L, 0L, 3, 0, BigDecimal.ZERO);
        assertThat(conflicts).hasSizeGreaterThanOrEqualTo(4);
    }

    @Test
    void publicAiSearchHoatDongVaValidateInput() throws Exception {
        mvc.perform(post("/api/public/ai/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/public/ai/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"Căn hộ 2PN Kingdom 101 dưới 6 tỷ hướng Đông Nam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("fallback"))
                .andExpect(jsonPath("$.filters.projectId").value(kingdom.getId()))
                .andExpect(jsonPath("$.filters.maxPrice").value(6_000_000_000L))
                .andExpect(jsonPath("$.filters.direction").value(7))
                .andExpect(jsonPath("$.chips").isArray());
    }

    @Test
    void publicAiSearchKiemChungKetQuaGeminiVaLoaiBoIdAo() throws Exception {
        when(geminiClient.isConfigured()).thenReturn(true);
        String fakeGeminiJson = """
                {
                  "request": 0,
                  "type": 2,
                  "projectId": 999999,
                  "districtId": %d,
                  "maxPrice": 5500000000,
                  "bedroom": 2,
                  "summary": "Tìm căn hộ 2 phòng ngủ Quận 10 dưới 5,5 tỷ."
                }
                """.formatted(q10.getId());
        when(geminiClient.generateJson(anyString(), anyString()))
                .thenReturn(Optional.of(mapper.readTree(fakeGeminiJson)));

        mvc.perform(post("/api/public/ai/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"căn 2pn q10 dưới 5.5 tỷ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ai"))
                .andExpect(jsonPath("$.filters.projectId").doesNotExist())
                .andExpect(jsonPath("$.filters.districtId").value(q10.getId()))
                .andExpect(jsonPath("$.filters.provinceId").value(hcm.getId()))
                .andExpect(jsonPath("$.filters.maxPrice").value(5_500_000_000L))
                .andExpect(jsonPath("$.summary").value("Tìm căn hộ 2 phòng ngủ Quận 10 dưới 5,5 tỷ."));
    }

    @Test
    void listingAiYeuCauDangNhapVaHoTroKhachHangLanNhanVien() throws Exception {
        mvc.perform(post("/api/ai/listing/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rawText\":\"Bán căn hộ 2PN\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ai/listing/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"request\":0,\"type\":2}"))
                .andExpect(status().isUnauthorized());

        String customerToken = login("/api/auth/customer/login", "{\"username\":\"minh@example.com\",\"password\":\"123456\"}");
        mvc.perform(post("/api/ai/listing/parse")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rawText\":\"Cho thuê căn hộ 2PN Thủ Đức giá 10 triệu/tháng 62 m2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.request").value(3))
                .andExpect(jsonPath("$.priceRent").value(10_000_000L))
                .andExpect(jsonPath("$.districtId").value(thuDuc.getId()));

        String staffToken = login("/api/auth/login", "{\"username\":\"staff1\",\"password\":\"1234\"}");
        mvc.perform(post("/api/ai/listing/draft")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"request\":0,\"type\":2,\"projectId\":" + kingdom.getId()
                                + ",\"price\":6000000000,\"acreage\":77,\"bedroom\":2,\"direction\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.description").isNotEmpty());
    }

    @Test
    void rateLimiterChanKhiVuotNguong() {
        AiRateLimiter limiter = new AiRateLimiter(2);
        limiter.check("ip:1");
        limiter.check("ip:1");
        assertThatThrownBy(() -> limiter.check("ip:1"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("quá nhanh");
        // Khóa khác không bị ảnh hưởng.
        limiter.check("ip:2");
    }

    @Test
    void publicAiChatChaoHoiTimTinThatVaDanhGiaKhongTangLuotXem() throws Exception {
        RealEstate r = new RealEstate();
        r.setTitle("Cho thuê căn 2PN full nội thất giá ưu đãi 15 triệu");
        r.setType(2);
        r.setRequest(0);
        r.setProvinceId(hcm.getId());
        r.setDistrictId(q10.getId());
        r.setProjectId(kingdom.getId());
        r.setAddress("334 Tô Hiến Thành, P.14, Q.10");
        r.setPrice(5_500_000_000L);
        r.setAcreage(new BigDecimal("77"));
        r.setBedroom(3);
        r.setDirection(7);
        r.setFurnitureType(0);
        r.setViewNum(10);
        r.setStatus(1);
        r = realEstates.save(r);

        // A: Lời chào trả tổng số tin thật.
        mvc.perform(post("/api/public/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Xin chào\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("fallback"))
                .andExpect(jsonPath("$.reply").value(org.hamcrest.Matchers.containsString("1 tin đang hiển thị")));

        // B: Tìm tin thật trả về ListingCard khớp từ DB.
        mvc.perform(post("/api/public/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Căn hộ Quận 10 dưới 6 tỷ hướng Đông Nam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.listings[0].id").value(r.getId()))
                .andExpect(jsonPath("$.filters.districtId").value(q10.getId()));

        // C: Đánh giá tin đang xem phát hiện mâu thuẫn & KHÔNG tăng view_num.
        mvc.perform(post("/api/public/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Đánh giá tin này\",\"listingId\":" + r.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value(org.hamcrest.Matchers.containsString("Đánh giá nhanh tin #" + r.getId())))
                .andExpect(jsonPath("$.listings[0].id").value(r.getId()));

        assertThat(realEstates.findById(r.getId()).orElseThrow().getViewNum()).isEqualTo(10);

        // D: Gemini mode cho chat.
        when(geminiClient.isConfigured()).thenReturn(true);
        when(geminiClient.generateJson(anyString(), anyString()))
                .thenReturn(Optional.of(mapper.readTree("{\"reply\":\"Tin này có mâu thuẫn giữa tiêu đề và thông số.\"}")));
        mvc.perform(post("/api/public/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Nhận xét căn này\",\"listingId\":" + r.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ai"))
                .andExpect(jsonPath("$.reply").value("Tin này có mâu thuẫn giữa tiêu đề và thông số."));
    }

    private String login(String url, String body) throws Exception {
        String response = mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }
}
