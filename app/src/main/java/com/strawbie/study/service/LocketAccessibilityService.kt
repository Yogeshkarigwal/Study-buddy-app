package com.strawbie.study.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.ui.LocketShieldActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Privacy-first AccessibilityService:
 * Only inspects foreground package transitions (TYPE_WINDOW_STATE_CHANGED).
 * Never reads screen text, messages, passwords, or form inputs.
 */
class LocketAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastInterceptedPkg: String = ""
    private var lastInterceptTimeMillis: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        scope.launch {
            val app = application as? StrawbieApplication ?: return@launch
            val prefs = app.preferences.prefsFlow.first()
            val timer = FocusTimerService.state.value

            val isFocusRunning = timer.status == TimerStatus.RUNNING && timer.phase == TimerPhase.FOCUS
            val isOnBreak = timer.phase == TimerPhase.BREAK

            val shouldBlock = LocketBlockerLogic.shouldBlockPackage(
                targetPackage = pkg,
                selfPackage = packageName,
                locketEnabled = prefs.locketEnabled,
                locketMode = prefs.locketMode,
                blockedPackages = prefs.locketBlockedPackages,
                isTimerRunningFocus = isFocusRunning,
                isOnBreak = isOnBreak,
                tempUnlockedUntilMillis = prefs.locketTempUnlockedUntilMillis,
            )

            if (shouldBlock) {
                val now = System.currentTimeMillis()
                // Debounce rapid duplicate window events for the same blocked app.
                if (pkg == lastInterceptedPkg && now - lastInterceptTimeMillis < 900L) {
                    return@launch
                }
                lastInterceptedPkg = pkg
                lastInterceptTimeMillis = now

                val appLabel = runCatching {
                    val info = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)

                val shieldIntent = Intent(this@LocketAccessibilityService, LocketShieldActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(LocketShieldActivity.EXTRA_BLOCKED_LABEL, appLabel)
                    putExtra(LocketShieldActivity.EXTRA_BLOCKED_PACKAGE, pkg)
                }
                startActivity(shieldIntent)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
