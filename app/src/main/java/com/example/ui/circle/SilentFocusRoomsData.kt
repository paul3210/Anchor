package com.example.ui.circle

import com.example.audio.FocusSoundscapeOption

data class FocusRoomParticipant(
    val badge: String,
    val intention: String,
    val isCurrentUser: Boolean = false,
)

data class SilentFocusRoom(
    val id: String,
    val title: String,
    val subtitle: String,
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
                activeCount = 14,
                durationMinutes = 45,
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
                subtitle = "Full ultradian cycle for demanding mental work.",
                activeCount = 22,
                durationMinutes = 90,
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
                activeCount = 9,
                durationMinutes = 25,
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
