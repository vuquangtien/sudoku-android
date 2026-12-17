package dev.tien.sudoku.engine.solver

/** Small JVM-only cancellation hook; Android callers can bridge a coroutine's isActive state. */
fun interface CancellationSignal {
    fun isCancelled(): Boolean

    companion object {
        val NEVER: CancellationSignal = CancellationSignal { false }

        val THREAD_INTERRUPTED: CancellationSignal = CancellationSignal {
            Thread.currentThread().isInterrupted
        }
    }
}
