# Luma 1.1.2 — Notas de la versión

**Fecha:** 26 de diciembre de 2026 · **Paquete:** `com.floatingisland.app` · **versionCode:** 4 · **versionName:** 1.1.2
**Archivo:** [`luma-1.1.2.apk`](luma-1.1.2.apk) (1 665 215 bytes · ~1,67 MB) · **Firma:** clave de distribución Luma (autofirmada, RSA 4096)
**Requisitos:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

Luma convierte el hueco de la cámara de tu móvil en una **isla dinámica**: una cápsula negra que flota
por encima de cualquier app y se transforma en tarjetas vivas para música, carga, linterna,
notificaciones, llamadas, clima o VPN. La 1.1.0 fue la primera **release firmada y empaquetada** del
proyecto (marca Luma, iconos personalizables, correcciones y efectos); la 1.1.1 añadió la selección
individual de avisos de estado (con casillas) y la **1.1.2** la deja con **interruptores del mismo estilo
que el resto de switches** de la app.

---

## ✨ Novedades de la 1.1.2

### Elige con interruptores qué avisos de estado aparecen en la píldora
- En **Home → Bloqueo y pantalla → Avisos de estado del sistema** hay ahora una lista de **13
  interruptores** (uno por fila, con el icono real de cada aviso en su burbuja, el nombre y un `Switch`
  Material 3 a la derecha, igual que el resto de switches de Home): **Wi‑Fi, Auriculares, Bluetooth,
  Modo avión, No molestar, Ubicación (GPS), USB, Punto de acceso, NFC, Ahorro de batería, Modo silencio,
  Modo vibración y Datos móviles**. Encendido = aparece en la píldora; apagado = ese cambio de estado no
  muestra ningún pulso y el icono y el texto se atenúan (el icono usa la variante «off»).
- El icono de cada fila respeta la personalización del editor de iconos (mismo glifo y variantes que en
  las píldoras y avisos).
- El interruptor general «Avisos de estado del sistema» sigue actuando como maestro (si está apagado no
  aparece ninguno y la lista se oculta). La cabecera muestra el contador «Elige qué avisos quieres ver
  (13/13)» y un botón **«Quitar todos» / «Marcar todos»** para activarlos o desactivarlos de golpe.
- La selección se guarda en DataStore (`disabled_status_pulses`, por defecto vacío = todos activados) y
  se aplica al instante en el overlay: un aviso apagado no genera pulso aunque el sistema cambie.
- Capturas: `185_emulator_home_status_pulse_switches.png` (todos encendidos, 13/13) y
  `186_emulator_home_status_pulse_switches_off.png` (Wi‑Fi y Ubicación (GPS) apagados, contador 11/13).

### Cambios de la 1.1.1
- Selección individual de los 13 avisos de estado (en la 1.1.1 con casillas; en la 1.1.2 con interruptores
  como el resto de la app): antes solo existía un interruptor global para todos.

---

## ✨ Novedades incluidas desde la 1.1.0

### Marca e imagen
- **Rebrand a Luma**: nombre, textos del sistema en español y lema «Tu isla dinámica sobre cualquier app».
- **Icono nuevo**: adaptive icon aurora medianoche con cápsula, destello y punto menta; capa `monochrome`
  para iconos temáticos e icono de estado rediseñado. Se mantiene el `applicationId` y los nombres internos.

### Isla, píldoras y tarjetas
- **Candado al bloquear y al desbloquear**: la píldora de bloqueo aparece también al desbloquear, con el
  candado abriéndose (la animación inversa) sobre la pantalla de bloqueo, su tic y el efecto de entrada.
  El keyguard ya no se confunde con la persiana y `USER_PRESENT` llega en Android 14+.
- **Hueco de cámara en directo sobre la barra de estado**: la hoja de ajustes ya no muestra una imagen de
  previsualización; al abrirla, la **píldora real** se ancla arriba sobre la barra de estado y el cutout
  físico, y se ajusta en tiempo real con los sliders de ancho/alto. Si no hay sesión de overlay, un aviso
  ofrece «Activar» (Accesibilidad).
- **Hora completa con horas de dos dígitos**: «10:05», «11:59» y «12:00» ya no se recortan como «10:…»;
  la cápsula Idle con hueco crece 5 dp por ala (90 → 100 dp con hueco de 22 dp) manteniendo el hueco
  centrado. El resto de píldoras y avisos conservan su ancho.
- **Despliegue desde la cámara**: al cerrar la persiana de notificaciones (o volver la barra de estado) la
  píldora compacta se despliega desde el centro —la cámara frontal— hacia los lados, en lugar de aparecer
  de golpe. Animación de capa (sin recomposiciones ni relayout por frame).
- **Tailscale**: la píldora Off ya no tapa a Idle (prioridad dinámica), permanece visible al deslizar entre
  píldoras activas y su tarjeta es minimalista (100 dp). Conecta/desconecta la VPN con un toque y muestra
  el estado real.
- **Avisos y bloqueo**: candado animado, tic animado, avisos de estado sin texto (Wi‑Fi, auriculares,
  Bluetooth, modo avión, No molestar, ubicación, USB, hotspot, NFC, ahorro de batería, silencio/vibración,
  datos móviles) y 8 animaciones de entrada (Ninguna, Chispas, Radar, Ondulado, Halo, Pixels, Vice City y
  Halftone) con **previsualización en vivo** encima de los chips.

### Llamadas y mensajería
- **Iconos de WhatsApp y Telegram en las píldoras de llamada**: las llamadas VoIP muestran el logo de la
  app en el ala derecha (con hueco) o junto a la burbuja (píldora clásica) en lugar de las siglas
  «WA» / «TG». Las llamadas telefónicas conservan «Tlf» y las llamadas en curso su temporizador.
- **Mensajes que ya no se confunden con llamadas**: la acción «Responder» (respuesta inline con
  `RemoteInput`) de un mensaje de WhatsApp o Telegram ya no se interpreta como contestar una llamada; las
  notificaciones de llamada perdida o registro de llamada tampoco se muestran como llamada activa. Las
  llamadas reales (CallStyle, categoría `call` o respuesta + rechazar/colgar) siguen funcionando.
- **Mensajes de WhatsApp / Business y Telegram / X / Plus** con remitente, vista previa y respuesta inline
  real; **llamadas VoIP** de voz y vídeo con Responder / Rechazar / Colgar / Silenciar.

### Ajustes y personalización
- **Home reorganizada por naturaleza**: Carga y batería · Isla y reposo · Mensajería · Llamadas y
  notificaciones · Música, linterna y volumen · Red y tiempo · Bloqueo y pantalla.
- **«Restablecer valores»** en ajustes de la isla, con confirmación: vuelve todo a los valores por defecto
  sin tocar Accesibilidad ni acceso a notificaciones.
- **Iconos personalizables**: tic derecho con 8 dibujos, 5 cuadros y color; **29 iconos** de píldoras,
  avisos y tarjetas con 2–6 dibujos y color propio, editables desde Home y Ajustes.
- **Apariencia**: Material You dinámico o 6 paletas de acento, hoja Material 3 en español, auto-colapso,
  vibración táctil, motor de overlay Auto / Sistema / Accesibilidad, etc.

### Base
- **173 tests unitarios** en verde (67 `island-core` + 106 `:app`), **71 goldens** de referencia.
- **R8 + shrinkResources**, Baseline Profile de clases empaquetado (`assets/dexopt/baseline.prof`).
- Consumo medido en Nothing A065 (Android 16): **≈ 0,10 %/h** de media en uso mixto (≈ 0,04 %/h con la
  pantalla apagada).

---

## 📦 Contenido de `releases/`

| Archivo | Qué es |
|---|---|
| `luma-1.1.2.apk` | APK release firmado, minificado con R8 y alineado con zipalign. Instalable directamente. |
| `luma-1.1.2-mapping.txt.gz` | Mapping de R8 comprimido (para desofuscar trazas de fallos de esta versión). |
| `SHA256SUMS.txt` | Hashes SHA-256 del APK y del mapping. |
| `RELEASE_NOTES.md` | Este documento. |

**SHA-256 del APK:**

```
168414481d823bb8ceed41dd2ea2f99a933bf3ba978c90bfb3bb21b896e35197  luma-1.1.2.apk
```

**Huella del certificado de firma (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

La clave y sus credenciales están en `signing/` (`luma-release.jks` + `keystore.properties`) para poder
regenerar el APK con la misma firma. Es una clave **autofirmada de distribución personal** (no emitida por
una CA): Android la acepta para instalar por sideload, pero si algún día se publica en Google Play habrá
que usar una clave de subida propia. Véase `signing/README.md`.

---

## 📲 Instalación

### Desde el móvil
1. Copia `luma-1.1.2.apk` al teléfono (o descárgalo del repositorio).
2. Abre el archivo con el gestor de archivos y permite «Instalar apps desconocidas» para esa app cuando lo pida.
3. Abre **Luma** y pulsa **Activar isla flotante sobre apps**: si lo pide, activa el servicio de
   **Accesibilidad** de Luma y concede **acceso a notificaciones** y el permiso de **notificaciones**.

### Por ADB
```powershell
adb install -r releases\luma-1.1.2.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

> **Importante si venías del APK de depuración:** este APK está firmado con la clave release de Luma, no
> con la clave de debug. Android no permite actualizar por encima de una instalación con otra firma
> (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Desinstala primero la versión anterior (se pierden los ajustes
> de la app) e instala este APK. A partir de aquí, las próximas releases firmadas con la misma clave se
> instalarán encima sin problema.

### Permisos que usa Luma
- **Accesibilidad**: dibujar la isla por encima de la barra de estado, la pantalla de bloqueo y apps a
  pantalla completa (motor recomendado). Alternativa: «Dibujar sobre otras apps» (overlay del sistema).
- **Acceso a notificaciones**: píldoras de mensajes, WhatsApp, Telegram, llamadas, clima, Tailscale…
- **Notificaciones**: aviso permanente del servicio de overlay en primer plano.
- **Teléfono** (`READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`): píldora/tarjeta de llamadas
  telefónicas. Opcional; la app funciona sin concederlo (las llamadas del teléfono no aparecerán).

---

## 🔁 Reproducir esta release

```powershell
# Requisitos: JDK 17 + Android SDK Platform 35
.\gradlew.bat :island-core:test :app:testDebugUnitTest :app:assembleRelease
# → app\build\outputs\apk\release\app-release.apk  (firmado con signing/luma-release.jks)
```

La configuración de firma se lee de `signing/keystore.properties`; si ese archivo no existe, el build
genera un APK release sin firmar (`app-release-unsigned.apk`).
