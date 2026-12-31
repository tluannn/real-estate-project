"use strict";

// URL và API đều dùng đồng nguyên. Chỉ nhận dấu chấm phân nhóm khi nhập trên form.
function priceBounds(params, formatted = false) {
  const result = {};
  for (const field of ["minPrice", "maxPrice"]) {
    let value = String(params[field] ?? "").trim();
    if (!value) continue;
    if (formatted && /^\d{1,3}(?:\.\d{3})+$/.test(value)) value = value.replaceAll(".", "");
    if (!/^\d+$/.test(value) || !Number.isSafeInteger(Number(value))) {
      return { field, error: "Nhập số đồng nguyên từ 0 đến 9.007.199.254.740.991. Dùng dấu chấm để tách hàng nghìn." };
    }
    result[field] = Number(value);
  }
  if (result.minPrice > result.maxPrice) return { field: "maxPrice", error: "Giá tối đa phải bằng hoặc lớn hơn giá tối thiểu." };
  return result;
}

function setupPrices(form) {
  const $select = $("#price");
  $(form).find(".fields, .primary-filters").after('<fieldset id="customPrice" hidden disabled>' +
    '<legend id="priceHint"></legend>' +
    '<div class="price-pair">' +
    '<div><label for="minPrice">Giá tối thiểu</label><input class="form-control" name="minPrice" id="minPrice" inputmode="numeric" aria-describedby="priceHint priceError" placeholder="Không giới hạn"></div>' +
    '<div><label for="maxPrice">Giá tối đa</label><input class="form-control" name="maxPrice" id="maxPrice" inputmode="numeric" aria-describedby="priceHint priceError" placeholder="Không giới hạn"></div>' +
    '</div><div id="priceError" role="alert"></div></fieldset>');
  const $box = $("#customPrice");
  const $inputs = $box.find("input");
  const clear = () => {
    $("#priceError").text("");
    $inputs.removeAttr("aria-invalid");
  };
  function toggle() {
    const custom = $select.val() === "custom";
    $box.prop({ hidden: !custom, disabled: !custom });
    clear();
  }
  $select.attr("aria-controls", "customPrice").on("change", toggle);
  $inputs.on("input", clear);
  function showError(result) {
    $("#priceError").text(result.error);
    $("#" + result.field).attr("aria-invalid", "true").trigger("focus");
  }
  function restore(p) {
    const req = p.request ?? "";
    const custom = !!(p.minPrice || p.maxPrice);
    $select.html(priceOptions(req) + '<option value="custom">Tự nhập giá</option>').val(custom ? "custom" : p.price || "");
    $("#priceHint").text((isRent(+req) ? "Giá thuê (đồng/tháng)" : req === "" ? "Giá (đồng, tin thuê tính theo tháng)" : "Giá mua bán (đồng)") +
      " · Có thể bỏ trống một hoặc cả hai ô");
    $("#minPrice").val(p.minPrice ?? "");
    $("#maxPrice").val(p.maxPrice ?? "");
    toggle();
    const bounds = priceBounds(p);
    if (custom && p.price) {
      showError({ field: "minPrice", error: "Chỉ dùng một khoảng giá. Kiểm tra và áp dụng lại để dùng giá tự nhập." });
      return false;
    }
    if (bounds.error) {
      showError(bounds);
      return false;
    }
    return true;
  }
  function read() {
    const values = Object.fromEntries($(form).serializeArray().map(x => [x.name, x.value.trim()]));
    if (values.price === "custom") {
      const bounds = priceBounds(values, true);
      if (bounds.error) {
        showError(bounds);
        return null;
      }
      delete values.price;
      Object.assign(values, bounds);
    }
    return clean(values);
  }
  return { restore, read };
}

if (typeof module !== "undefined") module.exports = priceBounds;
