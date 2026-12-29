package com.floatingisland.app.data

import com.floatingisland.core.model.IdleItem

/**
 * True when the Idle widget has real weather to show: the user enabled the Weather switch (or it is
 * the curated Demo sample, marked with the synthetic "Demo" source) and a weather reading was synced.
 * Without real data the Idle pill/card must never show the built-in demo values (22° Newcastle).
 */
fun IdleItem.hasWeatherFor(settings: IslandSettings): Boolean {
    val source = weatherSource?.trim().orEmpty()
    return source.isNotEmpty() && (settings.pillWeatherEnabled || source == "Demo")
}
