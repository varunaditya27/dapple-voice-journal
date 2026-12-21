package com.varunaditya27.dapple.security

import com.varunaditya27.dapple.data.AppSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLockTest {
    private var now = 0L
    private val lock = AppLock { now }
    private val on = AppSettings(biometricLock = true, lockTimeoutSeconds = 60)

    @Test fun disabledLockNeverCoversTheApp() {
        lock.onStart(AppSettings(biometricLock = false))
        assertFalse(lock.locked.value)
    }

    @Test fun coldStartLocksWhenEnabled() {
        lock.onStart(on)
        assertTrue(lock.locked.value)
    }

    @Test fun shortAbsenceStaysUnlockedLongAbsenceLocks() {
        lock.onStart(on)
        lock.unlock()
        lock.onStop()
        now += 30_000
        lock.onStart(on)
        assertFalse(lock.locked.value)
        lock.onStop()
        now += 60_000
        lock.onStart(on)
        assertTrue(lock.locked.value)
    }

    @Test fun timeoutZeroLocksOnEveryReturn() {
        val immediately = on.copy(lockTimeoutSeconds = 0)
        lock.onStart(immediately)
        lock.unlock()
        lock.onStop()
        lock.onStart(immediately)
        assertTrue(lock.locked.value)
    }

    @Test fun turningTheLockOffWhileOpenUnlocks() {
        lock.onStart(on)
        lock.disable()
        assertFalse(lock.locked.value)
    }
}
