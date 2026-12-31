"use strict";

const root = process.env.HOME24H_URL || "http://localhost:5500/Real-estate-frontend/";

// Tránh tăng lượt xem khi kiểm thử chi tiết. Card và chi tiết dùng cùng DTO ListingCard.
async function readOnlyDetails(page) {
  const rows = new Map();
  await page.route(/\/api\/public\/realestates(?:\?.*)?$/, async route => {
    const response = await route.fetch();
    const data = await response.json();
    for (const r of data.content || []) rows.set(r.id, r);
    await route.fulfill({ response, json: data });
  });
  await page.route(/\/api\/public\/realestates\/\d+$/, route => {
    const id = Number(route.request().url().split("/").pop());
    return rows.has(id) ? route.fulfill({ json: rows.get(id) }) : route.abort();
  });
  return rows;
}

module.exports = { root, readOnlyDetails };
