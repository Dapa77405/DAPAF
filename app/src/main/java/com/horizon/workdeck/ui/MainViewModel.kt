package com.horizon.workdeck.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import com.horizon.workdeck.service.FloatingWindowService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PermissionUiState(
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _permissionState = MutableStateFlow(PermissionUiState())
    val permissionState: StateFlow<PermissionUiState> = _permissionState.asStateFlow()

    val activeWindowCount: StateFlow<Int> = FloatingWindowService.activeWindowCount
    val areWindowsHidden: StateFlow<Boolean> = FloatingWindowService.areWindowsHidden

    fun refreshPermissions(hasNotificationGranted: Boolean) {
        val context = getApplication<Application>()
        val overlayGranted = Settings.canDrawOverlays(context)
        _permissionState.value = PermissionUiState(
            hasOverlayPermission = overlayGranted,
            hasNotificationPermission = hasNotificationGranted
        )
    }
}
