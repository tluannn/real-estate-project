"use strict";
$(function () {
  if (!me) return;
  renderShell("dashboard");
  Chart.defaults.global.defaultFontFamily = '"Be Vietnam Pro", sans-serif';
  Chart.defaults.global.defaultFontColor = "#475569";
  const BAR = "#0f766e";

  const bars = (id, type, labels, data) => new Chart(document.getElementById(id), {
    type,
    data: { labels, datasets: [{ label: "Số tin", data, backgroundColor: BAR, hoverBackgroundColor: "#0d9488", maxBarThickness: 22 }] },
    options: {
      maintainAspectRatio: false, legend: { display: false },
      layout: { padding: { bottom: type === "bar" ? 12 : 0 } },
      scales: {
        xAxes: [{ gridLines: { display: type !== "bar", color: "#e2e8f0", drawBorder: false },
          ticks: type === "bar" ? { autoSkip: true, maxRotation: 45 } : { beginAtZero: true, precision: 0 } }],
        yAxes: [{ gridLines: { display: type === "bar", color: "#e2e8f0", drawBorder: false }, ticks: { beginAtZero: true, precision: 0 } }]
      }
    }
  });

  api.get("/dashboard").then(d => {
    const box = (value, text, icon, tone, href) => `<div class="col-6 col-lg-3"><div class="small-box bg-${tone}"><div class="inner"><h3>${numberVi.format(value)}</h3><p>${text}</p></div>
      <div class="icon"><i class="fas ${icon}"></i></div><a href="${href}" class="small-box-footer">Xem danh sách</a></div></div>`;
    $("#boxes").html(
      box(d.listingsByStatus[0] || 0, "Tin chờ duyệt", "fa-hourglass-half", "warning", "entity.html?r=realestates&status=0")
      + box(d.ordersByStatus[0] || 0, "Đơn mới chưa xử lý", "fa-calendar-check", "danger", "entity.html?r=orders&status=0")
      + box(d.listingsByStatus[1] || 0, "Tin đang hiển thị", "fa-home", "teal", "entity.html?r=realestates&status=1")
      + box(d.customers, "Khách hàng", "fa-users", "info", "entity.html?r=customers"));
    bars("byMonth", "bar", d.listingsByMonth.map(x => x.month), d.listingsByMonth.map(x => x.count));
    bars("byProject", "horizontalBar", d.topProjects.map(x => x.name), d.topProjects.map(x => x.count));
  }).catch(e => toast(e.message, false));

  api.get("/orders", { size: 6 }).then(p => $("#orders").html(p.content.map(o => `<tr><td>#${o.id}</td><td>${esc(o.fullName)}</td><td>${esc(o.phone)}</td><td>${esc(ORDER_TYPES[o.orderType])}</td><td>${formatDate(o.visitDate)}</td><td>${statusBadge(ORDER_STATUS, o.status)}</td></tr>`).join("")
    || `<tr><td colspan="6" class="text-muted">Chưa có đơn nào. Đơn khách đặt trên trang sẽ hiện ở đây.</td></tr>`));
  api.get("/realestates", { status: 0, size: 6 }).then(p => $("#pending").html(p.content.map(r => `<tr><td>#${r.id}</td><td>${esc(r.title || r.address)}</td><td>${listingPrice(r)}</td><td>${formatDate(r.dateCreate)}</td></tr>`).join("")
    || `<tr><td colspan="4" class="text-muted">Không có tin nào chờ duyệt.</td></tr>`));
});
