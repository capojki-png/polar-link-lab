# Safari Bank Link Handoff Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redirect one exact BystroBank SBP navigation in Safari to POLAR's read-only Telegram Mini App review.

**Architecture:** A static MV3 Declarative Net Request rule rewrites the top-level URL before the bank page loads. The extension needs no script or state. POLAR's existing `bankqr_` start parameter and `bankreview` handle the payment handoff.

**Tech Stack:** Safari web extension manifest v3, JSON DNR rule, Node test runner.

**Spec:** `docs/2026-12-03-safari-handoff.md`

## Global Constraints

- Exact host `www.bystrobank.ru`, HTTPS, `/sbp/c2b//BD[A-Z0-9]{30}` and no path or query suffix; network rules do not see URL fragments.
- Only top-level navigation; no inspection or logging of banking traffic.
- Destination is `https://t.me/PolarWallet_bot?startapp=bankqr_<ID>`.
- No payment is started by the extension or wallet entry route.

## Review Focus

- A query or trailing slash on the bank URL must not be silently discarded.
- A lookalike host, port, userinfo, or lowercase ID must not redirect.
- Subresources and subframes must not redirect.
- The destination permission must be explicit for Safari.
- The extension must not request broad browser or storage access.

---

### Task 1: Narrow redirect rule

**Files:** Create `safari/extension/manifest.json`, `safari/extension/rules.json`, `safari/tests/redirect.test.mjs`, `safari/README.md`.

**Interfaces:** The rule maps one captured BD identifier to the existing Telegram `startapp=bankqr_` route.

- [x] Write tests for exact match, near misses, main frame only, manifest permissions, and substitution.
- [x] Run `node --test safari/tests/redirect.test.mjs`; confirm failure before implementation.
- [x] Add the MV3 manifest and one static DNR rule.
- [x] Run the same tests and optional macOS WebKit compilation; confirm they pass.
- [x] Document Xcode packaging and the physical iPhone test, without claiming installation.
- [ ] Commit the result.
