"use strict";
/* Đăng tin mới, hoặc sửa tin khi URL có ?id= */
$(function () {
  if (!requireLogin()) return;
  const id = parseInt(new URLSearchParams(location.search).get("id"), 10) || null;
  const $form = $("#postForm");
  let photos = [];

  $("#request").html(options(REQUESTS));
  $("#type").html(options(TYPES)).val("2");
  $("#direction").html(options(DIRECTIONS, "Chưa rõ"));
  $("#furnitureType").html(options(FURNITURE, "Chưa rõ"));

  const fill = (selector, path, params, placeholder) => api.get(path, params).then(list =>
    $(selector).html(`<option value="">${placeholder}</option>` + list.map(x => `<option value="${x.id}">${esc(x.name)}</option>`).join("")));
  const loadDistricts = p => { $("#wardsId").html(`<option value="">Chọn quận trước</option>`); return p ? fill("#districtId", "/public/districts", { provinceId: p }, "Chọn quận/huyện") : $("#districtId").html(`<option value="">Chọn tỉnh trước</option>`); };
  const loadWards = d => d ? fill("#wardsId", "/public/wards", { districtId: d }, "Chọn phường/xã") : null;

  const updateAmount = () => {
    $("#amountLabel").text(isRent(+$("#request").val()) ? "Giá thuê một tháng (đồng)" : "Giá (đồng)");
    $("#amountText").text($("#amount").val() > 0 ? formatMoney(+$("#amount").val()) : "");
  };
  $("#request, #amount").on("input change", updateAmount);
  $("#provinceId").on("change", function () { loadDistricts(this.value); });
  $("#districtId").on("change", function () { loadWards(this.value); });

  const drawPhotos = () => $("#photos").html(photos.map((p, i) => `<figure><img src="${photoUrl(p)}" alt="Ảnh ${i + 1}"><button type="button" data-remove="${i}" aria-label="Bỏ ảnh ${i + 1}">×</button></figure>`).join(""));
  $("#photos").on("click", "[data-remove]", function () { photos.splice($(this).data("remove"), 1); drawPhotos(); });
  $("#files").on("change", async function () {
    const files = [...this.files];
    this.value = "";
    for (const file of files) {
      try {
        photos.push(await api.upload(file));
        drawPhotos();
      } catch (e) {
        showFormErrors($form, { message: `${file.name}: ${e.message}` });
      }
    }
  });

  loadDistricts("");
  updateAmount();
  $.when(fill("#provinceId", "/public/provinces", null, "Chọn tỉnh/thành"), fill("#projectId", "/public/projects", null, "Không thuộc dự án")).then(async () => {
    if (!id) return;
    const r = (await api.get("/account/listings")).find(x => x.id === id);
    if (!r) { location.replace("account.html"); return; }
    $("#postTitle").text("Sửa tin số " + id);
    await loadDistricts(r.provinceId);
    await loadWards(r.districtId);
    ["title", "request", "type", "provinceId", "districtId", "wardsId", "projectId", "address", "acreage", "direction", "bedroom", "bath", "furnitureType", "description"]
      .forEach(f => $form.find(`[name=${f}]`).val(r[f] === null ? "" : String(r[f])));
    $("#amount").val(isRent(r.request) ? r.priceRent : r.price);
    photos = photosOf(r.photo);
    drawPhotos();
    updateAmount();
  });

  $form.on("submit", function (e) {
    e.preventDefault();
    const v = Object.fromEntries($form.serializeArray().map(x => [x.name, x.value.trim()]));
    const number = x => x === "" || x === undefined ? null : Number(x);
    const rent = isRent(+v.request);
    const body = {
      title: v.title, address: v.address, description: v.description, photo: photos.join(","),
      price: rent ? null : number(v.amount), priceRent: rent ? number(v.amount) : null
    };
    ["request", "type", "provinceId", "districtId", "wardsId", "projectId", "acreage", "direction", "bedroom", "bath", "furnitureType"].forEach(f => { body[f] = number(v[f]); });
    const $button = $form.find("button.btn-accent").prop("disabled", true);
    (id ? api.put("/account/listings/" + id, body) : api.post("/account/listings", body))
      .then(() => { location.href = "account.html"; })
      .catch(err => {
        if (err.errors?.price || err.errors?.priceRent) err.errors.amount = err.errors.price || err.errors.priceRent;
        showFormErrors($form, err);
        $button.prop("disabled", false);
        $form.find(".is-invalid").first().trigger("focus");
      });
  });
});
