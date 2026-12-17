# Sudoku — Delivery Checklist (Draft)

This is an internal preparation checklist, not a lecturer-issued rubric. M06 remains `M06_PARTIAL_ACCEPTED`; runtime acceptance is still pending.

## Current candidate and recovery

- [x] Dedicated Git root verified: `/home/tien/sudoku-android`.
- [x] Current HEAD recorded: `51af70cb6b35aa86c5c2dbc1f171c906384c2f1a`.
- [x] Uncommitted M04–M06 changes preserved; no commit or push made.
- [x] M06 APK hash rechecked: `f6f240d43bdd539f4097482619c69c7e899f0a44c7442f3017c3e5b0222f434d`.
- [x] M06 source/config checksum inventory verified: `reports/m06/source-checksums.sha256`.
- [x] Canonical M02 generation and M03 holdout artifacts remain intact.
- [ ] Owner reviews `git status`, staged diff and the recovery plan below.
- [ ] After owner authorization, create one local checkpoint commit for the reviewed M04–M06 state.
- [ ] Create and verify a local Git bundle backup after commit.
- [ ] No GitHub/remote publication unless separately approved.

### Proposed local checkpoint/backup procedure — owner action only

These commands are prepared but have **not** been run. Review the full staged diff before committing.

```bash
cd /home/tien/sudoku-android
git rev-parse --show-toplevel
git status --short
git diff --check
git add -A
git diff --cached --check
git diff --cached --stat
git diff --cached
# After review and explicit authorization only:
git commit -m "Complete Sudoku persistence and M06 QA hardening"
git bundle create ../sudoku-android-local.bundle --all
git bundle verify ../sudoku-android-local.bundle
```

`git add -A` here is scoped to the isolated Sudoku repository; `local.properties`, build outputs and Gradle caches are ignored. Do not run these commands from `/home/tien`. For an extra pre-commit working-copy backup, the owner can archive the isolated project while excluding `.git`, `.gradle`, generated `build` directories and `local.properties`; keep that archive outside the repository and verify its listing before relying on it. A Git bundle includes committed history only, so create it after the reviewed commit.

## Device gate before final delivery

- [ ] Owner supplies an authorized physical Android device or separate capable Android test host.
- [ ] Use a dedicated test profile/device when possible; never clear personal application data without explicit approval.
- [ ] Follow `docs/QA_CHECKLIST.md` from start to finish and record device model, OS/API, resolution, density and font scale.
- [ ] Run connected Compose, Room and DataStore tests; record test report and exit code.
- [ ] Manually verify installation, navigation, gameplay, pause/background, process death, restore, completion, history, statistics, settings and offline behavior.
- [ ] Collect genuine screenshots and Logcat. Record filenames and device conditions; do not use Compose previews as evidence.
- [ ] Test TalkBack, large text, portrait, landscape and a narrow display.
- [ ] Inspect fatal exceptions, ANRs, database errors and responsiveness during rapid input/saves.
- [ ] Resolve P0/P1 defects and rerun only affected checks plus final regression.
- [ ] Rebuild the final APK after any source fix; record its path, size, application ID, version, signature and SHA-256. Replace the current candidate hash in delivery materials.

## Academic handoff

- [ ] Owner understands and can explain the implementation using `docs/SOURCE_CODE_GUIDE_VI.md`.
- [ ] Rehearse `docs/DEMO_SCRIPT_VI.md` and backup path using the verified device build.
- [ ] Adapt `docs/REPORT_OUTLINE_VI.md` to any actual instructor template after it is supplied; do not assume formatting rules.
- [ ] Report actual test results only. Keep host JVM tests, compiled instrumentation, executed device tests and manual observations in separate categories.
- [ ] Clearly state limitations: difficulty labels use a solver proxy; no online service; process-death, Room/DataStore and accessibility claims require actual device evidence.
- [ ] Keep the release statement blocked until M06 runtime evidence is accepted.

## Final handoff gate

- [ ] M06 runtime evidence accepted; no unresolved P0/P1 defects.
- [ ] Final source, tests, reports, evidence and tested APK are covered by the approved local checkpoint and backup.
- [ ] Demonstration and report cite the same APK checksum and test evidence.
- [ ] M07 is complete without representing internal scope as lecturer approval.
