package com.example.data.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
) {
    val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val payload = buildString {
        append("{")
        append("\"error\":\"").append(error.message?.replace("\"", "'") ?: error.javaClass.simpleName).append("\",")
        append("\"operationType\":\"").append(operationType.name).append("\",")
        append("\"path\":\"").append(path ?: "").append("\",")
        append("\"uid\":\"").append(user?.uid ?: "").append("\",")
        append("\"emailVerified\":").append(user?.isEmailVerified ?: false)
        append("}")
    }
    Log.e("FirestoreError", payload, error)
}
