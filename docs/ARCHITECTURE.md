# Arquitectura de FINANCE AI

## 1. Capas y módulos Android (`android/app/src/main/java/com/financeai/app/`)

- `core/`
  - `model/`: `CurrencyCode`, `Money` (unidades menores enteras `Long`), `MoneyFormatter`.
  - `designsystem/theme/`: Paleta oscura fintech (`#0B0F0D`, `#151C18`, `#16C784`, `#35D68B`), paleta clara opcional, tipografía tabular y formas redondeadas.
  - `ui/components/`: Componentes reutilizables (`FinanceCard`, `FinanceHeroCard`, `FinanceTopBar`, `AmountText`, estados de carga/vacío/error).
  - `common/` y `di/`: Estado reactivo de preferencias, `UiState`, módulos Hilt.
- `domain/`
  - Entidades puras y validadores organizados por módulo: `auth/`, `accounts/`, `categories/`, `transactions/`, `budgets/`, `savings/`, `ai/`.
- `data/` *(Fases 2–7)*
  - DTOs Firestore, repositorios remotos y locales, fuentes Firebase Auth / Firestore / Cloud Functions.
- `presentation/`
  - `navigation/`: Rutas tipadas (`FinanceRoute`) y `FinanceNavGraph` con 5 destinos principales (`Inicio`, `Movimientos`, `Análisis`, `Ahorros`, `Agente IA`).
  - Módulos UI: `auth/`, `dashboard/`, `transactions/`, `accounts/`, `categories/`, `analytics/`, `budgets/`, `savings/`, `ai/`, `settings/`.

## 2. Backend Firebase (`backend/`, Fases 2 y 6–8)

- Autenticación obligatoria mediante Firebase Auth ID Token verificado en servidor.
- Datos aislados por usuario bajo `users/{uid}/...` (`accounts`, `transactions`, `categories`, `budgets`, `savingsGoals`, `aiConversations`, `pendingActions`, `auditLogs`).
- Agente Gemini ejecutado exclusivamente en Cloud Functions:
  - Herramientas de solo lectura consultan datos del usuario autenticado.
  - Herramientas de escritura solo crean documentos `pendingActions` con hash del payload, caducidad y token de un solo uso.
  - La ejecución real ocurre únicamente tras aprobación explícita del usuario verificada en backend y registrada en `auditLogs`.
