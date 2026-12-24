---
name: Home24h
description: A bright, modern, trustworthy Vietnamese real-estate marketplace and admin suite.
colors:
  brand: "#0f766e"
  brand-deep: "#115e59"
  brand-soft: "#f0fdfa"
  brand-border: "#99f6e4"
  price: "#c2410c"
  bg: "#f8fafc"
  surface: "#ffffff"
  surface-alt: "#f1f5f9"
  border: "#e2e8f0"
  border-strong: "#cbd5e1"
  ink: "#0f172a"
  muted: "#475569"
  danger: "#be123c"
typography:
  display:
    fontFamily: "Be Vietnam Pro, system-ui, sans-serif"
    fontSize: "clamp(2rem, 3.8vw, 2.65rem)"
    fontWeight: 700
    lineHeight: 1.15
  body:
    fontFamily: "Be Vietnam Pro, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.55
rounded:
  sm: "8px"
  md: "12px"
  lg: "16px"
  pill: "999px"
---

# Design System: Home24h

## Overview

Home24h is styled as a bright, trustworthy Vietnamese real-estate marketplace (comparable in clarity and polish to Batdongsan, Chợ Tốt Nhà, and Rever) shared consistently across the customer storefront (`css/site.css`) and AdminLTE operations console (`admin/css/admin.css`).

## Key Characteristics
- **Palette:** Airy slate-50 ground (`#f8fafc`), pure white cards (`#ffffff`), Emerald Teal primary (`#0f766e` / `#115e59`), warm burnt-orange price callouts (`#c2410c`), deep slate ink (`#0f172a`), accessible slate-600 muted text (`#475569`).
- **Shapes & Depth:** Soft rounded corners (`8px` controls, `12px` cards/sheets, `16px` auth/search panels, `999px` status pills) with subtle layered elevation shadows.
- **Navigation:** Sticky translucent white header on the customer site; sleek dark-slate sidebar (`#0f172a`) with emerald active pills in AdminLTE.
- **Hero & Listings:** Full-bleed architectural hero banner with dark-slate-to-emerald scrim and elevated white search card; airy 1/2/3-column card grid (`1.5rem` gap) with 16:10 property photography and `"Ảnh minh hoạ"` badges for listings without uploaded photos.
- **Typography:** Self-hosted `Be Vietnam Pro` (400–700) with tabular numerals for prices, areas, counts, and tables.
