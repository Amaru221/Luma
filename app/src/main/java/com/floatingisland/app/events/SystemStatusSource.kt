package com.floatingisland.app.events

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.usb.UsbManager
import android.location.LocationManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.floatingisland.app.data.IconSlot
import com.floatingisland.core.model.TickSlot

/** System states that produce a compact status pulse (icon on one wing, animated tick on the other). */
enum class SystemStatus {
    Wifi,
    Headphones,
    Bluetooth,
    Airplane,
    Dnd,
    Location,
    Usb,
    Hotspot,
    Nfc,
    PowerSave,
    Silent,
    Vibrate,
    MobileData,
}

/** Spanish label of each status pulse, used by the Home checkboxes that choose which ones are shown. */
val SystemStatus.label: String
    get() = when (this) {
        SystemStatus.Wifi -> "Wi‑Fi"
        SystemStatus.Headphones -> "Auriculares"
        SystemStatus.Bluetooth -> "Bluetooth"
        SystemStatus.Airplane -> "Modo avión"
        SystemStatus.Dnd -> "No molestar"
        SystemStatus.Location -> "Ubicación (GPS)"
        SystemStatus.Usb -> "USB"
        SystemStatus.Hotspot -> "Punto de acceso"
        SystemStatus.Nfc -> "NFC"
        SystemStatus.PowerSave -> "Ahorro de batería"
        SystemStatus.Silent -> "Modo silencio"
        SystemStatus.Vibrate -> "Modo vibración"
        SystemStatus.MobileData -> "Datos móviles"
    }

/**
 * Customizable icon slot of each status pulse (the glyph the user picked in the icon editor). The Home
 * switches use it to show the real icon of every status next to its switch, exactly like the other
 * feature switches.
 */
val SystemStatus.iconSlot: IconSlot
    get() = when (this) {
        SystemStatus.Wifi -> IconSlot.Wifi
        SystemStatus.Headphones -> IconSlot.Headphones
        SystemStatus.Bluetooth -> IconSlot.Bluetooth
        SystemStatus.Airplane -> IconSlot.Airplane
        SystemStatus.Dnd -> IconSlot.Dnd
        SystemStatus.Location -> IconSlot.Location
        SystemStatus.Usb -> IconSlot.Usb
        SystemStatus.Hotspot -> IconSlot.Hotspot
        SystemStatus.Nfc -> IconSlot.Nfc
        SystemStatus.PowerSave -> IconSlot.PowerSave
        SystemStatus.Silent -> IconSlot.Silent
        SystemStatus.Vibrate -> IconSlot.Vibrate
        SystemStatus.MobileData -> IconSlot.MobileData
    }

/** Independent right-hand tick owner of each status pulse (per-pill tick customization). */
val SystemStatus.tickSlot: TickSlot
    get() = when (this) {
        SystemStatus.Wifi -> TickSlot.Wifi
        SystemStatus.Headphones -> TickSlot.Headphones
        SystemStatus.Bluetooth -> TickSlot.Bluetooth
        SystemStatus.Airplane -> TickSlot.Airplane
        SystemStatus.Dnd -> TickSlot.Dnd
        SystemStatus.Location -> TickSlot.Location
        SystemStatus.Usb -> TickSlot.Usb
        SystemStatus.Hotspot -> TickSlot.Hotspot
        SystemStatus.Nfc -> TickSlot.Nfc
        SystemStatus.PowerSave -> TickSlot.PowerSave
        SystemStatus.Silent -> TickSlot.Silent
        SystemStatus.Vibrate -> TickSlot.Vibrate
        SystemStatus.MobileData -> TickSlot.MobileData
    }

/**
 * Watches cheap, permission-free system signals (connectivity callbacks, audio-device callbacks,
 * protected broadcasts and two Settings.Global keys) and reports real state transitions as
 * `(SystemStatus, on)`. The very first value observed for each status is the baseline: it is recorded
 * silently so starting the overlay never fires a burst of pulses for the state the phone already had.
 *
 * Everything is registered dynamically and wrapped in runCatching: a missing service (no NFC, no
 * telephony radio…) simply disables that one signal.
 */
class SystemStatusSource(
    private val context: Context,
    private val onStatus: (SystemStatus, Boolean) -> Unit,
) {
    private val last = HashMap<SystemStatus, Boolean>()
    private val handler = Handler(Looper.getMainLooper())
    private val receivers = ArrayList<BroadcastReceiver>()
    private val filters = ArrayList<IntentFilter>()
    private var started = false

    private var wifiCallback: ConnectivityManager.NetworkCallback? = null
    private var audioCallback: AudioDeviceCallback? = null
    private var mobileDataObserver: ContentObserver? = null
    private val wifiNetworks = HashSet<Network>()

    /** Records [on] for [status]; emits only when it differs from the previous (non-baseline) value. */
    private fun update(status: SystemStatus, on: Boolean) {
        val prev = last[status]
        if (prev == null) {
            last[status] = on
            return
        }
        if (prev == on) return
        last[status] = on
        Log.i(TAG, "${status.name} -> $on")
        runCatching { onStatus(status, on) }
    }

    private fun baseline(status: SystemStatus, on: Boolean) {
        last[status] = on
    }

    fun start() {
        if (started) return
        started = true
        runCatching { initWifi() }.onFailure { Log.w(TAG, "wifi init failed", it) }
        runCatching { initHeadphones() }.onFailure { Log.w(TAG, "headphones init failed", it) }
        runCatching { initBluetooth() }.onFailure { Log.w(TAG, "bluetooth init failed", it) }
        runCatching { initAirplane() }.onFailure { Log.w(TAG, "airplane init failed", it) }
        runCatching { initDnd() }.onFailure { Log.w(TAG, "dnd init failed", it) }
        runCatching { initLocation() }.onFailure { Log.w(TAG, "location init failed", it) }
        runCatching { initUsb() }.onFailure { Log.w(TAG, "usb init failed", it) }
        runCatching { initHotspot() }.onFailure { Log.w(TAG, "hotspot init failed", it) }
        runCatching { initNfc() }.onFailure { Log.w(TAG, "nfc init failed", it) }
        runCatching { initPowerSave() }.onFailure { Log.w(TAG, "power save init failed", it) }
        runCatching { initRinger() }.onFailure { Log.w(TAG, "ringer init failed", it) }
        runCatching { initMobileData() }.onFailure { Log.w(TAG, "mobile data init failed", it) }
    }

    fun stop() {
        if (!started) return
        started = false
        val cm = context.getSystemService(ConnectivityManager::class.java)
        wifiCallback?.let { cb -> runCatching { cm?.unregisterNetworkCallback(cb) } }
        wifiCallback = null
        val am = context.getSystemService(AudioManager::class.java)
        audioCallback?.let { cb -> runCatching { am?.unregisterAudioDeviceCallback(cb) } }
        audioCallback = null
        mobileDataObserver?.let { obs -> runCatching { context.contentResolver.unregisterContentObserver(obs) } }
        mobileDataObserver = null
        receivers.forEach { r -> runCatching { context.unregisterReceiver(r) } }
        receivers.clear()
        filters.clear()
        wifiNetworks.clear()
    }

    /** Registers [receiver] dynamically and returns the sticky intent (if the broadcast is sticky). */
    private fun register(receiver: BroadcastReceiver, filter: IntentFilter): Intent? {
        receivers += receiver
        filters += filter
        return runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }.getOrNull()
    }

    // ------------------------------------------------------------------------------------------------ wifi

    private fun initWifi() {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                wifiNetworks.add(network)
                update(SystemStatus.Wifi, true)
            }

            override fun onLost(network: Network) {
                wifiNetworks.remove(network)
                if (wifiNetworks.isEmpty()) update(SystemStatus.Wifi, false)
            }
        }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }
            .onSuccess { wifiCallback = callback }
            .onFailure { Log.w(TAG, "registerNetworkCallback failed", it) }
    }

    // ------------------------------------------------------------------------------------------- headphones

    private fun initHeadphones() {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        fun hasHeadphones(): Boolean = runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in HEADSET_TYPES }
        }.getOrDefault(false)
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                update(SystemStatus.Headphones, hasHeadphones())
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                update(SystemStatus.Headphones, hasHeadphones())
            }
        }
        baseline(SystemStatus.Headphones, hasHeadphones())
        am.registerAudioDeviceCallback(callback, handler)
        audioCallback = callback
    }

    // --------------------------------------------------------------------------------------------- bluetooth

    private fun initBluetooth() {
        val adapter = runCatching { BluetoothAdapter.getDefaultAdapter() }.getOrNull() ?: return
        val on = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON, 0) == 1
        }.getOrDefault(runCatching { adapter.isEnabled }.getOrDefault(false))
        baseline(SystemStatus.Bluetooth, on)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                    BluetoothAdapter.STATE_ON -> update(SystemStatus.Bluetooth, true)
                    BluetoothAdapter.STATE_OFF -> update(SystemStatus.Bluetooth, false)
                    else -> Unit // TURNING_ON / TURNING_OFF: wait for the settled state.
                }
            }
        }
        register(receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
    }

    // ----------------------------------------------------------------------------------------- airplane mode

    private fun initAirplane() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action != Intent.ACTION_AIRPLANE_MODE_CHANGED) return
                update(SystemStatus.Airplane, intent.getBooleanExtra("state", false))
            }
        }
        val sticky = register(receiver, IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED))
        val initial = sticky?.getBooleanExtra("state", false) ?: runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)
        baseline(SystemStatus.Airplane, initial)
    }

    // ------------------------------------------------------------------------------------------------ dnd

    private fun initDnd() {
        val nm = context.getSystemService(NotificationManager::class.java)
        val filter = runCatching { nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
        baseline(SystemStatus.Dnd, isDnd(filter))
    }

    /** Called by [AppGraph] from the notification listener when the interruption filter changes. */
    fun onInterruptionFilterChanged(filter: Int) {
        update(SystemStatus.Dnd, isDnd(filter))
    }

    private fun isDnd(filter: Int): Boolean =
        filter != NotificationManager.INTERRUPTION_FILTER_ALL && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN

    // ------------------------------------------------------------------------------------------- location

    private fun initLocation() {
        val lm = context.getSystemService(LocationManager::class.java) ?: return
        fun enabled(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { lm.isLocationEnabled }.getOrDefault(false)
        } else {
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }
                .getOrDefault(false)
        }
        baseline(SystemStatus.Location, enabled())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                update(SystemStatus.Location, enabled())
            }
        }
        val filter = IntentFilter().apply {
            addAction(LocationManager.MODE_CHANGED_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        register(receiver, filter)
    }

    // ------------------------------------------------------------------------------------------------ usb

    private fun usbDevices(um: UsbManager?): Boolean = runCatching {
        um != null && (um.deviceList.isNotEmpty() || um.accessoryList?.isNotEmpty() == true)
    }.getOrDefault(false)

    private fun usbFromState(intent: Intent, um: UsbManager?): Boolean {
        val connected = intent.getBooleanExtra("connected", false)
        val configured = intent.getBooleanExtra("configured", false)
        return connected && (configured || usbDevices(um))
    }

    private fun initUsb() {
        val um = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val on = when (action) {
                    UsbManager.ACTION_USB_DEVICE_ATTACHED, UsbManager.ACTION_USB_ACCESSORY_ATTACHED -> true
                    UsbManager.ACTION_USB_DEVICE_DETACHED, UsbManager.ACTION_USB_ACCESSORY_DETACHED -> usbDevices(um)
                    else -> usbFromState(intent, um)
                }
                update(SystemStatus.Usb, on)
            }
        }
        val filter = IntentFilter().apply {
            addAction(USB_STATE_ACTION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_ATTACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_DETACHED)
        }
        val sticky = register(receiver, filter)
        val initial = when {
            sticky == null -> usbDevices(um)
            sticky.action == USB_STATE_ACTION -> usbFromState(sticky, um)
            sticky.action == UsbManager.ACTION_USB_DEVICE_DETACHED ||
                sticky.action == UsbManager.ACTION_USB_ACCESSORY_DETACHED -> usbDevices(um)
            else -> true
        }
        baseline(SystemStatus.Usb, initial)
    }

    // -------------------------------------------------------------------------------------------- hotspot

    /**
     * Tethering / hotspot state via the (hidden but stable) TETHER_STATE_CHANGED broadcast: the list of
     * currently active tether interfaces tells whether tethering is on. Public SDK exposes no getter.
     */
    private fun initHotspot() {
        baseline(SystemStatus.Hotspot, false)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action != ACTION_TETHER_STATE_CHANGED) return
                val active = intent.getStringArrayListExtra(EXTRA_ACTIVE_TETHER)
                update(SystemStatus.Hotspot, !active.isNullOrEmpty())
            }
        }
        register(receiver, IntentFilter(ACTION_TETHER_STATE_CHANGED))
    }

    // ------------------------------------------------------------------------------------------------ nfc

    private fun initNfc() {
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull() ?: return
        baseline(SystemStatus.Nfc, runCatching { adapter.isEnabled }.getOrDefault(false))
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE, NfcAdapter.STATE_OFF)) {
                    NfcAdapter.STATE_ON -> update(SystemStatus.Nfc, true)
                    NfcAdapter.STATE_OFF -> update(SystemStatus.Nfc, false)
                    else -> Unit
                }
            }
        }
        register(receiver, IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED))
    }

    // ------------------------------------------------------------------------------------------ power save

    private fun initPowerSave() {
        val pm = context.getSystemService(PowerManager::class.java) ?: return
        baseline(SystemStatus.PowerSave, runCatching { pm.isPowerSaveMode }.getOrDefault(false))
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                update(SystemStatus.PowerSave, runCatching { pm.isPowerSaveMode }.getOrDefault(false))
            }
        }
        register(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
    }

    // ---------------------------------------------------------------------------------------------- ringer

    private fun initRinger() {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        val initial = runCatching { am.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        baseline(SystemStatus.Silent, initial == AudioManager.RINGER_MODE_SILENT)
        baseline(SystemStatus.Vibrate, initial == AudioManager.RINGER_MODE_VIBRATE)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val mode = runCatching { am.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
                update(SystemStatus.Silent, mode == AudioManager.RINGER_MODE_SILENT)
                update(SystemStatus.Vibrate, mode == AudioManager.RINGER_MODE_VIBRATE)
            }
        }
        register(receiver, IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION))
    }

    // ----------------------------------------------------------------------------------------- mobile data

    private fun mobileDataOn(): Boolean? = runCatching {
        val cr = context.contentResolver
        val sim1 = Settings.Global.getInt(cr, "mobile_data1", Int.MIN_VALUE)
        val value = if (sim1 != Int.MIN_VALUE) sim1 else Settings.Global.getInt(cr, "mobile_data", 1)
        value != 0
    }.getOrNull()

    private fun initMobileData() {
        mobileDataOn()?.let { baseline(SystemStatus.MobileData, it) }
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                mobileDataOn()?.let { update(SystemStatus.MobileData, it) }
            }
        }
        val cr = context.contentResolver
        runCatching { cr.registerContentObserver(Settings.Global.getUriFor("mobile_data"), false, observer) }
        runCatching { cr.registerContentObserver(Settings.Global.getUriFor("mobile_data1"), false, observer) }
        mobileDataObserver = observer
    }

    private companion object {
        const val TAG = "IslandStatus"
        const val USB_STATE_ACTION = "android.hardware.usb.action.USB_STATE"
        const val ACTION_TETHER_STATE_CHANGED = "android.net.conn.TETHER_STATE_CHANGED"
        const val EXTRA_ACTIVE_TETHER = "android.net.extra.ACTIVE_TETHER"

        /** Output device types that count as "headphones / headset connected". */
        val HEADSET_TYPES = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
        )
    }
}
