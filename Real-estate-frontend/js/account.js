"use strict";
$(function () {
  if (!requireLogin()) return;
  const user = currentCustomer();
  $("#who").text([user.name, user.mobile, user.email].filter(Boolean).join(" · "));

  const badge = (map, value, tones) => `<span class="status status-${tones[value] || "off"}">${esc(map[value])}</span>`;
  const empty = (cols, text) => `<tr><td colspan="${cols}" class="text-muted">${text}</td></tr>`;
  const fail = e => $("#accountError").text(e.message).removeClass("d-none");

  function showRows(target, rows, message) {
    const $body = $(target);
    const headers = $body.closest("table").find("th");
    $body.html(rows.join("") || empty(headers.length, message));
    $body.find("td:not([colspan]):not(:last-child)").each(function () {
      this.dataset.label = headers[this.cellIndex].textContent;
    });
  }

  function loadOrders() {
    api.get("/account/orders").then(list => showRows("#orders", list.map(o => `
      <tr><td>#${o.id}</td><td><a href="detail.html?id=${o.realestateId}">Tin số ${o.realestateId}</a></td><td>${esc(ORDER_TYPES[o.orderType])}</td>
      <td>${formatDate(o.visitDate)}</td><td>${formatDate(o.createDate)}</td><td>${badge(ORDER_STATUS, o.status, { 0: "wait", 1: "ok", 2: "ok", 3: "bad" })}</td>
      <td class="text-right">${o.status === 0 ? `<button class="btn btn-sm btn-line" data-cancel="${o.id}">Huỷ đơn</button>` : ""}</td></tr>`), "Bạn chưa đặt đơn nào. Mở một tin để đặt lịch xem.")).catch(fail);
  }

  function loadListings() {
    api.get("/account/listings").then(list => showRows("#listings", list.map(r => `
      <tr><td>${r.id}</td><td>${r.status === 1 ? `<a href="detail.html?id=${r.id}">${esc(r.title)}</a>` : esc(r.title)}</td><td>${listingPrice(r)}</td>
      <td>${formatDate(r.dateCreate)}</td><td>${badge(LISTING_STATUS, r.status, { 0: "wait", 1: "ok", 2: "bad" })}</td>
      <td class="text-right text-nowrap">${r.status !== 3 ? `<a class="btn btn-sm btn-line" href="post.html?id=${r.id}">Sửa</a>` : ""}
      ${r.status < 2 ? `<button class="btn btn-sm btn-line" data-hide="${r.id}">Ẩn tin</button>` : ""}</td></tr>`), "Bạn chưa đăng tin nào.")).catch(fail);
  }

  $("#orders").on("click", "[data-cancel]", function () {
    if (confirm("Huỷ đơn #" + $(this).data("cancel") + "?")) api.put(`/account/orders/${$(this).data("cancel")}/cancel`).then(loadOrders).catch(fail);
  });
  $("#listings").on("click", "[data-hide]", function () {
    if (confirm("Ẩn tin này khỏi trang? Muốn hiện lại, bạn bấm Sửa rồi gửi duyệt.")) api.put(`/account/listings/${$(this).data("hide")}/hide`).then(loadListings).catch(fail);
  });
  loadOrders();
  loadListings();
});
