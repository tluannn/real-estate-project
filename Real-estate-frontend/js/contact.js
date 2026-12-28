"use strict";
$(function () {
  $("#contactListing").select2({
    width: "100%", language: "vi", placeholder: "Tìm dự án, địa chỉ",
    ajax: {
      delay: 300,
      transport(params, success, failure) {
        const page = (params.data.page || 1) - 1;
        let cancelled = false;
        api.get("/public/realestates", { keyword: params.data.term, page, size: 12 })
          .then(result => !cancelled && success({
            results: result.content.map(r => ({ ...r, text: `#${r.id} · ${r.title || r.address}` })),
            pagination: { more: page + 1 < result.totalPages }
          })).catch(error => { if (!cancelled) failure(error); });
        return { abort() { cancelled = true; } };
      }
    }
  }).on("select2:select", e => initOrder(e.params.data));
});
