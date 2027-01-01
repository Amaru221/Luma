package com.floatingisland.core.model

/** Which parts of an Idle widget are shown (main style or an extra simultaneous Idle widget override). */
enum class IdleWidgetStyle(val label: String) {
    Both("Reloj + tiempo"),
    Clock("Reloj"),
    Weather("Tiempo"),
}
