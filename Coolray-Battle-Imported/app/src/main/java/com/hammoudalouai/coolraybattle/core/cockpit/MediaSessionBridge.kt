package com.hammoudalouai.coolraybattle.core.cockpit

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CockpitNotificationItem(
    val key: String,
    val appName: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long,
    val isPriority: Boolean
)

data class MediaSessionBridgeSnapshot(
    val listenerAccessGranted: Boolean = false,
    val activeTrackTitle: String? = null,
    val activeTrackArtist: String? = null,
    val activeTrackAlbum: String? = null,
    val activeSourcePackage: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val notifications: List<CockpitNotificationItem> = emptyList()
)

/**
 * In-process bridge fed by [BattleNotificationListenerService] when Notification Access is enabled.
 * Preserves full native Android notification delivery and never requires root or system privileges.
 */
object MediaSessionBridge {

    private val _snapshot = MutableStateFlow(MediaSessionBridgeSnapshot())
    val snapshot: StateFlow<MediaSessionBridgeSnapshot> = _snapshot.asStateFlow()

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val component = ComponentName(context, BattleNotificationListenerService::class.java)
        return flat.split(":").any {
            it.equals(component.flattenToString(), ignoreCase = true) ||
                it.equals(component.flattenToShortString(), ignoreCase = true)
        }
    }

    fun openNotificationAccessSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun syncFromContext(context: Context) {
        val enabled = isNotificationAccessEnabled(context)
        if (!enabled) {
            _snapshot.value = MediaSessionBridgeSnapshot(listenerAccessGranted = false)
            return
        }
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(context, BattleNotificationListenerService::class.java)
        val controllers = runCatching { msm?.getActiveSessions(component) }.getOrNull().orEmpty()
        updateFromMediaControllers(controllers, enabled)
    }

    internal fun updateFromMediaControllers(
        controllers: List<MediaController>,
        granted: Boolean = true
    ) {
        val playingOrFirst = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        val meta = playingOrFirst?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val playbackState = playingOrFirst?.playbackState
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING
        val positionMs = playbackState?.position?.coerceAtLeast(0L) ?: 0L

        _snapshot.value = _snapshot.value.copy(
            listenerAccessGranted = granted,
            activeTrackTitle = title?.takeIf { it.isNotBlank() },
            activeTrackArtist = artist?.takeIf { it.isNotBlank() },
            activeTrackAlbum = album?.takeIf { it.isNotBlank() },
            activeSourcePackage = playingOrFirst?.packageName,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs
        )
    }

    fun dispatchTransportAction(context: Context, action: String): Boolean {
        if (!isNotificationAccessEnabled(context)) return false
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return false
        val component = ComponentName(context, BattleNotificationListenerService::class.java)
        val controllers = runCatching { msm.getActiveSessions(component) }.getOrNull().orEmpty()
        val controller = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull() ?: return false
        val tc = controller.transportControls
        when (action) {
            "PLAY_PAUSE" -> if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) tc.pause() else tc.play()
            "NEXT" -> tc.skipToNext()
            "PREVIOUS" -> tc.skipToPrevious()
            "PLAY" -> tc.play()
            "PAUSE" -> tc.pause()
            else -> return false
        }
        return true
    }

    internal fun updateNotifications(items: List<CockpitNotificationItem>) {
        _snapshot.value = _snapshot.value.copy(
            listenerAccessGranted = true,
            notifications = items
        )
    }
}

/**
 * Optional opt-in Notification & Active MediaSession listener (Section 19 & Media Bridge).
 */
class BattleNotificationListenerService : NotificationListenerService() {

    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshNotificationsSafe()
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(this, BattleNotificationListenerService::class.java)
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
            MediaSessionBridge.updateFromMediaControllers(list.orEmpty(), granted = true)
        }
        sessionListener = listener
        runCatching {
            msm?.addOnActiveSessionsChangedListener(listener, component)
            MediaSessionBridge.updateFromMediaControllers(msm?.getActiveSessions(component).orEmpty(), granted = true)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotificationsSafe()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotificationsSafe()
    }

    override fun onListenerDisconnected() {
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        sessionListener?.let { listener ->
            runCatching { msm?.removeOnActiveSessionsChangedListener(listener) }
        }
        sessionListener = null
        super.onListenerDisconnected()
    }

    private fun refreshNotificationsSafe() {
        val list = runCatching { activeNotifications.orEmpty().toList() }.getOrDefault(emptyList())
        val mapped = list
            .filter { it.packageName != packageName && !it.isOngoing }
            .sortedByDescending { it.postTime }
            .take(12)
            .mapNotNull { sbn ->
                val extras = sbn.notification?.extras ?: return@mapNotNull null
                val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                val appLabel = runCatching {
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(sbn.packageName, 0)
                    ).toString()
                }.getOrDefault(sbn.packageName.substringAfterLast('.'))
                val cat = sbn.notification?.category ?: ""
                val isPriority = cat == "msg" || cat == "call" || cat == "navigation" || cat == "alarm"
                CockpitNotificationItem(
                    key = sbn.key,
                    appName = appLabel,
                    packageName = sbn.packageName,
                    title = title.ifEmpty { appLabel },
                    text = text,
                    postTimeMs = sbn.postTime,
                    isPriority = isPriority
                )
            }
        MediaSessionBridge.updateNotifications(mapped)
        MediaSessionBridge.syncFromContext(this)
    }
}
