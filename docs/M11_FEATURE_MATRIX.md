# M11 Feature Matrix

| Feature | Implementation | Evidence status | Limitation |
|---|---|---|---|
| Local profile and levels | Room singleton profile, XP ledger, overflow-safe level thresholds, progress card | Progression JVM tests; host build pending final run | Profile is device-local and has no editable identity. |
| Mode/difficulty rewards | Deterministic XP table; reward and completion are committed transactionally | Formula tests and Room instrumentation source | Real SQLite transaction behavior not connected-run. |
| Achievements | 17 defined conditions with capped progress and retained unlock timestamp | Achievement evaluation tests; real DAO persistence scenario compiled | Unlock notification is shown only for new unlocks observed while process is running. |
| Daily Challenge | UTC date calendar, first date+difficulty bonus, current/longest streak, best time across all completed Daily replays by difficulty | Streak/reward tests and Room integration source asserts a faster replay updates the personal best without repeat bonus | Room query behavior and UTC boundary behavior not connected-run. |
| Statistics | Legacy completed-game history plus v4-only attempt denominator, win rate, mode/difficulty breakdowns, active time, mistakes/hints and 35-day UTC activity bars | Repository aggregate integration sources; UI compiles with app | SQL/Flow behavior requires connected Room test execution; old history excluded from win rate. |
| History | Difficulty and mode filters, chronological sort toggle, stable session keys | ViewModel test covers filters and order | Large-font/visual layout not device reviewed. |
| Training tutorial | Five interactive validated lessons: rules, notes, Naked Single, Hidden Single, Naked Pair; monotonic persisted checkpoints | Pure tutorial objective tests; checkpoint DAO path in source | UI/Room checkpoint interaction not runtime tested. |
| Naked Pair explanation view | Hint state carries all involved cells; board outlines pair and elimination target; tutorial marks all three cells | Code compiled and tutorial objective test | Actual visual contrast/selection appearance not device reviewed. |
| Room v3→v4 | Additive reward columns and five progression tables; active games become tracked in-progress attempts; terminal legacy results are not backfilled | Migration instrumentation test source compiled | Migration has not executed on Android runtime. |
| Idempotent rewards | Session-keyed history insert; daily composite key; one Room transaction for attempt, XP, achievement refresh and active retirement | Existing Room instrumentation test asserts duplicate and daily replay behavior | Test code compiled; device execution remains outstanding. |
| Data preservation | Existing game/history/schema retained; profile starts at zero; no synthetic historical evidence | Migration tests assert active row/history preservation and no invented XP/achievements | Full v1→v4 migration not executed on connected Android. |
| Accessibility and UI | M10 Material theme; labeled progress cards, achievement progress and UTC dates; loading/error/retry states | Host compile/lint | TalkBack, contrast, large fonts and runtime appearance unverified. |

## Core data flow

```text
successful puzzle installation → game_attempt(IN_PROGRESS)
  ├─ terminal win/failure → Room transaction → history + attempt status
  │                                      ├→ XP/profile (wins only)
  │                                      ├→ optional daily completion (first date+difficulty only)
  │                                      ├→ achievement progress
  │                                      └→ retire active snapshot
  └─ explicit discard/replacement → attempt(ABANDONED), no win/reward

Room Flow → repository → ViewModel StateFlow → Compose profile/statistics/history/tutorial
```
