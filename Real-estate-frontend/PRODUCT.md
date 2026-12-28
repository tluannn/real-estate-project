# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- **Primary: the course instructor grading the final project.** They run the app locally, click through the customer site and the admin panel during a defense/demo, and judge whether the brief's requirements are met and whether the result looks and works like a professional product.
- **Personas the product simulates (demoed, not live):** home buyers and renters in Vietnam (sample data is Hồ Chí Minh City) looking for apartments; customers who post their own listings; staff (STAFF) and administrators (ADMIN) who approve listings and process orders.

## Product Purpose

Home24h is a real-estate marketplace: browse and filter listings for sale or rent, view a listing, book a viewing / place a purchase or rent request, register and post a listing, and track one's own orders and listings. Staff manage 18 data tables, approve listings and move orders through New → Contacted → Done. Success = a smooth, convincing demo where every required flow works and the interface reads as a credible product.

## Operating Context

- Run locally: backend Spring Boot on `localhost:8080`, frontend served statically on `localhost:5500`.
- Demoed on a laptop/projector; customer pages should also hold up on a phone.
- UI language is Vietnamese. Prices in đồng with tỷ/triệu shorthand.

## Capabilities and Constraints

- **Stack is fixed by the assignment:** plain HTML + CSS + JavaScript with jQuery 3 and Bootstrap 4 on the customer site; AdminLTE 3, DataTables, Select2, Chart.js, Font Awesome 5 in the admin. All libraries are vendored in `vendor/`; no build step, no CDN.
- Backend API and data are fixed; frontend changes must not require backend changes.
- Pages: `index`, `listings` (10 filters, sort, paging), `detail` (similar listings, order form), `login` (login/register), `post` (create/edit with image upload), `account` (my orders, my listings); admin `login`, `index` (dashboard), `entity.html?r=<table>` (generic CRUD driven by `admin/js/entities.js`).
- Roles: guest, CUSTOMER, STAFF (can delete only their own property listings), ADMIN.
- Most listings have no photo; the UI must handle missing images.

## Brand Commitments

- Name and logo may be changed (user confirmed).
- Visual direction: modern, bright, trustworthy Vietnamese real-estate marketplace aligned with Batdongsan, Chợ Tốt Nhà, and Rever — rounded cards, airy light canvas, emerald brand accent, and consistent styling across both customer and admin surfaces.

## Evidence on Hand

- Sample dataset `home_24h` (1,344 listings, ~100 customers, 63 provinces, projects such as Kingdom 101, New City, Akari City). No real photos for most listings, no testimonials, no partners, no statistics beyond the data — do not fabricate any.

## Product Principles

1. Every required flow must be obvious and work on the first click during a demo.
2. Listing facts (price, area, location, type) are the content; the interface serves scanning and comparison.
3. Honest content: no invented reviews, agents, numbers or photos presented as real.
4. Admin is a working tool: dense, consistent, fast to operate.

## Accessibility & Inclusion

No formal standard required; keep WCAG AA contrast, keyboard access and visible focus as the floor.
