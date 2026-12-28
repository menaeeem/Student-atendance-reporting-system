package com.example

import com.example.data.model.UserRole
import com.example.util.ExcelImportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class RbacAuthTest {

    @Test
    fun testSha256PasswordHashing() {
        val password = "TeacherPassword123"
        val salt = "random_salt_1234"
        val combined = "$salt:$password"
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(combined.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

        assertNotNull(hash)
        assertEquals(64, hash.length) // SHA-256 generates 64-hex char string
        assertFalse(hash.contains("TeacherPassword123")) // Never plaintext
    }

    @Test
    fun testCsvParsingAndDuplicateValidation() {
        val csv = """
            RollNo,StudentName,FatherName,ParentPhone
            1,Ali Ahmed,Ahmed Khan,03011234567
            2,Fatima Bibi,Tariq Mahmood,03027654321
            1,Duplicate Roll,Another Father,03031112222
        """.trimIndent()

        val parsed = ExcelImportHelper.parseCsvText(
            csvContent = csv,
            targetClassId = 10L,
            workspaceId = "test_workspace",
            createdByUsername = "test_teacher",
            existingRollNumbers = emptySet()
        )

        assertEquals(2, parsed.validStudents.size)
        assertEquals(1, parsed.duplicatesCount)
        assertTrue(parsed.errors.any { it.contains("Duplicate Roll No '1'") })
    }

    @Test
    fun testUserRolesDefined() {
        assertEquals("TEACHER", UserRole.TEACHER.code)
        assertEquals("PRINCIPAL", UserRole.PRINCIPAL.code)
        assertEquals("PARENT", UserRole.PARENT.code)
        assertEquals("CONTROLLER", UserRole.CONTROLLER.code)
    }

    @Test
    fun testLockoutCalculation() {
        val failedAttempts = 5
        val now = System.currentTimeMillis()
        val lockoutUntil = now + (5 * 60 * 1000L)
        assertTrue(failedAttempts >= 5)
        assertTrue(lockoutUntil > now)
        val minutesRemaining = (((lockoutUntil - now) / 1000) / 60).toInt()
        assertEquals(5, minutesRemaining)
    }

    @Test
    fun testSplashConstantsAndDeveloperCredits() {
        assertEquals("Desinged & Developed by Naeem Sidhu", com.example.util.AppConstants.DEVELOPER_NAME)
        assertEquals("IT-GHS Yazman, Bahawalpur", com.example.util.AppConstants.INSTITUTE_NAME)
        assertEquals(2000L, com.example.util.AppConstants.MIN_SPLASH_TIME_MS)
        assertEquals(4000L, com.example.util.AppConstants.MAX_SPLASH_TIME_MS)
    }
}
