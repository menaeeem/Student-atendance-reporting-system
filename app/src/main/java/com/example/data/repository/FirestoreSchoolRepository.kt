package com.example.data.repository

import com.example.data.firebase.FirebaseProvider
import com.example.data.firebase.FirestoreErrorHandler
import com.example.data.firebase.OperationType
import com.example.data.local.SchoolDao
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceLog
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolProfile
import com.example.data.model.Student
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ThreadLocalRandom

data class MigrationResult(
    val classesMigrated: Int,
    val studentsMigrated: Int,
    val attendanceMigrated: Int,
    val dailyLogsMigrated: Int
)

class FirestoreSchoolRepository(
    private val workspaceIdProvider: () -> String = { "" },
    private val schoolDao: SchoolDao? = null,
    private val onError: ((String) -> Unit)? = null
) {

    private val firestore: FirebaseFirestore
        get() = FirebaseProvider.getFirestore()

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private fun resolveValidWorkspaceOrNull(explicit: String? = null): String? {
        if (auth.currentUser == null) return null
        val candidate = if (!explicit.isNullOrBlank() && explicit.trim() != "default_school") {
            explicit.trim()
        } else {
            workspaceIdProvider().trim()
        }
        return if (candidate.isBlank() || candidate == "default_school") null else candidate
    }

    private fun requireValidWorkspace(explicit: String? = null): String {
        if (auth.currentUser == null) {
            throw IllegalStateException("Please sign in to access cloud data.")
        }
        val candidate = if (!explicit.isNullOrBlank() && explicit.trim() != "default_school") {
            explicit.trim()
        } else {
            workspaceIdProvider().trim()
        }
        if (candidate.isBlank() || candidate == "default_school") {
            throw IllegalStateException("No active school or personal workspace is configured for this account.")
        }
        return candidate
    }

    private fun reportListenerError(error: Throwable, path: String) {
        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path)
        onError?.invoke(FirestoreErrorHandler.toUserFriendlyMessage(error, "Unable to sync data from cloud."))
    }

    private suspend fun <T> executeFirestoreOp(
        operationType: OperationType,
        path: String,
        block: suspend () -> T
    ): T {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, operationType, path)
            throw e
        }
    }

    private fun <T> observeQueryList(
        explicitWorkspaceId: String? = null,
        collectionName: String,
        queryBuilder: (Query) -> Query = { it },
        mapper: (List<DocumentSnapshot>) -> List<T>
    ): Flow<List<T>> = callbackFlow {
        val ws = resolveValidWorkspaceOrNull(explicitWorkspaceId)
        if (ws == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val path = "workspaces/$ws/$collectionName"
        val baseQuery: Query = firestore.collection("workspaces").document(ws).collection(collectionName)
        val registration = queryBuilder(baseQuery).addSnapshotListener { snapshot, error ->
            if (error != null) {
                reportListenerError(error, path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(mapper(snapshot.documents)).isSuccess
            }
        }
        awaitClose { registration.remove() }
    }

    private fun generateUniquePositiveId(): Long {
        val ms = System.currentTimeMillis()
        val rnd = ThreadLocalRandom.current().nextInt(100, 999)
        return (ms * 1000L) + rnd
    }

    // --- Document Mapping Helpers ---
    private fun DocumentSnapshot.toSchoolClass(): SchoolClass {
        return SchoolClass(
            id = getLong("id") ?: id.toLongOrNull() ?: 0L,
            name = getString("name") ?: "",
            grade = getString("grade") ?: "",
            section = getString("section") ?: "",
            workspaceId = getString("workspaceId") ?: "",
            createdByUsername = getString("createdByUsername") ?: ""
        )
    }

    private fun DocumentSnapshot.toStudent(): Student {
        return Student(
            id = getLong("id") ?: id.toLongOrNull() ?: 0L,
            rollNo = getString("rollNo") ?: "",
            name = getString("name") ?: "",
            fatherName = getString("fatherName") ?: "",
            classId = getLong("classId") ?: 0L,
            parentPhone = getString("parentPhone") ?: "",
            parentWhatsApp = getString("parentWhatsApp") ?: "",
            workspaceId = getString("workspaceId") ?: "",
            createdByUsername = getString("createdByUsername") ?: ""
        )
    }

    private fun DocumentSnapshot.toAttendanceRecord(): AttendanceRecord {
        val statusStr = getString("status") ?: AttendanceStatus.PRESENT.name
        val status = AttendanceStatus.entries.firstOrNull { it.name == statusStr } ?: AttendanceStatus.PRESENT
        return AttendanceRecord(
            id = getLong("id") ?: id.toLongOrNull() ?: 0L,
            studentId = getLong("studentId") ?: 0L,
            classId = getLong("classId") ?: 0L,
            date = getString("date") ?: "",
            status = status,
            remarks = getString("remarks") ?: "",
            notifiedParent = getBoolean("notifiedParent") ?: false,
            timestamp = getLong("timestamp") ?: System.currentTimeMillis()
        )
    }

    private fun DocumentSnapshot.toDailyAttendanceLog(): DailyAttendanceLog {
        val rate = when (val r = get("attendanceRate")) {
            is Number -> r.toFloat()
            else -> 0f
        }
        return DailyAttendanceLog(
            id = getLong("id") ?: id.toLongOrNull() ?: 0L,
            classId = getLong("classId") ?: 0L,
            className = getString("className") ?: "",
            date = getString("date") ?: "",
            totalStudents = (get("totalStudents") as? Number)?.toInt() ?: 0,
            presentCount = (get("presentCount") as? Number)?.toInt() ?: 0,
            absentCount = (get("absentCount") as? Number)?.toInt() ?: 0,
            leaveCount = (get("leaveCount") as? Number)?.toInt() ?: 0,
            lateCount = (get("lateCount") as? Number)?.toInt() ?: 0,
            attendanceRate = rate,
            recordedBy = getString("recordedBy") ?: "IT Incharge / Class Teacher",
            timestamp = getLong("timestamp") ?: System.currentTimeMillis(),
            remarks = getString("remarks") ?: ""
        )
    }

    private fun SchoolClass.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "grade" to grade,
        "section" to section,
        "workspaceId" to workspaceId,
        "createdByUsername" to createdByUsername
    )

    private fun Student.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "rollNo" to rollNo,
        "name" to name,
        "fatherName" to fatherName,
        "classId" to classId,
        "parentPhone" to parentPhone,
        "parentWhatsApp" to parentWhatsApp,
        "workspaceId" to workspaceId,
        "createdByUsername" to createdByUsername
    )

    private fun AttendanceRecord.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "studentId" to studentId,
        "classId" to classId,
        "date" to date,
        "status" to status.name,
        "remarks" to remarks,
        "notifiedParent" to notifiedParent,
        "timestamp" to timestamp
    )

    private fun DailyAttendanceLog.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "classId" to classId,
        "className" to className,
        "date" to date,
        "totalStudents" to totalStudents,
        "presentCount" to presentCount,
        "absentCount" to absentCount,
        "leaveCount" to leaveCount,
        "lateCount" to lateCount,
        "attendanceRate" to attendanceRate,
        "recordedBy" to recordedBy,
        "timestamp" to timestamp,
        "remarks" to remarks
    )

    private suspend fun commitBatchedDeletes(refs: List<DocumentReference>) {
        if (refs.isEmpty()) return
        val chunks = refs.chunked(400)
        for (chunk in chunks) {
            val batch = firestore.batch()
            for (ref in chunk) {
                batch.delete(ref)
            }
            batch.commit().await()
        }
    }

    // --- Flows for Classes ---
    val allClasses: Flow<List<SchoolClass>> = observeQueryList(
        collectionName = "classes",
        mapper = { docs -> docs.map { it.toSchoolClass() }.sortedBy { it.name } }
    )

    fun getClassesByWorkspace(workspaceId: String): Flow<List<SchoolClass>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "classes",
        mapper = { docs -> docs.map { it.toSchoolClass() }.sortedBy { it.name } }
    )

    fun getClassesByTeacher(username: String, workspaceId: String = ""): Flow<List<SchoolClass>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "classes",
        queryBuilder = { it.whereEqualTo("createdByUsername", username) },
        mapper = { docs -> docs.map { it.toSchoolClass() }.sortedBy { it.name } }
    )

    // --- Flows for Students ---
    val allStudents: Flow<List<Student>> = observeQueryList(
        collectionName = "students",
        mapper = { docs ->
            docs.map { it.toStudent() }
                .sortedWith(compareBy({ it.classId }, { it.rollNo.toLongOrNull() ?: Long.MAX_VALUE }, { it.rollNo }))
        }
    )

    fun getStudentsByClass(classId: Long, workspaceId: String = ""): Flow<List<Student>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "students",
        queryBuilder = { it.whereEqualTo("classId", classId) },
        mapper = { docs ->
            docs.map { it.toStudent() }
                .sortedWith(compareBy({ it.rollNo.toLongOrNull() ?: Long.MAX_VALUE }, { it.rollNo }))
        }
    )

    fun getStudentsByWorkspace(workspaceId: String): Flow<List<Student>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "students",
        mapper = { docs ->
            docs.map { it.toStudent() }
                .sortedWith(compareBy({ it.classId }, { it.rollNo.toLongOrNull() ?: Long.MAX_VALUE }, { it.rollNo }))
        }
    )

    fun getStudentsByTeacher(username: String, workspaceId: String = ""): Flow<List<Student>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "students",
        queryBuilder = { it.whereEqualTo("createdByUsername", username) },
        mapper = { docs ->
            docs.map { it.toStudent() }
                .sortedWith(compareBy({ it.classId }, { it.rollNo.toLongOrNull() ?: Long.MAX_VALUE }, { it.rollNo }))
        }
    )

    fun searchStudents(query: String, workspaceId: String = ""): Flow<List<Student>> {
        val cleanQuery = query.trim().lowercase()
        return observeQueryList(
            explicitWorkspaceId = workspaceId,
            collectionName = "students",
            mapper = { docs ->
                docs.map { it.toStudent() }
                    .filter { s ->
                        cleanQuery.isEmpty() ||
                            s.name.lowercase().contains(cleanQuery) ||
                            s.rollNo.lowercase().contains(cleanQuery)
                    }
                    .sortedBy { it.name }
            }
        )
    }

    fun searchStudentsByWorkspace(workspaceId: String, query: String): Flow<List<Student>> {
        return searchStudents(query, workspaceId)
    }

    // --- Flows for Attendance Dates & Logs ---
    val distinctDates: Flow<List<String>> = observeQueryList(
        collectionName = "attendance",
        mapper = { docs -> docs.mapNotNull { it.getString("date") }.distinct().sortedDescending() }
    )

    fun getDistinctDatesByWorkspace(workspaceId: String): Flow<List<String>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        mapper = { docs -> docs.mapNotNull { it.getString("date") }.distinct().sortedDescending() }
    )

    val datesWithDailyLogs: Flow<List<String>> = observeQueryList(
        collectionName = "dailyLogs",
        mapper = { docs -> docs.mapNotNull { it.getString("date") }.distinct().sortedDescending() }
    )

    fun getDatesWithDailyLogsByWorkspace(workspaceId: String): Flow<List<String>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "dailyLogs",
        mapper = { docs -> docs.mapNotNull { it.getString("date") }.distinct().sortedDescending() }
    )

    val allDailyLogs: Flow<List<DailyAttendanceLog>> = observeQueryList(
        collectionName = "dailyLogs",
        mapper = { docs ->
            docs.map { it.toDailyAttendanceLog() }
                .sortedWith(compareByDescending<DailyAttendanceLog> { it.date }.thenBy { it.className })
        }
    )

    fun getDailyLogsByWorkspace(workspaceId: String): Flow<List<DailyAttendanceLog>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "dailyLogs",
        mapper = { docs ->
            docs.map { it.toDailyAttendanceLog() }
                .sortedWith(compareByDescending<DailyAttendanceLog> { it.date }.thenBy { it.className })
        }
    )

    fun getDailyLogsByClass(classId: Long, workspaceId: String = ""): Flow<List<DailyAttendanceLog>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "dailyLogs",
        queryBuilder = { it.whereEqualTo("classId", classId) },
        mapper = { docs -> docs.map { it.toDailyAttendanceLog() }.sortedByDescending { it.date } }
    )

    fun getDailyLogsByDate(date: String, workspaceId: String = ""): Flow<List<DailyAttendanceLog>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "dailyLogs",
        queryBuilder = { it.whereEqualTo("date", date) },
        mapper = { docs -> docs.map { it.toDailyAttendanceLog() }.sortedBy { it.className } }
    )

    fun getDailyLogForClassAndDate(
        classId: Long,
        date: String,
        workspaceId: String = ""
    ): Flow<DailyAttendanceLog?> = callbackFlow {
        val ws = resolveValidWorkspaceOrNull(workspaceId)
        if (ws == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val docId = "${classId}_$date"
        val path = "workspaces/$ws/dailyLogs/$docId"
        val registration = firestore.collection("workspaces").document(ws)
            .collection("dailyLogs").document(docId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    reportListenerError(error, path)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toDailyAttendanceLog()).isSuccess
                } else {
                    trySend(null).isSuccess
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun getDailyLogForClassAndDateDirect(classId: Long, date: String): DailyAttendanceLog? {
        val ws = resolveValidWorkspaceOrNull() ?: return null
        val docId = "${classId}_$date"
        val path = "workspaces/$ws/dailyLogs/$docId"
        return executeFirestoreOp(OperationType.GET, path) {
            val doc = firestore.collection("workspaces").document(ws)
                .collection("dailyLogs").document(docId)
                .get()
                .await()
            if (doc.exists()) doc.toDailyAttendanceLog() else null
        }
    }

    // --- Flows for Attendance Records ---
    fun getAttendanceForClassAndDate(
        classId: Long,
        date: String,
        workspaceId: String = ""
    ): Flow<List<AttendanceRecord>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = { it.whereEqualTo("classId", classId).whereEqualTo("date", date) },
        mapper = { docs -> docs.map { it.toAttendanceRecord() } }
    )

    fun getAllAttendanceForDate(date: String): Flow<List<AttendanceRecord>> = observeQueryList(
        collectionName = "attendance",
        queryBuilder = { it.whereEqualTo("date", date) },
        mapper = { docs -> docs.map { it.toAttendanceRecord() } }
    )

    fun getAttendanceForWorkspaceAndDate(workspaceId: String, date: String): Flow<List<AttendanceRecord>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = { it.whereEqualTo("date", date) },
        mapper = { docs -> docs.map { it.toAttendanceRecord() } }
    )

    fun getAttendanceHistoryForStudent(studentId: Long, workspaceId: String = ""): Flow<List<AttendanceRecord>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = { it.whereEqualTo("studentId", studentId) },
        mapper = { docs -> docs.map { it.toAttendanceRecord() }.sortedByDescending { it.date } }
    )

    fun getDistinctDatesForClass(classId: Long, workspaceId: String = ""): Flow<List<String>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = { it.whereEqualTo("classId", classId) },
        mapper = { docs -> docs.mapNotNull { it.getString("date") }.distinct().sortedDescending() }
    )

    fun getAttendanceForClassBetweenDates(
        classId: Long,
        startDate: String,
        endDate: String,
        workspaceId: String = ""
    ): Flow<List<AttendanceRecord>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = {
            it.whereEqualTo("classId", classId)
                .whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
        },
        mapper = { docs -> docs.map { it.toAttendanceRecord() }.sortedByDescending { it.date } }
    )

    fun getAllAttendanceBetweenDates(startDate: String, endDate: String): Flow<List<AttendanceRecord>> = observeQueryList(
        collectionName = "attendance",
        queryBuilder = {
            it.whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
        },
        mapper = { docs -> docs.map { it.toAttendanceRecord() }.sortedByDescending { it.date } }
    )

    fun getAttendanceForStudentBetweenDates(
        studentId: Long,
        startDate: String,
        endDate: String,
        workspaceId: String = ""
    ): Flow<List<AttendanceRecord>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = {
            it.whereEqualTo("studentId", studentId)
                .whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
        },
        mapper = { docs -> docs.map { it.toAttendanceRecord() }.sortedByDescending { it.date } }
    )

    fun getAttendanceForWorkspaceBetweenDates(
        workspaceId: String,
        startDate: String,
        endDate: String
    ): Flow<List<AttendanceRecord>> = observeQueryList(
        explicitWorkspaceId = workspaceId,
        collectionName = "attendance",
        queryBuilder = {
            it.whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
        },
        mapper = { docs -> docs.map { it.toAttendanceRecord() }.sortedByDescending { it.date } }
    )

    suspend fun getAbsenteesForClassAndDate(classId: Long, date: String): List<AttendanceRecord> {
        val ws = resolveValidWorkspaceOrNull() ?: return emptyList()
        val path = "workspaces/$ws/attendance"
        return executeFirestoreOp(OperationType.LIST, path) {
            val snapshot = firestore.collection("workspaces").document(ws)
                .collection("attendance")
                .whereEqualTo("classId", classId)
                .whereEqualTo("date", date)
                .whereEqualTo("status", AttendanceStatus.ABSENT.name)
                .get()
                .await()
            snapshot.documents.map { it.toAttendanceRecord() }
        }
    }

    // --- Writes: Attendance Records ---
    suspend fun saveAttendanceRecord(record: AttendanceRecord): Long {
        val ws = requireValidWorkspace()
        val id = if (record.id > 0) record.id else generateUniquePositiveId()
        val docId = "${record.studentId}_${record.date}"
        val updated = record.copy(id = id)
        val path = "workspaces/$ws/attendance/$docId"

        executeFirestoreOp(OperationType.WRITE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("attendance").document(docId)
                .set(updated.toFirestoreMap())
                .await()
        }

        schoolDao?.insertOrUpdateAttendance(updated)
        return id
    }

    suspend fun saveAttendanceRecords(records: List<AttendanceRecord>) {
        if (records.isEmpty()) return
        val ws = requireValidWorkspace()
        val path = "workspaces/$ws/attendance"
        val updatedRecords = records.map { record ->
            val id = if (record.id > 0) record.id else generateUniquePositiveId()
            record.copy(id = id)
        }

        executeFirestoreOp(OperationType.WRITE, path) {
            val chunks = updatedRecords.chunked(400)
            for (chunk in chunks) {
                val batch = firestore.batch()
                for (record in chunk) {
                    val docId = "${record.studentId}_${record.date}"
                    val ref = firestore.collection("workspaces").document(ws)
                        .collection("attendance").document(docId)
                    batch.set(ref, record.toFirestoreMap())
                }
                batch.commit().await()
            }
        }

        schoolDao?.insertOrUpdateAttendanceList(updatedRecords)
    }

    suspend fun markParentNotified(studentId: Long, date: String) {
        val ws = requireValidWorkspace()
        val docId = "${studentId}_$date"
        val path = "workspaces/$ws/attendance/$docId"
        executeFirestoreOp(OperationType.UPDATE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("attendance").document(docId)
                .update("notifiedParent", true)
                .await()
        }

        schoolDao?.updateNotificationStatus(studentId, date, true)
    }

    suspend fun clearAttendance(classId: Long, date: String) {
        val ws = requireValidWorkspace()
        val path = "workspaces/$ws/attendance"

        executeFirestoreOp(OperationType.DELETE, path) {
            val snapshot = firestore.collection("workspaces").document(ws)
                .collection("attendance")
                .whereEqualTo("classId", classId)
                .whereEqualTo("date", date)
                .get()
                .await()

            val refs = snapshot.documents.map { it.reference }.toMutableList()
            val dailyLogRef = firestore.collection("workspaces").document(ws)
                .collection("dailyLogs").document("${classId}_$date")
            refs.add(dailyLogRef)

            commitBatchedDeletes(refs)
        }

        schoolDao?.clearAttendanceForClassAndDate(classId, date)
        schoolDao?.deleteDailyLog(classId, date)
    }

    // --- Writes: Daily Attendance Logs ---
    suspend fun saveDailyAttendanceLog(log: DailyAttendanceLog): Long {
        val ws = requireValidWorkspace()
        val id = if (log.id > 0) log.id else generateUniquePositiveId()
        val docId = "${log.classId}_${log.date}"
        val updated = log.copy(id = id)
        val path = "workspaces/$ws/dailyLogs/$docId"

        executeFirestoreOp(OperationType.WRITE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("dailyLogs").document(docId)
                .set(updated.toFirestoreMap())
                .await()
        }

        schoolDao?.insertOrUpdateDailyLog(updated)
        return id
    }

    suspend fun syncDailyAttendanceLog(
        classId: Long,
        className: String,
        date: String,
        recordedBy: String = "Class Incharge"
    ): DailyAttendanceLog {
        val ws = requireValidWorkspace()

        val students = executeFirestoreOp(OperationType.LIST, "workspaces/$ws/students") {
            firestore.collection("workspaces").document(ws)
                .collection("students")
                .whereEqualTo("classId", classId)
                .get()
                .await()
                .documents.map { it.toStudent() }
        }

        val records = executeFirestoreOp(OperationType.LIST, "workspaces/$ws/attendance") {
            firestore.collection("workspaces").document(ws)
                .collection("attendance")
                .whereEqualTo("classId", classId)
                .whereEqualTo("date", date)
                .get()
                .await()
                .documents.map { it.toAttendanceRecord() }
        }
        val recordMap = records.associateBy { it.studentId }

        var present = 0
        var absent = 0
        var leave = 0
        var late = 0

        students.forEach { student ->
            when (recordMap[student.id]?.status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.LEAVE -> leave++
                AttendanceStatus.LATE -> late++
                null -> {}
            }
        }

        val total = students.size
        val rate = if (total > 0) ((present + late).toFloat() / total) * 100f else 0f

        val log = DailyAttendanceLog(
            id = generateUniquePositiveId(),
            classId = classId,
            className = className,
            date = date,
            totalStudents = total,
            presentCount = present,
            absentCount = absent,
            leaveCount = leave,
            lateCount = late,
            attendanceRate = rate,
            recordedBy = recordedBy,
            timestamp = System.currentTimeMillis()
        )

        saveDailyAttendanceLog(log)
        return log
    }

    suspend fun deleteDailyLog(classId: Long, date: String) {
        val ws = requireValidWorkspace()
        val docId = "${classId}_$date"
        val path = "workspaces/$ws/dailyLogs/$docId"
        executeFirestoreOp(OperationType.DELETE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("dailyLogs").document(docId)
                .delete()
                .await()
        }

        schoolDao?.deleteDailyLog(classId, date)
    }

    // --- Writes: Class Operations ---
    suspend fun addClass(schoolClass: SchoolClass): Long {
        val ws = requireValidWorkspace(schoolClass.workspaceId)
        val id = if (schoolClass.id > 0) schoolClass.id else generateUniquePositiveId()
        val updated = schoolClass.copy(id = id, workspaceId = ws)
        val path = "workspaces/$ws/classes/$id"

        executeFirestoreOp(OperationType.CREATE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("classes").document(id.toString())
                .set(updated.toFirestoreMap())
                .await()
        }

        schoolDao?.insertClass(updated)
        return id
    }

    suspend fun deleteClass(schoolClass: SchoolClass) {
        val ws = requireValidWorkspace(schoolClass.workspaceId)
        val classId = schoolClass.id
        val path = "workspaces/$ws/classes/$classId"

        executeFirestoreOp(OperationType.DELETE, path) {
            val studentSnap = firestore.collection("workspaces").document(ws)
                .collection("students")
                .whereEqualTo("classId", classId)
                .get()
                .await()

            val attSnap = firestore.collection("workspaces").document(ws)
                .collection("attendance")
                .whereEqualTo("classId", classId)
                .get()
                .await()

            val logSnap = firestore.collection("workspaces").document(ws)
                .collection("dailyLogs")
                .whereEqualTo("classId", classId)
                .get()
                .await()

            val refsToDelete = mutableListOf<DocumentReference>()
            refsToDelete.add(
                firestore.collection("workspaces").document(ws)
                    .collection("classes").document(classId.toString())
            )
            refsToDelete.addAll(studentSnap.documents.map { it.reference })
            refsToDelete.addAll(attSnap.documents.map { it.reference })
            refsToDelete.addAll(logSnap.documents.map { it.reference })

            commitBatchedDeletes(refsToDelete)
        }

        schoolDao?.deleteClass(schoolClass)
    }

    // --- Writes: Student Operations ---
    suspend fun addStudent(student: Student): Long {
        val ws = requireValidWorkspace(student.workspaceId)
        val id = if (student.id > 0) student.id else generateUniquePositiveId()
        val updated = student.copy(id = id, workspaceId = ws)
        val path = "workspaces/$ws/students/$id"

        executeFirestoreOp(OperationType.CREATE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("students").document(id.toString())
                .set(updated.toFirestoreMap())
                .await()
        }

        schoolDao?.insertStudent(updated)
        return id
    }

    suspend fun addStudents(students: List<Student>): List<Long> {
        if (students.isEmpty()) return emptyList()
        val ws = requireValidWorkspace(students.firstOrNull()?.workspaceId)
        val path = "workspaces/$ws/students"

        val updatedStudents = students.map { s ->
            val id = if (s.id > 0) s.id else generateUniquePositiveId()
            s.copy(id = id, workspaceId = ws)
        }

        executeFirestoreOp(OperationType.WRITE, path) {
            val chunks = updatedStudents.chunked(400)
            for (chunk in chunks) {
                val batch = firestore.batch()
                for (updated in chunk) {
                    val ref = firestore.collection("workspaces").document(ws)
                        .collection("students").document(updated.id.toString())
                    batch.set(ref, updated.toFirestoreMap())
                }
                batch.commit().await()
            }
        }

        schoolDao?.insertStudents(updatedStudents)
        return updatedStudents.map { it.id }
    }

    suspend fun updateStudent(student: Student) {
        val ws = requireValidWorkspace(student.workspaceId)
        val updated = student.copy(workspaceId = ws)
        val path = "workspaces/$ws/students/${updated.id}"
        executeFirestoreOp(OperationType.UPDATE, path) {
            firestore.collection("workspaces").document(ws)
                .collection("students").document(updated.id.toString())
                .set(updated.toFirestoreMap())
                .await()
        }

        schoolDao?.updateStudent(updated)
    }

    suspend fun deleteStudent(student: Student) {
        val ws = requireValidWorkspace(student.workspaceId)
        val studentId = student.id
        val path = "workspaces/$ws/students/$studentId"

        executeFirestoreOp(OperationType.DELETE, path) {
            val attSnap = firestore.collection("workspaces").document(ws)
                .collection("attendance")
                .whereEqualTo("studentId", studentId)
                .get()
                .await()

            val refsToDelete = mutableListOf<DocumentReference>()
            refsToDelete.add(
                firestore.collection("workspaces").document(ws)
                    .collection("students").document(studentId.toString())
            )
            refsToDelete.addAll(attSnap.documents.map { it.reference })

            commitBatchedDeletes(refsToDelete)
        }

        schoolDao?.deleteStudent(student)
    }

    suspend fun seedInitialDataIfEmpty() {
        // No default sample data; database starts completely clean for user data.
    }

    // --- Workspaces & School Profile on workspaces/{workspaceId} ---
    suspend fun getSchoolProfile(workspaceId: String): SchoolProfile? {
        val ws = resolveValidWorkspaceOrNull(workspaceId) ?: return null
        val path = "workspaces/$ws"
        return executeFirestoreOp(OperationType.GET, path) {
            val doc = firestore.collection("workspaces").document(ws).get().await()
            if (doc.exists()) {
                SchoolProfile(
                    schoolName = doc.getString("schoolName") ?: doc.getString("name") ?: "",
                    schoolLevel = doc.getString("schoolLevel") ?: "",
                    gender = doc.getString("gender") ?: "",
                    address = doc.getString("address") ?: "",
                    emisCode = doc.getString("emisCode") ?: "",
                    motto = doc.getString("motto") ?: "",
                    phone = doc.getString("phone") ?: "",
                    logoUri = doc.getString("logoUri")
                )
            } else null
        }
    }

    suspend fun saveSchoolProfile(workspaceId: String, profile: SchoolProfile) {
        val ws = requireValidWorkspace(workspaceId)
        val path = "workspaces/$ws"
        val data = mapOf(
            "schoolName" to profile.schoolName,
            "schoolLevel" to profile.schoolLevel,
            "gender" to profile.gender,
            "address" to profile.address,
            "emisCode" to profile.emisCode,
            "motto" to profile.motto,
            "phone" to profile.phone,
            "logoUri" to (profile.logoUri ?: ""),
            "workspaceId" to ws,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        executeFirestoreOp(OperationType.WRITE, path) {
            firestore.collection("workspaces").document(ws).set(data, SetOptions.merge()).await()
        }
    }

    suspend fun deleteSchoolProfile(workspaceId: String) {
        val ws = requireValidWorkspace(workspaceId)
        val path = "workspaces/$ws"
        executeFirestoreOp(OperationType.DELETE, path) {
            firestore.collection("workspaces").document(ws).delete().await()
        }
    }

    // --- One-Time Phone Room Data to Cloud Migration ---
    suspend fun migrateFromRoom(dao: SchoolDao, targetWorkspaceId: String): MigrationResult {
        val ws = requireValidWorkspace(targetWorkspaceId)
        val currentUsername = auth.currentUser?.email?.substringBefore("@")?.lowercase() ?: ""

        // 1. Classes
        val localClasses = dao.getAllClassesDirect()
        if (localClasses.isNotEmpty()) {
            executeFirestoreOp(OperationType.WRITE, "workspaces/$ws/classes") {
                val chunks = localClasses.chunked(400)
                for (chunk in chunks) {
                    val batch = firestore.batch()
                    for (sc in chunk) {
                        val id = if (sc.id > 0) sc.id else generateUniquePositiveId()
                        val updated = sc.copy(
                            id = id,
                            workspaceId = ws,
                            createdByUsername = sc.createdByUsername.ifBlank { currentUsername }
                        )
                        val ref = firestore.collection("workspaces").document(ws)
                            .collection("classes").document(id.toString())
                        batch.set(ref, updated.toFirestoreMap())
                    }
                    batch.commit().await()
                }
            }
        }

        // 2. Students
        val localStudents = dao.getAllStudentsDirect()
        if (localStudents.isNotEmpty()) {
            executeFirestoreOp(OperationType.WRITE, "workspaces/$ws/students") {
                val chunks = localStudents.chunked(400)
                for (chunk in chunks) {
                    val batch = firestore.batch()
                    for (st in chunk) {
                        val id = if (st.id > 0) st.id else generateUniquePositiveId()
                        val updated = st.copy(
                            id = id,
                            workspaceId = ws,
                            createdByUsername = st.createdByUsername.ifBlank { currentUsername }
                        )
                        val ref = firestore.collection("workspaces").document(ws)
                            .collection("students").document(id.toString())
                        batch.set(ref, updated.toFirestoreMap())
                    }
                    batch.commit().await()
                }
            }
        }

        // 3. Attendance
        val localAttendance = dao.getAllAttendanceDirect()
        if (localAttendance.isNotEmpty()) {
            executeFirestoreOp(OperationType.WRITE, "workspaces/$ws/attendance") {
                val chunks = localAttendance.chunked(400)
                for (chunk in chunks) {
                    val batch = firestore.batch()
                    for (att in chunk) {
                        val id = if (att.id > 0) att.id else generateUniquePositiveId()
                        val docId = "${att.studentId}_${att.date}"
                        val updated = att.copy(id = id)
                        val ref = firestore.collection("workspaces").document(ws)
                            .collection("attendance").document(docId)
                        batch.set(ref, updated.toFirestoreMap())
                    }
                    batch.commit().await()
                }
            }
        }

        // 4. Daily Logs
        val localLogs = dao.getAllDailyLogsDirect()
        if (localLogs.isNotEmpty()) {
            executeFirestoreOp(OperationType.WRITE, "workspaces/$ws/dailyLogs") {
                val chunks = localLogs.chunked(400)
                for (chunk in chunks) {
                    val batch = firestore.batch()
                    for (lg in chunk) {
                        val id = if (lg.id > 0) lg.id else generateUniquePositiveId()
                        val docId = "${lg.classId}_${lg.date}"
                        val updated = lg.copy(id = id)
                        val ref = firestore.collection("workspaces").document(ws)
                            .collection("dailyLogs").document(docId)
                        batch.set(ref, updated.toFirestoreMap())
                    }
                    batch.commit().await()
                }
            }
        }

        return MigrationResult(
            classesMigrated = localClasses.size,
            studentsMigrated = localStudents.size,
            attendanceMigrated = localAttendance.size,
            dailyLogsMigrated = localLogs.size
        )
    }
}
