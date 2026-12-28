package com.example.data.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

object FirestoreErrorHandler {

    fun unwrapRootError(exception: Throwable): Throwable {
        val causes = generateSequence(exception) { it.cause }
        return causes.firstOrNull { it is FirebaseFirestoreException }
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception
    }

    fun handleFirestoreError(
        exception: Throwable,
        operationType: OperationType,
        path: String?
    ): String {
        val rootError = unwrapRootError(exception)
        val currentUser = try {
            FirebaseAuth.getInstance().currentUser
        } catch (_: Exception) {
            null
        }

        val providerInfoList = currentUser?.providerData?.map { provider ->
            JSONObject().apply {
                put("providerId", provider.providerId)
                put("email", provider.email)
            }
        } ?: emptyList()

        val authInfoJson = JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified)
            put("tenantId", currentUser?.tenantId)
            put("providerInfo", JSONArray(providerInfoList))
        }

        val errorInfoJson = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType.value)
            put("path", path)
            put("authInfo", authInfoJson)
        }

        val jsonString = errorInfoJson.toString()
        Log.e("FirestoreError", "Firestore Error: $jsonString")
        return jsonString
    }

    fun toUserFriendlyMessage(exception: Throwable, fallback: String = "Cloud sync error"): String {
        val rootError = unwrapRootError(exception)
        return when {
            rootError is FirebaseFirestoreException -> when (rootError.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Permission denied: Please check your account status or school role."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "You appear to be offline. Changes are queued locally and will sync when online."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Session expired. Please sign in again."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Requested cloud record was not found."
                else ->
                    rootError.localizedMessage ?: fallback
            }
            else -> rootError.localizedMessage ?: rootError.message ?: fallback
        }
    }
}
