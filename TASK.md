# InviteCraft — Task Ledger

Status labels:
- **Done (owner-tested):** reported tested by the project owner; not independently reproduced in this environment.
- **Configured:** present in the repository; runtime validation may still be required.
- **Open:** remaining work.

## V1 — current baseline
- [x] Occasion-based template browsing and preview — Done (owner-tested).
- [x] Event details and editable invitation canvas — Done (owner-tested).
- [x] PNG and JPEG export — Done (owner-tested).
- [x] Native Android share flow — Done (owner-tested).
- [x] Save, reopen, and edit local drafts — Done (owner-tested).
- [x] Event Details keyboard/window-insets adjustment — merged into main by the owner; physical-device validation remains recommended.
- [x] GitHub Actions workflow for unit tests and debug assembly — Configured in this branch; verify its first run before treating CI as green.

## Release readiness — open

### P0 — resolve before Play Store submission
- [ ] Confirm the permanent Android application ID. Current value: com.aistudio.invitecraft.vrmqtx.
- [ ] Create and securely store the production upload key; verify release signing without committing the keystore or passwords.
- [ ] Build and inspect a release AAB; verify signing, package identity, versioning, and install/update behavior.
- [ ] Complete physical-device QA across supported Android versions, including keyboard behavior, export, share targets, and draft persistence.
- [ ] Review Play policy declarations, Data safety answers, privacy policy, store listing assets, and app access requirements.

### P1 — quality and maintainability
- [ ] Add Room migration tests for MIGRATION_1_2.
- [ ] Add malformed/older draft JSON compatibility tests for DraftJsonCodec.
- [ ] Decide and document the user-facing backup/restore policy for local drafts; current manifest enables Android backup and references backup/data-extraction rules.
- [ ] Review accessibility semantics, font scaling, localization, and small-screen layouts.
- [ ] Review release minification/shrinking and validate required keep rules before enabling it.
- [ ] Review whether Google Services/Secrets plugins are still needed; current build warns when google-services.json is missing and the app module has no enabled Firebase product dependency.

### P2 — future product scope
- [ ] Blank-canvas creation.
- [ ] Custom canvas aspect ratios.
- [ ] Import user-owned images.
- [ ] Advanced layers/overlays and design controls.

## Evidence notes
- The project owner previously reported that PNG export, JPEG export, native sharing, draft saving, draft reopening, and draft editing worked in device testing.
- The project owner reported an AI Studio run with 32 tests passing and assembleDebug successful. This is owner-reported evidence, not a run independently executed by this repository automation.
- The latest observed main commit at setup time is 0b167a86bc830389dea432b3b210a29a64f1a453 (keyboard/window-insets fix).
- CI status must be checked from the actual GitHub Actions run. A workflow file existing is not proof that the workflow passed.
