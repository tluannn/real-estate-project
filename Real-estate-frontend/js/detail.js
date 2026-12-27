"use strict";
$(function () {
  const id = parseInt(new URLSearchParams(location.search).get("id"), 10);
  if (!id) {
    location.replace("listings.html");
    return;
  }

  api.get("/public/realestates/" + id).then(render).catch(e => {
    $("#detail").html(`<div class="notice notice-error">${esc(e.message)}. <a href="listings.html">Xem tin khác</a></div>`);
  });

  function render(r) {
    document.title = r.title + " | Home24h";
    const place = [r.address, r.street, r.ward, r.district, r.province].filter(Boolean).join(", ");
    const facts = [
      ["Loại", TYPES[r.type]],
      ["Diện tích", r.acreage > 0 && numberVi.format(r.acreage) + " m²"],
      ["Diện tích tim tường", r.wallArea > 0 && numberVi.format(r.wallArea) + " m²"],
      ["Phòng ngủ", r.bedroom], ["Phòng vệ sinh", r.bath], ["Ban công", r.balcony],
      ["Hướng", DIRECTIONS[r.direction]], ["Nội thất", FURNITURE[r.furnitureType]],
      ["Tầng số", r.numberFloors], ["Tổng số tầng", r.totalFloors],
      ["Dự án", r.project], ["Ngày đăng", formatDate(r.dateCreate)], ["Lượt xem", r.viewNum]
    ].filter(([, v]) => v);
    const both = r.price > 0 && r.priceRent > 0;
    const perM2 = !isRent(r.request) && r.price > 0 && r.acreage > 0 ? `<span class="text-muted ml-2">khoảng ${formatMoney(Math.round(r.price / r.acreage / 1e5) * 1e5)}/m²</span>` : "";
    const mapQuery = r.lat ? `${r.lat},${r.lng}` : [r.project, r.street, r.ward, r.district, r.province].filter(Boolean).join(", ");
    const photos = listingPhotos(r);

    const from = document.referrer && new URL(document.referrer);
    const fromList = from && from.origin === location.origin && from.pathname === new URL("listings.html", location.href).pathname;
    const back = fromList ? "listings.html" + from.search : "listings.html";
    $("#detail").html(`
      <nav class="crumbs" aria-label="Đường dẫn"><a id="backList" href="${esc(back)}">← Danh sách</a> / <a href="listings.html?request=${r.request}">Tin ${esc((REQUESTS[r.request] || "").toLowerCase())}</a>${r.projectId !== null ? ` / <a href="listings.html?projectId=${r.projectId}">${esc(r.project)}</a>` : ""}</nav>
      <div class="property-head">
        <div>
          <h1 class="detail-title">${esc(r.title)}</h1>
          <p><i class="fas fa-map-marker-alt"></i> ${esc(place || r.project || "Chưa cập nhật địa chỉ")}</p>
        </div>
        <div class="price-block">
          <div class="detail-price">${listingPrice(r)}</div>${perM2}
          ${both && !isRent(r.request) ? `<div>Có thể thuê với giá <strong>${formatMoney(r.priceRent)}/tháng</strong></div>` : ""}
        </div>
      </div>
      <div class="row">
        <div class="col-lg-8">
          <div class="photo-wrap">
            <button class="gallery-main" id="mainPhoto" aria-label="Phóng to ảnh" aria-haspopup="dialog">${mediaHtml(r, photos[0])}</button>
            <span class="tag">${esc(REQUESTS[r.request])}</span>
            ${saveButton(r.id, r.title)}
            <span class="zoom" aria-hidden="true"><i class="fas fa-expand"></i></span>
          </div>
          ${photos.length > 1 ? `<div class="thumbs">${photos.map((p, i) => `<button type="button" class="${i ? "" : "active"}" aria-pressed="${i === 0}" data-photo="${i}" aria-label="Ảnh ${i + 1}">${mediaHtml(r, p)}</button>`).join("")}</div>` : ""}
          <button class="btn btn-accent btn-block d-lg-none mt-3" id="goOrder">Đặt lịch hoặc gửi yêu cầu ↓</button>
          <section class="sheet"><h2>Thông tin bất động sản</h2>
            <dl class="facts">${facts.map(([k, v]) => `<div><dt>${k}</dt><dd>${esc(v)}</dd></div>`).join("")}</dl></section>
          <section class="sheet"><h2>Mô tả</h2>
            <p class="description">${r.description?.trim() ? esc(r.description) : "Người đăng chưa viết mô tả. Bạn có thể gửi yêu cầu để nhân viên cung cấp thêm thông tin."}</p>
            ${mapQuery ? `<p class="mt-3 mb-0"><a target="_blank" rel="noopener" href="https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(mapQuery)}"><i class="fas fa-map-marker-alt mr-1"></i>Xem vị trí trên Google Maps</a></p>` : ""}</section>
        </div>
        <div class="col-lg-4 mt-4 mt-lg-0" id="orderBox"></div>
      </div>
      <section class="mt-5" id="similar"></section>`);

    if (fromList && history.length > 1) {
      $("#backList").on("click", e => {
        if (e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
        e.preventDefault();
        history.back();
      });
    }
    $("#mainPhoto").on("click", function () {
      $("#fullPhoto").html(this.innerHTML);
      document.getElementById("viewer").showModal();
    });
    $(".thumbs").on("click", "button", function () {
      $(this).addClass("active").attr("aria-pressed", "true").siblings().removeClass("active").attr("aria-pressed", "false");
      $("#mainPhoto").html(mediaHtml(r, photos[this.dataset.photo]));
    });
    initOrder(r);
    $("#goOrder").on("click", () => {
      document.getElementById("orderForm").scrollIntoView();
      document.getElementById("orderType").focus({ preventScroll: true });
    });
    api.get(`/public/realestates/${id}/similar`, { limit: 3 }).then(list => {
      if (list.length) $("#similar").html(`<div class="section-head"><h2>Tin tương tự</h2></div><div class="floor">${cardsHtml(list)}</div>`);
    }).catch(e => $("#similar").html(errorHtml(e)));
  }

  function initOrder(r) {
    $("#orderBox").html($("#orderTemplate").html());
    const $form = $("#orderForm");
    const allowed = { 0: ORDER_TYPES[0] };
    if (r.request === 0) allowed[1] = ORDER_TYPES[1];
    if (r.priceRent > 0) allowed[2] = ORDER_TYPES[2];
    $("#orderType").html(options(allowed)).on("change", function () {
      $("#visitGroup").toggle(this.value === "0");
      clearFormErrors($form);
    });
    $("#visitDate").attr("min", today());
    const user = currentCustomer();
    if (user) {
      $("#fullName").val(user.name);
      $("#phone").val(user.mobile);
      $("#email").val(user.email);
    }
    $form.on("submit", function (e) {
      e.preventDefault();
      const v = Object.fromEntries($form.serializeArray().map(x => [x.name, x.value.trim()]));
      const order = {
        realestateId: r.id, orderType: +v.orderType, visitDate: v.orderType === "0" ? v.visitDate || null : null,
        fullName: v.fullName, phone: v.phone, email: v.email || null, message: v.message
      };
      if (v.orderType === "0" && !v.visitDate) {
        showFormErrors($form, { errors: { visitDate: "Vui lòng chọn ngày hẹn xem" } });
        $("#visitDate").trigger("focus");
        return;
      }
      const $button = $form.find("button").prop("disabled", true).text("Đang gửi…");
      api.post("/public/orders", order).then(res => {
        $form.attr("role", "status").html(`<h2>Đã gửi yêu cầu</h2><p>Mã đơn của bạn là <strong>#${res.id}</strong>. Nhân viên sẽ gọi số ${esc(order.phone)} để xác nhận.</p>
          ${user ? `<a class="btn btn-line btn-block" href="account.html">Xem đơn của tôi</a>` : ""}`);
      }).catch(err => {
        showFormErrors($form, err);
        $button.prop("disabled", false).text("Gửi yêu cầu");
        $form.find(".is-invalid").first().trigger("focus");
      });
    });
  }
});
