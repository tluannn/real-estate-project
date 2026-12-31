"use strict";
/* Trợ lý AI Home24h dạng khung chatbox bên phải dùng chung cho mọi trang khách hàng. */
const homeAi = (() => {
  const NOTE_KEY = "home24h.aiSearch";
  const HISTORY_KEY = "home24h.aiChatHistory";
  const OPEN_KEY = "home24h.aiChatOpen";
  const MAX_HISTORY = 20;
  const ACREAGE_PRESETS = ["0-50", "50-70", "70-100", "100-"];

  /* ---------- Bộ phân tích dự phòng trên trình duyệt khi backend chưa khởi động lại (HTTP 404) ---------- */
  const localAi = (() => {
    let catalogCache = null;

    const fold = s => String(s ?? "").normalize("NFD").replace(/\p{M}/gu, "")
      .toLowerCase().replaceAll("đ", "d").replace(/\s+/g, " ").trim();

    function containsWord(text, needle) {
      if (!text || !needle) return false;
      const escaped = needle.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      return new RegExp(`(?<![a-z0-9])${escaped}(?![a-z0-9])`).test(text);
    }

    function districtLabel(d) {
      if (!d) return "";
      const name = String(d.name || "").trim();
      const prefix = String(d.prefix || "").trim();
      if (!prefix || fold(name).startsWith(fold(prefix))) return name;
      return `${prefix} ${name}`;
    }

    async function loadCatalog() {
      if (catalogCache) return catalogCache;
      const [provinces, projects] = await Promise.all([
        api.get("/public/provinces").catch(() => []),
        api.get("/public/projects").catch(() => [])
      ]);
      const hcm = provinces.find(p => fold(p.name).includes("ho chi minh"));
      const districts = hcm ? await api.get("/public/districts", { provinceId: hcm.id }).catch(() => []) : [];
      catalogCache = { provinces, districts, projects, hcmId: hcm?.id ?? null };
      return catalogCache;
    }

    function parseNum(raw) {
      return Number(String(raw).replace(",", "."));
    }

    function parsePrice(f, approx) {
      const range = f.match(/(?:tu\s+)?(\d+(?:[.,]\d+)?)\s*(?:den|-|~|–|toi)\s*(\d+(?:[.,]\d+)?)\s*(ty|ti|trieu|tr)\b/);
      if (range) {
        const a = parseNum(range[1]), b = parseNum(range[2]);
        const bill = range[3] === "ty" || range[3] === "ti";
        const mul = bill ? 1e9 : 1e6;
        const min = Math.round(Math.min(a, b) * mul);
        const max = Math.round(Math.max(a, b) * mul);
        return { min, max, exact: null, implied: bill ? 0 : (max < 2e8 ? 3 : null) };
      }
      const compound = f.match(/\b(\d+)\s*(?:ty|ti)\s*(\d{1,3})(?!\s*(?:pn|phong|m2|m\b|wc|tang|trieu|tr|ty|ti))\b/);
      if (compound) {
        const major = Number(compound[1]);
        const minor = compound[2];
        const frac = Number(minor) / Math.pow(10, minor.length);
        const amount = Math.round((major + frac) * 1e9);
        if (approx) {
          const pad = Math.round(amount * 0.15);
          return { min: Math.max(1, amount - pad), max: amount + pad, exact: amount, implied: 0 };
        }
        return { min: null, max: null, exact: amount, implied: 0 };
      }
      const single = f.match(/(?:(duoi|toi da|khong qua|nho hon|<=|<|tren|tu|toi thieu|it nhat|>=|>|tam|khoang|gan|quanh|gia|~)\s*)?(\d+(?:[.,]\d+)?)\s*(ty|ti|trieu|tr)(?!\s*\/\s*m|\s*moi\s*m)/);
      if (single) {
        const op = (single[1] || "").trim();
        const bill = single[3] === "ty" || single[3] === "ti";
        const amount = Math.round(parseNum(single[2]) * (bill ? 1e9 : 1e6));
        const implied = bill ? 0 : (amount > 0 && amount < 2e8 ? 3 : null);
        if (amount <= 0) return {};
        if (!approx) return { exact: amount, implied };
        if (["duoi", "toi da", "khong qua", "nho hon", "<=", "<"].includes(op)) return { max: amount, implied };
        if (["tren", "tu", "toi thieu", "it nhat", ">=", ">"].includes(op)) return { min: amount, implied };
        const pad = Math.round(amount * 0.15);
        return { min: Math.max(1, amount - pad), max: amount + pad, exact: amount, implied };
      }
      return {};
    }

    function parseAcreage(f) {
      const range = f.match(/(?:tu\s+)?(\d+(?:[.,]\d+)?)\s*(?:den|-|~|–|toi)\s*(\d+(?:[.,]\d+)?)\s*(?:m2|m²|met vuong)/);
      if (range) {
        const a = parseNum(range[1]), b = parseNum(range[2]);
        return { min: Math.min(a, b), max: Math.max(a, b) };
      }
      const single = f.match(/(?:(duoi|toi da|nho hon|<=|<|tren|tu|toi thieu|>=|>|tam|khoang|dt|dien tich)\s*)?(\d+(?:[.,]\d+)?)\s*(?:m2|m²|met vuong)/);
      if (single) {
        const op = (single[1] || "").trim();
        const v = Math.round(parseNum(single[2]) * 100) / 100;
        if (v <= 0) return {};
        if (["duoi", "toi da", "nho hon", "<=", "<"].includes(op)) return { max: v, exact: v };
        if (["tren", "tu", "toi thieu", ">=", ">"].includes(op)) return { min: v, exact: v };
        return { exact: v };
      }
      return {};
    }

    function parseQuery(raw, catalog, approxPrice = true) {
      const f = fold(raw);
      const filters = {};
      const chips = [];

      let request = null;
      if (f.includes("cho thue") || /\bthue\b/.test(f)) request = 3;
      else if (f.includes("can mua") && f.includes("dang tin")) request = 2;
      else if (f.includes("can ban") || /\bmua\b/.test(f) || /(?:^|\s)bán\b/iu.test(raw) || /^ban (can ho|nha|dat)\b/.test(f)) request = 0;

      let type = null;
      if (f.includes("phong tro") || f.includes("o ghep")) type = 5;
      else if (f.includes("van phong") || f.includes("office")) type = 3;
      else if (f.includes("mat bang") || f.includes("shophouse") || f.includes("kinh doanh")) type = 4;
      else if (f.includes("can ho") || f.includes("chung cu") || f.includes("studio") || f.includes("duplex") || f.includes("penthouse")) type = 2;
      else if (f.includes("nha o") || f.includes("nha pho") || f.includes("nha rieng") || f.includes("biet thu") || (/\bnha\b/.test(f) && !f.includes("nha dat") && !f.includes("nha tro"))) type = 1;
      else if (f.includes("dat nen") || f.includes("lo dat") || /\bdat\b/.test(f)) type = 0;

      let direction = null;
      if (/\bdong nam\b/.test(f)) direction = 7;
      else if (/\bdong bac\b/.test(f)) direction = 6;
      else if (/\btay nam\b/.test(f)) direction = 5;
      else if (/\btay bac\b/.test(f)) direction = 0;
      else if (/\b(?:huong|cua|ban cong)\s+dong\b/.test(f)) direction = 3;
      else if (/\b(?:huong|cua|ban cong)\s+tay\b/.test(f)) direction = 1;
      else if (/\b(?:huong|cua|ban cong)\s+bac\b/.test(f)) direction = 2;
      else if (/\b(?:huong|cua|ban cong)\s+nam\b/.test(f)) direction = 4;

      let furnitureType = null;
      if (/\b(full (noi that|nt)|day du noi that|noi that day du|xach val[iy])\b/.test(f)) furnitureType = 1;
      else if (/\b(noi that co ban|ntcb|co ban|nha trong)\b/.test(f)) furnitureType = 0;

      const bedMatch = f.match(/\b(\d+)\s*(?:pn|p\.n|phong ngu|phong\b)/);
      const bedroom = bedMatch ? Number(bedMatch[1]) : null;
      const bathMatch = f.match(/\b(\d+)\s*(?:wc|toilet|ve sinh|phong tam)\b/);
      const bath = bathMatch ? Number(bathMatch[1]) : null;

      let sort = null;
      if (f.includes("re nhat") || f.includes("gia thap") || f.includes("gia tang")) sort = "price_asc";
      else if (f.includes("dat nhat") || f.includes("cao nhat") || f.includes("gia giam")) sort = "price_desc";
      else if (f.includes("rong nhat") || f.includes("dien tich lon")) sort = "acreage_desc";
      else if (f.includes("xem nhieu") || f.includes("pho bien")) sort = "view_desc";

      const price = parsePrice(f, approxPrice);
      if (request === null && price.implied != null) request = price.implied;
      const acr = parseAcreage(f);

      const fCompact = f.replace(/-/g, " ").replace(/\s+/g, " ").trim();
      const sortedProjects = [...(catalog.projects || [])].sort((a, b) => fold(b.name).length - fold(a.name).length);
      let project = null;
      for (const p of sortedProjects) {
        const pn = fold(p.name).replace(/-/g, " ").replace(/\s+/g, " ").trim();
        if (pn.length >= 3 && (containsWord(fCompact, pn)
          || (pn === "sai gon avenue" && containsWord(fCompact, "sga"))
          || (pn === "saigon asiana" && containsWord(fCompact, "sai gon asiana"))
          || (pn === "kingdom 101" && containsWord(fCompact, "kingdom"))
          || (pn === "akari city" && containsWord(fCompact, "akari")))) {
          project = p;
          break;
        }
      }

      let district = null;
      const shortDist = f.match(/\bq\.?\s*(\d{1,2})\b/);
      if (shortDist) {
        const num = shortDist[1];
        district = (catalog.districts || []).find(d => fold(d.name) === num || fold(districtLabel(d)) === "quan " + num) || null;
      }
      if (!district) {
        const sortedD = [...(catalog.districts || [])].sort((a, b) => fold(districtLabel(b)).length - fold(districtLabel(a)).length);
        for (const d of sortedD) {
          const full = fold(districtLabel(d));
          const rawName = fold(d.name);
          if ((full.length >= 4 && containsWord(f, full)) || (rawName.length >= 5 && !/^\d+$/.test(rawName) && containsWord(f, rawName))) {
            district = d;
            break;
          }
        }
      }
      if (!district && project?.districtId != null) {
        district = (catalog.districts || []).find(d => d.id === project.districtId) || null;
      }

      let province = null;
      if (containsWord(f, "tphcm") || containsWord(f, "tp hcm") || containsWord(f, "hcm") || containsWord(f, "sai gon") || containsWord(f, "saigon")) {
        province = (catalog.provinces || []).find(p => fold(p.name).includes("ho chi minh")) || null;
      } else if (containsWord(f, "ha noi") || containsWord(f, "hn")) {
        province = (catalog.provinces || []).find(p => fold(p.name).includes("ha noi")) || null;
      }
      if (!province && (district || project)) {
        const pid = district?.provinceId ?? project?.provinceId;
        if (pid != null) province = (catalog.provinces || []).find(p => p.id === pid) || null;
      }

      if (request !== null) { filters.request = request; chips.push(REQUESTS[request]); }
      if (type !== null) { filters.type = type; chips.push(TYPES[type]); }
      if (project) { filters.projectId = project.id; chips.push(project.name); }
      if (district) { filters.districtId = district.id; chips.push(districtLabel(district)); }
      if (province) { filters.provinceId = province.id; if (!district) chips.push(province.name); }
      if (bedroom > 0) { const b = Math.min(bedroom, 4); filters.bedroom = b; chips.push(b >= 4 ? "Từ 4 PN" : `${b} PN`); }
      if (direction !== null) { filters.direction = direction; chips.push("Hướng " + DIRECTIONS[direction]); }
      const suffix = isRent(request) ? "/tháng" : "";
      if (price.min != null) filters.minPrice = price.min;
      if (price.max != null) filters.maxPrice = price.max;
      if (price.min != null && price.max != null) chips.push(`${formatMoney(price.min)} – ${formatMoney(price.max)}${suffix}`);
      else if (price.min != null) chips.push(`Từ ${formatMoney(price.min)}${suffix}`);
      else if (price.max != null) chips.push(`Đến ${formatMoney(price.max)}${suffix}`);
      if (acr.min != null) filters.minAcreage = acr.min;
      if (acr.max != null) filters.maxAcreage = acr.max;
      if (acr.min != null && acr.max != null) chips.push(`${numberVi.format(acr.min)} – ${numberVi.format(acr.max)} m²`);
      else if (acr.min != null) chips.push(`Từ ${numberVi.format(acr.min)} m²`);
      else if (acr.max != null) chips.push(`Đến ${numberVi.format(acr.max)} m²`);
      if (sort) { filters.sort = sort; }
      if (!Object.keys(filters).length) {
        filters.keyword = raw.trim();
        chips.push(`Từ khoá: ${raw.trim()}`);
      }
      return {
        filters,
        chips,
        parsed: { request, type, project, district, province, bedroom, bath, direction, furnitureType, price, acr }
      };
    }

    async function fallbackChat(message, listingId) {
      const f = fold(message);
      const isGreeting = /^(?:xin chao|chao|hello|hi|hey|alo|help|huong dan|gioi thieu)\b|ban lam duoc gi|co bao nhieu tin/.test(f);
      const hasFilter = /\b(ty|ti|trieu|tr|pn|phong ngu|m2|m²|quan|q\.?\d|kingdom|akari|ricca|asiana|avenue|sga|thu duc|dong nam|dong bac|tay nam|tay bac|can ho|nha o|cho thue|mua nha|ban)\b/.test(f);
      if (isGreeting && !hasFilter && !listingId) {
        const stats = await api.get("/public/stats").catch(() => ({ byRequest: {} }));
        const sale = stats.byRequest?.[0] || 0;
        const rent = stats.byRequest?.[3] || 0;
        return {
          reply: `Chào bạn! Mình là trợ lý Home24h (hiện có ${numberVi.format(sale + rent)} tin đang hiển thị: ${numberVi.format(sale)} tin bán, ${numberVi.format(rent)} tin cho thuê).\nBạn có thể nhờ mình:\n• Tìm nhà bằng tiếng Việt (VD: "Căn hộ 2PN Quận 10 dưới 6 tỷ")\n• Đánh giá nhanh khi đang xem trang chi tiết một tin\n• Điền form và viết mô tả ở trang Đăng tin.`,
          filters: {}, listings: [], totalElements: 0, chips: [], mode: "fallback"
        };
      }
      const asksCurrent = listingId && /tin nay|can nay|danh gia|co dat|co re|hop ly|mau thuan|van de|kiem tra|nhan xet|phan tich|can hoi gi/.test(f);
      if (asksCurrent && window.currentDetailListing?.id === listingId) {
        const r = window.currentDetailListing;
        const issues = listingQuality.conflicts(r);
        const lines = [`Đánh giá nhanh tin #${r.id} (${r.title?.trim() || "Chưa có tiêu đề"}):`];
        const unit = listingQuality.unitPrice(r, issues);
        if (unit) lines.push(`• Đơn giá: ${unit}`);
        issues.forEach(text => lines.push(`• ${text}`));
        if (!((isRent(r.request) ? r.priceRent : r.price) > 0)) lines.push("• Tin chưa có giá niêm yết dương, cần hỏi trực tiếp chủ nhà.");
        if (!(r.acreage > 0)) lines.push("• Tin chưa ghi diện tích chính (thông thuỷ) để tính đơn giá/m².");
        if (!r.description?.trim()) lines.push("• Tin chưa có mô tả chi tiết.");
        if (!(r.bath > 0)) lines.push("• Chưa rõ số phòng vệ sinh (WC).");
        if (listingQuality.old(r)) lines.push("• Tin đã đăng trên 180 ngày, nên xác nhận lại tình trạng còn trống và giá mới nhất.");
        if (lines.length === 1) lines.push("• Không phát hiện mâu thuẫn giữa tiêu đề và thông số cơ bản.");
        lines.push("Bạn nên liên hệ xác minh thực tế trước khi đặt cọc.");
        return { reply: lines.join("\n"), filters: {}, listings: [r], totalElements: 1, chips: [], mode: "fallback" };
      }
      const catalog = await loadCatalog();
      const { filters, chips } = parseQuery(message, catalog, true);
      const res = await api.get("/public/realestates", { ...filters, page: 0, size: 4 });
      const chipText = chips.length ? chips.join(" · ") : message.trim();
      const reply = res.totalElements > 0
        ? `Mình tìm thấy ${numberVi.format(res.totalElements)} tin phù hợp (${chipText}). Dưới đây là ${res.content.length} tin nổi bật:`
        : `Chưa có tin nào khớp hoàn toàn với (${chipText}). Bạn thử nới rộng khoảng giá, diện tích hoặc bỏ bớt một điều kiện nhé.`;
      return { reply, filters, listings: res.content || [], totalElements: res.totalElements || 0, chips, mode: "fallback" };
    }

    async function fallbackSearch(query) {
      const catalog = await loadCatalog();
      const { filters, chips } = parseQuery(query, catalog, true);
      return {
        filters,
        summary: chips.length ? `Đã hiểu nhu cầu: ${chips.join(" · ")}.` : `Đang tìm theo từ khoá "${query.trim()}".`,
        chips,
        mode: "fallback"
      };
    }

    function buildTitle(p) {
      const deal = isRent(p.request) ? "Cho thuê" : (p.request === 2 ? "Cần mua" : "Bán");
      const t = p.type === 2 ? "căn hộ" : (TYPES[p.type] || "bất động sản").toLowerCase();
      const parts = [deal, t];
      if (p.bedroom > 0) parts.push(`${p.bedroom}PN`);
      if (p.project?.name) parts.push(p.project.name);
      else if (p.district) parts.push(districtLabel(p.district));
      let title = parts.join(" ");
      if (p.acreage > 0) title += `, ${numberVi.format(p.acreage)} m²`;
      return title;
    }

    function buildDesc(p) {
      const deal = REQUESTS[p.request] || "Giao dịch";
      const t = (TYPES[p.type] || "bất động sản").toLowerCase();
      const head = `${deal} ${t}` + (p.project?.name ? ` tại dự án ${p.project.name}` : "") + (p.address ? `, địa chỉ: ${p.address}` : "") + ".";
      const specs = [];
      if (p.acreage > 0) specs.push(`- Diện tích: ${numberVi.format(p.acreage)} m²`);
      if (p.bedroom > 0) specs.push(`- Số phòng ngủ: ${p.bedroom} PN`);
      if (p.bath > 0) specs.push(`- Số phòng vệ sinh: ${p.bath} WC`);
      if (DIRECTIONS[p.direction]) specs.push(`- Hướng: ${DIRECTIONS[p.direction]}`);
      if (FURNITURE[p.furnitureType] && p.furnitureType !== 3) specs.push(`- Nội thất: ${FURNITURE[p.furnitureType]}`);
      const amt = isRent(p.request) ? p.priceRent : p.price;
      if (amt > 0) specs.push(`- Giá ${isRent(p.request) ? "thuê: " + formatMoney(amt) + "/tháng" : "bán: " + formatMoney(amt)}`);
      return [head, specs.length ? "Thông tin chi tiết:\n" + specs.join("\n") : "", p.notes ? `Ghi chú: ${p.notes}` : "", "Liên hệ qua Home24h để đặt lịch xem thực tế và trao đổi chi tiết."].filter(Boolean).join("\n");
    }

    async function fallbackParseListing(rawText) {
      const catalog = await loadCatalog();
      const { parsed } = parseQuery(rawText, catalog, false);
      const req = parsed.request ?? 0;
      const rent = isRent(req);
      const amt = parsed.price.exact ?? parsed.price.max ?? parsed.price.min ?? null;
      const acreage = parsed.acr.exact ?? parsed.acr.min ?? parsed.acr.max ?? null;
      const addrMatch = rawText.match(/(?:địa chỉ|dia chi|vị trí|tại)\s*[:\-]?\s*([^\n.;]{6,160})/i);
      const address = addrMatch ? addrMatch[1].trim()
        : [parsed.project?.name, parsed.district ? districtLabel(parsed.district) : "", parsed.province?.name].filter(Boolean).join(", ");
      const info = {
        request: req, type: parsed.type ?? 2, project: parsed.project, district: parsed.district,
        address, bedroom: parsed.bedroom, bath: parsed.bath, direction: parsed.direction,
        furnitureType: parsed.furnitureType, acreage, price: rent ? null : amt, priceRent: rent ? amt : null, notes: rawText.trim()
      };
      const title = buildTitle(info);
      const warnings = listingQuality.conflicts({ ...info, title });
      if (!(amt > 0)) warnings.push("Chưa nhận diện được giá. Bạn hãy kiểm tra và nhập giá thủ công.");
      if (!parsed.district) warnings.push("Chưa xác định được quận/huyện. Vui lòng chọn tỉnh/thành và quận/huyện.");
      return {
        title, request: info.request, type: info.type,
        provinceId: parsed.province?.id ?? null, districtId: parsed.district?.id ?? null, wardsId: null,
        projectId: parsed.project?.id ?? null, address,
        price: info.price, priceRent: info.priceRent, acreage,
        direction: info.direction, bedroom: info.bedroom, bath: info.bath, furnitureType: info.furnitureType,
        description: buildDesc(info), warnings, mode: "fallback"
      };
    }

    async function fallbackDraftListing(payload) {
      const catalog = await loadCatalog();
      const project = payload.projectId != null ? catalog.projects.find(p => p.id === payload.projectId) : null;
      const district = payload.districtId != null ? catalog.districts.find(d => d.id === payload.districtId) : null;
      const info = { ...payload, project, district };
      const title = payload.title?.trim() || buildTitle(info);
      const warnings = listingQuality.conflicts({ ...info, title });
      return { title, description: buildDesc(info), warnings, mode: "fallback" };
    }

    return { fallbackChat, fallbackSearch, fallbackParseListing, fallbackDraftListing };
  })();

  function with404Fallback(promise, fallbackFn) {
    return promise.catch(err => err?.status === 404 ? fallbackFn() : $.Deferred().reject(err));
  }

  function chat(message, listingId) {
    const body = { message };
    if (listingId) body.listingId = listingId;
    return with404Fallback(api.post("/public/ai/chat", body), () => localAi.fallbackChat(message, listingId));
  }

  function search(query) {
    return with404Fallback(api.post("/public/ai/search", { query }), () => localAi.fallbackSearch(query));
  }

  function parseListing(rawText) {
    return with404Fallback(api.post("/ai/listing/parse", { rawText }), () => localAi.fallbackParseListing(rawText));
  }

  function draftListing(payload) {
    return with404Fallback(api.post("/ai/listing/draft", payload), () => localAi.fallbackDraftListing(payload));
  }

  function modeLabel(mode) {
    return mode === "ai" ? "Gemini AI" : "Phân tích nhanh";
  }

  function modeBadgeHtml(mode) {
    const icon = mode === "ai" ? "fa-magic" : "fa-bolt";
    return `<span class="ai-mode-badge"><i class="fas ${icon}" aria-hidden="true"></i>${esc(modeLabel(mode))}</span>`;
  }

  function toListingsParams(filters) {
    const params = {};
    const copy = ["keyword", "request", "type", "provinceId", "districtId", "projectId",
      "minPrice", "maxPrice", "bedroom", "direction", "sort"];
    for (const key of copy) {
      const value = filters?.[key];
      if (value !== null && value !== undefined && value !== "") {
        params[key] = value;
      }
    }
    const minA = filters?.minAcreage;
    const maxA = filters?.maxAcreage;
    const hasMinA = minA !== null && minA !== undefined && minA !== "";
    const hasMaxA = maxA !== null && maxA !== undefined && maxA !== "";
    if (hasMinA || hasMaxA) {
      const bucket = `${hasMinA ? minA : "0"}-${hasMaxA ? maxA : ""}`;
      if (ACREAGE_PRESETS.includes(bucket)) {
        params.acreage = bucket;
      } else {
        if (hasMinA) params.minAcreage = minA;
        if (hasMaxA) params.maxAcreage = maxA;
      }
    }
    return clean(params);
  }

  function saveSearchNote(query, note) {
    try {
      sessionStorage.setItem(NOTE_KEY, JSON.stringify({
        query,
        summary: note.summary || note.reply || "",
        mode: note.mode || "fallback"
      }));
    } catch { /* Bỏ qua nếu sessionStorage bị khoá. */ }
  }

  function consumeSearchNote() {
    try {
      const raw = sessionStorage.getItem(NOTE_KEY);
      if (!raw) return null;
      sessionStorage.removeItem(NOTE_KEY);
      return JSON.parse(raw);
    } catch {
      return null;
    }
  }

  function setBusy($btn, busy, idleHtml, busyText) {
    $btn.prop("disabled", busy);
    if (busy) {
      $btn.html(`<i class="fas fa-spinner fa-spin" aria-hidden="true"></i> ${esc(busyText || "Đang xử lý…")}`);
    } else {
      $btn.html(idleHtml);
    }
  }

  /* ---------- Chatbox UI ---------- */
  function readHistory() {
    try {
      const parsed = JSON.parse(sessionStorage.getItem(HISTORY_KEY) || "[]");
      return Array.isArray(parsed) ? parsed.slice(-MAX_HISTORY) : [];
    } catch {
      return [];
    }
  }

  function writeHistory(list) {
    try {
      sessionStorage.setItem(HISTORY_KEY, JSON.stringify(list.slice(-MAX_HISTORY)));
    } catch { /* Bỏ qua lỗi lưu trữ. */ }
  }

  function currentPage() {
    return location.pathname.split("/").pop() || "index.html";
  }

  function currentListingId() {
    if (currentPage() !== "detail.html") return null;
    return parseInt(new URLSearchParams(location.search).get("id"), 10) || null;
  }

  function mountChatbox() {
    if (!document.body.classList.contains("market") || document.getElementById("aiChatToggle")) return;

    const page = currentPage();
    const isPost = page === "post.html";
    const listingId = currentListingId();
    let chatMode = isPost ? "post" : "search";
    let sending = false;
    let history = readHistory();

    $("body").append(`
      <button type="button" id="aiChatToggle" aria-expanded="false" aria-controls="aiChatPanel" aria-label="Mở trợ lý AI Home24h">
        <i class="fas fa-comments" aria-hidden="true"></i><span>Trợ lý AI</span>
      </button>
      <section id="aiChatPanel" role="dialog" aria-modal="false" aria-label="Trợ lý AI Home24h" hidden>
        <div class="ai-chat-head">
          <div class="ai-chat-brand">
            <div class="ai-chat-avatar" aria-hidden="true"><i class="fas fa-magic"></i></div>
            <div>
              <strong>Trợ lý Home24h</strong>
              <small id="aiChatSubtitle">${isPost ? "Hỗ trợ điền form & tìm nhà" : listingId ? "Đang xem tin #" + listingId : "Tìm nhà bằng tiếng Việt"}</small>
            </div>
          </div>
          <div class="ai-chat-actions">
            <button type="button" class="ai-icon-btn" id="aiChatClear" title="Xoá cuộc trò chuyện" aria-label="Xoá cuộc trò chuyện"><i class="fas fa-trash-alt" aria-hidden="true"></i></button>
            <button type="button" class="ai-icon-btn" id="aiChatClose" title="Đóng khung chat" aria-label="Đóng khung chat"><i class="fas fa-times" aria-hidden="true"></i></button>
          </div>
        </div>
        ${isPost ? `
          <div class="ai-chat-modes" role="group" aria-label="Chế độ trợ lý">
            <button type="button" data-ai-mode="post" aria-pressed="true"><i class="fas fa-pen-nib mr-1" aria-hidden="true"></i>Điền form</button>
            <button type="button" data-ai-mode="search" aria-pressed="false"><i class="fas fa-search mr-1" aria-hidden="true"></i>Tìm nhà</button>
          </div>` : ""}
        <div id="aiChatMessages" aria-live="polite"></div>
        <div id="aiChatPrompts" aria-label="Gợi ý nhanh"></div>
        <form id="aiChatForm">
          <label for="aiChatInput" class="sr-only">Nhập tin nhắn cho trợ lý AI</label>
          <textarea id="aiChatInput" rows="1" maxlength="${isPost ? 3000 : 500}" placeholder="Nhập nhu cầu tìm nhà…"></textarea>
          <button type="submit" id="aiChatSend" aria-label="Gửi tin nhắn"><i class="fas fa-paper-plane" aria-hidden="true"></i></button>
        </form>
      </section>`);

    const $toggle = $("#aiChatToggle");
    const $panel = $("#aiChatPanel");
    const $messages = $("#aiChatMessages");
    const $prompts = $("#aiChatPrompts");
    const $input = $("#aiChatInput");
    const $send = $("#aiChatSend");

    function updatePrompts() {
      let items;
      if (chatMode === "post") {
        items = [
          { label: "Điền thử ví dụ mẫu", action: "sample-post" },
          { label: "Viết mô tả từ form", action: "draft-post" }
        ];
        $input.attr("placeholder", "Dán đoạn tin rao (Zalo, Facebook) để tự điền form…").attr("maxlength", "3000");
      } else if (listingId) {
        items = [
          { label: "Đánh giá tin này", text: "Đánh giá tin này" },
          { label: "Giá căn này hợp lý không?", text: "Giá căn này có hợp lý không?" },
          { label: "Căn hộ 2PN Q10 dưới 6 tỷ", text: "Căn hộ 2PN Quận 10 dưới 6 tỷ" }
        ];
        $input.attr("placeholder", "Hỏi về tin #" + listingId + " hoặc tìm căn khác…").attr("maxlength", "500");
      } else {
        items = [
          { label: "Căn hộ 2PN Q10 dưới 6 tỷ", text: "Căn hộ 2PN Quận 10 dưới 6 tỷ" },
          { label: "Thuê Thủ Đức dưới 10 triệu", text: "Thuê căn hộ 2PN Thủ Đức dưới 10 triệu" },
          { label: "Kingdom 101 Đông Nam", text: "Kingdom 101 2 phòng ngủ hướng Đông Nam" }
        ];
        $input.attr("placeholder", "VD: Căn hộ 2PN Q10 dưới 6 tỷ…").attr("maxlength", "500");
      }
      $prompts.html(items.map((it, i) =>
        `<button type="button" class="ai-chip" data-idx="${i}">${esc(it.label)}</button>`
      ).join("")).data("items", items);
    }

    function welcomeMessage() {
      if (isPost) {
        return {
          role: "bot",
          mode: null,
          text: "Chào bạn! Dán đoạn tin rao có sẵn vào đây để mình tự bóc tách và điền biểu mẫu đăng tin giúp bạn, hoặc chuyển sang chế độ \"Tìm nhà\" để tra cứu tin."
        };
      }
      if (listingId) {
        return {
          role: "bot",
          mode: null,
          text: `Bạn đang xem tin #${listingId}. Mình có thể đánh giá nhanh mức giá, kiểm tra mâu thuẫn dữ liệu hoặc tìm thêm các căn tương tự.`
        };
      }
      return {
        role: "bot",
        mode: null,
        text: "Chào bạn! Hãy gõ nhu cầu bằng tiếng Việt tự nhiên (VD: \"Căn hộ 2PN Quận 10 dưới 6 tỷ\" hoặc \"Thuê nhà Thủ Đức dưới 10 triệu\"), mình sẽ tìm tin thật trong hệ thống."
      };
    }

    function renderMessage(msg, idx) {
      if (msg.role === "user") {
        return `<div class="ai-msg ai-msg-user"><p class="ai-msg-text">${esc(msg.text)}</p></div>`;
      }
      const cls = msg.error ? "ai-msg ai-msg-bot is-error" : "ai-msg ai-msg-bot";
      const meta = msg.mode ? `<div class="ai-msg-meta">${modeBadgeHtml(msg.mode)}</div>` : "";
      const warnings = msg.warnings?.length
        ? `<ul class="ai-msg-warnings">${msg.warnings.map(w => `<li>${esc(w)}</li>`).join("")}</ul>`
        : "";
      const cards = msg.listings?.length
        ? `<div class="ai-mini-list">${msg.listings.map(r => {
            const facts = [
              r.acreage > 0 ? numberVi.format(r.acreage) + " m²" : "",
              r.bedroom > 0 ? r.bedroom + " PN" : "",
              r.project || listingQuality.address(r, true)
            ].filter(Boolean).join(" · ");
            return `<a class="ai-mini-card" href="detail.html?id=${r.id}">
              <strong>${esc(r.title?.trim() || "Tin #" + r.id)}</strong>
              <div class="ai-mini-price">${listingPrice(r)}</div>
              <div class="ai-mini-sub">${esc(facts)}</div>
            </a>`;
          }).join("")}</div>`
        : "";
      const hasFilters = msg.filters && Object.keys(msg.filters).length > 0 && msg.totalElements > 0;
      const applyBtn = hasFilters
        ? `<button type="button" class="ai-apply-btn" data-apply-idx="${idx}">
            ${page === "listings.html" ? "Áp dụng vào danh sách" : `Xem tất cả ${numberVi.format(msg.totalElements)} tin`}
            <i class="fas fa-arrow-right" aria-hidden="true"></i>
          </button>`
        : "";
      return `<div class="${cls}">${meta}<p class="ai-msg-text">${esc(msg.text)}</p>${warnings}${cards}${applyBtn}</div>`;
    }

    function renderAll() {
      const list = history.length ? history : [welcomeMessage()];
      $messages.html(list.map((m, i) => renderMessage(m, i)).join(""));
      scrollBottom();
    }

    function scrollBottom() {
      const el = $messages[0];
      if (el) el.scrollTop = el.scrollHeight;
    }

    function pushMessage(msg) {
      history.push(msg);
      if (history.length > MAX_HISTORY) history = history.slice(-MAX_HISTORY);
      writeHistory(history);
      renderAll();
    }

    function setOpen(open, focusInput = false) {
      $panel.prop("hidden", !open);
      $toggle.attr("aria-expanded", String(open));
      try { sessionStorage.setItem(OPEN_KEY, open ? "1" : "0"); } catch { /* ignore */ }
      if (open && focusInput) setTimeout(() => $input.trigger("focus"), 20);
      if (open) scrollBottom();
    }

    function showTyping() {
      $messages.append('<div class="ai-msg ai-msg-bot" id="aiChatTyping"><i class="fas fa-spinner fa-spin mr-1" aria-hidden="true"></i> Đang suy nghĩ…</div>');
      scrollBottom();
    }

    function friendlyError(err) {
      if (err?.status === 404) {
        return "Backend chưa nạp API AI mới. Bạn hãy khởi động lại backend (localhost:8080) rồi thử lại nhé.";
      }
      if (err?.status === 401) {
        return "Bạn cần đăng nhập trước khi sử dụng chức năng điền form tự động.";
      }
      return err?.message || "Chưa kết nối được trợ lý AI. Bạn vui lòng thử lại.";
    }

    async function sendText(rawText) {
      if (sending) return;
      const text = (rawText ?? $input.val()).trim();
      if (!text) return;
      $input.val("").css("height", "");
      pushMessage({ role: "user", text });
      sending = true;
      $send.prop("disabled", true);
      showTyping();
      try {
        if (chatMode === "post" && isPost) {
          const r = await parseListing(text);
          const filled = window.homeAiPostBridge?.applyParsed?.(r) || [];
          const summary = filled.length
            ? `Đã điền ${filled.length} mục vào form bên trái (${filled.join(", ")}). Bạn kiểm tra lại trước khi gửi duyệt nhé.`
            : "Mình chưa trích xuất được thông số cụ thể từ đoạn văn bản này.";
          pushMessage({ role: "bot", text: summary, warnings: r.warnings || [], mode: r.mode });
        } else {
          const res = await chat(text, listingId);
          pushMessage({
            role: "bot",
            text: res.reply,
            filters: res.filters || {},
            listings: res.listings || [],
            totalElements: res.totalElements || 0,
            mode: res.mode
          });
        }
      } catch (err) {
        pushMessage({ role: "bot", text: friendlyError(err), error: true });
      } finally {
        $("#aiChatTyping").remove();
        sending = false;
        $send.prop("disabled", false);
        scrollBottom();
      }
    }

    $toggle.on("click", () => setOpen($panel.prop("hidden"), true));
    $("#aiChatClose").on("click", () => {
      setOpen(false);
      $toggle.trigger("focus");
    });
    $("#aiChatClear").on("click", () => {
      history = [];
      writeHistory(history);
      renderAll();
      $input.trigger("focus");
    });

    $panel.on("click", "[data-ai-mode]", function () {
      chatMode = this.dataset.aiMode;
      $panel.find("[data-ai-mode]").attr("aria-pressed", "false");
      $(this).attr("aria-pressed", "true");
      $("#aiChatSubtitle").text(chatMode === "post" ? "Dán tin rao để điền form" : "Tìm nhà bằng tiếng Việt");
      updatePrompts();
      $input.trigger("focus");
    });

    $prompts.on("click", ".ai-chip", function () {
      const items = $prompts.data("items") || [];
      const item = items[+this.dataset.idx];
      if (!item) return;
      if (item.action === "sample-post") {
        const sample = window.homeAiPostBridge?.sampleText || "Cho thuê căn hộ 2PN dự án Kingdom 101, Quận 10, diện tích 77 m², 2 WC, hướng Đông Nam, đầy đủ nội thất, giá 16 triệu/tháng. Địa chỉ: 334 Tô Hiến Thành, Phường 14, Quận 10, TP.HCM.";
        sendText(sample);
      } else if (item.action === "draft-post") {
        if (window.homeAiPostBridge?.runDraft) {
          pushMessage({ role: "user", text: "Viết mô tả và gợi ý tiêu đề từ thông số trên form" });
          showTyping();
          sending = true;
          $send.prop("disabled", true);
          window.homeAiPostBridge.runDraft()
            .then(r => pushMessage({ role: "bot", text: "Đã cập nhật phần Mô tả trên biểu mẫu bên trái.", warnings: r.warnings || [], mode: r.mode }))
            .catch(err => pushMessage({ role: "bot", text: friendlyError(err), error: true }))
            .finally(() => {
              $("#aiChatTyping").remove();
              sending = false;
              $send.prop("disabled", false);
            });
        }
      } else if (item.text) {
        sendText(item.text);
      }
    });

    $messages.on("click", "[data-apply-idx]", function () {
      const msg = history[+this.dataset.applyIdx];
      if (!msg?.filters) return;
      const params = toListingsParams(msg.filters);
      const note = { summary: msg.text, mode: msg.mode };
      if (page === "listings.html" && typeof window.homeAiApplyListingsFilter === "function") {
        window.homeAiApplyListingsFilter(params, note);
        if (window.innerWidth < 768) setOpen(false);
      } else {
        saveSearchNote("", note);
        location.href = "listings.html" + (Object.keys(params).length ? "?" + $.param(params) : "");
      }
    });

    $("#aiChatForm").on("submit", function (e) {
      e.preventDefault();
      sendText();
    });
    $input.on("keydown", e => {
      if (e.key === "Enter" && !e.shiftKey && !e.originalEvent?.isComposing) {
        e.preventDefault();
        sendText();
      }
    }).on("input", function () {
      this.style.height = "";
      this.style.height = Math.min(this.scrollHeight, 98) + "px";
    });
    $(document).on("keydown", e => {
      if (e.key === "Escape" && !$panel.prop("hidden") && !document.querySelector("dialog[open]")) {
        setOpen(false);
        $toggle.trigger("focus");
      }
    });

    updatePrompts();
    renderAll();
    try {
      if (sessionStorage.getItem(OPEN_KEY) === "1") setOpen(true);
    } catch { /* ignore */ }
  }

  $(mountChatbox);

  return { chat, search, parseListing, draftListing, modeLabel, modeBadgeHtml, toListingsParams, saveSearchNote, consumeSearchNote, setBusy };
})();
