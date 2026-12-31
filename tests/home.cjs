// Run with Playwright, the frontend on :5500 and the API on :8080.
const { chromium } = require("playwright");
const assert = require("node:assert/strict");

(async () => {
  const browser = await chromium.launch({ channel: "msedge", args: ["--disable-gpu"] });
  try {
    const p = await browser.newPage();
    const errors = [];
    p.on("pageerror", e => errors.push(e.message));
    p.setDefaultTimeout(6000);
    const { root: home, readOnlyDetails } = require("./local.cjs");
    await readOnlyDetails(p);
    const stats = await (await p.request.get("http://localhost:8080/api/public/stats")).json();
    await p.goto(home);
    await p.waitForSelector("#projectPhotos a");
    for (const [name, request] of [["sale", 0], ["rent", 3]]) {
      await p.waitForSelector("#" + name + "List .listing");
      assert.equal(await p.textContent("#" + name + "Count"), String(stats.byRequest[request]));
      assert.equal(await p.locator("#" + name + "List .listing").count(), Math.min(6, stats.byRequest[request]));
    }
    assert.equal(await p.locator("#projectPhotos a").count(), stats.projects.length);
    assert.equal(await p.locator("#projectList").count(), 0);
    await p.fill("#keyword", stats.projects[0].name);
    await p.waitForSelector("#suggestions [role=option]");
    await p.keyboard.press("ArrowDown");
    assert.equal(await p.getAttribute("#keyword", "aria-activedescendant"), "suggest-0");
    await p.keyboard.press("Enter");
    assert.equal(await p.inputValue("#keyword"), stats.projects[0].name);
    assert.equal(await p.isVisible("#suggestions"), false);
    await p.fill("#keyword", "");
    const photos = await p.locator("#projectPhotos img").evaluateAll(images => images.map(img => img.src));
    assert.equal(new Set(photos).size, stats.projects.length);
    for (const width of [320, 390, 768, 992, 1024, 1440]) {
      await p.setViewportSize({width, height: 900});
      assert.equal(await p.evaluate(() => document.body.scrollWidth), width);
      await p.click('.slides button:nth-child(2)');
      assert.equal(await p.getAttribute('.slides button:nth-child(2)', 'aria-current'), 'true');
    }
    for (const [dx, expected] of [[-5, 2], [-80, 3], [-80, 1], [80, 3]]) {
      await p.waitForFunction(() => document.querySelector(".hero").getAnimations({subtree: true}).length === 0);
      await p.mouse.move(600, 210);
      await p.mouse.down();
      await p.mouse.move(600 + dx, 210, {steps: 5});
      const photo = await p.locator(".hero img.is-current").boundingBox();
      assert.equal(Math.round(photo.x), dx);
      await p.mouse.up();
      assert.equal(await p.locator('.slides [aria-current="true"]').count(), 1);
      assert.equal(await p.getAttribute('.slides button:nth-child(' + expected + ')', 'aria-current'), 'true');
    }
    await p.click("#saleList .heart");
    await p.reload();
    await p.click("#saved");
    await p.click("#savedList .heart");
    await p.waitForSelector("#savedList .floor-note");
    await p.keyboard.press("Escape");
    await p.click("#saleList .listing");
    await p.waitForSelector("#detail h1");
    await p.goto(home);
    await p.waitForSelector("#projectDots button");
    assert.equal(await p.locator("#projectDots button").count(), Math.ceil(stats.projects.length / 3));
    await p.click("#projectDots button:last-child");
    assert.equal(await p.locator("#projectPhotos a:not([inert])").last().getAttribute("href"),
      "listings.html?projectId=" + stats.projects.at(-1).id);
    await p.click("#projectDots button:first-child");
    await p.click("#projectPhotos a");
    await p.waitForSelector("#list .listing");
    assert.equal(await p.inputValue("#projectId"), String(stats.projects[0].id));
    await p.goto(home);
    await p.click(".search-tabs label:last-child");
    await p.selectOption("#type", "2");
    await p.selectOption("#projectId", String(stats.projects[0].id));
    await p.selectOption("#price", "10000000-15000000");
    await p.fill("#keyword", stats.projects[0].name);
    const result = p.waitForResponse(r => r.url().includes("/public/realestates?"));
    await p.click("#searchForm button");
    const response = await result;
    assert(response.ok());
    const filters = new URL(response.url()).searchParams;
    for (const [k,v] of Object.entries({request:"3", type:"2", keyword:stats.projects[0].name,
      projectId:String(stats.projects[0].id), minPrice:"10000000", maxPrice:"15000000"})) {
      assert.equal(filters.get(k), v);
    }
    await p.goto(home);
    await p.click('#nav a[href="login.html"]');
    await p.waitForSelector("#loginForm");
    await p.goto(home);
    await p.click('#nav a[href="post.html"]');
    await p.waitForSelector("#loginNotice");
    assert.equal(new URL(p.url()).searchParams.get("next"), "post.html");
    assert.deepEqual(errors, []);
    console.log("Home24h OK");
  } finally {
    await browser.close();
  }
})();
