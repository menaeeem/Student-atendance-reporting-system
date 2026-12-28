package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.Student
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

data class ExcelImportResult(
    val validStudents: List<Student>,
    val errors: List<String>,
    val duplicatesCount: Int,
    val totalRowsRead: Int
)

object ExcelImportHelper {

    const val CSV_TEMPLATE = """RollNo,StudentName,FatherName,ParentPhone,WhatsApp
1,Muhammad Ali,Ahmed Khan,03011234567,03011234567
2,Fatima Zahra,Tariq Mahmood,03027654321,03027654321
3,Usman Ghani,Abdul Rehman,03009876543,03009876543
4,Ayesha Bibi,Muhammad Aslam,03035551234,03035551234
5,Bilal Hassan,Hassan Raza,03051112233,03051112233"""

    const val SAMPLE_EXCEL_DATA = CSV_TEMPLATE

    fun parseExcelText(text: String): List<ParsedStudentItem> {
        val lines = text.lines().filter { it.isNotBlank() }
        val result = mutableListOf<ParsedStudentItem>()
        lines.forEachIndexed { index, line ->
            if (index == 0 && (line.contains("roll", true) || line.contains("name", true))) return@forEachIndexed
            val parts = line.split(",", "\t", ";").map { it.trim().removeSurrounding("\"") }
            if (parts.isEmpty()) return@forEachIndexed
            val roll = parts.getOrNull(0) ?: ""
            val name = parts.getOrNull(1) ?: ""
            val father = parts.getOrNull(2) ?: ""
            val phone = parts.getOrNull(3) ?: ""
            val err = if (roll.isBlank() || name.isBlank()) "Missing Roll No or Name" else null
            result.add(
                ParsedStudentItem(
                    rollNo = roll,
                    name = name,
                    fatherName = father,
                    phone = phone,
                    error = err
                )
            )
        }
        return result
    }

    fun parseStudentFile(
        context: Context,
        uri: Uri,
        targetClassId: Long,
        workspaceId: String,
        createdByUsername: String,
        existingRollNumbers: Set<String>
    ): ExcelImportResult {
        val fileName = getFileName(context, uri).lowercase()
        return if (fileName.endsWith(".xlsx")) {
            parseXlsx(context, uri, targetClassId, workspaceId, createdByUsername, existingRollNumbers)
        } else {
            parseCsv(context, uri, targetClassId, workspaceId, createdByUsername, existingRollNumbers)
        }
    }

    fun parseCsvText(
        csvContent: String,
        targetClassId: Long,
        workspaceId: String,
        createdByUsername: String,
        existingRollNumbers: Set<String>
    ): ExcelImportResult {
        val lines = csvContent.lines().filter { it.isNotBlank() }
        val validStudents = mutableListOf<Student>()
        val errors = mutableListOf<String>()
        val seenRollNumbers = existingRollNumbers.toMutableSet()
        var duplicatesCount = 0

        lines.forEachIndexed { index, line ->
            // Skip header if line contains keywords
            if (index == 0 && (line.contains("roll", ignoreCase = true) || line.contains("name", ignoreCase = true))) {
                return@forEachIndexed
            }

            // Split by comma or tab or semicolon
            val tokens = splitCsvLine(line)
            if (tokens.isEmpty()) return@forEachIndexed

            val roll = tokens.getOrNull(0)?.trim() ?: ""
            val name = tokens.getOrNull(1)?.trim() ?: ""
            val father = tokens.getOrNull(2)?.trim() ?: ""
            val phone = tokens.getOrNull(3)?.trim() ?: ""
            val whatsapp = tokens.getOrNull(4)?.trim() ?: phone

            if (roll.isBlank() || name.isBlank()) {
                errors.add("Row ${index + 1}: Missing Roll No or Student Name ('$line')")
                return@forEachIndexed
            }

            if (seenRollNumbers.contains(roll)) {
                duplicatesCount++
                errors.add("Row ${index + 1}: Duplicate Roll No '$roll' for '$name' (already exists)")
                return@forEachIndexed
            }

            seenRollNumbers.add(roll)
            validStudents.add(
                Student(
                    rollNo = roll,
                    name = name,
                    fatherName = father.ifBlank { "Parent / Guardian" },
                    classId = targetClassId,
                    parentPhone = phone,
                    parentWhatsApp = whatsapp,
                    workspaceId = workspaceId,
                    createdByUsername = createdByUsername
                )
            )
        }

        return ExcelImportResult(
            validStudents = validStudents,
            errors = errors,
            duplicatesCount = duplicatesCount,
            totalRowsRead = lines.size
        )
    }

    private fun parseCsv(
        context: Context,
        uri: Uri,
        targetClassId: Long,
        workspaceId: String,
        createdByUsername: String,
        existingRollNumbers: Set<String>
    ): ExcelImportResult {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return ExcelImportResult(emptyList(), listOf("Cannot open file"), 0, 0)
            val content = inputStream.bufferedReader().use { it.readText() }
            parseCsvText(content, targetClassId, workspaceId, createdByUsername, existingRollNumbers)
        } catch (e: Exception) {
            ExcelImportResult(emptyList(), listOf("Error reading CSV: ${e.localizedMessage}"), 0, 0)
        }
    }

    private fun parseXlsx(
        context: Context,
        uri: Uri,
        targetClassId: Long,
        workspaceId: String,
        createdByUsername: String,
        existingRollNumbers: Set<String>
    ): ExcelImportResult {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return ExcelImportResult(emptyList(), listOf("Cannot open XLSX stream"), 0, 0)

            val sharedStrings = mutableListOf<String>()
            val rows = mutableListOf<List<String>>()

            // XLSX is a ZIP container: read sharedStrings.xml first, then sheet1.xml
            val zipBytes = inputStream.use { it.readBytes() }

            // Extract shared strings
            ZipInputStream(zipBytes.inputStream()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name.endsWith("sharedStrings.xml", ignoreCase = true)) {
                        val text = BufferedReader(InputStreamReader(zip)).readText()
                        sharedStrings.addAll(extractSharedStrings(text))
                    }
                    entry = zip.nextEntry
                }
            }

            // Extract sheet1
            ZipInputStream(zipBytes.inputStream()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name.contains("sheet1.xml", ignoreCase = true)) {
                        val sheetText = BufferedReader(InputStreamReader(zip)).readText()
                        rows.addAll(extractSheetRows(sheetText, sharedStrings))
                    }
                    entry = zip.nextEntry
                }
            }

            if (rows.isEmpty()) {
                return ExcelImportResult(emptyList(), listOf("No readable student rows found in Excel sheet"), 0, 0)
            }

            val validStudents = mutableListOf<Student>()
            val errors = mutableListOf<String>()
            val seenRoll = existingRollNumbers.toMutableSet()
            var duplicates = 0

            rows.forEachIndexed { index, tokens ->
                if (index == 0 && (tokens.any { it.contains("roll", true) || it.contains("name", true) })) {
                    return@forEachIndexed
                }
                val roll = tokens.getOrNull(0)?.trim() ?: ""
                val name = tokens.getOrNull(1)?.trim() ?: ""
                val father = tokens.getOrNull(2)?.trim() ?: ""
                val phone = tokens.getOrNull(3)?.trim() ?: ""
                val whatsapp = tokens.getOrNull(4)?.trim() ?: phone

                if (roll.isBlank() || name.isBlank()) {
                    errors.add("Row ${index + 1}: Missing Roll No or Student Name")
                    return@forEachIndexed
                }
                if (seenRoll.contains(roll)) {
                    duplicates++
                    errors.add("Row ${index + 1}: Duplicate Roll No '$roll' ($name)")
                    return@forEachIndexed
                }
                seenRoll.add(roll)
                validStudents.add(
                    Student(
                        rollNo = roll,
                        name = name,
                        fatherName = father.ifBlank { "Parent" },
                        classId = targetClassId,
                        parentPhone = phone,
                        parentWhatsApp = whatsapp,
                        workspaceId = workspaceId,
                        createdByUsername = createdByUsername
                    )
                )
            }

            ExcelImportResult(
                validStudents = validStudents,
                errors = errors,
                duplicatesCount = duplicates,
                totalRowsRead = rows.size
            )
        } catch (e: Exception) {
            ExcelImportResult(emptyList(), listOf("Excel reading failed: ${e.message}"), 0, 0)
        }
    }

    private fun extractSharedStrings(xml: String): List<String> {
        val result = mutableListOf<String>()
        val regex = Regex("<t(?:\\s[^>]*)?>(.*?)</t>", RegexOption.DOT_MATCHES_ALL)
        regex.findAll(xml).forEach { match ->
            result.add(match.groupValues[1].replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">"))
        }
        return result
    }

    private fun extractSheetRows(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val rowRegex = Regex("<row[^>]*>(.*?)</row>", RegexOption.DOT_MATCHES_ALL)
        val cellRegex = Regex("<c[^>]*?(?:\\st=\"(s)\")?[^>]*><v>(\\d+)</v></c>|<c[^>]*><is><t>(.*?)</t></is></c>", RegexOption.DOT_MATCHES_ALL)

        rowRegex.findAll(xml).forEach { rowMatch ->
            val rowContent = rowMatch.groupValues[1]
            val cellList = mutableListOf<String>()
            cellRegex.findAll(rowContent).forEach { cellMatch ->
                val isShared = cellMatch.groupValues[1] == "s"
                val value = cellMatch.groupValues[2]
                val inlineText = cellMatch.groupValues[3]

                when {
                    inlineText.isNotBlank() -> cellList.add(inlineText.trim())
                    isShared -> {
                        val index = value.toIntOrNull() ?: -1
                        val text = sharedStrings.getOrNull(index) ?: ""
                        cellList.add(text.trim())
                    }
                    value.isNotBlank() -> cellList.add(value.trim())
                    else -> cellList.add("")
                }
            }
            if (cellList.any { it.isNotBlank() }) {
                rows.add(cellList)
            }
        }
        return rows
    }

    private fun splitCsvLine(line: String): List<String> {
        val delimiter = when {
            line.contains("\t") -> '\t'
            line.contains(";") -> ';'
            else -> ','
        }
        val result = mutableListOf<String>()
        var inQuotes = false
        val sb = java.lang.StringBuilder()

        for (ch in line) {
            when {
                ch == '\"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result.add(sb.toString().trim().removeSurrounding("\""))
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
        }
        result.add(sb.toString().trim().removeSurrounding("\""))
        return result
    }

    private fun getFileName(context: Context, uri: Uri): String {
        var name = "import_file.csv"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    name = cursor.getString(nameIndex) ?: name
                }
            }
        } catch (_: Exception) {}
        return name
    }
}
