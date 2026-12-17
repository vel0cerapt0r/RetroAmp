package com.retroamp

/**
 * Preserves controller commands issued before the MediaController connection is ready.
 * Commands are drained once, in arrival order, on the caller's thread.
 */
internal class PendingControllerActions<T> {
    private val actions = ArrayDeque<(T) -> Unit>()

    fun enqueue(action: T.() -> Unit) {
        actions.addLast(action)
    }

    fun drainInto(target: T) {
        while (actions.isNotEmpty()) {
            actions.removeFirst().invoke(target)
        }
    }

    fun clear() = actions.clear()

    fun size(): Int = actions.size
}
