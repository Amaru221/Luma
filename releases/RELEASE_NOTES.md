# Luma 1.3.6 — Notas de la versión

**Fecha:** 29 de diciembre de 2026 · **Paquete:** `com.floatingisland.app` · **versionCode:** 13 · **versionName:** 1.3.6
**Archivo:** [`luma-1.3.6.apk`](luma-1.3.6.apk) (1 669 163 bytes · ~1,67 MB) · **Firma:** clave de distribución Luma (autofirmada, RSA 4096)
**Requisitos:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

La **1.3.6** pule la hoja de Ajustes y reorganiza Inicio: la ventana «Apariencia, cámara y overlay» ocupa
toda la pantalla útil (sin recortes arriba y con «Restablecer valores» / «Listo» siempre accesibles), el
botón de acceso sube justo debajo de la tarjeta «Isla flotante activa», se elimina la animación de entrada
duplicada de Ajustes y se retira el antiguo «Ajuste vertical (arriba)» que no hacía nada.

---

## ✨ Novedades de la 1.3.6

### 🪟 Hoja «Apariencia, cámara y overlay» a pantalla completa
- El diálogo fuerza su ventana a `MATCH_PARENT × MATCH_PARENT` y la hoja ocupa toda la altura disponible
  bajo la barra de estado (ya no se queda acortada por arriba).
- El contenido tiene `navigationBarsPadding` fuera del scroll y el pie con **«Restablecer valores»** y
  **«Listo»** siempre se alcanza al desplazarse; el scroll sigue sin cerrar la hoja.

### 🏠 Inicio: acceso a Ajustes arriba y sin duplicados
- **«Apariencia, cámara y overlay»** está ahora justo **debajo de la tarjeta «Isla flotante activa»**
  (antes al final de Inicio).
- **Animación de entrada** estaba duplicada (Inicio y Ajustes): se queda solo en **Inicio**, con su
  vista previa y sus chips en carrusel; se eliminó de Ajustes → Avisos (la sección pasa a llamarse «Avisos»).
- **Eliminado «Ajuste vertical (arriba)»** de Ajustes → Isla: no tenía efecto visible con el hueco de
  cámara activo y su función la cubren ahora las **flechas ↑ ↓ ← →** y **Restablecer** (que sí mueven la
  píldora y el hueco juntos).

---

## ✨ Novedades de la 1.3.5

### 🛡️ Arreglo crítico de la pantalla de bloqueo
- **Eliminado el blur nativo de ventana** de los overlays y del diálogo de Ajustes (`FLAG_BLUR_BEHIND`,
  `setBlurBehindRadius`, `setBackgroundBlurRadius`): era lo que dejaba inutilizable la pantalla de bloqueo
  en el Nothing A065.
- **Protección extra:** con la pantalla bloqueada (`KeyguardManager.isKeyguardLocked`) la ventana
  fullscreen de la isla permanece siempre en modo *passthrough* (`FLAG_NOT_TOUCHABLE`), nunca táctil,
  aunque hubiera una tarjeta expandida; los gestos de desbloqueo, PIN y huella siempre pasan. La píldora
  compacta sigue siendo la única zona táctil (arriba, su tamaño normal).
- Release **1.3.4 retirada** de GitHub y sustituida por la **1.3.5**.

### 🫧 Liquid Glass visual (sin blur de ventana)
- Se conserva el **cristal claro y neutro** estilo iPhone/Astro dibujado por Compose: escarcha blanco-azulada
  translúcida (~0,28–0,44), brillo lechoso diagonal, velo central para legibilidad, cáusticas blancas,
  gotas de luz, **borde blanco nítido con halo**, doble línea de refracción, destellos especulares y luz
  inferior con un toque del acento.
- **Tarjetas en cristal:** las 16 tarjetas usan fondos translúcidos (~34 %) que dejan ver el cristal de
  detrás y llevan encima el marco de cristal; en modo Normal todo sigue opaco como siempre.

---

## ✨ Novedades de la 1.3.4

### 🫧 Liquid Glass real (estilo iPhone/Astro)
- **Desenfoque real del fondo:** en Android 12+ (cuando el sistema tiene activado el blur entre ventanas)
  las ventanas de la isla y el diálogo de Ajustes usan `setBlurBehindRadius` + `FLAG_BLUR_BEHIND`: la app
  o el fondo de pantalla de detrás se ve **desenfocado** a través del cristal, como en el centro de control.
- **Cristal claro y neutro:** capa base escarchada gris-blanco azulada mucho más transparente (alfa
  ~0,28–0,44), reflejos muy sutiles del tema, brillo lechoso diagonal, velo central suave para que el texto
  blanco se lea, sombra interior, cáusticas blancas y **gotas de luz**; se acabaron el fondo negro y los
  colores fuertes de prototipo.
- **Borde y refracción:** borde blanco nítido de 1,4 dp con **halo exterior**, doble línea interior de
  refracción (oscura + luz reflejada), destellos especulares y luz inferior casi blanca con un toque del
  acento.
- **Al abrir una tarjeta** se añade un scrim oscuro suave (26 %) sobre el fondo desenfocado para que la
  tarjeta destaque como un panel de cristal.

### 🃏 Liquid Glass también en las tarjetas
- En modo Liquid Glass, **las 16 tarjetas** (Música, Tiempo/Idle, Carga, Notificación, Llamada, Tailscale,
  Linterna, Grabación, Timer, Controles, Volumen, Transferencia, QR, Notas, Navegación y Búsqueda) pasan a
  tener **fondos translúcidos** (el arte oscuro de cada tarjeta se mezcla al ~34 % con el cristal y el
  desenfoque de detrás), conservando los acentos y colores propios de cada tarjeta; el marco de cristal
  (borde luminoso, brillo y refracción) se dibuja encima de todo el contenido.
- En modo **Normal** las tarjetas mantienen exactamente su diseño opaco original (goldens intactos).

---

## ✨ Novedades de la 1.3.3

### 💬 Logo de WhatsApp corregido
- El vector de WhatsApp usa `fillType="evenOdd"`: el globo se dibuja con el teléfono recortado en su
  interior (antes se rellenaba como una mancha sólida). El logo de Telegram se mantiene igual. Goldens de
  marca actualizados y verificados.

### 🎯 Solo lo esencial activado por defecto
- **Activados de fábrica:** Píldora de carga, Aviso de batería baja, Píldora en reposo (Idle),
  Mensajes de WhatsApp, Mensajes de Telegram, Llamadas, Reproductor (música y vídeo), Linterna, Volumen,
  Bloqueo/desbloqueo y Avisos de estado (solo Wi‑Fi, Auriculares, Bluetooth, Modo avión y No molestar).
- **Desactivados por defecto (se activan en un toque):** Aviso de carga completa, Llamadas de WhatsApp y
  Telegram, Notificaciones genéricas, Navegador, Navegación, Tiempo, Tailscale y los avisos de estado de
  Ubicación, USB, Punto de acceso, NFC, Ahorro de batería, Silencio, Vibración y Datos móviles.
- **Categorías de notificación independientes:** los mensajes de WhatsApp/Telegram ya no dependen del
  interruptor genérico «Notificaciones»; Navegador y Navegación tampoco. Cada categoría tiene su propio
  switch y las apps de chat funcionan con su switch aunque Notificaciones esté apagado.

### 🃏 Tarjetas siempre centradas aunque la píldora esté desplazada
- El desplazamiento de las flechas se aplica a la **píldora compacta y avisos**; al expandirse en tarjeta,
  el desplazamiento se desvanece con la animación de apertura (horizontal y vertical) y la tarjeta queda
  **perfectamente centrada** en pantalla (también la del tiempo y el resto), sin salirse por los lados.
  El efecto de entrada acompaña la misma trayectoria.

### 📷 El hueco de cámara sigue a la píldora al moverla
- «Rodear el hueco de la cámara» y su calibración (ancho/alto) **se conservan al mover la píldora**; el
  hueco y la guía roja con aro blanco se desplazan con ella en la vista previa, de modo que puedes encajar
  la cápsula con la cámara frontal aunque en tu dispositivo esté en otra posición (esquina, lateral…).
- **Restablecer** devuelve la píldora arriba al centro con su hueco calibrado. Al expandirse, la tarjeta
  se centra y mantiene el margen superior calculado para el alto del hueco.

---

## ✨ Novedades de la 1.3.2

### 🎠 Selectores en carrusel horizontal
- Nuevo componente reutilizable **`ChoiceCarousel`**: una sola fila desplazable en horizontal (con
  separación uniforme y desplazamiento suave) en lugar de chips que se parten en varias líneas.
- **Editor por píldora** (`IconSlotEditorDialog` y «Otros iconos»): los **iconos**, los **colores**, los
  **ticks** (dibujo y cuadro) y el **color del tic** van en carrusel horizontal; el editor queda más
  compacto y con menos scroll vertical.
- **Ajustes de la isla:** paleta de acento, **estilo de la píldora**, widget en reposo, velocidad de
  animación, animación de entrada y motor del overlay también usan carrusel horizontal.
- **Inicio:** los chips de **estilo de la píldora** y de **animación de entrada** van en carrusel.

---

## ✨ Novedades de la 1.3.1

### 🫧 Liquid Glass refinado (menos negro, más cristal)
- Cuerpo de cristal **mucho más translúcido** (alfa ~0,36–0,58) con escarcha azul hielo arriba y azul
  profundo abajo, en lugar del fondo casi negro anterior: el fondo o la app de detrás tiñen el cristal.
- **Cáusticas más brillantes** del tema (primario, secundario y terciario) y del acento del aviso, brillo
  líquido lechoso diagonal, **blobs cáusticos** interiores y **gotas de luz** suspendidas.
- **Borde luminoso** más rico (blanco → primario → blanco → terciario → secundario → blanco) con **halo
  exterior**, doble línea de refracción interior, destellos especulares más largos y **luz de lente** en
  el borde inferior. En la vista previa sobre fondo de colores la luminancia media del cristal sube de
  ~110 a ~170/255 manteniendo un centro suave más oscuro para que el texto blanco siga leyéndose.

### 🎯 Mover la isla: ahora sí se mueve
- **Corregido el bug** por el que la isla quedaba fija: el overlay solo recalculaba la posición de la
  ventana compacta si estaba visible/en primer plano; al mover la isla desde la hoja (con la app delante)
  se reutilizaban los parámetros antiguos. Ahora los parámetros se reconstruyen siempre y se aplican al
  volver a la pantalla de inicio.
- La **píldora de vista previa de la hoja** también sigue a las flechas en directo (se desplaza con
  `X · Y dp` y pasa a cápsula clásica sin hueco), así se ve el movimiento mientras se pulsa.
- Verificado en emulador: con **X +18 dp** la ventana compacta pasa de `x=360` a `x=414` px sobre el
  launcher. **Restablecer** devuelve `X +0 · Y +0` y la cápsula al centro-arriba con hueco.

### 🖌️ Tic derecho individual de cada píldora
- Cada píldora/aviso con tic tiene su **propio estilo independiente** (`TickSlot`: Carga, Carga completa,
  Batería baja, Mensajes/Llamadas de WhatsApp, Mensajes/Llamadas de Telegram, Llamadas, Notificaciones,
  Navegador, Navegación, Bloqueo, Volumen, Temporizador y los 13 avisos de estado), persistido en
  DataStore (`tick_glyph_<Píldora>`, `tick_shape_<Píldora>`, `tick_color_<Píldora>`).
- El editor de cada fila en Inicio cambia **solo el tic de esa píldora** (dibujo, cuadro y color); por
  ejemplo el tic de WhatsApp y el de Telegram pueden ser distintos. Se mantiene compatibilidad con los
  ajustes globales anteriores como valor por defecto.
- **Eliminado «Editar tic derecho» de Ajustes → Iconos**: allí solo queda la explicación y «Otros iconos
  (Demo/Lab)». Los avisos usan su tic propio según su ranura/marca.

### 💬 Logos de WhatsApp y Telegram también en Inicio
- Las filas **Mensajes de WhatsApp / Llamadas de WhatsApp** muestran el **logo de WhatsApp** y las de
  **Telegram** el **logo de Telegram** por defecto (junto con el icono de la app en la píldora, tarjeta y
  pulso que ya estaban). Si cambias el dibujo del icono «Mensaje»/«Llamada» o su color, se respeta.

### 🪟 Hoja «Apariencia, cámara y overlay» sin cierres accidentales
- Sustituido `ModalBottomSheet` por una **hoja a pantalla casi completa propia** dentro de un diálogo:
  el gesto de arrastre para cerrarla competía con el scroll interno y a veces la cerraba al llegar al
  fondo y hacer scroll hacia arriba. Ahora **solo** cierran la X, «Listo», tocar fuera (scrim) o Atrás;
  el scroll nunca la cierra.

---

## ✨ Novedades de la 1.3.0

### 💬 Iconos de WhatsApp y Telegram por defecto en la píldora
- Los mensajes de **WhatsApp / WhatsApp Business** muestran el **logo de WhatsApp** en lugar de la inicial
  del remitente, tanto en la cápsula normal como en la cápsula con hueco, en la tarjeta de notificación y
  en el pulso compacto al llegar el mensaje.
- Los mensajes de **Telegram / Telegram X / Plus Messenger** muestran el **logo de Telegram** con su azul
  de marca en los mismos sitios.
- Si personalizas el icono «Mensaje» en el editor de iconos, tu dibujo/color manda; si solo cambias el
  color, el logo de la app toma ese color.

### 🫧 Liquid Glass: elige entre Normal y Liquid Glass
- Nuevo apartado **Estilo de la píldora** en Inicio (y en Ajustes → Apariencia) con **vista previa en
  vivo** sobre un fondo de colores y dos opciones: **Normal** (la cápsula negra clásica) y **Liquid Glass**.
- **Liquid Glass** es un cristal translúcido dibujado por completo en la fase de dibujo (sin coste en
  reposo): cuerpo esmerilado oscuro que deja teñirse por la app/fondo de detrás, **cáusticas de color**
  del tema, brillo líquido diagonal, sombra interior, **borde luminoso** con línea de refracción, reflejos
  especulares y luz de lente en el borde inferior. El acento de los avisos tiñe el cristal.
- Se aplica al instante a la **píldora compacta, avisos, tarjetas** (marco de cristal) y **píldoras
  apiladas**, en el overlay real, Demo/Lab y en la vista previa de animaciones de entrada. Se guarda en
  DataStore (`pill_style`) y es reversible a Normal en un toque. Por defecto sigue siendo **Normal**.

### 🎯 Hueco de cámara: guía roja con aro blanco, alto real y flechas de movimiento
- **Guía visible:** con la hoja de Ajustes abierta, la píldora real anclada arriba muestra el hueco
  **relleno en rojo con un aro blanco** (y halo suave) que sigue en directo a los sliders de **ancho** y
  **alto**, para ver exactamente qué zona ocupa la cámara.
- **El alto ahora sí agranda la cápsula:** la cápsula compacta crece con el hueco (34 dp de siempre hasta
  **38 dp** con un hueco de 30 dp; radio = mitad del alto), se mantiene centrada en el cutout y el margen
  superior de las tarjetas se recalcula (21 dp con 22 → 27 dp con 30). La ventana compacta, la zona
  táctil, el anillo de carga, la píldora con hueco y la vista previa usan la nueva altura.
- **Flechas de movimiento** justo debajo de los sliders de ancho y alto: **↑ ↓ ← →** desplazan la isla en
  pasos de **2 dp** desde su posición arriba-centro (con indicador `X · Y dp`), con botón **Restablecer**
  siempre disponible que la devuelve arriba al centro y al ajuste vertical por defecto. El
  desplazamiento se guarda en DataStore (`island_offset_x_dp` / `island_offset_y_dp`).
- Al mover la isla fuera del centro-arriba se usa la **cápsula clásica** (el hueco físico solo está en el
  centro superior del display) y el ajuste al hueco se reactiva solo al volver a Restablecer.

---

## ✨ Novedades de la 1.2.0

### 🎬 El reproductor también controla vídeos (YouTube, Flow…)
- Las sesiones de **vídeo** publican su `MediaSession` de otra forma que la música: mientras cargan están
  en `BUFFERING` (no en `PLAYING`), muchas veces **sin título ni carátula** y con acciones de transporte
  incompletas. Nueva lógica pura `MediaSessionPolicy` (con tests) para detectarlas y controlarlas:
  - se selecciona cualquier sesión **activa** (reproduciendo, cargando o avanzando rápido) aunque no
    tenga metadatos; si no, una sesión pausada que sí los tenga;
  - las sesiones sin metadatos muestran el **nombre de la app** como título y el botón correcto
    (**pausa** mientras carga/reproduce, **play** en pausa) con la posición avanzando solo al reproducir;
  - si la app de vídeo ignora el transporte (`pause/play/skip`), se envía la **tecla multimedia** de
    respaldo tras comprobar que el estado no cambió;
  - la posición y los controles (play/pausa, anterior/siguiente, avanzar en la barra) funcionan igual
    que con música; el switch de Inicio ahora se llama **«Reproductor (música y vídeo)»**.
- Nuevo **Video test** en la pestaña Live: crea una sesión tipo vídeo (sin metadatos, `BUFFERING` →
  `PLAYING`, sin acciones de salto) para probar este camino en emulador sin instalar YouTube.

### ✨ Chispas, Radar y Ondulado renovados
- **Chispas:** estallido de brasas con **cola en tres tramos**, halo suave, destellos en cruz en las
  chispas grandes, polvo fino que asciende con parpadeo y pulso radial cálido detrás de la cápsula.
- **Radar:** cuatro **anillos** con doble trazo (glow + núcleo), barrido construido con **cuñas en estela**
  que giran con la aguja, aguja luminosa con cabeza brillante, **ecos** en el anillo exterior que se
  encienden al pasar el haz y blips que recorren cada ping.
- **Ondulado:** cuatro olas con **envolvente** que se desvanece en los extremos, halo + brillo + núcleo,
  longitud de onda que cambia al expandirse, fases opuestas arriba/abajo y **cuentas de luz** en las
  crestas.

### 🎨 Iconos y tic por píldora, en cada fila de Inicio
- **Fuera el editor global «Personalizar iconos»**: ahora cada fila de interruptor en Inicio lleva una
  **burbuja de icono con lápiz**. Al tocarla se abre el editor de **esa** píldora o aviso: sus dibujos,
  su color y, cuando el aviso lleva tic, también el **tic derecho** (dibujo, cuadro redondo/cuadrado/
  rombado/sin cuadro y color).
- La propia fila muestra el icono y el color elegidos (atenuados si el interruptor está apagado), y los
  13 avisos de estado tienen su editor individual (icono + tic). Las filas sin icono propio pero con
  aviso (carga completa, avisos de estado) abren el editor del tic.
- En **Ajustes → Iconos** quedan dos accesos directos: **Editar tic derecho** y **Otros iconos
  (Demo/Lab)** para las píldoras de demo sin interruptor en Inicio (temporizador, grabación,
  transferencia, QR, notas y búsqueda). Todo se sigue guardando en DataStore y se aplica al instante.

---

## ✨ Novedades de la 1.1.3

### «Acerca de la versión» + actualizaciones desde GitHub Releases
- **Botón «Acerca de la versión»** al final de Home. Abre un diálogo que muestra la versión instalada
  (`versionName` y `versionCode`) y **comprueba automáticamente** si hay una release más nueva en
  [`github.com/Amaru221/Luma/releases`](https://github.com/Amaru221/Luma/releases).
- Estados del diálogo: «Buscando actualizaciones…», «Tienes la última versión publicada (vX.Y.Z)», «Todavía
  no hay ninguna release publicada», «Nueva versión vX.Y.Z disponible» con tamaño, fecha, **notas de la
  release**, enlace «Ver en GitHub», barra de progreso durante la descarga, aviso del instalador de
  Android y mensajes de error claros (sin conexión, límite de la API de GitHub, etc.).
- **«Descargar e instalar» en un toque:** pide el permiso «Instalar apps desconocidas» (abre el ajuste
  «Permitir desde esta fuente» y al volver continúa solo), descarga el APK de la release, lo verifica y
  lanza el instalador del sistema.
- **Siempre engancha la release nueva:** lee `releases?per_page=30`, descarta borradores y
  prereleases, exige un APK y elige la **versión más alta** comparando versiones numéricas
  (`v1.10.0` > `v1.9.9`), nunca el orden de la lista de GitHub. Convención de publicación: tag
  `vX.Y.Z` y asset `luma-X.Y.Z.apk` (si hay varios APKs, prefiere el que coincide con el tag).
- **Instalación a prueba de fallos:** antes de instalar comprueba el tamaño y el **SHA-256** publicado por
  GitHub (`digest`), que el APK sea de Luma y tenga un `versionCode` mayor y que esté **firmado con la
  misma clave** que la app instalada (evita `INSTALL_FAILED_UPDATE_INCOMPATIBLE`), usa una sesión
  `PackageInstaller` con receptor de resultado y muestra mensajes claros si Android rechaza la instalación.
  Si vienes de un APK de depuración (otra firma), el updater te lo dice: desinstala e instala la release de
  GitHub una vez; a partir de ahí las actualizaciones funcionan solas.
- **Permisos nuevos:** `INTERNET` (consultar GitHub y descargar el APK) y `REQUEST_INSTALL_PACKAGES`
  (instalar la actualización; el usuario debe activar «Permitir desde esta fuente»).
- **Cómo publicar la próxima release:** sube `versionCode`/`versionName` en `app/build.gradle.kts`, compila
  `.\gradlew.bat :app:assembleRelease`, copia el APK a `releases/luma-X.Y.Z.apk` y crea la release de GitHub
  con el tag `vX.Y.Z` y ese APK adjunto; las apps instaladas la detectarán al momento.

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
- **180 tests unitarios** en verde (67 `island-core` + 113 `:app`), **71 goldens** de referencia.
- **R8 + shrinkResources**, Baseline Profile de clases empaquetado (`assets/dexopt/baseline.prof`).
- Consumo medido en Nothing A065 (Android 16): **≈ 0,10 %/h** de media en uso mixto (≈ 0,04 %/h con la
  pantalla apagada).

---

## 📦 Contenido de `releases/`

| Archivo | Qué es |
|---|---|
| `luma-1.1.3.apk` | APK release firmado, minificado con R8 y alineado con zipalign. Instalable directamente. También es el asset que descarga el actualizador in-app. |
| `luma-1.1.3-mapping.txt.gz` | Mapping de R8 comprimido (para desofuscar trazas de fallos de esta versión). |
| `SHA256SUMS.txt` | Hashes SHA-256 del APK y del mapping. |
| `RELEASE_NOTES.md` | Este documento (se usa como cuerpo de la release de GitHub). |

**SHA-256 del APK:**

```
420757a2c4d021861e64c5012380d3865a7f11df05ba166df25646dd9cfa459b  luma-1.1.3.apk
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
1. Copia `luma-1.1.3.apk` al teléfono (o descárgalo del repositorio / de la release de GitHub).
2. Abre el archivo con el gestor de archivos y permite «Instalar apps desconocidas» para esa app cuando lo pida.
3. Abre **Luma** y pulsa **Activar isla flotante sobre apps**: si lo pide, activa el servicio de
   **Accesibilidad** de Luma y concede **acceso a notificaciones** y el permiso de **notificaciones**.

### Por ADB
```powershell
adb install -r releases\luma-1.1.3.apk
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
- **Internet** (`INTERNET`): solo para consultar las releases de GitHub y descargar la actualización cuando
  el usuario pulsa «Comprobar» / «Descargar e instalar».
- **Instalar apps desconocidas** (`REQUEST_INSTALL_PACKAGES`): para instalar el APK de una actualización;
  Android pide activarlo en «Permitir desde esta fuente» la primera vez.

---

## 🔁 Reproducir esta release

```powershell
# Requisitos: JDK 17 + Android SDK Platform 35
.\gradlew.bat :island-core:test :app:testDebugUnitTest :app:assembleRelease
# → app\build\outputs\apk\release\app-release.apk  (firmado con signing/luma-release.jks)
```

La configuración de firma se lee de `signing/keystore.properties`; si ese archivo no existe, el build
genera un APK release sin firmar (`app-release-unsigned.apk`).
