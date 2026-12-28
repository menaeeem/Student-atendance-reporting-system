package com.example.ui.attendance

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FirebaseProvider
import com.example.data.firebase.FirestoreErrorHandler
import com.example.data.firebase.OperationType
import com.example.data.local.AppDatabase
import com.example.data.model.AccountStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAttendanceLog
import com.example.data.model.DailyClassSummary
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolProfile
import com.example.data.model.Student
import com.example.data.model.StudentWithAttendance
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.FirestoreSchoolRepository
import com.example.data.repository.MigrationResult
import com.example.util.NotificationHelper
import com.example.util.ParsedStudentItem
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class FontSizePreference(
    val title: String,
    val subtitle: String,
    val scaleMultiplier: Float
) {
    STANDARD("Standard (100%)", "Default font size", 1.0f),
    MEDIUM("Medium (115%)", "Clearer text for easy scanning", 1.15f),
    LARGE("Large (130%)", "Large display for comfortable reading", 1.30f),
    EXTRA_LARGE("Senior / Extra Large (145%)", "Maximum readability for eye sight", 1.45f)
}

enum class AttendanceSortOption(val title: String, val shortName: String) {
    ROLL_ASC("Roll No (Ascending 1→99)", "Roll ↑"),
    ROLL_DESC("Roll No (Descending 99→1)", "Roll ↓"),
    NAME_ASC("Name (A to Z)", "Name A-Z"),
    NAME_DESC("Name (Z to A)", "Name Z-A")
}

enum class ReportPeriod(val title: String, val subtitle: String, val daysCount: Int) {
    WEEKLY("Weekly", "Last 7 Days", 7),
    MONTHLY("Monthly", "Last 30 Days", 30),
    YEARLY("Yearly", "Current Academic Year (365 Days)", 365)
}

data class StudentPeriodicAttendance(
    val student: Student,
    val totalDays: Int,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val lateCount: Int,
    val attendanceRate: Float
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FirestoreSchoolRepository
    val authRepository: AuthRepository
    private val db: AppDatabase
    private val prefs = application.getSharedPreferences("sars_app_prefs", Context.MODE_PRIVATE)

    private val _errorMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val errorMessages: SharedFlow<String> = _errorMessages.asSharedFlow()

    private fun emitError(e: Throwable, fallback: String) {
        _errorMessages.tryEmit(FirestoreErrorHandler.toUserFriendlyMessage(e, fallback))
    }

    private fun isSessionReadyForWorkspace(user: UserAccount?): Boolean {
        return user != null &&
            user.status == AccountStatus.ACTIVE &&
            user.workspaceId.isNotBlank() &&
            user.workspaceId != "default_school" &&
            FirebaseAuth.getInstance().currentUser != null
    }

    private val _currentAuthUser = MutableStateFlow<UserAccount?>(null)
    val currentAuthUser: StateFlow<UserAccount?> = _currentAuthUser.asStateFlow()

    fun setCurrentAuthUser(user: UserAccount?) {
        val previousWs = _currentAuthUser.value?.workspaceId
        val nextWs = user?.workspaceId
        if (user == null || previousWs != nextWs) {
            _selectedClass.value = null
            _pastSelectedClass.value = null
        }
        _currentAuthUser.value = user
        _schoolProfile.value = SchoolProfile()

        if (user != null) {
            saveUserProfile(
                UserProfile(
                    isLoggedIn = true,
                    name = user.fullName,
                    emailOrPhone = user.phoneNumber.ifBlank { user.username },
                    role = user.role.titleEn
                )
            )
            if (isSessionReadyForWorkspace(user)) {
                loadSchoolProfileForWorkspace(user.workspaceId)
            }
        } else {
            logoutUser()
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (_: Exception) { }
        }
    }

    private val _schoolProfile = MutableStateFlow(SchoolProfile())
    val schoolProfile: StateFlow<SchoolProfile> = _schoolProfile.asStateFlow()

    private fun getLocalSchoolProfile(workspaceId: String): SchoolProfile {
        if (workspaceId.isBlank()) return SchoolProfile()
        val name = prefs.getString("school_name_$workspaceId", "") ?: ""
        if (name.isBlank()) return SchoolProfile()
        return SchoolProfile(
            schoolName = name,
            schoolLevel = prefs.getString("school_level_$workspaceId", "") ?: "",
            gender = prefs.getString("school_gender_$workspaceId", "") ?: "",
            address = prefs.getString("school_address_$workspaceId", "") ?: "",
            emisCode = prefs.getString("school_emis_$workspaceId", "") ?: "",
            motto = prefs.getString("school_motto_$workspaceId", "") ?: "",
            phone = prefs.getString("school_phone_$workspaceId", "") ?: "",
            logoUri = prefs.getString("school_logo_uri_$workspaceId", null)
        )
    }

    private fun saveLocalSchoolProfile(workspaceId: String, profile: SchoolProfile) {
        if (workspaceId.isBlank()) return
        prefs.edit()
            .putString("school_name_$workspaceId", profile.schoolName)
            .putString("school_level_$workspaceId", profile.schoolLevel)
            .putString("school_gender_$workspaceId", profile.gender)
            .putString("school_address_$workspaceId", profile.address)
            .putString("school_emis_$workspaceId", profile.emisCode)
            .putString("school_motto_$workspaceId", profile.motto)
            .putString("school_phone_$workspaceId", profile.phone)
            .putString("school_logo_uri_$workspaceId", profile.logoUri)
            .apply()
    }

    fun loadSchoolProfileForWorkspace(workspaceId: String) {
        _schoolProfile.value = SchoolProfile()
        if (workspaceId.isBlank() || workspaceId == "default_school") return
        if (FirebaseAuth.getInstance().currentUser == null) return

        viewModelScope.launch {
            try {
                val doc = FirebaseProvider.getFirestore()
                    .collection("workspaces")
                    .document(workspaceId)
                    .get()
                    .await()
                if (doc.exists()) {
                    val profile = SchoolProfile(
                        schoolName = doc.getString("schoolName") ?: doc.getString("name") ?: "",
                        schoolLevel = doc.getString("schoolLevel") ?: "",
                        gender = doc.getString("gender") ?: "",
                        address = doc.getString("address") ?: "",
                        emisCode = doc.getString("emisCode") ?: "",
                        motto = doc.getString("motto") ?: "",
                        phone = doc.getString("phone") ?: "",
                        logoUri = doc.getString("logoUri")
                    )
                    saveLocalSchoolProfile(workspaceId, profile)
                    _schoolProfile.value = profile
                    return@launch
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "workspaces/$workspaceId")
                emitError(e, "Failed to load school profile from cloud.")
            }
            val local = getLocalSchoolProfile(workspaceId)
            _schoolProfile.value = local
        }
    }

    fun updateSchoolProfile(profile: SchoolProfile) {
        val workspaceId = _currentAuthUser.value?.workspaceId ?: ""
        _schoolProfile.value = profile
        if (workspaceId.isNotBlank() && workspaceId != "default_school") {
            saveLocalSchoolProfile(workspaceId, profile)
            viewModelScope.launch {
                try {
                    repository.saveSchoolProfile(workspaceId, profile)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emitError(e, "Failed to save school profile to cloud.")
                }
            }
        }
    }

    fun clearSchoolProfile() {
        val workspaceId = _currentAuthUser.value?.workspaceId ?: ""
        val emptyProfile = SchoolProfile()
        _schoolProfile.value = emptyProfile
        if (workspaceId.isNotBlank() && workspaceId != "default_school") {
            saveLocalSchoolProfile(workspaceId, emptyProfile)
            viewModelScope.launch {
                try {
                    repository.saveSchoolProfile(workspaceId, emptyProfile)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emitError(e, "Failed to clear school profile in cloud.")
                }
            }
        }
    }

    fun resetSchoolProfileToDefault() {
        clearSchoolProfile()
    }

    private val _userProfile = MutableStateFlow(
        UserProfile(
            isLoggedIn = prefs.getBoolean("user_is_logged_in", false),
            name = prefs.getString("user_name", "") ?: "",
            emailOrPhone = prefs.getString("user_email_or_phone", "") ?: "",
            authType = prefs.getString("user_auth_type", "GMAIL") ?: "GMAIL",
            role = prefs.getString("user_role", "Teacher / Incharge") ?: "Teacher / Incharge"
        )
    )
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    fun saveUserProfile(profile: UserProfile) {
        _userProfile.value = profile
        prefs.edit()
            .putBoolean("user_is_logged_in", profile.isLoggedIn)
            .putString("user_name", profile.name)
            .putString("user_email_or_phone", profile.emailOrPhone)
            .putString("user_auth_type", profile.authType)
            .putString("user_role", profile.role)
            .apply()
    }

    fun logoutUser() {
        val emptyProfile = UserProfile(isLoggedIn = false)
        _userProfile.value = emptyProfile
        prefs.edit()
            .putBoolean("user_is_logged_in", false)
            .putString("user_name", "")
            .putString("user_email_or_phone", "")
            .apply()
    }

    private val _fontSizePreference = MutableStateFlow(
        try {
            val name = prefs.getString("font_size_pref", FontSizePreference.STANDARD.name)
            FontSizePreference.valueOf(name ?: FontSizePreference.STANDARD.name)
        } catch (e: Exception) {
            FontSizePreference.STANDARD
        }
    )
    val fontSizePreference: StateFlow<FontSizePreference> = _fontSizePreference.asStateFlow()

    fun setFontSizePreference(pref: FontSizePreference) {
        _fontSizePreference.value = pref
        prefs.edit().putString("font_size_pref", pref.name).apply()
    }

    init {
        db = AppDatabase.getDatabase(application, viewModelScope)
        repository = FirestoreSchoolRepository(
            workspaceIdProvider = { _currentAuthUser.value?.workspaceId?.trim() ?: "" },
            schoolDao = db.schoolDao(),
            onError = { msg -> _errorMessages.tryEmit(msg) }
        )
        authRepository = AuthRepository(
            authDao = db.authDao(),
            schoolDao = db.schoolDao(),
            onError = { msg -> _errorMessages.tryEmit(msg) }
        )
    }

    sealed class MigrationState {
        object Idle : MigrationState()
        object Loading : MigrationState()
        data class Success(val result: MigrationResult) : MigrationState()
        data class Error(val message: String) : MigrationState()
    }

    private val _migrationState = MutableStateFlow<MigrationState>(MigrationState.Idle)
    val migrationState: StateFlow<MigrationState> = _migrationState.asStateFlow()

    fun uploadPhoneDataToCloud() {
        val user = _currentAuthUser.value
        val workspaceId = user?.workspaceId?.trim() ?: ""
        if (!isSessionReadyForWorkspace(user)) {
            _migrationState.value = MigrationState.Error("Please sign in with an active workspace before uploading data.")
            return
        }
        viewModelScope.launch {
            _migrationState.value = MigrationState.Loading
            try {
                val result = repository.migrateFromRoom(db.schoolDao(), workspaceId)
                prefs.edit().putBoolean("cloud_migration_done_$workspaceId", true).apply()
                _migrationState.value = MigrationState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _migrationState.value = MigrationState.Error(
                    FirestoreErrorHandler.toUserFriendlyMessage(e, "Failed to upload phone data to cloud")
                )
            }
        }
    }

    fun isCloudMigrationDone(): Boolean {
        val workspaceId = _currentAuthUser.value?.workspaceId?.trim() ?: ""
        if (workspaceId.isBlank()) return false
        return prefs.getBoolean("cloud_migration_done_$workspaceId", false)
    }

    fun resetMigrationState() {
        _migrationState.value = MigrationState.Idle
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())

    val todayDateString: String = dateFormat.format(Date())

    private val _selectedDate = MutableStateFlow(todayDateString)
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _selectedClass = MutableStateFlow<SchoolClass?>(null)
    val selectedClass: StateFlow<SchoolClass?> = _selectedClass.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTemplateType = MutableStateFlow("ROMAN_URDU")
    val selectedTemplateType: StateFlow<String> = _selectedTemplateType.asStateFlow()

    private val _customTemplateText = MutableStateFlow(NotificationHelper.TEMPLATE_ROMAN_URDU)
    val customTemplateText: StateFlow<String> = _customTemplateText.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val allClasses: StateFlow<List<SchoolClass>> = _currentAuthUser
        .flatMapLatest { user ->
            if (!isSessionReadyForWorkspace(user)) {
                flowOf(emptyList())
            } else {
                val activeUser = user!!
                when (activeUser.role) {
                    UserRole.PRINCIPAL, UserRole.CONTROLLER, UserRole.PARENT -> {
                        repository.getClassesByWorkspace(activeUser.workspaceId)
                    }
                    UserRole.TEACHER -> {
                        repository.getClassesByTeacher(activeUser.username, activeUser.workspaceId)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allStudents: StateFlow<List<Student>> = _currentAuthUser
        .flatMapLatest { user ->
            if (!isSessionReadyForWorkspace(user)) {
                flowOf(emptyList())
            } else {
                val activeUser = user!!
                when (activeUser.role) {
                    UserRole.PRINCIPAL, UserRole.CONTROLLER, UserRole.PARENT -> {
                        repository.getStudentsByWorkspace(activeUser.workspaceId)
                    }
                    UserRole.TEACHER -> {
                        repository.getStudentsByTeacher(activeUser.username, activeUser.workspaceId)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Daily Attendance Logs from Cloud Firestore ---
    @OptIn(ExperimentalCoroutinesApi::class)
    val allDailyLogs: StateFlow<List<DailyAttendanceLog>> = _currentAuthUser
        .flatMapLatest { user ->
            if (isSessionReadyForWorkspace(user)) {
                repository.getDailyLogsByWorkspace(user!!.workspaceId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val distinctDatesWithLogs: StateFlow<List<String>> = _currentAuthUser
        .flatMapLatest { user ->
            if (!isSessionReadyForWorkspace(user)) {
                flowOf(emptyList())
            } else {
                val ws = user!!.workspaceId
                combine(
                    repository.getDistinctDatesByWorkspace(ws),
                    repository.getDatesWithDailyLogsByWorkspace(ws)
                ) { dates1, dates2 ->
                    (dates1 + dates2).distinct().sortedDescending()
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Past Records Filter State ---
    private val _pastSelectedClass = MutableStateFlow<SchoolClass?>(null)
    val pastSelectedClass: StateFlow<SchoolClass?> = _pastSelectedClass.asStateFlow()

    private val _pastSelectedDate = MutableStateFlow(todayDateString)
    val pastSelectedDate: StateFlow<String> = _pastSelectedDate.asStateFlow()

    private val _pastStatusFilter = MutableStateFlow<AttendanceStatus?>(null)
    val pastStatusFilter: StateFlow<AttendanceStatus?> = _pastStatusFilter.asStateFlow()

    private val _pastSearchQuery = MutableStateFlow("")
    val pastSearchQuery: StateFlow<String> = _pastSearchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val pastDailyLog: StateFlow<DailyAttendanceLog?> = combine(
        _currentAuthUser,
        _pastSelectedClass,
        _pastSelectedDate
    ) { user, schoolClass, date ->
        Triple(user, schoolClass, date)
    }.flatMapLatest { (user, schoolClass, date) ->
        if (isSessionReadyForWorkspace(user) && schoolClass != null) {
            repository.getDailyLogForClassAndDate(schoolClass.id, date, user!!.workspaceId)
        } else {
            flowOf(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val pastStudentsInClass: StateFlow<List<Student>> = combine(
        _currentAuthUser,
        _pastSelectedClass
    ) { user, schoolClass ->
        Pair(user, schoolClass)
    }.flatMapLatest { (user, schoolClass) ->
        if (isSessionReadyForWorkspace(user) && schoolClass != null) {
            repository.getStudentsByClass(schoolClass.id, user!!.workspaceId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val pastAttendanceRecords: StateFlow<List<AttendanceRecord>> = combine(
        _currentAuthUser,
        _pastSelectedClass,
        _pastSelectedDate
    ) { user, schoolClass, date ->
        Triple(user, schoolClass, date)
    }.flatMapLatest { (user, schoolClass, date) ->
        if (isSessionReadyForWorkspace(user) && schoolClass != null) {
            repository.getAttendanceForClassAndDate(schoolClass.id, date, user!!.workspaceId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pastStudentsWithAttendance: StateFlow<List<StudentWithAttendance>> = combine(
        pastStudentsInClass,
        pastAttendanceRecords,
        _pastStatusFilter,
        _pastSearchQuery
    ) { students, records, statusFilter, query ->
        val recordMap = records.associateBy { it.studentId }
        val list = students.map { student ->
            StudentWithAttendance(
                student = student,
                attendance = recordMap[student.id]
            )
        }
        list.filter { item ->
            val matchesStatus = when (statusFilter) {
                null -> true
                else -> item.attendance?.status == statusFilter
            }
            val matchesQuery = if (query.isBlank()) true else {
                item.student.name.contains(query, ignoreCase = true) ||
                item.student.rollNo.contains(query, ignoreCase = true) ||
                item.student.fatherName.contains(query, ignoreCase = true)
            }
            matchesStatus && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pastDailySummary: StateFlow<DailyClassSummary> = combine(
        pastStudentsInClass,
        pastAttendanceRecords
    ) { students, records ->
        val total = students.size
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

        DailyClassSummary(
            totalStudents = total,
            presentCount = present,
            absentCount = absent,
            leaveCount = leave,
            lateCount = late
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyClassSummary(0, 0, 0, 0, 0))

    @OptIn(ExperimentalCoroutinesApi::class)
    val studentsInSelectedClass: StateFlow<List<Student>> = combine(
        _currentAuthUser,
        _selectedClass
    ) { user, schoolClass ->
        Pair(user, schoolClass)
    }.flatMapLatest { (user, schoolClass) ->
        if (isSessionReadyForWorkspace(user) && schoolClass != null) {
            repository.getStudentsByClass(schoolClass.id, user!!.workspaceId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val classAttendanceList: StateFlow<List<AttendanceRecord>> = combine(
        _currentAuthUser,
        _selectedClass,
        _selectedDate
    ) { user, schoolClass, date ->
        Triple(user, schoolClass, date)
    }.flatMapLatest { (user, schoolClass, date) ->
        if (isSessionReadyForWorkspace(user) && schoolClass != null) {
            repository.getAttendanceForClassAndDate(schoolClass.id, date, user!!.workspaceId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Attendance Filter & Sort State (Request 2) ---
    private val _attendanceStatusFilter = MutableStateFlow<AttendanceStatus?>(null)
    val attendanceStatusFilter: StateFlow<AttendanceStatus?> = _attendanceStatusFilter.asStateFlow()

    private val _attendanceSortOption = MutableStateFlow(AttendanceSortOption.ROLL_ASC)
    val attendanceSortOption: StateFlow<AttendanceSortOption> = _attendanceSortOption.asStateFlow()

    // --- Student-wise Periodic Report States (Request 3) ---
    private val _studentWisePeriod = MutableStateFlow(ReportPeriod.WEEKLY)
    val studentWisePeriod: StateFlow<ReportPeriod> = _studentWisePeriod.asStateFlow()

    private val _studentWiseSearch = MutableStateFlow("")
    val studentWiseSearch: StateFlow<String> = _studentWiseSearch.asStateFlow()

    private val _studentWiseSort = MutableStateFlow(AttendanceSortOption.ROLL_ASC)
    val studentWiseSort: StateFlow<AttendanceSortOption> = _studentWiseSort.asStateFlow()

    // Combines students in class with current attendance records, query, status filter, and sort order
    val studentsWithAttendance: StateFlow<List<StudentWithAttendance>> = combine(
        studentsInSelectedClass,
        classAttendanceList,
        _searchQuery,
        _attendanceStatusFilter,
        _attendanceSortOption
    ) { students, attendanceRecords, query, statusFilter, sortOption ->
        val recordMap = attendanceRecords.associateBy { it.studentId }
        val mappedList = students.map { student ->
            StudentWithAttendance(
                student = student,
                attendance = recordMap[student.id]
            )
        }
        val queryFiltered = if (query.isBlank()) {
            mappedList
        } else {
            mappedList.filter {
                it.student.name.contains(query, ignoreCase = true) ||
                it.student.rollNo.contains(query, ignoreCase = true) ||
                it.student.fatherName.contains(query, ignoreCase = true)
            }
        }
        val statusFiltered = when (statusFilter) {
            null -> queryFiltered
            else -> queryFiltered.filter { it.attendance?.status == statusFilter }
        }

        when (sortOption) {
            AttendanceSortOption.ROLL_ASC -> statusFiltered.sortedWith(compareBy { it.student.rollNo.toLongOrNull() ?: Long.MAX_VALUE })
            AttendanceSortOption.ROLL_DESC -> statusFiltered.sortedWith(compareByDescending { it.student.rollNo.toLongOrNull() ?: Long.MIN_VALUE })
            AttendanceSortOption.NAME_ASC -> statusFiltered.sortedBy { it.student.name.lowercase(Locale.getDefault()) }
            AttendanceSortOption.NAME_DESC -> statusFiltered.sortedByDescending { it.student.name.lowercase(Locale.getDefault()) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Data holder for periodic query calculation
    private data class PeriodicFilterParams(
        val user: UserAccount?,
        val schoolClass: SchoolClass?,
        val period: ReportPeriod,
        val query: String,
        val sortOption: AttendanceSortOption
    )

    // Student-wise Weekly, Monthly, and Yearly Attendance Generator (Request 3)
    @OptIn(ExperimentalCoroutinesApi::class)
    val studentWiseAttendance: StateFlow<List<StudentPeriodicAttendance>> = combine(
        _currentAuthUser,
        _selectedClass,
        _studentWisePeriod,
        _studentWiseSearch,
        _studentWiseSort
    ) { user, schoolClass, period, query, sortOption ->
        PeriodicFilterParams(user, schoolClass, period, query, sortOption)
    }.flatMapLatest { params ->
        val user = params.user
        val schoolClass = params.schoolClass
        if (isSessionReadyForWorkspace(user) && schoolClass != null) {
            val ws = user!!.workspaceId
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val cal = Calendar.getInstance()
            val endDate = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -(params.period.daysCount - 1))
            val startDate = sdf.format(cal.time)

            combine(
                repository.getStudentsByClass(schoolClass.id, ws),
                repository.getAttendanceForClassBetweenDates(schoolClass.id, startDate, endDate, ws)
            ) { students, records ->
                val groupedByStudent = records.groupBy { it.studentId }
                val distinctDatesCount = records.map { it.date }.distinct().size

                val list = students.map { student ->
                    val studentRecords = groupedByStudent[student.id] ?: emptyList()
                    val present = studentRecords.count { it.status == AttendanceStatus.PRESENT }
                    val absent = studentRecords.count { it.status == AttendanceStatus.ABSENT }
                    val leave = studentRecords.count { it.status == AttendanceStatus.LEAVE }
                    val late = studentRecords.count { it.status == AttendanceStatus.LATE }
                    val totalRecorded = studentRecords.size
                    val totalDays = if (totalRecorded > 0) totalRecorded else distinctDatesCount.coerceAtLeast(1)
                    val rate = if (totalRecorded > 0) {
                        ((present + late).toFloat() / totalRecorded) * 100f
                    } else 0f

                    StudentPeriodicAttendance(
                        student = student,
                        totalDays = totalDays,
                        presentCount = present,
                        absentCount = absent,
                        leaveCount = leave,
                        lateCount = late,
                        attendanceRate = rate
                    )
                }

                val filtered = if (params.query.isBlank()) list else {
                    list.filter {
                        it.student.name.contains(params.query, ignoreCase = true) ||
                        it.student.rollNo.contains(params.query, ignoreCase = true) ||
                        it.student.fatherName.contains(params.query, ignoreCase = true)
                    }
                }

                when (params.sortOption) {
                    AttendanceSortOption.ROLL_ASC -> filtered.sortedWith(compareBy { it.student.rollNo.toLongOrNull() ?: Long.MAX_VALUE })
                    AttendanceSortOption.ROLL_DESC -> filtered.sortedWith(compareByDescending { it.student.rollNo.toLongOrNull() ?: Long.MIN_VALUE })
                    AttendanceSortOption.NAME_ASC -> filtered.sortedBy { it.student.name.lowercase(Locale.getDefault()) }
                    AttendanceSortOption.NAME_DESC -> filtered.sortedByDescending { it.student.name.lowercase(Locale.getDefault()) }
                }
            }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Summary calculation
    val dailySummary: StateFlow<DailyClassSummary> = combine(
        studentsInSelectedClass,
        classAttendanceList
    ) { students, records ->
        val total = students.size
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
                null -> {} // unmarked
            }
        }

        DailyClassSummary(
            totalStudents = total,
            presentCount = present,
            absentCount = absent,
            leaveCount = leave,
            lateCount = late
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyClassSummary(0, 0, 0, 0, 0))

    init {
        // Automatically select the first class once loaded or clear stale selection when workspace changes
        viewModelScope.launch {
            allClasses.collect { classes ->
                val current = _selectedClass.value
                if (current == null && classes.isNotEmpty()) {
                    _selectedClass.value = classes.first()
                } else if (current != null && classes.none { it.id == current.id }) {
                    _selectedClass.value = classes.firstOrNull()
                }
            }
        }
    }

    fun selectClass(schoolClass: SchoolClass) {
        _selectedClass.value = schoolClass
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setAttendanceStatusFilter(status: AttendanceStatus?) {
        _attendanceStatusFilter.value = status
    }

    fun setAttendanceSortOption(option: AttendanceSortOption) {
        _attendanceSortOption.value = option
    }

    fun toggleAttendanceSortDirection() {
        _attendanceSortOption.value = when (_attendanceSortOption.value) {
            AttendanceSortOption.ROLL_ASC -> AttendanceSortOption.ROLL_DESC
            AttendanceSortOption.ROLL_DESC -> AttendanceSortOption.ROLL_ASC
            AttendanceSortOption.NAME_ASC -> AttendanceSortOption.NAME_DESC
            AttendanceSortOption.NAME_DESC -> AttendanceSortOption.NAME_ASC
        }
    }

    fun setStudentWisePeriod(period: ReportPeriod) {
        _studentWisePeriod.value = period
    }

    fun setStudentWiseSearch(query: String) {
        _studentWiseSearch.value = query
    }

    fun setStudentWiseSort(option: AttendanceSortOption) {
        _studentWiseSort.value = option
    }

    fun getShareableStudentWiseReport(summary: StudentPeriodicAttendance, period: ReportPeriod): String {
        val currentSchool = _schoolProfile.value
        val className = _selectedClass.value?.name ?: "Class"
        val statusText = if (summary.attendanceRate >= 85) "🌟 Excellent" else if (summary.attendanceRate >= 75) "👍 Satisfactory" else "⚠️ Needs Improvement (Low Attendance)"
        val sb = StringBuilder()
        sb.append("🏫 ${currentSchool.schoolName}\n")
        sb.append("📊 Student Attendance Report (${period.title} - ${period.subtitle})\n")
        sb.append("🎓 Class: $className\n")
        sb.append("👤 Student: ${summary.student.name}\n")
        sb.append("🔢 Roll No: ${summary.student.rollNo}\n")
        sb.append("👨‍👦 Father: ${summary.student.fatherName}\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("📅 Total Working Days: ${summary.totalDays}\n")
        sb.append("✅ Present: ${summary.presentCount}\n")
        sb.append("❌ Absent: ${summary.absentCount}\n")
        sb.append("⏳ On Leave: ${summary.leaveCount}\n")
        sb.append("⚠️ Late: ${summary.lateCount}\n")
        sb.append("📈 Attendance Rate: ${String.format(Locale.getDefault(), "%.1f", summary.attendanceRate)}%\n")
        val schoolTitle = if (currentSchool.schoolName.isNotBlank()) currentSchool.schoolName else "Students Attendence & Parental Reporting System"
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("Status: $statusText\n")
        sb.append("Official Record • $schoolTitle")
        return sb.toString()
    }

    fun getShareableClassPeriodicReport(period: ReportPeriod): String {
        val currentSchool = _schoolProfile.value
        val className = _selectedClass.value?.name ?: "All Classes"
        val list = studentWiseAttendance.value
        val schoolTitle = if (currentSchool.schoolName.isNotBlank()) currentSchool.schoolName else "Students Attendence & Parental Reporting System"
        val sb = StringBuilder()
        sb.append("🏫 $schoolTitle\n")
        sb.append("📊 Class Attendance Summary (${period.title} - ${period.subtitle})\n")
        sb.append("🎓 Class: $className\n")
        sb.append("👥 Total Students: ${list.size}\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n\n")

        list.forEach { item ->
            val statusIcon = if (item.attendanceRate >= 85) "✅" else if (item.attendanceRate >= 75) "🟡" else "🔴"
            sb.append("$statusIcon Roll #${item.student.rollNo} ${item.student.name}: ${String.format(Locale.getDefault(), "%.1f", item.attendanceRate)}% (P:${item.presentCount}, A:${item.absentCount}, L:${item.leaveCount}, T:${item.lateCount})\n")
        }

        sb.append("\n━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("Official Record • $schoolTitle")
        return sb.toString()
    }

    fun setTemplateType(type: String) {
        _selectedTemplateType.value = type
        when (type) {
            "ENGLISH" -> _customTemplateText.value = NotificationHelper.TEMPLATE_ENGLISH
            "ROMAN_URDU" -> _customTemplateText.value = NotificationHelper.TEMPLATE_ROMAN_URDU
            "URDU" -> _customTemplateText.value = NotificationHelper.TEMPLATE_URDU
        }
    }

    fun updateCustomTemplate(text: String) {
        _customTemplateText.value = text
    }

    fun changeDateByDays(days: Int) {
        try {
            val cal = Calendar.getInstance()
            cal.time = dateFormat.parse(_selectedDate.value) ?: Date()
            cal.add(Calendar.DAY_OF_YEAR, days)
            _selectedDate.value = dateFormat.format(cal.time)
        } catch (e: Exception) {
            // fallback
        }
    }

    fun resetToToday() {
        _selectedDate.value = todayDateString
    }

    fun getFormattedSelectedDate(): String {
        return try {
            val date = dateFormat.parse(_selectedDate.value) ?: Date()
            displayDateFormat.format(date)
        } catch (e: Exception) {
            _selectedDate.value
        }
    }

    fun markAttendance(student: Student, status: AttendanceStatus) {
        val currentClass = _selectedClass.value ?: return
        val date = _selectedDate.value
        val user = _currentAuthUser.value
        viewModelScope.launch {
            try {
                if (user != null && user.workspaceId.isNotBlank() &&
                    authRepository.isAttendanceLocked(currentClass.id, date, user.workspaceId)
                ) {
                    _errorMessages.tryEmit("Attendance is locked for exam on $date by Controller/Principal.")
                    return@launch
                }
                val record = AttendanceRecord(
                    studentId = student.id,
                    classId = currentClass.id,
                    date = date,
                    status = status
                )
                repository.saveAttendanceRecord(record)
                repository.syncDailyAttendanceLog(currentClass.id, currentClass.name, date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to save attendance.")
            }
        }
    }

    fun markAllPresent() {
        val currentClass = _selectedClass.value ?: return
        val date = _selectedDate.value
        val students = studentsInSelectedClass.value
        if (students.isEmpty()) return
        val user = _currentAuthUser.value

        viewModelScope.launch {
            try {
                if (user != null && user.workspaceId.isNotBlank() &&
                    authRepository.isAttendanceLocked(currentClass.id, date, user.workspaceId)
                ) {
                    _errorMessages.tryEmit("Attendance is locked for exam on $date by Controller/Principal.")
                    return@launch
                }
                val records = students.map { student ->
                    AttendanceRecord(
                        studentId = student.id,
                        classId = currentClass.id,
                        date = date,
                        status = AttendanceStatus.PRESENT
                    )
                }
                repository.saveAttendanceRecords(records)
                repository.syncDailyAttendanceLog(currentClass.id, currentClass.name, date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to mark all present.")
            }
        }
    }

    fun clearAttendanceForSelectedDay() {
        val currentClass = _selectedClass.value ?: return
        val date = _selectedDate.value
        viewModelScope.launch {
            try {
                repository.clearAttendance(currentClass.id, date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to clear attendance.")
            }
        }
    }

    fun markParentNotified(studentId: Long) {
        viewModelScope.launch {
            try {
                repository.markParentNotified(studentId, _selectedDate.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to update notification status.")
            }
        }
    }

    // Student CRUD
    fun addStudent(rollNo: String, name: String, fatherName: String, classId: Long, phone: String) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before adding students.")
            return
        }
        viewModelScope.launch {
            try {
                val activeUser = user!!
                val workspaceId = activeUser.workspaceId
                val username = activeUser.username
                val student = Student(
                    rollNo = rollNo.trim(),
                    name = name.trim(),
                    fatherName = fatherName.trim(),
                    classId = classId,
                    parentPhone = phone.trim(),
                    workspaceId = workspaceId,
                    createdByUsername = username
                )
                repository.addStudent(student)
                authRepository.recordAudit(
                    action = "ADD_STUDENT",
                    performedBy = username.ifBlank { "Teacher" },
                    userRole = activeUser.role.name,
                    workspaceId = workspaceId,
                    target = "${student.name} (Roll ${student.rollNo})",
                    details = "Added student to class ID $classId"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to add student.")
            }
        }
    }

    fun updateStudent(student: Student) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before updating students.")
            return
        }
        viewModelScope.launch {
            try {
                val activeUser = user!!
                val scopedStudent = if (student.workspaceId.isBlank() || student.workspaceId == "default_school") {
                    student.copy(workspaceId = activeUser.workspaceId)
                } else student
                repository.updateStudent(scopedStudent)
                authRepository.recordAudit(
                    action = "EDIT_STUDENT",
                    performedBy = activeUser.username.ifBlank { "Teacher" },
                    userRole = activeUser.role.name,
                    workspaceId = scopedStudent.workspaceId,
                    target = "${scopedStudent.name} (Roll ${scopedStudent.rollNo})",
                    details = "Updated student details"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to update student.")
            }
        }
    }

    fun deleteStudent(student: Student) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before deleting students.")
            return
        }
        viewModelScope.launch {
            try {
                val activeUser = user!!
                val scopedStudent = if (student.workspaceId.isBlank() || student.workspaceId == "default_school") {
                    student.copy(workspaceId = activeUser.workspaceId)
                } else student
                repository.deleteStudent(scopedStudent)
                authRepository.recordAudit(
                    action = "DELETE_STUDENT",
                    performedBy = activeUser.username.ifBlank { "Teacher" },
                    userRole = activeUser.role.name,
                    workspaceId = scopedStudent.workspaceId,
                    target = "${scopedStudent.name} (Roll ${scopedStudent.rollNo})",
                    details = "Deleted student record"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to delete student.")
            }
        }
    }

    fun importStudentsFromExcel(students: List<Student>, className: String) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before importing students.")
            return
        }
        viewModelScope.launch {
            try {
                val activeUser = user!!
                val workspaceId = activeUser.workspaceId
                val username = activeUser.username.ifBlank { "Teacher" }
                val scopedStudents = students.map { s ->
                    s.copy(
                        workspaceId = workspaceId,
                        createdByUsername = s.createdByUsername.ifBlank { username }
                    )
                }
                repository.addStudents(scopedStudents)
                authRepository.recordAudit(
                    action = "IMPORT_EXCEL",
                    performedBy = username,
                    userRole = activeUser.role.name,
                    workspaceId = workspaceId,
                    target = className,
                    details = "Imported ${scopedStudents.size} students into $className"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to import students.")
            }
        }
    }

    // Class CRUD
    fun addClass(name: String, grade: String, section: String) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before creating classes.")
            return
        }
        viewModelScope.launch {
            try {
                val activeUser = user!!
                val workspaceId = activeUser.workspaceId
                val username = activeUser.username
                val newId = repository.addClass(
                    SchoolClass(
                        name = name.trim(),
                        grade = grade.trim(),
                        section = section.trim(),
                        workspaceId = workspaceId,
                        createdByUsername = username
                    )
                )
                val addedClass = SchoolClass(
                    id = newId,
                    name = name.trim(),
                    grade = grade.trim(),
                    section = section.trim(),
                    workspaceId = workspaceId,
                    createdByUsername = username
                )
                _selectedClass.value = addedClass
                authRepository.recordAudit(
                    action = "CREATE_CLASS",
                    performedBy = username.ifBlank { "Teacher" },
                    userRole = activeUser.role.name,
                    workspaceId = workspaceId,
                    target = name.trim(),
                    details = "Created class $name ($grade - $section)"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to create class.")
            }
        }
    }

    fun deleteClass(schoolClass: SchoolClass) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before deleting classes.")
            return
        }
        viewModelScope.launch {
            try {
                val activeUser = user!!
                val scopedClass = if (schoolClass.workspaceId.isBlank() || schoolClass.workspaceId == "default_school") {
                    schoolClass.copy(workspaceId = activeUser.workspaceId)
                } else schoolClass
                repository.deleteClass(scopedClass)
                authRepository.recordAudit(
                    action = "DELETE_CLASS",
                    performedBy = activeUser.username.ifBlank { "Teacher" },
                    userRole = activeUser.role.name,
                    workspaceId = scopedClass.workspaceId,
                    target = scopedClass.name,
                    details = "Deleted class ${scopedClass.name}"
                )
                if (_selectedClass.value?.id == scopedClass.id) {
                    _selectedClass.value = allClasses.value.firstOrNull { it.id != scopedClass.id }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to delete class.")
            }
        }
    }

    // Independent Teacher: Join & Leave School
    fun joinSchool(schoolCode: String, onResult: (Boolean) -> Unit) {
        val user = _currentAuthUser.value ?: return onResult(false)
        viewModelScope.launch {
            try {
                val success = authRepository.joinSchool(user.username, schoolCode)
                if (success) {
                    // Teacher status becomes PENDING in Firestore; sign out so no listeners query unapproved school workspace
                    setCurrentAuthUser(null)
                    onResult(true)
                } else {
                    onResult(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to join school.")
                onResult(false)
            }
        }
    }

    fun leaveSchool(onResult: (Boolean) -> Unit) {
        val user = _currentAuthUser.value ?: return onResult(false)
        viewModelScope.launch {
            try {
                val success = authRepository.leaveSchool(user.username)
                if (success) {
                    val newWs = "ws_${FirebaseAuth.getInstance().currentUser?.uid ?: user.username}"
                    _selectedClass.value = null
                    _pastSelectedClass.value = null
                    _currentAuthUser.value = user.copy(
                        isIndependent = true,
                        schoolCode = "",
                        workspaceId = newWs,
                        status = AccountStatus.ACTIVE
                    )
                    loadSchoolProfileForWorkspace(newWs)
                }
                onResult(success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to leave school.")
                onResult(false)
            }
        }
    }

    // Message Building
    fun getMessageForStudent(student: Student, status: AttendanceStatus): String {
        val currentSchool = _schoolProfile.value
        val className = _selectedClass.value?.name ?: "School"
        return NotificationHelper.buildMessage(
            template = _customTemplateText.value,
            studentName = student.name,
            rollNo = student.rollNo,
            className = className,
            status = status,
            date = _selectedDate.value,
            schoolName = currentSchool.schoolName
        )
    }

    fun getBulkAbsenteeReport(): String {
        val currentSchool = _schoolProfile.value
        val currentClass = _selectedClass.value?.name ?: "All Classes"
        val date = getFormattedSelectedDate()
        val list = studentsWithAttendance.value
        val absentees = list.filter { it.attendance?.status == AttendanceStatus.ABSENT }
        val leaves = list.filter { it.attendance?.status == AttendanceStatus.LEAVE }
        val summary = dailySummary.value

        val sb = StringBuilder()
        sb.append("🏫 ${currentSchool.schoolName}\n")
        sb.append("📋 Daily Attendance & Absentee Report\n")
        sb.append("📅 Date: $date\n")
        sb.append("🎓 Class: $currentClass\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("👥 Total Students: ${summary.totalStudents}\n")
        sb.append("✅ Present: ${summary.presentCount}\n")
        sb.append("❌ Absent: ${summary.absentCount}\n")
        sb.append("⏳ On Leave: ${summary.leaveCount}\n")
        sb.append("⚠️ Late: ${summary.lateCount}\n")
        sb.append("📊 Attendance Rate: ${String.format(Locale.getDefault(), "%.1f", summary.attendanceRate)}%\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n\n")

        if (absentees.isEmpty() && leaves.isEmpty()) {
            sb.append("🌟 100% Attendance recorded today! No absentees.\n")
        } else {
            if (absentees.isNotEmpty()) {
                sb.append("🚨 ABSENT STUDENTS (${absentees.size}):\n")
                absentees.forEachIndexed { index, item ->
                    sb.append("${index + 1}. Roll #${item.student.rollNo}: ${item.student.name} s/o ${item.student.fatherName} (Ph: ${item.student.parentPhone})\n")
                }
                sb.append("\n")
            }
            if (leaves.isNotEmpty()) {
                sb.append("📝 STUDENTS ON LEAVE (${leaves.size}):\n")
                leaves.forEachIndexed { index, item ->
                    sb.append("${index + 1}. Roll #${item.student.rollNo}: ${item.student.name} (Ph: ${item.student.parentPhone})\n")
                }
                sb.append("\n")
            }
        }
        sb.append("Official Record • ${currentSchool.schoolName}")
        return sb.toString()
    }

    // Bulk Import from Excel / CSV
    fun bulkImportClassWithStudents(
        className: String,
        grade: String,
        section: String,
        students: List<ParsedStudentItem>,
        onComplete: (importedCount: Int) -> Unit
    ) {
        val user = _currentAuthUser.value
        if (!isSessionReadyForWorkspace(user)) {
            _errorMessages.tryEmit("Please sign in with an active workspace before importing.")
            onComplete(0)
            return
        }
        viewModelScope.launch {
            try {
                val validItems = students.filter { it.isValid }
                if (validItems.isEmpty()) {
                    onComplete(0)
                    return@launch
                }

                val activeUser = user!!
                val workspaceId = activeUser.workspaceId
                val username = activeUser.username

                val existingClasses = allClasses.value
                val existing = existingClasses.find { it.name.equals(className.trim(), ignoreCase = true) }
                val targetClassId = existing?.id ?: repository.addClass(
                    SchoolClass(
                        name = className.trim(),
                        grade = grade.trim().ifBlank { className.trim() },
                        section = section.trim().ifBlank { "General" },
                        workspaceId = workspaceId,
                        createdByUsername = username
                    )
                )

                val studentEntities = validItems.map { item ->
                    Student(
                        rollNo = item.rollNo.trim(),
                        name = item.name.trim(),
                        fatherName = item.fatherName.trim(),
                        classId = targetClassId,
                        parentPhone = item.phone.trim(),
                        workspaceId = workspaceId,
                        createdByUsername = username
                    )
                }
                repository.addStudents(studentEntities)

                val targetClass = existing ?: SchoolClass(
                    id = targetClassId,
                    name = className.trim(),
                    grade = grade.trim().ifBlank { className.trim() },
                    section = section.trim().ifBlank { "General" },
                    workspaceId = workspaceId,
                    createdByUsername = username
                )
                _selectedClass.value = targetClass

                onComplete(studentEntities.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to bulk import class and students.")
                onComplete(0)
            }
        }
    }

    // --- Past Attendance Log Operations ---
    fun selectPastClass(schoolClass: SchoolClass?) {
        _pastSelectedClass.value = schoolClass
    }

    fun selectPastDate(date: String) {
        _pastSelectedDate.value = date
    }

    fun setPastStatusFilter(status: AttendanceStatus?) {
        _pastStatusFilter.value = status
    }

    fun setPastSearchQuery(query: String) {
        _pastSearchQuery.value = query
    }

    fun getFormattedPastDate(): String {
        return try {
            val date = dateFormat.parse(_pastSelectedDate.value) ?: Date()
            displayDateFormat.format(date)
        } catch (e: Exception) {
            _pastSelectedDate.value
        }
    }

    fun saveDailyLogManually(
        notes: String = "",
        onComplete: ((DailyAttendanceLog) -> Unit)? = null
    ) {
        val currentClass = _selectedClass.value ?: return
        val date = _selectedDate.value
        viewModelScope.launch {
            try {
                val log = repository.syncDailyAttendanceLog(currentClass.id, currentClass.name, date)
                if (notes.isNotBlank()) {
                    val updated = log.copy(remarks = notes.trim())
                    repository.saveDailyAttendanceLog(updated)
                    onComplete?.invoke(updated)
                } else {
                    onComplete?.invoke(log)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to save daily attendance log.")
            }
        }
    }

    fun syncPastDailyLogManually(
        notes: String = "",
        onComplete: ((DailyAttendanceLog) -> Unit)? = null
    ) {
        val currentClass = _pastSelectedClass.value ?: return
        val date = _pastSelectedDate.value
        viewModelScope.launch {
            try {
                val log = repository.syncDailyAttendanceLog(currentClass.id, currentClass.name, date)
                if (notes.isNotBlank()) {
                    val updated = log.copy(remarks = notes.trim())
                    repository.saveDailyAttendanceLog(updated)
                    onComplete?.invoke(updated)
                } else {
                    onComplete?.invoke(log)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to sync past daily attendance log.")
            }
        }
    }

    fun deletePastAttendanceForClassAndDate(classId: Long, date: String) {
        viewModelScope.launch {
            try {
                repository.clearAttendance(classId, date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitError(e, "Failed to delete past attendance.")
            }
        }
    }

    fun getShareablePastReport(): String {
        val currentClass = _pastSelectedClass.value?.name ?: "All Classes"
        val date = getFormattedPastDate()
        val list = pastStudentsWithAttendance.value
        val absentees = list.filter { it.attendance?.status == AttendanceStatus.ABSENT }
        val leaves = list.filter { it.attendance?.status == AttendanceStatus.LEAVE }
        val summary = pastDailySummary.value

        val sb = StringBuilder()
        sb.append("🏫 ${NotificationHelper.SCHOOL_NAME}\n")
        sb.append("📜 Past Attendance Register & Daily Log\n")
        sb.append("📅 Date: $date\n")
        sb.append("🎓 Class: $currentClass\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("👥 Total Students: ${summary.totalStudents}\n")
        sb.append("✅ Present: ${summary.presentCount}\n")
        sb.append("❌ Absent: ${summary.absentCount}\n")
        sb.append("⏳ On Leave: ${summary.leaveCount}\n")
        sb.append("⚠️ Late: ${summary.lateCount}\n")
        sb.append("📊 Attendance Rate: ${String.format(Locale.getDefault(), "%.1f", summary.attendanceRate)}%\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n\n")

        if (absentees.isEmpty() && leaves.isEmpty()) {
            sb.append("🌟 100% Attendance recorded for this date!\n")
        } else {
            if (absentees.isNotEmpty()) {
                sb.append("🚨 ABSENT STUDENTS (${absentees.size}):\n")
                absentees.forEachIndexed { index, item ->
                    sb.append("${index + 1}. Roll #${item.student.rollNo}: ${item.student.name} s/o ${item.student.fatherName} (Ph: ${item.student.parentPhone})\n")
                }
                sb.append("\n")
            }
            if (leaves.isNotEmpty()) {
                sb.append("📝 STUDENTS ON LEAVE (${leaves.size}):\n")
                leaves.forEachIndexed { index, item ->
                    sb.append("${index + 1}. Roll #${item.student.rollNo}: ${item.student.name} (Ph: ${item.student.parentPhone})\n")
                }
                sb.append("\n")
            }
        }
        sb.append("Saved in Local Room Database • ${_schoolProfile.value.schoolName.ifBlank { "Student Attendance & Reporting System" }}")
        return sb.toString()
    }
}
