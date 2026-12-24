package com.floatingisland.app.events

import com.floatingisland.core.model.CallOrigin
import java.util.Locale

/** Canonical actions a VoIP call notification can expose (labels are localized by the app). */
enum class VoipCallAction { Answer, Decline, HangUp, Mute, Unmute }

/** Normalized facts extracted from a VoIP call notification. */
data class VoipCallDraft(
    val ringing: Boolean,
    val callerName: String,
    val isVideo: Boolean,
)

/**
 * Pure parsing policy shared by every supported chat / VoIP app (WhatsApp, Telegram). No Android imports,
 * so every rule is unit tested on the JVM. Each app is described by its packages, brand identity, call
 * key and test tags; the message/call heuristics are expressed once here and reused by all of them:
 *  - recognizes the app packages and the in-app test tags;
 *  - extracts the chat/sender and the newest message from MessagingStyle payloads;
 *  - recognizes incoming/ongoing voice and video call notifications (category call,
 *    Notification.CallStyle, full-screen intent or call actions) and classifies their Answer / Decline /
 *    Hang-up / Mute / Unmute actions regardless of English/Spanish action labels.
 */
interface VoipKit {
    val id: String
    val label: String

    /** Brand accent of the app (chat pill/card identity and incoming call pulse). */
    val accent: Long

    /** Stable island item key of this app's VoIP call: "call:whatsapp" / "call:telegram". */
    val callKey: String
    val origin: CallOrigin

    /** Real app packages covered by this kit (main app, business/variants…). */
    val packages: List<String>

    /** Virtual package used by the in-app test notifications so they ride the real app path. */
    val virtualPackage: String
    val testMessageTag: String
    val testCallTag: String

    /** App words that identify a call in notification text ("whatsapp", "telegram"). */
    val appWords: List<String>

    /** Titles that are just the app name / generic call wording, never a real caller name. */
    val genericNames: Set<String>

    fun isAppPackage(packageName: String): Boolean = packageName in packages

    fun isTestMessageTag(tag: String?): Boolean = tag == testMessageTag

    fun isTestCallTag(tag: String?): Boolean = tag == testCallTag

    /** True for the real app packages and for the in-app test notifications of this app. */
    fun isSource(packageName: String, tag: String?): Boolean =
        isAppPackage(packageName) || isTestMessageTag(tag) || isTestCallTag(tag)

    /** Package used in the island models: test notifications map to the virtual (real) package. */
    fun virtualPackageFor(packageName: String, tag: String?): String =
        if (isTestMessageTag(tag) || isTestCallTag(tag)) virtualPackage else packageName

    /** User-facing app name for the app packages. */
    fun appLabel(packageName: String): String = label

    fun isGenericName(value: String): Boolean {
        val v = value.trim().lowercase(Locale.US)
        return v.isEmpty() || v in genericNames
    }

    /** Chat/sender title for a message notification. */
    fun messageSender(
        conversationTitle: String?,
        title: String?,
        latestSender: String?,
        fallback: String = label,
    ): String {
        val candidates = listOf(conversationTitle, title, latestSender)
        return candidates.firstOrNull { !it.isNullOrBlank() && !isGenericName(it) }?.trim() ?: fallback
    }

    /** Message preview text: richest / newest payload first. */
    fun messageText(
        latestMessage: String?,
        bigText: String?,
        shortText: String?,
        lines: String?,
    ): String =
        listOf(latestMessage, bigText, shortText, lines)
            .firstOrNull { !it.isNullOrBlank() }?.trim()
            ?: "Nuevo mensaje"

    /** Maps a notification action label (English/Spanish) to a canonical VoIP call action. */
    fun callActionOf(label: String?): VoipCallAction? {
        val l = label?.trim()?.lowercase(Locale.US).orEmpty()
        if (l.isEmpty()) return null
        return when {
            l.contains("unmute") || l.contains("quitar silencio") || l.contains("activar micro") -> VoipCallAction.Unmute
            l.contains("mute") || l.contains("silenc") -> VoipCallAction.Mute
            l == "answer" || l.contains("answer") || l.contains("accept") || l.contains("contestar") ||
                l.contains("responder") || l.contains("atender") -> VoipCallAction.Answer
            l.contains("decline") || l.contains("reject") || l.contains("rechaz") || l.contains("declinar") -> VoipCallAction.Decline
            l.contains("hang up") || l.contains("hangup") || l.contains("end call") || l == "end" ||
                l.contains("colgar") || l.contains("finalizar") -> VoipCallAction.HangUp
            else -> null
        }
    }

    private fun callWordRegex(): Regex =
        Regex("""(?i)\b(call|llamada|voice|voz|video|vídeo|videollamada|${appWords.joinToString("|")})\b""")

    private fun incomingRegex(): Regex = Regex("""(?i)\b(incoming|entrante)\b""")

    private fun videoRegex(): Regex = Regex("""(?i)\b(video|vídeo|videollamada|video\s+call)\b""")

    private fun fromRegex(): Regex = Regex("""(?i)\b(?:from|de)\s+([\p{L}][\p{L} .'-]{1,40})""")

    private fun callingRegex(): Regex =
        Regex("""^\s*([\p{L}][\p{L} .'-]{1,40}?)\s+(?:is\s+calling|te\s+está\s+llamando|está\s+llamando)""")

    /**
     * True when the notification has enough call signals to be treated as a VoIP call of this app (and not
     * as a regular chat message that merely mentions the word "call"). Messaging notifications with a
     * RemoteInput reply are rejected unless the platform explicitly marks them as a call.
     */
    fun isCallNotification(
        packageName: String,
        tag: String?,
        category: String?,
        styleName: String?,
        hasFullScreenIntent: Boolean,
        isOngoing: Boolean,
        hasReplyRemoteInput: Boolean,
        callTypeKnown: Boolean,
        title: String,
        text: String,
        actionLabels: List<String>,
    ): Boolean {
        if (!isSource(packageName, tag)) return false
        val actions = actionLabels.mapNotNull(::callActionOf).toSet()
        val hasAnswer = VoipCallAction.Answer in actions
        val hasEnd = VoipCallAction.Decline in actions || VoipCallAction.HangUp in actions
        val callStyle = styleName?.contains("CallStyle") == true
        val categoryCall = category.equals("call", ignoreCase = true)
        val explicitCall = callStyle || categoryCall || callTypeKnown
        if (hasReplyRemoteInput && !explicitCall && !hasAnswer) return false
        if (explicitCall || hasAnswer || isOngoing && hasEnd && callWordRegex().containsMatchIn("$title $text")) {
            return true
        }
        return hasFullScreenIntent && callWordRegex().containsMatchIn("$title $text")
    }

    /**
     * Parses a call notification once [isCallNotification] accepted it. Returns null when the
     * notification is not a call source at all.
     */
    fun parseCall(
        packageName: String,
        tag: String?,
        category: String?,
        styleName: String?,
        hasFullScreenIntent: Boolean,
        isOngoing: Boolean,
        hasReplyRemoteInput: Boolean,
        callTypeIncoming: Boolean?,
        callIsVideo: Boolean?,
        callPersonName: String?,
        title: String,
        text: String,
        actionLabels: List<String>,
    ): VoipCallDraft? {
        val callTypeKnown = callTypeIncoming != null
        if (!isCallNotification(
                packageName = packageName,
                tag = tag,
                category = category,
                styleName = styleName,
                hasFullScreenIntent = hasFullScreenIntent,
                isOngoing = isOngoing,
                hasReplyRemoteInput = hasReplyRemoteInput,
                callTypeKnown = callTypeKnown,
                title = title,
                text = text,
                actionLabels = actionLabels,
            )
        ) return null
        val callWord = callWordRegex()
        val actions = actionLabels.mapNotNull(::callActionOf).toSet()
        val hasAnswer = VoipCallAction.Answer in actions
        val hasEnd = VoipCallAction.Decline in actions || VoipCallAction.HangUp in actions
        val blob = "$title $text"
        val ringing = when {
            hasAnswer -> true
            callTypeIncoming == true -> true
            callTypeIncoming == false -> false
            incomingRegex().containsMatchIn(blob) -> true
            hasEnd && isOngoing -> false
            hasEnd && !isOngoing && styleName?.contains("CallStyle") == true -> false
            hasFullScreenIntent && !isOngoing -> true
            else -> !isOngoing && hasEnd
        }
        val isVideo = callIsVideo == true || videoRegex().containsMatchIn(blob)
        // Prefer an explicit person, then a name parsed out of "from X" / "X is calling" (text or title,
        // localized), then a plain title that is not just a generic call phrase.
        val phraseName = sequenceOf(text, title)
            .flatMap { source -> sequenceOf(fromRegex().find(source), callingRegex().find(source)) }
            .firstNotNullOfOrNull { it?.groupValues?.getOrNull(1)?.trim()?.takeIf { name -> !isGenericName(name) } }
        val titleName = title.trim().takeIf { !isGenericName(it) && !callWord.containsMatchIn(it) }
        val caller = listOfNotNull(
            callPersonName?.trim()?.takeIf { !isGenericName(it) },
            phraseName,
            titleName,
        ).firstOrNull() ?: ""
        return VoipCallDraft(ringing = ringing, callerName = caller, isVideo = isVideo)
    }

    /** True when the action set says the ongoing call is currently muted (it offers "Unmute"). */
    fun mutedHint(actionLabels: List<String>): Boolean? {
        val actions = actionLabels.mapNotNull(::callActionOf).toSet()
        return when {
            VoipCallAction.Unmute in actions -> true
            VoipCallAction.Mute in actions -> false
            else -> null
        }
    }
}

/** Registry of every supported chat / VoIP app. */
object VoipKits {
    val all: List<VoipKit> = listOf(WhatsAppKit, TelegramKit)

    /** Kit that owns [packageName] (real app) or the in-app test notification identified by [tag]. */
    fun forSource(packageName: String, tag: String?): VoipKit? = all.firstOrNull { it.isSource(packageName, tag) }

    /** Kit owning an island call key ("call:whatsapp" / "call:telegram"). */
    fun forCallKey(key: String): VoipKit? = all.firstOrNull { it.callKey == key }

    /** Kit owning a call origin (null for the phone/SIM origin). */
    fun forOrigin(origin: CallOrigin): VoipKit? = all.firstOrNull { it.origin == origin }
}
