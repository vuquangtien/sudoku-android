# Progression and scoring specification (M11)

This is an internal product design. It is not an instructor-issued requirement. Values are local and offline.

## Attempts and records

An attempt begins only when a generated puzzle is successfully installed in Room. A canceled or failed generation creates no attempt. A completed game is `COMPLETED`; mode-terminal outcomes are recorded as `FAILED_<reason>`; explicit replacement/discard is `ABANDONED`. All three outcomes retain a stable session ID. Abandonment is not a victory. Win rate is `COMPLETED attempts / all attempts` from the v4 attempt ledger only. Pre-v4 result history has no reliable denominator and is excluded.

## XP formula

XP is granted only for completed games, in the same Room transaction that records the result and terminal attempt. The session ID in `game_history` makes repeat completion idempotent.

| Difficulty | Base XP |
|---|---:|
| Easy | 25 |
| Medium | 40 |
| Hard | 60 |

| Mode | Additional XP |
|---|---:|
| Classic | 0 |
| Daily Challenge | +10 mode reward and +25 first-completion bonus per UTC date and difficulty |
| Time Attack | +15 |
| Zen | 0 |
| Survival | +20 |
| Training | +5 |

Replaying a Daily Challenge for the same UTC date and difficulty creates a new attempt and earns base XP, but its `daily_completion` unique key prevents a second +25 daily bonus. A Daily personal best is derived from all completed Daily rows in `game_history`, including faster replays; the idempotency row only protects the first-completion bonus. Daily streak records use distinct UTC dates; multiple difficulties on one date count as one streak day. No attempt/reward is created for canceled generation.

## Level formula

Level 1 begins at 0 XP. Level `n` begins at `50 × (n − 1) × n` total XP. Moving from level `n` to `n+1` therefore costs `100 × n` additional XP. For example, level 2 starts at 100 XP and level 3 at 300 XP. Calculations use overflow-safe integer threshold comparisons.

## Achievements

Every achievement is evaluated from `game_attempt`, `daily_completion` and `tutorial_progress`. Achievement progress is capped at the target; the first earned timestamp is retained. Existing v3 history is not backfilled into achievements.

| ID | Unlock condition / progress source | Target |
|---|---|---:|
| FIRST_VICTORY | Tracked completed attempts | 1 |
| EASY_SOLVER | Completed Easy attempts | 1 |
| MEDIUM_SOLVER | Completed Medium attempts | 1 |
| HARD_SOLVER | Completed Hard attempts | 1 |
| FLAWLESS | Completed attempts with zero mistakes | 1 |
| NO_HINTS | Completed attempts with zero hints | 1 |
| DAILY_FIRST | Distinct completed Daily Challenge dates | 1 |
| DAILY_STREAK_3 | Longest consecutive UTC Daily completion streak | 3 days |
| DAILY_STREAK_7 | Longest consecutive UTC Daily completion streak | 7 days |
| TIME_ATTACK_WIN | Completed Time Attack attempts | 1 |
| SURVIVAL_WIN | Completed Survival attempts | 1 |
| TRAINING_CHECKPOINT | Persisted guided lesson checkpoints | 1 |
| TRAINING_GRADUATE | Completed guided tutorials | 1 |
| TEN_WINS | Tracked completed attempts | 10 |
| FIFTY_WINS | Tracked completed attempts | 50 |
| FOCUSED_HOUR | Sum of active elapsed time across recorded attempts | 3,600,000 ms |
| HINT_FREE_FIVE | Completed attempts with zero hints | 5 |

Unlock notices are emitted when a new unlock is observed during the running app. An unlock that happened before a later process launch remains displayed in the gallery but is not replayed as a new notification.

## Tutorial

`guided-basics-v1` has five ordered checkpoints: rules, notes/candidates, Naked Single, Hidden Single and Naked Pair. The player selects actual cells and candidates on a validated example board. The Naked Pair objective requires identifying both pair cells, the affected cell and an eliminated digit. Checkpoint progress is monotonic and persisted; completion is not granted until the last objective is accepted. Tutorial progress awards no XP by itself; the game-mode completion reward is only granted for a completed Training game.

## Statistics limits

Completed-history aggregates may include older v3 results. Attempt counts, mode/difficulty attempt breakdowns, activity dates, tracked mistakes/hints and win rate use only v4 attempts. Missing records display as unavailable/empty. No prior win, achievement, XP or daily streak is invented. The displayed activity chart covers attempts started within the latest 35 UTC dates.

## Room schema v4

```text
active_game(sessionId PK) ── 1:* ── active_game_undo(sessionId, stepIndex PK, FK CASCADE)
game_history(sessionId PK)
game_attempt(sessionId PK, status/mode/difficulty indexes)
player_profile(profileId PK; one zero-initialized local profile)
achievement_progress(achievementId PK)
daily_completion(utcDate, difficulty PK; unique sessionId)
tutorial_progress(tutorialId PK)
```

Migration 3→4 adds reward columns to existing history, creates the progression tables and records current active games as `IN_PROGRESS`. It does not convert terminal legacy history to attempts, XP or achievements. Active boards, notes, undo/redo, mode configuration, settings and prior schemas remain intact. There is no destructive migration fallback.

## Tiếng Việt — tóm tắt bảo vệ

Một lượt chơi chỉ bắt đầu sau khi đề được tạo thành công và lưu vào Room. Hủy lúc đang sinh đề không tính lượt. Thắng được ghi là `COMPLETED`, thua theo luật mode là `FAILED_*`, còn người chơi bỏ hoặc thay đề là `ABANDONED`; bỏ dở không được tính là thắng. XP được ghi cùng transaction với kết quả, nên lặp lại event cùng session ID không cộng XP hai lần. Mỗi ngày UTC và độ khó chỉ có một bonus Daily, nhưng chơi lại vẫn là một attempt. Level 2 cần 100 XP, level 3 cần 300 XP. Achievement và win rate chỉ sử dụng dữ liệu được theo dõi từ schema v4; lịch sử cũ không đủ mẫu số nên không được tự suy đoán.
