# Ficha de Google Play Store — FINANCE AI (Español)

Documentación lista para copiar y pegar en **Google Play Console** (`Política y programas` / `Presencia en la tienda` / `Ficha principal de Play Store`).

---

## 1. Textos principales de la ficha

### Nombre de la app (máximo 30 caracteres)
```text
FINANCE AI
```
*(10 caracteres)*

Alternativa opcional con palabras clave (29 caracteres):
```text
FINANCE AI: Finanzas y Ahorro
```

### Descripción breve (máximo 80 caracteres)
```text
Controla ingresos, gastos, presupuestos y ahorros con un agente IA seguro.
```
*(74 caracteres)*

### Descripción completa (máximo 4.000 caracteres)
```text
Toma el control total de tu economía personal con FINANCE AI, una aplicación de gestión financiera privada, minimalista y precisa diseñada para ayudarte a registrar tus finanzas diarias y tomar mejores decisiones.

GESTIÓN FINANCIERA COMPLETA
• Registra tus ingresos y gastos de forma manual, rápida y sin errores de redondeo gracias al cálculo exacto con precisión decimal.
• Organiza tus cuentas y saldos en un solo lugar (por defecto en EUR, con cambio de moneda desde Ajustes: USD, GBP, MXN, COP, ARS y CHF).
• Crea categorías personalizadas, filtra por fecha o categoría y encuentra cualquier movimiento al instante con el buscador integrado.

ANÁLISIS Y PRESUPUESTOS CLAROS
• Visualiza tu saldo total, ingresos del mes, gastos del mes y ahorro neto desde un panel principal diseñado para entender tu situación de un vistazo.
• Consulta gráficos de evolución mensual, distribución de gastos por categoría y comparativa entre ingresos y gastos.
• Configura presupuestos mensuales por categoría y haz seguimiento de tu progreso.

OBJETIVOS DE AHORRO
• Define metas de ahorro personalizadas con importe objetivo.
• Registra aportaciones y sigue tu avance en tiempo real con estimación de fecha de cumplimiento.
• Gestiona varios objetivos simultáneamente.

AGENTE FINANCE AI CON AUTORIZACIÓN EXPLÍCITA
• Pregunta en lenguaje natural en español: «¿Cuánto he gastado este mes?», «¿Dónde gasto más dinero?» o «Quiero registrar 50 euros de supermercado».
• El asistente analiza tus resúmenes financieros mediante cálculos deterministas en el servidor y te ofrece recomendaciones claras.
• Seguridad primero: el agente nunca modifica tus datos por su cuenta. Cada operación (crear un movimiento, presupuesto u objetivo de ahorro) genera una propuesta pendiente que solo se ejecuta tras tu aprobación explícita, de un solo uso y con caducidad.

PRIVACIDAD Y SEGURIDAD MULTIUSUARIO
• Espacio financiero privado por usuario protegido mediante Firebase Authentication y reglas estrictas de aislamiento en Cloud Firestore.
• Cifrado en tránsito (HTTPS/TLS) y en reposo.
• Integración de IA ejecutada exclusivamente en servidor, sin claves privadas en la aplicación.
• Registro de auditoría de las acciones autorizadas.
• Opción directa para eliminar tu cuenta y todos tus datos desde el perfil de la app o mediante nuestra página pública de eliminación de datos.

AVISO IMPORTANTE
FINANCE AI es una aplicación de registro manual y organización de finanzas personales. No se conecta a entidades bancarias, no realiza transferencias ni pagos reales, no concede préstamos y no ofrece asesoramiento financiero regulado. Las respuestas generadas por el agente de IA tienen carácter exclusivamente informativo.
```

---

## 2. Clasificación y contacto en Google Play Console

| Campo | Valor recomendado |
| :--- | :--- |
| **Tipo de aplicación** | Aplicación |
| **Categoría** | Finanzas |
| **Etiquetas sugeridas** | Finanzas personales, Presupuesto, Control de gastos, Ahorro |
| **Precio** | Gratis |
| **Anuncios** | No contiene anuncios |
| **Correo de contacto del desarrollador** | *(tu correo público de soporte)* |
| **Política de privacidad (URL)** | `https://vercel-api-delta-green.vercel.app/privacy.html` |
| **Eliminación de cuenta y datos (URL)** | `https://vercel-api-delta-green.vercel.app/delete-account.html` |

---

## 3. Declaración de Seguridad de los datos (Data Safety)

Resumen para completar el cuestionario de **Seguridad de los datos** en Play Console:

- **¿La app recoge o comparte datos de usuarios?** Sí (recoge datos para el funcionamiento de la app; no vende datos ni los usa con fines publicitarios).
- **¿Los datos se cifran en tránsito?** Sí (HTTPS/TLS hacia Firebase y el backend serverless en Vercel).
- **¿Los usuarios pueden solicitar la eliminación de sus datos?** Sí, tanto dentro de la app (`Perfil → Eliminar cuenta y datos`) como en `https://vercel-api-delta-green.vercel.app/delete-account.html`.

| Categoría de dato | Tipo | Recogido | Compartido | Finalidad |
| :--- | :--- | :--- | :--- | :--- |
| **Información personal** | Dirección de correo electrónico y nombre | Sí | No | Gestión de cuentas y autenticación (Firebase Auth) |
| **Información financiera** | Otros datos financieros (ingresos, gastos, presupuestos, metas introducidas manualmente) | Sí | Solo procesado en backend/IA para responder consultas del usuario | Funcionalidad principal de la app |
| **Rendimiento de la app** | Registros de fallos (Firebase Crashlytics) | Sí | No | Análisis y estabilidad |
| **IDs de dispositivo u otros** | Token de mensajería (FCM) si el usuario activa notificaciones | Opcional | No | Funcionalidad de notificaciones |

*(Los datos financieros introducidos por el usuario son privados, aislados por UID en Firestore y procesados en servidor al utilizar el Agente IA con Gemini API.)*

---

## 4. Declaraciones específicas (Fintech + IA)

### Declaración de funciones financieras
Selecciona **"Mi aplicación no proporciona ninguna función financiera regulada"** o marca exclusivamente herramientas de **gestión de presupuesto y finanzas personales (registro manual)**:
- No ofrece préstamos personales ni microcréditos.
- No realiza transferencias, pagos ni gestión bancaria (PSD2 / Open Banking).
- No gestiona criptomonedas ni inversiones reguladas.

### Contenido generado por IA
- La app incorpora un asistente conversacional basado en **Gemini API** ejecutado únicamente en backend.
- Las respuestas de IA son **informativas** y se muestran con un aviso visible indicando que no constituyen asesoramiento financiero regulado.
- Cualquier acción de escritura sugerida por el agente requiere **aprobación manual explícita** del usuario en una tarjeta de confirmación.

---

## 5. Recursos gráficos incluidos en esta carpeta

- **Icono de alta resolución (`512 × 512 px`):** `docs/play-store-assets/app-icon-512x512.png`
- **Gráfico de funciones / banner (`1024 × 500 px`):** `docs/play-store-assets/feature-graphic-1024x500.png`
- **Capturas de pantalla de teléfono:** `docs/play-store-assets/screenshots/`
- **Paquete firmado listo para subir (`.aab`):** `android/app/build/outputs/bundle/release/app-release.aab`
