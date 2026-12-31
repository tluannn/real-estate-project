"use strict";
const test = require("node:test");
const assert = require("node:assert/strict");
const q = require("../Real-estate-frontend/js/quality.js");
const priceBounds = require("../Real-estate-frontend/js/price-filter.js");

const example = Object.freeze({
  id: 1344, type: 2, projectId: 3069, title: "Cho thuê căn 2PN full nội thất giá ưu đãi 15 triệu",
  request: 0, price: 4000000000, priceRent: 0, bedroom: 3, furnitureType: 0, acreage: 0, wallArea: 90,
  address: "336/20 Nguyễn Văn Luông, Phường 12, Quận 6, TP.HCM",
  street: "Đường Nguyễn Văn Luông", ward: "Phường 12", district: "Quận 6", province: "Hồ Chí Minh"
});

test("Không lặp đường và địa giới, vẫn giữ số nhà và các địa danh khác nhau", () => {
  assert.equal(q.address(example), example.address);
  assert.equal(q.address(example, true), example.address);
  assert.equal(q.address({address:"Q.6, P.12, Q.6", district:"Quận 6",ward:"Phường 12"}), "Q.6, P.12");
  assert.equal(q.address({address:"Quận 10", district:"Quận 1"}), "Quận 10, Quận 1");
  assert.equal(q.address({}), "");
});

test("Tọa độ phải đủ cặp và hợp lệ, có thể tìm gần đúng hoặc thiếu vị trí", () => {
  assert.equal(q.map({lat: 10, lng: null}), null);
  assert.equal(q.map({lat: 0, lng: 0}), null);
  assert.equal(q.map({lat: 90.1, lng: 105, address: "A"}).query, "A");
  assert.equal(q.map({lat: 10, lng: 181, ...example}).coordinates, false);
  assert.deepEqual(q.map({lat: 10.2, lng: 105.1}), {query: "10.2,105.1", coordinates: true});
});

test("Bốn mâu thuẫn, không suy ra giá/m² từ diện tích tim tường", () => {
  assert.equal(q.conflicts(example).length, 4);
  assert.equal(q.unitPrice(example), "");
  assert.equal(q.unitPrice({...example, acreage: 80}), "");
  assert.equal(q.unitPrice({request: 0, price: 2e9, wallArea: 50}), "");
  assert.equal(q.conflicts({title: "Căn hộ ban công 2PN 8,5tr", request: 3, priceRent: 8500000, bedroom: 2}).length, 0);
  assert.equal(q.conflicts({title: "Bán nhà", request: 3}).length, 1);
  assert.equal(q.conflicts({title: "Cho thuê căn hộ có ban công", request: 0}).length, 1);
});

test("Giá theo m² chọn đúng trường và tháng thuê", () => {
  const r = {price: 3e9, priceRent: 12e6, acreage: 60};
  assert.equal(q.unitPrice({...r,request: 0}), "≈ 50 triệu/m²");
  assert.equal(q.unitPrice({...r,request: 3}), "≈ 200.000 đ/m²/tháng");
  assert.equal(q.unitPrice({...r,request: 4, priceRent: 0}), "");
});

test("Nghi trùng cần cùng tiêu đề, địa chỉ, dự án và loại", () => {
  assert.deepEqual(q.duplicateGroups([example, {...example, id: 1343, bedroom: 0},
    {...example, id: 1, projectId: 1}, {...example, id: 2, address: null}, {id: 4}, {id: 5}]), [[1344,1343]]);
});

test("Mốc 180 ngày không được áp dụng khi thiếu ngày", () => {
  const now = Date.parse("2026-01-01");
  assert.equal(q.old({}, now), false);
  assert.equal(q.old({dateCreate: new Date(now - 180 * 86400000).toISOString()}, now), true);
  assert.equal(q.old({dateCreate: new Date(now - 179 * 86400000).toISOString()}, now), false);
});

test("Giá nguyên, cận tùy chọn và khoảng bằng nhau", () => {
  assert.deepEqual(priceBounds({}), {});
  assert.deepEqual(priceBounds({minPrice:"0"}), {minPrice:0});
  assert.deepEqual(priceBounds({maxPrice:"12.000.000"}, true), {maxPrice:12000000});
  assert.deepEqual(priceBounds({minPrice:"5",maxPrice:"5"}), {minPrice:5,maxPrice:5});
});

test("Giá âm, quá lớn, không nguyên, sai phân nhóm, đảo cận đều bị chặn", () => {
  for (const value of ["-1", "NaN", "1e9", "1.5", "0,3", "3 tỷ", "12.34.000", "9007199254740992"]) {
    assert.equal(priceBounds({minPrice:value}, true).field, "minPrice");
  }
  assert.equal(priceBounds({maxPrice:"1.000"}).field, "maxPrice");
  assert.equal(priceBounds({minPrice:"12", maxPrice:"10"}).field, "maxPrice");
});
