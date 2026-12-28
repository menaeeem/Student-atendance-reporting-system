package com.example

import com.example.data.model.AttendanceStatus
import com.example.util.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationHelperTest {

    @Test
    fun testPakistaniPhoneNumberFormattingForWhatsApp() {
        // Standard Pakistani local format
        assertEquals("923001234567", NotificationHelper.formatPhoneForWhatsApp("03001234567"))
        assertEquals("923001234567", NotificationHelper.formatPhoneForWhatsApp("0300-1234567"))
        // Already international
        assertEquals("923001234567", NotificationHelper.formatPhoneForWhatsApp("+923001234567"))
        assertEquals("923001234567", NotificationHelper.formatPhoneForWhatsApp("923001234567"))
        // Without leading zero
        assertEquals("923001234567", NotificationHelper.formatPhoneForWhatsApp("3001234567"))
    }

    @Test
    fun testMessagePlaceholderReplacement() {
        val template = "{school_name}: Student {student_name} (Roll #{roll_no}, {class_name}) is {status} on {date}."
        val result = NotificationHelper.buildMessage(
            template = template,
            studentName = "Muhammad Ali",
            rollNo = "101",
            className = "10th - Science",
            status = AttendanceStatus.ABSENT,
            date = "2026-09-21",
            schoolName = "Govt. Model High School Yazman"
        )

        assertTrue(result.contains("Govt. Model High School Yazman"))
        assertTrue(result.contains("Muhammad Ali"))
        assertTrue(result.contains("Roll #101"))
        assertTrue(result.contains("10th - Science"))
        assertTrue(result.contains("ABSENT"))
        assertTrue(result.contains("2026-09-21"))
    }
}
