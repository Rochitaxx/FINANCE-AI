# Guía de preparación para Google Play Store (Android) y App Store (iOS)

Esta guía detalla los pasos técnicos, legales y de empaquetado necesarios para llevar **FINANCE AI** a producción en Android y preparar su lanzamiento en iOS.

---

## Parte 1: Preparación y publicación en Google Play Store (Android)

### 1. Generar el Keystore de firma Release (una sola vez)
Guarda el archivo `.jks` y sus contraseñas fuera del repositorio (en un gestor de contraseñas seguro; si lo pierdes no podrás actualizar la app en Google Play).

```powershell
keytool -genkeypair -v `
  -keystore finance-ai-release.jks `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -alias finance-ai-upload
```

### 2. Configurar firma segura fuera de Git
Añade estas variables en `android/keystore.properties` (ignorado en `.gitignore`) o en variables de entorno de CI/CD:
```properties
storeFile=C:\\ruta\\segura\\finance-ai-release.jks
storePassword=TU_PASSWORD_KEYSTORE
keyAlias=finance-ai-upload
keyPassword=TU_PASSWORD_ALIAS
```

### 3. Generar APK Release y Android App Bundle (`.aab`)
Google Play exige **`.aab`** para distribución pública; el **APK release** sirve para distribución directa o pruebas en dispositivos reales.

Desde `android/`:
```powershell
# APK Release
.\gradlew.bat assembleRelease

# App Bundle (.aab) para Google Play Console
.\gradlew.bat bundleRelease
```
Salidas esperadas:
- `android/app/build/outputs/apk/release/app-release.apk`
- `android/app/build/outputs/bundle/release/app-release.aab`

### 4. Endurecimiento técnico antes de subir a Play Console
- **Minificación y ofuscación:** `isMinifyEnabled = true` y `isShrinkResources = true` ya están activados en `buildTypes.release`.
- **Archivo de símbolos nativos y mapping:** sube `app/build/outputs/mapping/release/mapping.txt` a Play Console y Crashlytics para desofuscar trazas de error.
- **Google Play App Signing:** activa Play App Signing al crear la app y usa la clave generada como *upload key*.
- **Target SDK:** mantener `targetSdk` alineado con las exigencias vigentes de Google Play.

### 5. Requisitos de cumplimiento en Google Play Console (Fintech + IA)
1. **Declaración de App Financiera:** indicar claramente que FINANCE AI es una **herramienta de registro manual y presupuesto personal**, que **no** ofrece préstamos, asesoramiento financiero regulado, pagos ni conexiones bancarias abiertas (PSD2/Open Banking).
2. **Seguridad de los datos (Data Safety):** declarar:
   - Correo electrónico y nombre (Autenticación y cuenta).
   - Datos financieros introducidos manualmente por el usuario (almacenados cifrados en tránsito TLS y en reposo en Firebase Firestore).
   - Registros de fallos (Firebase Crashlytics).
   - Política de eliminación de cuenta y datos desde la app y mediante enlace web público.
3. **Política de contenido generado por IA:** informar que el asistente usa la API de Gemini en servidor para responder consultas y proponer acciones que requieren confirmación explícita del usuario.

---

## Parte 2: Preparación para Apple App Store (iOS)

Actualmente el proyecto Android está construido con **Kotlin, Clean Architecture y Jetpack Compose**, manteniendo los modelos financieros (`Money`, `CurrencyCode`, `Transaction`, `AuthValidator`, etc.) libres de dependencias de UI Android.

### Estrategia recomendada para iOS: Kotlin Multiplatform (KMP) + SwiftUI

Esta estrategia reutiliza toda la lógica determinista financiera (unidades menores enteras `Long`, validaciones, reglas de negocio y contratos del backend Firebase/Gemini) sin duplicar código ni introducir discrepancias de cálculo entre Android e iOS.

#### 1. Refactorización hacia módulo compartido `:shared` (KMP)
1. Extraer `core/model/` (`CurrencyCode`, `Money`, `MoneyFormatter` multiplataforma) y `domain/` a un módulo Gradle KMP `shared/` con targets:
   - `androidTarget()`
   - `iosX64()`, `iosArm64()`, `iosSimulatorArm64()` (exportando `FinanceShared.xcframework`).
2. Sustituir `java.text.DecimalFormat` en `MoneyFormatter` por una interfaz `expect/actual` (en Android usa `DecimalFormat`/`Locale`, en iOS usa `NSNumberFormatter` con `NSDecimalNumber` o formateo exacto por enteros).
3. Mantener el mismo backend Firebase (Auth + Firestore + Cloud Functions + Gemini):
   - Añadir la app iOS en el mismo proyecto Firebase Console y descargar `GoogleService-Info.plist`.
   - En iOS usar `FirebaseAuth`, `FirebaseFirestore`, `FirebaseFunctions`, `FirebaseMessaging` y `FirebaseCrashlytics` vía Swift Package Manager.

#### 2. Interfaz nativa iOS (SwiftUI)
- Replicar los tokens de diseño (`#0B0F0D`, `#151C18`, `#16C784`, `#35D68B`, `#FFFFFF`, `#A3ADA6`) en `Color` Asset Catalog de Xcode.
- Mantener exactamente las mismas 5 pestañas (`TabView`): Inicio, Movimientos, Análisis, Ahorros, Agente IA.
- Consumir los `StateFlow` del módulo KMP compartido desde SwiftUI mediante **SKIE** o **KMP-NativeCoroutines**.

#### 3. Requisitos obligatorios de Apple App Store Review
1. **Cuenta Apple Developer Program** (macOS + Xcode necesarios para compilar, firmar y subir con TestFlight / App Store Connect).
2. **Eliminación de cuenta dentro de la app (Guideline 5.1.1(v)):** Apple rechaza cualquier app con creación de cuentas que no permita eliminar la cuenta y todos sus datos asociados desde dentro de la aplicación (en Firebase: reautenticación + borrado en cascada de `users/{uid}/...` en Cloud Function).
3. **Privacidad (App Privacy Details + `PrivacyInfo.xcprivacy`):** declarar correo, datos financieros del usuario, uso de Firebase SDKs y ausencia de tracking publicitario si no usas IDFA.
4. **Uso de IA y transparencia (Guideline 5.1.2 / transparencia de datos):** informar antes de usar el Agente IA qué datos financieros resumidos se envían al modelo Gemini en el servidor y obtener consentimiento del usuario.
5. **Revisión con cuenta demo:** proporcionar en App Store Connect credenciales de prueba con datos de ejemplo para que el equipo de revisión de Apple pueda probar las 5 pestañas y la tarjeta de autorización del agente.
