"use strict";

function initOrder(r) {
  $("#orderBox").html(`<form class="panel panel-sticky" id="orderForm" novalidate>
        <h2><i class="far fa-calendar-check"></i> Gửi yêu cầu</h2>
        <p class="small mb-2">Tin #${esc(r.id)} · Gửi đến nhân viên Home24h. Chưa có liên hệ công khai của người đăng.</p>
        ${listingQuality.conflicts(r).length ? '<p class="check-order">Thông tin có mâu thuẫn. Hãy xác nhận nhu cầu và giá trước khi đặt.</p>' : ""}
        <div class="form-group"><label for="orderType">Yêu cầu</label><select class="custom-select" id="orderType" name="orderType"></select></div>
        <div class="form-group" id="visitGroup"><label for="visitDate">Ngày hẹn xem</label><input type="date" class="form-control" id="visitDate" name="visitDate"></div>
        <div class="form-group"><label for="fullName">Họ tên</label><input class="form-control" id="fullName" name="fullName" autocomplete="name"></div>
        <div class="form-group"><label for="phone">Số điện thoại</label><input class="form-control" id="phone" name="phone" inputmode="tel" autocomplete="tel"></div>
        <div class="form-group"><label for="email">Thư điện tử (không bắt buộc)</label><input type="email" class="form-control" id="email" name="email" autocomplete="email"></div>
        <div class="form-group"><label for="message">Lời nhắn</label><textarea class="form-control" id="message" name="message" rows="2" maxlength="1000"></textarea></div>
        <div class="notice notice-error form-error d-none mb-3" role="alert"></div>
        <button class="btn btn-accent btn-block">Gửi yêu cầu</button>
      </form>`);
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
