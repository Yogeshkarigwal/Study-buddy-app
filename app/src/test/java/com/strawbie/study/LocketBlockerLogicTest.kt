package com.strawbie.study

import com.strawbie.study.service.LocketBlockerLogic
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocketBlockerLogicTest {

    private val blocked = setOf("com.instagram.android", "com.youtube.android")

    @Test
    fun blocksDuringActiveFocusBlock() {
        val result = LocketBlockerLogic.shouldBlockPackage(
            targetPackage = "com.instagram.android",
            selfPackage = "com.strawbie.study",
            locketEnabled = true,
            locketMode = "FOCUS_BLOCK",
            blockedPackages = blocked,
            isTimerRunningFocus = true,
            isOnBreak = false,
            tempUnlockedUntilMillis = 0L,
            nowMillis = 1000L,
        )
        assertTrue(result)
    }

    @Test
    fun automaticallyUnlocksDuringBreak() {
        val result = LocketBlockerLogic.shouldBlockPackage(
            targetPackage = "com.instagram.android",
            selfPackage = "com.strawbie.study",
            locketEnabled = true,
            locketMode = "FOCUS_BLOCK",
            blockedPackages = blocked,
            isTimerRunningFocus = false,
            isOnBreak = true,
            tempUnlockedUntilMillis = 0L,
            nowMillis = 1000L,
        )
        assertFalse(result)
    }

    @Test
    fun blocksIndefinitelyEvenWhenTimerIdle() {
        val result = LocketBlockerLogic.shouldBlockPackage(
            targetPackage = "com.instagram.android",
            selfPackage = "com.strawbie.study",
            locketEnabled = true,
            locketMode = "INDEFINITE",
            blockedPackages = blocked,
            isTimerRunningFocus = false,
            isOnBreak = false,
            tempUnlockedUntilMillis = 0L,
            nowMillis = 1000L,
        )
        assertTrue(result)
    }

    @Test
    fun respectsTemporaryEarlyUnlockPass() {
        val result = LocketBlockerLogic.shouldBlockPackage(
            targetPackage = "com.instagram.android",
            selfPackage = "com.strawbie.study",
            locketEnabled = true,
            locketMode = "FOCUS_BLOCK",
            blockedPackages = blocked,
            isTimerRunningFocus = true,
            isOnBreak = false,
            tempUnlockedUntilMillis = 5000L,
            nowMillis = 2000L,
        )
        assertFalse(result)
    }

    @Test
    fun neverBlocksSelfOrSystemApps() {
        assertFalse(
            LocketBlockerLogic.shouldBlockPackage(
                targetPackage = "com.strawbie.study",
                selfPackage = "com.strawbie.study",
                locketEnabled = true,
                locketMode = "INDEFINITE",
                blockedPackages = setOf("com.strawbie.study"),
                isTimerRunningFocus = true,
                isOnBreak = false,
                tempUnlockedUntilMillis = 0L,
            )
        )
        assertFalse(
            LocketBlockerLogic.shouldBlockPackage(
                targetPackage = "com.android.settings",
                selfPackage = "com.strawbie.study",
                locketEnabled = true,
                locketMode = "INDEFINITE",
                blockedPackages = setOf("com.android.settings"),
                isTimerRunningFocus = true,
                isOnBreak = false,
                tempUnlockedUntilMillis = 0L,
            )
        )
    }
}
