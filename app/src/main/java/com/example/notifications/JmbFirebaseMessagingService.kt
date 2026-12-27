package com.example.notifications

import android.util.Log
import com.example.R
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationPriority
import com.example.data.model.SmartNotification
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class JmbFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "Received refreshed FCM token")
        saveTokenForCurrentUser(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Jamiah Muhammadia Badaria"
        val body = message.notification?.body ?: message.data["body"] ?: "You have a new institutional alert."
        val category = message.data["category"] ?: NotificationCategory.ADMIN_NOTICE.storageValue
        val priority = message.data["priority"] ?: NotificationPriority.HIGH.storageValue
        val route = message.data["route"] ?: "notifications"

        val local = SmartNotification(
            dedupeKey = message.messageId ?: "${System.currentTimeMillis()}_${title.hashCode()}",
            title = title,
            body = body,
            category = category,
            priority = priority,
            classId = message.data["classId"].orEmpty(),
            dateIso = message.data["dateIso"].orEmpty(),
            deepLinkRoute = route,
        )
        JmbNotificationHelper.showLocalNotification(applicationContext, local)
    }

    companion object {
        private const val TAG = "JmbFcmService"

        fun saveTokenForCurrentUser(context: android.content.Context, token: String, role: String = "admin") {
            val user = Firebase.auth.currentUser ?: return
            if (token.isBlank()) return
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val dbId = context.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    val tokenId = "${user.uid}_${token.hashCode().toUInt().toString(16)}"
                    db.collection("fcm_tokens").document(tokenId).set(
                        mapOf(
                            "token" to token.take(512),
                            "uid" to user.uid,
                            "email" to (user.email.orEmpty().take(200)),
                            "role" to role.take(40),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }.onFailure { err ->
                    Log.w(TAG, "Failed saving FCM token: ${err.message}")
                }
            }
        }
    }
}
