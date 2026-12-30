package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampTransportActionsTest {
    @Test
    fun mapsFiveWinampButtonsToDistinctTransportActions() {
        assertEquals(
            listOf(
                WinampTransportAction.PREVIOUS,
                WinampTransportAction.PLAY,
                WinampTransportAction.PAUSE,
                WinampTransportAction.STOP,
                WinampTransportAction.NEXT
            ),
            WinampTransportActions.buttons
        )
    }

    @Test
    fun playAndPauseAreNeverMappedToTheSameAction() {
        assertEquals(WinampTransportAction.PLAY, WinampTransportActions.actionAt(1))
        assertEquals(WinampTransportAction.PAUSE, WinampTransportActions.actionAt(2))
    }
}
