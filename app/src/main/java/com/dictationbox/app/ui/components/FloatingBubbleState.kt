package com.dictationbox.app.ui.components

sealed class FloatingBubbleState {
    data object Idle : FloatingBubbleState()
    data object Recording : FloatingBubbleState()
    data object Processing : FloatingBubbleState()
    /** Short result shown on the pill itself for a few seconds (toasts can be blocked by the system). */
    data class Notice(val label: String, val isError: Boolean) : FloatingBubbleState()
}
