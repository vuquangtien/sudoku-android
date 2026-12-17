# M06 Defect Register

Severity: P0 = release blocker / data corruption; P1 = major correctness or reliability defect; P2 = moderate risk or user impact; P3 = minor issue. Runtime verification gaps are recorded as risks, not misrepresented as reproduced defects.

| ID | Severity | Finding | Evidence | Resolution/status |
|---|---|---|---|---|
| M06-001 | P1 | When the persistence queue was full, a critical Install/Complete operation stored outside the queue could be retried before older queued operations. An older Install could then replace the newly installed active game. | `boundedQueueReportsPressureAndRetryPersistsCurrentReplacement` initially failed: expected newest `session-18`, last installed was `session-17`; operation order showed the newer install ran before queued older installs. | **Resolved in this M06 change.** Queue worker drains earlier queued entries FIFO before a queue-pressure critical operation; added bounded-count tracking and regression assertions. App JVM suite now passes. Real Room/device ordering remains to be verified by instrumentation. |
| M06-002 | P1 | A failed completion write was initially treated like transient queue pressure by the new worker and could be retried automatically before the user acknowledged the visible save error. | `resultNavigationWaitsForIdempotentCompletionPersistence` failed after queue-worker change because result navigation happened before explicit retry. | **Resolved.** Failed critical database writes are marked `requiresUserRetry`; completion effect remains gated on repository acknowledgement. App JVM suite now passes. |
| M06-003 | P2 | No Android device was attached in this environment. Runtime correctness, real Room/DataStore behavior, TalkBack, visual usability and connected instrumentation cannot be verified. | `adb devices -l` returned only “List of devices attached”; no entries. Connected task not run. | **Open verification risk.** Requires an owner-authorized physical phone or a separate capable Android test host. See `QA_CHECKLIST.md`. |
| M06-004 | P2 | Storage I/O latency is not bounded. A queue capacity limits memory/queued work, but does not bound how long a write can take or guarantee a maximum time-based data-loss window. | Queue is bounded to 32 pending operations and writer uses Room repository I/O; no end-to-end device latency measurement exists. | **Documented limitation.** Keep visible saving/error state and retry behavior; verify under device load. No absolute data-loss bound is claimed. |
| M06-005 | P3 | M02 and M03 APKs had identical reported byte sizes despite different checksums and source scope. | Historical M05 notes; exact old APK artifacts were not included for a binary comparison during this M06 recovery. | **Unresolved historical observation, not evidence of a defect.** Current candidate is freshly assembled and its DEX contains `GameViewModel`, `RoomGameRepository`, `HistoryScreen` and `StatisticsScreen`. |
| M06-006 | P3 | Completed-session navigation deduplication retained every session ID for the lifetime of the GameViewModel. | Code review found a process-lifetime set that grew with completed games. | **Resolved.** Replaced with one current session ID; app JVM suite passes. |

No unresolved P0 or code-level P1 was identified by the M06 host-side checks. Open P2 runtime and persistence verification risks prevent release readiness.

## M11–M12 final integration review

| ID | Severity | Finding | Evidence | Resolution/status |
|---|---|---|---|---|
| M12-001 | P2 | Android runtime and connected instrumentation are not verified in the restricted worker. | `adb devices -l` could not start ADB because its local smartsocket listener returned `Operation not permitted`; no device/emulator runtime session occurred. | **Open acceptance blocker.** Run `scripts/m12_device_acceptance.sh` outside the sandbox on an authorized dedicated device and update this register with evidence. |
| M12-002 | P2 | Room v1→v4 migration behavior, transactional XP/reward behavior and DataStore disk persistence have only instrumentation source/build evidence. | 13 instrumentation methods compile; no connected execution result exists. | **Open acceptance blocker.** Execute migration and persistence scenarios on Android; compilation is not runtime proof. |
| M12-003 | P2 | Rendered visual quality, Naked Pair highlighting, TalkBack, large fonts, animations, audio/haptics, offline behavior and crash/ANR behavior remain unobserved. | Host build/lint succeeds; no genuine device screenshot or Logcat session was captured. | **Open acceptance blocker.** Complete the manual M12 device runbook and attach genuine screenshots/logs. |

### Naked Pair visualization review

Source behavior is now implemented: hint state carries `LogicalHint.involvedCells`, and the board outlines each involved cell, including the pair and elimination target. The Training Naked Pair lesson also highlights all relevant cells. This resolves the prior source-level omission and compiles into the candidate. Actual screen contrast, whether all outlines are visually apparent, and TalkBack announcement quality remain unverified; keep those under M12-003 until device review.

No new P0/P1 defect was found in the final M11 host regression. This does not establish absence of runtime defects. Do not mark the project release-ready until M12-001 through M12-003 are closed with actual evidence.
