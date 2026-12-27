package com.example.ui.circle

import com.example.audio.FocusSoundscapeOption
import java.util.Calendar
import java.util.TimeZone

data class FocusRoomParticipant(
    val badge: String,
    val intention: String,
    val isCurrentUser: Boolean = false,
)

object UtcRoomClock {
    const val HALF_HOUR_SECONDS: Int = 30 * 60
    private const val HALF_HOUR_MS: Long = 30L * 60L * 1000L

    fun currentSlotIndexUtc(nowMs: Long = System.currentTimeMillis()): Long =
        nowMs / HALF_HOUR_MS

    fun remainingSecondsInCurrentSlot(nowMs: Long = System.currentTimeMillis()): Int {
        val elapsedInSlotMs = ((nowMs % HALF_HOUR_MS) + HALF_HOUR_MS) % HALF_HOUR_MS
        val remainingMs = HALF_HOUR_MS - elapsedInSlotMs
        val secs = ((remainingMs + 999L) / 1000L).toInt()
        return secs.coerceIn(1, HALF_HOUR_SECONDS)
    }

    fun formatCurrentUtcWindow(nowMs: Long = System.currentTimeMillis()): String {
        val slotStartMs = currentSlotIndexUtc(nowMs) * HALF_HOUR_MS
        val slotEndMs = slotStartMs + HALF_HOUR_MS
        val startCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = slotStartMs
        }
        val endCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = slotEndMs
        }
        return "%02d:%02d–%02d:%02d UTC".format(
            startCal.get(Calendar.HOUR_OF_DAY),
            startCal.get(Calendar.MINUTE),
            endCal.get(Calendar.HOUR_OF_DAY),
            endCal.get(Calendar.MINUTE),
        )
    }
}

data class SilentFocusRoom(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryTag: String,
    val activeCount: Int,
    val durationMinutes: Int,
    val defaultSoundscape: FocusSoundscapeOption,
    val participants: List<FocusRoomParticipant>,
) {
    companion object {
        val curatedRooms: List<SilentFocusRoom> = listOf(
            SilentFocusRoom(
                id = "room_morning_sprint",
                title = "Morning Prefrontal Sprint",
                subtitle = "Quiet deep work block before inbox noise.",
                categoryTag = "Deep Study",
                activeCount = 14,
                durationMinutes = 30,
                defaultSoundscape = FocusSoundscapeOption.BROWN_NOISE,
                participants = listOf(
                    FocusRoomParticipant("M·1", "Writing"),
                    FocusRoomParticipant("K·4", "Exam prep"),
                    FocusRoomParticipant("S·2", "Design draft"),
                    FocusRoomParticipant("R·7", "Code review"),
                    FocusRoomParticipant("L·3", "Research notes"),
                    FocusRoomParticipant("A·9", "Planning day"),
                ),
            ),
            SilentFocusRoom(
                id = "room_deep_study",
                title = "Deep Study & Coding Sanctuary",
                subtitle = "Synchronized 30m sprint cycles for demanding technical work.",
                categoryTag = "Coding & Builders",
                activeCount = 22,
                durationMinutes = 30,
                defaultSoundscape = FocusSoundscapeOption.GAMMA_40HZ,
                participants = listOf(
                    FocusRoomParticipant("T·5", "Code review"),
                    FocusRoomParticipant("N·2", "Thesis draft"),
                    FocusRoomParticipant("E·8", "Architecture"),
                    FocusRoomParticipant("J·1", "Exam prep"),
                    FocusRoomParticipant("D·6", "Writing"),
                    FocusRoomParticipant("P·3", "Data analysis"),
                ),
            ),
            SilentFocusRoom(
                id = "room_evening_reading",
                title = "Evening Wind-Down & Reading",
                subtitle = "Low-arousal reflection to protect sleep onset.",
                categoryTag = "Wind-Down",
                activeCount = 9,
                durationMinutes = 30,
                defaultSoundscape = FocusSoundscapeOption.SOFT_RAIN,
                participants = listOf(
                    FocusRoomParticipant("H·2", "Deep reading"),
                    FocusRoomParticipant("C·5", "Journaling"),
                    FocusRoomParticipant("B·8", "Tomorrow list"),
                    FocusRoomParticipant("V·4", "Book study"),
                    FocusRoomParticipant("G·1", "Quiet breath"),
                ),
            ),
        )

        val intentionSuggestions = listOf(
            "Writing",
            "Exam prep",
            "Code review",
            "Deep reading",
            "Design draft",
        )
    }
}
