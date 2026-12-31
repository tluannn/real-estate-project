"use strict";
// GET danh sách công khai, không gọi endpoint chi tiết vì nó tăng view_num.
const fs = require("node:fs");
const assert = require("node:assert/strict");
const q = require("../Real-estate-frontend/js/quality.js");

async function loadRows() {
  const rows = [];
  let pages = 1, count;
  for (let page = 0; page < pages; page++) {
    const response = await fetch("http://localhost:8080/api/public/realestates?size=60&page=" + page);
    assert(response.ok, "Không đọc được danh sách");
    const data = await response.json();
    pages = data.totalPages;
    count ??= data.totalElements;
    assert.equal(data.totalElements, count);
    rows.push(...data.content);
  }
  assert.equal(rows.length, count);
  assert.equal(new Set(rows.map(r => r.id)).size, count);
  return rows.sort((a, b) => b.id - a.id);
}

loadRows().then(rows => {
  const groups = q.duplicateGroups(rows);
  const conflicts = rows.filter(r => q.conflicts(r).length);
  const missing = rows.filter(r => !r.description?.trim());
  const stale = rows.filter(r => q.old(r));
  const missingPhotos = rows.filter(r => !(r.photo || "").split(",").some(name =>
    /^[a-z0-9_.-]+$/i.test(name.trim()) && fs.existsSync(__dirname + "/../Real-estate-backend/uploads/" + name.trim())));
  const noPrice = rows.filter(r => !([3,4].includes(r.request) ? r.priceRent > 0 : r.price > 0));
  const ids = list => list.length === rows.length ? "Toàn bộ tin" : list.map(r => "#" + r.id).join(", ") || "Không có";
  const lines = [
    "# Home24h – Danh sách cần đối chiếu",
    "",
    "Khảo sát ngày " + new Date().toLocaleDateString("vi-VN") + " qua API danh sách công khai trên localhost. " +
      "Chạy lại bằng `node tests/audit-listings.cjs` để xem kết quả hiện thời. Các quy tắc chỉ gợi ý kiểm tra, không xác nhận hay sửa bản ghi.",
    "",
    "## Tổng hợp " + rows.length + " tin",
    "",
    "- " + conflicts.length + " tin có dấu hiệu mâu thuẫn giữa tiêu đề và các trường giao dịch, giá, phòng ngủ hoặc nội thất.",
    "- " + groups.length + " nhóm nghi trùng (" + groups.flat().length + " tin).",
    "- " + stale.length + " tin từ 180 ngày trở lên tính theo ngày tạo. Cần xác nhận lại tình trạng giao dịch.",
    "- " + missing.length + " tin thiếu mô tả.",
    "- " + missingPhotos.length + " tin không tìm thấy tệp đính kèm trong thư mục uploads của dự án. Ảnh minh hoạ không dùng để xác nhận hiện trạng.",
    "- " + noPrice.length + " tin thiếu giá dương theo nhu cầu đã chọn.",
    "- " + rows.filter(r => !(r.bath > 0)).length + " tin chưa có số WC dương, " + rows.filter(r => !(r.legalDoc > 0)).length + " tin chưa có mã pháp lý dương.",
    "- " + rows.filter(r => !q.map(r)?.coordinates).length + " tin thiếu cặp tọa độ hợp lệ.",
    "",
    "## Ưu tiên xác minh",
    "",
    ...conflicts.map(r => "- #" + r.id + " — " + q.conflicts(r).join(" ")),
    "",
    "## Nhóm nghi trùng",
    "",
    "Cùng dự án, loại, tiêu đề và địa chỉ sau khi chuẩn hoá khoảng trắng, chữ hoa và dấu. Có thể là các lần đăng khác nhau hoặc cùng căn vừa bán vừa cho thuê. Đối chiếu mã căn, nhu cầu, thời điểm và người đăng trước khi quyết định.",
    "",
    ...groups.map(group => "- " + group.map(id => "#" + id).join(", ")),
    "",
    ...[["Tin cũ", stale], ["Thiếu ảnh trong uploads", missingPhotos], ["Thiếu mô tả", missing], ["Thiếu giá dương", noPrice],
      ["Thiếu diện tích chính", rows.filter(r => !(r.acreage > 0))]].flatMap(([title,items]) => ["## " + title, "", ids(items), ""])
  ];
  if (process.argv.includes("--write")) fs.writeFileSync(__dirname + "/../KIEM-TRA-TIN.md", lines.join("\n"));
  else console.log(lines.join("\n"));
});
