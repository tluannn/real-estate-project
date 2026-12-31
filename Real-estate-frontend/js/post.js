"use strict";
/* Đăng tin mới, hoặc sửa tin khi URL có ?id= */
$(function () {
  if (!requireLogin()) return;
  const id = parseInt(new URLSearchParams(location.search).get("id"), 10) || null;
  const $form = $("#postForm");
  let photos = [];
  let uploading = 0, sending = false, wasRent = false;
  const $button = $form.find("button.btn-accent");
  const updateButton = () => $button.prop("disabled", sending || uploading > 0).text(uploading ? "Đang tải ảnh…" : "Gửi tin");

  $("#request").html(options(REQUESTS));
  $("#type").html(options(TYPES)).val("2");
  $("#direction").html(options(DIRECTIONS, "Chưa rõ"));
  $("#furnitureType").html(options(FURNITURE, "Chưa rõ"));

  const $location = $("#provinceId, #districtId, #wardsId");
  $location.select2({ width: "100%", language: "vi" });
  const pending = {};
  function reset(selector, text) {
    pending[selector] = null;
    $(selector).empty().append(new Option(text, "")).trigger("change.select2");
  }
  function fill(selector, path, params, placeholder) {
    reset(selector, placeholder);
    const request = pending[selector] = api.get(path, params);
    return request.then(list => {
      if (pending[selector] !== request) return;
      $(selector).append(list.map(x => new Option(x.name, x.id))).trigger("change.select2");
    });
  }
  function loadDistricts(provinceId) {
    reset("#wardsId", "Chọn quận trước");
    if (!provinceId) return reset("#districtId", "Chọn tỉnh trước");
    return fill("#districtId", "/public/districts", { provinceId }, "Chọn quận/huyện");
  }
  function loadWards(districtId) {
    if (!districtId) return reset("#wardsId", "Chọn quận trước");
    return fill("#wardsId", "/public/wards", { districtId }, "Chọn phường/xã");
  }
  const loadError = err => showFormErrors($form, err);

  const updateAmount = () => {
    $("#amountLabel").text(isRent(+$("#request").val()) ? "Giá thuê một tháng (đồng)" : "Giá (đồng)");
    $("#amountText").text($("#amount").val() > 0 ? formatMoney(+$("#amount").val()) : "");
  };
  // Giá bán và giá thuê chênh nhau hàng trăm lần, không giữ lại số cũ khi đổi nhu cầu
  $("#request").on("change", function () {
    const rent = isRent(+this.value);
    if (rent !== wasRent) $("#amount").val("");
    wasRent = rent;
  });
  $("#request, #amount").on("input change", updateAmount);
  $("#provinceId").on("change", function () { loadDistricts(this.value)?.catch(loadError); });
  $("#districtId").on("change", function () { loadWards(this.value)?.catch(loadError); });

  const drawPhotos = () => $("#photos").html(photos.map((p, i) => `<figure><img src="${photoUrl(p)}" alt="Ảnh ${i + 1}"><button type="button" data-remove="${i}" aria-label="Bỏ ảnh ${i + 1}">×</button></figure>`).join(""));
  $("#photos").on("click", "[data-remove]", function () { photos.splice($(this).data("remove"), 1); drawPhotos(); });
  $("#files").on("dragenter dragover", function (e) {
    e.preventDefault();
    $(this).addClass("is-dragover");
  }).on("dragleave drop", function (e) {
    e.preventDefault();
    $(this).removeClass("is-dragover");
    if (e.type === "drop") uploadPhotos([...e.originalEvent.dataTransfer.files]);
  }).on("change", function () {
    const files = [...this.files];
    this.value = "";
    uploadPhotos(files);
  });

  async function uploadPhotos(files) {
    if (!files.length || sending) return;
    const accepted = document.getElementById("files").accept.split(",");
    const failed = [];
    uploading++;
    updateButton();
    for (const file of files) {
      if (!accepted.includes(file.type) || !file.size || file.size > 5 * 1024 * 1024) {
        failed.push(file.name + " (chọn ảnh JPG, PNG hoặc GIF tối đa 5 MB)");
        continue;
      }
      try {
        photos.push(await api.upload(file));
        drawPhotos();
      } catch (e) {
        failed.push(`${file.name} (${e.message})`);
      }
    }
    uploading--;
    updateButton();
    if (failed.length) showFormErrors($form, { message: "Ảnh chưa tải lên được, vui lòng chọn lại: " + failed.join(", ") });
  }

  loadDistricts("");
  updateAmount();
  $.when(fill("#provinceId", "/public/provinces", null, "Chọn tỉnh/thành"), fill("#projectId", "/public/projects", null, "Không thuộc dự án")).then(async () => {
    if (!id) return;
    const r = await api.get("/account/listings/" + id);
    $("#postTitle").text((r.status === 4 ? "Đăng lại tin số " : "Sửa tin số ") + id);
    await loadDistricts(r.provinceId);
    await loadWards(r.districtId);
    ["title", "request", "type", "provinceId", "districtId", "wardsId", "projectId", "address", "acreage", "direction", "bedroom", "bath", "furnitureType", "description"]
      .forEach(f => $form.find(`[name=${f}]`).val(r[f] === null ? "" : String(r[f])));
    $location.trigger("change.select2");
    wasRent = isRent(r.request);
    $("#amount").val(wasRent ? r.priceRent : r.price);
    photos = photosOf(r.photo);
    drawPhotos();
    updateAmount();
  }).catch(err => {
    if (id && err.status === 404) location.replace("account.html");
    else loadError(err);
  });

  // Cầu nối với khung chatbox AI bên phải: điền form tự động và soạn mô tả từ thông số hiện tại.
  const draftIdleHtml = '<i class="fas fa-pen-nib" aria-hidden="true"></i> AI viết mô tả & gợi ý tiêu đề';
  const SAMPLE_RAW = "Cho thuê căn hộ 2PN dự án Kingdom 101, Quận 10, diện tích 77 m², 2 WC, hướng Đông Nam, đầy đủ nội thất, giá 16 triệu/tháng. Địa chỉ: 334 Tô Hiến Thành, Phường 14, Quận 10, TP.HCM.";

  function renderPostWarnings(warnings) {
    const $box = $("#aiPostWarnings");
    const list = (warnings || []).filter(Boolean);
    if (!list.length) {
      $box.prop("hidden", true).empty();
      return;
    }
    $box.html(`<strong><i class="fas fa-exclamation-triangle mr-1" aria-hidden="true"></i>Lưu ý kiểm tra tin:</strong><ul>${list.map(w => `<li>${esc(w)}</li>`).join("")}</ul>`)
      .prop("hidden", false);
  }

  function currentDraftPayload() {
    const v = Object.fromEntries($form.serializeArray().map(x => [x.name, x.value.trim()]));
    const num = x => x === "" || x === undefined ? null : Number(x);
    const req = num(v.request);
    const rent = isRent(req);
    return {
      title: v.title || null,
      request: req,
      type: num(v.type),
      provinceId: num(v.provinceId),
      districtId: num(v.districtId),
      projectId: num(v.projectId),
      address: v.address || null,
      price: rent ? null : num(v.amount),
      priceRent: rent ? num(v.amount) : null,
      acreage: num(v.acreage),
      direction: num(v.direction),
      bedroom: num(v.bedroom),
      bath: num(v.bath),
      furnitureType: num(v.furnitureType),
      notes: null
    };
  }

  async function applyParsedListing(r) {
    const filled = [];
    const setVal = (sel, val, label) => {
      if (val !== null && val !== undefined && val !== "") {
        $(sel).val(String(val));
        filled.push(label);
      }
    };
    setVal("#title", r.title, "tiêu đề");
    setVal("#request", r.request, "nhu cầu");
    setVal("#type", r.type, "loại BĐS");
    if (r.provinceId !== null && r.provinceId !== undefined) {
      $("#provinceId").val(String(r.provinceId)).trigger("change.select2");
      filled.push("tỉnh/thành");
      await loadDistricts(r.provinceId);
      if (r.districtId !== null && r.districtId !== undefined) {
        $("#districtId").val(String(r.districtId)).trigger("change.select2");
        filled.push("quận/huyện");
        await loadWards(r.districtId);
        if (r.wardsId !== null && r.wardsId !== undefined) {
          $("#wardsId").val(String(r.wardsId)).trigger("change.select2");
        }
      }
    }
    setVal("#projectId", r.projectId, "dự án");
    setVal("#address", r.address, "địa chỉ");
    wasRent = isRent(+$("#request").val());
    const amount = wasRent ? r.priceRent : r.price;
    if (amount > 0) {
      $("#amount").val(amount);
      filled.push(wasRent ? "giá thuê" : "giá bán");
    }
    updateAmount();
    setVal("#acreage", r.acreage, "diện tích");
    setVal("#direction", r.direction, "hướng");
    setVal("#bedroom", r.bedroom, "phòng ngủ");
    setVal("#bath", r.bath, "WC");
    setVal("#furnitureType", r.furnitureType, "nội thất");
    setVal("#description", r.description, "mô tả");
    $("#aiTitleSuggest").prop("hidden", true).empty();
    renderPostWarnings(r.warnings);
    if (filled.length) showToast("Đã điền " + filled.length + " mục vào biểu mẫu", "success");
    return filled;
  }

  async function runDraft() {
    const r = await homeAi.draftListing(currentDraftPayload());
    if (r.description) $("#description").val(r.description);
    const $suggest = $("#aiTitleSuggest");
    if (r.title && !$("#title").val().trim()) {
      $("#title").val(r.title);
      $suggest.prop("hidden", true).empty();
    } else if (r.title && r.title.trim() !== $("#title").val().trim()) {
      $suggest.html(
        `<span><strong>Tiêu đề gợi ý:</strong> ${esc(r.title)}</span>` +
        `<button type="button" class="btn btn-sm btn-line" id="applyAiTitle">Áp dụng tiêu đề</button>`
      ).prop("hidden", false);
      $("#applyAiTitle").one("click", () => {
        $("#title").val(r.title);
        $suggest.prop("hidden", true).empty();
      });
    }
    renderPostWarnings(r.warnings);
    showToast("Đã soạn xong mô tả tin", "success");
    return r;
  }

  window.homeAiPostBridge = {
    sampleText: SAMPLE_RAW,
    applyParsed: applyParsedListing,
    runDraft
  };

  $("#aiDraftBtn").on("click", async function () {
    const $btn = $(this);
    homeAi.setBusy($btn, true, draftIdleHtml, "Đang soạn mô tả…");
    try {
      await runDraft();
    } catch (err) {
      showFormErrors($form, err);
    } finally {
      homeAi.setBusy($btn, false, draftIdleHtml);
    }
  });

  $form.on("submit", function (e) {
    e.preventDefault();
    if (sending || uploading) return;
    const v = Object.fromEntries($form.serializeArray().map(x => [x.name, x.value.trim()]));
    const number = x => x === "" || x === undefined ? null : Number(x);
    const rent = isRent(+v.request);
    const body = {
      title: v.title, address: v.address, description: v.description, photo: photos.join(","),
      price: rent ? null : number(v.amount), priceRent: rent ? number(v.amount) : null
    };
    ["request", "type", "provinceId", "districtId", "wardsId", "projectId", "acreage", "direction", "bedroom", "bath", "furnitureType"].forEach(f => { body[f] = number(v[f]); });
    sending = true;
    updateButton();
    (id ? api.put("/account/listings/" + id, body) : api.post("/account/listings", body))
      .then(() => { location.href = "account.html"; })
      .catch(err => {
        if (err.errors?.price || err.errors?.priceRent) err.errors.amount = err.errors.price || err.errors.priceRent;
        showFormErrors($form, err);
        sending = false;
        updateButton();
        const $invalid = $form.find(".is-invalid").first();
        if ($invalid.is($location)) $invalid.select2("open");
        else $invalid.trigger("focus");
      });
  });
});
