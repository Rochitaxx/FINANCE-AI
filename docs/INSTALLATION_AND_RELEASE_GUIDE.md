# Guía de Instalación, Pruebas y Generación de APK Release

## 1. Requisitos previos
- **Android:** JDK 17+ / Android Studio con Android SDK configurado en `android/local.properties`.
- **Firebase (opcional para vista previa UI, obligatorio para multiusuario real):** sigue [FIREBASE_SETUP_GUIDE.md](FIREBASE_SETUP_GUIDE.md) para colocar `android/app/google-services.json`.
- **Backend Cloud Functions y Emuladores:** Node.js 20 LTS y `firebase-tools`.

---

## 2. Instalar el APK Debug en un dispositivo Android

El APK de depuración generado se encuentra en:
```text
android/app/build/outputs/apk/debug/app-debug.apk
```

Con un dispositivo Android conectado por USB (Depuración USB activa) o un emulador Android:
```powershell
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```
También puedes copiar `app-debug.apk` al teléfono y abrirlo para instalarlo directamente.

---

## 3. Ejecutar todas las pruebas automatizadas

### Pruebas unitarias Android
Desde `android/`:
```powershell
.\gradlew.bat testDebugUnitTest
```

### Pruebas de backend TypeScript y Reglas de Firestore
Desde `backend/functions/` (con Node.js 20+ y Firebase CLI instalados):
```powershell
npm install
npm test

# Con Firebase Emulator Suite para ejecutar firestoreRules.test.ts:
firebase emulators:exec --only firestore "npm test"
```

---

## 4. Generar APK Release firmado y Android App Bundle (`.aab`)

1. Genera tu keystore privado (fuera del repositorio):
   ```powershell
   keytool -genkeypair -v -keystore finance-ai-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias finance-ai
   ```
2. Crea `android/keystore.properties` (ignorado por Git):
   ```properties
   storeFile=C:\\ruta\\segura\\finance-ai-release.jks
   storePassword=TU_PASSWORD
   keyAlias=finance-ai
   keyPassword=TU_PASSWORD
   ```
3. Compila desde `android/`:
   ```powershell
   # APK Release firmado
   .\gradlew.bat assembleRelease

   # App Bundle (.aab) para Google Play Console
   .\gradlew.bat bundleRelease
   ```

---

## 5. Preparación para Google Play y App Store (iOS)
Consulta el detalle completo de cumplimiento, Data Safety, firma en Play Console y migración de `domain/` y `Money` a Kotlin Multiplatform + SwiftUI para iOS en [GOOGLE_PLAY_AND_APP_STORE_GUIDE.md](GOOGLE_PLAY_AND_APP_STORE_GUIDE.md).
