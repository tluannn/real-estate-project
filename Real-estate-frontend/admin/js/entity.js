"use strict";
/* Màn hình quản lý dùng chung cho mọi bảng, vẽ theo khai báo trong entities.js. */
$(async function () {
  const resource = new URLSearchParams(location.search).get("r");
  const entity = Object.hasOwn(ENTITIES, resource || "") ? ENTITIES[resource] : null;
  if (!me) return;
  if (!entity || (entity.adminOnly && !isAdmin)) { location.replace("index.html"); return; }

  const fields = entity.fields.filter(f => isAdmin || !f.adminOnly);
  const field = name => fields.find(f => f.name === name);
  const columns = entity.list.map(field).filter(Boolean);
  const names = {}; // names["projects"][3072] = "KINGDOM 101"
  let editing = null;

  document.title = entity.title + " | Quản trị";
  $("#title").text(entity.title);
  renderShell(resource);

  if (resource === "orders") {
    const handler = field("handledBy");
    handler.readonly = !isAdmin;
    try {
      const employees = await api.get("/employees/options");
      handler.map = Object.fromEntries(employees.map(e => [e.id, e.name]));
    } catch (e) {
      toast(e.message, false);
    }
  }

  /* ---------- Bảng ---------- */

  /** Tải tên của các dòng được trỏ tới, mỗi bảng một lần gọi. */
  function loadNames(rows, fieldList) {
    const need = {};
    fieldList.filter(f => f.type === "ref" || f.type === "refs").forEach(f => rows.forEach(r => {
      const ids = f.type === "ref" ? [r[f.name]] : String(r[f.name] || "").split(",").map(s => s.trim()).filter(Boolean).map(Number);
      ids.filter(id => Number.isInteger(id) && !(names[f.to] ||= {})[id]).forEach(id => (need[f.to] ||= new Set()).add(id));
    }));
    return Promise.all(Object.entries(need).map(([to, ids]) =>
      api.get(`/${to}/by-ids`, { ids: [...ids].join(",") }).then(list => list.forEach(x => { names[to][x.id] = labelOf(to, x); }))));
  }

  function cell(f, value, row) {
    if (value === null || value === undefined || value === "") return "";
    if (resource === "orders" && f.name === "phone") return `<a href="tel:${esc(value)}">${esc(value)}</a>`;
    if (resource === "orders" && f.name === "realestateId") {
      return `<a href="../detail.html?id=${value}" target="_blank" rel="noopener">${esc(names[f.to]?.[value] || "Tin #" + value)}</a>`;
    }
    switch (f.type) {
      case "count": return `<a class="badge badge-info" href="entity.html?r=realestates&amp;customerId=${row.id}" aria-label="Xem ${value} bất động sản của khách hàng số ${row.id}">${value} BĐS</a>`;
      case "enum": return f.name === "status" ? statusBadge(f.map, value) : esc(f.map[value] ?? value);
      case "money": return value > 0 ? formatMoney(value) : "";
      case "date": case "datetime": return formatDate(value);
      case "bool": return value ? "Có" : "Không";
      case "ref": return esc(names[f.to]?.[value] ?? "Mã " + value + " (không còn)");
      // Diện tích 0 trong dữ liệu gốc nghĩa là chưa nhập
      case "decimal": return /acreage|area/i.test(f.name) && !(value > 0) ? "—" : esc(numberVi.format(value));
      case "photo": {
        const photos = photosOf(value);
        if (resource !== "realestates") return `${photos.length} ảnh`;
        return photos.length ? `<img src="${photoUrl(photos[0])}" width="64" height="48" style="object-fit:cover" loading="lazy" alt="Ảnh tin #${row.id}">` : "";
      }
      default: { const t = String(value); return t.length > 48 ? `<span title="${esc(t)}">${esc(t.slice(0, 48))}…</span>` : esc(t); }
    }
  }

  const quick = {
    realestates: r => r.status === 0 ? [["success", "fa-check", "Duyệt", { status: 1 }], ["warning", "fa-times", "Từ chối", { status: 2 }]] : [],
    orders: r => {
      if (r.status !== 0 && r.status !== 1) return [];
      const next = r.status === 0 ? ["info", "fa-phone", "Đã liên hệ", { status: 1 }] : ["success", "fa-check", "Hoàn thành", { status: 2 }];
      return [next, ["danger", "fa-times", "Huỷ", { status: 3 }]];
    }
  };

  function actions(row) {
    const canDelete = isAdmin || (resource === "realestates" && me.role === "STAFF" &&
      row.createBy != null && row.createBy === me.id);
    const fast = (quick[resource]?.(row) || []).map(([tone, icon, text], i) => `<button class="btn btn-xs btn-${tone}" data-quick="${i}"><i class="fas ${icon}"></i> ${text}</button>`).join(" ");
    return `${fast} <button class="btn btn-xs btn-default" data-edit title="Sửa" aria-label="Sửa dòng ${row.id}"><i class="fas fa-pen"></i></button>
      ${canDelete ? `<button class="btn btn-xs btn-default text-danger" data-delete title="Xoá" aria-label="Xoá dòng ${row.id}"><i class="fas fa-trash"></i></button>` : ""}`;
  }

  $("#table").html(`<thead><tr><th>Mã</th>${columns.map(c => `<th>${esc(c.label.replace(" (đồng)", ""))}</th>`).join("")}<th class="text-right">Thao tác</th></tr></thead>`);
  const [sortField, sortDir] = (entity.sort || "id,desc").split(",");
  /* ---------- Bộ lọc ---------- */

  const filterFields = (entity.filters || []).map(field);
  $("#filters").html(filterFields.map(f => `<div class="${f.name === "customerId" ? "col-12 col-md-6 col-xl-4" : "col-6 col-md-3"} mb-2"><label for="flt_${f.name}">${esc(f.label)}</label><select class="form-control form-control-sm" id="flt_${f.name}" data-filter="${f.name}">
    <option value="">Tất cả</option>${f.type === "enum" ? options(f.map) : ""}</select></div>`).join("")).toggle(filterFields.length > 0);
  filterFields.filter(f => f.type === "ref").forEach(f => picker($("#flt_" + f.name), f, "Tất cả", $("body"), n => $("#flt_" + n).val()));
  const preset = new URLSearchParams(location.search).get("status");
  if (preset !== null) $("#flt_status").val(preset);
  const customer = new URLSearchParams(location.search).get("customerId");
  if (resource === "realestates" && /^\d+$/.test(customer)) {
    const $picker = $("#flt_customerId");
    $picker.append(new Option("Khách hàng #" + customer, customer, true, true)).trigger("change.select2");
    api.get("/customers/" + customer).then(row => {
      if ($picker.val() !== customer) return;
      $picker.empty().append(new Option("Tất cả", ""), new Option(labelOf("customers", row), customer, true, true)).trigger("change.select2");
    }).catch(e => toast(e.message, false));
  }
  function filterValues() {
    return Object.fromEntries($("[data-filter]").toArray().map(s => [s.dataset.filter, s.value]));
  }

  const table = $("#table").DataTable({
    dom: '<"table-tools"lf>r<"table-responsive"t><"table-tools"ip>',
    serverSide: true, processing: true, searchDelay: 400, autoWidth: false, pageLength: 20, lengthMenu: [10, 20, 50, 100],
    order: [[Math.max(["id", ...entity.list].indexOf(sortField), 0), sortDir]],
    columns: [{ data: "id", name: "id" }, ...columns.map(f => ({ data: f.name, name: f.name, orderable: f.type !== "count", render: (v, t, row) => cell(f, v, row), className: ["money", "number", "decimal"].includes(f.type) ? "text-right" : f.type === "text" ? "table-text" : "" })),
      { data: null, orderable: false, className: "text-right text-nowrap", render: (d, t, row) => actions(row) }],
    ajax(req, callback) {
      const o = req.order[0];
      api.get("/" + resource, {
        q: req.search.value, page: Math.floor(req.start / req.length), size: req.length,
        sort: o ? `${req.columns[o.column].name},${o.dir}` : "", ...filterValues()
      }).then(async p => {
        await loadNames(p.content, columns);
        callback({ draw: req.draw, recordsTotal: p.totalElements, recordsFiltered: p.totalElements, data: p.content });
      }).catch(e => { toast(e.message, false); callback({ draw: req.draw, recordsTotal: 0, recordsFiltered: 0, data: [] }); });
    },
    language: {
      search: "Tìm kiếm", lengthMenu: "Hiện _MENU_ dòng", info: "Dòng _START_ đến _END_ trong _TOTAL_", infoEmpty: "Không có dòng nào", infoFiltered: "",
      zeroRecords: "Không tìm thấy dữ liệu phù hợp", processing: "Đang tải…", paginate: { previous: "Trước", next: "Sau" }, thousands: "."
    }
  });

  $("#filters").on("change", "select", function () {
    if (this.dataset.filter === "customerId") {
      const url = new URL(location.href);
      if (this.value) url.searchParams.set("customerId", this.value);
      else url.searchParams.delete("customerId");
      history.replaceState(null, "", url);
    }
    table.ajax.reload();
  });

  /* ---------- Form ---------- */

  /** Ô chọn có tìm kiếm, tải dữ liệu từng trang từ API nên bảng 30.000 đường vẫn nhanh. */
  function picker($select, f, placeholder, $parent, valueOf) {
    $select.select2({
      placeholder, allowClear: true, dropdownParent: $parent, width: "100%", language: "vi", multiple: f.type === "refs",
      ajax: {
        delay: 250,
        transport(params, success, failure) {
          const by = Object.fromEntries(Object.entries(f.dep || {}).map(([k, from]) => [k, valueOf(from)]));
          const page = params.data.page || 1;
          api.get("/" + f.to, { q: params.data.term, page: page - 1, size: 20, sort: "id,asc", ...by })
            .then(p => success({ results: p.content.map(x => ({ id: x.id, text: labelOf(f.to, x) })), pagination: { more: page < p.totalPages } })).catch(failure);
        }
      }
    });
  }

  function inputHtml(f, value) {
    const attrs = `id="f_${f.name}" name="${f.name}"${f.required ? " required" : ""}`;
    const v = value ?? "";
    switch (f.type) {
      case "area": return `<textarea class="form-control" ${attrs} rows="3">${esc(v)}</textarea>`;
      case "enum": return `<select class="custom-select" ${attrs}>${options(f.map, f.required ? undefined : "Chưa chọn")}${v !== "" && !(v in f.map) ? `<option value="${esc(v)}">Mã ${esc(v)}</option>` : ""}</select>`;
      case "bool": return `<select class="custom-select" ${attrs}>${options({ 1: "Có", 0: "Không" }, "Chưa rõ")}</select>`;
      case "ref": return `<select class="form-control" ${attrs}><option value=""></option>${v !== "" ? `<option value="${v}" selected>${esc(names[f.to]?.[v] ?? "Mã " + v + " (không còn)")}</option>` : ""}</select>`;
      case "refs": return `<select class="form-control" ${attrs} multiple>${String(v).split(",").map(s => s.trim()).filter(Boolean).map(id => `<option value="${esc(id)}" selected>${esc(names[f.to]?.[id] ?? "Mã " + id)}</option>`).join("")}</select>`;
      case "number": return `<input type="number" step="1" class="form-control" ${attrs} value="${esc(v)}">`;
      case "decimal": return `<input type="number" step="any" class="form-control" ${attrs} value="${esc(v)}">`;
      case "money": return `<input type="number" step="1" min="0" class="form-control" ${attrs} value="${esc(v)}" data-money><small class="form-text text-muted">${v > 0 ? formatMoney(v) : ""}</small>`;
      case "date": return `<input type="date" class="form-control" ${attrs} value="${esc(v)}">`;
      case "datetime": return `<input type="datetime-local" step="1" class="form-control" ${attrs} value="${esc(v)}">`;
      case "password": return `<input type="password" class="form-control" ${attrs} autocomplete="new-password" placeholder="${editing ? "Để trống nếu không đổi" : ""}">`;
      case "photo": return `<input type="hidden" ${attrs} value="${esc(v)}"><input type="file" class="form-control-file" data-upload="${f.name}" accept="image/jpeg,image/png,image/gif" multiple aria-label="Chọn ảnh"><div class="photo-list" data-photos="${f.name}"></div>`;
      default: return `<input class="form-control" ${attrs} value="${esc(v)}">`;
    }
  }

  async function openForm(row) {
    editing = row;
    try {
      if (row) await loadNames([row], fields);
    } catch (e) { toast(e.message, false); return; }
    const shown = fields.filter(f => !f.readonly);
    $("#formTitle").text(row ? `Sửa ${entity.title.toLowerCase()} số ${row.id}` : `Thêm ${entity.title.toLowerCase()}`);
    $("#fields").html(shown.map(f => `<div class="form-group ${["area", "photo", "refs"].includes(f.type) ? "col-12" : "col-md-6 col-lg-4"}">
      <label for="f_${f.name}">${esc(f.label)}${f.required ? ' <span class="text-danger" title="Bắt buộc">*</span>' : ""}</label>${inputHtml(f, row?.[f.name])}</div>`).join(""));
    shown.forEach(f => {
      const $i = $("#f_" + f.name);
      if (f.type === "enum" || f.type === "bool") $i.val(String(row?.[f.name] ?? (f.name === "status" && resource === "realestates" ? 1 : f.required ? Object.keys(f.map)[0] : "")));
      if (f.type === "ref" || f.type === "refs") picker($i, f, "Chọn", $("#modal"), n => $("#f_" + n).val());
      if (f.type === "photo") drawPhotos(f.name);
    });
    // Đổi tỉnh thì bỏ quận, đổi quận thì bỏ phường và đường
    shown.filter(f => f.dep).forEach(f => Object.values(f.dep).forEach(from => $("#f_" + from).on("change", () => $("#f_" + f.name).val(null).trigger("change"))));
    clearFormErrors($("#form"));
    $("#modal").modal("show");
  }

  function drawPhotos(name) {
    $(`[data-photos=${name}]`).html(photosOf($("#f_" + name).val()).map((p, i) => `<figure><img src="${photoUrl(p)}" alt="${esc(p)}"><button type="button" data-remove="${i}" aria-label="Bỏ ảnh ${i + 1}">×</button></figure>`).join(""));
  }

  $("#fields").on("input", "[data-money]", function () { $(this).next("small").text(this.value > 0 ? formatMoney(+this.value) : ""); })
    .on("click", "[data-remove]", function () {
      const name = $(this).closest("[data-photos]").data("photos");
      const list = photosOf($("#f_" + name).val());
      list.splice($(this).data("remove"), 1);
      $("#f_" + name).val(list.join(","));
      drawPhotos(name);
    })
    .on("change", "[data-upload]", async function () {
      const name = this.dataset.upload, files = [...this.files];
      this.value = "";
      for (const file of files) {
        try {
          const saved = await api.upload(file);
          $("#f_" + name).val([...photosOf($("#f_" + name).val()), saved].join(","));
          drawPhotos(name);
        } catch (e) { toast(`${file.name}: ${e.message}`, false); }
      }
    });

  /** Chỉ gửi các ô đã thay đổi, tránh ghi đè dữ liệu người khác vừa sửa. */
  function readForm() {
    const body = {};
    fields.filter(f => !f.readonly).forEach(f => {
      const raw = $("#f_" + f.name).val();
      let value;
      if (f.type === "refs") value = (raw || []).join(",");
      else if (raw === "" || raw === null) value = null;
      else if (["number", "decimal", "money", "ref", "bool"].includes(f.type) || (f.type === "enum" && /^-?\d+$/.test(raw))) value = Number(raw);
      else value = raw;
      if (f.type === "password" && value === null) return;
      if (editing ? String(value ?? "") !== String(editing[f.name] ?? "") : value !== null) body[f.name] = value;
    });
    return body;
  }

  $("#form").on("submit", function (e) {
    e.preventDefault();
    const $save = $("#save").prop("disabled", true);
    (editing ? api.put(`/${resource}/${editing.id}`, readForm()) : api.post("/" + resource, readForm())).then(row => {
      if (names[resource]) delete names[resource][row.id];
      $("#modal").modal("hide");
      toast(editing ? "Đã lưu thay đổi" : "Đã thêm dòng số " + row.id);
      table.ajax.reload(null, false);
    }).catch(err => showFormErrors($("#form"), err)).always(() => $save.prop("disabled", false));
  });

  const rowOf = el => table.row($(el).closest("tr")).data();
  $("#add").on("click", () => openForm(null));
  $("#table").on("click", "[data-edit]", function () { openForm(rowOf(this)); })
    .on("click", "[data-quick]", function () {
      const row = rowOf(this), change = quick[resource](row)[$(this).data("quick")][3];
      if (resource === "orders") {
        if (!confirm(`Chuyển đơn #${row.id} sang trạng thái “${ORDER_STATUS[change.status]}”?`)) return;
        if (row.handledBy == null) change.handledBy = me.id;
      }
      api.put(`/${resource}/${row.id}`, change).then(() => { toast("Đã cập nhật dòng số " + row.id); table.ajax.reload(null, false); }).catch(e => toast(e.message, false));
    })
    .on("click", "[data-delete]", function () {
      const row = rowOf(this);
      $("#deleteText").text(`Xoá "${labelOf(resource, row)}"? Thao tác này không hoàn tác được.`);
      $("#confirmDelete").off("click").on("click", () => api.del(`/${resource}/${row.id}`)
        .then(() => { toast("Đã xoá dòng số " + row.id); table.ajax.reload(null, false); }).catch(e => toast(e.message, false)).always(() => $("#deleteModal").modal("hide")));
      $("#deleteModal").modal("show");
    });
});
