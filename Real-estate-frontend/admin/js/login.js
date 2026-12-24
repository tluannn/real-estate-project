"use strict";
$(function () {
  const api = createApi("re_admin");
  $("#form").on("submit", function (e) {
    e.preventDefault();
    const $button = $(this).find("button").prop("disabled", true);
    api.post("/auth/login", { username: $("#username").val().trim(), password: $("#password").val() })
      .then(s => { api.session.set(s); location.href = "index.html"; })
      .catch(err => showFormErrors($(this), err)).always(() => $button.prop("disabled", false));
  });
});
