package com.example.data.model

data class SchoolProfile(
    val schoolName: String = "",
    val schoolLevel: String = "",
    val gender: String = "",
    val address: String = "",
    val emisCode: String = "",
    val motto: String = "",
    val phone: String = "",
    val logoUri: String? = null
) {
    val isConfigured: Boolean
        get() = schoolName.isNotBlank()
}

data class UserProfile(
    val isLoggedIn: Boolean = false,
    val name: String = "",
    val emailOrPhone: String = "",
    val authType: String = "GMAIL", // "GMAIL" or "CELL"
    val role: String = "IT Incharge / Admin"
)
