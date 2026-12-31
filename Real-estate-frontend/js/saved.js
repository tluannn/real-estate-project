"use strict";

const savedKey = "home24h.saved." + (currentCustomer()?.id ?? "guest");
const readSaved = () => new Set((localStorage.getItem(savedKey) || "").split(",").filter(id => /^\d+$/.test(id)));
let saved = readSaved();
function updateHeart() {
  $("#saved i").toggleClass("fas", saved.size > 0).toggleClass("far", !saved.size);
  $("#savedCount").text(saved.size).prop("hidden", !saved.size);
  $("#saved").attr("aria-label", saved.size ? "Tin đã lưu (" + saved.size + ")" : "Tin đã lưu");
}
$(updateHeart);
window.addEventListener("pageshow", e => {
  if (!e.persisted) return;
  saved = readSaved();
  updateHeart();
  $(".heart").each(function () {
    const active = saved.has(this.dataset.id);
    $(this).attr("aria-pressed", String(active)).find("i").toggleClass("fas", active).toggleClass("far", !active);
  });
});

function saveButton(id, title) {
  const active = saved.has(String(id));
  return `<button class="heart" data-id="${id}" aria-label="Lưu tin ${esc(title)}" aria-pressed="${active}">
    <i class="${active ? "fas" : "far"} fa-heart"></i></button>`;
}

function cardsHtml(list) {
  const duplicates = new Set(listingQuality.duplicateGroups(list).flat());
  return list.map(r => savedCard(r, duplicates.has(r.id))).join("");
}

function savedCard(r, duplicate = false) {
  return `<article>${cardHtml(r, duplicate)}${saveButton(r.id, r.title)}</article>`;
}

const emptySaved = noteHtml("Bạn chưa lưu tin nào trên trình duyệt này.");
$(document).on("click", ".heart", function () {
  $("#saveError").remove();
  const id = this.dataset.id;
  const active = !saved.has(id);
  if (active) saved.add(id);
  else saved.delete(id);
  try {
    localStorage.setItem(savedKey, [...saved].join(","));
  } catch {
    if (active) saved.delete(id);
    else saved.add(id);
    $("<p>", { id: "saveError", role: "alert", class: "notice notice-error mb-0",
      text: "Không thể lưu tin trên trình duyệt này. Vui lòng kiểm tra quyền lưu dữ liệu." })
      .appendTo($(this).closest("article, .photo-wrap"));
    return;
  }
  updateHeart();
  showToast(active ? "Đã lưu tin" : "Đã bỏ lưu tin", "success");
  $(`.heart[data-id="${id}"]`).attr("aria-pressed", String(active))
    .find("i").toggleClass("fas", active).toggleClass("far", !active);
  if (!active) {
    $(`#savedList .heart[data-id="${id}"]`).closest("article").remove();
    if (!saved.size) $("#savedList").html(emptySaved);
  }
});

$(document).on("click", "#saved", function () {
  if (!$("#savedDialog").length) $("body").append(`
  <dialog id="savedDialog" aria-labelledby="savedTitle">
    <div class="section-head"><h2 id="savedTitle">Tin đã lưu</h2><form method="dialog"><button class="btn btn-line" aria-label="Đóng">Đóng</button></form></div>
    <div id="savedList" class="floor" aria-live="polite"></div>
  </dialog>`);
  document.getElementById("savedDialog").showModal();
  $("#savedList").html(saved.size ? "" : emptySaved);
  for (const id of saved) {
    const $slot = $(skeletonCardsHtml(1)).appendTo("#savedList");
    api.get("/public/realestates/" + id)
      .then(r => $slot.replaceWith(savedCard(r)))
      .catch(e => $slot.removeClass("skeleton").removeAttr("aria-hidden").html(errorHtml(e) + saveButton(id, id)));
  }
});
