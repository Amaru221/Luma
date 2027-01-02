package com.floatingisland.app.data

import androidx.compose.ui.graphics.Color
import com.floatingisland.app.events.PresencePolicy
import com.floatingisland.app.ui.island.EffectiveTickLook
import com.floatingisland.app.ui.island.alertTickGlyph
import com.floatingisland.app.ui.island.entranceEffectColors
import com.floatingisland.app.ui.island.itemEntranceAccent
import com.floatingisland.app.ui.island.isMessageBrandOptionId
import com.floatingisland.app.ui.island.messageBrandForTick
import com.floatingisland.app.ui.island.messageBrandOptionId
import com.floatingisland.app.ui.settings.previewPillGeometry
import com.floatingisland.app.ui.settings.previewSpecFor
import com.floatingisland.core.motion.IslandDimens
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.CallOrigin
import com.floatingisland.core.model.CallState
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.ChatBrand
import com.floatingisland.core.model.FlashlightItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.model.TickSlot
import com.floatingisland.core.model.VolumeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PillCustomizationTest {

    @Test
    fun `empty customization keeps the designed look bit for bit`() {
        assertTrue(PillSideStyle().isDefault)
        assertTrue(PillCustomization().isDefault)
        assertTrue(IslandSettings.DEFAULTS.pillCustomizations.isEmpty())
        assertTrue(IslandSettings.DEFAULTS.pillCustomization(pillCustomKey(IconSlot.Charging, TickSlot.Charging)).isDefault)
        assertEquals(IconColorOption.Auto, PillSideStyle().color)
        assertEquals(PillIconFill.Toned, PillSideStyle().fill)
        assertEquals(PillIconShape.Circle, PillSideStyle().shape)
        assertEquals(PillIconEffect.None, PillSideStyle().effect)
        assertEquals(PillContentAnimation.Static, PillSideStyle().animation)
        assertEquals(1f, PillSideStyle().animationSpeed)
        assertEquals(PillContentVariant.Original, PillSideStyle().variant)
    }

    @Test
    fun `panel edits one side independently and clears the entry when everything is default`() {
        val key = pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages)
        val settings = IslandSettings.DEFAULTS
            .withPillSide(key, PillSide.Left) { it.copy(glyph = "sms", color = IconColorOption.Mint, fill = PillIconFill.Filled, shape = PillIconShape.Diamond, effect = PillIconEffect.Glow, animation = PillContentAnimation.Pulse, animationSpeed = 1.5f, variant = PillContentVariant.Bold) }
            .withPillSide(key, PillSide.Right) { it.copy(glyph = TickGlyph.Heart.name, color = IconColorOption.Pink, shape = PillIconShape.RoundedSquare, fill = PillIconFill.Simple, effect = PillIconEffect.Halo, animation = PillContentAnimation.Shimmer, animationSpeed = 0.75f, variant = PillContentVariant.Compact) }

        assertEquals("sms", settings.pillSideStyle(key, PillSide.Left).glyph)
        assertEquals(PillIconFill.Filled, settings.pillSideStyle(key, PillSide.Left).fill)
        assertEquals(PillIconShape.Diamond, settings.pillSideStyle(key, PillSide.Left).shape)
        assertEquals(PillIconEffect.Glow, settings.pillSideStyle(key, PillSide.Left).effect)
        assertEquals(PillContentAnimation.Pulse, settings.pillSideStyle(key, PillSide.Left).animation)
        assertEquals(1.5f, settings.pillSideStyle(key, PillSide.Left).animationSpeed)
        assertEquals(PillContentVariant.Bold, settings.pillSideStyle(key, PillSide.Left).variant)

        assertEquals(TickGlyph.Heart.name, settings.pillSideStyle(key, PillSide.Right).glyph)
        assertEquals(IconColorOption.Pink, settings.pillSideStyle(key, PillSide.Right).color)
        assertEquals(PillIconShape.RoundedSquare, settings.pillSideStyle(key, PillSide.Right).shape)
        assertEquals(PillContentVariant.Compact, settings.pillSideStyle(key, PillSide.Right).variant)
        assertFalse(settings.pillCustomization(key).isDefault)

        // Resetting one side leaves the other side untouched.
        val leftReset = settings.withPillSide(key, PillSide.Left, PillSideStyle())
        assertTrue(leftReset.pillSideStyle(key, PillSide.Left).isDefault)
        assertFalse(leftReset.pillSideStyle(key, PillSide.Right).isDefault)

        // Resetting the remaining side removes the entry entirely.
        val allReset = leftReset.withPillSide(key, PillSide.Right, PillSideStyle())
        assertTrue(allReset.pillCustomizations.isEmpty())
        assertFalse(allReset.pillCustomizations.containsKey(key))
    }

    @Test
    fun `customizations round-trip through the compact DataStore encoding`() {
        val a = pillCustomKey(IconSlot.Charging, TickSlot.Charging)
        val b = pillCustomKey(IconSlot.Call, TickSlot.WhatsAppCalls)
        val map = mapOf(
            a to PillCustomization(
                left = PillSideStyle(
                    glyph = "station",
                    color = IconColorOption.Amber,
                    fill = PillIconFill.Filled,
                    shape = PillIconShape.Soft,
                    effect = PillIconEffect.Shadow,
                    animation = PillContentAnimation.Shimmer,
                    animationSpeed = 2f,
                    variant = PillContentVariant.Bold,
                ),
                right = PillSideStyle(
                    glyph = TickGlyph.Bolt.name,
                    color = IconColorOption.Lime,
                    fill = PillIconFill.Simple,
                    shape = PillIconShape.Diamond,
                    effect = PillIconEffect.Glow,
                    animation = PillContentAnimation.Pulse,
                    animationSpeed = 0.5f,
                    variant = PillContentVariant.Compact,
                ),
            ),
            b to PillCustomization(right = PillSideStyle(glyph = TickGlyph.DoubleCheck.name)),
        )

        val encoded = encodePillCustomizations(map)
        assertFalse(encoded.contains(";;"))
        assertEquals(map, decodePillCustomizations(encoded))
        assertTrue(decodePillCustomizations("").isEmpty())
        // Fully default entries are not written at all.
        assertTrue(encodePillCustomizations(mapOf(b to PillCustomization())).isEmpty())
    }

    @Test
    fun `decoder keeps older seven-field entries and ignores corrupt values`() {
        val key = pillCustomKey(IconSlot.Flashlight, null)
        // Saved before content variants existed: seven fields per side.
        val legacy = "$key,lightbulb|Amber|Filled|Diamond|Glow|Pulse|1.50,|Auto|Toned|Circle|None|Static|1.00"
        val decoded = decodePillCustomizations(legacy)
        val side = decoded.getValue(key).left
        assertEquals("lightbulb", side.glyph)
        assertEquals(IconColorOption.Amber, side.color)
        assertEquals(PillIconFill.Filled, side.fill)
        assertEquals(PillIconShape.Diamond, side.shape)
        assertEquals(PillIconEffect.Glow, side.effect)
        assertEquals(PillContentAnimation.Pulse, side.animation)
        assertEquals(1.5f, side.animationSpeed)
        assertEquals(PillContentVariant.Original, side.variant)
        assertTrue(decoded.getValue(key).right.isDefault)

        val corrupt = "$key,garbage|Nope|Bad|Bad|Bad|Bad|99,|Auto|Toned|Circle|None|Static|1.00"
        val sideCorrupt = decodePillCustomizations(corrupt).getValue(key).left
        assertEquals("garbage", sideCorrupt.glyph)
        assertEquals(IconColorOption.Auto, sideCorrupt.color)
        assertEquals(PillIconFill.Toned, sideCorrupt.fill)
        assertEquals(PillIconShape.Circle, sideCorrupt.shape)
        assertEquals(2f, sideCorrupt.animationSpeed)
        assertEquals(PillContentVariant.Original, sideCorrupt.variant)
        // Malformed entries are skipped, never crash.
        assertTrue(decodePillCustomizations("only-one-field;broken;,,,").isEmpty())
    }

    @Test
    fun `reset helpers clear the panel customization without touching other settings`() {
        val key = pillCustomKey(IconSlot.Volume, null)
        val custom = IslandSettings.DEFAULTS.copy(
            accentPalette = AccentPalette.Violet,
            pillCustomizations = mapOf(
                key to PillCustomization(left = PillSideStyle(color = IconColorOption.Sky, fill = PillIconFill.Filled)),
                pillCustomKey(IconSlot.Flashlight, null) to PillCustomization(left = PillSideStyle(glyph = "sun")),
            ),
            iconChoices = mapOf(IconSlot.Flashlight to "sun"),
            tickStyles = mapOf(TickSlot.Charging to TickStyle(glyph = TickGlyph.Star)),
        )
        val oneReset = custom.resetPillCustomization(key)
        assertFalse(oneReset.pillCustomizations.containsKey(key))
        assertTrue(oneReset.pillCustomizations.containsKey(pillCustomKey(IconSlot.Flashlight, null)))
        assertEquals(AccentPalette.Violet, oneReset.accentPalette)

        val allReset = custom.resetIconCustomization()
        assertTrue(allReset.pillCustomizations.isEmpty())
        assertTrue(allReset.tickStyles.isEmpty())
        assertTrue(allReset.iconChoices.isEmpty())
        assertEquals(AccentPalette.Violet, allReset.accentPalette)
    }

    @Test
    fun `items and alerts resolve their own customization key`() {
        assertEquals(pillCustomKey(IconSlot.Charging, TickSlot.Charging), ChargingItem(percent = 50).pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.Flashlight, null), FlashlightItem().pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.Volume, null), VolumeItem().pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.Tailscale, null), TailscaleItem().pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.IdleWeather, null), IdleItem().pillCustomKey())
        assertEquals(
            pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages),
            NotificationItem(sender = "A", message = "B", brand = ChatBrand.WhatsApp).pillCustomKey(),
        )
        assertEquals(
            pillCustomKey(IconSlot.Message, TickSlot.Notifications),
            NotificationItem(sender = "A", message = "B").pillCustomKey(),
        )
        assertEquals(
            pillCustomKey(IconSlot.Call, TickSlot.WhatsAppCalls),
            CallItem(origin = CallOrigin.WhatsApp).pillCustomKey(),
        )
        // Explicit tick owner wins over the icon + brand heuristic.
        val alert = IslandAlert("Mensaje", AlertIcon.Message, 0xFF25D366, tickSlot = TickSlot.TelegramMessages, brand = ChatBrand.WhatsApp)
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.TelegramMessages), alertPillCustomKeyForTest(alert))
    }

    private fun alertPillCustomKeyForTest(alert: IslandAlert): String =
        pillCustomKey(IconSlot.Message, tickSlotFor(alert))

    @Test
    fun `contact display round-trips, defaults to count and keeps older entries compatible`() {
        val waKey = messageContactKeyForBrand(ChatBrand.WhatsApp)
        val tgKey = messageContactKeyForBrand(ChatBrand.Telegram)
        val sigKey = messageContactKeyForBrand(ChatBrand.Signal)
        val dcKey = messageContactKeyForBrand(ChatBrand.Discord)
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages), waKey)
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.TelegramMessages), tgKey)
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.SignalMessages), sigKey)
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.DiscordMessages), dcKey)
        assertNull(messageContactKeyForBrand(null))

        val settings = IslandSettings.DEFAULTS
            .withMessageContactDisplay(waKey!!, MessageContactDisplay.Name)
            .withMessageContactDisplay(tgKey!!, MessageContactDisplay.Photo)
        assertEquals(MessageContactDisplay.Name, settings.pillCustomization(waKey).contactDisplay)
        assertEquals(MessageContactDisplay.Photo, settings.messageContactDisplayFor(tgKey))
        assertEquals(MessageContactDisplay.Count, settings.messageContactDisplayFor(sigKey))
        assertEquals(MessageContactDisplay.Count, settings.messageContactDisplayFor(null))
        assertFalse(settings.pillCustomization(waKey).isDefault)
        // Returning to the default value removes the entry when no other customization exists.
        val cleared = settings.withMessageContactDisplay(waKey, MessageContactDisplay.Count)
        assertFalse(cleared.pillCustomizations.containsKey(waKey))
        assertTrue(cleared.pillCustomizations.containsKey(tgKey))
        // Round-trip with sides + contact display.
        val encoded = encodePillCustomizations(settings.pillCustomizations)
        assertTrue(encoded.contains("Photo"))
        assertEquals(settings.pillCustomizations, decodePillCustomizations(encoded))
        // Older three-field entries (before contact display existed) decode as Count.
        val legacyKey = pillCustomKey(IconSlot.Charging, TickSlot.Charging)
        val legacy = "$legacyKey,|Mint|Filled|Circle|None|Static|1.00,|Auto|Toned|Circle|None|Static|1.00"
        assertEquals(MessageContactDisplay.Count, decodePillCustomizations(legacy).getValue(legacyKey).contactDisplay)
        // Corrupt display value falls back to Count, never crashes.
        val corrupt = "$legacyKey,,,Nope"
        assertTrue(decodePillCustomizations(corrupt).isEmpty())
    }

    @Test
    fun `signal and discord message rows get their own brand icon option and preview`() {
        assertEquals(ChatBrand.Signal, messageBrandForTick(TickSlot.SignalMessages))
        assertEquals(ChatBrand.Discord, messageBrandForTick(TickSlot.DiscordMessages))
        assertEquals(ChatBrand.WhatsApp, messageBrandForTick(TickSlot.WhatsAppMessages))
        assertEquals(ChatBrand.Telegram, messageBrandForTick(TickSlot.TelegramMessages))
        assertNull(messageBrandForTick(TickSlot.Notifications))
        assertEquals("brand_whatsapp", messageBrandOptionId(ChatBrand.WhatsApp))
        assertEquals("brand_telegram", messageBrandOptionId(ChatBrand.Telegram))
        assertEquals("brand_signal", messageBrandOptionId(ChatBrand.Signal))
        assertEquals("brand_discord", messageBrandOptionId(ChatBrand.Discord))
        ChatBrand.entries.forEach { assertTrue(isMessageBrandOptionId(messageBrandOptionId(it))) }
        assertFalse(isMessageBrandOptionId("chat"))

        val signalSpec = previewSpecFor(IconEditTarget(slot = IconSlot.Message, tickSlot = TickSlot.SignalMessages))
        assertEquals(ChatBrand.Signal, (signalSpec.item as NotificationItem).brand)
        assertEquals(TickSlot.SignalMessages, signalSpec.alert?.tickSlot)
        assertEquals(ChatBrand.Signal, signalSpec.alert?.brand)
        val discordSpec = previewSpecFor(IconEditTarget(slot = IconSlot.Message, tickSlot = TickSlot.DiscordMessages))
        assertEquals(ChatBrand.Discord, (discordSpec.item as NotificationItem).brand)
        val discordCall = previewSpecFor(IconEditTarget(slot = IconSlot.Call, tickSlot = TickSlot.DiscordCalls))
        assertEquals(CallOrigin.Discord, (discordCall.item as CallItem).origin)
        assertEquals(TickSlot.DiscordCalls, discordCall.alert?.tickSlot)
        val signalCall = previewSpecFor(IconEditTarget(slot = IconSlot.Call, tickSlot = TickSlot.SignalCalls))
        assertEquals(CallOrigin.Signal, (signalCall.item as CallItem).origin)
        // Items map to their own per-pill customization key.
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.SignalMessages), NotificationItem(sender = "E", message = "H", brand = ChatBrand.Signal).pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.Message, TickSlot.DiscordMessages), NotificationItem(sender = "A", message = "H", brand = ChatBrand.Discord).pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.Call, TickSlot.SignalCalls), CallItem(origin = CallOrigin.Signal).pillCustomKey())
        assertEquals(pillCustomKey(IconSlot.Call, TickSlot.DiscordCalls), CallItem(origin = CallOrigin.Discord).pillCustomKey())
    }

    @Test
    fun `x and instagram notification rows get their own brand icon option and preview`() {
        assertEquals(ChatBrand.X, messageBrandForTick(TickSlot.XNotifications))
        assertEquals(ChatBrand.Instagram, messageBrandForTick(TickSlot.InstagramNotifications))
        assertEquals("brand_x", messageBrandOptionId(ChatBrand.X))
        assertEquals("brand_instagram", messageBrandOptionId(ChatBrand.Instagram))
        assertTrue(isMessageBrandOptionId("brand_x"))
        assertTrue(isMessageBrandOptionId("brand_instagram"))
        assertEquals(
            pillCustomKey(IconSlot.Message, TickSlot.XNotifications),
            messageContactKeyForBrand(ChatBrand.X),
        )
        assertEquals(
            pillCustomKey(IconSlot.Message, TickSlot.InstagramNotifications),
            messageContactKeyForBrand(ChatBrand.Instagram),
        )
        val xSpec = previewSpecFor(IconEditTarget(slot = IconSlot.Message, tickSlot = TickSlot.XNotifications))
        assertEquals(ChatBrand.X, (xSpec.item as NotificationItem).brand)
        assertEquals(TickSlot.XNotifications, xSpec.alert?.tickSlot)
        assertEquals(ChatBrand.X, xSpec.alert?.brand)
        val instagramSpec = previewSpecFor(IconEditTarget(slot = IconSlot.Message, tickSlot = TickSlot.InstagramNotifications))
        assertEquals(ChatBrand.Instagram, (instagramSpec.item as NotificationItem).brand)
        assertEquals(TickSlot.InstagramNotifications, instagramSpec.alert?.tickSlot)
        assertEquals(ChatBrand.Instagram, instagramSpec.alert?.brand)
        // Both social rows resolve their own customization keys and tick owners.
        assertEquals(
            pillCustomKey(IconSlot.Message, TickSlot.XNotifications),
            NotificationItem(sender = "A", message = "B", brand = ChatBrand.X).pillCustomKey(),
        )
        assertEquals(
            pillCustomKey(IconSlot.Message, TickSlot.InstagramNotifications),
            NotificationItem(sender = "A", message = "B", brand = ChatBrand.Instagram).pillCustomKey(),
        )
        assertEquals(
            TickSlot.XNotifications,
            tickSlotFor(IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFE7E9EA, brand = ChatBrand.X)),
        )
        assertEquals(
            TickSlot.InstagramNotifications,
            tickSlotFor(IslandAlert("Nueva notificación", AlertIcon.Message, 0xFFE1306C, brand = ChatBrand.Instagram)),
        )
    }

    @Test
    fun `additional social networks get their own brand option preview and contact keys`() {
        val expected = listOf(
            Triple(TickSlot.ThreadsNotifications, ChatBrand.Threads, "brand_threads"),
            Triple(TickSlot.FacebookNotifications, ChatBrand.Facebook, "brand_facebook"),
            Triple(TickSlot.TikTokNotifications, ChatBrand.TikTok, "brand_tiktok"),
            Triple(TickSlot.LinkedInNotifications, ChatBrand.LinkedIn, "brand_linkedin"),
            Triple(TickSlot.RedditNotifications, ChatBrand.Reddit, "brand_reddit"),
            Triple(TickSlot.PinterestNotifications, ChatBrand.Pinterest, "brand_pinterest"),
            Triple(TickSlot.BlueskyNotifications, ChatBrand.Bluesky, "brand_bluesky"),
            Triple(TickSlot.MastodonNotifications, ChatBrand.Mastodon, "brand_mastodon"),
        )
        expected.forEach { (tick, brand, optionId) ->
            assertEquals(brand, messageBrandForTick(tick))
            assertEquals(optionId, messageBrandOptionId(brand))
            assertTrue(isMessageBrandOptionId(optionId))
            assertEquals(
                pillCustomKey(IconSlot.Message, tick),
                messageContactKeyForBrand(brand),
            )
            val spec = previewSpecFor(IconEditTarget(slot = IconSlot.Message, tickSlot = tick))
            assertEquals(brand, (spec.item as NotificationItem).brand)
            assertEquals(tick, spec.alert?.tickSlot)
            assertEquals(brand, spec.alert?.brand)
            assertEquals(
                pillCustomKey(IconSlot.Message, tick),
                NotificationItem(sender = "A", message = "B", brand = brand).pillCustomKey(),
            )
            assertEquals(
                tick,
                tickSlotFor(IslandAlert("Nueva notificación", AlertIcon.Message, 0xFF123456, brand = brand)),
            )
        }
    }

    @Test
    fun `live preview uses the exact overlay geometry for hole mode, flat mode and custom sizes`() {
        val charging = ChargingItem(percent = 82)
        val hole = previewPillGeometry(IslandSettings.DEFAULTS, charging, null, screenWidthDp = 360f)
        assertNotNull(hole)
        assertEquals(IslandDimens.compactWidthWithHole(charging, 22f), hole!!.widthDp)
        assertEquals(IslandDimens.COMPACT_HEIGHT, hole.heightDp)
        assertEquals(hole.heightDp / 2f, hole.radiusDp)

        // Alert with the real charging title: same width the overlay clamps around the hole.
        val alert = previewSpecFor(IconEditTarget(slot = IconSlot.Charging, tickSlot = TickSlot.Charging)).alert!!
        val alertHole = previewPillGeometry(IslandSettings.DEFAULTS, null, alert, screenWidthDp = 360f)!!
        assertEquals(IslandDimens.alertWidthWithHole(alert.title, 22f, 344f), alertHole.widthDp)
        assertEquals(IslandDimens.COMPACT_HEIGHT, alertHole.heightDp)

        // Without the camera hole the preview matches the flat capsule and the custom size.
        val flatSettings = IslandSettings.DEFAULTS.copy(
            cameraHoleEnabled = false,
            pillWidthDp = 340f,
            pillHeightDp = 50f,
        )
        val flat = previewPillGeometry(flatSettings, charging, null, screenWidthDp = 360f)!!
        assertEquals(340f, flat.widthDp)
        assertEquals(50f, flat.heightDp)
        assertEquals(25f, flat.radiusDp)
        val flatAlert = previewPillGeometry(flatSettings, null, alert, screenWidthDp = 360f)!!
        assertEquals(IslandDimens.alertWidth(alert.title), flatAlert.widthDp)
        assertEquals(50f, flatAlert.heightDp)

        // A custom width grows a hole capsule too (clamped by pillWidthFor) and never shrinks below auto.
        val wide = IslandSettings.DEFAULTS.copy(pillWidthDp = 340f, pillHeightDp = 44f)
        val wideHole = previewPillGeometry(wide, charging, null, screenWidthDp = 360f)!!
        assertEquals(340f, wideHole.widthDp)
        assertEquals(44f, wideHole.heightDp)
        assertEquals(22f, wideHole.radiusDp)

        assertNull(previewPillGeometry(IslandSettings.DEFAULTS, null, null, screenWidthDp = 360f))
    }

    @Test
    fun `every Home target has a live preview with its own sample and tick`() {
        HOME_EDITABLE_SLOTS.forEach { slot ->
            val spec = previewSpecFor(IconEditTarget(slot = slot))
            assertTrue("$slot needs a preview pill or alert", spec.item != null || spec.alert != null)
        }
        TickSlot.entries.forEach { tick ->
            val spec = previewSpecFor(IconEditTarget(tickSlot = tick))
            if (tick.isNoticePill()) {
                // Phase 2: battery/status/lock rows are compact NoticeItem pills (no sample alert box).
                val notice = spec.item as? NoticeItem
                assertNotNull("$tick must preview its own compact notice pill", notice)
                assertNull(spec.alert)
                assertEquals("$tick must preview its own tick", tick, notice?.alert?.tickSlot)
            } else {
                assertNotNull("$tick needs a sample alert", spec.alert)
                assertEquals("$tick must preview its own tick", tick, spec.alert?.tickSlot)
            }
        }
        // Rows with both an item and a tick preview the real compact pill and expose its alert.
        val wa = previewSpecFor(IconEditTarget(slot = IconSlot.Message, tickSlot = TickSlot.WhatsAppMessages))
        assertTrue((wa.item as? NotificationItem)?.brand == ChatBrand.WhatsApp)
        assertEquals(TickSlot.WhatsAppMessages, wa.alert?.tickSlot)
        assertNotNull(wa.alert)
        // Invalid targets never open the panel; the preview builder still falls back to the Idle pill.
        assertNotNull(previewSpecFor(IconEditTarget()).item)
        assertNull(previewSpecFor(IconEditTarget()).alert)
    }

    @Test
    fun `entrance animation is per pill with global fallback, tint and safe persistence`() {
        val waKey = pillCustomKey(IconSlot.Message, TickSlot.WhatsAppMessages)
        val sigKey = pillCustomKey(IconSlot.Message, TickSlot.SignalMessages)
        val global = IslandSettings.DEFAULTS.copy(entranceEffect = EntranceEffect.Halo)
        assertEquals(EntranceEffect.Halo, global.resolvedEntranceEffect(waKey))
        assertEquals(IconColorOption.Auto, global.resolvedEntranceColor(waKey))
        assertNull(global.pillCustomization(waKey).entranceEffect)

        val custom = global
            .withPillEntranceEffect(waKey, EntranceEffect.Sparks)
            .withPillEntranceColor(waKey, IconColorOption.Pink)
        assertEquals(EntranceEffect.Sparks, custom.resolvedEntranceEffect(waKey))
        assertEquals(IconColorOption.Pink, custom.resolvedEntranceColor(waKey))
        // Other pills keep inheriting the global effect and automatic tint.
        assertEquals(EntranceEffect.Halo, custom.resolvedEntranceEffect(sigKey))
        assertEquals(IconColorOption.Auto, custom.resolvedEntranceColor(sigKey))
        // Explicit None opts this pill out even when Home has a global flourish.
        val optedOut = custom.withPillEntranceEffect(sigKey, EntranceEffect.None)
        assertEquals(EntranceEffect.None, optedOut.resolvedEntranceEffect(sigKey))
        assertFalse(optedOut.pillCustomization(sigKey).isDefault)

        // Vice City ignores tint: switching to it clears any stored colour and further picks are ignored.
        val vice = custom.withPillEntranceEffect(waKey, EntranceEffect.Vice)
        assertEquals(EntranceEffect.Vice, vice.resolvedEntranceEffect(waKey))
        assertEquals(IconColorOption.Auto, vice.pillCustomization(waKey).entranceColor)
        assertEquals(IconColorOption.Auto, vice.resolvedEntranceColor(waKey))
        assertEquals(vice, vice.withPillEntranceColor(waKey, IconColorOption.Green))

        // Resetting only the entrance keeps the side styling; a pure entrance entry clears completely.
        val withSide = custom.withPillSide(waKey, PillSide.Left) { it.copy(color = IconColorOption.Mint) }
        val reset = withSide.resetPillEntrance(waKey)
        assertEquals(EntranceEffect.Halo, reset.resolvedEntranceEffect(waKey))
        assertEquals(IconColorOption.Auto, reset.resolvedEntranceColor(waKey))
        assertFalse(reset.pillCustomization(waKey).isDefault)
        val onlyEntrance = IslandSettings.DEFAULTS.withPillEntranceEffect(waKey, EntranceEffect.Radar)
        assertTrue(onlyEntrance.pillCustomizations.containsKey(waKey))
        assertTrue(onlyEntrance.resetPillEntrance(waKey).pillCustomizations.isEmpty())

        // Round-trip including the two new fields.
        val encoded = encodePillCustomizations(custom.pillCustomizations)
        assertEquals(custom.pillCustomizations, decodePillCustomizations(encoded))
        // Entries saved before entrance effects (only 4 fields) decode as inherit + Auto.
        val oldKey = pillCustomKey(IconSlot.Flashlight, null)
        val old = "$oldKey,lightbulb|Amber|Filled|Diamond|Glow|Pulse|1.50,|Auto|Toned|Circle|None|Static|1.00,Photo"
        val decoded = decodePillCustomizations(old).getValue(oldKey)
        assertNull(decoded.entranceEffect)
        assertEquals(IconColorOption.Auto, decoded.entranceColor)
        // Corrupt/unknown entrance values fall back cleanly; Vice normalizes its colour to Auto.
        assertTrue(decodePillCustomizations("$oldKey,,,Count,Nope,Nope").isEmpty())
        val viceDecoded = decodePillCustomizations("$oldKey,,,Count,Vice,Green").getValue(oldKey)
        assertEquals(EntranceEffect.Vice, viceDecoded.entranceEffect)
        assertEquals(IconColorOption.Auto, viceDecoded.entranceColor)
    }

    @Test
    fun `explicit entrance colours tint the flourish while Auto and Vice keep the designed palette`() {
        val accent = Color(0xFF25D366)
        val primary = Color(0xFF112233)
        val secondary = Color(0xFF445566)
        val tertiary = Color(0xFF778899)
        val auto = entranceEffectColors(EntranceEffect.Sparks, accent, primary, secondary, tertiary, IconColorOption.Auto)
        assertEquals(accent, auto.accent)
        assertEquals(primary, auto.primary)
        assertEquals(secondary, auto.secondary)
        assertEquals(tertiary, auto.tertiary)

        val pink = Color(0xFFFFB3D1)
        val tinted = entranceEffectColors(EntranceEffect.Sparks, accent, primary, secondary, tertiary, IconColorOption.Pink)
        assertEquals(pink, tinted.accent)
        assertEquals(pink, tinted.primary)
        assertNotEquals(primary, tinted.secondary)
        assertNotEquals(primary, tinted.tertiary)

        // Vice City always keeps its fixed sunset palette, whatever colour the user picked.
        val vice = entranceEffectColors(EntranceEffect.Vice, accent, primary, secondary, tertiary, IconColorOption.Pink)
        assertEquals(accent, vice.accent)
        assertEquals(primary, vice.primary)
        assertEquals(secondary, vice.secondary)
        assertEquals(tertiary, vice.tertiary)
    }

    @Test
    fun `phase 1 rows hide the unused tick while alert-only rows keep it`() {
        val phase1 = listOf(
            TickSlot.Charging,
            TickSlot.WhatsAppMessages, TickSlot.TelegramMessages, TickSlot.SignalMessages, TickSlot.DiscordMessages,
            TickSlot.Notifications, TickSlot.Browser,
            TickSlot.Calls, TickSlot.WhatsAppCalls, TickSlot.TelegramCalls, TickSlot.SignalCalls, TickSlot.DiscordCalls,
        )
        phase1.forEach { assertTrue("$it must be compact-only", it.isPhase1CompactOnly()) }
        val alertOnly = listOf(
            TickSlot.FullCharge, TickSlot.LowBattery, TickSlot.LockPulse, TickSlot.Wifi, TickSlot.Headphones,
            TickSlot.Bluetooth, TickSlot.Airplane, TickSlot.Dnd, TickSlot.Location, TickSlot.Usb, TickSlot.Hotspot,
            TickSlot.Nfc, TickSlot.PowerSave, TickSlot.Silent, TickSlot.Vibrate, TickSlot.MobileData,
            TickSlot.Navigation, TickSlot.Volume, TickSlot.Timer, null,
        )
        alertOnly.forEach { assertFalse("$it still uses its alert tick", it.isPhase1CompactOnly()) }
        assertTrue(IconEditTarget(slot = IconSlot.Message, tickSlot = TickSlot.WhatsAppMessages).isPhase1CompactOnly())
        assertTrue(IconEditTarget(slot = IconSlot.Call, tickSlot = TickSlot.SignalCalls).isPhase1CompactOnly())
        assertTrue(IconEditTarget(slot = IconSlot.Charging, tickSlot = TickSlot.Charging).isPhase1CompactOnly())
        assertFalse(IconEditTarget(slot = IconSlot.LowBattery, tickSlot = TickSlot.LowBattery).isPhase1CompactOnly())
    }

    @Test
    fun `ringing call compact labels and widths prefer the caller name`() {
        val waRinging = CallItem(callerName = "Alexandra", origin = CallOrigin.WhatsApp, state = CallState.Ringing, isVideo = true)
        assertEquals("Alexandra", waRinging.ringingLabel)
        val waActive = CallItem(callerName = "Alexandra", origin = CallOrigin.WhatsApp, state = CallState.Active, durationMs = 12_000L)
        assertTrue(IslandDimens.compactWidth(waRinging) > IslandDimens.compactWidth(waActive))
        assertEquals(96f, IslandDimens.compactWidth(waActive))
        assertEquals(0f, IslandDimens.holeWingExtraWidth(waActive))
        assertEquals("555999", CallItem(phoneNumber = "555999", state = CallState.Ringing, origin = CallOrigin.Phone).ringingLabel)
        assertEquals(CallOrigin.Signal.label, CallItem(state = CallState.Ringing, origin = CallOrigin.Signal).ringingLabel)
        val longName = CallItem(callerName = "Alexandra Isabella", state = CallState.Ringing, origin = CallOrigin.Phone)
        val cappedName = CallItem(callerName = "Alexandra!", state = CallState.Ringing, origin = CallOrigin.Phone)
        assertTrue(IslandDimens.holeWingExtraWidth(longName) > 0f)
        // Names longer than 10 characters are capped so the capsule never runs away.
        assertEquals(IslandDimens.compactWidth(cappedName), IslandDimens.compactWidth(longName))
        assertEquals(IslandDimens.holeWingExtraWidth(cappedName), IslandDimens.holeWingExtraWidth(longName))
    }

    @Test
    fun `phase 2 battery, lock and status rows preview as compact notice pills`() {
        val noticeTicks = listOf(
            TickSlot.FullCharge, TickSlot.LowBattery, TickSlot.LockPulse,
            TickSlot.Wifi, TickSlot.Headphones, TickSlot.Bluetooth, TickSlot.Airplane, TickSlot.Dnd,
            TickSlot.Location, TickSlot.Usb, TickSlot.Hotspot, TickSlot.Nfc, TickSlot.PowerSave,
            TickSlot.Silent, TickSlot.Vibrate, TickSlot.MobileData,
        )
        noticeTicks.forEach { assertTrue("$it must be a notice pill", it.isNoticePill()) }
        listOf(
            TickSlot.Charging, TickSlot.WhatsAppMessages, TickSlot.SignalCalls, TickSlot.Notifications,
            TickSlot.Browser, TickSlot.Navigation, TickSlot.Volume, TickSlot.Timer, null,
        ).forEach { assertFalse("$it is not a notice pill", it.isNoticePill()) }

        val full = previewSpecFor(IconEditTarget(tickSlot = TickSlot.FullCharge))
        val notice = full.item as NoticeItem
        assertNull(full.alert)
        assertEquals(AlertIcon.BatteryFull, notice.alert.icon)
        assertEquals("100%", notice.alert.title)
        assertEquals(TickSlot.FullCharge, notice.alert.tickSlot)
        assertEquals(IslandDimens.noticeWidth(notice.alert.title), IslandDimens.compactWidth(notice))
        assertEquals(
            IslandDimens.alertWidthWithHole(notice.alert.title, 22f, IslandDimens.PILL_WIDTH_MAX_DP),
            IslandDimens.compactWidthWithHole(notice, 22f),
        )
        val lowSpec = previewSpecFor(IconEditTarget(tickSlot = TickSlot.LowBattery))
        val lowNotice = lowSpec.item as NoticeItem
        assertNull(lowSpec.alert)
        assertEquals(AlertIcon.BatteryLow, lowNotice.alert.icon)
        assertEquals("15%", lowNotice.alert.title)
        assertEquals(TickSlot.LowBattery, lowNotice.alert.tickSlot)
        assertEquals(
            IslandDimens.alertWidthWithHole(lowNotice.alert.title, 22f, IslandDimens.PILL_WIDTH_MAX_DP),
            IslandDimens.compactWidthWithHole(lowNotice, 22f),
        )
        val lock = previewSpecFor(IconEditTarget(slot = IconSlot.LockPulse, tickSlot = TickSlot.LockPulse)).item as NoticeItem
        assertEquals(AlertIcon.Lock, lock.alert.icon)
        assertTrue(lock.alert.status)
        val noticeItem = NoticeItem(alert = IslandAlert("15%", AlertIcon.BatteryLow, 0xFFFF7A72, holdMs = 1_234L, tickSlot = TickSlot.LowBattery), entranceNonce = 7L)
        assertTrue(PresencePolicy.isTransient(noticeItem))
        assertEquals(1_234L, PresencePolicy.autoReleaseMs(noticeItem))
    }

    @Test
    fun `compact entrance accents follow each phase 1 type with a theme fallback`() {
        val fallback = Color(0xFF123456)
        assertEquals(Color(0xFF25D366), itemEntranceAccent(NotificationItem(sender = "A", message = "B", accent = 0xFF25D366), fallback))
        assertEquals(Color(0xFF5865F2), itemEntranceAccent(CallItem(origin = CallOrigin.Discord), fallback))
        assertEquals(Color(0xFF5BE38F), itemEntranceAccent(ChargingItem(percent = 50), fallback))
        assertEquals(fallback, itemEntranceAccent(IdleItem(), fallback))
        assertEquals(fallback, itemEntranceAccent(null, fallback))
    }

    @Test
    fun `off status alerts show a cross tick while on alerts keep the check`() {
        fun look(glyph: TickGlyph) = EffectiveTickLook(
            glyph = glyph,
            shape = TickShape.Circle,
            color = IconColorOption.Auto,
            fill = PillIconFill.Toned,
            effect = PillIconEffect.None,
            animation = PillContentAnimation.Static,
            animationSpeed = 1f,
            variant = PillContentVariant.Original,
        )
        val offWifi = IslandAlert("", AlertIcon.WifiOff, 0xFF8E97A8, 1_500L, status = true, active = false, tickSlot = TickSlot.Wifi)
        val offBluetooth = IslandAlert("", AlertIcon.BluetoothOff, 0xFF8E97A8, 1_500L, status = true, active = false, tickSlot = TickSlot.Bluetooth)
        val offLocation = IslandAlert("", AlertIcon.LocationOff, 0xFF8E97A8, 1_500L, status = true, active = false, tickSlot = TickSlot.Location)
        val onWifi = IslandAlert("", AlertIcon.Wifi, 0xFF7FE3F0, 1_500L, status = true, active = true, tickSlot = TickSlot.Wifi)
        val check = look(TickGlyph.Check)
        listOf(offWifi, offBluetooth, offLocation).forEach { assertEquals(TickGlyph.Cross, alertTickGlyph(it, check)) }
        assertEquals(TickGlyph.Check, alertTickGlyph(onWifi, check))
        // The new Cross glyph is selectable and explicit glyph customisation still wins.
        assertTrue(TickGlyph.Cross in TickGlyph.entries && TickGlyph.Cross.label.isNotBlank())
        assertEquals(TickGlyph.Star, alertTickGlyph(offWifi, look(TickGlyph.Star)))
        assertEquals(TickGlyph.Cross, alertTickGlyph(onWifi, look(TickGlyph.Cross)))
        // Active status pulses (unlock, lock) and non-status notices keep their own glyph.
        val unlock = IslandAlert("", AlertIcon.Unlock, 0xFFA9E8C6, 1_600L, status = true, active = true)
        assertEquals(TickGlyph.Check, alertTickGlyph(unlock, check))
        val low = IslandAlert("15%", AlertIcon.BatteryLow, 0xFFFF7A72, 2_600L, active = false, tickSlot = TickSlot.LowBattery)
        assertEquals(TickGlyph.Check, alertTickGlyph(low, check))
        assertEquals(TickGlyph.Alert, alertTickGlyph(low, look(TickGlyph.Alert)))
    }
}
