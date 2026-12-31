"use strict";
$(function () {
  if (!me) return;
  renderShell("dashboard");
  Chart.defaults.global.defaultFontFamily = '"Be Vietnam Pro", sans-serif';
  const styles = getComputedStyle(document.documentElement);
  Chart.defaults.global.defaultFontColor = styles.getPropertyValue("--muted").trim();
  const BAR = styles.getPropertyValue("--brand").trim();
  const grid = { color: styles.getPropertyValue("--surface-alt").trim(), drawBorder: false, drawTicks: false };

  const bars = (id, type, labels, data) => new Chart(document.getElementById(id), {
    type,
    data: { labels, datasets: [{ label: "Số tin", data, backgroundColor: BAR, hoverBackgroundColor: styles.getPropertyValue("--brand-deep").trim(), barPercentage: .76, maxBarThickness: 24 }] },
    options: {
      maintainAspectRatio: false, legend: { display: false },
      animation: { duration: matchMedia("(prefers-reduced-motion: reduce)").matches ? 0 : 350 },
      hover: { animationDuration: 0 },
      tooltips: { backgroundColor: "#102d2c", cornerRadius: 8, xPadding: 12, yPadding: 10, displayColors: false },
      layout: { padding: { top: 6, right: 10, bottom: 4 } },
      scales: {
        xAxes: [{ gridLines: { ...grid, display: type !== "bar" },
          ticks: { padding: 8, autoSkip: true, maxRotation: 40, beginAtZero: true, precision: 0, maxTicksLimit: type === "bar" ? 12 : 6 } }],
        yAxes: [{ gridLines: { ...grid, display: type === "bar" },
          ticks: { padding: 8, beginAtZero: true, precision: 0, callback: label => type !== "bar" && label?.length > 18 ? label.slice(0, 17) + "…" : label } }]
      }
    }
  });

  const box = (text, icon, tone, href) => `<div class="col-6 col-lg-3"><div class="small-box"><div class="inner"><h3><span class="skeleton" aria-label="Đang tải"></span></h3><p>${text}</p></div>
    <div class="metric-icon badge-${tone}" aria-hidden="true"><i class="fas ${icon}"></i></div><a href="${href}" class="small-box-footer">Xem danh sách →</a></div></div>`;
  $("#boxes").html(
    box("Tin chờ duyệt", "fa-hourglass-half", "warning", "entity.html?r=realestates&status=0")
    + box("Đơn mới chưa xử lý", "fa-calendar-check", "danger", "entity.html?r=orders&status=0")
    + box("Tin đang hiển thị", "fa-home", "success", "entity.html?r=realestates&status=1")
    + box("Khách hàng", "fa-users", "info", "entity.html?r=customers"));

  api.get("/dashboard").then(d => {
    const counts = [d.listingsByStatus[0], d.ordersByStatus[0], d.listingsByStatus[1], d.customers];
    $("#boxes h3").each(function (i) { $(this).text(numberVi.format(counts[i] || 0)); });
    bars("byMonth", "bar", d.listingsByMonth.map(x => x.month), d.listingsByMonth.map(x => x.count));
    bars("byProject", "horizontalBar", d.topProjects.map(x => x.name), d.topProjects.map(x => x.count));
  }).catch(e => { $("#boxes .skeleton").replaceWith("—"); toast(e.message, false); });

  api.get("/orders", { size: 6 }).then(p => $("#orders").html(p.content.map(o => `<tr><td>#${o.id}</td><td>${esc(o.fullName)}</td><td>${o.phone ? `<a href="tel:${esc(o.phone)}">${esc(o.phone)}</a>` : "—"}</td><td>${esc(ORDER_TYPES[o.orderType])}</td><td>${formatDate(o.visitDate)}</td><td>${statusBadge(ORDER_STATUS, o.status)}</td></tr>`).join("")
    || `<tr><td colspan="6" class="empty-state"><i class="far fa-calendar" aria-hidden="true"></i>Chưa có đơn nào. Đơn khách đặt trên trang sẽ hiện ở đây.</td></tr>`)).catch(e => toast(e.message, false));
  api.get("/realestates", { status: 0, size: 6 }).then(p => $("#pending").html(p.content.map(r => `<tr><td>#${r.id}</td><td><a href="entity.html?r=realestates&amp;status=0">${esc(r.title || r.address || "Tin #" + r.id)}</a></td><td>${listingPrice(r)}</td><td>${formatDate(r.dateCreate)}</td></tr>`).join("")
    || `<tr><td colspan="4" class="empty-state"><i class="fas fa-check-circle" aria-hidden="true"></i>Không có tin nào chờ duyệt.</td></tr>`)).catch(e => toast(e.message, false));
});
