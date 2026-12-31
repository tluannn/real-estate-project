package com.devcamp.realestate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.devcamp.realestate.entity.*;
import com.devcamp.realestate.exception.GlobalExceptionHandler;
import com.devcamp.realestate.repository.*;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {

    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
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
        mvc.perform(auth(get("/api/employees/options"), staff)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNumber()).andExpect(jsonPath("$[0].name").isString())
                .andExpect(jsonPath("$[0].length()").value(2));
        mvc.perform(auth(delete("/api/provinces/" + province.getId()), staff)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/auth/login"), "{\"username\":\"hieuhn\",\"password\":\"1234\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/auth/login"), "{\"username\":\"robert\",\"password\":\"sai\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void homeSellerChiXoaTinCuaMinh() throws Exception {
        String staff = login("janet");
        String admin = login("robert");
        Integer staffId = employees.findFirstByUsername("janet").orElseThrow().getId();
        Integer adminId = employees.findFirstByUsername("robert").orElseThrow().getId();
        String url = "/api/realestates";
        String body = "{\"address\":\"12 Lê Lợi\",\"request\":0,\"createBy\":99999}";
        String own = mvc.perform(auth(json(post(url), body), staff)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.createBy").value(staffId)).andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(own, "$.id");
        mvc.perform(auth(delete(url + "/" + id), staff)).andExpect(status().isNoContent());
        assertThat(realEstates.existsById(id)).isFalse();

        String other = mvc.perform(auth(json(post(url), body), admin)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.createBy").value(adminId)).andReturn().getResponse().getContentAsString();
        String path = url + "/" + JsonPath.read(other, "$.id");
        mvc.perform(auth(json(put(path), "{\"createBy\":" + staffId + "}"), staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.createBy").value(adminId));
        mvc.perform(auth(delete(path), staff)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Bạn chỉ được xoá tin do chính mình tạo"));
        mvc.perform(auth(delete(path), admin)).andExpect(status().isNoContent());

        String linked = mvc.perform(auth(json(post(url), body), staff)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer linkedId = JsonPath.read(linked, "$.id");
        String order = "{\"realestateId\":" + linkedId + ",\"fullName\":\"Lan\",\"phone\":\"0912345678\",\"orderType\":1}";
        mvc.perform(json(post("/api/public/orders"), order)).andExpect(status().isCreated());
        mvc.perform(auth(delete(url + "/" + linkedId), staff)).andExpect(status().isConflict());
        mvc.perform(auth(delete(url + "/" + linkedId), admin)).andExpect(status().isConflict());
        mvc.perform(auth(get(url + "/" + linkedId), staff)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orders").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.customer").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.project").doesNotHaveJsonPath());
    }

    @Test
    @Transactional
    void quanHeHaiChieuTheoKhoaNgoai() {
        Ward ward = new Ward();
        ward.setName("An Lạc");
        ward.setDistrictId(district.getId());
        em.persist(ward);
        Project project = new Project();
        project.setName("Dự án mẫu");
        em.persist(project);
        Customer customer = customers.save(new Customer());
        Employee employee = employees.findFirstByUsername("janet").orElseThrow();
        RealEstate listing = listing(0, 100L, 0, 1);
        listing.setCustomerId(customer.getId());
        listing.setProjectId(project.getId());
        Order order = new Order();
        order.setRealestateId(listing.getId());
        order.setCustomerId(customer.getId());
        order.setHandledBy(employee.getId());
        order.setFullName("Minh Anh");
        order.setPhone("0900000033");
        em.persist(order);
        em.flush();
        em.clear();

        Ward w = em.find(Ward.class, ward.getId());
        District d = w.getDistrict();
        assertThat(d.getWards()).contains(w);
        assertThat(d.getProvince().getDistricts()).contains(d);
        Order saved = em.find(Order.class, order.getId());
        RealEstate r = saved.getRealEstate();
        assertThat(r.getOrders()).contains(saved);
        assertThat(r.getProject().getRealEstates()).contains(r);
        assertThat(r.getCustomer().getRealEstates()).contains(r);
        assertThat(saved.getCustomer().getOrders()).contains(saved);
        assertThat(saved.getHandler().getHandledOrders()).contains(saved);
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
    void kiemTraKhoangGiaVaDuLieuBoLoc() throws Exception {
        String url = "/api/public/realestates";
        RealEstate rent = listing(3, 100L, 9_000_000, 1);
        rent.setBath(2);
        rent.setLegalDoc(7);
        realEstates.save(rent);
        listing(0, 0L, 0, 1);
        RealEstate pending = listing(0, 10L, 0, 0);
        pending.setBath(3);
        pending.setLegalDoc(9);
        realEstates.save(pending);
        mvc.perform(get("/api/public/stats")).andExpect(jsonPath("$.baths", hasSize(1)))
                .andExpect(jsonPath("$.baths[0]").value(2)).andExpect(jsonPath("$.legalCodes", hasSize(1)))
                .andExpect(jsonPath("$.legalCodes[0]").value(7));
        mvc.perform(get(url).param("request", "3").param("minPrice", "9000000").param("maxPrice", "9000000")
                .param("bath", "2").param("legalDoc", "7")).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get(url).param("minPrice", "0")).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get(url).param("bath", "1")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(url).param("legalDoc", "9")).andExpect(jsonPath("$.totalElements").value(0));
        for (String field : List.of("minPrice", "maxPrice", "bath", "legalDoc")) {
            mvc.perform(get(url).param(field, "-1")).andExpect(status().isBadRequest());
        }
        mvc.perform(get(url).param("minPrice", "100").param("maxPrice", "99")).andExpect(status().isBadRequest());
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
        mvc.perform(auth(delete("/api/realestates/" + id), login("janet"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/public/realestates/" + id)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/account/listings/" + id), a)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Bán nhà"));
        mvc.perform(auth(get("/api/account/listings/" + id), b)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/account/listings/-1"), a)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/employees/options"), a)).andExpect(status().isForbidden());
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
        mvc.perform(auth(get("/api/account/orders"), token)).andExpect(jsonPath("$[0].handledBy").doesNotExist())
                .andExpect(jsonPath("$[0].listingTitle").isNotEmpty());
        mvc.perform(auth(get("/api/orders/" + id), login("robert"))).andExpect(jsonPath("$.handledBy").value(janet));
        mvc.perform(auth(delete("/api/employees/" + janet), login("robert"))).andExpect(status().isConflict());
    }

    @Test
    void suaDonMoiCuaMinh() throws Exception {
        RealEstate r = listing(0, 1_000_000_000L, 0, 1);
        String owner = register("0900000011");
        String other = register("0900000012");
        String data = "{\"fullName\":\"An\",\"phone\":\"0901111111\",\"orderType\":1}";
        mvc.perform(json(post("/api/public/orders"), data)).andExpect(status().isBadRequest());
        String created = mvc.perform(auth(json(post("/api/public/orders"),
                "{\"realestateId\":" + r.getId() + "," + data.substring(1)), owner))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String path = "/api/account/orders/" + JsonPath.read(created, "$.id");
        String visit = """
                {"fullName":"Mai","phone":"0902222222","email":"mai@example.org","orderType":0,
                 "message":"Buổi sáng","visitDate":"%s"}
                """.formatted(LocalDate.now().plusDays(2));
        mvc.perform(auth(json(put(path), "{\"realestateId\":999999," + data.substring(1)), owner))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(json(put(path), visit), other)).andExpect(status().isNotFound());
        mvc.perform(auth(json(put(path), visit), login("janet"))).andExpect(status().isForbidden());
        mvc.perform(auth(json(put(path), data.replace("0901111111", "123")), owner)).andExpect(status().isBadRequest());
        mvc.perform(auth(json(put(path), data.replace(":1}", ":0}")), owner)).andExpect(status().isBadRequest());
        mvc.perform(auth(json(put(path), data.replace(":1}", ":2}")), owner)).andExpect(status().isBadRequest());
        mvc.perform(auth(json(put(path), visit), owner)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/account/orders"), owner)).andExpect(jsonPath("$[0].fullName").value("Mai"))
                .andExpect(jsonPath("$[0].orderType").value(0)).andExpect(jsonPath("$[0].phone").value("0902222222"))
                .andExpect(jsonPath("$[0].email").value("mai@example.org")).andExpect(jsonPath("$[0].visitDate").isNotEmpty());
        mvc.perform(auth(put(path + "/cancel"), owner)).andExpect(status().isNoContent());
        mvc.perform(auth(json(put(path), data), owner)).andExpect(status().isConflict());
    }

    @Test
    void demLocTinVaKiemTraThamSo() throws Exception {
        mvc.perform(get("/api/public/realestates/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tham số 'id' không hợp lệ"));
        mvc.perform(get("/api/public/realestates").param("minPrice", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.minPrice").value("Giá trị không hợp lệ"));
        mvc.perform(get("/api/public/districts")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.provinceId").exists());
        mvc.perform(get("/api/public/wards")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.districtId").exists());
        register("0900000013");
        Integer customer = customers.findAll().get(0).getId();
        RealEstate r = listing(0, 100L, 0, 1);
        r.setCustomerId(customer);
        r.setAddress("Đất mặt đường Đa Kao");
        realEstates.save(r);
        listing(0, 200L, 0, 0);
        String staff = login("janet");
        mvc.perform(auth(get("/api/customers"), staff)).andExpect(jsonPath("$.content[0].realEstateCount").value(1));
        mvc.perform(auth(get("/api/realestates").param("customerId", customer.toString()), staff))
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(r.getId()));
        for (String word : List.of("Đa Kao", "da kao", "đất", "dat", "ĐƯỜNG", "duong")) {
            mvc.perform(get("/api/public/realestates").param("keyword", word))
                    .andExpect(jsonPath("$.totalElements").value(1));
        }
    }

    @Test
    void loiNhanVienBangTiengViet() throws Exception {
        mvc.perform(auth(json(post("/api/employees"), "{\"firstName\":\"\",\"lastName\":\"\",\"activated\":\"X\"}"), login("robert")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("Vui lòng nhập tên"))
                .andExpect(jsonPath("$.errors.lastName").value("Vui lòng nhập họ"))
                .andExpect(jsonPath("$.errors.activated").value("Trạng thái kích hoạt phải là Y hoặc N"));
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

    @Test
    void chanGiaTriSaiVaNhanGiaThueLon() throws Exception {
        String staff = login("janet");
        String url = "/api/realestates";
        for (String field : List.of("price\":-1", "priceMin\":-1", "priceRent\":-1", "acreage\":-1", "bedroom\":-1", "bath\":-1",
                "dtsxd\":-1", "clcl\":101", "status\":5", "request\":5", "direction\":8", "furnitureType\":4",
                "photo\":\"a.jpg,../b.jpg\"", "photo\":\"HTTPS://x.vn/a.jpg\"")) {
            mvc.perform(auth(json(post(url), "{\"address\":\"A\",\"" + field + "}"), staff)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors." + field.substring(0, field.indexOf('"'))).exists());
        }
        mvc.perform(auth(json(post(url), "{\"address\":\"A\",\"photo\":\"a.jpg,b.png\",\"priceRent\":3000000000}"), staff))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.priceRent").value(3_000_000_000L));
        mvc.perform(auth(json(post("/api/projects"), "{\"name\":\"P\",\"numApartment\":-1,\"numBlock\":-1}"), staff))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.numApartment").exists()).andExpect(jsonPath("$.errors.numBlock").exists());

        String customer = register("0900000021");
        String body = "{\"title\":\"Thuê\",\"type\":1,\"request\":3,\"provinceId\":" + province.getId() + ",\"districtId\":"
                + district.getId() + ",\"address\":\"1 Lê Lợi\",\"priceRent\":3000000000,\"acreage\":50";
        mvc.perform(auth(json(post("/api/account/listings"), body + "}"), customer)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.priceRent").value(3_000_000_000L));
        mvc.perform(auth(json(post("/api/account/listings"),
                        body.replace(":50", ":1000001") + ",\"direction\":8,\"furnitureType\":4,\"photo\":\"../a.jpg\"}"), customer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.acreage").exists()).andExpect(jsonPath("$.errors.direction").exists())
                .andExpect(jsonPath("$.errors.furnitureType").exists()).andExpect(jsonPath("$.errors.photo").exists());
    }

    @Test
    void phanBietLoiTrungVaLoiGiaTri() {
        assertThat(integrityStatus("Duplicate entry 'a' for key 'uk'")).isEqualTo(409);
        assertThat(integrityStatus("Data truncation: Out of range value for column 'bedroom' at row 1")).isEqualTo(400);
        assertThat(integrityStatus("Cannot add or update a child row: a foreign key constraint fails")).isEqualTo(400);
    }

    private static int integrityStatus(String message) {
        return new GlobalExceptionHandler()
                .handleIntegrity(new DataIntegrityViolationException("loi", new java.sql.SQLException(message))).getStatusCode().value();
    }

    @Test
    void chanDonTrungDenKhiDonCuXuLyXong() throws Exception {
        RealEstate r = listing(0, 1_000_000_000L, 0, 1);
        String body = "{\"realestateId\":" + r.getId() + ",\"fullName\":\"Lan\",\"phone\":\"0912345678\",\"orderType\":1}";
        mvc.perform(json(post("/api/public/orders"), body)).andExpect(status().isCreated());
        mvc.perform(json(post("/api/public/orders"), body)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Bạn đã gửi yêu cầu cho tin này, vui lòng chờ nhân viên liên hệ"));
        mvc.perform(json(post("/api/public/orders"), body.replace("0912345678", "0912345679"))).andExpect(status().isCreated());
        orders.findAll().forEach(o -> { o.setStatus(2); orders.save(o); });
        mvc.perform(json(post("/api/public/orders"), body)).andExpect(status().isCreated());
    }

    @Test
    void khoaTamKhiSaiMatKhauNhieuLan() throws Exception {
        employee("khoa", 1, "Y");
        String wrong = "{\"username\":\"khoa\",\"password\":\"sai\"}";
        for (int i = 0; i < 4; i++) {
            mvc.perform(json(post("/api/auth/login"), wrong)).andExpect(status().isUnauthorized());
        }
        login("khoa"); // đăng nhập đúng thì đếm lại từ đầu
        for (int i = 0; i < 5; i++) {
            mvc.perform(json(post("/api/auth/login"), wrong)).andExpect(status().isUnauthorized());
        }
        mvc.perform(json(post("/api/auth/login"), wrong.replace("khoa", "KHOA"))).andExpect(status().isTooManyRequests());
        login("janet");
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

    private RealEstate listing(int request, Long price, long rent, int status) {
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
