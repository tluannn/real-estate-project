// Same local servers and Playwright setup as home.cjs. Order writes are intercepted.
const { chromium } = require("playwright");
const assert = require("node:assert/strict");

(async () => {
  const browser = await chromium.launch({ channel: "msedge", args: ["--disable-gpu"] });
  try {
    const p = await browser.newPage({ serviceWorkers: "block" });
    const errors = [], orders = [];
    p.on("pageerror", e => errors.push(e.message));
    p.setDefaultTimeout(6000);
    await p.route("**/api/public/orders**", route => {
      orders.push(route.request().postDataJSON());
      return route.fulfill({ json: { id: 12345 } });
    });
    const { root, readOnlyDetails } = require("./local.cjs");
    await readOnlyDetails(p);
    await p.goto(root + "listings.html?request=0&type=2");
    const results = "#list[aria-busy=false] .listing";
    await p.waitForSelector(results);
    assert.equal(await p.locator(results).count(), 12);
    assert.equal(await p.locator("#filters [name]:not(#bath, #legalDoc)").count(), 12);
    assert.equal(await p.locator("#sort option").count(), 5);
    await p.selectOption("#sort", "price_desc");
    await p.waitForSelector(results);
    await p.click("#pages [data-page='2']");
    await p.waitForSelector(results);
    const filtered = p.url();
    assert(filtered.includes("page=2") && filtered.includes("sort=price_desc"));
    await p.click("#list .heart");
    await p.click(results);
    await p.waitForSelector("#orderForm");
    assert.equal(await p.getAttribute(".photo-wrap .heart", "aria-pressed"), "true");
    await p.click(".photo-wrap .heart");
    const gallery = p.locator(".thumbs img");
    const sources = await gallery.evaluateAll(images => images.map(img => img.src));
    assert.equal(new Set(sources).size, 3);
    assert.equal(await p.locator("#mainPhoto img").getAttribute("src"), new URL(sources[0]).pathname.slice(new URL(root).pathname.length));
    await p.click(".thumbs button:nth-child(2)");
    assert.equal(await p.locator("#mainPhoto img").evaluate(img => img.src), sources[1]);
    await p.click("#mainPhoto");
    await p.waitForSelector("#viewer[open] img");
    await p.keyboard.press("ArrowRight");
    assert.equal(await p.locator("#fullPhoto img").evaluate(img => img.src), sources[2]);
    await p.click("#photoZoom");
    assert(await p.locator("#fullPhoto").evaluate(el => el.scrollLeft > 0));
    await p.keyboard.press("ArrowLeft");
    assert.equal(await p.locator("#fullPhoto img").evaluate(img => img.src), sources[1]);
    assert.equal(await p.isVisible("#fullPhoto.zoomed"), false);
    await p.keyboard.press("Escape");
    await p.waitForSelector("#similar .listing");
    await p.setViewportSize({ width: 1280, height: 800 });
    await p.evaluate(() => document.fonts.ready);
    for (const offset of [50, 220]) {
      const top = await p.evaluate(offset => {
        scrollBy(0, document.querySelector("#orderBox").getBoundingClientRect().top + offset);
        return document.querySelector("#orderForm").getBoundingClientRect().top;
      }, offset);
      assert.equal(top, 96);
    }
    await p.setViewportSize({ width: 390, height: 844 });
    await p.click("#goOrder");
    await p.click("#orderForm button");
    await p.waitForSelector("#visitDate.is-invalid");
    assert.equal(orders.length, 0);
    await p.selectOption("#orderType", "1");
    assert(!await p.isVisible("#visitDate"));
    await p.fill("#fullName", "Kiểm thử");
    await p.fill("#phone", "0900000000");
    await p.click("#orderForm button");
    await p.waitForSelector('#orderForm[role="status"]');
    assert.equal(orders[0].orderType, 1);
    assert.equal(orders[0].visitDate, null);
    await p.click("#backList");
    await p.waitForSelector(results);
    assert.equal(p.url(), filtered);
    assert.equal(await p.getAttribute("#list .heart", "aria-pressed"), "false");
    await p.click("#applied [data-field=type]");
    await p.waitForSelector(results);
    assert(!p.url().includes("type=") && !p.url().includes("page="));
    await p.click("[aria-controls=filterBox]");
    await p.selectOption("#provinceId", "1");
    await p.selectOption("#districtId", "11");
    await p.click(".filter-actions button");
    await p.waitForSelector("#applied [data-field=districtId]");
    await p.click("#applied [data-field=provinceId]");
    assert(!p.url().includes("districtId"));
    await p.fill("#keyword", "no-match-987654321");
    await p.click(".primary-filters .btn-accent");
    await p.waitForSelector("#list .floor-note");
    await p.goto(root + "listings.html?request=3&sort=price_desc");
    await p.click(results);
    await p.selectOption("#orderType", "2");
    assert(!await p.isVisible("#visitDate"));
    await p.selectOption("#orderType", "0");
    await p.fill("#visitDate", await p.getAttribute("#visitDate", "min"));
    await p.fill("#fullName", "Kiểm thử");
    await p.fill("#phone", "0900000000");
    await p.click("#orderForm button");
    await p.waitForSelector('#orderForm[role="status"]');
    assert(orders[1].visitDate && orders[1].orderType === 0);
    assert.deepEqual(errors, []);
    console.log("Browse OK");
  } finally {
    await browser.close();
  }
})();
