package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StreamPlatform(val label: String, val defaultRtmpUrl: String) {
    YOUTUBE("YouTube Live", "rtmp://a.rtmp.youtube.com/live2"),
    FACEBOOK("Facebook Live", "rtmps://live-api-s.facebook.com:443/rtmp/"),
    CUSTOM_RTMP("Custom RTMP", ""),
    LOCAL_STUDIO("Local MP4 Studio", "")
}

enum class StreamPrivacy(val label: String) {
    PUBLIC("Public"),
    UNLISTED("Unlisted"),
    PRIVATE("Private")
}

enum class StreamStatus {
    SCHEDULED,
    LIVE,
    ENDED
}

@Keep
@IgnoreExtraProperties
data class UserChannelProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val youtubeChannelTitle: String = "",
    val youtubeStreamKey: String = "",
    val facebookPageName: String = "",
    val facebookConnected: Boolean = false,
    val facebookStreamKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StreamSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val teamA: String = "",
    val teamB: String = "",
    val scheduledAtMillis: Long = 0L,
    val scheduledDateLabel: String = "",
    val scheduledTimeLabel: String = "",
    val platform: String = StreamPlatform.YOUTUBE.name,
    val privacy: String = StreamPrivacy.PUBLIC.name,
    val channelName: String = "",
    val status: String = StreamStatus.SCHEDULED.name,
    val overlayEnabled: Boolean = true,
    val startedAtMillis: Long = 0L,
    val endedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val platformEnum: StreamPlatform
        get() = StreamPlatform.entries.firstOrNull { it.name == platform } ?: StreamPlatform.LOCAL_STUDIO

    val privacyEnum: StreamPrivacy
        get() = StreamPrivacy.entries.firstOrNull { it.name == privacy } ?: StreamPrivacy.PUBLIC

    val statusEnum: StreamStatus
        get() = StreamStatus.entries.firstOrNull { it.name == status } ?: StreamStatus.SCHEDULED
}

@Keep
@IgnoreExtraProperties
data class CloudMatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val venue: String = "",
    val dateLabel: String = "",
    val batTeam: String = "",
    val bowlTeam: String = "",
    val score: String = "",
    val overs: String = "",
    val maxOvers: Long = 20L,
    val innings: Long = 1L,
    val target: Long = 0L,
    val resultSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}
