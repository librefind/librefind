package com.jksalcedo.librefind.ui.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks whether the app was opened from a Supabase password-recovery deep link.
 *
 * [MainActivity] sets this before the recovery session is imported. The UI observes
 * it to open the "set a new password" screen, and clears it once the user finishes
 * or abandons the flow.
 */
class PasswordRecoveryManager {
    private val _isRecovering = MutableStateFlow(false)
    val isRecovering: StateFlow<Boolean> = _isRecovering.asStateFlow()

    fun start() {
        _isRecovering.value = true
    }

    fun clear() {
        _isRecovering.value = false
    }
}
