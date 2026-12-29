package com.floatingisland.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.floatingisland.app.events.WeatherOnline
import com.floatingisland.app.events.WeatherOnlineStatus
import com.floatingisland.app.events.WeatherReading
import com.floatingisland.app.i18n.Text

/**
 * Visible weather-source / location notice shown on Home under the Weather switch. Makes it explicit
 * whether the reading came from the phone's weather app, from Open-Meteo with an approximate **IP**
 * location (with its caveats), or from Open-Meteo using the device's **GPS** location.
 */
@Composable
fun WeatherSourceNotice(
    reading: WeatherReading?,
    online: WeatherOnlineStatus,
    locationGranted: Boolean,
    onRefresh: () -> Unit,
    onUseGps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onlineReading = reading != null && reading.sourcePackage == WeatherOnline.SOURCE_PACKAGE
    val method = reading?.locationSource.orEmpty()
    val isIp = onlineReading && method == WeatherOnline.METHOD_IP
    val isGps = onlineReading && method == WeatherOnline.METHOD_GPS
    val accent = when {
        isIp -> Color(0xFFFFC26B)
        isGps -> Color(0xFF5BE38F)
        reading != null -> Color(0xFF7FE3F0)
        else -> MaterialTheme.colorScheme.primary
    }
    val badge = when {
        isIp -> "Ubicación por IP (aprox.)"
        isGps -> "Ubicación por GPS"
        reading != null -> "Notificación del teléfono"
        else -> "Open-Meteo"
    }
    val title = when {
        reading == null && online.loading -> "Buscando el tiempo…"
        reading == null && online.error -> "Tiempo no disponible"
        onlineReading -> "Tiempo real · Open-Meteo"
        reading != null -> "Tiempo · app del teléfono"
        else -> "Tiempo real"
    }
    val body = when {
        reading == null && online.error ->
            "No se pudo consultar Open-Meteo (sin conexión o ubicación no disponible). Se reintentará automáticamente."
        reading == null ->
            "Esperando la notificación de la app del tiempo del teléfono o la consulta a Open-Meteo por internet."
        isIp ->
            "Aviso IP: ubicación aproximada por tu dirección de internet. Puede fallar con VPN, datos móviles o redes compartidas; no se usa tu GPS. Puedes conceder ubicación para usar el GPS."
        isGps ->
            "Aviso GPS: se usa la ubicación del dispositivo (GPS/red) para pedir el tiempo a Open-Meteo."
        else ->
            "Lectura tomada de la notificación de la app del tiempo del teléfono. Si deja de notificar, Luma usará Open-Meteo por internet."
    }
    val summary = reading?.let { w ->
        listOfNotNull(
            "${w.temperatureC}° ${w.condition}",
            w.location.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIp || isGps) Icons.Rounded.Public else Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary != null) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = accent,
                maxLines = 1,
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = if (isIp) Color(0xFFFFD9A0) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = onRefresh,
                enabled = !online.loading,
                modifier = Modifier.height(32.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (online.loading) "Actualizando…" else "Actualizar",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            if (!isGps) {
                TextButton(
                    onClick = onUseGps,
                    modifier = Modifier.height(32.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (locationGranted) "Usar GPS" else "Permitir GPS",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
