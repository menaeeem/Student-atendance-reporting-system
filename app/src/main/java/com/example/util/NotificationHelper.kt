package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.AttendanceStatus
import java.net.URLEncoder

object NotificationHelper {

    const val SCHOOL_NAME = "Student Attendance & Reporting System"

    // Default template options
    const val TEMPLATE_ENGLISH =
        "{school_name}: Dear Parent, your child {student_name} (Roll #{roll_no}, {class_name}) is marked {status} on {date}. Please contact the school for any queries. - Administration"

    const val TEMPLATE_ROMAN_URDU =
        "{school_name}: Mohtaram Walid/Walida, aapka bacha {student_name} (Roll #{roll_no}, {class_name}) aaj {date} ko school se {status} hai. Baraye meharbani waja mutalla farmaen. - Administration"

    const val TEMPLATE_URDU =
        "{school_name}: محترم والدین! آپ کا بچہ {student_name} (رول نمبر {roll_no}، {class_name}) آج {date} کو سکول سے {status} ہے۔ برائے مہربانی حاضری یقینی بنائیں۔ - انتظامیہ"

    /**
     * Formats phone number for WhatsApp (e.g., converts 03001234567 to 923001234567)
     */
    fun formatPhoneForWhatsApp(phone: String): String {
        val clean = phone.replace(Regex("[^0-9+]"), "")
        return when {
            clean.startsWith("+92") -> clean.removePrefix("+")
            clean.startsWith("92") -> clean
            clean.startsWith("03") -> "92" + clean.substring(1)
            clean.startsWith("3") && clean.length == 10 -> "92$clean"
            clean.startsWith("+") -> clean.removePrefix("+")
            else -> clean
        }
    }

    /**
     * Formats phone number for SMS dialer (e.g. 03001234567)
     */
    fun formatPhoneForSms(phone: String): String {
        return phone.replace(Regex("[^0-9+]"), "")
    }

    /**
     * Builds the message text replacing placeholders
     */
    fun buildMessage(
        template: String,
        studentName: String,
        rollNo: String,
        className: String,
        status: AttendanceStatus,
        date: String,
        schoolName: String = SCHOOL_NAME
    ): String {
        val statusText = when (status) {
            AttendanceStatus.ABSENT -> "ABSENT (غیر حاضر)"
            AttendanceStatus.LEAVE -> "ON LEAVE (رخصت)"
            AttendanceStatus.LATE -> "LATE (دیر سے آیا)"
            AttendanceStatus.PRESENT -> "PRESENT (حاضر)"
        }
        return template
            .replace("{student_name}", studentName)
            .replace("{roll_no}", rollNo)
            .replace("{class_name}", className)
            .replace("{status}", statusText)
            .replace("{date}", date)
            .replace("{school_name}", schoolName)
            .replace(SCHOOL_NAME, schoolName)
    }

    /**
     * Open WhatsApp chat with prefilled message
     */
    fun sendWhatsAppMessage(
        context: Context,
        phone: String,
        message: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val cleanPhone = formatPhoneForWhatsApp(phone)
        if (cleanPhone.isBlank()) {
            Toast.makeText(context, "Phone number is empty", Toast.LENGTH_SHORT).show()
            onError("Phone number is empty")
            return
        }

        try {
            val encodedMessage = URLEncoder.encode(message, "UTF-8")
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            onSuccess()
        } catch (e: Exception) {
            // Try generic share or show message
            try {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    `package` = "com.whatsapp"
                    putExtra(Intent.EXTRA_TEXT, message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(sendIntent)
                onSuccess()
            } catch (e2: Exception) {
                Toast.makeText(context, "WhatsApp is not installed or unable to open", Toast.LENGTH_LONG).show()
                onError("WhatsApp not found")
            }
        }
    }

    /**
     * Open SMS app with recipient and prefilled message
     */
    fun sendSmsMessage(
        context: Context,
        phone: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        val cleanPhone = formatPhoneForSms(phone)
        try {
            val uri = Uri.parse("smsto:$cleanPhone")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            onSuccess()
        } catch (e: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("sms:$cleanPhone")
                    putExtra("sms_body", message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallbackIntent)
                onSuccess()
            } catch (e2: Exception) {
                Toast.makeText(context, "Unable to launch SMS app", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Dial parent phone number directly
     */
    fun dialPhone(context: Context, phone: String) {
        val cleanPhone = formatPhoneForSms(phone)
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to dial number", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Share text report via system share sheet (WhatsApp, Email, Telegram, Messages, etc.)
     */
    fun shareTextReport(context: Context, title: String, content: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val chooser = Intent.createChooser(intent, "Share via WhatsApp / SMS")
            chooser.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Sharing failed", Toast.LENGTH_SHORT).show()
        }
    }
}
