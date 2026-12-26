# Firma de la release de Luma

Esta carpeta contiene la **clave de distribución autofirmada** con la que se firma el APK release que se
publica en `releases/`.

| Archivo | Qué es |
|---|---|
| `luma-release.jks` | Almacén PKCS12 con la clave privada RSA 4096 y el certificado autofirmado de Luma. |
| `keystore.properties` | Credenciales que lee `app/build.gradle.kts` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). |

- **Alias:** `luma`
- **Titular:** `CN=Luma, OU=Luma Mobile, O=Luma, L=Madrid, ST=Madrid, C=ES`
- **Huella SHA-256 del certificado:**
  `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`
- **Validez:** 10 000 días desde el 26/12/2026.

## Cómo se usa

`app/build.gradle.kts` lee `signing/keystore.properties` y, si existe, firma el `release` build type con
esa configuración. Por eso `.\gradlew.bat :app:assembleRelease` produce directamente un
`app-release.apk` **firmado e instalable** (verificado con `apksigner verify` y `zipalign -c`). Si el
archivo de propiedades no existe, el build sigue funcionando pero devuelve un APK sin firmar.

## Seguridad y buenas prácticas

- La clave y su contraseña están **a propósito en el repositorio** para que cualquiera que clone el
  proyecto pueda regenerar la release con la misma firma y las actualizaciones encajen unas sobre otras.
- Es una clave **autofirmada de distribución personal / sideload**: sirve para instalar el APK
  directamente en un móvil, no es una clave emitida por una CA ni una clave de subida de Google Play.
- Si el repositorio va a hacerse público y no quieres que terceros puedan firmar APKs que Android acepte
  como actualización de Luma, genera una clave nueva (`keytool -genkeypair ...`), actualiza
  `keystore.properties` y publica la nueva release: la clave antigua deja de ser válida para actualizar.
- Para Google Play: crea una clave de subida propia (o usa Play App Signing) y no reutilices este
  almacén como clave de subida.
- Guarda una copia de `luma-release.jks` fuera del repositorio: si se pierde, las instalaciones actuales
  no podrán actualizarse sin desinstalar antes.

## Comandos útiles

```powershell
# Ver el certificado
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -v `
  -keystore signing\luma-release.jks -storepass (Get-Content signing\keystore.properties |
  Select-String storePassword | ForEach-Object { ($_ -split '=')[1] })

# Verificar el APK publicado
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs releases\luma-1.1.3.apk
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\zipalign.exe" -c -v 4 releases\luma-1.1.3.apk
```
