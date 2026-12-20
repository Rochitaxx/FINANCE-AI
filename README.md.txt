# 💸 FINANCE AI

Aplicación Android de **finanzas personales multiusuario** con un **agente de IA (Gemini)** que analiza tus movimientos y propone acciones, que solo se ejecutan si tú las autorizas.

![Banner](backend/vercel-api/public/assets/banner.png)

## ✨ Funcionalidades

- Registro, inicio de sesión y recuperación de contraseña (Firebase Auth).
- Panel de inicio con resumen financiero.
- Ingresos y gastos con filtros, cuentas y categorías.
- Presupuestos y objetivos de ahorro.
- Análisis con comparativa mensual y gastos por categoría.
- **Agente IA**: consulta tus datos y propone crear, editar o borrar movimientos, presupuestos y metas de ahorro. Nada se aplica sin **aprobación explícita**.
- Tema oscuro y claro, notificaciones push, eliminación de cuenta.
- Importes en unidades menores enteras (`Long`) para evitar errores de redondeo.

## 🏗️ Arquitectura y tecnologías

| Capa | Tecnología |
|---|---|
| App | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Patrón | Clean Architecture + MVVM, Hilt, Coroutines, DataStore |
| Datos | Firebase Auth, Firestore (con reglas de seguridad), FCM, Crashlytics |
| Backend IA | API serverless en Vercel (TypeScript) + Gemini API |
| Alternativa | Cloud Functions de Firebase |
| Tests | JUnit (Android y lógica de la API), tests de reglas de Firestore |

## 📁 Estructura

```
finance-ai/
├── android/     # App (presentation / domain / data)
├── backend/
│   ├── vercel-api/   # Endpoints: askFinanceAgent, resolvePendingAction, deleteAccount, health
│   ├── functions/    # Cloud Functions (alternativa)
│   └── firestore.rules
└── docs/        # Arquitectura, guía de Firebase, backend gratuito, publicación
```

## 🚀 Puesta en marcha

1. Crea un proyecto en Firebase y añade `android/app/google-services.json`.
2. Copia `backend/vercel-api/.env.example` a `.env` y rellena tus claves (incluida `GEMINI_API_KEY`).
3. Despliega la API en Vercel e indica su URL en `android/local.properties` (`aiBackendBaseUrl`).
4. Abre `android/` en Android Studio y ejecuta la app (minSdk 26).

Más detalle en [`docs/`](docs/).

## 📸 Capturas

| Inicio | Movimientos | Análisis | Ahorros | Agente IA |
|---|---|---|---|---|
| ![](backend/vercel-api/public/assets/screenshots/01-inicio.png) | ![](backend/vercel-api/public/assets/screenshots/02-movimientos.png) | ![](backend/vercel-api/public/assets/screenshots/03-analisis.png) | ![](backend/vercel-api/public/assets/screenshots/04-ahorros.png) | ![](backend/vercel-api/public/assets/screenshots/05-agente-ia.png) |
