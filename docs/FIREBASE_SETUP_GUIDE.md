# Guía de configuración de Firebase y Backend para FINANCE AI

Esta guía explica paso a paso cómo configurar tu proyecto Firebase real para activar la autenticación multiusuario, Cloud Firestore, Cloud Functions con Gemini API, Cloud Messaging y Crashlytics, sin exponer ninguna clave privada en el código Android.

---

## 1. Crear el proyecto en Firebase Console

1. Entra en [Firebase Console](https://console.firebase.google.com/) y pulsa **Añadir proyecto**.
2. Nómbralo `finance-ai` (o el identificador que prefieras).
3. Activa **Google Analytics** si deseas utilizar Crashlytics y métricas de estabilidad.

---

## 2. Registrar la aplicación Android

1. En la vista general del proyecto Firebase, pulsa el icono de **Android**.
2. Introduce el **Nombre del paquete de Android**:
   - Para release: `com.financeai.app`
   - Para debug (el proyecto añade `.debug` en el `buildType debug`): puedes registrar también una segunda app Android en el mismo proyecto con `com.financeai.app.debug` para poder probar en compilaciones debug y release sin errores.
3. Opcionalmente añade la huella **SHA-1** de tu keystore de depuración y de release:
   ```powershell
   keytool -list -v -alias androiddebugkey -keystore "$env:USERPROFILE\.android\debug.keystore" -storepass android -keypass android
   ```
4. Descarga el archivo `google-services.json` y colócalo exactamente en:
   ```text
   android/app/google-services.json
   ```
5. **Importante de seguridad:** añade `android/app/google-services.json` al `.gitignore` si tu repositorio es público, aunque nunca guardes ahí claves de Gemini ni secretos de servidor (las claves privadas de IA van únicamente en Cloud Functions).

> El archivo `android/app/build.gradle.kts` detecta automáticamente si `google-services.json` existe para activar los plugins `com.google.gms.google-services` y `com.google.firebase.crashlytics`.

---

## 3. Activar servicios en Firebase Console

### 3.1. Firebase Authentication
1. Ve a **Compilación → Authentication → Comenzar**.
2. En **Método de inicio de sesión**, activa **Correo electrónico/contraseña**.
3. Configura en **Templates** el idioma español para los correos de verificación y restablecimiento de contraseña.

### 3.2. Cloud Firestore
1. Ve a **Compilación → Firestore Database → Crear base de datos**.
2. Selecciona una región europea (por ejemplo `eur3` o `europe-west1`) si tus usuarios operan principalmente en EUR.
3. Inicia en **modo producción** (nuestras reglas en `backend/firestore.rules` bloquean todo acceso por defecto salvo `users/{uid}/...`).

### 3.3. Firebase Cloud Functions (Plan Blaze)
Para ejecutar llamadas salientes a la API de Gemini desde Cloud Functions necesitarás el plan **Blaze (pago por uso)** de Firebase (incluye capa gratuita mensual).

### 3.4. Crashlytics y Cloud Messaging
1. Ve a **Crashlytics → Habilitar Crashlytics**.
2. Cloud Messaging queda habilitado automáticamente al registrar la app Android.

---

## 4. Instalar Node.js y Firebase CLI en Windows (para Backend y Emulator Suite)

El backend en TypeScript y el emulador local requieren **Node.js LTS (20 o 22)** y **Firebase CLI**.

1. Instala Node.js LTS desde [nodejs.org](https://nodejs.org/) o con `winget`:
   ```powershell
   winget install OpenJS.NodeJS.LTS
   ```
2. Abre una nueva terminal PowerShell y verifica:
   ```powershell
   node -v
   npm -v
   ```
3. Instala Firebase CLI globalmente:
   ```powershell
   npm install -g firebase-tools
   ```
4. Inicia sesión y vincula el directorio `backend/`:
   ```powershell
   firebase login
   cd C:\Users\ruben\.gemini\antigravity\scratch\finance-ai\backend
   firebase use --add
   ```

---

## 5. Configurar el secreto de Gemini API en Backend (Fases 6 y 7)

**Nunca** pongas `GEMINI_API_KEY` en `local.properties`, `BuildConfig` ni código Kotlin.

1. Obtén una API Key en [Google AI Studio](https://aistudio.google.com/).
2. Guárdala en Firebase Secret Manager:
   ```powershell
   firebase functions:secrets:set GEMINI_API_KEY
   ```
3. Para pruebas locales con el emulador, crea `backend/functions/.secret.local` (ignorado en Git):
   ```env
   GEMINI_API_KEY=tu_clave_solo_local
   ```

---

## 6. Desplegar reglas de Firestore y probar con Emulator Suite

Desde `backend/`:
```powershell
# Desplegar solo reglas e índices
firebase deploy --only firestore:rules,firestore:indexes

# Levantar emuladores locales (Auth + Firestore + Functions)
firebase emulators:start
```
