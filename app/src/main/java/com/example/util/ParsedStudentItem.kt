package com.example.util

data class ParsedStudentItem(
    val rollNo: String = "",
    val name: String = "",
    val fatherName: String = "",
    val phone: String = "",
    val error: String? = null
) {
    val isValid: Boolean
        get() = rollNo.isNotBlank() && name.isNotBlank() && error == null
}
