"use strict";
/* Phần dùng chung của trang khách hàng: header, footer, thẻ tin, hình minh hoạ. */

const api = createApi("re_customer", () => { location.href = "login.html"; });

function currentCustomer() {
  return api.session.get()?.user || null;
}

function requireLogin() {
  if (currentCustomer()) return true;
  location.href = "login.html?next=" + encodeURIComponent(location.pathname.split("/").pop() + location.search);
  return false;
}

function renderLayout() {
  const user = currentCustomer();
  const market = document.body.classList.contains("market");
  const page = location.pathname.split("/").pop() || "index.html";
  const request = new URLSearchParams(location.search).get("request");
  const link = (href, text, active) => `<li class="nav-item"><a class="nav-link${active ? " active" : ""}" href="${href}">${text}</a></li>`;
  $("#header").html(`
    <nav class="navbar navbar-expand-lg site-nav">
      <div class="container">
        <a class="navbar-brand" href="index.html">${market ? '<svg width="40" height="40" viewBox="0 0 40 40" fill="none" stroke="var(--brand)" stroke-width="3.6" stroke-linejoin="round" aria-hidden="true"><path d="M4 34V16L20 4l16 12v18H25V22l-5-4-5 4v12Z"/></svg>Home<span>24h</span>' : '<span class="brand-mark" aria-hidden="true"></span>Home24h'}</a>
        ${market ? '<button class="btn" id="saved" aria-label="Tin đã lưu" aria-haspopup="dialog"><i class="far fa-heart"></i><span id="savedCount" hidden></span></button>' : ''}
        <button class="navbar-toggler" type="button" data-toggle="collapse" data-target="#nav" aria-controls="nav" aria-expanded="false" aria-label="Mở mục điều hướng">
          <i class="fas fa-bars"></i>
        </button>
        <div class="collapse navbar-collapse" id="nav">
          <ul class="navbar-nav mr-auto">
            ${link("listings.html?request=0", "Mua nhà", page === "listings.html" && request === "0")}
            ${link("listings.html?request=3", "Thuê nhà", page === "listings.html" && request === "3")}
            ${market ? link(page === "index.html" ? "#projects" : "index.html#projects", "Dự án", false) : ""}
            ${link("listings.html", "Tất cả tin", page === "listings.html" && !request)}
            ${link("about.html", "Giới thiệu", page === "about.html")}
            ${link("contact.html", "Liên hệ", page === "contact.html")}
          </ul>
          <ul class="navbar-nav align-items-lg-center">
            ${user
              ? link("account.html", `<i class="far fa-user mr-1"></i>${esc(user.name)}`, page === "account.html")
                + `<li class="nav-item"><button class="nav-link btn btn-link" id="logout">Đăng xuất</button></li>`
              : link("login.html", "Đăng nhập", page === "login.html")}
            <li class="nav-item ml-lg-2"><a class="btn btn-accent" href="post.html">${market ? '＋ ' : ''}Đăng tin</a></li>
          </ul>
        </div>
      </div>
    </nav>`);
  updateScroll();
  $("#footer").html(`
    <div class="container">
      <div class="row">
        <div class="col-md-5 mb-4">
          <div class="footer-brand"><span class="brand-mark" aria-hidden="true"></span>Home24h</div>
          <a href="about.html">Giới thiệu</a>
          <a href="contact.html">Liên hệ</a>
          <p>Sàn giao dịch bất động sản: tìm nhà, đặt lịch xem và đăng tin tại một nơi.</p>
        </div>
        <div class="col-6 col-md-3 mb-4">
          <h2>Tìm nhà</h2>
          <a href="listings.html?request=0">Căn hộ đang bán</a>
          <a href="listings.html?request=3">Căn hộ cho thuê</a>
        </div>
        <div class="col-6 col-md-4 mb-4">
          <h2>Dành cho bạn</h2>
          <a href="post.html">Đăng tin</a>
          <a href="account.html">Đơn đặt và tin của tôi</a>
          <a href="admin/login.html">Trang quản trị</a>
        </div>
      </div>
      <p class="footer-note">Đồ án cuối khoá. Dữ liệu tin lấy từ bộ dữ liệu mẫu home_24h.</p>
    </div>`);
  $("#logout").on("click", () => {
    api.session.clear();
    location.href = "index.html";
  });
}

/* ---------- Ảnh minh hoạ cho tin chưa có ảnh thật ---------- */

const SAMPLE_PHOTOS = {
  0: ["img/land-1.jpg"],
  1: ["img/house-1.jpg", "img/apartment-2.jpg"],
  2: ["img/apartment-1.jpg", "img/apartment-2.jpg", "img/apartment-3.jpg"],
  3: ["img/office-1.jpg"],
  4: ["img/retail-1.jpg"],
  5: ["img/room-1.jpg"]
};

function samplePhoto(id, type) {
  const list = SAMPLE_PHOTOS[type] || SAMPLE_PHOTOS[2];
  return list[Math.abs(+id || 0) % list.length];
}

function listingPhotos(r) {
  const uploads = photosOf(r.photo);
  const gallery = LISTING_GALLERIES[r.id];
  // Tin nhập từ dữ liệu mẫu có danh sách tên tệp cũ nhưng không có các tệp tương ứng.
  if (uploads.length && !(r.id === 1344 && r.photo === LEGACY_PHOTOS)) {
    return uploads.map(name => ({ src: photoUrl(name) }));
  }
  if (gallery && gallery[0] === r.projectId && r.type === 2) {
    return gallery.slice(1).map(key => ({ src: "img/listings/" + key + ".webp", sample: true }));
  }
  return [{ src: samplePhoto(r.id, r.type), sample: true }];
}

function drawnHtml(r, src = samplePhoto(r.id, r.type)) {
  return `<div class="drawn"><img src="${esc(src)}" alt="" data-sample loading="lazy"><span class="drawn-note">Ảnh minh hoạ</span></div>`;
}

function mediaHtml(r, photo = listingPhotos(r)[0]) {
  if (photo.sample) return drawnHtml(r, photo.src);
  return `<img src="${esc(photo.src)}" alt="${esc(r.title)}" loading="lazy" data-fallback="${r.id}" data-type="${r.type}">`;
}

// Sự kiện error của ảnh không nổi bọt nên phải bắt ở pha capture
document.addEventListener("error", e => {
  const img = e.target;
  if (!img.matches?.("img[data-fallback], img[data-sample]")) return;
  const container = img.closest(".drawn") || img;
  const viewer = img.closest("#fullPhoto");
  if (viewer) $("#photoCount").text("Không tải được ảnh");
  $(container).replaceWith('<span class="photo-error">Không tải được ảnh</span>');
}, true);

/* ---------- Thẻ tin ---------- */

function cardHtml(r, duplicate = false) {
  const issues = listingQuality.conflicts(r);
  const age = listingQuality.old(r) ? "Tin cũ · " + formatDate(r.dateCreate) :
    formatDate(r.dateCreate) || "Chưa rõ ngày đăng";
  const warning = [issues.length ? "Cần kiểm tra" : "", duplicate ? "Nghi trùng" : ""].filter(Boolean).join(" · ");
  const unit = listingQuality.unitPrice(r, issues);
  const facts = [
    r.acreage > 0 ? `<span><i class="fas fa-vector-square"></i>${numberVi.format(r.acreage)} m²</span>` : "",
    r.bedroom > 0 ? `<span><i class="fas fa-bed"></i>${r.bedroom} PN</span>` : "",
    r.bath > 0 ? `<span><i class="fas fa-bath" aria-hidden="true"></i>${esc(r.bath)} WC</span>` : "",
    DIRECTIONS[r.direction] ? `<span><i class="far fa-compass"></i>${DIRECTIONS[r.direction]}</span>` : ""
  ].join("");
  return `
    <a class="listing" href="detail.html?id=${r.id}">
      <div class="listing-media">${mediaHtml(r)}<span class="tag tag-${isRent(r.request) ? "rent" : "sale"}">${esc(REQUESTS[r.request] || "Tin đăng")}</span></div>
      <div class="listing-body">
        <div class="listing-meta"><span>${esc(age)}</span>${warning ? `<strong><i class="fas fa-exclamation-triangle" aria-hidden="true"></i>${warning}</strong>` : ""}</div>
        <div class="listing-price">${listingPrice(r)}${issues.length ? " <small>Giá cần xác nhận</small>" : ""}</div>
        ${unit ? `<div class="unit-price">${esc(unit)}</div>` : ""}
        <h3>${esc(r.title?.trim() || "Tin #" + r.id)}</h3>
        <p class="listing-place">${esc(listingQuality.address(r, true) || r.project || "Chưa có địa chỉ")}</p>
        <div class="listing-facts">${facts || "Chưa có thông số"}</div>
      </div>
    </a>`;
}


function noteHtml(html, error) {
  return `<div class="floor-note${error ? " is-error" : ""}" role="${error ? "alert" : "status"}">${html}</div>`;
}

function errorHtml(error) {
  return noteHtml(`<strong>Chưa tải được dữ liệu.</strong> ${esc(error.message)}`, true);
}

const PRICE_RANGES = {
  sale: [["0-3000000000", "Đến 3 tỷ"], ["3000000000-5000000000", "3 đến 5 tỷ"], ["5000000000-8000000000", "5 đến 8 tỷ"], ["8000000000-", "Từ 8 tỷ"]],
  rent: [["0-10000000", "Đến 10 triệu"], ["10000000-15000000", "10 đến 15 triệu"], ["15000000-20000000", "15 đến 20 triệu"], ["20000000-", "Từ 20 triệu"]]
};

function priceOptions(request) {
  const list = isRent(+request) && request !== "" ? PRICE_RANGES.rent : PRICE_RANGES.sale;
  return `<option value="">Mọi mức giá</option>` + list.map(([v, t]) => `<option value="${v}">${t}</option>`).join("");
}

function skeletonCardsHtml(count) {
  return `<article class="skeleton" aria-hidden="true">
    <div class="listing-media"></div>
    <div class="listing-body"><span></span><span></span><span></span><span></span><div class="listing-facts"><span></span></div></div>
  </article>`.repeat(count);
}

let toastTimer;
function showToast(message, type = "info") {
  const region = document.getElementById("notifications");
  const host = document.querySelector("dialog[open]") || document.body;
  if (region.parentElement !== host) {
    host.append(region);
    if (host !== document.body) host.addEventListener("close", () => document.body.append(region), { once: true });
  }
  const toast = document.createElement("div");
  toast.className = "site-toast " + type;
  toast.textContent = message;
  const close = document.createElement("button");
  close.type = "button";
  close.setAttribute("aria-label", "Đóng thông báo");
  close.innerHTML = '<i class="fas fa-times"></i>';
  close.onclick = () => toast.remove();
  toast.append(close);
  region.replaceChildren(toast);
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.remove(), 2800);
}

function updateScroll() {
  document.querySelector(".site-nav").classList.toggle("is-scrolled", scrollY > 12);
  document.getElementById("backTop").hidden = scrollY <= 420;
}

$(function () {
  $("body").append(`
    <button type="button" id="backTop" class="btn btn-accent" aria-label="Lên đầu trang" hidden><i class="fas fa-arrow-up"></i></button>
    <div id="notifications" aria-live="polite" aria-atomic="true"></div>`);
  $("#backTop").on("click", () => window.scrollTo({
    top: 0, behavior: matchMedia("(prefers-reduced-motion: reduce)").matches ? "instant" : "smooth"
  }));
  renderLayout();
  window.addEventListener("scroll", updateScroll, { passive: true });
});
