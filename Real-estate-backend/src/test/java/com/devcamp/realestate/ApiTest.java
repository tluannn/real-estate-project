package com.devcamp.realestate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.devcamp.realestate.entity.*;
import com.devcamp.realestate.repository.*;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {

    @Autowired MockMvc mvc;
    @Autowired EmployeeRepository employees;
    @Autowired CustomerRepository customers;
    @Autowired RealEstateRepository realEstates;
    @Autowired OrderRepository orders;
    @Autowired ProvinceRepository provinces;
    @Autowired DistrictRepository districts;
    @Autowired PasswordEncoder encoder;

    Province province;
    District district;

    @BeforeEach
    void setUp() {
        orders.deleteAll();
        realEstates.deleteAll();
        customers.deleteAll();
        employees.deleteAll();
        districts.deleteAll();
        provinces.deleteAll();
        employee("robert", -1, "Y");
        employee("janet", 1, "Y");
        employee("hieuhn", -1, "N");
        province = new Province();
        province.setName("Hồ Chí Minh");
        province = provinces.save(province);
        district = new District();
        district.setName("Bình Tân");
        district.setPrefix("Quận");
        district.setProvinceId(province.getId());
        district = districts.save(district);
    }

    @Test
    void adminApiCanDangNhapVaDungQuyen() throws Exception {
        mvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
        String staff = login("janet");
        mvc.perform(auth(get("/api/customers"), staff)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/employees"), staff)).andExpect(status().isForbidden());
        mvc.perform(auth(delete("/api/provinces/" + province.getId()), staff)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/auth/login"), "{\"username\":\"hieuhn\",\"password\":\"1234\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/auth/login"), "{\"username\":\"robert\",\"password\":\"sai\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void khoaTaiKhoanThiTokenCuHetHieuLuc() throws Exception {
        String staff = login("janet");
        Employee e = employees.findFirstByUsername("janet").orElseThrow();
        e.setActivated("N");
        employees.save(e);
        mvc.perform(auth(get("/api/customers"), staff)).andExpect(status().isUnauthorized());
    }

    @Test
    void matKhauKhongBaoGioTraVeVaDeTrongThiGiuNguyen() throws Exception {
        String admin = login("robert");
        Employee e = employees.findFirstByUsername("janet").orElseThrow();
        mvc.perform(auth(json(put("/api/employees/" + e.getId()), "{\"city\":\"Huế\",\"password\":\"\"}"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Huế"))
                .andExpect(jsonPath("$.lastName").value("Test"))
                .andExpect(jsonPath("$.password").doesNotExist());
        login("janet");
        mvc.perform(auth(get("/api/employees").param("password", "x"), admin)).andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void crudTimKiemPhanTrangVaChanXoaKhiDangDuocDung() throws Exception {
        String admin = login("robert");
        for (int i = 1; i <= 3; i++) {
            mvc.perform(auth(json(post("/api/utilities"), "{\"name\":\"Hồ bơi " + i + "\"}"), admin)).andExpect(status().isCreated());
        }
        mvc.perform(auth(get("/api/utilities").param("q", "Hồ bơi").param("size", "2").param("sort", "name,asc"), admin))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Hồ bơi 1"))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(auth(get("/api/utilities").param("q", "%"), admin)).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(auth(json(post("/api/utilities"), "{\"name\":\"\"}"), admin))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        mvc.perform(auth(delete("/api/provinces/" + province.getId()), admin)).andExpect(status().isConflict());
        mvc.perform(auth(delete("/api/districts/" + district.getId()), admin)).andExpect(status().isNoContent());
        mvc.perform(auth(delete("/api/provinces/" + province.getId()), admin)).andExpect(status().isNoContent());
    }

    @Test
    void locGiaTheoNhuCauVaXepTinThoaThuanCuoiCung() throws Exception {
        listing(0, 3_000_000_000L, 0, 1);
        listing(0, 0L, 0, 1);
        listing(0, 2_000_000_000L, 0, 1);
        listing(3, 0L, 9_000_000, 1);
        listing(0, 1_000_000_000L, 0, 0); // chờ duyệt, không được hiện
        mvc.perform(get("/api/public/realestates").param("request", "0").param("sort", "price_asc"))
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].price").value(2_000_000_000L))
                .andExpect(jsonPath("$.content[2].price").value(0));
        mvc.perform(get("/api/public/realestates").param("request", "0").param("maxPrice", "2500000000"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/public/realestates").param("request", "3").param("maxPrice", "10000000"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void khachDangTinPhaiChoDuyetVaChiSuaTinCuaMinh() throws Exception {
        String a = register("0900000001");
        String b = register("0900000002");
        String body = "{\"title\":\"Bán nhà\",\"type\":1,\"request\":0,\"provinceId\":" + province.getId() + ",\"districtId\":"
                + district.getId() + ",\"address\":\"1 Lê Lợi\",\"price\":2000000000,\"acreage\":50,\"status\":1}";
        String res = mvc.perform(auth(json(post("/api/account/listings"), body), a)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(0)).andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(res, "$.id");
        mvc.perform(get("/api/public/realestates/" + id)).andExpect(status().isNotFound());
        mvc.perform(auth(json(put("/api/account/listings/" + id), body), b)).andExpect(status().isNotFound());
        mvc.perform(auth(json(put("/api/realestates/" + id), "{\"status\":1}"), a)).andExpect(status().isForbidden());
        mvc.perform(auth(json(put("/api/realestates/" + id), "{\"status\":1}"), login("janet"))).andExpect(status().isOk());
        mvc.perform(get("/api/public/realestates/" + id)).andExpect(jsonPath("$.district").value("Quận Bình Tân"))
                .andExpect(jsonPath("$.viewNum").value(1));
        // Tin đã giao dịch: không ẩn, không sửa được nữa
        mvc.perform(auth(json(put("/api/realestates/" + id), "{\"status\":3}"), login("janet"))).andExpect(status().isOk());
        mvc.perform(auth(put("/api/account/listings/" + id + "/hide"), a)).andExpect(status().isConflict());
        mvc.perform(auth(json(put("/api/account/listings/" + id), body), a)).andExpect(status().isConflict());
        mvc.perform(json(post("/api/auth/customer/register"),
                "{\"fullName\":\"X\",\"mobile\":\"0900000001\",\"password\":\"123456\"}")).andExpect(status().isConflict());
    }

    @Test
    void datHang() throws Exception {
        RealEstate r = listing(3, 0L, 9_000_000, 1);
        String token = register("0900000003");
        String day = LocalDate.now().plusDays(1).toString();
        String base = "{\"realestateId\":" + r.getId() + ",\"fullName\":\"Lan\",\"phone\":\"0912345678\",";
        mvc.perform(json(post("/api/public/orders"), base + "\"orderType\":0,\"visitDate\":\"" + day + "\"}")).andExpect(status().isCreated());
        mvc.perform(json(post("/api/public/orders"), base + "\"orderType\":0}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/public/orders"), base + "\"orderType\":1}")).andExpect(status().isBadRequest());
        mvc.perform(auth(json(post("/api/public/orders"), base + "\"orderType\":2}"), token)).andExpect(status().isCreated());
        String mine = mvc.perform(auth(get("/api/account/orders"), token)).andExpect(jsonPath("$", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(mine, "$[0].id");
        mvc.perform(auth(put("/api/account/orders/" + id + "/cancel"), token)).andExpect(status().isNoContent());
        mvc.perform(auth(put("/api/account/orders/" + id + "/cancel"), token)).andExpect(status().isConflict());
        mvc.perform(auth(delete("/api/realestates/" + r.getId()), login("robert"))).andExpect(status().isConflict());
        mvc.perform(auth(get("/api/dashboard"), login("janet"))).andExpect(jsonPath("$.orders").value(2));
        // Tin "Cần mua" không đặt mua được, tin "Cần bán" thì được
        String buy = ",\"fullName\":\"Lan\",\"phone\":\"0912345678\",\"orderType\":1}";
        mvc.perform(json(post("/api/public/orders"), "{\"realestateId\":" + listing(2, 1_000_000_000L, 0, 1).getId() + buy))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/public/orders"), "{\"realestateId\":" + listing(0, 1_000_000_000L, 0, 1).getId() + buy))
                .andExpect(status().isCreated());
        // Không xoá được nhân viên đang phụ trách đơn
        Integer janet = employees.findFirstByUsername("janet").orElseThrow().getId();
        mvc.perform(auth(json(put("/api/orders/" + id), "{\"handledBy\":" + janet + "}"), login("robert"))).andExpect(status().isOk());
        mvc.perform(auth(delete("/api/employees/" + janet), login("robert"))).andExpect(status().isConflict());
    }

    @Test
    void chiNhanAnhThat() throws Exception {
        String token = register("0900000004");
        mvc.perform(auth(multipart("/api/uploads").file(new MockMultipartFile("file", "a.jpg", "image/jpeg", "<script>".getBytes())), token))
                .andExpect(status().isBadRequest());
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", out);
        String res = mvc.perform(auth(multipart("/api/uploads").file(new MockMultipartFile("file", "a.txt", "text/plain", out.toByteArray())), token))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(get("/uploads/" + JsonPath.read(res, "$.name"))).andExpect(status().isOk());
    }

    private void employee(String username, int level, String activated) {
        Employee e = new Employee();
        e.setFirstName("A");
        e.setLastName("Test");
        e.setUsername(username);
        e.setPassword(encoder.encode("1234"));
        e.setUserLevel(level);
        e.setActivated(activated);
        employees.save(e);
    }

    private RealEstate listing(int request, Long price, int rent, int status) {
        RealEstate r = new RealEstate();
        r.setAddress("Test");
        r.setType(2);
        r.setRequest(request);
        r.setPrice(price);
        r.setPriceRent(rent);
        r.setAcreage(BigDecimal.TEN);
        r.setDistrictId(district.getId());
        r.setStatus(status);
        return realEstates.save(r);
    }

    private String login(String username) throws Exception {
        return token(mvc.perform(json(post("/api/auth/login"), "{\"username\":\"" + username + "\",\"password\":\"1234\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String register(String mobile) throws Exception {
        return token(mvc.perform(json(post("/api/auth/customer/register"),
                        "{\"fullName\":\"Khách\",\"mobile\":\"" + mobile + "\",\"password\":\"123456\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private static String token(String body) {
        return JsonPath.read(body, "$.token");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static <B extends org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder<B>> B auth(B b, String token) {
        return b.header("Authorization", "Bearer " + token);
    }
}
