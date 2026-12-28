package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.AttendanceStatus

class Converters {
    @TypeConverter
    fun fromAttendanceStatus(status: AttendanceStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toAttendanceStatus(value: String?): AttendanceStatus? {
        return value?.let {
            try {
                AttendanceStatus.valueOf(it)
            } catch (e: Exception) {
                AttendanceStatus.PRESENT
            }
        }
    }

    @TypeConverter
    fun fromUserRole(role: com.example.data.model.UserRole?): String? {
        return role?.name
    }

    @TypeConverter
    fun toUserRole(value: String?): com.example.data.model.UserRole? {
        return value?.let {
            try {
                com.example.data.model.UserRole.valueOf(it)
            } catch (e: Exception) {
                com.example.data.model.UserRole.TEACHER
            }
        }
    }

    @TypeConverter
    fun fromAccountStatus(status: com.example.data.model.AccountStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toAccountStatus(value: String?): com.example.data.model.AccountStatus? {
        return value?.let {
            try {
                com.example.data.model.AccountStatus.valueOf(it)
            } catch (e: Exception) {
                com.example.data.model.AccountStatus.ACTIVE
            }
        }
    }
}
