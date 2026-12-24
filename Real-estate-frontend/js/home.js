"use strict";
$(function () {
  const scenes = ["apartment-1", "house-1", "apartment-3"];
  let slide = 0;
  $(".slides button").on("click", function () {
    slide = (slide + Number(this.dataset.step) + scenes.length) % scenes.length;
    $("#scene").attr("src", "img/" + scenes[slide] + ".jpg");
    $("#counter").text(String(slide + 1).padStart(2, "0"));
  });

  $("#type").html(options(TYPES, "Mọi loại"));
  const $request = $("[name=request]");
  const fillPrice = () => $("#price").html(priceOptions($request.filter(":checked").val()));
  $request.on("change", fillPrice);
  fillPrice();

  // Bỏ ô trống để địa chỉ trang danh mục gọn
  $("#searchForm").on("submit", function (e) {
    e.preventDefault();
    location.href = "listings.html?" + $.param($(this).serializeArray().filter(x => x.value.trim() !== ""));
  });

  api.get("/public/stats").then(s => {
    $("#projectId").append(s.projects.map(p => `<option value="${p.id}">${esc(p.name)}</option>`));
    const photos = ["apartment-2", "apartment-3", "apartment-1"];
    $("#projectPhotos").html(s.projects.slice(0, 3).map((p, i) => `
      <a href="listings.html?projectId=${p.id}">
        <img loading="lazy" src="img/${photos[i]}.jpg" alt="">
        <span class="drawn-note">Ảnh minh hoạ</span>
        <strong>${esc(p.name)} <small>${p.count} tin ↗</small></strong>
      </a>`).join("") || noteHtml("Chưa có dự án."));
    $("#projectList").html(s.projects.slice(3).map(p => `<a href="listings.html?projectId=${p.id}">${esc(p.name)}<small>${p.count} tin</small></a>`).join(""));
    $("#saleCount").text(s.byRequest[0] || 0);
    $("#rentCount").text(s.byRequest[3] || 0);
    const total = Object.values(s.byRequest).reduce((a, b) => a + b, 0);
    if (total) $("#heroLead").text(`Khám phá ${numberVi.format(total)} tin nhà đất đang bán và cho thuê.`);
  }).catch(e => {
    $("#projectId").prop("disabled", true).html('<option>Chưa tải được</option>');
    $("#projectPhotos").html(errorHtml(e));
  });

  const load = (request, target) => api.get("/public/realestates", { request, size: 6 })
    .then(p => $(target).html(cardsHtml(p.content) || noteHtml("Chưa có tin.")))
    .catch(e => $(target).html(errorHtml(e)));
  load(0, "#saleList");
  load(3, "#rentList");
});
