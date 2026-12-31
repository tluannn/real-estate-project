"use strict";

// Chỉ tạo dữ liệu trình bày và gợi ý đối chiếu. Không ghi ngược vào bản tin.
const listingQuality = (() => {
  const fold = s => String(s ?? "").normalize("NFD").replace(/\p{M}/gu, "")
    .toLowerCase().replaceAll("đ", "d").replace(/\s+/g, " ").trim();

  function placeKey(s) {
    return fold(s).replace(/^(tp\.?\s*|thanh pho )/, "").replace(/^hcm$/, "ho chi minh")
      .replace(/^q\.?\s*(?=\d)/, "quan ").replace(/^p\.?\s*(?=\d)/, "phuong ");
  }

  function address(r, short = false) {
    const parts = [];
    function add(part) {
      const value = part?.trim();
      if (value && !parts.some(p => placeKey(p) === placeKey(value))) parts.push(value);
    }
    (r.address || "").split(",").forEach(add);
    if (!short || !parts.length) {
      const street = fold(r.street).replace(/^duong /, "");
      const included = parts.some(p => fold(p).replace(/^\d[\w./-]*\s+/, "").replace(/^duong /, "") === street);
      if (!included) add(r.street);
      add(r.ward);
    }
    add(r.district);
    if (!short || !parts.length) add(r.province);
    return parts.join(", ");
  }

  function map(r) {
    if (Number.isFinite(r.lat) && Number.isFinite(r.lng) && Math.abs(r.lat) <= 90 &&
        Math.abs(r.lng) <= 180 && (r.lat !== 0 || r.lng !== 0)) {
      return { query: r.lat + "," + r.lng, coordinates: true };
    }
    const query = address(r) || r.project?.trim();
    return query ? { query, coordinates: false } : null;
  }

  function conflicts(r) {
    const t = fold(r.title);
    const issues = [];
    const rent = /\bcho thue\b/.test(t);
    // "ban công" cũng thành "ban" nếu chỉ xét chuỗi đã bỏ dấu.
    const sale = /(?:^|\s)bán\b/iu.test(r.title) || /^ban (can ho|nha|dat)\b/.test(t);
    const offer = rent === sale ? null : rent ? 3 : 0;
    const terms = ["bán", "", "cần mua", "cho thuê", "cần thuê"];
    if (offer !== null && terms[r.request] && offer !== r.request) {
      issues.push("Tiêu đề ghi " + terms[offer] + ", nhu cầu đã chọn là " + terms[r.request] + ".");
    }
    const beds = t.match(/\b(\d+)\s*(?:pn|phong ngu)\b/);
    if (beds && r.bedroom > 0 && +beds[1] !== r.bedroom) {
      issues.push("Tiêu đề ghi " + beds[1] + " PN, thông số ghi " + r.bedroom + " PN.");
    }
    const prices = [...t.matchAll(/\b(\d+(?:[.,]\d+)?)\s*(trieu|tr|ty)\b/g)];
    const price = [3, 4].includes(r.request) ? r.priceRent : r.price;
    if (prices.length === 1 && !/\/\s*m|moi m|ty\s*\d/.test(t)) {
      const [, value, unit] = prices[0];
      const amount = Math.round(Number(value.replace(",", ".")) * (unit === "ty" ? 1e9 : 1e6));
      if (Number.isSafeInteger(amount) && price > 0 && amount !== price && !(offer === 3 && amount === r.priceRent)) {
        issues.push("Tiêu đề ghi " + amount.toLocaleString("vi-VN") + " đ, giá dùng để lọc là " + price.toLocaleString("vi-VN") + " đ.");
      }
    }
    if (r.furnitureType === 0 && /\b(full (noi that|nt)|day du noi that|noi that day du)\b/.test(t)) {
      issues.push("Tiêu đề ghi đầy đủ nội thất, thông số ghi cơ bản.");
    }
    return issues;
  }

  function duplicateKey(r) {
    if (!fold(r.title) || !fold(r.address) || r.type == null || r.projectId == null) return null;
    return JSON.stringify([r.type, r.projectId, fold(r.title), fold(r.address)]);
  }

  function duplicateGroups(rows) {
    const groups = new Map();
    for (const r of rows) {
      const key = duplicateKey(r);
      if (!key) continue;
      if (!groups.has(key)) groups.set(key, []);
      groups.get(key).push(r.id);
    }
    return [...groups.values()].filter(ids => ids.length > 1);
  }

  const old = (r, now = Date.now()) => now - Date.parse(r.dateCreate) >= 180 * 86400000;
  function unitPrice(r, issues = conflicts(r)) {
    const rent = [3, 4].includes(r.request);
    const amount = rent ? r.priceRent : r.price;
    if (!(r.acreage > 0 && amount > 0) || issues.length) return "";
    const v = Math.round(amount / r.acreage);
    if (!Number.isSafeInteger(v) || v <= 0) return "";
    const label = v >= 1e6 ? (v / 1e6).toLocaleString("vi-VN", { maximumFractionDigits: 2 }) + " triệu" :
      v.toLocaleString("vi-VN") + " đ";
    return "≈ " + label + "/m²" + (rent ? "/tháng" : "");
  }
  return { address, map, conflicts, duplicateKey, duplicateGroups, old, unitPrice };
})();

if (typeof module !== "undefined") module.exports = listingQuality;
