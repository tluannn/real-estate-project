"use strict";
$(function () {
  const hero = document.querySelector(".hero");
  const scenes = hero.querySelectorAll("img");
  const dots = hero.querySelectorAll(".slides button");
  let slide = 0;

  function showSlide(index) {
    const previous = slide;
    slide = (index + scenes.length) % scenes.length;
    dots[previous].removeAttribute("aria-current");
    dots[slide].setAttribute("aria-current", "true");
    scenes.forEach((scene, i) => {
      // Reposition the offscreen neighbour without sliding it across the banner.
      scene.classList.toggle("is-moving", previous === slide || i === previous || i === slide);
      scene.classList.toggle("is-current", i === slide);
    });
  }
  dots.forEach((dot, i) => dot.addEventListener("click", () => {
    if (i !== slide) showSlide(i);
  }));
  bindSwipe(hero, step => showSlide(slide + step));

  function bindSwipe(track, onStep, limit = dx => dx) {
    let drag, moved;
    track.addEventListener("click", e => {
      if (moved && e.detail && e.target.closest("a")) e.preventDefault();
    });
    track.addEventListener("pointerdown", e => {
      if (!e.isPrimary || e.button !== 0 || drag || e.target.closest(".slides")) return;
      moved = false;
      drag = { id: e.pointerId, x: e.clientX, y: e.clientY, start: e.timeStamp, width: track.clientWidth };
      (e.target.closest("a") || track).setPointerCapture(e.pointerId);
      track.classList.add("is-dragging");
    });
    track.addEventListener("pointermove", e => {
      if (drag?.id !== e.pointerId) return;
      const dx = e.clientX - drag.x;
      const dy = Math.abs(e.clientY - drag.y);
      if (dy > 10 && dy > Math.abs(dx)) {
        finishDrag(e);
        return;
      }
      if (Math.abs(dx) >= 8) moved = true;
      track.style.setProperty("--drag", limit(Math.max(-drag.width, Math.min(dx, drag.width))) + "px");
    });
    function finishDrag(e) {
      if (drag?.id !== e.pointerId) return;
      const dx = e.clientX - drag.x;
      const threshold = e.timeStamp - drag.start > 300 ? drag.width / 2 : 8;
      const change = e.type === "pointerup" && Math.abs(dx) >= threshold && Math.abs(dx) > Math.abs(e.clientY - drag.y);
      drag = null;
      track.classList.remove("is-dragging");
      track.style.removeProperty("--drag");
      onStep(change ? -Math.sign(dx) : 0);
    }
    track.addEventListener("pointerup", finishDrag);
    track.addEventListener("pointercancel", finishDrag);
    track.addEventListener("lostpointercapture", finishDrag);
  }

  function setupProjects() {
    const track = document.getElementById("projectPhotos");
    const nav = document.getElementById("projectDots");
    const prev = document.getElementById("projectPrev");
    const next = document.getElementById("projectNext");
    prev.onclick = () => showPage(page - 1);
    next.onclick = () => showPage(page + 1);
    const cards = [...track.querySelectorAll("a")];
    let page = 0, columns, pages, offset, end;

    function showPage(index) {
      page = Math.max(0, Math.min(index, pages - 1));
      prev.disabled = page === 0;
      next.disabled = page === pages - 1;
      const first = Math.min(page * columns, Math.max(0, cards.length - columns));
      const stride = cards[0].getBoundingClientRect().width + parseFloat(getComputedStyle(track).columnGap);
      offset = first * stride;
      end = Math.max(0, cards.length - columns) * stride;
      track.style.setProperty("--offset", -offset + "px");
      cards.forEach((card, i) => { card.inert = i < first || i >= first + columns; });
      [...nav.children].forEach((dot, i) => {
        if (i === page) dot.setAttribute("aria-current", "true");
        else dot.removeAttribute("aria-current");
      });
    }
    new ResizeObserver(() => {
      const count = Number(getComputedStyle(track).getPropertyValue("--columns"));
      if (columns !== count) {
        page = Math.floor(page * (columns || 1) / count);
        columns = count;
        pages = Math.ceil(cards.length / columns);
        nav.replaceChildren();
        for (let i = 0; pages > 1 && i < pages; i++) {
          const dot = document.createElement("button");
          dot.type = "button";
          dot.setAttribute("aria-label", "Nhóm dự án " + (i + 1));
          dot.onclick = () => showPage(i);
          nav.append(dot);
        }
      }
      showPage(page);
    }).observe(track);
    bindSwipe(track, step => showPage(page + step), dx => Math.max(offset - end, Math.min(dx, offset)));
  }

  $("#type").html(options(TYPES, "Mọi loại"));
  const $request = $("[name=request]");
  const prices = setupPrices("#searchForm");
  const fillPrice = () => prices.restore({ request: $request.filter(":checked").val() });
  $request.on("change", fillPrice);
  fillPrice();

  // Bỏ ô trống để địa chỉ trang danh mục gọn
  $("#searchForm").on("submit", function (e) {
    e.preventDefault();
    const values = prices.read();
    if (values) location.href = "listings.html?" + $.param(values);
  });

  function setupSuggestions(projects, photos) {
    const input = document.getElementById("keyword");
    const menu = document.getElementById("suggestions");
    const normalize = text => text.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "").replaceAll("đ", "d");
    let timer, active = -1, revision = 0;
    function dismiss() {
      clearTimeout(timer);
      revision++;
      menu.hidden = true;
      active = -1;
      input.removeAttribute("aria-activedescendant");
      input.setAttribute("aria-expanded", "false");
    }
    function choose(option) {
      input.value = option.dataset.value;
      dismiss();
    }
    function suggest() {
      dismiss();
      const keyword = input.value.trim();
      if (!keyword || innerWidth < 992) return;
      const token = revision;
      const matches = projects.filter(p => normalize(p.name).includes(normalize(keyword))).slice(0, 4);
      const rows = matches.map(p => ({ value: p.name, info: "Dự án · " + p.count + " tin", image: photos[p.id] && "img/projects/" + photos[p.id] + ".webp" }));
      function show() {
        if (!rows.length) return;
        menu.innerHTML = rows.map(({ value, info, image }, i) =>
          `<div role="option" id="suggest-${i}" aria-selected="false" data-value="${esc(value)}">
            ${image ? `<img src="${esc(image)}" alt="">` : '<i class="fas fa-map-marker-alt"></i>'}
            <span><strong>${esc(value)}</strong><small>${esc(info)}${image ? " · Ảnh minh hoạ" : ""}</small></span><i class="fas fa-arrow-up"></i>
          </div>`).join("");
        menu.classList.toggle("above", innerHeight - input.getBoundingClientRect().bottom < 300 && input.getBoundingClientRect().top > 300);
        menu.hidden = false;
        input.setAttribute("aria-expanded", "true");
      }
      show();
      if (keyword.length < 2 || rows.length === 4) return;
      timer = setTimeout(async () => {
        try {
          const data = await api.get("/public/realestates", { keyword, request: $request.filter(":checked").val(), size: 12 });
          if (token !== revision || active >= 0) return;
          for (const r of data.content) {
            if (!r.address || !normalize(r.address).includes(normalize(keyword)) || rows.some(row => row.value === r.address)) continue;
            rows.push({ value: r.address, info: r.project || r.district || "Địa chỉ", image: listingPhotos(r)[0].src });
            if (rows.length === 4) break;
          }
          show();
        } catch { /* Vẫn có thể tìm theo từ khoá khi API gợi ý lỗi. */ }
      }, 200);
    }
    $(input).on("input focus", suggest).on("blur", dismiss).on("keydown", e => {
      if (menu.hidden || e.originalEvent.isComposing) return;
      if (e.key === "Escape") return dismiss();
      if (e.key === "Enter" && active >= 0) {
        e.preventDefault();
        return choose(menu.children[active]);
      }
      if (!["ArrowUp", "ArrowDown"].includes(e.key)) return;
      e.preventDefault();
      const count = menu.children.length;
      active = e.key === "ArrowDown" ? (active + 1) % count : (active <= 0 ? count : active) - 1;
      $(menu.children).attr("aria-selected", "false").eq(active).attr("aria-selected", "true");
      input.setAttribute("aria-activedescendant", menu.children[active].id);
    });
    $(menu).on("mousedown", e => e.preventDefault()).on("click", "[role=option]", function () { choose(this); });
  }

  api.get("/public/stats").then(s => {
    $("#projectId").append(s.projects.map(p => `<option value="${p.id}">${esc(p.name)}</option>`));
    const photos = {
      0: "asiana-capella",
      3069: "saigon-asiana",
      3070: "akari-city",
      3071: "ricca",
      3072: "kingdom-101",
      3073: "new-city",
      3074: "one-verandah",
      3075: "sai-gon-avenue",
      3076: "hado-centrosa",
      3077: "empire-city"
    };
    setupSuggestions(s.projects, photos);
    $("#projectPhotos").html(s.projects.map(p => `
      <a draggable="false" href="listings.html?projectId=${p.id}">
        ${photos[p.id] ? `<span class="project-sample">Ảnh minh hoạ</span><img draggable="false" loading="lazy" src="img/projects/${photos[p.id]}.webp" alt="">` : ""}
        <strong>${esc(p.name)} <small>${p.count} tin ↗</small></strong>
      </a>`).join("") || noteHtml("Chưa có dự án."));
    if (s.projects.length) setupProjects();
    $("#saleCount").text(s.byRequest[0] || 0);
    $("#rentCount").text(s.byRequest[3] || 0);
    const total = Object.values(s.byRequest).reduce((a, b) => a + b, 0);
    if (total) $("#heroLead").text(`Khám phá ${numberVi.format(total)} tin nhà đất đang bán và cho thuê.`);
  }).catch(e => {
    $("#projectId").prop("disabled", true).html('<option>Chưa tải được</option>');
    $("#projectPhotos").html(errorHtml(e));
  });

  $("#saleList, #rentList").html(skeletonCardsHtml(6));
  const load = (request, target) => api.get("/public/realestates", { request, size: 6 })
    .then(p => $(target).html(cardsHtml(p.content) || noteHtml("Chưa có tin.")))
    .catch(e => $(target).html(errorHtml(e)));
  load(0, "#saleList");
  load(3, "#rentList");
});
