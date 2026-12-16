# Session handoff — live state

_Last update: 2026-12-16 (cloud session)._ Read CLAUDE.md first for standing rules.

## 2026-12-16 — 1.21.9-1.21.10 line rebuilt on 1.7.2 (branch `wip/1.21.9-1.7.2`)

- Why: the published 1.21.9-1.21.10 jar was 1.3.2 (Jul 10), from before the discount fix
  (refresh after the stale-menu teardown in `ProfileController.openMerchant`). Players saw
  cure/trade discounts on the first open only.
- How: branched from `backport/1.21.11` (already 1.7.2) and reversed its 1.21.11 retarget:
  `ResourceLocation` / `.location()`, flat `npc` package, `getOffer(entity, random)`,
  `hasPermissions(2)`, `canInteractWithEntity`, argument-less `increaseMerchantCareer` in
  `VillagerLevelUpMixin` (compiles either way, crashes at mixin apply if wrong), and
  `Component.literal` assert messages in gametests.
- `fabric.mod.json` range `>=1.21.9 <1.21.11`; 1.21.11 keeps its own jar.
- New gametest `ReputationPricingGameTest.cureDiscountSurvivesLevelUpAndReopen`: cure via
  vanilla's reputation event, demand on a level-1 trade, level-up through the picker, reopen
  with/without close. Fails with the old refresh order (verified), passes with the fix.
- Gate: `:fabric:build` + `:fabric:runGametest` 64/64 on 1.21.9 and on 1.21.10 (JDK 21).
- Jar: `fabric/build/libs/tradeoptimizer-fabric-1.7.2+mc1.21.9.jar`.

### 2026-12-15 local: built + deployed, awaiting Tom's live playtest

- Local build OK (JDK 25 toolchain, release 21). Jar sha256 prefix `9cdec3586f170325`.
- `TP 1.21.9` profile: 1.3.2 jar swapped for 1.7.2+mc1.21.9.
- New `TP 1.21.10` profile (dir `tradepicker-playtest\mc1.21.10`, loader 0.19.3, Fabric API
  0.138.4+1.21.10, ModMenu 16.0.1, same cluster jar). Setup script has a 1.21.10 row now.
  Needs a Creative "New World" on first launch. TP Lab/autopilot don't cover 1.21.9-10.

### Next steps (in order)

1. TP Lab sweep on 1.21.9 + 1.21.10 (lab now supports both; see tradepicker-playtest\HANDOFF.md
   session 12): `python lab.py --sweep all 1.7.2 1.21.9,1.21.10,1.21.11`. **DONE 2026-12-15: 121/121 on all
   three, 0 fails.**
2. On pass: land on `backport/1.21.9` (its history doesn't share this base: merge with
   `-s ours` to keep it fast-forward, no force-push) — with the user's OK.
3. Release `1.7.2+mc1.21.9` (tags 1.21.9 + 1.21.10); user removes the 1.21.11 tag from 1.3.2
   on CurseForge and Modrinth.
4. Same discount-fix check for the NeoForge 26.2 and 26.1.2 jars.
5. GitHub release v1.3.1 still carries 1.21.2-1.21.6 jars that predate the fix: patch or pull.

---

_Last update: 2026-07-06 (Sonnet 5 session)._ Read CLAUDE.md first for standing rules.

## Current focus

All Fabric clusters for 1.3.1 are shipped. Remaining work: NeoForge pass (on hold,
user call, low usership), then user's own Modrinth upload.

## 2026-07-06 — ALL FABRIC BACKPORTS SHIPPED
- User confirmed playtesting complete (all clusters passed).
- Pushed backport/1.21.1, 1.21.2, 1.21.4, 1.21.5, 1.21.6 to origin (previously local-only).
- Built Fabric jars for all 5 clusters, uploaded to the existing v1.3.1 GitHub release
  alongside the already-live 26.2/26.1/1.21.9 jars — release now has all 8 Fabric jars.
- Updated release notes with the full download table (all 8 version ranges).
- User handles Modrinth upload from here.

## 2026-07-04 night — v1.3.1 RELEASED
- Playtests PASSED (1.21.9 + 26.2). Pushed master + backport/1.21.9, tagged v1.3.1,
  GitHub release live with 26.2 jar + 1.21.9-11 jar. Modrinth = user.
- Backport/1.21.6/.5/.4/.2/.1: playtest passed 2026-07-06, pushed + jars shipped (see above).

## 2026-07-04 evening update — ALL FABRIC PORTS DONE

- Sort fix (plain trades before enchanted cards) added after playtest feedback: `e2555ee`.
- 1.3.1 cherry-picked to every Fabric line: 1.21.6, 1.21.5, 1.21.4, 1.21.2, 1.21.1,
  26.1.x, master(26.2). All gametests green, all TP launcher profiles + the main
  .minecraft (26.2) updated. Full table: docs/1.3.1-issue7-porting.md "Porting log".
- Asana Backport QA task has the same status comment (write permission granted 2026-07-04).
- NeoForge pass ON HOLD (user call — low usership).
- Awaiting: user playtest of sort fix on 1.21.9 + spot-checks of other clusters, then
  push + v1.3.1 GitHub release on his go.

## State of backport/1.21.9

- Flash/close-on-reopen bug: FIXED earlier (`9a07cd0`), user-playtested OK.
- Issue #7 QOL (owned-trade mark/hide + sort by type): DONE at `f505538`,
  build green, 17/17 gametests. **Awaiting user playtest** — UI changes
  (✔ mark, dimmed owned cards, new config checkbox layout, sort order) are
  gametest-blind; only a real client shows them.
- Price question resolved: min prices + small post-trade discount = intended
  (see CLAUDE.md "Known intended behaviors"). Reported to user 2026-07-04.

## Next steps (in order)

1. Reply on GitHub issue #7 now that it's shipped (as polyvenom, plain language, no AI mention).
2. User uploads all 8 Fabric jars to Modrinth.
3. NeoForge pass, if/when user decides to revisit (currently on hold, low usership).

## Playtest deploy state

- TP 1.21.9 launcher profile (`C:\Users\tomde\projects\tradepicker-playtest\mc1.21.9\mods`)
  still had the 1.3.0 jar during the user's first 1.3.1 playtest attempt — that's why no
  sorting appeared. Background watcher swaps in 1.3.1 as soon as the game closes
  (jar is file-locked while running). Verify the swap before the next playtest report.

## Blockers / notes

- Asana connector unauthorized in this session (2026-07-06) — project board not updated.
  Same status as 2026-07-04; still needs manual auth before Claude can read/write it.
- All backport branches (1.21.1 through 1.21.9, 26.1.x) are now pushed to origin.
- Jars after build land in `fabric/build/libs/tradeoptimizer-fabric-1.3.1+mc<version>.jar`.
