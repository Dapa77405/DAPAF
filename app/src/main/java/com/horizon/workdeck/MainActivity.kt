package com.horizon.workdeck

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.horizon.workdeck.databinding.ActivityMainBinding
import com.horizon.workdeck.service.FloatingWindowService
import com.horizon.workdeck.service.WindowType
import com.horizon.workdeck.ui.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            checkAndRefreshPermissions()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPermissionActions()
        setupToolLaunchers()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        checkAndRefreshPermissions()
    }

    private fun checkAndRefreshPermissions() {
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        viewModel.refreshPermissions(hasNotif)
    }

    private fun setupPermissionActions() {
        binding.btnGrantOverlay.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        binding.btnGrantNotification.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupToolLaunchers() {
        binding.cardLaunchBrowser.setOnClickListener {
            openFloatingTool(WindowType.BROWSER)
        }

        binding.cardLaunchNotes.setOnClickListener {
            openFloatingTool(WindowType.NOTES)
        }

        binding.cardLaunchCalculator.setOnClickListener {
            openFloatingTool(WindowType.CALCULATOR)
        }

        binding.cardLaunchBubble.setOnClickListener {
            openFloatingTool(WindowType.APP_BUBBLE)
        }

        binding.btnToggleAllVisibility.setOnClickListener {
            if (viewModel.activeWindowCount.value > 0) {
                FloatingWindowService.sendCommand(
                    this,
                    FloatingWindowService.ACTION_TOGGLE_VISIBILITY
                )
            }
        }

        binding.btnCloseAllWindows.setOnClickListener {
            if (viewModel.activeWindowCount.value > 0) {
                FloatingWindowService.sendCommand(
                    this,
                    FloatingWindowService.ACTION_CLOSE_ALL
                )
            }
        }
    }

    private fun openFloatingTool(type: WindowType) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Aktifkan izin 'Tampilkan di atas aplikasi lain' terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            binding.btnGrantOverlay.performClick()
            return
        }
        FloatingWindowService.launchWindow(this, type)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.permissionState.collect { state ->
                        binding.cardPermissionOverlay.visibility =
                            if (state.hasOverlayPermission) View.GONE else View.VISIBLE

                        binding.cardPermissionNotification.visibility =
                            if (state.hasNotificationPermission) View.GONE else View.VISIBLE

                        binding.tvPermissionReadyBadge.visibility =
                            if (state.hasOverlayPermission && state.hasNotificationPermission) {
                                View.VISIBLE
                            } else {
                                View.GONE
                            }
                    }
                }

                launch {
                    viewModel.activeWindowCount.collect { count ->
                        binding.tvActiveWindowCounter.text = "$count Jendela Aktif"
                        binding.layoutActiveControls.visibility =
                            if (count > 0) View.VISIBLE else View.GONE
                    }
                }

                launch {
                    viewModel.areWindowsHidden.collect { hidden ->
                        binding.btnToggleAllVisibility.text =
                            if (hidden) "Tampilkan Semua" else "Sembunyikan Semua"
                    }
                }
            }
        }
    }
}
