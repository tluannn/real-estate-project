"use strict";
/* Khung chung của trang quản trị: kiểm tra đăng nhập, menu, thông báo. */
const api = createApi("re_admin", () => { location.href = "login.html"; });
const me = api.session.get()?.user;
if (!me) location.replace("login.html");
const isAdmin = me?.role === "ADMIN";

function toast(message, ok = true) {
  $(document).Toasts("create", { class: ok ? "notice-ok" : "notice-error", title: ok ? "Thành công" : "Có lỗi", body: esc(message), autohide: true, delay: ok ? 2500 : 6000 });
}

function statusBadge(map, value) {
  const tones = map === LISTING_STATUS ? { 0: "warning", 1: "success", 2: "danger", 3: "info", 4: "secondary" } : { 0: "warning", 1: "info", 2: "success", 3: "secondary" };
  return `<span class="badge badge-${tones[value] || "light"}">${esc(map[value] ?? value)}</span>`;
}

function renderShell(active) {
  const groups = {};
  Object.entries(ENTITIES).filter(([, e]) => isAdmin || !e.adminOnly).forEach(([key, e]) => (groups[e.group] ||= []).push([key, e]));
  const item = (href, icon, text, on) => `<li class="nav-item"><a href="${href}" class="nav-link${on ? " active" : ""}"><i class="nav-icon fas ${icon}"></i><p>${text}</p></a></li>`;
  $("#navbar").html(`
    <ul class="navbar-nav"><li class="nav-item"><a class="nav-link" data-widget="pushmenu" href="#" role="button" aria-label="Thu gọn menu"><i class="fas fa-bars"></i></a></li>
      <li class="nav-item d-none d-sm-block"><a class="nav-link" href="../index.html"><i class="fas fa-external-link-alt mr-1"></i> Trang khách hàng</a></li></ul>
    <ul class="navbar-nav ml-auto align-items-center"><li class="user-chip">
        <span class="user-initial" aria-hidden="true">${esc(me.name?.trim().charAt(0).toUpperCase())}</span>
        <span class="user-name" title="${esc(me.name)}">${esc(me.name)}</span>
        <span class="badge">${isAdmin ? "Quản trị viên" : "Nhân viên"}</span>
      </li>
      <li class="nav-item"><button class="btn btn-sm btn-outline-secondary" id="logout"><i class="fas fa-sign-out-alt mr-1" aria-hidden="true"></i>Đăng xuất</button></li></ul>`);
  $("#sidebar").html(`
    <a href="index.html" class="brand-link"><span class="brand-mark" aria-hidden="true"></span><span class="brand-text">Home<span>24h</span> <small>Quản trị</small></span></a>
    <div class="sidebar"><nav class="mt-2"><ul class="nav nav-pills nav-sidebar flex-column nav-compact" data-widget="treeview" role="menu">
      ${item("index.html", "fa-tachometer-alt", "Tổng quan", active === "dashboard")}
      ${Object.entries(groups).map(([g, list]) => `<li class="nav-header">${g}</li>` + list.map(([k, e]) => item("entity.html?r=" + k, e.icon, e.title, k === active)).join("")).join("")}
    </ul></nav></div>`);
  $("#logout").on("click", () => { api.session.clear(); location.href = "login.html"; });
  // Menu dài hơn màn hình: cuộn tới mục đang chọn
  document.querySelector("#sidebar .nav-link.active")?.scrollIntoView({ block: "nearest" });
}
