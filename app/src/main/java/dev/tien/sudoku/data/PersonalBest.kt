package dev.tien.sudoku.data

import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionStatus

/** Best prior completed time for the same mode and difficulty, excluding this session. */
fun previousPersonalBestMillis(session: GameSession, games: List<CompletedGame>): Long? {
    if (session.status != GameSessionStatus.COMPLETED) return null
    return games.asSequence()
        .filter { it.sessionId != session.id && it.status == "COMPLETED" }
        .filter { it.modeId == session.modeConfig.mode.name }
        .filter { it.difficulty == session.requestedDifficulty.name }
        .map { it.elapsedMillis }
        .minOrNull()
}
