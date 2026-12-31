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
