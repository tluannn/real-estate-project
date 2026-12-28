"use strict";
/*
 * Khai báo 18 bảng dữ liệu cho trang quản trị.
 * entity.html đọc khai báo này để tự vẽ bảng, bộ lọc và form, nên thêm một bảng mới
 * chỉ cần thêm một mục ở đây.
 *
 * Mỗi trường: [tên, nhãn, kiểu, tuỳ chọn]
 *   kiểu: text (mặc định), area, number, decimal, money, date, datetime, enum, bool, ref, refs, photo, password
 *   ref  = chọn một dòng ở bảng khác;  refs = chọn nhiều, lưu dạng "1,2,3"
 *   dep  = lọc danh sách theo ô khác, ví dụ quận theo tỉnh
 */
const F = (name, label, type = "text", opt = {}) => ({ name, label, type, ...opt });
const ref = (name, label, to, dep, opt = {}) => F(name, label, "ref", { to, dep, ...opt });
const REQUIRED = { required: true };

const COMPANY_FIELDS = [
  F("name", "Tên", "text", REQUIRED), F("phone", "Điện thoại"), F("phone2", "Điện thoại 2"), F("fax", "Fax"), F("email", "Email"), F("website", "Website"),
  ref("address", "Địa chỉ", "address-maps"), F("projects", "Dự án tham gia", "refs", { to: "projects" }), F("description", "Mô tả", "area"), F("note", "Ghi chú", "area")
];

const ENTITIES = {
  realestates: {
    title: "Tin bất động sản", icon: "fa-home", group: "Giao dịch",
    list: ["photo", "address", "projectId", "request", "price", "priceRent", "acreage", "status", "dateCreate"],
    filters: ["status", "request", "type", "projectId", "customerId"],
    fields: [
      F("status", "Trạng thái", "enum", { map: LISTING_STATUS, ...REQUIRED }), F("title", "Tiêu đề"), F("request", "Nhu cầu", "enum", { map: REQUESTS }), F("type", "Loại", "enum", { map: TYPES }),
      F("price", "Giá bán (đồng)", "money"), F("priceRent", "Giá thuê một tháng (đồng)", "money"), F("priceMin", "Giá bán tối thiểu (đồng)", "money"), F("priceTime", "Thời gian bán (mã)", "number"),
      ref("provinceId", "Tỉnh/thành", "provinces"), ref("districtId", "Quận/huyện", "districts", { provinceId: "provinceId" }), ref("wardsId", "Phường/xã", "wards", { districtId: "districtId" }), ref("streetId", "Đường/phố", "streets", { districtId: "districtId" }),
      F("address", "Địa chỉ", "text", REQUIRED), ref("projectId", "Dự án", "projects"), ref("customerId", "Người đăng", "customers"), F("apartCode", "Mã căn hộ"),
      F("acreage", "Diện tích (m²)", "decimal"), F("wallArea", "Diện tích tim tường (m²)", "decimal"), F("widthY", "Chiều rộng (m)", "number"), F("longX", "Chiều dài (m)", "number"),
      F("bedroom", "Phòng ngủ", "number"), F("bath", "Phòng vệ sinh", "number"), F("balcony", "Ban công, lô gia", "number"), F("direction", "Hướng", "enum", { map: DIRECTIONS }),
      F("totalFloors", "Tổng số tầng", "number"), F("numberFloors", "Tầng số", "number"), F("furnitureType", "Nội thất", "enum", { map: FURNITURE }), F("landscapeView", "Cảnh quan"),
      F("apartLoca", "Vị trí căn hộ (mã)", "number"), F("apartType", "Loại căn hộ (mã)", "number"), F("returnRate", "Tỷ suất sinh lời", "decimal"), F("legalDoc", "Giấy tờ pháp lý (mã)", "number"),
      F("streetHouse", "Nhà mặt đường", "bool"), F("fsbo", "Chính chủ đăng", "bool"), F("shape", "Hình dáng"), F("distance2facade", "Cách mặt tiền (m)", "number"),
      F("adjacentFacadeNum", "Số mặt tiền tiếp giáp", "number"), F("adjacentRoad", "Đường tiếp giáp"), F("alleyMinWidth", "Hẻm hẹp nhất (m)", "number"), F("adjacentAlleyMinWidth", "Hẻm tiếp giáp (m)", "number"),
      F("factor", "Yếu tố khác (mã)", "number"), F("structure", "Kết cấu"), F("dtsxd", "Diện tích sàn xây dựng (m²)", "number"), F("clcl", "Chất lượng còn lại (%)", "number"),
      F("ctxdPrice", "Đơn giá công trình (đồng/m²)", "money"), F("ctxdValue", "Giá trị công trình (đồng)", "money"), F("lat", "Vĩ độ", "decimal"), F("lng", "Kinh độ", "decimal"),
      F("viewNum", "Lượt xem", "number"), F("photo", "Ảnh", "photo"), F("description", "Mô tả", "area"), F("dateCreate", "Ngày đăng", "datetime", { readonly: true })
    ]
  },
  orders: {
    title: "Đơn đặt hàng", icon: "fa-calendar-check", group: "Giao dịch",
    list: ["fullName", "phone", "realestateId", "orderType", "visitDate", "status", "handledBy", "createDate"],
    filters: ["status", "orderType", "handledBy"],
    fields: [
      F("status", "Trạng thái", "enum", { map: ORDER_STATUS, ...REQUIRED }), F("orderType", "Yêu cầu", "enum", { map: ORDER_TYPES, ...REQUIRED }), ref("realestateId", "Tin", "realestates", null, REQUIRED), ref("customerId", "Tài khoản khách", "customers"),
      F("fullName", "Họ tên", "text", REQUIRED), F("phone", "Điện thoại", "text", REQUIRED), F("email", "Email"), F("visitDate", "Ngày hẹn xem", "date"),
      F("handledBy", "Nhân viên xử lý", "enum", { map: {} }), F("message", "Lời nhắn của khách", "area"), F("note", "Ghi chú nội bộ", "area"), F("createDate", "Ngày gửi", "datetime", { readonly: true })
    ]
  },
  customers: {
    title: "Khách hàng", icon: "fa-users", group: "Giao dịch",
    list: ["contactName", "mobile", "email", "address", "realEstateCount", "createDate"],
    fields: [F("realEstateCount", "Số BĐS", "count", { readonly: true }), F("contactName", "Họ tên"), F("contactTitle", "Danh xưng"), F("mobile", "Điện thoại"), F("email", "Email"), F("address", "Địa chỉ"), F("password", "Mật khẩu", "password"), F("note", "Ghi chú", "area"), F("createDate", "Ngày tạo", "datetime", { readonly: true })]
  },
  projects: {
    title: "Dự án", icon: "fa-building", group: "Dự án",
    list: ["name", "provinceId", "districtId", "numBlock", "numApartment", "investor"], filters: ["provinceId"],
    fields: [
      F("name", "Tên dự án"), F("slogan", "Slogan"), ref("provinceId", "Tỉnh/thành", "provinces"), ref("districtId", "Quận/huyện", "districts", { provinceId: "provinceId" }), ref("wardId", "Phường/xã", "wards", { districtId: "districtId" }), ref("streetId", "Đường/phố", "streets", { districtId: "districtId" }),
      F("address", "Địa chỉ"), F("acreage", "Diện tích dự án (m²)", "decimal"), F("constructArea", "Diện tích xây dựng (m²)", "decimal"), F("numBlock", "Số block", "number"), F("numFloors", "Số tầng"), F("numApartment", "Số căn hộ", "number", REQUIRED), F("apartmentArea", "Diện tích căn hộ"),
      ref("investor", "Chủ đầu tư", "investors", null, REQUIRED), ref("constructionContractor", "Nhà thầu xây dựng", "construction-contractors"), ref("designUnit", "Đơn vị thiết kế", "design-units"),
      F("utilities", "Tiện ích", "refs", { to: "utilities" }), F("regionLink", "Liên kết vùng", "refs", { to: "region-links" }), F("lat", "Vĩ độ", "decimal"), F("lng", "Kinh độ", "decimal"), F("photo", "Ảnh", "photo"), F("description", "Mô tả", "area")
    ]
  },
  "master-layouts": {
    title: "Mặt bằng điển hình", icon: "fa-th-large", group: "Dự án", list: ["name", "projectId", "acreage", "dateCreate"], filters: ["projectId"],
    fields: [F("name", "Tên", "text", REQUIRED), ref("projectId", "Dự án", "projects", null, REQUIRED), F("acreage", "Diện tích (m²)", "decimal"), F("apartmentList", "Danh sách căn hộ"), F("photo", "Ảnh", "photo"), F("description", "Mô tả", "area"), F("dateCreate", "Ngày tạo", "datetime", { readonly: true })]
  },
  investors: { title: "Chủ đầu tư", icon: "fa-landmark", group: "Dự án", list: ["name", "phone", "email", "website"], fields: COMPANY_FIELDS },
  "construction-contractors": { title: "Nhà thầu xây dựng", icon: "fa-hard-hat", group: "Dự án", list: ["name", "phone", "email", "website"], fields: COMPANY_FIELDS },
  "design-units": { title: "Đơn vị thiết kế", icon: "fa-drafting-compass", group: "Dự án", list: ["name", "phone", "email", "website"], fields: COMPANY_FIELDS },
  utilities: { title: "Tiện ích", icon: "fa-swimming-pool", group: "Dự án", list: ["name", "description", "photo"], fields: [F("name", "Tên", "text", REQUIRED), F("photo", "Ảnh", "photo"), F("description", "Mô tả", "area")] },
  "region-links": { title: "Liên kết vùng", icon: "fa-route", group: "Dự án", list: ["name", "address", "photo"], fields: [F("name", "Tên địa điểm", "text", REQUIRED), F("address", "Địa chỉ"), F("lat", "Vĩ độ", "decimal"), F("lng", "Kinh độ", "decimal"), F("photo", "Ảnh", "photo"), F("description", "Mô tả", "area")] },
  provinces: { title: "Tỉnh/thành phố", icon: "fa-map", group: "Địa lý", sort: "id,asc", list: ["name", "code"], fields: [F("name", "Tên"), F("code", "Mã")] },
  districts: { title: "Quận/huyện", icon: "fa-map-marked-alt", group: "Địa lý", sort: "id,asc", list: ["name", "prefix", "provinceId"], filters: ["provinceId"], fields: [F("name", "Tên"), F("prefix", "Cấp (Quận, Huyện...)"), ref("provinceId", "Tỉnh/thành", "provinces")] },
  wards: { title: "Phường/xã", icon: "fa-map-pin", group: "Địa lý", sort: "id,asc", list: ["name", "prefix", "districtId", "provinceId"], filters: ["provinceId", "districtId"], fields: [F("name", "Tên", "text", REQUIRED), F("prefix", "Cấp (Phường, Xã...)"), ref("provinceId", "Tỉnh/thành", "provinces"), ref("districtId", "Quận/huyện", "districts", { provinceId: "provinceId" })] },
  streets: { title: "Đường/phố", icon: "fa-road", group: "Địa lý", sort: "id,asc", list: ["name", "prefix", "districtId", "provinceId"], filters: ["provinceId", "districtId"], fields: [F("name", "Tên"), F("prefix", "Loại (Đường, Phố...)"), ref("provinceId", "Tỉnh/thành", "provinces"), ref("districtId", "Quận/huyện", "districts", { provinceId: "provinceId" })] },
  "address-maps": { title: "Bản đồ địa chỉ", icon: "fa-map-marker-alt", group: "Địa lý", list: ["address", "lat", "lng"], fields: [F("address", "Địa chỉ", "text", REQUIRED), F("lat", "Vĩ độ", "decimal", REQUIRED), F("lng", "Kinh độ", "decimal", REQUIRED)] },
  locations: { title: "Toạ độ", icon: "fa-crosshairs", group: "Địa lý", list: ["latitude", "longitude"], fields: [F("latitude", "Vĩ độ", "decimal", REQUIRED), F("longitude", "Kinh độ", "decimal", REQUIRED)] },
  employees: {
    title: "Nhân viên", icon: "fa-user-tie", group: "Hệ thống", adminOnly: true, list: ["username", "firstName", "lastName", "title", "email", "userLevel", "activated"], filters: ["activated"],
    fields: [
      F("username", "Tài khoản"), F("password", "Mật khẩu", "password"), F("userLevel", "Quyền", "enum", { map: { "-1": "Quản trị viên", 0: "Nhân viên", 1: "Nhân viên kinh doanh", 2: "Quản lý kinh doanh", "-2": "Nhân viên (mức -2)" } }), F("activated", "Kích hoạt", "enum", { map: { Y: "Có", N: "Không" } }),
      F("firstName", "Tên", "text", REQUIRED), F("lastName", "Họ", "text", REQUIRED), F("title", "Chức danh"), F("titleOfCourtesy", "Danh xưng"), F("birthDate", "Ngày sinh", "datetime"), F("hireDate", "Ngày vào làm", "datetime"),
      F("email", "Email"), F("homePhone", "Điện thoại"), F("extension", "Số nội bộ"), F("address", "Địa chỉ"), F("city", "Thành phố"), F("region", "Vùng"), F("postalCode", "Mã bưu chính"), F("country", "Quốc gia"),
      ref("reportsTo", "Quản lý trực tiếp", "employees"), F("photo", "Ảnh", "photo"), F("notes", "Ghi chú", "area"), F("profile", "Hồ sơ hệ thống", "area")
    ]
  },
  subscriptions: { title: "Đăng ký thông báo", icon: "fa-bell", group: "Hệ thống", adminOnly: true, list: ["user", "endpoint", "contentEncoding"], fields: [F("user", "Người dùng"), F("endpoint", "Endpoint", "area", REQUIRED), F("publicKey", "Khoá công khai", "text", REQUIRED), F("authenticationToken", "Mã xác thực", "text", REQUIRED), F("contentEncoding", "Kiểu mã hoá", "text", REQUIRED)] }
};

/** Chữ hiển thị cho một dòng khi bảng khác trỏ tới nó. */
function labelOf(resource, row) {
  if (resource === "customers") return [row.contactName, row.mobile].filter(Boolean).join(" - ") || "Khách " + row.id;
  if (resource === "employees") return `${row.firstName} ${row.lastName}`;
  if (resource === "realestates") return `#${row.id} ${row.title || row.address}`;
  if (resource === "address-maps") return row.address;
  if (["districts", "wards", "streets"].includes(resource) && row.prefix && !row.name?.startsWith(row.prefix)) return row.prefix + " " + row.name;
  return row.name || "Mã " + row.id;
}
