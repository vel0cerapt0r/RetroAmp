package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PendingControllerActionsTest {
    @Test
    fun keepsEveryActionInArrivalOrderUntilControllerConnects() {
        val pending = PendingControllerActions<StringBuilder>()
        pending.enqueue { it.append("volume;") }
        pending.enqueue { it.append("balance;") }
        pending.enqueue { it.append("shuffle;") }

        val controller = StringBuilder()
        pending.drainInto(controller)

        assertEquals("volume;balance;shuffle;", controller.toString())
        assertEquals(0, pending.size())
    }

    @Test
    fun actionsAddedAfterDrainRemainAvailableForNextConnection() {
        val pending = PendingControllerActions<StringBuilder>()
        val first = StringBuilder()
        pending.enqueue { it.append("first;") }
        pending.drainInto(first)
        pending.enqueue { it.append("second;") }

        val second = StringBuilder()
        pending.drainInto(second)

        assertEquals("first;", first.toString())
        assertEquals("second;", second.toString())
    }
}
