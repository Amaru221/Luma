package com.floatingisland.app.events

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CallLog
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

/**
 * Real phone-call source built on the telephony call state (no notification hacks):
 *
 *  - API 31+: [TelephonyCallback.CallStateListener]; older: [PhoneStateListener.LISTEN_CALL_STATE].
 *  - Requires `READ_PHONE_STATE` (runtime permission); [start] returns false without it.
 *  - Caller name/number is optional: with `READ_CALL_LOG` the latest call-log entry is read, otherwise
 *    the pill shows a generic label.
 *
 * The source only reports the raw telephony state; [AppGraph] turns it into a [CallSnapshot] and times
 * the ongoing call.
 */
class CallSource(
    private val context: Context,
    private val onState: (TelephonyManager) -> Unit,
) {
    private val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private var callback: Any? = null
    private var legacyListener: PhoneStateListener? = null
    private var registered = false

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
        PackageManager.PERMISSION_GRANTED

    fun canReadCallLog(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
        PackageManager.PERMISSION_GRANTED

    /** Registers the call-state listener. Returns false when READ_PHONE_STATE is missing or registration fails. */
    fun start(): Boolean {
        if (registered) return true
        if (!hasPermission()) return false
        val ok = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        onState(telephony)
                    }
                }
                telephony.registerTelephonyCallback(context.mainExecutor, cb)
                callback = cb
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                        onState(telephony)
                    }
                }
                @Suppress("DEPRECATION")
                telephony.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                legacyListener = listener
            }
            registered = true
        }
        return ok.isSuccess && registered
    }

    fun stop() {
        if (!registered) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (callback as? TelephonyCallback)?.let { telephony.unregisterTelephonyCallback(it) }
            } else {
                @Suppress("DEPRECATION")
                legacyListener?.let { telephony.listen(it, PhoneStateListener.LISTEN_NONE) }
            }
        }
        callback = null
        legacyListener = null
        registered = false
    }

    /** Current call state, or null when READ_PHONE_STATE is not granted. */
    fun currentState(): Int? = runCatching {
        if (!hasPermission()) null else telephony.callState
    }.getOrNull()

    /**
     * Best-effort caller label from a *very recent* call-log row (needs READ_CALL_LOG). Rows older than
     * [CALL_LOG_FRESH_MS] are ignored: otherwise an incoming call would display the previous call's number
     * (the new call is only written to the log after it ends on modern Android).
     */
    fun latestCaller(): Pair<String, String> {
        if (!canReadCallLog()) return "" to ""
        val freshSince = System.currentTimeMillis() - CALL_LOG_FRESH_MS
        return runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.DATE),
                "${CallLog.Calls.DATE} >= ?",
                arrayOf(freshSince.toString()),
                "${CallLog.Calls.DATE} DESC",
            )?.use { c ->
                if (c.moveToFirst()) {
                    val name = c.getString(1).orEmpty().trim()
                    val number = c.getString(0).orEmpty().trim()
                    val date = c.getLong(2)
                    if (System.currentTimeMillis() - date <= CALL_LOG_FRESH_MS) name to number else "" to ""
                } else {
                    "" to ""
                }
            } ?: ("" to "")
        }.getOrDefault("" to "")
    }

    companion object {
        const val STATE_IDLE = TelephonyManager.CALL_STATE_IDLE
        const val STATE_RINGING = TelephonyManager.CALL_STATE_RINGING
        const val STATE_OFFHOOK = TelephonyManager.CALL_STATE_OFFHOOK
        private const val CALL_LOG_FRESH_MS = 20_000L
    }
}
