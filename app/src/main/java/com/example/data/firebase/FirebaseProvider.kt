package com.example.data.firebase

import com.google.firebase.firestore.FirebaseFirestore

object FirebaseProvider {
    const val DATABASE_ID = "ai-studio-android-studenta-69d14eca-1022-467d-994d-2619c81755dc"

    fun getFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance(DATABASE_ID)
    }
}

