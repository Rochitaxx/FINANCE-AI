# Guía: Backend IA 100 % gratis en Vercel (sin tarjeta) + Firebase Spark

Con esta arquitectura **no necesitas el plan Blaze ni introducir tarjeta bancaria**:
- **Firebase Spark (Gratis):** Authentication + Cloud Firestore + Reglas de seguridad.
- **Google AI Studio (Gratis):** Gemini API (`gemini-3.5-flash-lite`).
- **Vercel Hobby (Gratis, sin tarjeta):** ejecuta de forma segura `/api/askFinanceAgent` y `/api/resolvePendingAction` verificando tu Firebase ID Token.

---

## Paso 1: Descargar la clave de Cuenta de Servicio de Firebase (gratis)

1. Abre **Firebase Console → Configuración del proyecto → Cuentas de servicio**:
   https://console.firebase.google.com/project/finnce-ai/settings/serviceaccounts/adminsdk
2. Pulsa **Generar nueva clave privada → Generar clave**.
3. Se descargará un archivo `.json` en `Descargas`. *(Guárdalo en un sitio seguro y **no lo subas nunca a Git ni lo pegues en un chat**).*

---

## Paso 2: Crear cuenta gratuita en Vercel y desplegar `backend/vercel-api`

1. Crea una cuenta gratuita en [vercel.com](https://vercel.com/signup) *(plan Hobby, no pide tarjeta)*.
2. En **Windows PowerShell**, ejecuta:
   ```powershell
   cd C:\Users\ruben\.gemini\antigravity\scratch\finance-ai\backend\vercel-api
   npx.cmd vercel login
   npx.cmd vercel --prod
   ```
   - Acepta los valores por defecto del asistente.
   - Al terminar, Vercel te mostrará una URL pública parecida a:
     `https://finance-ai-vercel-api.vercel.app`

---

## Paso 3: Añadir las 2 variables secretas en Vercel

Puedes añadirlas desde la web de Vercel (**Tu proyecto → Settings → Environment Variables**) para el entorno **Production**:

1. `GEMINI_API_KEY`: tu clave gratuita de Google AI Studio (`AIza...`).
2. `FIREBASE_SERVICE_ACCOUNT_JSON`: el contenido completo del archivo `.json` descargado en el Paso 1 (puedes convertirlo a una sola línea con PowerShell si quieres):
   ```powershell
   (Get-Content "C:\ruta\a\tu-service-account.json" -Raw | ConvertFrom-Json | ConvertTo-Json -Compress)
   ```

Después vuelve a ejecutar:
```powershell
npx.cmd vercel --prod
```

Para comprobar que está vivo, abre en tu navegador:
`https://TU-URL-DE-VERCEL.vercel.app/api/health`
Debe devolver: `{"ok":true,"service":"finance-ai-agent"}`.

---

## Paso 4: Conectar la app Android a tu URL gratuita

1. Abre `android/local.properties` y añade al final:
   ```properties
   aiBackendBaseUrl=https://TU-URL-DE-VERCEL.vercel.app
   ```
2. Recompila el APK (tanto `debug` como `release` se conectarán automáticamente a **Firebase Spark real + tu backend HTTPS en Vercel**, desactivando el emulador local):
   ```powershell
   cd C:\Users\ruben\.gemini\antigravity\scratch\finance-ai\android
   .\gradlew.bat assembleDebug
   ```
   *(Para versión final instalable en cualquier móvil: `.\gradlew.bat assembleRelease` con tu keystore).*

---

## Notas de seguridad
- `GEMINI_API_KEY` y `FIREBASE_SERVICE_ACCOUNT_JSON` **solo viven en Vercel**. Nunca van dentro del APK Android.
- Cada petición desde Android envía `Authorization: Bearer <Firebase ID Token>`. El servidor verifica el token con Firebase Admin SDK y obtiene `uid` exclusivamente del token verificado.
- `.gitignore` ya excluye `.env*`, `node_modules/`, `dist/`, `.vercel/` y `local.properties`.
