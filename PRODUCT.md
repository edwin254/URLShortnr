# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Stack

Existing Spring Boot 4.2 REST API (Java 17 target, Maven). The interface is a Vue 3 + Vite + Pinia app. Vue and Pinia were requested; JavaScript was chosen because the language preference was left open.

## Users

Developers, small teams, and marketers who need a short, trackable link without creating an account or learning a tool.

## Product Purpose

Turn a long URL into a unique short link, redirect visitors to the original destination, and count every redirect. Success is creating and copying a working short link in under a minute, then being able to read its click count later.

## Positioning

A local-first utility: the link data stays in the project's own Spring Boot service and database, with no third-party shortener, account system, or tracking script in the path.

## Operating Context

Used at a desk during another task — pasting a link into a chat, document, or campaign. The interface is a single workbench: shorten, copy, and check. The backend runs on localhost:8080; the Vite dev server proxies `/api` and `/r` to it.

## Capabilities and Constraints

- Create a short link from an `http://` or `https://` URL (max 2,048 characters).
- Optional custom short code (3–20 letters, numbers, or hyphens) and expiration time are supported by the API.
- Look up any short code to see its destination and click count.
- Short codes are unique; redirects increment the click count atomically.
- No authentication, user accounts, or link ownership.
- Development database is in-memory H2; link data resets when the backend restarts.
- Expired links return `410 Gone`; unknown codes return `404 Not Found`.

## Evidence on Hand

No production brand assets, copy, usage data, or deployment target exist yet. The interface copy is authored for this build.

## Product Principles

1. One task per screen: shortening must never compete with statistics.
2. Show the mechanism, not a promise: the shortened result is the visual event.
3. Keep link data local and legible; no opaque third-party layer.
4. Every state is named: loading, copied, invalid URL, unknown code, expired link.
5. Favor speed and keyboard use over ornament.

## Accessibility & Inclusion

Keyboard-operable controls, visible focus, WCAG AA contrast, labeled inputs, live-region feedback for results and copy actions, and reduced-motion support.
