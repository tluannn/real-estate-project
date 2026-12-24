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
    const home = "http://localhost:5500/";
    const stats = await (await p.request.get("http://localhost:8080/api/public/stats")).json();
    await p.goto(home);
    await p.waitForSelector("#projectPhotos a");
    for (const [name, request] of [["sale", 0], ["rent", 3]]) {
      await p.waitForSelector("#" + name + "List .listing");
      assert.equal(await p.textContent("#" + name + "Count"), String(stats.byRequest[request]));
      assert.equal(await p.locator("#" + name + "List .listing").count(), Math.min(6, stats.byRequest[request]));
    }
    assert.equal(await p.locator("#projects a").count(), stats.projects.length);
    for (const width of [320, 390, 768, 992, 1024, 1440]) {
      await p.setViewportSize({width, height: 900});
      assert.equal(await p.evaluate(() => document.body.scrollWidth), width);
      await p.click('[data-step="1"]');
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
