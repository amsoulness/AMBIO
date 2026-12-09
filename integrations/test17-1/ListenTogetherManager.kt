package echo.music.iad1tya.listentogether

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.music.innertube.YouTube
import com.music.innertube.models.WatchEndpoint
import dagger.hilt.android.qualifiers.ApplicationContext
import echo.music.iad1tya.constants.ListenTogetherSmartResyncKey
import echo.music.iad1tya.constants.ListenTogetherSyncVolumeKey
import echo.music.iad1tya.extensions.currentMetadata
import echo.music.iad1tya.extensions.metadata
import echo.music.iad1tya.extensions.toMediaItem
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.models.MediaMetadata.Album
import echo.music.iad1tya.models.MediaMetadata.Artist
import echo.music.iad1tya.models.toMediaMetadata
import echo.music.iad1tya.playback.PlayerConnection
import echo.music.iad1tya.playback.queues.YouTubeQueue
import echo.music.iad1tya.utils.dataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

@Singleton
class ListenTogetherManager
@Inject
constructor(
  private val client: ListenTogetherClient,
  @ApplicationContext private val context: Context,
) {
  companion object {
    private const val TAG = "ListenTogetherManager"

    private const val SYNC_DEBOUNCE_THRESHOLD_MS = 1000L

    private const val POSITION_TOLERANCE_MS = 2000L

    private const val PLAYBACK_POSITION_TOLERANCE_MS = 3000L
  }

  private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

  init {
    initialize()
    observePreferences()
  }

  private var playerConnection: PlayerConnection? = null
  private var eventCollectorJob: Job? = null
  private val participantActionMutex = Mutex()
  private var queueObserverJob: Job? = null
  private var volumeObserverJob: Job? = null
  private var playerListenerRegistered = false

  private val syncHostVolumeEnabled = MutableStateFlow(true)
  private val smartResyncEnabled = MutableStateFlow(true)
  private var lastSyncedVolume: Float? = null
  private var previousMuteState: Boolean? = null
  private var muteForcedByPreference = false

  private var lastRole: RoomRole = RoomRole.NONE

  @Volatile private var isSyncing = false

  private val remoteOrder=RemoteTrackOrder()
  private var lastSyncedIsPlaying: Boolean? = null
  private var lastSyncedTrackId: String? = null

  private var lastSyncActionTime: Long = 0L

  private var bufferingTrackId: String? = null

  private var activeSyncJob: Job? = null

  @Volatile private var currentTrackGeneration: Int = 0

  private var pendingSyncState: SyncStatePayload? = null

  private var bufferCompleteReceivedForTrack: String? = null

  val connectionState = client.connectionState
  val roomState = client.roomState
  val role = client.role
  val userId = client.userId
  val pendingJoinRequests = client.pendingJoinRequests
  val bufferingUsers = client.bufferingUsers
  val logs = client.logs
  val events = client.events
  val blockedUsernames = client.blockedUsernames
  val pendingSuggestions = client.pendingSuggestions
  val rtt = client.rtt

  val isInRoom: Boolean
    get() = client.isInRoom

  val isHost: Boolean
    get() = client.isHost

  val hasPersistedSession: Boolean
    get() = client.hasPersistedSession

  val allowParticipantControl: Boolean
    get() = roomState.value?.allowParticipantControl == true

  val canControlMusic: Boolean
    get() = !isInRoom || isHost || allowParticipantControl

  val isGuestPlaybackRestricted: Boolean
    get() = isInRoom && !canControlMusic

  val guestPlaybackRestricted =
    combine(client.roomState, client.role) { state, role ->
        role == RoomRole.GUEST && state?.allowParticipantControl != true
      }
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), false)

  private val _chatMessages = MutableStateFlow<List<ChatMessagePayload>>(emptyList())
  val chatMessages = _chatMessages

  private val playerListener =
    object : Player.Listener {
      override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        try {
          if (!TrackSyncPolicy.mayBroadcast(isInRoom,canControlMusic,isSyncing,isHost)) return

          val connection = playerConnection ?: return
          val player = connection.player

          Timber.tag(TAG).d("Play state changed: $playWhenReady (reason: $reason)")

          val currentTrackId = player.currentMediaItem?.mediaId
          if (currentTrackId != null && currentTrackId != lastSyncedTrackId) {
            Timber.tag(TAG)
              .d("[SYNC] Sending track change before play state: track = $currentTrackId")
            player.currentMetadata?.let { metadata ->
              sendTrackChangeInternal(metadata)
              lastSyncedTrackId = currentTrackId

              lastSyncedIsPlaying = false
            }

            if (playWhenReady) {
              Timber.tag(TAG).d("[SYNC] Host is playing, sending PLAY after track change")
              lastSyncedIsPlaying = true
              val position = player.currentPosition
              sendPlaybackActionWithSync {
                client.sendPlaybackAction(PlaybackActions.PLAY, position = position)
              }
            }
            return
          }

          sendPlayState(playWhenReady, player)
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error in onPlayWhenReadyChanged")
        }
      }

      private fun sendPlayState(playWhenReady: Boolean, player: Player) {
        try {
          val position = player.currentPosition

          if (playWhenReady) {
            Timber.tag(TAG).d("Sending PLAY at position $position")
            sendPlaybackActionWithSync {
              client.sendPlaybackAction(PlaybackActions.PLAY, position = position)
            }
            lastSyncedIsPlaying = true
          } else if (!playWhenReady) {
            Timber.tag(TAG).d("Host sending PAUSE at position $position")
            sendPlaybackActionWithSync {
              client.sendPlaybackAction(PlaybackActions.PAUSE, position = position)
            }
            lastSyncedIsPlaying = false
          }
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error in sendPlayState")
        }
      }

      override fun onMediaItemTransition(mediaItem:MediaItem?,reason:Int) {
        if(mediaItem==null||!TrackSyncPolicy.mayBroadcast(isInRoom,canControlMusic,isSyncing,isHost))return
        val player=playerConnection?.player?:return
        if(mediaItem.mediaId==lastSyncedTrackId)return
        val metadata=mediaItem.metadata?:TrackInfo(mediaItem.mediaId,
          mediaItem.mediaMetadata.title?.toString()?:mediaItem.mediaId,
          mediaItem.mediaMetadata.artist?.toString().orEmpty(),duration=player.duration.coerceAtLeast(0),
          thumbnail=mediaItem.mediaMetadata.artworkUri?.toString()).toMediaMetadata()
        sendTrackChangeInternal(metadata)
        lastSyncedTrackId=mediaItem.mediaId;lastSyncedIsPlaying=player.playWhenReady
        client.sendPlaybackAction(if(player.playWhenReady)PlaybackActions.PLAY else PlaybackActions.PAUSE,
          trackId=mediaItem.mediaId,position=player.currentPosition,isPlaying=player.playWhenReady)
      }
      override fun onPlaybackStateChanged(playbackState:Int) {
        val player=playerConnection?.player?:return
        if(playbackState!=Player.STATE_READY||!isInRoom)return
        if(isHost){
          player.currentMetadata?.takeIf { it.id != lastSyncedTrackId }?.let {sendTrackChangeInternal(it);lastSyncedTrackId=it.id}
          client.sendPlaybackAction(if(player.playWhenReady)PlaybackActions.PLAY else PlaybackActions.PAUSE,
            trackId=player.currentMediaItem?.mediaId,position=player.currentPosition,isPlaying=player.playWhenReady)
        } else if(bufferingTrackId==player.currentMediaItem?.mediaId&&pendingSyncState!=null&&activeSyncJob?.isActive!=true){
          bufferCompleteReceivedForTrack=bufferingTrackId;applyPendingSyncIfReady()
        }
      }

      override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
      ) {
        try {
          if (!TrackSyncPolicy.mayBroadcast(isInRoom,canControlMusic,isSyncing,isHost)) return

          if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            Timber.tag(TAG).d("Host sending SEEK to ${newPosition.positionMs}")
            sendPlaybackActionWithSync {
              client.sendPlaybackAction(PlaybackActions.SEEK, position = newPosition.positionMs)
            }
          }
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error in onPositionDiscontinuity")
        }
      }
    }

  fun setPlayerConnection(connection: PlayerConnection?) {
    Timber.tag(TAG).d("setPlayerConnection: ${connection != null}, isInRoom: $isInRoom")

    try {

      val oldConnection = playerConnection
      if (playerListenerRegistered && oldConnection != null) {
        try {
          oldConnection.player.removeListener(playerListener)
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error removing old player listener")
        }
        playerListenerRegistered = false
      }
      oldConnection?.shouldBlockPlaybackChanges = null
      oldConnection?.onSkipPrevious = null
      oldConnection?.onSkipNext = null
      oldConnection?.onRestartSong = null

      playerConnection = connection
      refreshSyncCapabilities()
    } catch (e: Exception) {
      Timber.tag(TAG).e(e, "Error in setPlayerConnection")
    }
  }

  private fun sendPlaybackActionWithSync(action:()->Unit){
    if(canControlMusic)action() // Outgoing messages never enter the inbound echo-suppression scope.
  }

  private fun refreshSyncCapabilities() {
    val connection = playerConnection ?: return

    connection.shouldBlockPlaybackChanges = { isGuestPlaybackRestricted }

    connection.onSkipPrevious = {
      try {
        if (canControlMusic && !isSyncing) {
          Timber.tag(TAG).d("Skip Previous triggered")
          sendPlaybackActionWithSync { client.sendPlaybackAction(PlaybackActions.SKIP_PREV) }
        }
      } catch (e: Exception) {
        Timber.tag(TAG).e(e, "Error in onSkipPrevious")
      }
    }
    connection.onSkipNext = {
      try {
        if (canControlMusic && !isSyncing) {
          Timber.tag(TAG).d("Skip Next triggered")
          sendPlaybackActionWithSync { client.sendPlaybackAction(PlaybackActions.SKIP_NEXT) }
        }
      } catch (e: Exception) {
        Timber.tag(TAG).e(e, "Error in onSkipNext")
      }
    }
    connection.onRestartSong = {
      try {
        if (canControlMusic && !isSyncing) {
          Timber.tag(TAG).d("Restart Song triggered (sending 1ms as 0ms workaround)")
          sendPlaybackActionWithSync {
            client.sendPlaybackAction(PlaybackActions.SEEK, position = 1L)
          }
        }
      } catch (e: Exception) {
        Timber.tag(TAG).e(e, "Error in onRestartSong")
      }
    }

    if (isInRoom && canControlMusic) {
      if (!playerListenerRegistered) {
        try {
          lastSyncedIsPlaying = connection.player.playWhenReady
          lastSyncedIsPlaying = connection.player.playWhenReady
          connection.player.addListener(playerListener)
          playerListenerRegistered = true
          Timber.tag(TAG).d("Added player listener for room sync")
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Failed to add player listener")
          playerListenerRegistered = false
        }
      }
      if (isHost) {
        startQueueSyncObservation()
        startHeartbeat()
        startVolumeSyncObservation()
      } else if (allowParticipantControl) {
        startQueueSyncObservation()
        stopHeartbeat()
        stopVolumeSyncObservation()
      }
    } else {
      if (playerListenerRegistered && !isHost) {
        try {
          connection.player.removeListener(playerListener)
          playerListenerRegistered = false
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Failed to remove player listener")
        }
      }
      if (!isHost) {
        stopQueueSyncObservation()
      }
      if (!canControlMusic) {
        stopHeartbeat()
        stopVolumeSyncObservation()
      }
    }
    updateGuestMuteState()
  }

  private fun observePreferences() {
    scope.launch {
      context.dataStore.data
        .map {
          (try {
            it[ListenTogetherSyncVolumeKey]
          } catch (e: Exception) {
            null
          }) ?: true
        }
        .distinctUntilChanged()
        .collect { enabled -> syncHostVolumeEnabled.value = enabled }

      context.dataStore.data
        .map {
          (try {
            it[ListenTogetherSmartResyncKey]
          } catch (e: Exception) {
            null
          }) ?: true
        }
        .distinctUntilChanged()
        .collect { enabled -> smartResyncEnabled.value = enabled }
    }
  }

  fun initialize() {
    Timber.tag(TAG).d("Initializing ListenTogetherManager")
    eventCollectorJob?.cancel()
    eventCollectorJob = scope.launch {
      client.events.collect { event ->
        try {
          Timber.tag(TAG).d("Received event: $event")
          handleEvent(event)
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error handling event: $event")
        }
      }
    }

    scope.launch {
      role.collect { newRole ->
        try {
          val previousRole = lastRole
          lastRole = newRole
          refreshSyncCapabilities()
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error in role change handler")
        }
      }
    }

    scope.launch {
      roomState
        .map { it?.allowParticipantControl ?: false }
        .distinctUntilChanged()
        .collect { refreshSyncCapabilities() }
    }
  }

  private fun handleEvent(event: ListenTogetherEvent) {
    when (event) {
      is ListenTogetherEvent.Connected -> {
        Timber.tag(TAG).d("Connected to server with userId: ${event.userId}")
      }
      is ListenTogetherEvent.RoomCreated -> {
        Timber.tag(TAG).d("Room created: ${event.roomCode}")
        try {

          val connection = playerConnection
          val player = connection?.player
          if (player != null && !playerListenerRegistered) {
            try {
              player.addListener(playerListener)
              playerListenerRegistered = true
              Timber.tag(TAG).d("Added player listener as host")
            } catch (e: Exception) {
              Timber.tag(TAG).e(e, "Failed to add player listener on room create")
            }
          }

          lastSyncedIsPlaying = player?.playWhenReady
          lastSyncedTrackId = player?.currentMediaItem?.mediaId

          player?.currentMetadata?.let { metadata ->
            Timber.tag(TAG).d("Room created with existing track: ${metadata.title}")

            sendTrackChangeInternal(metadata)

            val isPlaying = player.playWhenReady
            if (isPlaying) {
              lastSyncedIsPlaying = true
              val position = player.currentPosition
              Timber.tag(TAG).d("Host already playing on room create, sending PLAY at $position")
              sendPlaybackActionWithSync {
                client.sendPlaybackAction(PlaybackActions.PLAY, position = position)
              }
            }
          }
          startQueueSyncObservation()
          startHeartbeat()
          startVolumeSyncObservation()
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error handling RoomCreated event")
        }
      }
      is ListenTogetherEvent.JoinApproved -> {
        Timber.tag(TAG).d("Join approved for room: ${event.roomCode}")

        saveMuteStateOnJoin()

        applyPlaybackState(
          currentTrack = event.state.currentTrack,
          isPlaying = event.state.isPlaying,
          position = event.state.position,
          queue = event.state.queue,
        )
        applyHostVolumeIfNeeded(event.state.volume)
        updateGuestMuteState()
      }
      is ListenTogetherEvent.ParticipantPlayback -> {
        scope.launch {
          participantActionMutex.withLock {
            var waits = 0
            while (isSyncing && waits++ < 200) delay(25)
            if (!isHost || !isInRoom || !allowParticipantControl || isSyncing) return@withLock
            val action = event.action
            handlePlaybackSync(action)
            if(action.action in setOf(PlaybackActions.SKIP_NEXT,PlaybackActions.SKIP_PREV,PlaybackActions.CHANGE_TRACK)) {
              playerConnection?.player?.let {player->client.sendPlaybackAction(if(player.playWhenReady)PlaybackActions.PLAY else PlaybackActions.PAUSE,trackId=player.currentMediaItem?.mediaId,position=player.currentPosition,isPlaying=player.playWhenReady)}
            } else client.sendPlaybackAction(action.action,action.trackId,action.position,action.trackInfo,action.insertNext,action.queue,action.queueTitle,action.volume,action.isPlaying)
            delay(225)
          }
        }
      }
      is ListenTogetherEvent.PlaybackSync -> {
        Timber.tag(TAG).d("PlaybackSync received: ${event.action.action}")
        if(isHost)return
        handlePlaybackSync(event.action)
      }
      is ListenTogetherEvent.UserJoined -> {
        Timber.tag(TAG).d("[SYNC] User joined: ${event.username}")

        if (isHost) {
          try {
            val connection = playerConnection
            val player = connection?.player
            player?.currentMetadata?.let { metadata ->
              Timber.tag(TAG)
                .d("[SYNC] Sending current track to newly joined user: ${metadata.title}")
              sendTrackChangeInternal(metadata)

              if (player.playWhenReady) {
                val pos = player.currentPosition
                Timber.tag(TAG).d("[SYNC] Host playing, sending PLAY at $pos for new joiner")
                client.sendPlaybackAction(PlaybackActions.PLAY, position = pos)
              }
            }
          } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error handling UserJoined event")
          }
        }
      }
      is ListenTogetherEvent.BufferWait -> {
        Timber.tag(TAG).d("BufferWait: waiting for ${event.waitingFor.size} users")
      }
      is ListenTogetherEvent.BufferComplete -> {
        Timber.tag(TAG).d("BufferComplete for track: ${event.trackId}")
        if (!isHost && bufferingTrackId == event.trackId) {
          bufferCompleteReceivedForTrack = event.trackId
          applyPendingSyncIfReady()
        }
      }
      is ListenTogetherEvent.SyncStateReceived -> {
        Timber.tag(TAG)
          .d(
            "SyncStateReceived: playing=${event.state.isPlaying}, pos=${event.state.position}, track=${event.state.currentTrack?.id}",
          )
        if (isGuestPlaybackRestricted) {
          handleSyncState(event.state)
        }
      }
      is ListenTogetherEvent.Kicked -> {
        Timber.tag(TAG).d("Kicked from room: ${event.reason}")
        cleanup()
      }
      is ListenTogetherEvent.Disconnected -> {
        Timber.tag(TAG).d("Disconnected from server")
      }
      is ListenTogetherEvent.Reconnecting -> {
        Timber.tag(TAG).d("Reconnecting: attempt ${event.attempt}/${event.maxAttempts}")
      }
      is ListenTogetherEvent.Reconnected -> {
        Timber.tag(TAG).d("Reconnected to room: ${event.roomCode}, isHost: ${event.isHost}")
        try {

          val connection = playerConnection
          val player = connection?.player
          if (player != null && !playerListenerRegistered) {
            try {
              player.addListener(playerListener)
              playerListenerRegistered = true
              Timber.tag(TAG).d("Re-added player listener after reconnect")
            } catch (e: Exception) {
              Timber.tag(TAG).e(e, "Failed to re-add player listener after reconnect")
            }
          }

          if (event.isHost) {

            lastSyncedIsPlaying = player?.playWhenReady
            lastSyncedTrackId = player?.currentMediaItem?.mediaId

            val currentMetadata = player?.currentMetadata
            if (currentMetadata != null) {

              val serverTrackId = event.state.currentTrack?.id
              if (serverTrackId != currentMetadata.id) {
                Timber.tag(TAG)
                  .d(
                    "Reconnected as host, server track ($serverTrackId) differs from local (${currentMetadata.id}), syncing",
                  )
                sendTrackChangeInternal(currentMetadata)
              } else {
                Timber.tag(TAG)
                  .d("Reconnected as host, server already has current track $serverTrackId")
              }

              scope.launch {
                delay(500)
                try {
                  val currentPlayer = playerConnection?.player
                  if (currentPlayer?.playWhenReady == true) {
                    val pos = currentPlayer.currentPosition
                    Timber.tag(TAG).d("Reconnected host is playing, sending PLAY at $pos")
                    client.sendPlaybackAction(PlaybackActions.PLAY, position = pos)
                  }
                } catch (e: Exception) {
                  Timber.tag(TAG).e(e, "Error sending play state after reconnect")
                }
              }
            }
          } else {

            Timber.tag(TAG).d("Reconnected as guest, syncing to host's current state")
            applyPlaybackState(
              currentTrack = event.state.currentTrack,
              isPlaying = event.state.isPlaying,
              position = event.state.position,
              queue = event.state.queue,
              bypassBuffer = true,
            )
            applyHostVolumeIfNeeded(event.state.volume)

            scope.launch {
              delay(1000)
              if (isGuestPlaybackRestricted && smartResyncEnabled.value) {
                Timber.tag(TAG).d("Requesting fresh sync after reconnect (Smart Resync)")
                requestSync()
              }
            }
          }
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error handling Reconnected event")
        }
      }
      is ListenTogetherEvent.UserReconnected -> {
        Timber.tag(TAG).d("User reconnected: ${event.username}")
      }
      is ListenTogetherEvent.UserDisconnected -> {
        Timber.tag(TAG).d("User temporarily disconnected: ${event.username}")
      }
      is ListenTogetherEvent.HostChanged -> {
        Timber.tag(TAG).d("Host changed: new host is ${event.newHostName} (${event.newHostId})")
        refreshSyncCapabilities()

        val nowIsHost = event.newHostId == userId.value
        if (nowIsHost) {
          val player = playerConnection?.player
          val metadata = player?.currentMetadata
          if (metadata != null) {
            Timber.tag(TAG).d("New host sending current track: ${metadata.title}")
            sendTrackChangeInternal(metadata)

            if (player.playWhenReady) {
              val position = player.currentPosition
              Timber.tag(TAG).d("New host is playing, sending PLAY at $position")
              sendPlaybackActionWithSync {
                client.sendPlaybackAction(PlaybackActions.PLAY, position = position)
              }
            }
          }
        }
      }
      is ListenTogetherEvent.JoinRequestReceived -> {
        Timber.tag(TAG).d("Join request received from ${event.username}")
      }
      is ListenTogetherEvent.LocalSuggestionApproved -> {
        try {
          val mediaMetadata = event.payload.trackInfo.toMediaMetadata()
          val mediaItem = mediaMetadata.toMediaItem()
          playerConnection?.playNext(mediaItem)
          Timber.tag(TAG).d("Approved suggestion added to queue: ${mediaMetadata.title}")
        } catch (e: Exception) {
          Timber.tag(TAG).e(e, "Error adding approved suggestion to queue")
        }
      }
      is ListenTogetherEvent.ConnectionError -> {
        Timber.tag(TAG).e("Connection error: ${event.error}")
        cleanup()
      }
      is ListenTogetherEvent.ChatMessageReceived -> {
        Timber.tag(TAG).d("Chat message received from ${event.payload.username}")
        _chatMessages.value = _chatMessages.value + event.payload
      }
      is ListenTogetherEvent.RoomSettingsChanged -> {
        Timber.tag(TAG)
          .d("Room settings changed: allowParticipantControl=${event.allowParticipantControl}")
        refreshSyncCapabilities()
      }
      else -> {}
    }
  }

  private fun cleanup() {
    if (lastRole == RoomRole.GUEST) {
      restoreGuestMuteState()
    }
    if (playerListenerRegistered) {
      playerConnection?.player?.removeListener(playerListener)
      playerListenerRegistered = false
    }
    stopQueueSyncObservation()
    stopHeartbeat()
    stopVolumeSyncObservation()

    lastSyncedIsPlaying = null
    lastSyncedTrackId = null
    bufferingTrackId = null
    isSyncing = false
    bufferCompleteReceivedForTrack = null
    lastRole = RoomRole.NONE
    lastSyncActionTime = 0L
    ++currentTrackGeneration
    _chatMessages.value = emptyList()
  }

  private fun updateGuestMuteState() {

    val connection = playerConnection ?: return

    restoreGuestMuteState()
  }

  private fun saveMuteStateOnJoin() {
    val connection = playerConnection ?: return

    if (previousMuteState == null) {
      previousMuteState = connection.isMuted.value
      Timber.tag(TAG).d("Saved mute state on join: ${previousMuteState}")
    }
  }

  private fun restoreGuestMuteState() {
    val connection = playerConnection ?: return
    val savedState = previousMuteState

    if (savedState != null) {
      Timber.tag(TAG)
        .d(
          "Restoring mute state on leave: was muted=$savedState, currently muted=${connection.isMuted.value}",
        )
      connection.setMuted(savedState)
    } else {

      if (connection.isMuted.value) {
        Timber.tag(TAG).d("No saved mute state on leave, unmuting player as fallback")
        connection.setMuted(false)
      }
    }

    previousMuteState = null
    muteForcedByPreference = false
  }

  private fun applyHostVolumeIfNeeded(volume: Float?) {
    if (!syncHostVolumeEnabled.value || isHost || !isInRoom) return
    val connection = playerConnection ?: return
    val target = volume?.coerceIn(0f, 1f) ?: return
    connection.service.playerVolume.value = target
  }

  private fun applyPendingSyncIfReady() {
    val pending = pendingSyncState ?: return
    val pendingTrackId = pending.currentTrack?.id ?: bufferingTrackId ?: return
    val completeForTrack = bufferCompleteReceivedForTrack

    if (completeForTrack != pendingTrackId) return

    val connection = playerConnection ?: return
    val player = connection.player
    if(player.currentMediaItem?.mediaId!=pendingTrackId||player.playbackState!=Player.STATE_READY)return

    Timber.tag(TAG)
      .d(
        "Applying pending sync: track=$pendingTrackId, pos=${pending.position}, play=${pending.isPlaying}",
      )
    isSyncing = true

    val targetPos = TrackSyncPolicy.target(pending.position,pending.isPlaying,pending.lastUpdate,System.currentTimeMillis())
    val posDiff = kotlin.math.abs(player.currentPosition - targetPos)
    val willPlay = pending.isPlaying

    val tolerance =
      if (willPlay && player.playWhenReady) PLAYBACK_POSITION_TOLERANCE_MS
      else POSITION_TOLERANCE_MS

    if (posDiff > tolerance) {
      Timber.tag(TAG)
        .d(
          "Applying pending sync: seeking ${player.currentPosition} -> $targetPos (diff ${posDiff}ms > ${tolerance}ms)",
        )
      connection.seekTo(targetPos)
    } else {
      Timber.tag(TAG).d("Applying pending sync: skipping seek (diff ${posDiff}ms < ${tolerance}ms)")
    }

    if (willPlay && !player.playWhenReady) {
      Timber.tag(TAG).d("Applying pending sync: starting playback")
      connection.play()
    } else if (!willPlay && player.playWhenReady) {
      Timber.tag(TAG).d("Applying pending sync: pausing playback")
      connection.pause()
    }

    isSyncing=false

    bufferingTrackId = null
    pendingSyncState = null
    bufferCompleteReceivedForTrack = null
  }


  private fun requestAuthoritativeTrack(track:TrackInfo,playing:Boolean,position:Long,queue:List<TrackInfo>?,title:String?) {
    val connection=playerConnection?:return;val player=connection.player
    val pending=SyncStatePayload(track,playing,position,System.currentTimeMillis())
    val queueMatches=queue==null||(0 until player.mediaItemCount).map {player.getMediaItemAt(it).mediaId}==queue.map {it.id}
    if(player.currentMediaItem?.mediaId==track.id&&player.playbackState==Player.STATE_READY&&bufferingTrackId==null&&queueMatches){
      val previous=connection.allowInternalSync
      try {isSyncing=true;connection.allowInternalSync=true
        if(kotlin.math.abs(player.currentPosition-position)>POSITION_TOLERANCE_MS)player.seekTo(position)
        player.playWhenReady=playing
      } finally {connection.allowInternalSync=previous;isSyncing=false}
      return
    }

    if(bufferingTrackId==track.id&&activeSyncJob?.isActive==true){pendingSyncState=pending;return}
    activeSyncJob?.cancel();val generation=++currentTrackGeneration
    bufferingTrackId=track.id;pendingSyncState=pending;bufferCompleteReceivedForTrack=null
    activeSyncJob=scope.launch {
      val previous=connection.allowInternalSync
      try {
        if(generation!=currentTrackGeneration)return@launch
        isSyncing=true;connection.allowInternalSync=true
        val items=(queue?.takeIf {it.any {entry->entry.id==track.id}}?:listOf(track)).map {it.toMediaMetadata().toMediaItem()}
        val index=items.indexOfFirst {it.mediaId==track.id}.coerceAtLeast(0)
        player.playWhenReady=false;player.setMediaItems(items,index,position);player.prepare()
        connection.service.queueTitle=title?:"Listen Together"
        kotlinx.coroutines.withTimeoutOrNull(15000) {
          while(player.playbackState!=Player.STATE_READY&&generation==currentTrackGeneration)delay(25)
        }
        if(generation!=currentTrackGeneration||player.currentMediaItem?.mediaId!=track.id)return@launch
        if(player.playbackState==Player.STATE_READY){
          val desired=pendingSyncState?.takeIf {it.currentTrack?.id==track.id}?:pending
          player.seekTo(TrackSyncPolicy.target(desired.position,desired.isPlaying,desired.lastUpdate,System.currentTimeMillis()))
          player.playWhenReady=desired.isPlaying
          client.sendBufferReady(track.id)
          pendingSyncState=null;bufferingTrackId=null;bufferCompleteReceivedForTrack=null
        }
      } finally {
        if(generation==currentTrackGeneration){connection.allowInternalSync=previous;isSyncing=false}
      }
    }
  }

  private fun handlePlaybackSync(action: PlaybackActionPayload) {
    val connection = playerConnection
    if (connection == null) {
      Timber.tag(TAG).w("Cannot sync playback - no player connection")
      return
    }
    val player = connection.player
    val transport=action.action in setOf(PlaybackActions.PLAY,PlaybackActions.PAUSE,PlaybackActions.SEEK,PlaybackActions.CHANGE_TRACK)
    if(transport){
      if(!isHost&&!remoteOrder.accept(roomState.value?.hostId.orEmpty(),action.sequence,action.clientTime?:action.serverTime))return
      val id=action.trackId?:action.trackInfo?.id?:roomState.value?.currentTrack?.id
      val track=action.trackInfo?.takeIf {it.id==id}?:roomState.value?.currentTrack?.takeIf {it.id==id}
      if(track!=null&&(player.currentMediaItem?.mediaId!=track.id||bufferingTrackId!=null||action.action==PlaybackActions.CHANGE_TRACK)) {
        val playing=action.isPlaying?:when(action.action){PlaybackActions.PLAY->true;PlaybackActions.PAUSE->false;else->roomState.value?.isPlaying?:player.playWhenReady}
        val position=action.position?:0L
        val stamp=action.serverTime?:action.clientTime?:System.currentTimeMillis()
        requestAuthoritativeTrack(track,playing,TrackSyncPolicy.target(position,playing,stamp,System.currentTimeMillis()),action.queue,action.queueTitle)
        return
      }
    }

    Timber.tag(TAG).d("Handling playback sync: ${action.action}, position: ${action.position}")

    isSyncing = true
    val previousInternalSync = connection.allowInternalSync
    connection.allowInternalSync = true
    if (action.action == PlaybackActions.PLAY) lastSyncedIsPlaying = true
    if (action.action == PlaybackActions.PAUSE) lastSyncedIsPlaying = false

    try {
      when (action.action) {
        PlaybackActions.PLAY -> {
          val basePos = action.position ?: 0L
          val now = System.currentTimeMillis()
          val adjustedPos =
            action.serverTime?.let { serverTime -> basePos + kotlin.math.max(0L, now - serverTime) }
              ?: basePos

          Timber.tag(TAG)
            .d("Guest: PLAY at position $adjustedPos, currently playing=${player.playWhenReady}")

          if (bufferingTrackId != null) {
            pendingSyncState =
              (pendingSyncState
                  ?: SyncStatePayload(
                    currentTrack = roomState.value?.currentTrack,
                    isPlaying = true,
                    position = adjustedPos,
                    lastUpdate = now,
                  ))
                .copy(isPlaying = true, position = adjustedPos, lastUpdate = now)
            applyPendingSyncIfReady()
            return
          }

          val posDiff = kotlin.math.abs(player.currentPosition - adjustedPos)
          val alreadyPlaying = player.playWhenReady

          if (
            alreadyPlaying &&
              posDiff < POSITION_TOLERANCE_MS &&
              (now - lastSyncActionTime) < SYNC_DEBOUNCE_THRESHOLD_MS
          ) {
            Timber.tag(TAG)
              .d("Guest: PLAY debounced - already playing and in sync (diff ${posDiff}ms)")
            return
          }

          if (alreadyPlaying) {
            if (posDiff > PLAYBACK_POSITION_TOLERANCE_MS) {
              Timber.tag(TAG)
                .d(
                  "Guest: PLAY seeking during playback ${player.currentPosition} -> $adjustedPos (diff ${posDiff}ms)",
                )
              connection.seekTo(adjustedPos)
            } else {
              Timber.tag(TAG)
                .d(
                  "Guest: PLAY skipping seek - already playing, drift acceptable (${posDiff}ms < ${PLAYBACK_POSITION_TOLERANCE_MS}ms)",
                )
            }
          } else {

            if (posDiff > POSITION_TOLERANCE_MS) {
              Timber.tag(TAG)
                .d(
                  "Guest: PLAY seeking while paused ${player.currentPosition} -> $adjustedPos (diff ${posDiff}ms)",
                )
              connection.seekTo(adjustedPos)
            }

            Timber.tag(TAG).d("Guest: Starting playback")
            connection.play()
          }
          lastSyncActionTime = now
        }
        PlaybackActions.PAUSE -> {
          val pos = action.position ?: 0L
          val now = System.currentTimeMillis()

          Timber.tag(TAG)
            .d("Guest: PAUSE at position $pos, currently playing=${player.playWhenReady}")

          if (bufferingTrackId != null) {
            pendingSyncState =
              (pendingSyncState
                  ?: SyncStatePayload(
                    currentTrack = roomState.value?.currentTrack,
                    isPlaying = false,
                    position = pos,
                    lastUpdate = now,
                  ))
                .copy(isPlaying = false, position = pos, lastUpdate = now)
            applyPendingSyncIfReady()
            return
          }

          val posDiff = kotlin.math.abs(player.currentPosition - pos)
          val alreadyPaused = !player.playWhenReady

          if (
            alreadyPaused &&
              posDiff < POSITION_TOLERANCE_MS &&
              (now - lastSyncActionTime) < SYNC_DEBOUNCE_THRESHOLD_MS
          ) {
            Timber.tag(TAG)
              .d("Guest: PAUSE debounced - already paused and in sync (diff ${posDiff}ms)")
            return
          }

          if (player.playWhenReady) {
            Timber.tag(TAG).d("Guest: Pausing playback")
            connection.pause()
          }

          if (posDiff > POSITION_TOLERANCE_MS) {
            Timber.tag(TAG)
              .d("Guest: PAUSE seeking ${player.currentPosition} -> $pos (diff ${posDiff}ms)")
            connection.seekTo(pos)
          } else {
            Timber.tag(TAG)
              .d("Guest: PAUSE skipping seek (diff ${posDiff}ms < ${POSITION_TOLERANCE_MS}ms)")
          }
          lastSyncActionTime = now
        }
        PlaybackActions.SEEK -> {
          val pos = action.position ?: 0L
          val now = System.currentTimeMillis()

          if (now - lastSyncActionTime < SYNC_DEBOUNCE_THRESHOLD_MS) {
            Timber.tag(TAG)
              .d("Guest: SEEK debounced (only ${now - lastSyncActionTime}ms since last sync)")
            return
          }

          if (kotlin.math.abs(player.currentPosition - pos) > POSITION_TOLERANCE_MS) {
            Timber.tag(TAG)
              .d(
                "Guest: SEEK to $pos from ${player.currentPosition} (diff > ${POSITION_TOLERANCE_MS}ms)",
              )
            connection.seekTo(pos)
            lastSyncActionTime = now
          } else {
            Timber.tag(TAG).d("Guest: SEEK ignored (position diff < ${POSITION_TOLERANCE_MS}ms)")
          }
        }
        PlaybackActions.CHANGE_TRACK -> {
          action.trackInfo?.let { track ->
            Timber.tag(TAG)
              .d("Guest: CHANGE_TRACK to ${track.title}, queue size=${action.queue?.size}")

            lastSyncActionTime = 0L

            if (action.queue != null && action.queue.isNotEmpty()) {
              val queueTitle = action.queueTitle
              applyPlaybackState(
                currentTrack = track,
                isPlaying = false,
                position = 0,
                queue = action.queue,
                queueTitle = queueTitle,
              )
            } else {

              bufferingTrackId = track.id
              syncToTrack(track, false, 0)
            }
          }
        }
        PlaybackActions.SKIP_NEXT -> {
          Timber.tag(TAG).d("Guest: SKIP_NEXT")
          connection.seekToNext()
        }
        PlaybackActions.SKIP_PREV -> {
          Timber.tag(TAG).d("Guest: SKIP_PREV")
          connection.seekToPrevious()
        }
        PlaybackActions.QUEUE_ADD -> {
          val track = action.trackInfo
          if (track == null) {
            Timber.tag(TAG).w("QUEUE_ADD missing trackInfo")
          } else {
            Timber.tag(TAG)
              .d("Guest: QUEUE_ADD ${track.title}, insertNext=${action.insertNext == true}")
            scope.launch(Dispatchers.IO) {
              YouTube.queue(listOf(track.id))
                .onSuccess { list ->
                  val mediaItem =
                    list
                      .firstOrNull()
                      ?.toMediaMetadata()
                      ?.copy(suggestedBy = track.suggestedBy)
                      ?.toMediaItem()
                  if (mediaItem != null) {
                    launch(Dispatchers.Main) {
                      connection.allowInternalSync = true
                      if (action.insertNext == true) {
                        connection.playNext(mediaItem)
                      } else {
                        connection.addToQueue(mediaItem)
                      }
                      connection.allowInternalSync = false
                    }
                  } else {
                    Timber.tag(TAG).w("QUEUE_ADD failed to resolve media item for ${track.id}")
                  }
                }
                .onFailure { Timber.tag(TAG).e(it, "QUEUE_ADD metadata fetch failed") }
            }
          }
        }
        PlaybackActions.QUEUE_REMOVE -> {
          val removeId = action.trackId
          if (removeId.isNullOrEmpty()) {
            Timber.tag(TAG).w("QUEUE_REMOVE missing trackId")
          } else {

            val startIndex = player.currentMediaItemIndex + 1
            var removeIndex = -1
            val total = player.mediaItemCount
            for (i in startIndex until total) {
              val id = player.getMediaItemAt(i).mediaId
              if (id == removeId) {
                removeIndex = i
                break
              }
            }
            if (removeIndex >= 0) {
              Timber.tag(TAG).d("Guest: QUEUE_REMOVE index=$removeIndex id=$removeId")
              player.removeMediaItem(removeIndex)
            } else {
              Timber.tag(TAG).w("QUEUE_REMOVE id not found in queue: $removeId")
            }
          }
        }
        PlaybackActions.QUEUE_CLEAR -> {
          val currentIndex = player.currentMediaItemIndex
          val count = player.mediaItemCount
          val itemsAfter = count - (currentIndex + 1)
          if (itemsAfter > 0) {
            Timber.tag(TAG).d("Guest: QUEUE_CLEAR removing $itemsAfter items after current")
            player.removeMediaItems(currentIndex + 1, count - (currentIndex + 1))
          }
        }
        PlaybackActions.SET_VOLUME -> {
          applyHostVolumeIfNeeded(action.volume)
        }
        PlaybackActions.SYNC_QUEUE -> {
          val queue = action.queue
          val queueTitle = action.queueTitle
          if (queue != null) {
            Timber.tag(TAG).d("Guest: SYNC_QUEUE size=${queue.size}")

            activeSyncJob?.cancel()

            scope.launch(Dispatchers.Main) {
              if (playerConnection !== connection) return@launch
              val player = connection.player

              val mediaItems = queue.map { track -> track.toMediaMetadata().toMediaItem() }

              val currentId = player.currentMediaItem?.mediaId
              var newIndex = -1
              if (currentId != null) {
                newIndex = mediaItems.indexOfFirst { it.mediaId == currentId }
              }

              val currentPos = player.currentPosition
              val wasPlaying = player.isPlaying

              connection.allowInternalSync = true
              if (newIndex != -1) {
                player.setMediaItems(mediaItems, newIndex, currentPos)
              } else {
                player.setMediaItems(mediaItems)
              }
              connection.allowInternalSync = false

              if (wasPlaying && !player.isPlaying) {
                connection.play()
              }

              try {
                connection.service.queueTitle = queueTitle
              } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to set queue title during SYNC_QUEUE")
              }
            }
          }
        }
      }
    } finally {
      connection.allowInternalSync = previousInternalSync

      if(activeSyncJob?.isActive!=true)isSyncing=false
    }
  }

  private fun handleSyncState(state: SyncStatePayload) {
    val now = System.currentTimeMillis()
    val adjustedPos =
      if (state.isPlaying) {
        state.position + kotlin.math.max(0L, now - state.lastUpdate)
      } else {
        state.position
      }

    Timber.tag(TAG)
      .d(
        "handleSyncState: playing=${state.isPlaying}, pos=${state.position} -> adj=$adjustedPos, track=${state.currentTrack?.id}",
      )

    applyPlaybackState(
      currentTrack = state.currentTrack,
      isPlaying = state.isPlaying,
      position = adjustedPos,
      queue = state.queue,
      bypassBuffer = true,
    )
    applyHostVolumeIfNeeded(state.volume)
  }

  private fun applyPlaybackState(currentTrack:TrackInfo?,isPlaying:Boolean,position:Long,queue:List<TrackInfo>?,queueTitle:String?=null,bypassBuffer:Boolean=false) {
    if(currentTrack!=null){requestAuthoritativeTrack(currentTrack,isPlaying,position,queue,queueTitle);return}
    val connection=playerConnection?:return
    activeSyncJob?.cancel();val generation=++currentTrackGeneration
    pendingSyncState=null;bufferingTrackId=null;bufferCompleteReceivedForTrack=null
    activeSyncJob=scope.launch {
      val previous=connection.allowInternalSync
      try {
        if(generation!=currentTrackGeneration)return@launch
        isSyncing=true;connection.allowInternalSync=true
        connection.player.playWhenReady=false
        if(queue!=null)connection.player.setMediaItems(queue.map {it.toMediaMetadata().toMediaItem()})
        connection.service.queueTitle=queueTitle
      } finally {if(generation==currentTrackGeneration){connection.allowInternalSync=previous;isSyncing=false}}
    }
  }

  private fun syncToTrack(track:TrackInfo,shouldPlay:Boolean,position:Long){
    requestAuthoritativeTrack(track,shouldPlay,position,null,"Listen Together")
  }

  fun connect() {
    Timber.tag(TAG).d("Connecting to server")
    client.connect()
  }

  fun disconnect() {
    Timber.tag(TAG).d("Disconnecting from server")
    cleanup()
    client.disconnect()
  }

  fun createRoom(username: String) {
    Timber.tag(TAG).d("Creating room with username: $username")
    client.createRoom(username)
  }

  fun joinRoom(roomCode: String, username: String) {
    Timber.tag(TAG).d("Joining room $roomCode as $username")
    client.joinRoom(roomCode, username)
  }

  fun leaveRoom() {
    Timber.tag(TAG).d("Leaving room")
    cleanup()
    client.leaveRoom()
  }

  fun approveJoin(userId: String) = client.approveJoin(userId)

  fun rejectJoin(userId: String, reason: String? = null) = client.rejectJoin(userId, reason)

  fun kickUser(userId: String, reason: String? = null) = client.kickUser(userId, reason)

  fun blockUser(username: String) = client.blockUser(username)

  fun unblockUser(username: String) = client.unblockUser(username)

  fun getBlockedUsernames(): Set<String> = blockedUsernames.value

  fun transferHost(newHostId: String) = client.transferHost(newHostId)

  fun updateRoomSettings(allowParticipantControl: Boolean) {
    client.updateRoomSettings(allowParticipantControl)
    refreshSyncCapabilities()
  }

  fun sendTrackChange(metadata: MediaMetadata) {
    if (!canControlMusic || isSyncing) return
    sendTrackChangeInternal(metadata)
  }

  private fun sendTrackChangeInternal(metadata: MediaMetadata) {
    if (!canControlMusic) return

    val durationMs = if (metadata.duration > 0) metadata.duration.toLong() * 1000 else 180000L

    val trackInfo =
      TrackInfo(
        id = metadata.id,
        title = metadata.title,
        artist = metadata.artists.joinToString(", ") { it.name },
        album = metadata.album?.title,
        duration = durationMs,
        thumbnail = metadata.thumbnailUrl,
        suggestedBy = metadata.suggestedBy,
      )

    Timber.tag(TAG).d("Sending track change: ${trackInfo.title}, duration: $durationMs")

    val currentQueue =
      try {
        playerConnection?.queueWindows?.value?.map { it.toTrackInfo() }
      } catch (e: Exception) {
        Timber.tag(TAG).e(e, "Failed to get current queue")
        null
      }
    val currentTitle =
      try {
        playerConnection?.queueTitle?.value
      } catch (e: Exception) {
        Timber.tag(TAG).e(e, "Failed to get current title")
        null
      }

    sendPlaybackActionWithSync {
      client.sendPlaybackAction(
        PlaybackActions.CHANGE_TRACK,
        trackId=metadata.id,
        position=playerConnection?.player?.currentPosition?:0,
        isPlaying=playerConnection?.player?.playWhenReady?:false,
        queueTitle = currentTitle,
        trackInfo = trackInfo,
        queue = currentQueue,
      )
    }
  }

  private fun startQueueSyncObservation() {
    if (queueObserverJob?.isActive == true) return

    Timber.tag(TAG).d("Starting queue sync observation")
    queueObserverJob = scope.launch {
      playerConnection
        ?.queueWindows
        ?.map { windows -> windows.map { it.toTrackInfo() } }
        ?.distinctUntilChanged()
        ?.drop(if (isHost) 0 else 1)
        ?.collectLatest { tracks ->
          if (!canControlMusic || !isInRoom || isSyncing) return@collectLatest

          delay(500)

          Timber.tag(TAG).d("Sending SYNC_QUEUE with ${tracks.size} items")
          val queueTitle =
            try {
              playerConnection?.queueTitle?.value
            } catch (e: Exception) {
              Timber.tag(TAG).e(e, "Failed to get queue title")
              null
            }
          sendPlaybackActionWithSync {
            client.sendPlaybackAction(
              PlaybackActions.SYNC_QUEUE,
              queueTitle = queueTitle,
              queue = tracks,
            )
          }
        }
    }
  }

  private fun startVolumeSyncObservation() {
    if (volumeObserverJob?.isActive == true) return

    Timber.tag(TAG).d("Starting volume sync observation")
    volumeObserverJob = scope.launch {
      playerConnection?.service?.playerVolume?.collectLatest { volume ->
        if (!isHost || !isInRoom || !syncHostVolumeEnabled.value) return@collectLatest

        val normalized = volume.coerceIn(0f, 1f)
        val last = lastSyncedVolume
        if (last != null && kotlin.math.abs(last - normalized) < 0.01f) return@collectLatest

        lastSyncedVolume = normalized
        client.sendPlaybackAction(PlaybackActions.SET_VOLUME, volume = normalized)
      }
    }
  }

  private fun stopVolumeSyncObservation() {
    volumeObserverJob?.cancel()
    volumeObserverJob = null
    lastSyncedVolume = null
  }

  private fun androidx.media3.common.Timeline.Window.toTrackInfo(): TrackInfo {
    val metadata =
      mediaItem.metadata ?: return TrackInfo("unknown", "Unknown", "Unknown", "", 0, "")
    val durationMs = if (metadata.duration > 0) metadata.duration.toLong() * 1000 else 180000L
    return TrackInfo(
      id = metadata.id,
      title = metadata.title,
      artist = metadata.artists.joinToString(", ") { it.name },
      album = metadata.album?.title,
      duration = durationMs,
      thumbnail = metadata.thumbnailUrl,
      suggestedBy = metadata.suggestedBy,
    )
  }

  private fun stopQueueSyncObservation() {
    queueObserverJob?.cancel()
    queueObserverJob = null
  }

  private fun TrackInfo.toMediaMetadata(): MediaMetadata {
    return MediaMetadata(
      id = id,
      title = title,
      artists = listOf(Artist(id = "", name = artist)),
      album = if (album != null) Album(id = "", title = album) else null,
      duration = (duration / 1000).toInt(),
      thumbnailUrl = thumbnail,
      suggestedBy = suggestedBy,
    )
  }

  fun requestSync() {
    if (!isGuestPlaybackRestricted) {
      Timber.tag(TAG)
        .d("requestSync: not applicable (isGuestPlaybackRestricted=$isGuestPlaybackRestricted)")
      return
    }
    Timber.tag(TAG).d("Requesting sync from server")
    client.requestSync()
  }

  fun clearLogs() = client.clearLogs()

  fun suggestTrack(track: TrackInfo) = client.suggestTrack(track)

  fun approveSuggestion(suggestionId: String) {
    if (!isHost) return

    client.approveSuggestion(suggestionId)
  }

  fun rejectSuggestion(suggestionId: String, reason: String? = null) =
    client.rejectSuggestion(suggestionId, reason)

  fun forceReconnect() {
    Timber.tag(TAG).d("Forcing reconnection")
    client.forceReconnect()
  }

  fun getPersistedRoomCode(): String? = client.getPersistedRoomCode()

  fun getSessionAge(): Long = client.getSessionAge()

  private var heartbeatJob: Job? = null

  private fun startHeartbeat() {
    if (heartbeatJob?.isActive == true) return
    heartbeatJob = scope.launch {
      while (heartbeatJob?.isActive == true && isInRoom && isHost) {
        delay(10000L)
        playerConnection?.player?.let { player ->
          if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
            val pos = player.currentPosition
            Timber.tag(TAG).d("Host heartbeat: sending PLAY at pos $pos")
            client.sendPlaybackAction(PlaybackActions.PLAY, position = pos)
          }
        }
      }
    }
    Timber.tag(TAG).d("Host heartbeat started (10s interval)")
  }

  private fun stopHeartbeat() {
    heartbeatJob?.cancel()
    heartbeatJob = null
    Timber.tag(TAG).d("Host heartbeat stopped")
  }

  fun sendChatMessage(message: String, replyTo: RepliedMessage? = null) {
    if (message.isBlank()) return
    client.sendChatMessage(message, replyTo)
  }
}
