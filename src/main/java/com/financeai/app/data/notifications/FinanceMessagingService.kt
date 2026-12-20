package com.financeai.app.data.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receptor de notificaciones push de Firebase Cloud Messaging.
 * No registra tokens ni payloads sensibles en logs por requisitos de seguridad financiera.
 */
class FinanceMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        // En futuras extensiones con notificaciones dirigidas se enviará al backend autenticado.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Manejo seguro en primer plano para avisos de autorizaciones o presupuestos.
    }
}
