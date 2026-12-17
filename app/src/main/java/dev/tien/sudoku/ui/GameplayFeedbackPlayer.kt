package dev.tien.sudoku.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dev.tien.sudoku.R
import dev.tien.sudoku.ui.viewmodel.GameplayAction

internal enum class FeedbackCue { TAP, CORRECT, INCORRECT, NOTE, HINT, COMPLETE, FAIL, UNIT }

internal fun cueFor(action: GameplayAction): FeedbackCue = when (action) {
    GameplayAction.CELL_SELECTED, GameplayAction.ERASED, GameplayAction.UNDONE, GameplayAction.REDONE -> FeedbackCue.TAP
    GameplayAction.VALUE_ENTERED -> FeedbackCue.CORRECT
    GameplayAction.INCORRECT_ENTRY -> FeedbackCue.INCORRECT
    GameplayAction.NOTE_TOGGLED -> FeedbackCue.NOTE
    GameplayAction.HINT_APPLIED, GameplayAction.HINT_EXPLAINED -> FeedbackCue.HINT
    GameplayAction.UNIT_COMPLETED -> FeedbackCue.UNIT
    GameplayAction.GAME_COMPLETED -> FeedbackCue.COMPLETE
    GameplayAction.GAME_FAILED -> FeedbackCue.FAIL
}

/** Plays short original synthesized WAV cues. One instance belongs to the app composition. */
class GameplayFeedbackPlayer(context: Context) : AutoCloseable {
    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val loaded = mutableSetOf<Int>()
    private val sounds: Map<FeedbackCue, Int>

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loaded += sampleId
        }
        sounds = mapOf(
            FeedbackCue.TAP to pool.load(context, R.raw.sudoku_tap, 1),
            FeedbackCue.CORRECT to pool.load(context, R.raw.sudoku_correct, 1),
            FeedbackCue.INCORRECT to pool.load(context, R.raw.sudoku_incorrect, 1),
            FeedbackCue.NOTE to pool.load(context, R.raw.sudoku_note, 1),
            FeedbackCue.HINT to pool.load(context, R.raw.sudoku_hint, 1),
            FeedbackCue.COMPLETE to pool.load(context, R.raw.sudoku_complete, 1),
            FeedbackCue.FAIL to pool.load(context, R.raw.sudoku_fail, 1),
            FeedbackCue.UNIT to pool.load(context, R.raw.sudoku_unit_complete, 1),
        )
    }

    fun play(action: GameplayAction, isCorrectEntry: Boolean? = null) {
        val cue = if (isCorrectEntry == false && action == GameplayAction.VALUE_ENTERED) FeedbackCue.INCORRECT else cueFor(action)
        sounds[cue]?.takeIf(loaded::contains)?.let { pool.play(it, 0.72f, 0.72f, 1, 0, 1f) }
    }

    override fun close() = pool.release()

}
