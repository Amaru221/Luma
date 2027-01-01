package com.floatingisland.app.events

import android.Manifest
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Icon as PlatformIcon
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.data.SettingsRepository
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.NotificationAction
import com.floatingisland.core.model.TailscaleTransition
import com.floatingisland.core.model.VolumeItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Process-wide graph of the real event sources. Owned by [com.floatingisland.app.FloatingIslandApp].
 *
 *   NotificationListenerService ─┐
 *   MediaSessionSource ──────────┼──▶ AppGraph.events ──▶ IslandOverlayService ──▶ IslandCoordinator
 *   TorchSource ─────────────────┘        │
 *                                         └─▶ AppGraph.status ──▶ Live tab
 */
class AppGraph(private val context: Context) {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _events = MutableSharedFlow<IslandEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<IslandEvent> = _events.asSharedFlow()

    private val _status = MutableStateFlow(LiveStatus())
    val status: StateFlow<LiveStatus> = _status.asStateFlow()

    private val _volume = MutableStateFlow(VolumeItem())
    /** Real system media volume (N12): level 0..1, muted and active output label. */
    val volume: StateFlow<VolumeItem> = _volume.asStateFlow()

    private val _weather = MutableStateFlow<WeatherReading?>(null)
    /** Latest weather reading from the phone's weather app, the weather test, or the Open-Meteo fallback. */
    val weather: StateFlow<WeatherReading?> = _weather.asStateFlow()

    private val _weatherOnline = MutableStateFlow(WeatherOnlineStatus())
    /** Loading/error/last method of the Open-Meteo fallback, for the IP/GPS notices in Home and Live. */
    val weatherOnline: StateFlow<WeatherOnlineStatus> = _weatherOnline.asStateFlow()
    private var weatherRefreshJob: Job? = null

    val settingsRepository = SettingsRepository(context, scope)
    val settings: StateFlow<IslandSettings> = settingsRepository.settings
    fun updateSettings(transform: (IslandSettings) -> IslandSettings) = settingsRepository.update(transform)

    private val grouper = NotificationGrouper()
    private val actionsByKey = HashMap<String, Map<String, PendingIntent>>()
    private val pendingActions = HashMap<String, Map<String, PendingIntent>>()
    private val repliesByKey = HashMap<String, Map<String, ReplyHandle>>()
    private val pendingReplies = HashMap<String, Map<String, ReplyHandle>>()
    private var listener: IslandNotificationListenerService? = null

    /** RemoteInput handle of one reply action: the RemoteInput, the action PendingIntent and its spec. */
    private class ReplyHandle(
        val remoteInput: RemoteInput,
        val actionIntent: PendingIntent,
        val spec: ReplySpec,
    )
    private lateinit var media: MediaSessionSource
    private lateinit var torch: TorchSource
    private lateinit var volumeSource: VolumeSource
    private lateinit var weatherSource: WeatherSource
    private var statusSource: SystemStatusSource? = null
    private var callSource: CallSource? = null
    private var callTicker: Job? = null
    private var callOffhookAt: Long? = null
    private var callRinging = false
    private var callActive = false
    private var callCaller = ""
    private var callNumber = ""
    private var callMuted = false
    private val voipCalls = LinkedHashMap<String, VoipCallState>()
    private val voipCallTickers = HashMap<String, Job>()

    /** Last interruption filter reported by the system (N2: Do Not Disturb gating for notifications). */
    @Volatile
    private var interruptionFilter: Int = NotificationManager.INTERRUPTION_FILTER_UNKNOWN

    /** True while the system Do Not Disturb / priority-only / alarms-only filter is active. */
    fun isDndActive(): Boolean = NotificationRulePolicy.isDndFilter(interruptionFilter)

    /** Snapshot of the current VoIP call notification of one app (parsed from CallStyle/call actions). */
    private class VoipCallState(
        var notificationKey: String,
        var callerName: String,
        var isVideo: Boolean,
        var ringing: Boolean,
        var activeSince: Long?,
        var muted: Boolean,
        var canMute: Boolean,
        val intents: Map<VoipCallAction, PendingIntent>,
    )
    private var started = false
    private val _tailscale = MutableStateFlow(TailscaleState())
    /** Tailscale availability + real VPN state for the pinned control pill and the Live tab. */
    val tailscale: StateFlow<TailscaleState> = _tailscale.asStateFlow()
    private var connectivity: ConnectivityManager? = null
    private var tailscaleCallback: ConnectivityManager.NetworkCallback? = null
    private var tailscalePendingJob: Job? = null
    private var tailscaleInstalled = false
    /** Tailscale's ongoing status notification currently reads "Connected" (fallback VPN identification). */
    private var tailscaleNotifConnected = false

    fun start() {
        if (started) return
        started = true
        _status.value = _status.value.copy(notificationAccess = isListenerEnabled())
        media = MediaSessionSource(
            context = context,
            scope = scope,
            hasAccess = { listener != null },
            onSnapshot = ::onMedia,
        )
        torch = TorchSource(context = context, onChanged = ::onTorch)
        volumeSource = VolumeSource(
            context = context,
            onExternalChange = { item ->
                _volume.value = item
                emit(IslandEvent.VolumeChanged(item))
            },
        )
        weatherSource = WeatherSource(context)
        media.start()
        torch.start()
        volumeSource.start()
        _volume.value = volumeSource.volume.value
        scope.launch {
            volumeSource.volume.collect { _volume.value = it }
        }
        scope.launch {
            weatherSource.weather.collect { reading ->
                if (reading != null) {
                    _weather.value = reading
                    _status.value = _status.value.copy(
                        weatherTemperatureC = reading.temperatureC,
                        weatherCondition = reading.condition,
                        weatherLocation = reading.location,
                        weatherSourceApp = reading.sourceApp,
                        weatherLocationSource = reading.locationSource,
                    )
                    emit(IslandEvent.WeatherChanged(reading))
                }
            }
        }
        scope.launch {
            // Only refresh the Open-Meteo fallback while the weather feature is enabled. Enabling the
            // switch (or an explicit refresh) fetches immediately; background cadence is relaxed to
            // reduce radio/wakeup use.
            while (isActive) {
                if (settings.value.pillWeatherEnabled) fetchWeatherOnline(force = false)
                delay(if (_weatherOnline.value.error) 10 * 60_000L else 60 * 60_000L)
            }
        }
        initCallSource()
        initTailscale()
        initSystemStatus()
        readCurrentInterruptionFilter()
    }

    private fun readCurrentInterruptionFilter() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val filter = runCatching { nm.currentInterruptionFilter }.getOrNull() ?: return
        applyInterruptionFilter(filter, announce = false)
    }

    /**
     * Stores the latest interruption filter and updates [LiveStatus.dndActive]. When [announce] is true
     * and the DND state actually changed, [IslandEvent.DndChanged] is emitted so the overlay can silence
     * or release notification pills (calls and charging are never affected).
     */
    private fun applyInterruptionFilter(filter: Int, announce: Boolean) {
        val wasDnd = NotificationRulePolicy.isDndFilter(interruptionFilter)
        interruptionFilter = filter
        val nowDnd = NotificationRulePolicy.isDndFilter(filter)
        if (_status.value.dndActive != nowDnd) {
            _status.value = _status.value.copy(dndActive = nowDnd)
        }
        if (wasDnd != nowDnd) {
            Log.i("IslandNotify", "DND -> $nowDnd (filter=$filter)")
            if (announce) emit(IslandEvent.DndChanged(nowDnd))
        }
    }

    // ------------------------------------------------------------------------------------------ system status

    /** Watches Wi-Fi, headphones, Bluetooth, airplane mode, DND, location, USB… for status pulses. */
    private fun initSystemStatus() {
        if (statusSource != null) return
        val source = SystemStatusSource(context) { status, on ->
            emit(IslandEvent.SystemStatusChanged(status, on))
        }
        source.start()
        statusSource = source
    }

    /** Called by the notification listener when the interruption filter (DND) changes. */
    fun onInterruptionFilterChanged(filter: Int) {
        statusSource?.onInterruptionFilterChanged(filter)
        applyInterruptionFilter(filter, announce = true)
    }

    // ------------------------------------------------------------------------------------------ tailscale

    private fun initTailscale() {
        tailscaleInstalled = runCatching {
            context.packageManager.getPackageInfo(TAILSCALE_PACKAGE, 0)
            true
        }.getOrDefault(false)
        if (!tailscaleInstalled) {
            publishTailscale(null)
            return
        }
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        connectivity = cm
        if (cm != null && tailscaleCallback == null) {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    publishTailscale(connectivity?.getNetworkCapabilities(network))
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    publishTailscale(caps)
                }

                override fun onLost(network: Network) {
                    publishTailscale(currentCaps())
                }
            }
            runCatching { cm.registerDefaultNetworkCallback(callback) }
                .onSuccess { tailscaleCallback = callback }
                .onFailure { Log.w("IslandTailscale", "registerDefaultNetworkCallback failed", it) }
        }
        publishTailscale(currentCaps())
        // Safety net: refresh the VPN state slowly (the NetworkCallback above handles real transitions;
        // the periodic check only catches VPN notifications/caps missed while the app was idle).
        scope.launch {
            while (isActive) {
                delay(15_000L)
                publishTailscale(currentCaps())
            }
        }
    }

    private fun currentCaps(): NetworkCapabilities? {
        val cm = connectivity ?: return null
        val network = cm.activeNetwork ?: return null
        return cm.getNetworkCapabilities(network)
    }

    /**
     * True when the active default network is a VPN that belongs to Tailscale. Android reports ownerUid = -1
     * for VPN networks, so besides ownerUid (when present) we use two Tailscale fingerprints:
     *  - its MagicDNS link properties (DNS 100.100.100.100 / search domain *.ts.net), and
     *  - its ongoing status notification reading "Connected" (read by our NotificationListenerService).
     */
    private fun isTailscaleVpn(caps: NetworkCapabilities?): Boolean {
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val packages = runCatching { context.packageManager.getPackagesForUid(caps.ownerUid) }.getOrNull()
            if (packages?.any { it == TAILSCALE_PACKAGE } == true) return true
        }
        val cm = connectivity
        val lp = runCatching { cm?.let { it.getLinkProperties(it.activeNetwork) } }.getOrNull()
        if (lp != null) {
            val dns = runCatching { lp.dnsServers.mapNotNull { it.hostAddress } }.getOrDefault(emptyList())
            if (dns.any { it == "100.100.100.100" }) return true
            val domains = lp.domains.orEmpty().lowercase().split(' ', ',')
            if (domains.any { it.endsWith(".ts.net") || it == "ts.net" }) return true
        }
        return tailscaleNotifConnected
    }

    /** Reads Tailscale's ongoing notification title to know whether its VPN service says "Connected". */
    private fun updateTailscaleNotification(sbn: StatusBarNotification) {
        if (sbn.packageName != TAILSCALE_PACKAGE) return
        val title = sbn.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = sbn.notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val label = "$title $text".lowercase()
        val connected = (label.contains("connected") || label.contains("vpn on") || label.contains("tailscale is on")) &&
            !label.contains("not connected") && !label.contains("disconnected") && !label.contains("connecting")
        if (connected != tailscaleNotifConnected) {
            tailscaleNotifConnected = connected
            publishTailscale(currentCaps())
        }
    }

    private fun publishTailscale(caps: NetworkCapabilities?) {
        val connected = isTailscaleVpn(caps)
        val prev = _tailscale.value
        val previousPending = prev.pending
        val pending = TailscaleTransitionPolicy.resolve(previousPending, connected)
        if (previousPending != null && pending == null) {
            // The real VPN state reached the target: end the loading transition.
            tailscalePendingJob?.cancel()
            tailscalePendingJob = null
            Log.i("IslandTailscale", "transition resolved pending=$previousPending connected=$connected")
        }
        val next = TailscaleState(installed = tailscaleInstalled, connected = connected, pending = pending)
        if (prev != next) {
            val vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            Log.i(
                "IslandTailscale",
                "state installed=$tailscaleInstalled vpnTransport=$vpn notif=$tailscaleNotifConnected connected=$connected pending=$pending",
            )
        }
        _tailscale.value = next
        _status.value = _status.value.copy(tailscaleInstalled = next.installed, tailscaleConnected = connected)
        if (prev != next) emit(IslandEvent.TailscaleChanged(next.installed, connected, pending))
    }

    fun toggleTailscale(): Boolean {
        val state = _tailscale.value
        if (state.pending != null) return true
        return if (state.connected) disconnectTailscale() else connectTailscale()
    }

    /** Tailscale automation broadcast: connect the VPN (same intent its Quick Settings tile / Tasker use). */
    fun connectTailscale(): Boolean = sendTailscaleAction(TAILSCALE_ACTION_CONNECT, targetConnected = true)

    fun disconnectTailscale(): Boolean = sendTailscaleAction(TAILSCALE_ACTION_DISCONNECT, targetConnected = false)

    private fun sendTailscaleAction(action: String, targetConnected: Boolean): Boolean {
        if (!tailscaleInstalled) return false
        val current = _tailscale.value
        // Ignore duplicate taps while an action is already waiting for Tailscale's answer.
        if (current.pending != null) return true
        val intent = Intent(action).setComponent(ComponentName(TAILSCALE_PACKAGE, TAILSCALE_RECEIVER))
        val sent = runCatching {
            context.sendBroadcast(intent)
            true
        }.getOrDefault(false)
        if (sent) beginTailscaleTransition(targetConnected)
        return sent
    }

    /** Shows the loading transition until [publishTailscale] sees the target state or the timeout expires. */
    private fun beginTailscaleTransition(targetConnected: Boolean) {
        val current = _tailscale.value
        if (!tailscaleInstalled || current.connected == targetConnected) return
        val pending = TailscaleTransitionPolicy.pendingFor(targetConnected)
        tailscalePendingJob?.cancel()
        _tailscale.value = current.copy(pending = pending)
        Log.i("IslandTailscale", "transition start pending=$pending connected=${current.connected}")
        emit(IslandEvent.TailscaleChanged(current.installed, current.connected, pending))
        tailscalePendingJob = scope.launch {
            delay(TailscaleTransitionPolicy.TIMEOUT_MS)
            val state = _tailscale.value
            if (state.pending == pending) {
                Log.w("IslandTailscale", "transition timeout pending=$pending connected=${state.connected}")
                tailscalePendingJob = null
                _tailscale.value = state.copy(pending = null)
                emit(IslandEvent.TailscaleChanged(state.installed, state.connected, null))
            }
        }
    }

    /** Opens the Tailscale app (login, exit node, detailed state…). */
    fun openTailscale(): Boolean = runCatching {
        val launch = context.packageManager.getLaunchIntentForPackage(TAILSCALE_PACKAGE) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        true
    }.getOrDefault(false)

    // ------------------------------------------------------------------------------------------ calls

    /** (Re)starts the telephony call listener if READ_PHONE_STATE has been granted. Called on start & after grants. */
    fun refreshCallAccess() {
        initCallSource()
    }

    fun hasCallPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

    private fun initCallSource() {
        val granted = hasCallPermission()
        _status.value = _status.value.copy(callPermissionGranted = granted)
        if (!granted) {
            callSource?.stop()
            if (callActive || callRinging) clearCall()
            return
        }
        val source = callSource ?: CallSource(context, ::onTelephonyState).also { callSource = it }
        source.start()
        source.currentState()?.let(::handleCallState)
    }

    private fun onTelephonyState(telephony: TelephonyManager) {
        val state = runCatching { telephony.callState }.getOrNull() ?: return
        handleCallState(state)
    }

    private fun handleCallState(state: Int) {
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                stopCallTicker()
                val (name, number) = callSource?.latestCaller() ?: ("" to "")
                callRinging = true
                callActive = false
                callOffhookAt = null
                callCaller = name
                callNumber = number
                callMuted = false
                publishCallStatus()
                emit(
                    IslandEvent.CallChanged(
                        CallSnapshot(ringing = true, callerName = name, phoneNumber = number, durationMs = 0L, muted = false)
                    )
                )
            }

            TelephonyManager.CALL_STATE_OFFHOOK -> {
                if (callOffhookAt == null) callOffhookAt = SystemClock.elapsedRealtime()
                callActive = true
                callRinging = false
                startCallTicker()
                emitCallSnapshot()
            }

            else -> if (callActive || callRinging || callOffhookAt != null) clearCall()
        }
    }

    private fun clearCall() {
        stopCallTicker()
        callActive = false
        callRinging = false
        callOffhookAt = null
        callCaller = ""
        callNumber = ""
        callMuted = false
        publishCallStatus()
        emit(IslandEvent.CallChanged(null, "call"))
    }

    private fun currentCallDurationMs(): Long {
        val start = callOffhookAt ?: return 0L
        return if (callActive) (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L) else 0L
    }

    private fun emitCallSnapshot() {
        if (!callActive && !callRinging) return
        val muted = callMuted || runCatching {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).isMicrophoneMute
        }.getOrDefault(false)
        callMuted = muted
        val duration = currentCallDurationMs()
        publishCallStatus()
        emit(
            IslandEvent.CallChanged(
                CallSnapshot(
                    ringing = callRinging,
                    callerName = callCaller,
                    phoneNumber = callNumber,
                    durationMs = duration,
                    muted = muted,
                )
            )
        )
    }

    /**
     * Publishes the call state shown in the Live tab: the phone call wins when both a SIM call and a VoIP
     * call (WhatsApp, Telegram) are active, otherwise the VoIP call is reflected (origin/type/mute support).
     */
    private fun publishCallStatus() {
        if (callActive || callRinging) {
            val duration = currentCallDurationMs()
            _status.value = _status.value.copy(
                callPermissionGranted = hasCallPermission(),
                callRinging = callRinging,
                callActive = callActive,
                callCaller = callCaller.ifBlank { callNumber }.ifBlank { if (callRinging) "Llamada entrante" else "Llamada telefónica" },
                callDurationMs = duration,
                callMuted = callMuted,
                callOrigin = CallOrigin.Phone,
                callIsVideo = false,
                callCanMute = true,
            )
            return
        }
        val voip = VoipKits.all.firstNotNullOfOrNull { kit -> voipCalls[kit.callKey]?.let { kit to it } }
        if (voip != null) {
            val (kit, call) = voip
            val duration = currentVoipDurationMs(call)
            _status.value = _status.value.copy(
                callPermissionGranted = hasCallPermission(),
                callRinging = call.ringing,
                callActive = !call.ringing,
                callCaller = call.callerName.ifBlank { if (call.ringing) "Llamada entrante de ${kit.label}" else "Llamada de ${kit.label}" },
                callDurationMs = duration,
                callMuted = call.muted,
                callOrigin = kit.origin,
                callIsVideo = call.isVideo,
                callCanMute = call.canMute,
            )
        } else {
            _status.value = _status.value.copy(
                callPermissionGranted = hasCallPermission(),
                callRinging = false,
                callActive = false,
                callCaller = null,
                callDurationMs = 0L,
                callMuted = false,
                callOrigin = CallOrigin.Phone,
                callIsVideo = false,
                callCanMute = true,
            )
        }
    }

    // -------------------------------------------------------------------------------------- VoIP calls

    private fun currentVoipDurationMs(state: VoipCallState): Long {
        if (state.ringing) return 0L
        val start = state.activeSince ?: return 0L
        return (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L)
    }

    /**
     * Attempts to interpret [sbn] as a VoIP call notification (whatever chat app it belongs to: WhatsApp,
     * Telegram…): CallStyle, category call, full-screen incoming call or call action buttons. Returns true
     * when consumed (it must not become a generic message notification). Ongoing call notifications are
     * recognized too.
     */
    private fun handleVoipCall(sbn: StatusBarNotification): Boolean {
        val kit = VoipKits.forSource(sbn.packageName, sbn.tag) ?: return false
        val notification = sbn.notification
        val extras = notification.extras
        val actions = notification.actions.orEmpty()
        val labels = actions.mapNotNull { it.title?.toString()?.trim()?.takeIf { l -> l.isNotEmpty() } }
        val styleName = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val callPersonName = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable("android.callPerson", android.app.Person::class.java)?.name?.toString()
            } else {
                @Suppress("DEPRECATION")
                (extras.getParcelable("android.callPerson") as? android.app.Person)?.name?.toString()
            }
        }.getOrNull()
        val callTypeIncoming = when {
            !extras.containsKey("android.callType") -> null
            extras.getInt("android.callType", 0) == 1 -> true
            extras.getInt("android.callType", 0) == 2 -> false
            else -> null
        }
        val callIsVideo = if (extras.containsKey("android.callIsVideo")) {
            extras.getBoolean("android.callIsVideo", false)
        } else {
            null
        }
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        // CallStyle notifications keep their real Answer / Decline / Hang up PendingIntents in extras
        // (Notification.EXTRA_ANSWER_INTENT, EXTRA_DECLINE_INTENT, EXTRA_HANG_UP_INTENT). Their action
        // buttons are rendered by SystemUI with null/localized labels, so relying only on action titles
        // left the intents map empty and Answer / Hang up did nothing on real WhatsApp/Signal/Telegram/
        // Discord calls. Read the platform extras first; labelled custom actions are the fallback.
        val extraIntents = LinkedHashMap<VoipCallAction, PendingIntent>()
        callExtraPendingIntent(extras, Notification.EXTRA_ANSWER_INTENT)?.let { extraIntents[VoipCallAction.Answer] = it }
        callExtraPendingIntent(extras, Notification.EXTRA_DECLINE_INTENT)?.let { extraIntents[VoipCallAction.Decline] = it }
        callExtraPendingIntent(extras, Notification.EXTRA_HANG_UP_INTENT)?.let { extraIntents[VoipCallAction.HangUp] = it }
        val draft = kit.parseCall(
            packageName = sbn.packageName,
            tag = sbn.tag,
            category = notification.category,
            styleName = styleName,
            hasFullScreenIntent = notification.fullScreenIntent != null,
            isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0,
            hasReplyRemoteInput = actions.any { it.remoteInputs?.isNotEmpty() == true },
            callTypeIncoming = callTypeIncoming,
            callIsVideo = callIsVideo,
            callPersonName = callPersonName,
            title = title,
            text = text,
            actionLabels = labels,
            hasAnswerIntent = VoipCallAction.Answer in extraIntents,
            hasEndIntent = VoipCallAction.Decline in extraIntents || VoipCallAction.HangUp in extraIntents,
        ) ?: return false

        val intents = LinkedHashMap(extraIntents)
        actions.forEach { action ->
            val canonical = kit.callActionOf(action.title?.toString()) ?: return@forEach
            val intent = action.actionIntent ?: return@forEach
            intents.putIfAbsent(canonical, intent)
        }
        if (draft.ringing && VoipCallAction.Answer !in intents) {
            Log.w("IslandVoip", "ringing ${kit.id} call has no Answer intent (labels=$labels extras=${extraIntents.keys})")
        }

        val existing = voipCalls[kit.callKey]
        val sameNotification = existing?.notificationKey == sbn.key
        val now = SystemClock.elapsedRealtime()
        // Incoming -> active transition (same key or a refreshed key for a non-ringing call) keeps the
        // original off-hook timestamp so the live timer is continuous. A brand new ringing notification
        // replaces the previous state.
        val activeSince: Long? = when {
            !draft.ringing -> existing?.activeSince ?: now
            sameNotification -> existing?.activeSince
            else -> null
        }
        val ringing = activeSince == null
        val previousForCaller = existing?.takeIf { it.notificationKey == sbn.key || !draft.ringing }
        val state = VoipCallState(
            notificationKey = sbn.key,
            callerName = draft.callerName.ifBlank { previousForCaller?.callerName.orEmpty() },
            isVideo = draft.isVideo || previousForCaller?.isVideo == true,
            ringing = ringing,
            activeSince = activeSince,
            muted = kit.mutedHint(labels) ?: previousForCaller?.muted ?: false,
            canMute = VoipCallAction.Mute in intents || VoipCallAction.Unmute in intents,
            intents = intents,
        )
        voipCalls[kit.callKey] = state
        if (ringing) stopVoipCallTicker(kit.callKey) else startVoipCallTicker(kit.callKey)
        publishVoipCall(kit)
        return true
    }

    private fun publishVoipCall(kit: VoipKit) {
        val state = voipCalls[kit.callKey] ?: return
        val duration = currentVoipDurationMs(state)
        publishCallStatus()
        emit(
            IslandEvent.CallChanged(
                CallSnapshot(
                    ringing = state.ringing,
                    callerName = state.callerName,
                    phoneNumber = "",
                    durationMs = duration,
                    muted = state.muted,
                    origin = kit.origin,
                    isVideo = state.isVideo,
                    key = kit.callKey,
                    canMute = state.canMute,
                ),
                key = kit.callKey,
            )
        )
    }

    private fun clearVoipCall(kit: VoipKit) {
        stopVoipCallTicker(kit.callKey)
        if (voipCalls.remove(kit.callKey) == null) return
        publishCallStatus()
        emit(IslandEvent.CallChanged(null, kit.callKey))
    }

    private fun clearAllVoipCalls() {
        VoipKits.all.forEach { kit ->
            stopVoipCallTicker(kit.callKey)
            if (voipCalls.remove(kit.callKey) != null) emit(IslandEvent.CallChanged(null, kit.callKey))
        }
        publishCallStatus()
    }

    private fun startVoipCallTicker(key: String) {
        if (voipCallTickers[key]?.isActive == true) return
        voipCallTickers[key] = scope.launch {
            while (isActive) {
                delay(1_000L)
                val state = voipCalls[key] ?: break
                val kit = VoipKits.forCallKey(key) ?: break
                if (!state.ringing) publishVoipCall(kit) else break
            }
        }
    }

    private fun stopVoipCallTicker(key: String) {
        voipCallTickers.remove(key)?.cancel()
    }

    private fun answerVoipCall(kit: VoipKit): Boolean {
        val state = voipCalls[kit.callKey] ?: return false
        val intent = state.intents[VoipCallAction.Answer] ?: return false
        val ok = sendCallIntent(intent)
        if (ok) {
            state.ringing = false
            if (state.activeSince == null) state.activeSince = SystemClock.elapsedRealtime()
            startVoipCallTicker(kit.callKey)
            publishVoipCall(kit)
        }
        return ok
    }

    private fun endVoipCall(kit: VoipKit): Boolean {
        val state = voipCalls[kit.callKey] ?: return false
        val intent = state.intents[VoipCallAction.HangUp] ?: state.intents[VoipCallAction.Decline]
        val ok = intent != null && sendCallIntent(intent)
        if (ok) clearVoipCall(kit)
        return ok
    }

    private fun toggleVoipCallMute(kit: VoipKit): Boolean {
        val state = voipCalls[kit.callKey] ?: return false
        val primary = if (state.muted) VoipCallAction.Unmute else VoipCallAction.Mute
        val intent = state.intents[primary]
            ?: state.intents[if (state.muted) VoipCallAction.Mute else VoipCallAction.Unmute]
            ?: return state.muted
        val ok = sendCallIntent(intent)
        if (ok) {
            state.muted = !state.muted
            publishVoipCall(kit)
        }
        return state.muted
    }

    private fun callExtraPendingIntent(extras: Bundle, key: String): PendingIntent? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(key, PendingIntent::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(key) as? PendingIntent
        }
    }.getOrNull()

    /**
     * Fires a VoIP call action PendingIntent. On Android 14+ the activity/service launched by the
     * messenger needs the PendingIntent background-activity-start mode allowed; without it answering
     * WhatsApp video/voice calls (which open the call screen) is silently blocked by the system.
     */
    private fun sendCallIntent(intent: PendingIntent): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
            intent.send(context, 0, Intent(), null, null, null, options)
        } else {
            intent.send()
        }
        true
    }.onFailure { Log.w("IslandVoip", "call action send failed", it) }.getOrDefault(false)

    private fun startCallTicker() {
        if (callTicker?.isActive == true) return
        callTicker = scope.launch {
            while (isActive) {
                delay(1_000L)
                if (callActive && !callRinging) emitCallSnapshot() else break
            }
        }
    }

    private fun stopCallTicker() {
        callTicker?.cancel()
        callTicker = null
    }

    /** Answers the ringing call: phone via TelecomManager, or a VoIP app via its Answer action. */
    fun answerCall(key: String = "call"): Boolean {
        VoipKits.forCallKey(key)?.let { return answerVoipCall(it) }
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return false
        return runCatching {
            @Suppress("DEPRECATION")
            telecom.acceptRingingCall()
            true
        }.getOrDefault(false)
    }

    /** Ends the ongoing call: phone via TelecomManager, or a VoIP app via its Decline / Hang up action. */
    fun endCall(key: String = "call"): Boolean {
        VoipKits.forCallKey(key)?.let { return endVoipCall(it) }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return false
        return runCatching { telecom.endCall() }.getOrDefault(false)
    }

    /** Toggles microphone mute: phone via AudioManager, or a VoIP app via its Mute / Unmute action. */
    fun toggleCallMute(key: String = "call"): Boolean {
        VoipKits.forCallKey(key)?.let { return toggleVoipCallMute(it) }
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return callMuted
        val next = !callMuted
        val ok = runCatching {
            @Suppress("DEPRECATION")
            audio.isMicrophoneMute = next
        }.isSuccess
        if (ok) {
            callMuted = next
            emitCallSnapshot()
        }
        return callMuted
    }

    fun isListenerEnabled(): Boolean = runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }.getOrDefault(false)

    /** Called by the Live tab on open so the access pill reflects the settings screen. */
    fun refreshAccess() {
        _status.value = _status.value.copy(notificationAccess = isListenerEnabled())
    }

    /**
     * Refreshes the Open-Meteo fallback. Uses device location (GPS/network) when Luma holds fine or
     * coarse location permission, otherwise a coarse IP lookup. [force] overrides a recent phone-app
     * notification (explicit user refresh / GPS opt-in) and also covers the Luma weather test.
     */
    fun refreshWeatherOnline(force: Boolean = true) {
        if (!::weatherSource.isInitialized) return
        weatherRefreshJob?.cancel()
        weatherRefreshJob = scope.launch { fetchWeatherOnline(force) }
    }

    private suspend fun fetchWeatherOnline(force: Boolean) {
        if (!::weatherSource.isInitialized) return
        _weatherOnline.value = _weatherOnline.value.copy(loading = true, error = false)
        val reading = withContext(Dispatchers.IO) {
            runCatching { WeatherOnline.fetch(context) }.getOrNull()
        }
        if (reading != null) {
            weatherSource.publishOnline(reading, force = force)
            _weatherOnline.value = WeatherOnlineStatus(
                loading = false,
                error = false,
                locationSource = reading.locationSource,
                updatedAtMs = System.currentTimeMillis(),
            )
        } else {
            _weatherOnline.value = _weatherOnline.value.copy(loading = false, error = true)
        }
    }

    /** True when Luma may use device location (GPS/network) instead of the coarse IP lookup. */
    fun hasLocationPermission(): Boolean = WeatherOnline.hasLocationPermission(context)

    /** Opens the phone's weather app (last weather-notification source first); false if none installed. */
    fun openWeatherApp(): Boolean {
        val preferred = _weather.value?.sourcePackage
        return if (::weatherSource.isInitialized) weatherSource.launch(preferred)
        else WeatherSource.openWeatherApp(context, preferred)
    }

    /** Feeds a raw status bar notification (including ongoing weather notifications) to the weather parser. */
    private fun feedWeather(sbn: StatusBarNotification) {
        if (!::weatherSource.isInitialized) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val shortText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString(" ") { it?.toString().orEmpty() }?.trim().orEmpty()
        weatherSource.onNotification(
            packageName = sbn.packageName,
            tag = sbn.tag,
            title = title,
            text = shortText,
            bigText = bigText,
            lines = lines,
            appLabel = appLabelFor(sbn.packageName),
            postTimeMs = sbn.postTime,
        )
    }

    // ------------------------------------------------------------------------------------------ media

    private fun onMedia(snapshot: MediaSnapshot?) {
        _status.value = _status.value.copy(
            mediaTitle = snapshot?.title,
            mediaArtist = snapshot?.artist,
            mediaPlaying = snapshot?.isPlaying == true,
        )
        emit(if (snapshot == null) IslandEvent.MediaGone else IslandEvent.MediaChanged(snapshot))
    }

    // ------------------------------------------------------------------------------------------ media controls

    fun mediaTogglePlayPause() {
        if (::media.isInitialized) media.togglePlayPause()
    }

    fun mediaSkipNext() {
        if (::media.isInitialized) media.skipNext()
    }

    fun mediaSkipPrevious() {
        if (::media.isInitialized) media.skipPrevious()
    }

    fun mediaSeekTo(positionMs: Long) {
        if (::media.isInitialized) media.seekTo(positionMs)
    }

    fun mediaToggleShuffle() {
        if (::media.isInitialized) media.toggleShuffle()
    }

    fun mediaCycleRepeat() {
        if (::media.isInitialized) media.cycleRepeat()
    }

    // ------------------------------------------------------------------------------------------ torch

    private fun torchSupportsBrightness(): Boolean = ::torch.isInitialized && torch.supportsBrightness()

    private fun onTorch(available: Boolean, on: Boolean, brightness: Float) {
        _status.value = _status.value.copy(
            torchAvailable = available,
            torchOn = on,
            torchBrightness = if (available) brightness.coerceIn(0.05f, 1f) else 1f,
            torchBrightnessSupported = torchSupportsBrightness(),
        )
        if (available) {
            emit(IslandEvent.TorchChanged(available = true, on = on, brightness = brightness, brightnessSupported = torchSupportsBrightness()))
        }
    }

    /** Real torch toggle used by the Flashlight card and Quick controls tile (false when unavailable). */
    fun toggleTorch(): Boolean {
        if (!::torch.isInitialized) return false
        val s = _status.value
        val target = !s.torchOn
        val ok = torch.setTorch(target, s.torchBrightness)
        if (ok) {
            _status.value = s.copy(torchOn = target)
            emit(
                IslandEvent.TorchChanged(
                    available = true, on = target, brightness = s.torchBrightness,
                    brightnessSupported = torchSupportsBrightness(),
                )
            )
        }
        return ok
    }

    /** Real torch brightness (0..1) used by the Flashlight card slider; applies live when the torch is on. */
    fun setTorchBrightness(level: Float): Boolean {
        if (!::torch.isInitialized) return false
        val s = _status.value
        if (!s.torchAvailable) return false
        val brightness = level.coerceIn(0.05f, 1f)
        val ok = if (s.torchOn) torch.setTorch(true, brightness) else true
        if (ok) {
            _status.value = s.copy(torchBrightness = brightness)
            emit(
                IslandEvent.TorchChanged(
                    available = true, on = s.torchOn, brightness = brightness,
                    brightnessSupported = torchSupportsBrightness(),
                )
            )
        }
        return ok
    }

    // ------------------------------------------------------------------------------------------ recorder

    private var recorder: android.media.MediaRecorder? = null
    private var recorderFile: java.io.File? = null
    private var recorderPaused = false

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /**
     * Starts a real AAC recording (MPEG-4 container) into app-private storage for the drawer's Recorder
     * tool widget. Returns false when the microphone permission is missing or MediaRecorder cannot start
     * (e.g. the hardware is busy), so the overlay can report it honestly instead of faking a recording.
     */
    @Suppress("DEPRECATION")
    fun startRecording(): Boolean {
        if (recorder != null) return true
        if (!hasMicPermission()) return false
        val dir = (context.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC) ?: context.filesDir)
            .resolve("recordings")
            .also { runCatching { it.mkdirs() } }
        val file = java.io.File(dir, "recording_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.media.MediaRecorder(context)
        } else {
            android.media.MediaRecorder()
        }
        return try {
            r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(128_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recorderFile = file
            recorderPaused = false
            true
        } catch (t: Throwable) {
            Log.w("IslandRecorder", "startRecording failed", t)
            runCatching { r.release() }
            runCatching { file.delete() }
            false
        }
    }

    fun pauseRecording(): Boolean {
        val r = recorder ?: return false
        if (recorderPaused) return true
        return try {
            r.pause()
            recorderPaused = true
            true
        } catch (t: Throwable) {
            Log.w("IslandRecorder", "pauseRecording failed", t)
            false
        }
    }

    fun resumeRecording(): Boolean {
        val r = recorder ?: return false
        if (!recorderPaused) return true
        return try {
            r.resume()
            recorderPaused = false
            true
        } catch (t: Throwable) {
            Log.w("IslandRecorder", "resumeRecording failed", t)
            false
        }
    }

    /** Stops an active recording and returns the saved file (null when nothing usable was recorded). */
    fun stopRecording(): java.io.File? {
        val r = recorder ?: return null
        val file = recorderFile
        var saved: java.io.File? = null
        try {
            r.stop()
            saved = file
        } catch (t: Throwable) {
            Log.w("IslandRecorder", "stopRecording failed", t)
            runCatching { file?.delete() }
        } finally {
            runCatching { r.reset() }
            runCatching { r.release() }
            recorder = null
            recorderFile = null
            recorderPaused = false
        }
        return saved
    }

    /** Releases an active recorder without emitting anything (session stop). */
    fun releaseRecorder() {
        val r = recorder ?: return
        runCatching { r.stop() }
        runCatching { r.reset() }
        runCatching { r.release() }
        recorder = null
        recorderFile = null
        recorderPaused = false
    }

    // ------------------------------------------------------------------------------------------ volume

    /** Sets the system media volume from a 0..1 slider value; returns the resulting real state. */
    fun setVolumeLevel(level: Float): VolumeItem {
        if (!::volumeSource.isInitialized) return _volume.value
        return volumeSource.setLevel(level).also { _volume.value = it }
    }

    /** Toggles the system media stream mute (index 0 <-> last audible index); returns the real state. */
    fun toggleVolumeMute(): VolumeItem {
        if (!::volumeSource.isInitialized) return _volume.value
        return volumeSource.toggleMute().also { _volume.value = it }
    }

    // ------------------------------------------------------------------------------------------ notifications

    fun onListenerConnected(service: IslandNotificationListenerService) {
        listener = service
        _status.value = _status.value.copy(
            notificationAccess = isListenerEnabled(),
            notificationListenerConnected = true,
        )
        // Read the current DND state before emitting the active groups so resync is filtered correctly.
        runCatching { service.currentInterruptionFilter }.getOrNull()?.let {
            applyInterruptionFilter(it, announce = false)
        }
        val active = runCatching { service.activeNotifications }.getOrNull().orEmpty()
        grouper.clear()
        actionsByKey.clear()
        pendingActions.clear()
        repliesByKey.clear()
        pendingReplies.clear()
        clearAllVoipCalls()
        val groups = LinkedHashMap<String, NotificationGroup>()
        for (sbn in active) {
            updateTailscaleNotification(sbn)
            feedWeather(sbn)
            if (handleVoipCall(sbn)) continue
            val mapped = mapNotification(sbn) ?: continue
            groups[mapped.packageName] = grouper.onPosted(mapped)
        }
        groups.values.forEach { group ->
            pendingActions["notification:${group.packageName}"] = actionsByKey[group.latest.key].orEmpty()
            pendingReplies["notification:${group.packageName}"] = repliesByKey[group.latest.key].orEmpty()
            emit(IslandEvent.NotificationGroupChanged(group, isNewPost = false))
        }
        media.emitCurrent()
    }

    fun onListenerDisconnected() {
        listener = null
        tailscaleNotifConnected = false
        publishTailscale(currentCaps())
        val hadGroups = grouper.snapshot()
        grouper.clear()
        actionsByKey.clear()
        pendingActions.clear()
        repliesByKey.clear()
        pendingReplies.clear()
        clearAllVoipCalls()
        hadGroups.forEach { emit(IslandEvent.NotificationGroupRemoved(it.packageName)) }
        _status.value = _status.value.copy(
            notificationAccess = isListenerEnabled(),
            notificationListenerConnected = false,
        )
        media.emitGone()
    }

    fun onNotificationPosted(sbn: StatusBarNotification) {
        updateTailscaleNotification(sbn)
        feedWeather(sbn)
        // VoIP calls (WhatsApp, Telegram…) have their own CallItem pill/card; they never become message cards.
        if (handleVoipCall(sbn)) return
        val mapped = mapNotification(sbn) ?: return
        val group = grouper.onPosted(mapped)
        val groupKey = "notification:${mapped.packageName}"
        pendingActions[groupKey] = actionsByKey[group.latest.key].orEmpty()
        pendingReplies[groupKey] = repliesByKey[group.latest.key].orEmpty()
        _status.value = _status.value.copy(
            notificationsSeen = _status.value.notificationsSeen + 1,
            lastNotificationApp = mapped.appLabel,
        )
        emit(IslandEvent.NotificationGroupChanged(group, isNewPost = true))
    }

    fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == TAILSCALE_PACKAGE && tailscaleNotifConnected) {
            tailscaleNotifConnected = false
            publishTailscale(currentCaps())
        }
        VoipKits.all.forEach { kit ->
            if (voipCalls[kit.callKey]?.notificationKey == sbn.key) clearVoipCall(kit)
        }
        val removed = grouper.onRemoved(sbn.key) ?: return
        actionsByKey.remove(sbn.key)
        repliesByKey.remove(sbn.key)
        val groupKey = "notification:${removed.packageName}"
        val remaining = removed.remaining
        if (remaining == null) {
            pendingActions.remove(groupKey)
            pendingReplies.remove(groupKey)
            emit(IslandEvent.NotificationGroupRemoved(removed.packageName))
        } else {
            pendingActions[groupKey] = actionsByKey[remaining.latest.key].orEmpty()
            pendingReplies[groupKey] = repliesByKey[remaining.latest.key].orEmpty()
            emit(IslandEvent.NotificationGroupChanged(remaining, isNewPost = false))
        }
    }

    /** True when at least one mapped notification of [packageName] is active. */
    fun hasActiveGroup(packageName: String): Boolean = grouper.activeKeys(packageName).isNotEmpty()

    /** Executes a direct notification action (already-resolved PendingIntent) or the virtual "__dismiss". */
    fun performNotificationAction(packageName: String, actionId: String) {
        if (actionId == DISMISS_ACTION) {
            dismissNotificationGroup(packageName)
            return
        }
        val intent = pendingActions["notification:$packageName"]?.get(actionId) ?: return
        runCatching { intent.send() }
    }

    fun dismissNotificationGroup(packageName: String) {
        val service = listener ?: return
        grouper.activeKeys(packageName).forEach { key ->
            runCatching { service.cancelNotification(key) }
        }
    }

    // ------------------------------------------------------------------------------------------ inline reply

    /** RemoteInput metadata (result key, hint, choices) of a visible reply action, or null. */
    fun replySpec(packageName: String, actionId: String): ReplySpec? =
        pendingReplies["notification:$packageName"]?.get(actionId)?.spec

    /**
     * Sends an inline RemoteInput reply for [actionId] of the latest notification of [packageName]:
     * the sanitized [text] is placed under the action's result key, wrapped with
     * `RemoteInput.addResultsToIntent` and delivered through the action's PendingIntent. Emits
     * [IslandEvent.ReplyFinished] so the overlay can confirm (or report failure) with a pulse.
     */
    fun sendReply(packageName: String, actionId: String, text: String): Boolean {
        val handle = pendingReplies["notification:$packageName"]?.get(actionId)
        val results = handle?.let { ReplyKit.buildResults(it.spec, text) }
        if (handle == null || results == null) {
            emit(IslandEvent.ReplyFinished(packageName, success = false))
            return false
        }
        val resultIntent = Intent().apply {
            val bundle = Bundle()
            results.forEach { (key, value) -> bundle.putCharSequence(key, value) }
            RemoteInput.addResultsToIntent(arrayOf(handle.remoteInput), this, bundle)
        }
        val ok = runCatching { handle.actionIntent.send(context, 0, resultIntent) }.isSuccess
        emit(IslandEvent.ReplyFinished(packageName, ok))
        return ok
    }

    /** Clears the last test reply when a new inline-reply test notification is posted (Live tab). */
    fun onTestReplyPosted() {
        _status.value = _status.value.copy(lastReply = null)
    }

    /** Called by [ReplyTestReceiver] when a RemoteInput reply to the test notification arrives. */
    fun onTestReplyReceived(text: String) {
        _status.value = _status.value.copy(lastReply = text)
    }

    /** Clears the last captured WhatsApp test reply when a new WhatsApp test message is posted. */
    fun onWhatsAppTestPosted() {
        _status.value = _status.value.copy(lastWhatsAppReply = null)
    }

    /** Called by [WhatsAppTestReceiver] when a RemoteInput reply to the WhatsApp message test arrives. */
    fun onWhatsAppReplyReceived(text: String) {
        _status.value = _status.value.copy(lastWhatsAppReply = text)
    }

    /** Clears the last captured Telegram test reply when a new Telegram test message is posted. */
    fun onTelegramTestPosted() {
        _status.value = _status.value.copy(lastTelegramReply = null)
    }

    /** Called by [TelegramTestReceiver] when a RemoteInput reply to the Telegram message test arrives. */
    fun onTelegramReplyReceived(text: String) {
        _status.value = _status.value.copy(lastTelegramReply = text)
    }

    /** Clears the last captured Signal test reply when a new Signal test message is posted. */
    fun onSignalTestPosted() {
        _status.value = _status.value.copy(lastSignalReply = null)
    }

    /** Called by [SignalTestReceiver] when a RemoteInput reply to the Signal message test arrives. */
    fun onSignalReplyReceived(text: String) {
        _status.value = _status.value.copy(lastSignalReply = text)
    }

    /** Clears the last captured Discord test reply when a new Discord test message is posted. */
    fun onDiscordTestPosted() {
        _status.value = _status.value.copy(lastDiscordReply = null)
    }

    /** Called by [DiscordTestReceiver] when a RemoteInput reply to the Discord message test arrives. */
    fun onDiscordReplyReceived(text: String) {
        _status.value = _status.value.copy(lastDiscordReply = text)
    }

    /** Clears the last captured X test reply when a new X test notification is posted. */
    fun onXTestPosted() {
        _status.value = _status.value.copy(lastXReply = null)
    }

    /** Called by [XTestReceiver] when a RemoteInput reply to the X test notification arrives. */
    fun onXReplyReceived(text: String) {
        _status.value = _status.value.copy(lastXReply = text)
    }

    /** Clears the last captured Instagram test reply when a new Instagram test notification is posted. */
    fun onInstagramTestPosted() {
        _status.value = _status.value.copy(lastInstagramReply = null)
    }

    /** Called by [InstagramTestReceiver] when a RemoteInput reply to the Instagram test notification arrives. */
    fun onInstagramReplyReceived(text: String) {
        _status.value = _status.value.copy(lastInstagramReply = text)
    }

    fun onThreadsTestPosted() {
        _status.value = _status.value.copy(lastThreadsReply = null)
    }

    fun onThreadsReplyReceived(text: String) {
        _status.value = _status.value.copy(lastThreadsReply = text)
    }

    fun onFacebookTestPosted() {
        _status.value = _status.value.copy(lastFacebookReply = null)
    }

    fun onFacebookReplyReceived(text: String) {
        _status.value = _status.value.copy(lastFacebookReply = text)
    }

    fun onTikTokTestPosted() {
        _status.value = _status.value.copy(lastTikTokReply = null)
    }

    fun onTikTokReplyReceived(text: String) {
        _status.value = _status.value.copy(lastTikTokReply = text)
    }

    fun onLinkedInTestPosted() {
        _status.value = _status.value.copy(lastLinkedInReply = null)
    }

    fun onLinkedInReplyReceived(text: String) {
        _status.value = _status.value.copy(lastLinkedInReply = text)
    }

    fun onRedditTestPosted() {
        _status.value = _status.value.copy(lastRedditReply = null)
    }

    fun onRedditReplyReceived(text: String) {
        _status.value = _status.value.copy(lastRedditReply = text)
    }

    fun onPinterestTestPosted() {
        _status.value = _status.value.copy(lastPinterestReply = null)
    }

    fun onPinterestReplyReceived(text: String) {
        _status.value = _status.value.copy(lastPinterestReply = text)
    }

    fun onBlueskyTestPosted() {
        _status.value = _status.value.copy(lastBlueskyReply = null)
    }

    fun onBlueskyReplyReceived(text: String) {
        _status.value = _status.value.copy(lastBlueskyReply = text)
    }

    fun onMastodonTestPosted() {
        _status.value = _status.value.copy(lastMastodonReply = null)
    }

    fun onMastodonReplyReceived(text: String) {
        _status.value = _status.value.copy(lastMastodonReply = text)
    }

    /**
     * Filters and maps a status bar notification. Returns null for notifications the island must ignore:
     * our own app, ongoing/foreground service, group summaries, transport/media-style notifications (media
     * has its own card) and notifications with neither title nor text.
     */
    private fun mapNotification(sbn: StatusBarNotification): GroupedNotification? {
        val rawPackage = sbn.packageName
        val ownPackage = rawPackage == context.packageName
        // Our own notifications are ignored, except the explicit inline-reply test notification (N1)
        // and the chat/social test notifications (tagged so they ride the real app path).
        val chatKit = VoipKits.forSource(rawPackage, sbn.tag)
        val socialKit = SocialKits.forSource(rawPackage, sbn.tag)
        if (ownPackage && sbn.tag != ReplyTest.TAG && chatKit == null && socialKit == null) return null
        val packageName = chatKit?.virtualPackageFor(rawPackage, sbn.tag)
            ?: socialKit?.virtualPackageFor(rawPackage, sbn.tag)
            ?: rawPackage
        if (sbn.isOngoing) return null
        val notification = sbn.notification
        val flags = notification.flags
        if (flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE or Notification.FLAG_GROUP_SUMMARY) != 0) return null
        if (notification.category == Notification.CATEGORY_TRANSPORT) return null
        val extras = notification.extras
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return null

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val shortText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val linesText = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString(" ") { it.toString().trim() }
            ?.trim()
        // Prefer the richest representation (BigText / inbox lines) when it carries more than the short text.
        val text = listOfNotNull(
            shortText?.takeIf { it.isNotEmpty() },
            bigText?.takeIf { it.isNotEmpty() },
            linesText?.takeIf { it.isNotEmpty() },
        ).maxByOrNull { it.length }.orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null

        var appLabel = appLabelFor(packageName)
        var accent = ArtworkPalette.accentForPackage(packageName)
        var displayTitle = title.ifEmpty { appLabel }
        var displayText = text.ifEmpty { "Nueva notificación" }
        var contactPhotoId: String? = null

        if (chatKit != null || socialKit != null) {
            // WhatsApp / Telegram / Signal / Discord / X / Instagram: brand identity, sender / group from
            // MessagingStyle (when the app provides it) and the latest message/notification text. The reply
            // RemoteInput action keeps flowing through ReplyKit below.
            appLabel = chatKit?.appLabel(packageName) ?: socialKit?.appLabel(packageName) ?: appLabel
            accent = chatKit?.accent ?: socialKit?.accent ?: accent
            var conversationTitle: String? = null
            var latestMessage: String? = null
            var latestSender: String? = null
            // MessagingStyle stores its conversation title and messages as plain extras; reading them
            // directly avoids the hidden extractMessagingStyleFromNotification() helper.
            conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
            val rawMessages: Array<out Bundle>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.mapNotNull { it as? Bundle }?.toTypedArray()
            }
            val latest = rawMessages?.lastOrNull()
            var senderIcon: PlatformIcon? = null
            if (latest != null) {
                latestMessage = latest.getCharSequence("text")?.toString()?.trim()
                val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    latest.getParcelable("sender_person", android.app.Person::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    latest.getParcelable("sender_person") as? android.app.Person
                }
                latestSender = (person?.name ?: latest.getCharSequence("sender"))?.toString()?.trim()
                senderIcon = person?.icon
            }
            // Contact photo: MessagingStyle sender Person icon first, then the notification's large icon.
            contactPhotoId = storeContactPhoto("contact:${sbn.key}", senderIcon ?: notification.getLargeIcon())
            displayTitle = when {
                chatKit != null -> chatKit.messageSender(conversationTitle, title, latestSender, fallback = appLabel)
                socialKit != null -> socialKit.messageSender(conversationTitle, title, latestSender, fallback = appLabel)
                else -> displayTitle
            }
            displayText = when {
                chatKit != null -> chatKit.messageText(latestMessage, bigText, shortText, linesText)
                socialKit != null -> socialKit.messageText(latestMessage, bigText, shortText, linesText)
                else -> displayText
            }
        }

        // Plan the visible actions: a RemoteInput reply action first (primary), then direct actions.
        val candidates = ArrayList<ActionCandidate>()
        notification.actions?.forEachIndexed { index, action ->
            val label = action.title?.toString()?.trim().orEmpty()
            val remoteInputs = action.remoteInputs
            val remote = remoteInputs?.firstOrNull { it.resultKey != null }
            val replySpec = if (remoteInputs?.isNotEmpty() == true && remote != null) {
                ReplySpec(
                    resultKey = remote.resultKey,
                    hint = remote.label?.toString()?.takeIf { it.isNotBlank() },
                    choices = remote.choices?.mapNotNull { it?.toString() }?.filter { it.isNotBlank() }.orEmpty(),
                    allowFreeFormInput = remote.allowFreeFormInput,
                )
            } else {
                null
            }
            candidates.add(
                ActionCandidate(
                    index = index,
                    label = label,
                    hasDirectIntent = action.actionIntent != null,
                    reply = replySpec,
                )
            )
        }
        val plan = ReplyKit.planActions(candidates)
        val visibleActions = ArrayList<NotificationAction>()
        val intents = LinkedHashMap<String, PendingIntent>()
        val replies = LinkedHashMap<String, ReplyHandle>()
        for (planned in plan.visible) {
            visibleActions.add(NotificationAction(planned.id, planned.label, isReply = planned.isReply))
            val index = planned.index ?: continue
            val action = notification.actions?.getOrNull(index) ?: continue
            val intent = action.actionIntent ?: continue
            if (planned.isReply) {
                val spec = candidates.firstOrNull { it.index == index }?.reply ?: continue
                val remote = action.remoteInputs?.firstOrNull { it.resultKey == spec.resultKey } ?: continue
                replies[planned.id] = ReplyHandle(remote, intent, spec)
            } else {
                intents[planned.id] = intent
            }
        }
        actionsByKey[sbn.key] = intents
        repliesByKey[sbn.key] = replies

        return GroupedNotification(
            key = sbn.key,
            packageName = packageName,
            appLabel = appLabel,
            title = displayTitle,
            text = displayText,
            postedAt = sbn.postTime,
            accent = accent,
            actions = visibleActions,
            avatarPhotoId = contactPhotoId,
        )
    }

    /** Rasterizes a notification/Person icon into the in-memory artwork store for the contact photo option. */
    private fun storeContactPhoto(id: String, icon: PlatformIcon?): String? {
        if (icon == null) return null
        val bitmap = runCatching {
            val drawable = icon.loadDrawable(context) ?: return null
            val size = 96
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            out
        }.getOrNull() ?: return null
        IslandArtworkStore.put(id, bitmap)
        return id
    }

    private fun appLabelFor(packageName: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrElse {
        packageName.substringAfterLast('.').replaceFirstChar { ch -> ch.uppercase() }
    }

    // ------------------------------------------------------------------------------------------ plumbing

    /**
     * Re-emits the current snapshot of every source. Called by the overlay when it starts so already active
     * notifications / media / torch show up without waiting for the next change.
     */
    fun resync() {
        scope.launch {
            grouper.snapshot().forEach { group ->
                emit(IslandEvent.NotificationGroupChanged(group, isNewPost = false))
            }
            if (::media.isInitialized) media.emitCurrent()
            if (::volumeSource.isInitialized) volumeSource.refreshFromSystem(external = false)
            _weather.value?.let { emit(IslandEvent.WeatherChanged(it)) }
            val s = _status.value
            if (s.torchAvailable && s.torchOn) {
                emit(
                    IslandEvent.TorchChanged(
                        available = true, on = true, brightness = s.torchBrightness,
                        brightnessSupported = torchSupportsBrightness(),
                    )
                )
            }
            if (callActive || callRinging) emitCallSnapshot()
            voipCalls.keys.toList().forEach { key -> VoipKits.forCallKey(key)?.let { publishVoipCall(it) } }
            // Always re-emit the Tailscale control state so toggling its switch / resync brings the pill back.
            val ts = _tailscale.value
            emit(IslandEvent.TailscaleChanged(ts.installed, ts.connected, ts.pending))
        }
    }

    private fun emit(event: IslandEvent) {
        _events.tryEmit(event)
    }

    companion object {
        const val DISMISS_ACTION = ReplyKit.DISMISS_ID
        const val TAILSCALE_PACKAGE = "com.tailscale.ipn"
        const val TAILSCALE_RECEIVER = "com.tailscale.ipn.IPNReceiver"
        const val TAILSCALE_ACTION_CONNECT = "com.tailscale.ipn.CONNECT_VPN"
        const val TAILSCALE_ACTION_DISCONNECT = "com.tailscale.ipn.DISCONNECT_VPN"
    }
}
