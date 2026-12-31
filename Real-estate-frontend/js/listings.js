"use strict";
/* Trang danh mục. Bộ lọc nằm trên URL, nhờ vậy có thể gửi link và bấm nút Back. */
$(function () {
  function updateHeading(request) {
    const titles = { 0: "Nhà đất bán", 2: "Tin cần mua", 3: "Nhà đất cho thuê", 4: "Tin cần thuê" };
    const title = Object.hasOwn(titles, request) ? titles[request] : "Tất cả nhà đất";
    $("#heading").text(title);
    document.title = title + " | Home24h";
  }
  updateHeading(readUrl().request);

  const SIZE = 12;
  const placeholders = skeletonCardsHtml(SIZE);
  $("#list").attr("aria-busy", "true").html(placeholders);
  const $form = $("#filters");
  const FIELDS = ["keyword", "request", "type", "provinceId", "districtId", "projectId", "price", "acreage", "bedroom", "direction"];

  const prices = setupPrices($form);
  const extra = ["bath", "legalDoc"];
  function extraFilters(stats) {
    const missing = [];
    for (const [key, name, items, suffix] of [
      ["bath", "Số WC", stats?.baths, " WC"], ["legalDoc", "Mã pháp lý", stats?.legalCodes, ""]
    ]) {
      if (!items?.length) {
        missing.push(name);
        continue;
      }
      const choices = Object.fromEntries(items.map(n => [n, (key === "legalDoc" ? "Mã pháp lý " : "") + n + suffix]));
      $(".more-filters").append(`<div class="form-group"><label for="${key}">${name}</label>
        <select class="custom-select" id="${key}" name="${key}">${options(choices, "Bất kỳ")}</select></div>`);
    }
    $("#extraInfo").text(missing.length ? "Chưa có lựa chọn cho bộ lọc " + missing.join(", ") + "." : "");
  }
  FIELDS.push(...extra, "minPrice", "maxPrice");
  $("#request").html(options(REQUESTS, "Tất cả"));
  $("#type").html(options(TYPES, "Mọi loại"));
  $("#direction").html(options(DIRECTIONS, "Mọi hướng"));

  let districtTicket = 0;
  const loadDistricts = provinceId => {
    const ticket = ++districtTicket;
    const $d = $("#districtId").html(`<option value="">Mọi quận/huyện</option>`).prop("disabled", !provinceId);
    return provinceId
      ? api.get("/public/districts", { provinceId }).then(list => ticket === districtTicket && $d.append(list.map(d => `<option value="${d.id}">${esc(d.name)}</option>`)))
      : $.Deferred().resolve();
  };

  $("#provinceId").on("change", function () { loadDistricts(this.value); });
  $("#request").on("change", function () { prices.restore({ request: this.value }); });
  $("#sort").on("change", function () { go({ ...readUrl(), sort: this.value, page: "" }); });
  $("#applied").on("click", "button", function () {
    const filters = readUrl();
    delete filters[this.dataset.field];
    if (this.dataset.field === "provinceId") delete filters.districtId;
    if (this.dataset.field === "request") {
      delete filters.price;
      delete filters.minPrice;
      delete filters.maxPrice;
    }
    go({ ...filters, page: "" });
  });

  $form.on("submit", function (e) {
    e.preventDefault();
    const values = prices.read();
    if (!values) return;
    $("#filterBox").collapse("hide");
    if (window.innerWidth < 992) $form[0].scrollIntoView();
    go({ ...values, sort: $("#sort").val() === "newest" ? "" : $("#sort").val() });
  });
  $("#pages").on("click", "a", function (e) {
    e.preventDefault();
    go({ ...readUrl(), page: $(this).data("page") });
    window.scrollTo(0, 0);
  });
  window.addEventListener("popstate", applyUrl);

  function readUrl() {
    return Object.fromEntries(new URLSearchParams(location.search));
  }

  function go(params) {
    const query = $.param(clean(params));
    history.pushState(null, "", "listings.html" + (query ? "?" + query : ""));
    applyUrl();
  }

  /** Đưa giá trị trên URL vào form rồi tải tin. */
  function applyUrl() {
    const p = readUrl();
    updateHeading(p.request);
    renderLayout();
    updateHeart();
    FIELDS.forEach(f => $("#" + f).val(p[f] || ""));
    const valid = prices.restore(p);
    const invalidExtra = extra.some(k => p[k] && !$("#" + k).val());
    const invalidPreset = p.price && !PRICE_RANGES[isRent(+p.request) ? "rent" : "sale"].some(([v]) => v === p.price);
    $("#sort").val(p.sort || "newest");
    const districts = loadDistricts(p.provinceId);
    const ticket = districtTicket;
    districts.always(() => {
      if (ticket !== districtTicket) return;
      $("#districtId").val(p.districtId || "");
      const chipFields = [...FIELDS, "minAcreage", "maxAcreage"];
      const chips = chipFields.filter(f => p[f]).map(f => {
        let label = f === "keyword" ? p[f] : $("#" + f + " option:selected").text();
        if (["minPrice", "maxPrice"].includes(f)) {
          label = (f === "minPrice" ? "Từ " : "Đến ") + (priceBounds(p).error ? p[f] : numberVi.format(+p[f])) + " đ" + (isRent(+p.request) ? "/tháng" : "");
        } else if (f === "minAcreage") {
          label = "Từ " + numberVi.format(+p[f]) + " m²";
        } else if (f === "maxAcreage") {
          label = "Đến " + numberVi.format(+p[f]) + " m²";
        }
        if (!label || (f === "price" && invalidPreset)) label = f + " · " + p[f];
        const name = f === "minAcreage" ? "Diện tích tối thiểu" : f === "maxAcreage" ? "Diện tích tối đa" : $("label[for=" + f + "]").text();
        return `<button type="button" data-field="${f}" aria-label="Bỏ ${esc(name)}: ${esc(label)}">${esc(label || name)} <span aria-hidden="true">×</span></button>`;
      });
      $("#applied").html(chips.length ? chips.join("") + '<a href="listings.html">Xoá tất cả</a>' : "");
    });
    if (!valid || invalidExtra || invalidPreset) {
      ++latest;
      $("#summary").text("Cần kiểm tra bộ lọc");
      $("#range, #pages").empty();
      $("#list").attr("aria-busy", "false").html(noteHtml("Hãy sửa hoặc bỏ bộ lọc không hợp lệ hoặc chưa được hỗ trợ.", true));
      return;
    }
    load(p);
  }

  let latest = 0;
  function load(p) {
    const ticket = ++latest;
    const bounds = priceBounds(p);
    const [minPrice, maxPrice] = p.price ? p.price.split("-") : [bounds.minPrice, bounds.maxPrice];
    const [presetMinA, presetMaxA] = (p.acreage || "-").split("-");
    const minAcreage = p.acreage ? presetMinA : p.minAcreage;
    const maxAcreage = p.acreage ? presetMaxA : p.maxAcreage;
    const page = Math.max((parseInt(p.page, 10) || 1) - 1, 0);
    if (!$("#list .skeleton").length) $("#list").attr("aria-busy", "true").html(placeholders);
    api.get("/public/realestates", {
      keyword: p.keyword, request: p.request, type: p.type, provinceId: p.provinceId, districtId: p.districtId,
      projectId: p.projectId, bedroom: p.bedroom, bath: p.bath, legalDoc: p.legalDoc, direction: p.direction, sort: p.sort,
      // Backend cũ vẫn trả tin thỏa thuận nếu chỉ nhập cận dưới 0.
      minPrice: minPrice === 0 && maxPrice === undefined ? 1 : minPrice,
      maxPrice, minAcreage, maxAcreage, page, size: SIZE
    }).then(r => ticket === latest && render(r))
      .catch(e => { if (ticket === latest) { $("#list").html(errorHtml(e)); $("#summary, #range").text(""); $("#pages").empty(); } })
      .always(() => ticket === latest && $("#list").attr("aria-busy", "false"));
  }

  function render(r) {
    $("#summary").text(`${numberVi.format(r.totalElements)} tin phù hợp`);
    $("#range").text(r.content.length ? `Hiển thị ${r.page * r.size + 1}–${r.page * r.size + r.content.length} trong ${numberVi.format(r.totalElements)} tin` : "");
    $("#list").html(r.content.length ? cardsHtml(r.content)
      : noteHtml(`Không có tin nào khớp bộ lọc. Hãy bỏ bớt điều kiện hoặc <a href="listings.html">xem tất cả tin</a>.`));
    $("#pages").html(pagesHtml(r.page + 1, r.totalPages));
  }

  /** Hiện trang đầu, trang cuối và hai trang quanh trang hiện tại. */
  function pagesHtml(current, total) {
    if (total <= 1) return "";
    const item = (n, text, cls = "") => `<li class="page-item ${cls}"><a class="page-link" href="#" data-page="${n}"${cls === "active" ? ' aria-current="page"' : ""}>${text}</a></li>`;
    let html = current > 1 ? item(current - 1, "Trước") : "";
    let last = 0;
    for (let n = 1; n <= total; n++) {
      if (n !== 1 && n !== total && Math.abs(n - current) > 2) continue;
      if (n - last > 1) html += `<li class="page-item disabled"><span class="page-link">…</span></li>`;
      html += item(n, n, n === current ? "active" : "");
      last = n;
    }
    return html + (current < total ? item(current + 1, "Sau") : "");
  }

  function showAiBanner(note) {
    const $banner = $("#aiBanner");
    if (!note?.summary) {
      $banner.prop("hidden", true).empty();
      return;
    }
    $banner.html(
      `<div class="ai-banner-body">${homeAi.modeBadgeHtml(note.mode)}<span>${esc(note.summary)}</span></div>` +
      `<button type="button" class="ai-banner-close" aria-label="Đóng thông báo AI"><i class="fas fa-times" aria-hidden="true"></i></button>`
    ).prop("hidden", false);
  }
  $("#aiBanner").on("click", ".ai-banner-close", () => $("#aiBanner").prop("hidden", true).empty());

  const initialAi = homeAi.consumeSearchNote();
  if (initialAi) {
    showAiBanner(initialAi);
  }
  // Cho phép khung chatbox AI bên phải áp dụng bộ lọc ngay trên trang danh mục.
  window.homeAiApplyListingsFilter = (params, note) => {
    showAiBanner(note);
    go(params);
    window.scrollTo(0, 0);
  };

  $.when(
    api.get("/public/stats").then(extraFilters, () => extraFilters(null)),
    api.get("/public/provinces").then(list => $("#provinceId").append(list.map(x => `<option value="${x.id}">${esc(x.name)}</option>`))),
    api.get("/public/projects").then(list => $("#projectId").append(list.map(x => `<option value="${x.id}">${esc(x.name)}</option>`)))
  ).always(applyUrl);
});
