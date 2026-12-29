<div align="center">
  <img src="docs/readme/banner.png" alt="Luma — Votre îlot dynamique sur n'importe quelle app" width="100%" />

  <h3>Un îlot dynamique, vivant et tactile pour tout Android.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC98?style=for-the-badge&logo=android&logoColor=white">
    <img alt="Kotlin 2.0" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Jetpack Compose · Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  </p>
  <p>
    <img alt="236 tests unitaires" src="https://img.shields.io/badge/tests-236%20r%C3%A9ussis-2EA043?style=flat-square">
    <img alt="98 goldens" src="https://img.shields.io/badge/goldens-98-2EA043?style=flat-square">
    <img alt="APK release 1,7 Mo" src="https://img.shields.io/badge/APK%20release-1%2C7%20Mo-7C5CFF?style=flat-square">
    <img alt="Consommation ≈ 0,10 %/h" src="https://img.shields.io/badge/consommation-≈%200%2C10%20%25%2Fh-7C5CFF?style=flat-square">
  </p>
</div>

<p align="center">
  <a href="README.md">English</a> · <a href="README.es.md">Español</a> · <b>Français</b> · <a href="README.pt.md">Português</a>
</p>

**Luma** transforme l'encoche de la caméra de votre téléphone en un **îlot dynamique** : une capsule noire qui flotte au-dessus de n'importe quelle app et se transforme en cartes vivantes pour la musique, la charge, la lampe torche, les notifications, les appels, la météo ou le VPN. Ce n'est pas une démo statique : elle lit l'état réel du téléphone, réagit à vos touchers et s'efface quand vous n'en avez pas besoin.

Développée en **Kotlin + Jetpack Compose**, avec un cœur pur (sans Android) pour la machine d'état et la physique des ressorts, un renderer partagé entre la démo et l'overlay réel, et un laboratoire pour inspecter le morphing image par image.

> **Note de marque :** lors du tour 31, l'application est passée de *Floating Island* à **Luma** (nouveau nom, icône adaptative aurore, couche monochrome et icône d'état repensée). L'`applicationId` `com.floatingisland.app` et les noms internes sont conservés pour ne pas casser les mises à jour.

<p align="center">
  <img src="docs/readme/icon.png" width="96" alt="Icône Luma" />
</p>

---

## 📥 Télécharger · Release 1.7.0

| Fichier | Ce que c'est |
|---|---|
| **[`releases/luma-1.7.0.apk`](releases/luma-1.7.0.apk)** | APK release **signé** (R8 + shrinkResources, 1 857 527 o ~ 1,86 Mo), prêt pour Android 8.0+. Inclut un **panneau de personnalisation par pilule** avec aperçu fidèle, les messages/appels **Signal et Discord**, les pilules avec **nom/photo** du contact, le secours météo **Open-Meteo** avec avis IP/GPS et un **paysage nocturne** avec croissant de lune sur la carte météo. |
| [`releases/RELEASE_NOTES.md`](releases/RELEASE_NOTES.md) | Notes de version en anglais, uniquement pour cette version (nouveautés, installation, permissions, signature et reproduction). C'est aussi le corps de la release GitHub. |
| [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt) | SHA-256 de l'APK et du mapping R8 compressé (`luma-1.7.0-mapping.txt.gz`). |
| [`signing/`](signing/README.md) | Clé de distribution auto-signée (`luma-release.jks` + `keystore.properties`) pour régénérer la release avec la même signature. |

SHA-256 de l'APK : `060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353`.

**Mises à jour in-app :** dans Accueil → **À propos de la version**, Luma vérifie la dernière release sur [GitHub Releases](https://github.com/Amaru221/Luma/releases) et la télécharge et l'installe en un toucher (avec la permission « Installer des applis inconnues »). Pour publier une nouvelle version : incrémentez `versionCode`/`versionName`, compilez `.\gradlew.bat :app:assembleRelease`, copiez l'APK dans `releases/luma-X.Y.Z.apk` et créez la release GitHub avec le tag `vX.Y.Z` et cet APK (`gh release create vX.Y.Z releases/luma-X.Y.Z.apk --notes-file releases/RELEASE_NOTES.md`). Remplacez `RELEASE_NOTES.md` par les **notes en anglais de cette version uniquement** — ne recopiez pas les versions précédentes. Empreinte du certificat de signature (SHA-256) : `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`.

```powershell
adb install -r releases\luma-1.7.0.apk
```

> **Vous venez d'un APK debug ?** La release est signée avec la clé de Luma, pas avec la clé debug : Android refuse de mettre à jour par-dessus une autre signature (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Désinstallez d'abord la version précédente (ses réglages sont perdus) et installez cet APK ; les releases suivantes avec la même clé s'installeront par-dessus.

---

## ✨ Ce qui rend Luma spéciale

- **Un seul îlot, deux renderers jumeaux.** Le même `IslandStage` est utilisé dans la démo, le Lab et l'overlay réel : ce que vous voyez est exactement ce qui flottera au-dessus de vos apps.
- **Overlay réel par accessibilité.** S'affiche **au-dessus de la barre d'état**, de l'écran de verrouillage et des apps plein écran ; les touchers hors de l'îlot passent à l'app en dessous.
- **Deux fenêtres aux limites fixes.** Une compacte autour du trou et une plein écran pour les cartes, alertes et morphing. Aucune ne change de taille ni de position : fini le tremblement d'Android 16.
- **Des alertes qui n'interrompent pas.** Les alertes sont visibles mais **non tactiles** ; seule la carte ouverte capte les touchers. L'îlot se cache avec le volet de notifications ou quand la barre d'état disparaît (jeux, vidéo plein écran).
- **De vraies intégrations.** Notifications avec réponse inline, **média musique et vidéo** (YouTube, Flow…), lampe torche, volume, batterie, appels téléphoniques, **WhatsApp** et **Telegram** (messages avec leur **logo de marque par défaut** dans la pilule, la carte et l'alerte, et appels VoIP), Tailscale, météo et alertes d'état système.
- **Icônes à votre façon, pilule par pilule.** Touchez la bulle d'icône (avec crayon) de chaque ligne de l'accueil pour choisir le glyphe et la couleur de **cette** pilule ou alerte et, si elle a un tick, son tick droit (8 icônes : coche, étincelle, étoile, cœur, éclair, cloche, double coche et pouce ; 5 cadres : rond, carré arrondi, carré, losange ou aucun ; 15 couleurs + Auto). Les **29 icônes** des pilules, alertes et cartes restent disponibles ; celles de Démo/Lab sont dans Réglages → Icônes → « Autres icônes ».
- **Deux finitions de capsule.** **Normal** (noire classique) ou **Liquid Glass** (verre translucide avec caustiques colorées, reflet liquide et bord lumineux), avec aperçu en direct et changement instantané.
- **Trou de caméra réglable.** Guide rouge avec anneau blanc sur la pilule réelle pendant que vous déplacez les curseurs de largeur et hauteur ; la hauteur agrandit la capsule (jusqu'à 38 dp) et les flèches ↑ ↓ ← → déplacent l'îlot par pas de 2 dp, toujours avec **Réinitialiser**.
- **Rapide et légère.** APK release R8 de **~1,7 Mo** ; démarrage à froid de **273,7 ms** avec Baseline Profile sur un Nothing A065 ; **≈ 0,10 %/h** de batterie mesurée en usage réel.

---

## 📸 Captures

### Pilules

<p align="center">
  <img src="docs/readme/pills.png" width="620" alt="Pilules Luma : musique, charge, notification, contrôles, horloge et téléchargement" />
</p>

<p align="center"><sub>À gauche, avec le trou de caméra intégré ; à droite, capsule équivalente. Musique, charge avec anneau vert, notification groupée, contrôles rapides, horloge avec batterie et transfert.</sub></p>

### Cartes

<p align="center">
  <img src="docs/readme/cards.jpg" width="860" alt="Cartes Luma : musique, météo, contrôles, notification, minuteur, code-barres, notes, navigation, transfert et Tailscale" />
</p>

### Messages et appels

<p align="center">
  <img src="docs/readme/telegram.jpg" width="860" alt="Luma avec Telegram : pilule de message, carte de réponse inline et appel entrant" />
</p>

### Sur le téléphone

| Accueil | Réglages | Overlay sur le lanceur | Écran de verrouillage |
|:---:|:---:|:---:|:---:|
| <img src="docs/readme/home.jpg" width="190" alt="Accueil de Luma" /> | <img src="docs/readme/settings.jpg" width="190" alt="Feuille de réglages" /> | <img src="docs/readme/overlay.jpg" width="190" alt="Pulsation de localisation sur le lanceur" /> | <img src="docs/readme/lock.jpg" width="190" alt="Alerte de verrouillage avec cadenas et tick" /> |

### Icônes à votre façon

<p align="center">
  <img src="docs/screenshots/188_emulator_home_inline_icons.png" width="300" alt="Lignes d'interrupteurs de l'accueil avec bulle d'icône et crayon" />
  <img src="docs/screenshots/189_emulator_inline_icon_editor.png" width="300" alt="Éditeur d'icône et de tick d'une pilule ouvert depuis sa ligne d'accueil" />
  <img src="docs/screenshots/192_emulator_tick_editor.png" width="300" alt="Éditeur du tick droit avec aperçu de l'alerte" />
</p>

<p align="center"><sub>Icônes par pilule : chaque ligne de l'accueil a sa bulle avec crayon (gauche) ; en la touchant s'ouvre l'éditeur de cette pilule avec ses glyphes, sa couleur et son tick droit (centre) ; les lignes avec alerte mais sans icône propre ouvrent l'éditeur du tick (droite).</sub></p>

### Carte Tailscale

<p align="center">
  <img src="docs/readme/tailscale.png" width="860" alt="Carte Tailscale : 160 dp avant et 100 dp maintenant, connectée et déconnectée" />
</p>

<p align="center"><sub>De 160 dp à 100 dp : en-tête compact avec état sur une ligne, sans puce « On/Off » et actions plus fines. Avec le VPN déconnecté, Tailscale Off attend dans la file sans couvrir Idle, mais reste visible en faisant glisser la pilule latéralement entre les pilules actives.</sub></p>

### Animations d'entrée

<p align="center">
  <img src="docs/readme/effects.jpg" width="100%" alt="Huit animations d'entrée : aucune, étincelles, radar, ondulé, halo, pixels, Vice City et halftone" />
</p>

<details>
<summary><b>Alertes d'état système (22 captures)</b></summary>
<br/>

<p align="center">
  <img src="docs/readme/alerts.png" width="720" alt="Alertes d'état : verrouillage, Wi-Fi, écouteurs, Bluetooth, mode avion, Ne pas déranger, localisation, USB et plus" />
</p>
</details>

Plus de 200 captures du processus (émulateur et Nothing A065) dans [`docs/screenshots/`](docs/screenshots).

---

## 🧩 Fonctionnalités

| Domaine | Ce qu'il inclut |
|---|---|
| **Capsule et cartes** | Capsule compacte avec trou de caméra + **14 cartes** : Musique, Charge, Lampe torche, Notification, Enregistrement, Minuteur, Contrôles rapides, Volume, Transfert, Code-barres, Notes, Navigation, Recherche d'apps et Idle (horloge + météo). Pile de cartes avec mini-cartes promouvables, swipe horizontal pour faire défiler les pilules et gestes de glissement sur seek/luminosité. |
| **Charge** | Anneau vert lumineux qui démarre en haut au centre, balaie vers la droite et se ferme à 100 % ; la pilule de charge reste tant que le téléphone est branché et laisse passer musique, notifications et HUD de volume au-dessus. Alertes **charge complète** et **batterie faible**. |
| **Notifications** | `NotificationListenerService` réel : regroupement par app, texte long, actions directes, rejet réel et **réponse inline** avec `RemoteInput` (`ReplyActivity`). Pulsations compactes avec seulement l'expéditeur. Interrupteurs par catégorie dans l'accueil. |
| **WhatsApp et Telegram** | Messages WhatsApp / Business et Telegram / X / Plus avec identité couleur propre et réponse inline. **Appels VoIP** voix et vidéo via `Notification.CallStyle` : pilule avec le **logo de l'app** (WhatsApp / Telegram) au lieu de « WA » / « TG », carte et actions réelles Répondre / Refuser / Raccrocher / Muet. |
| **Appels téléphoniques** | Pilule et carte dédiées avec `TelephonyCallback` ; Répondre, Refuser, Raccrocher et Muet ; cohabite avec les appels VoIP. |
| **Musique, vidéo et volume** | `MediaSessionManager` : titre, artiste, pochette réelle, lecture/pause, précédent/suivant et seek sur le `MediaController` ; `MediaSessionPolicy` reconnaît aussi les **vidéos** (YouTube, Flow…) : sessions en `BUFFERING` ou sans métadonnées, avec touche média de secours si l'app ignore le transport. Volume système réel avec `AudioManager`, muet/non muet, synchronisation avec les touches physiques et **HUD** dans l'overlay. |
| **WhatsApp et Telegram par défaut** | Les messages affichent le **logo WhatsApp / Telegram** dans la capsule (avec et sans trou), la carte et la pulsation compacte, au lieu de l'initiale de l'expéditeur ; couleur et glyphe respectent toujours la personnalisation de l'icône « Message ». |
| **Liquid Glass** | Style optionnel (**Normal / Liquid Glass**) avec aperçu en direct : verre clair et neutre style iPhone/Astro dessiné en Compose (alpha ~0,3–0,44, brillance laiteuse, gouttes, bord blanc net avec halo, double réfraction et lumière basse) ; appliqué à la pilule, aux alertes, aux pilules empilées et **aux 16 cartes** (fonds translucides ~34 % + cadre en verre), stocké dans DataStore (`pill_style`). Sans flou natif de fenêtre pour ne pas bloquer l'écran de verrouillage (introduit dans la 1.3.4 retirée et corrigé dans la 1.3.5). |
| **Lampe torche, batterie et horloge** | Lampe torche réelle avec `CameraManager` (luminosité par niveaux si le HAL le permet ; sur Nothing A065 la luminosité est indiquée comme fixe). Batterie, charge et Idle avec heure, météo et batterie. |
| **État système** | Alertes icône + tick animé pour verrouillage/déverrouillage (le cadenas se ferme au verrouillage et s'ouvre avec l'animation inverse au déverrouillage, aussi sur l'écran de verrouillage), Wi-Fi, écouteurs, Bluetooth, mode avion, Ne pas déranger, localisation, USB, point d'accès, NFC, économie de batterie, silencieux/vibreur et données mobiles. Dans l'accueil, **interrupteurs individuels** (même style que les autres, avec l'icône de chaque alerte) pour choisir celles à afficher, avec « Tout désactiver / Tout activer », stockés dans DataStore. |
| **Tailscale, météo et contrôles rapides** | Pilule avec cadenas animé et **carte minimaliste de 100 dp** (état sur une ligne « VPN connecté / déconnecté », Connecter / Déconnecter et puce discrète « Ouvrir l'app »). **VPN déconnecté, elle ne couvre pas la pilule Idle**, mais reste une pilule active : **faites-la glisser latéralement pour la voir** (ou promouvez-la depuis la pile) et connectez-la ; quand la file se vide, Idle revient. Météo réelle depuis l'app météo du téléphone (température, condition, ressenti, H/L, UV, vent, humidité). Contrôles rapides avec panneau Internet, Bluetooth, DND et lampe torche. |
| **Accueil, Démo, Lab et Live** | Accueil avec état de l'overlay, permissions et interrupteurs persistés (DataStore) regroupés par nature : Charge et batterie, Îlot et repos, Messagerie, Appels et notifications, Musique/lampe/volume, Réseau et météo, Verrouillage et écran. Démo interactive avec 14 bascules ; Lab avec scrub 0→1, raideur, amortissement, ralenti, HUD et replay ; Live avec l'état de chaque source et des tests de bout en bout. |
| **Réglages** | Feuille Material 3 : **trou de caméra d'abord** ; à l'ouverture, la **pilule réelle** s'ancre en haut au-dessus de la barre d'état avec le trou surligné en **rouge et anneau blanc**, ajusté en direct avec les curseurs largeur/hauteur (la hauteur agrandit la capsule jusqu'à 38 dp) ; **flèches ↑ ↓ ← →** sous les curseurs déplacent l'îlot par pas de 2 dp (fenêtre, trou de caméra et aperçu en direct bougent ensemble) avec **Réinitialiser** ; les cartes étendues restent toujours centrées ; boîte de dialogue propre qui ne se ferme pas au défilement ; apparence (Material You ou 6 palettes), animation, auto-réduction, haptique, overlay, effets d'entrée, bouton **Réinitialiser les valeurs** avec confirmation et plus. |
| **Icônes personnalisables** | **Édition par pilule depuis l'accueil :** la bulle d'icône de chaque ligne (avec crayon) ouvre l'éditeur de cette pilule ou alerte (glyphes et couleur) et son **tick droit individuel** (chaque pilule garde son propre glyphe, cadre et couleur de tick) : 8 icônes (coche, étincelle, étoile, cœur, éclair, cloche, double coche et pouce), 5 cadres (rond, carré arrondi, carré, losange et aucun) et 15 couleurs + Auto. **29 icônes** avec 2–6 glyphes et couleur propre ; aperçu animé et réinitialisation par icône ou tout. Réglages → Icônes ne garde que **Autres icônes (Démo/Lab)** (le tick n'est plus édité globalement). Tous les sélecteurs d'options (ticks, icônes, couleurs, styles, effets, palettes) utilisent un **carrousel horizontal** (`ChoiceCarousel`) ; tout est stocké avec DataStore. |
| **Entrée et finitions visuelles** | 8 animations d'entrée (Aucune, **Étincelles, Radar et Ondulé renouvelées**, Halo, Pixels, Vice City et Halftone) avec **aperçu en direct** au-dessus des puces, `AnimatedTick` personnalisable, `AnimatedPadlock`, `WaveSlider`, anneau de charge, cartes full-bleed autour du trou et **déploiement de la pilule depuis le centre (la caméra) vers les côtés** à la fermeture du volet de notifications. |

> L'interface et les alertes sont encore en **espagnol** ; l'**internationalisation ES/EN/FR/PT** est la prochaine étape. Certaines captures de référence et le contenu d'exemple du laboratoire gardent des textes en anglais.

---

## 🏗️ Architecture

```mermaid
flowchart TB
    subgraph sources["Sources réelles"]
        direction TB
        N["Notifications<br/>ListenerService · actions · RemoteInput"]
        M["MediaSession · Volume · Lampe · Batterie"]
        S["État système<br/>Wi-Fi · BT · DND · VPN · météo"]
        C["Appels<br/>Téléphone · WhatsApp · Telegram"]
    end

    subgraph core["island-core · Kotlin/JVM pur"]
        R["IslandReducer<br/>Hidden · Compact · Expanded · Alert · Dismissing"]
        T["IslandDimens + IslandMotionTokens<br/>géométrie et ressorts"]
        R --> T
    end

    subgraph app[":app · Android + Compose"]
        CO["IslandCoordinator<br/>acteur · unique écrivain"]
        ST["StateFlow de IslandState"]
        STAGE["IslandStage<br/>même renderer en Démo et Overlay"]
        DEMO["Accueil · Démo · Lab · Live"]
        OV["IslandOverlaySession<br/>fenêtres Tight + Fullscreen"]
        CO --> ST --> STAGE
        STAGE --> DEMO
        STAGE --> OV
    end

    sources --> CO
    CO -- "reduce(state, intent)" --> R
    T --> STAGE
    OV --> WM["WindowManager<br/>Accessibilité / System overlay"]
```

- **`island-core`** ne connaît pas Android : modèle (`IslandItem`, `IslandAlert`, priorités), machine d'état (`IslandState`, `IslandIntent`, `IslandReducer`) et jetons de mouvement/géométrie. Testé en Kotlin/JVM pur.
- **`IslandCoordinator`** est l'unique écrivain de l'état : reçoit les événements par un `Channel`, réduit, programme les timers de maintien/auto-réduction et expose `StateFlow<IslandState>`.
- **`IslandStage`** dessine la capsule, les alertes et les cartes avec un `StageController` qui anime depuis l'état ; la démo et l'overlay partagent exactement le même renderer.
- **`IslandOverlaySession`** traduit cet état en deux fenêtres `WindowManager` aux limites fixes et décide quelle fenêtre est tactile à chaque instant.

### L'overlay en détail

| Élément | Fonctionnement |
|---|---|
| **Moteur** | `Auto` utilise `IslandAccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`) s'il est activé, car c'est le seul qu'Android autorise au-dessus de la barre d'état et de l'écran de verrouillage. Il existe aussi le moteur `System overlay` (`TYPE_APPLICATION_OVERLAY`, nécessite « Dessiner sur d'autres apps »). |
| **Deux fenêtres** | `Tight` (compacte, autour du trou) et `main` (plein écran, pour cartes, alertes et morphing). Aucune ne change de taille ni de position ; le hand-off est synchronisé avec `OnDrawListener` pour éviter les images vides ou les sauts. |
| **Modes de `main`** | `Hidden`, `Passthrough` (visible mais `FLAG_NOT_TOUCHABLE`) et `Touchable` (seulement avec une carte ouverte). Les alertes sont toujours `Passthrough` : visibles, mais les touchers atteignent l'app en dessous. |
| **Volet et immersif** | `SystemUiRules` classe les fenêtres système : si le volet couvre ≥ 35 % de l'écran ou si la barre d'état disparaît, l'îlot se cache ; quand ils reviennent, il réapparaît. |
| **Configuration et rotation** | La session s'ancre sur le cutout réel, gère les changements d'orientation et repositionne les fenêtres. |
| **Confidentialité** | Le service d'accessibilité n'utilise que les événements de fenêtre pour savoir ce qui est devant (volet, apps immersives) ; il ne lit ni ne stocke le texte de l'écran. Les touchers hors de l'îlot ne passent pas par Luma. |

> Après l'installation d'une nouvelle version, il peut être nécessaire de **désactiver puis réactiver** le service d'accessibilité pour qu'Android le relie à nouveau. `uiautomator dump` reconnecte aussi le service et peut provoquer des erreurs transitoires `addView` ; désactiver/réactiver le rétablit.

---

## 🚀 Compiler et exécuter

**Prérequis :** JDK 17, Android SDK Platform 35 et un émulateur ou appareil sous Android 8.0+ (API 26). Le projet utilise Gradle 8.11.1 (wrapper inclus), AGP 8.7.3 et Kotlin 2.0.21. Sans Hilt ni framework réseau : uniquement Compose, DataStore et ProfileInstaller.

```bash
git clone https://github.com/Amaru221/Luma.git
cd Luma

# Tests JVM (70 du cœur + 166 de l'app = 236)
./gradlew :island-core:test :app:testDebugUnitTest

# APK debug
./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk  (~21 Mo)

# APK release minifié R8 et SIGNÉ (clé signing/luma-release.jks ; voir signing/README.md)
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk  (~1,86 Mo, signé et installable)
# (si signing/keystore.properties est absent, le build produit app-release-unsigned.apk non signé)

# Build release-like non debuggable pour les mesures de performance
./gradlew :app:assembleBenchmark
# → app/build/outputs/apk/benchmark/app-benchmark.apk
```

Sous Windows utilisez `.\gradlew.bat` avec les mêmes arguments. Installer et ouvrir :

```powershell
# release empaquetée (signée) ou APK debug fraîchement compilé
adb install -r releases\luma-1.7.0.apk
# adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

### Activer l'overlay

Dans l'app : **Accueil → Activer l'îlot flottant** (ouvre Réglages → Accessibilité si besoin). Via ADB :

```powershell
adb shell settings put secure enabled_accessibility_services com.floatingisland.app/com.floatingisland.app.overlay.IslandAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener com.floatingisland.app/com.floatingisland.app.events.IslandNotificationListenerService
adb shell pm grant com.floatingisland.app android.permission.POST_NOTIFICATIONS
adb shell appops set com.floatingisland.app SYSTEM_ALERT_WINDOW allow
```

L'onglet **Live** permet de publier des notifications de test (réponse inline, WhatsApp, Telegram voix/vidéo, météo, média…) et de voir l'état de chaque source en temps réel.

### Tests, goldens et performance

```powershell
# Vérifier les 98 goldens sur émulateur/appareil
$env:ANDROID_SERIAL = "emulator-5554"
.\gradlew.bat :app:connectedDebugAndroidTest

# Réenregistrer les goldens (l'instrumentation se lance à la main pour les extraire)
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w -e recordGoldens true com.floatingisland.app.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.floatingisland.app/files/goldens/. app\src\androidTest\assets\goldens\

# Baseline Profile de classes (régénérer si les sources changent) et mesures
python tools\generate_baseline_profile.py
python tools\perf_suite.py
.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
```

---

## 📊 Performance, qualité et batterie

| Métrique | Résultat | Où |
|---|---|---|
| Tests unitaires | **236 réussis** (70 `island-core` + 166 `:app`) | `./gradlew :island-core:test :app:testDebugUnitTest` |
| Golden screenshots | **98** captures de référence Compose | `app/src/androidTest/assets/goldens/` |
| Démarrage à froid · Nothing A065 (Android 16) | **273,7 ms** avec Baseline Profile vs 311,2 ms sans (**−12,1 %**) | [`macrobenchmark_phone.md`](docs/measurements/macrobenchmark_phone.md) |
| Animation avec touchers réels · Nothing A065 | 1 153 images, **0,35 % janky**, 0 vsync manqué, **89,8 Hz** | [`perf_phone.md`](docs/measurements/perf_phone.md) |
| Démarrage et images · émulateur API 34 (sans GPU) | 1 354 ms de démarrage ; référence comparable entre tours | [`perf_emulator.md`](docs/measurements/perf_emulator.md) |
| Consommation · Nothing A065 | **≈ 0,10 %/h** en moyenne (≈ 2,4 %/jour) : 0,15 %/h écran allumé, 0,04 %/h au repos ; CPU uniquement | `workflow_state.md` (R30) |
| Taille APK | debug **~18–21 Mo** · release R8 signé **1,86 Mo** (`releases/luma-1.7.0.apk`) · benchmark **1,63 Mo** | `releases/` · `app/build/outputs/apk/` |

Le **Baseline Profile** (93 règles de classe) est empaqueté dans `assets/dexopt/baseline.prof` avec `profileinstaller`. Le module `:benchmark` utilise le Macrobenchmark officiel (`StartupTimingMetric` et `FrameTimingMetric`). Lecture honnête des performances : avec des touchers réels l'app tient 90 Hz presque sans jank ; le scénario UiAutomator + Perfetto rapporte un overrun positif et ne tient pas 120 fps (le coût continu se concentre dans le fond d'écran animé plein écran et la waveform du Laboratoire, noté N18).

---

## 📁 Structure du dépôt

```text
Luma/
├── island-core/                  # Kotlin/JVM pur + tests
│   └── src/main/kotlin/com/floatingisland/core/
│       ├── model/                # IslandItem, IslandAlert, priorités
│       ├── machine/              # IslandState, IslandIntent, IslandReducer
│       └── motion/               # IslandDimens, IslandMotionTokens
├── app/                          # Android + Jetpack Compose + Material 3
│   └── src/main/java/com/floatingisland/app/
│       ├── data/                 # IslandSettings, SettingsRepository (DataStore), IconCustomization
│       ├── events/               # notifications, média, appels, WhatsApp/Telegram, météo, Tailscale…
│       ├── island/               # IslandCoordinator
│       ├── overlay/              # IslandOverlaySession, AccessibilityService, SystemUiRules, OverlayState
│       └── ui/
│           ├── brand/            # LumaMark
│           ├── home/             # HomeScreen
│           ├── island/           # IslandStage, pilules, cartes, pile, animations, IconStyle
│           ├── demo/             # DemoDock, DemoScreen, GlassControls, AuroraWallpaper
│           ├── settings/         # IslandSettingsSheet, IconCustomizationDialog, dialogues de mise à jour
│           └── reply/            # ReplyActivity (RemoteInput)
├── benchmark/                    # Macrobenchmark (Startup + FrameTiming)
├── docs/
│   ├── readme/                   # Assets du README
│   ├── MOTION_SPEC.md            # états, transitions, jetons, gestes et overlay
│   ├── ITERATION_LOG.md          # journal des tours du cycle de raffinement
│   ├── screenshots/              # 200+ captures émulateur et téléphone
│   └── measurements/             # profils, transitions et résultats de performance
├── tools/                        # analyseurs de performance et baseline profile
├── workflow_state.md             # état vivant du projet et contrat par tour
├── README.md                     # README en anglais (par défaut)
├── README.es.md / README.fr.md / README.pt.md
└── releases/                     # APK, mapping, RELEASE_NOTES.md, SHA256SUMS.txt
```

---

## 📚 Documentation

- [`README.md`](README.md) · [`README.es.md`](README.es.md) · [`README.pt.md`](README.pt.md) — ce README en anglais, espagnol et portugais.
- [`docs/MOTION_SPEC.md`](docs/MOTION_SPEC.md) — spécification des états, courbes, géométrie et gestes.
- [`docs/ITERATION_LOG.md`](docs/ITERATION_LOG.md) — ce qui a changé à chaque tour et pourquoi.
- [`workflow_state.md`](workflow_state.md) — état détaillé, décisions, vérifications et dette technique.
- [`docs/measurements/`](docs/measurements) — démarrage, images, transitions et consommation.
- [`docs/screenshots/`](docs/screenshots) — preuves visuelles de l'émulateur et du Nothing A065.

### Feuille de route

1. **Expérience de mise à jour :** dialogue repensé avec notes structurées et modal « Nouveautés » après mise à jour.
2. **Documentation :** README en anglais par défaut avec versions espagnole, française et portugaise ; notes de version en anglais par version.
3. **Internationalisation :** traduction complète ES / EN / FR / PT avec détection automatique de la langue du système et repli sur l'anglais.
4. **Suites de l'audit UX :** swipe/horloge avec Tailscale, Idle honnête sans météo de démo, priorités et HUD de volume cohérents, finitions Accueil/Réglages.
5. **N6 — Onboarding guidé des permissions :** checklist avec état réel et premier lancement.
6. **N18 — Démo à 60/90/120 fps :** optimiser le coût continu du fond d'écran et de la waveform.
7. **N19 — Baseline Profile method-level :** exécuter `BaselineProfileRule` dans un environnement qui le permet.

---

## 🙌 Crédits

- Code, design de marque et icônes originaux de ce dépôt ; les icônes d'interface sont **Material Symbols** via `material-icons-extended`.
- Inspiration d'architecture et de comportement : **SmartIsland** d'Animesh Gupta (idées uniquement : priorités, physique de repli et approche overlay ; aucun code copié).
- Inspiration du langage visuel et des fonctions : **Material Capsules: Island-Style** de Pryshedko Apps.
- Typographies : famille système (Roboto / Material 3).

---

## 📄 Licence

Luma est **source-available** (code source disponible), et non open source approuvé par l'OSI. Le code est distribué sous **licence MIT** accompagnée de la **Commons Clause License Condition v1.0** :

- Vous pouvez consulter, utiliser, copier, modifier et partager le code à des fins personnelles, éducatives ou internes selon les termes de MIT.
- **Vous ne pouvez pas vendre** le Logiciel ni proposer un produit ou service dont la valeur découle entièrement ou substantiellement des fonctionnalités de Luma (revente, hébergement/SaaS payant ou conseil/support payant autour du Logiciel). Seul l'auteur (Amaru221) peut le vendre ou accorder des licences commerciales.
- Termes complets : [`LICENSE`](LICENSE).

<p align="center"><sub>Faite avec amour, beaucoup de ressorts et un Nothing Phone comme cobaye.</sub></p>
