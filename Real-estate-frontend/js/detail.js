"use strict";
$(function () {
  const id = parseInt(new URLSearchParams(location.search).get("id"), 10);
  if (!id) {
    location.replace("listings.html");
    return;
  }

  api.get("/public/realestates/" + id).then(render).catch(e => {
    $("#detail").html(`<div class="notice notice-error">${esc(e.message)}. <a href="listings.html">Xem tin khác</a></div>`);
  });

  function render(r) {
    window.currentDetailListing = r;
    const title = r.title?.trim() || "Tin #" + id;
    document.title = title + " | Home24h";
    const place = listingQuality.address(r);
    const map = listingQuality.map(r);
    const issues = listingQuality.conflicts(r);
    const old = listingQuality.old(r);
    const unknown = "Chưa rõ";
    const unit = listingQuality.unitPrice(r, issues);
    const facts = [
      ["Loại", TYPES[r.type]],
      ["Diện tích", r.acreage > 0 ? numberVi.format(r.acreage) + " m²" : unknown],
      ["Diện tích tim tường", r.wallArea > 0 && numberVi.format(r.wallArea) + " m²"],
      ["Phòng ngủ", r.bedroom > 0 ? r.bedroom : unknown], ["Phòng vệ sinh (WC)", r.bath > 0 ? r.bath : unknown],
      ["Pháp lý", r.legalDoc > 0 ? `Mã ${r.legalDoc} · Chưa có chú giải` : unknown], ["Ban công", r.balcony],
      ["Hướng", DIRECTIONS[r.direction]], ["Nội thất", FURNITURE[r.furnitureType] || unknown],
      ["Tầng số", r.numberFloors], ["Tổng số tầng", r.totalFloors],
      ["Dự án", r.project], ["Ngày đăng", formatDate(r.dateCreate) || unknown], ["Lượt xem", r.viewNum]
    ].filter(([, v]) => v);
    const both = r.price > 0 && r.priceRent > 0;
    const perM2 = unit ? `<span class="unit-price">${esc(unit)}</span>` : "";
    const photos = listingPhotos(r);

    const from = document.referrer && new URL(document.referrer);
    const fromList = from && from.origin === location.origin && from.pathname === new URL("listings.html", location.href).pathname;
    const back = fromList ? "listings.html" + from.search : "listings.html";
    $("#detail").html(`
      <nav class="crumbs" aria-label="Đường dẫn"><a id="backList" href="${esc(back)}">← Danh sách</a> / <a href="listings.html?request=${r.request}">Tin ${esc((REQUESTS[r.request] || "").toLowerCase())}</a>${r.projectId != null && r.project ? ` / <a href="listings.html?projectId=${r.projectId}">${esc(r.project)}</a>` : ""}</nav>
      <div class="property-head">
        <div>
          <h1 class="detail-title">${esc(title)}</h1>
          <p><i class="fas fa-map-marker-alt"></i> ${esc(place || r.project || "Chưa cập nhật địa chỉ")}</p>
          <button type="button" id="copyLink" class="btn btn-sm btn-line mt-2"><i class="fas fa-link"></i>Sao chép liên kết</button>
        </div>
        <div class="price-block">
          <div class="detail-price">${listingPrice(r)}</div>${issues.length ? "Giá cần xác nhận" : perM2}
          ${both && !isRent(r.request) && !issues.length ? `<div>Có thể thuê với giá <strong>${formatMoney(r.priceRent)}/tháng</strong></div>` : ""}
        </div>
      </div>
      <aside class="review-note" aria-label="Tình trạng thông tin">
        <strong>Tin #${id}${issues.length ? " · Cần kiểm tra thông tin" : ""}</strong>
        ${old ? `<span>Tin cũ · Đăng ngày ${esc(formatDate(r.dateCreate))}. Hãy xác nhận lại giá và tình trạng giao dịch.</span>` : ""}
        ${issues.length ? `<ul>${issues.map(text => `<li>${esc(text)}</li>`).join("")}</ul>` : ""}
        <div id="duplicates" aria-live="polite"></div>
      </aside>
      <div class="row">
        <div class="col-lg-8">
          <div class="photo-wrap">
            <button class="gallery-main" id="mainPhoto" aria-label="Phóng to ảnh${photos[0].sample ? " minh hoạ" : ""}" aria-haspopup="dialog">${mediaHtml(r, photos[0])}</button>
            <span class="tag">${esc(REQUESTS[r.request] || "Tin đăng")}</span>
            ${saveButton(r.id, r.title)}
            <span class="zoom" aria-hidden="true"><i class="fas fa-expand"></i></span>
          </div>
          ${photos.length > 1 ? `<div class="thumbs">${photos.map((p, i) => `<button type="button" class="${i ? "" : "active"}" aria-pressed="${i === 0}" data-photo="${i}" aria-label="Ảnh ${i + 1}">${mediaHtml(r, p)}</button>`).join("")}</div>` : ""}
          <p class="small mt-2 mb-0">${photos[0].sample ? "Ảnh minh hoạ. Chưa có ảnh của bất động sản để đối chiếu." : "Ảnh đính kèm tin đăng, chưa được xác minh."}</p>
          <button class="btn btn-accent btn-block d-lg-none mt-3" id="goOrder">Đặt lịch hoặc gửi yêu cầu ↓</button>
          <section class="sheet"><h2>Thông tin bất động sản</h2>
            <dl class="facts">${facts.map(([k, v]) => `<div><dt>${k}</dt><dd>${esc(v)}</dd></div>`).join("")}</dl></section>
          <section class="sheet"><h2>Mô tả</h2>
            <p class="description">${r.description?.trim() ? esc(r.description) : "Tin chưa có mô tả. Hãy hỏi thêm về hiện trạng và nội thất."}</p>
          </section>
          <section class="sheet"><h2>Vị trí</h2>
            ${map ? `<p>${map.coordinates ? "Tọa độ trong tin, chưa xác minh" : "Chưa có tọa độ hợp lệ. Chỉ tìm gần đúng theo địa chỉ hoặc dự án"} · ${esc(map.query)}</p>
              <a target="_blank" rel="noopener noreferrer" href="https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(map.query)}"><i class="fas fa-map-marker-alt mr-1" aria-hidden="true"></i>Tìm trên Google Maps (tab mới)</a>` : "Chưa đủ thông tin để tìm trên bản đồ."}
          </section>
          <details class="sheet">
            <summary>Soạn phản ánh tin sai</summary>
            <p class="mt-3">Home24h chưa có kênh nhận báo lỗi trực tuyến. Bạn có thể sao chép nội dung để chuyển cho người quản lý. Thao tác này không gửi phản ánh.</p>
            <label for="reportNote">Thông tin cần kiểm tra</label>
            <textarea rows="3" class="form-control" id="reportNote" maxlength="1000" placeholder="Ghi rõ chi tiết cần đối chiếu"></textarea>
            <button type="button" class="btn btn-line mt-2" id="copyReport">Sao chép phản ánh kèm mã tin</button>
          </details>
        </div>
        <div class="col-lg-4 mt-4 mt-lg-0" id="orderBox"></div>
      </div>
      <section class="mt-5" id="similar"></section>`);

    if (listingQuality.duplicateKey(r)) {
      // Đối chiếu lại với các tin công khai. Không lưu mã tin nghi trùng vào giao diện.
      api.get("/public/realestates", { keyword: r.address.trim(), projectId: r.projectId, type: r.type, size: 60 })
        .then(page => {
          const matches = page.content.filter(x => x.id !== id && listingQuality.duplicateKey(x) === listingQuality.duplicateKey(r));
          if (matches.length) {
            $("#duplicates").html("Nghi trùng tiêu đề và địa chỉ với " + matches.map(x =>
              `<a href="detail.html?id=${x.id}">tin #${x.id}</a>`).join(", ") + ". Cần đối chiếu với người đăng.");
          }
        }).catch(() => $("#duplicates").text("Chưa đối chiếu được các tin cùng địa chỉ."));
    }
    $("#copyReport").on("click", async () => {
      const report = ["Đề nghị kiểm tra tin #" + id, title, new URL("detail.html?id=" + id, location.href).href,
        ...issues, $("#duplicates").text(), $("#reportNote").val().trim()].filter(Boolean).join("\n");
      try {
        await navigator.clipboard.writeText(report);
        showToast("Đã sao chép. Phản ánh chưa được gửi.", "success");
      } catch {
        window.prompt("Sao chép nội dung phản ánh", report);
      }
    });

    $("#copyLink").on("click", async () => {
      try {
        await navigator.clipboard.writeText(location.href);
        showToast("Đã sao chép liên kết tin", "success");
      } catch {
        window.prompt("Chọn và sao chép liên kết tin", location.href);
      }
    });

    if (fromList && history.length > 1) {
      $("#backList").on("click", e => {
        if (e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
        e.preventDefault();
        history.back();
      });
    }
    const viewer = document.getElementById("viewer");
    const frame = document.getElementById("fullPhoto");
    let current = 0;
    function zoom(on) {
      frame.classList.toggle("zoomed", on);
      frame.scrollTo(on ? frame.clientWidth / 2 : 0, on ? frame.clientHeight / 2 : 0);
      $("#photoZoom").attr("aria-label", on ? "Thu nhỏ" : "Phóng to")
        .find("i").attr("class", on ? "fas fa-search-minus" : "fas fa-search-plus");
    }
    function selectPhoto(index) {
      current = (index + photos.length) % photos.length;
      $(".thumbs button").removeClass("active").attr("aria-pressed", "false")
        .eq(current).addClass("active").attr("aria-pressed", "true");
      $("#mainPhoto").html(mediaHtml(r, photos[current]));
      if (!viewer.open) return;
      zoom(false);
      frame.innerHTML = $("#mainPhoto").html();
      $("#photoCount").text(`Ảnh ${current + 1} / ${photos.length}${photos[current].sample ? " · Ảnh minh hoạ" : ""}`);
    }
    $(".thumbs").on("click", "button", function () { selectPhoto(+this.dataset.photo); });
    $("#mainPhoto").on("click", () => {
      viewer.showModal();
      selectPhoto(current);
    });
    $("#viewer [data-step]").prop("hidden", photos.length < 2).on("click", function () {
      selectPhoto(current + Number(this.dataset.step));
    });
    viewer.onkeydown = e => {
      if (photos.length > 1 && ["ArrowLeft", "ArrowRight"].includes(e.key)) {
        e.preventDefault();
        selectPhoto(current + (e.key === "ArrowLeft" ? -1 : 1));
      }
    };
    $("#photoZoom").on("click", () => zoom(!frame.classList.contains("zoomed")));
    let drag;
    frame.onpointerdown = e => {
      if (e.button !== 0) return;
      frame.setPointerCapture(e.pointerId);
      drag = { x: e.clientX, y: e.clientY, left: frame.scrollLeft, top: frame.scrollTop };
    };
    frame.onpointermove = e => {
      if (!frame.hasPointerCapture(e.pointerId) || !frame.classList.contains("zoomed")) return;
      frame.scrollTo(drag.left + drag.x - e.clientX, drag.top + drag.y - e.clientY);
    };
    frame.onpointerup = e => {
      if (frame.hasPointerCapture(e.pointerId) && Math.hypot(e.clientX - drag.x, e.clientY - drag.y) < 5)
        zoom(!frame.classList.contains("zoomed"));
    };
    initOrder(r);
    $("#goOrder").on("click", () => {
      document.getElementById("orderForm").scrollIntoView();
      document.getElementById("orderType").focus({ preventScroll: true });
    });
    api.get(`/public/realestates/${id}/similar`, { limit: 3 }).then(list => {
      if (list.length) $("#similar").html(`<div class="section-head"><h2>Tin tương tự</h2></div><div class="floor">${cardsHtml(list)}</div>`);
    }).catch(e => $("#similar").html(errorHtml(e)));
  }
});
