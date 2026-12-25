package com.retroamp

enum class WinampTransportAction {
    PREVIOUS, PLAY, PAUSE, STOP, NEXT
}

object WinampTransportActions {
    val buttons = listOf(
        WinampTransportAction.PREVIOUS,
        WinampTransportAction.PLAY,
        WinampTransportAction.PAUSE,
        WinampTransportAction.STOP,
        WinampTransportAction.NEXT
    )

    fun actionAt(index: Int): WinampTransportAction? = buttons.getOrNull(index)
}
