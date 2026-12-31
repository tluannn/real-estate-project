"use strict";
/* Hàm dùng chung cho trang khách hàng và trang quản trị. */

const TYPES = { 0: "Đất", 1: "Nhà ở", 2: "Căn hộ, chung cư", 3: "Văn phòng, mặt bằng", 4: "Mặt bằng kinh doanh", 5: "Phòng trọ" };
const REQUESTS = { 0: "Cần bán", 2: "Cần mua", 3: "Cho thuê", 4: "Cần thuê" };
const DIRECTIONS = { 0: "Tây Bắc", 1: "Tây", 2: "Bắc", 3: "Đông", 4: "Nam", 5: "Tây Nam", 6: "Đông Bắc", 7: "Đông Nam" };
const FURNITURE = { 0: "Cơ bản", 1: "Đầy đủ", 3: "Chưa rõ" };
const LISTING_STATUS = { 0: "Chờ duyệt", 1: "Đang hiển thị", 2: "Từ chối", 3: "Đã giao dịch", 4: "Đã ẩn" };
const ORDER_TYPES = { 0: "Xem nhà", 1: "Đặt mua", 2: "Đặt thuê" };
const ORDER_STATUS = { 0: "Mới", 1: "Đã liên hệ", 2: "Hoàn thành", 3: "Đã huỷ" };

/** Mọi chữ lấy từ API phải đi qua hàm này trước khi ghép vào HTML, để chặn mã độc (XSS). */
function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);
}

const numberVi = new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 2 });

/** 3500000000 thành "3,5 tỷ", 15000000 thành "15 triệu". */
function formatMoney(vnd) {
  if (!vnd || vnd <= 0) return "Thoả thuận";
  if (vnd >= 1e9) return numberVi.format(vnd / 1e9) + " tỷ";
  if (vnd >= 1e6) return numberVi.format(vnd / 1e6) + " triệu";
  return numberVi.format(vnd) + " đ";
}

function isRent(request) {
  return request === 3 || request === 4;
}

function listingPrice(r) {
  if ((isRent(r.request) ? r.priceRent : r.price) == null) return "Chưa có giá";
  if (!isRent(r.request)) return formatMoney(r.price);
  return r.priceRent > 0 ? formatMoney(r.priceRent) + "/tháng" : "Thoả thuận";
}

function formatDate(iso) {
  if (!iso) return "";
  const [y, m, d] = iso.slice(0, 10).split("-");
  return `${d}/${m}/${y}`;
}

/** Hôm nay theo giờ của máy người dùng, dạng yyyy-mm-dd. */
function today() {
  const d = new Date();
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

function options(map, placeholder) {
  return (placeholder === undefined ? "" : `<option value="">${esc(placeholder)}</option>`)
    + Object.entries(map).map(([k, v]) => `<option value="${esc(k)}">${esc(v)}</option>`).join("");
}

function photoUrl(name) {
  return API_HOST + "/uploads/" + encodeURIComponent(name);
}

function photosOf(text) {
  return (text || "").split(",").map(s => s.trim()).filter(Boolean);
}

/**
 * Tạo bộ gọi API gắn với một phiên đăng nhập.
 * Khách và nhân viên dùng hai khoá localStorage khác nhau nên không đăng nhập đè lên nhau.
 */
function createApi(storageKey, onUnauthorized) {
  const session = {
    get: () => JSON.parse(localStorage.getItem(storageKey) || "null"),
    set: value => localStorage.setItem(storageKey, JSON.stringify(value)),
    clear: () => localStorage.removeItem(storageKey)
  };

  function call(method, path, body) {
    const token = session.get()?.token;
    const isFile = body instanceof FormData;
    return $.ajax({
      url: API_HOST + "/api" + path,
      method,
      headers: token ? { Authorization: "Bearer " + token } : {},
      data: body === undefined ? undefined : isFile ? body : JSON.stringify(body),
      contentType: body === undefined || isFile ? false : "application/json",
      processData: false
    }).catch(xhr => {
      const error = {
        status: xhr.status,
        message: xhr.responseJSON?.message || (xhr.status ? "Máy chủ gặp lỗi " + xhr.status : "Không kết nối được máy chủ. Vui lòng thử lại sau."),
        errors: xhr.responseJSON?.errors || {}
      };
      if (xhr.status === 401 && token) {
        session.clear();
        onUnauthorized?.();
      }
      return $.Deferred().reject(error);
    });
  }

  return {
    session,
    get: (path, params) => call("GET", path + (params ? "?" + $.param(clean(params)) : "")),
    post: (path, body) => call("POST", path, body),
    put: (path, body) => call("PUT", path, body),
    del: path => call("DELETE", path),
    upload(file) {
      const form = new FormData();
      form.append("file", file);
      return call("POST", "/uploads", form).then(r => r.name);
    }
  };
}

/** Bỏ các tham số để trống khỏi URL. */
function clean(params) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== "" && v !== null && v !== undefined));
}

/** Hiện lỗi từng ô theo thuộc tính name, và lỗi chung trong .form-error. */
function showFormErrors($form, error) {
  clearFormErrors($form);
  let shown = 0;
  Object.entries(error.errors || {}).forEach(([name, message]) => {
    const $input = $form.find(`[name="${name}"]`);
    if (!$input.length) return;
    $input.addClass("is-invalid").closest(".form-group").append($("<div class='invalid-feedback d-block'>").text(message));
    shown++;
  });
  $form.find(".form-error").text(shown ? "Vui lòng xem lại các ô được đánh dấu." : error.message).removeClass("d-none");
}

function clearFormErrors($form) {
  $form.find(".is-invalid").removeClass("is-invalid");
  $form.find(".invalid-feedback").remove();
  $form.find(".form-error").addClass("d-none").text("");
}

// Người dùng sửa ô nào thì bỏ dấu lỗi ở ô đó
$(document).on("input change", ".is-invalid", function () {
  $(this).removeClass("is-invalid").closest(".form-group").find(".invalid-feedback").remove();
});
