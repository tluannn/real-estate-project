"use strict";
$(function () {
  // Chỉ quay lại trang trong cùng website, không nhận địa chỉ ngoài
  const next = new URLSearchParams(location.search).get("next") || "";
  const target = /^[a-z]+\.html(\?[\w=&%.-]*)?$/.test(next) ? next : "account.html";
  if (next.startsWith("post.html")) {
    $("#loginNotice").text("Vui lòng đăng nhập để tiếp tục đăng tin bất động sản.").removeClass("d-none");
  } else if (next.startsWith("account.html")) {
    $("#loginNotice").text("Vui lòng đăng nhập để xem đơn đặt và tin của bạn.").removeClass("d-none");
  }

  bind($("#loginForm"), "/auth/customer/login");
  bind($("#registerForm"), "/auth/customer/register");

  function bind($form, path) {
    $form.on("submit", function (e) {
      e.preventDefault();
      const body = Object.fromEntries($form.serializeArray().map(x => [x.name, x.name === "password" ? x.value : x.value.trim()]));
      if (body.email === "") delete body.email;
      const $button = $form.find("button").prop("disabled", true);
      api.post(path, body).then(s => {
        api.session.set(s);
        location.href = target;
      }).catch(err => showFormErrors($form, err)).always(() => $button.prop("disabled", false));
    });
  }
});
