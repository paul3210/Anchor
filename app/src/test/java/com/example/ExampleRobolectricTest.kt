package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnchorPrefsRepository
import com.example.data.local.AttentionRhythmItem
import com.example.notifications.AnchorAutomationScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `rhythm days and 30m snooze update active window state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AnchorPrefsRepository(context)
        val firstRhythm = repo.state.value.rhythms.first()

        repo.updateRhythmDays(firstRhythm.id, setOf(0, 2, 4))
        val updated = repo.state.value.rhythms.first { it.id == firstRhythm.id }
        assertEquals(setOf(0, 2, 4), updated.daysActive)

        val now = Calendar.getInstance()
        val mondayIndex = when (now.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        val testRhythm = AttentionRhythmItem(
            id = "test_rhythm_snooze",
            title = "Test Boundary",
            startHour = 0,
            startMinute = 0,
            endHour = 23,
            endMinute = 59,
            daysActive = setOf(mondayIndex),
            blockedApps = listOf("YouTube"),
            frictionLevel = AttentionRhythmItem.FRICTION_BREATH,
            neuroscienceTags = listOf("Focus"),
            iconKey = "clock",
            isEnabled = true,
        )
        repo.addOrUpdateRhythm(testRhythm)
        assertTrue(repo.isRhythmWithinWindowNow(repo.state.value.rhythms.first { it.id == "test_rhythm_snooze" }))

        val snoozed = repo.snoozeRhythm30Minutes(
            rhythmId = "test_rhythm_snooze",
            useShield = false,
            reflectionNote = "Need 20 minutes to check family flight status",
        )
        assertTrue(snoozed)
        val afterSnooze = repo.state.value.rhythms.first { it.id == "test_rhythm_snooze" }
        assertTrue(afterSnooze.isSnoozedNow())
        assertFalse(repo.isRhythmWithinWindowNow(afterSnooze))

        repo.resumeSnoozedRhythm("test_rhythm_snooze")
        val afterResume = repo.state.value.rhythms.first { it.id == "test_rhythm_snooze" }
        assertFalse(afterResume.isSnoozedNow())
        assertTrue(repo.isRhythmWithinWindowNow(afterResume))
    }

    @Test
    fun `onboarding gateways and automation preferences persist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AnchorPrefsRepository(context)

        repo.applyOnboardingGateways(
            listOf(
                "com.google.android.youtube" to "YouTube",
                "com.instagram.android" to "Instagram",
            ),
        )
        assertEquals(2, repo.state.value.gateways.size)

        repo.syncDailyBudgetSnapshot(180)
        assertEquals(
            (180 - repo.state.value.budgetUsedMinutes).coerceAtLeast(0),
            repo.getRemainingBudgetMinutesSnapshot(),
        )

        repo.setSoundscapeVolume(0.45f)
        repo.setAutoStartScreenFreeRest(false)
        repo.setPreRhythmWarningEnabled(false)
        repo.setSundayDigestEnabled(true)

        val reloaded = AnchorPrefsRepository(context).state.value
        assertEquals(0.45f, reloaded.soundscapeVolume, 0.01f)
        assertFalse(reloaded.autoStartScreenFreeRest)
        assertFalse(reloaded.preRhythmWarningEnabled)
        assertTrue(reloaded.sundayDigestEnabled)
    }

    @Test
    fun `automation scheduler finds next pre-rhythm warning and sunday 7pm`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.WEDNESDAY, 8, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val rhythm = AttentionRhythmItem(
            id = "focus_pm",
            title = "Afternoon Focus",
            startHour = 14,
            startMinute = 0,
            endHour = 16,
            endMinute = 0,
            daysActive = setOf(2), // Wednesday
            blockedApps = listOf("YouTube"),
            frictionLevel = AttentionRhythmItem.FRICTION_BREATH,
            neuroscienceTags = listOf("Circadian"),
            iconKey = "sun",
            isEnabled = true,
        )
        val nextWarning = AnchorAutomationScheduler.findNextPreRhythmWarning(listOf(rhythm), nowCal.timeInMillis)
        assertNotNull(nextWarning)
        val warnCal = Calendar.getInstance().apply { timeInMillis = nextWarning!!.first }
        assertEquals(13, warnCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(55, warnCal.get(Calendar.MINUTE))

        val sundayMs = AnchorAutomationScheduler.nextSundayEveningEpochMs(nowCal.timeInMillis)
        val sundayCal = Calendar.getInstance().apply { timeInMillis = sundayMs }
        assertEquals(Calendar.SUNDAY, sundayCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(19, sundayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, sundayCal.get(Calendar.MINUTE))
    }
}
