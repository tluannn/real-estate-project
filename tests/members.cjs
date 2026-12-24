// Same local servers and Playwright setup as home.cjs. Customer data and writes stay in the browser.
const { chromium } = require("playwright");
const assert = require("node:assert/strict");

(async () => {
  const browser = await chromium.launch({ channel: "msedge", args: ["--disable-gpu"] });
  try {
    const p = await browser.newPage({ serviceWorkers: "block" });
    p.setDefaultTimeout(6000);
    const errors = [];
    p.on("pageerror", e => errors.push(e.message));
    const url = "http://localhost:5500/";
    const listing = {id: 860, request: 0, type: 2, title: "Căn hộ Sài Gòn Avenue", price: 3000000000,
      status: 1, provinceId: 1, districtId: 11, projectId: 0, address: "Địa chỉ mẫu", acreage: 67};
    let edit;
    await p.route("**/api/**", async route => {
      const req = route.request(), path = new URL(req.url()).pathname;
      if (req.method() === "GET" && path.startsWith("/api/public/")) return route.continue();
      if (path === "/api/auth/customer/login") return route.fulfill({json:{ user: {id: 99, name: "Khách thử nghiệm"} }});
      if (path === "/api/account/listings") return route.fulfill({json: [listing]});
      if (path === "/api/account/orders") return route.fulfill({json: [{id: 1, orderType: 0, status: 0, realestateId: 860}]});
      if (path === "/api/account/listings/860" && req.method() === "PUT") {
        edit = req.postDataJSON();
        return route.fulfill({json: {}});
      }
      return route.abort();
    });
    await p.goto(url + "account.html");
    await p.click('[href="#registerTab"]');
    await p.waitForSelector("#newPassword");
    await p.click('[href="#loginTab"]');
    await p.fill("#username", "test@example.com");
    await p.fill("#password", "example");
    await p.click("#loginForm button");
    await p.waitForSelector("[data-cancel]");
    await p.waitForSelector("[data-hide]");
    await p.setViewportSize({width: 390, height: 844});
    assert.equal(await p.evaluate(() => document.body.scrollWidth), 390);
    await p.click('#listings a[href^="post.html"]');
    await p.waitForFunction(() => document.querySelector("#amount").value === "3000000000");
    assert.equal(await p.inputValue("#projectId"), "0");
    await p.selectOption("#request", "3");
    await p.fill("#amount", "12000000");
    await p.click(".post-actions button");
    await p.waitForSelector("[data-hide]");
    assert.equal(edit.priceRent, 12000000);
    assert.equal(edit.price, null);
    assert.equal(edit.districtId, 11);
    assert.deepEqual(errors, []);
    console.log("Customer UI OK");
  } finally {
    await browser.close();
  }
})();
