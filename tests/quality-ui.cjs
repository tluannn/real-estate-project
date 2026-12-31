"use strict";
const assert = require("node:assert/strict");
const { chromium } = require("playwright");
const { root, readOnlyDetails } = require("./local.cjs");

(async () => {
  const browser = await chromium.launch({ channel: "msedge", args: ["--disable-gpu"] });
  try {
    const p = await browser.newPage({ serviceWorkers: "block" });
    const errors = [];
    p.setDefaultTimeout(8000);
    p.on("pageerror", e => errors.push(e.message));
    const rows = await readOnlyDetails(p);
    const cards = "#list[aria-busy=false] .listing";
    async function fit(width) {
      await p.setViewportSize({width, height: 900});
      await p.evaluate(() => document.fonts.ready);
      assert.equal(await p.evaluate(() => document.documentElement.scrollWidth), width, p.url());
    }
    await p.goto(root + "listings.html?request=0&price=3000000000-5000000000&keyword=" + encodeURIComponent("Cho thuê căn 2PN"));
    await p.waitForSelector(cards);
    assert.deepEqual(await p.locator(cards).evaluateAll(items => items.slice(0, 2).map(a => a.getAttribute("href"))),
      ["detail.html?id=1344", "detail.html?id=1343"]);
    for (const width of [320, 375, 390, 640, 768, 992, 1024, 1280, 1440]) {
      await fit(width);
      const gaps = await p.locator("#list .listing-meta").evaluateAll(items => items.slice(0, 2).map(el => {
        const date = el.querySelector("span").getBoundingClientRect();
        const badge = el.querySelector("strong").getBoundingClientRect();
        return [badge.top - date.bottom, badge.right <= el.getBoundingClientRect().right + 1, el.innerText];
      }));
      for (const [gap, fits, label] of gaps) {
        assert.match(label, /25\/04\/2022/);
        assert.match(label, /Cần kiểm tra · Nghi trùng/);
        assert(gap >= 7.9 && fits, JSON.stringify({width,gap,fits}));
      }
      console.log(width, "px · khoảng cách ngày/nhãn", gaps.map(a => a[0]));
      if (process.env.CARD_PREVIEW && [320, 1280].includes(width)) {
        await p.locator(cards).first().screenshot({ path: process.env.CARD_PREVIEW + width + ".png" });
      }
    }
    await p.click('#list [href="detail.html?id=1344"]');
    await p.waitForSelector('#duplicates a[href="detail.html?id=1343"]');
    assert.equal(await p.locator(".review-note li").count(), 4);
    assert.equal((await p.textContent(".property-head p")).trim(), rows.get(1344).address);
    assert.equal(await p.locator(".property-head .unit-price").count(), 0);
    assert.match(await p.textContent(".photo-wrap"), /Ảnh minh hoạ/);
    const map = new URL(await p.getAttribute('a[href*="google.com/maps"]', "href"));
    assert.equal(map.searchParams.get("query"), rows.get(1344).address);
    for (const w of [320, 390, 768, 1024, 1280]) await fit(w);
    await p.click("details.sheet summary");
    await p.fill("#reportNote", "Đối chiếu giao dịch");
    await p.evaluate(() => { navigator.clipboard.writeText = async text => { window.testReport = text; }; });
    await p.click("#copyReport");
    await p.waitForSelector(".site-toast");
    assert.match(await p.evaluate(() => window.testReport), /#1344[\s\S]+Đối chiếu giao dịch/);
    await p.click("#backList");
    await p.waitForSelector(cards);
    await p.selectOption("#price", "custom");
    await p.fill("#minPrice", "5.000.000.000");
    await p.fill("#maxPrice", "3000000000");
    await p.click(".primary-filters .btn-accent");
    assert.equal(await p.getAttribute("#maxPrice", "aria-invalid"), "true");
    assert.equal(await p.evaluate(() => document.activeElement.id), "maxPrice");
    for (const w of [320, 390, 768, 1280]) await fit(w);
    await p.fill("#keyword", "");
    await p.fill("#maxPrice", "");
    await p.click(".primary-filters .btn-accent");
    await p.waitForSelector(cards);
    assert.match(p.url(), /minPrice=5000000000/);
    assert(!p.url().includes("maxPrice="));
    await p.click("#pages [data-page='2']");
    await p.waitForSelector(cards);
    assert.match(p.url(), /minPrice=5000000000/);
    await p.click("[data-field=minPrice]");
    await p.waitForSelector(cards);
    assert(!p.url().includes("minPrice"));
    await p.goBack();
    await p.waitForSelector(cards);
    assert.equal(await p.inputValue("#minPrice"), "5000000000");
    await p.selectOption("#request", "3");
    assert.equal(await p.inputValue("#minPrice"), "");
    await p.goto(root);
    await p.click(".search-tabs label:last-child");
    await p.selectOption("#price", "custom");
    await fit(375);
    await p.fill("#maxPrice", "-1");
    await p.click("#searchForm button");
    await p.waitForSelector("#maxPrice[aria-invalid=true]");
    await p.fill("#maxPrice", "15.000.000");
    const loaded = p.waitForResponse(r => r.url().includes("maxPrice=15000000") && r.url().includes("api/public/realestates?"));
    await p.click("#searchForm button");
    const result = await (await loaded).json();
    assert(result.content.length && result.content.every(r => r.request === 3 && r.priceRent > 0 && r.priceRent <= 15000000));
    await p.waitForSelector(cards);
    assert.match(await p.textContent("#applied"), /15\.000\.000 đ\/tháng/);
    await p.goto(root + "listings.html?request=3&minPrice=200&maxPrice=100");
    await p.waitForSelector("#list .is-error");
    assert.equal(await p.locator(cards).count(), 0);
    // Backend đang chạy có thể chưa hỗ trợ hai bộ lọc này. Kiểm tra riêng giao diện bằng dữ liệu thử.
    await p.route("**/api/public/stats", route => route.fulfill({json:{baths:[1,2],legalCodes:[7]}}));
    const fixture = {id: 90001, type: 2, request: 3, priceRent: 9000000, acreage: 60,
      title: "Căn hộ thử nghiệm", bath: 2, legalDoc: 7, photo: "unavailable.jpg"};
    rows.set(fixture.id, fixture);
    await p.route("**/uploads/unavailable.jpg", route => route.fulfill({status:404, body:""}));
    await p.route("**/api/public/realestates/90001/similar*", route => route.fulfill({json:[]}));
    let query;
    await p.route("**/api/public/realestates?*", route => {
      query = new URL(route.request().url()).searchParams;
      return route.fulfill({json:{content:[fixture], totalElements:1, page:0, size:12, totalPages:1}});
    });
    await p.goto(root + "listings.html?request=3");
    await p.waitForSelector(cards);
    await p.click("[aria-controls=filterBox]");
    await p.selectOption("#bath", "2");
    await p.selectOption("#legalDoc", "7");
    await p.click(".filter-actions button");
    await p.waitForSelector("#applied [data-field=legalDoc]");
    await p.waitForSelector(cards);
    assert.equal(query.get("bath"), "2");
    assert.equal(query.get("legalDoc"), "7");
    assert.match(await p.textContent(cards), /2 WC/);
    await p.click(cards);
    await p.waitForSelector("#mainPhoto .photo-error");
    assert.match(await p.textContent(".facts"), /Mã 7 · Chưa có chú giải/);
    assert.match(await p.textContent(".description"), /chưa có mô tả/);
    assert.equal(await p.locator('a[href*="google.com/maps"]').count(), 0);
    assert.match(await p.textContent(".property-head .unit-price"), /150.000 đ\/m²\/tháng/);
    assert.deepEqual(errors, []);
    console.log("Quality UI OK");
  } finally { await browser.close(); }
})();
