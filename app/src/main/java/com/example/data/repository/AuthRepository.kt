package com.example.data.repository

import com.example.data.firebase.FirestoreErrorHandler
import com.example.data.firebase.OperationType
import com.example.data.local.AuthDao
import com.example.data.local.SchoolDao
import com.example.data.model.AccountStatus
import com.example.data.model.AuditLogEntry
import com.example.data.model.ExamLockRecord
import com.example.data.model.MatchedParentStudent
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

sealed class AuthResult {
    data class Success(val user: UserAccount) : AuthResult()
    data class Error(val message: String, val isLockedOut: Boolean = false, val lockMinutesLeft: Int = 0) : AuthResult()
    data class PendingApproval(val message: String) : AuthResult()
    data class NeedsRoleSetup(val firebaseUser: FirebaseUser, val email: String, val displayName: String) : AuthResult()
}

class AuthRepository(
    private val authDao: AuthDao,
    private val schoolDao: SchoolDao,
    private val firestore: FirebaseFirestore? = null,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val onError: ((String) -> Unit)? = null
) {
    private fun getDb(): FirebaseFirestore {
        return firestore ?: com.example.data.firebase.FirebaseProvider.getFirestore()
    }

    // --- Audit Logging ---
    suspend fun recordAudit(
        action: String,
        performedBy: String,
        userRole: String,
        workspaceId: String,
        target: String,
        details: String
    ) {
        val ws = workspaceId.trim()
        if (auth.currentUser == null || ws.isBlank() || ws == "default_school") {
            return
        }
        val ms = System.currentTimeMillis()
        val rnd = java.util.concurrent.ThreadLocalRandom.current().nextInt(100, 999)
        val id = (ms * 1000L) + rnd
        val entry = AuditLogEntry(
            id = id,
            action = action,
            performedBy = performedBy,
            userRole = userRole,
            workspaceId = ws,
            target = target,
            details = details,
            timestamp = ms
        )
        val path = "workspaces/$ws/auditLogs/$id"
        try {
            val map = mapOf(
                "id" to entry.id,
                "action" to entry.action,
                "performedBy" to entry.performedBy,
                "userRole" to entry.userRole,
                "workspaceId" to ws,
                "target" to entry.target,
                "details" to entry.details,
                "timestamp" to entry.timestamp
            )
            getDb().collection("workspaces").document(ws)
                .collection("auditLogs").document(id.toString())
                .set(map)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
        }
        try {
            authDao.insertAuditLog(entry)
        } catch (_: Exception) { }
    }

    fun getAuditLogsByWorkspace(workspaceId: String): Flow<List<AuditLogEntry>> = callbackFlow {
        val ws = workspaceId.trim()
        if (auth.currentUser == null || ws.isBlank() || ws == "default_school") {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val path = "workspaces/$ws/auditLogs"
        val registration = getDb().collection("workspaces").document(ws)
            .collection("auditLogs")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path)
                    onError?.invoke(FirestoreErrorHandler.toUserFriendlyMessage(error, "Unable to load audit logs."))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val logs = snapshot.documents.map { doc ->
                        AuditLogEntry(
                            id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: 0L,
                            action = doc.getString("action") ?: "",
                            performedBy = doc.getString("performedBy") ?: "",
                            userRole = doc.getString("userRole") ?: "",
                            workspaceId = doc.getString("workspaceId") ?: ws,
                            target = doc.getString("target") ?: "",
                            details = doc.getString("details") ?: "",
                            timestamp = doc.getLong("timestamp") ?: 0L
                        )
                    }.sortedByDescending { it.timestamp }
                    trySend(logs).isSuccess
                }
            }
        awaitClose { registration.remove() }
    }

    fun getAllAuditLogs(): Flow<List<AuditLogEntry>> = getAuditLogsByWorkspace("")

    // --- Room Lookup Helper ---
    suspend fun findUserByInput(input: String): UserAccount? {
        val clean = input.trim().lowercase()
        return authDao.getUserByUsername(clean)
    }

    // --- 1. Username + password login ---
    suspend fun loginWithPassword(
        usernameInput: String,
        passwordInput: String,
        role: UserRole = UserRole.TEACHER,
        schoolCodeInput: String = ""
    ): AuthResult {
        val rawInput = usernameInput.trim()
        val password = passwordInput.trim()

        if (rawInput.isEmpty() || password.isEmpty()) {
            return AuthResult.Error("Please enter username/email and password.")
        }

        val db = getDb()
        val targetEmail: String
        val cleanUsername: String

        if (rawInput.contains("@")) {
            targetEmail = rawInput.lowercase()
            cleanUsername = targetEmail.substringBefore("@")
        } else {
            cleanUsername = rawInput.lowercase()
            try {
                val usernameDoc = db.collection("usernames").document(cleanUsername).get().await()
                if (!usernameDoc.exists()) {
                    return AuthResult.Error("No account found with username '$cleanUsername'.")
                }
                targetEmail = usernameDoc.getString("email") ?: "$cleanUsername@attendance-app.local"
            } catch (e: Exception) {
                return AuthResult.Error("Failed to lookup username: ${e.localizedMessage ?: e.message}")
            }
        }

        val authResult = try {
            auth.signInWithEmailAndPassword(targetEmail, password).await()
        } catch (e: Exception) {
            return AuthResult.Error(e.localizedMessage ?: e.message ?: "Invalid email or password.")
        }

        val firebaseUser = authResult.user ?: return AuthResult.Error("Sign in failed: user is null.")
        val uid = firebaseUser.uid

        val userDoc = try {
            db.collection("users").document(uid).get().await()
        } catch (e: Exception) {
            return AuthResult.Error("Failed to load user profile: ${e.localizedMessage ?: e.message}")
        }

        if (!userDoc.exists()) {
            return AuthResult.Error("User record not found in database for ID: $uid")
        }

        val statusStr = userDoc.getString("status") ?: AccountStatus.ACTIVE.name
        if (statusStr.equals(AccountStatus.PENDING.name, ignoreCase = true)) {
            auth.signOut()
            return AuthResult.PendingApproval("waiting for principal approval")
        }
        if (statusStr.equals(AccountStatus.DISABLED.name, ignoreCase = true)) {
            auth.signOut()
            return AuthResult.Error("account disabled")
        }

        val storedRole = UserRole.fromString(userDoc.getString("role") ?: role.name)
        val fullName = userDoc.getString("name") ?: targetEmail.substringBefore("@")
        val username = userDoc.getString("username") ?: cleanUsername
        val schoolCode = userDoc.getString("schoolCode") ?: ""
        val workspaceId = userDoc.getString("workspaceId") ?: "ws_$uid"
        val isIndependent = userDoc.getBoolean("isIndependent") ?: (workspaceId == "ws_$uid")
        val phoneNumber = userDoc.getString("phoneNumber") ?: ""

        val userAccount = UserAccount(
            username = username,
            fullName = fullName,
            passwordHash = "",
            salt = "",
            role = storedRole,
            schoolCode = schoolCode,
            workspaceId = workspaceId,
            isIndependent = isIndependent,
            status = AccountStatus.ACTIVE,
            phoneNumber = phoneNumber,
            biometricEnabled = true
        )
        authDao.insertUser(userAccount)

        recordAudit(
            action = "LOGIN_SUCCESS",
            performedBy = username,
            userRole = storedRole.name,
            workspaceId = workspaceId,
            target = username,
            details = "User signed in successfully"
        )

        return AuthResult.Success(userAccount)
    }

    // --- 2. Username + password registration ---
    suspend fun registerUser(
        fullName: String,
        username: String,
        passwordInput: String,
        role: UserRole,
        isIndependentTeacher: Boolean = false,
        schoolCodeInput: String = "",
        phoneNumber: String = ""
    ): AuthResult {
        val cleanFullName = fullName.trim()
        val cleanUsername = username.trim().lowercase()
        val cleanPassword = passwordInput.trim()
        val cleanSchoolCode = schoolCodeInput.trim().uppercase()
        val cleanPhone = phoneNumber.trim()

        if (cleanFullName.isEmpty()) {
            return AuthResult.Error("Full Name is required.")
        }
        if (cleanUsername.length < 3) {
            return AuthResult.Error("Username must be at least 3 characters.")
        }
        if (cleanPassword.length < 6) {
            return AuthResult.Error("Password must be at least 6 characters long.")
        }

        val db = getDb()

        // Verify username uniqueness
        try {
            val usernameDoc = db.collection("usernames").document(cleanUsername).get().await()
            if (usernameDoc.exists()) {
                return AuthResult.Error("Username '$cleanUsername' is already taken. Please choose another username.")
            }
        } catch (e: Exception) {
            return AuthResult.Error("Error checking username availability: ${e.localizedMessage ?: e.message}")
        }

        // Verify school code rules prior to account creation
        if (role == UserRole.PRINCIPAL && cleanSchoolCode.isNotBlank()) {
            try {
                val codeDoc = db.collection("schoolCodes").document(cleanSchoolCode).get().await()
                if (codeDoc.exists()) {
                    return AuthResult.Error("School code '$cleanSchoolCode' is already registered by another Principal.")
                }
            } catch (e: Exception) {
                return AuthResult.Error("Error verifying school code: ${e.localizedMessage ?: e.message}")
            }
        } else if ((role == UserRole.TEACHER || role == UserRole.CONTROLLER) && !isIndependentTeacher && cleanSchoolCode.isNotBlank()) {
            try {
                val codeDoc = db.collection("schoolCodes").document(cleanSchoolCode).get().await()
                if (!codeDoc.exists()) {
                    return AuthResult.Error("School code '$cleanSchoolCode' does not exist. Please check with your Principal.")
                }
            } catch (e: Exception) {
                return AuthResult.Error("Error verifying school code: ${e.localizedMessage ?: e.message}")
            }
        }

        val authEmail = "$cleanUsername@attendance-app.local"

        val authResult = try {
            auth.createUserWithEmailAndPassword(authEmail, cleanPassword).await()
        } catch (e: Exception) {
            return AuthResult.Error(e.localizedMessage ?: e.message ?: "Failed to create Firebase Auth user.")
        }

        val authUser = authResult.user ?: return AuthResult.Error("User creation failed: Firebase user is null.")
        val uid = authUser.uid

        // Determine workspaceId & status according to specifications
        val (workspaceId, status) = when {
            role == UserRole.PRINCIPAL && cleanSchoolCode.isNotBlank() -> {
                Pair("school_$cleanSchoolCode", AccountStatus.ACTIVE)
            }
            (role == UserRole.TEACHER || role == UserRole.CONTROLLER) && !isIndependentTeacher && cleanSchoolCode.isNotBlank() -> {
                Pair("school_$cleanSchoolCode", AccountStatus.PENDING)
            }
            else -> {
                Pair("ws_$uid", AccountStatus.ACTIVE)
            }
        }

        val isIndependent = (workspaceId == "ws_$uid")

        // ONE Firestore WriteBatch for atomic transaction
        val batch = db.batch()

        val userDocRef = db.collection("users").document(uid)
        val userData = hashMapOf<String, Any>(
            "name" to cleanFullName,
            "username" to cleanUsername,
            "email" to authEmail,
            "role" to role.name,
            "phoneNumber" to cleanPhone,
            "schoolCode" to (if (isIndependent) "" else cleanSchoolCode),
            "workspaceId" to workspaceId,
            "isIndependent" to isIndependent,
            "status" to status.name,
            "provider" to "password",
            "createdAt" to FieldValue.serverTimestamp()
        )
        batch.set(userDocRef, userData)

        val usernameDocRef = db.collection("usernames").document(cleanUsername)
        val usernameData = hashMapOf<String, Any>(
            "uid" to uid,
            "email" to authEmail
        )
        batch.set(usernameDocRef, usernameData)

        if (role == UserRole.PRINCIPAL && cleanSchoolCode.isNotBlank()) {
            val schoolCodeDocRef = db.collection("schoolCodes").document(cleanSchoolCode)
            val schoolCodeData = hashMapOf<String, Any>(
                "ownerUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(schoolCodeDocRef, schoolCodeData)
        }

        try {
            batch.commit().await()
        } catch (batchException: Exception) {
            try {
                authUser.delete().await()
            } catch (deleteEx: Exception) {
                android.util.Log.e("AuthRepository", "Failed to rollback Auth user: ${deleteEx.message}", deleteEx)
            }
            return AuthResult.Error("Firestore write failed: ${batchException.localizedMessage ?: batchException.message}")
        }

        val userAccount = UserAccount(
            username = cleanUsername,
            fullName = cleanFullName,
            passwordHash = "",
            salt = "",
            role = role,
            schoolCode = if (isIndependent) "" else cleanSchoolCode,
            workspaceId = workspaceId,
            isIndependent = isIndependent,
            status = status,
            phoneNumber = cleanPhone,
            biometricEnabled = true
        )
        authDao.insertUser(userAccount)

        if (status == AccountStatus.ACTIVE) {
            recordAudit(
                action = "USER_REGISTER",
                performedBy = cleanUsername,
                userRole = role.name,
                workspaceId = workspaceId,
                target = cleanUsername,
                details = "User registered with username $cleanUsername"
            )
        }

        return if (status == AccountStatus.PENDING) {
            auth.signOut()
            AuthResult.PendingApproval("waiting for principal approval")
        } else {
            AuthResult.Success(userAccount)
        }
    }

    // --- 3. Google Sign-In with Credential Manager ---
    suspend fun signInWithGoogleCredential(credential: AuthCredential): AuthResult {
        val authResult = try {
            auth.signInWithCredential(credential).await()
        } catch (e: Exception) {
            return AuthResult.Error(e.localizedMessage ?: e.message ?: "Google sign-in failed.")
        }

        val user = authResult.user ?: return AuthResult.Error("Google sign-in user is null.")
        val uid = user.uid
        val db = getDb()

        val doc = try {
            db.collection("users").document(uid).get().await()
        } catch (e: Exception) {
            return AuthResult.Error("Failed to fetch Google user profile: ${e.localizedMessage ?: e.message}")
        }

        if (doc.exists()) {
            val statusStr = doc.getString("status") ?: AccountStatus.ACTIVE.name
            if (statusStr.equals(AccountStatus.PENDING.name, ignoreCase = true)) {
                auth.signOut()
                return AuthResult.PendingApproval("waiting for principal approval")
            }
            if (statusStr.equals(AccountStatus.DISABLED.name, ignoreCase = true)) {
                auth.signOut()
                return AuthResult.Error("account disabled")
            }

            val storedRole = UserRole.fromString(doc.getString("role") ?: UserRole.TEACHER.name)
            val fullName = doc.getString("name") ?: user.displayName ?: "Google User"
            val email = doc.getString("email") ?: user.email ?: ""
            val username = doc.getString("username") ?: email.substringBefore("@").replace(".", "_")
            val schoolCode = doc.getString("schoolCode") ?: ""
            val workspaceId = doc.getString("workspaceId") ?: "ws_$uid"
            val isIndependent = doc.getBoolean("isIndependent") ?: (workspaceId == "ws_$uid")
            val phoneNumber = doc.getString("phoneNumber") ?: ""

            val userAccount = UserAccount(
                username = username,
                fullName = fullName,
                passwordHash = "",
                salt = "",
                role = storedRole,
                schoolCode = schoolCode,
                workspaceId = workspaceId,
                isIndependent = isIndependent,
                status = AccountStatus.ACTIVE,
                phoneNumber = phoneNumber,
                biometricEnabled = true
            )
            authDao.insertUser(userAccount)
            return AuthResult.Success(userAccount)
        } else {
            // New Google user needs role & profile setup
            return AuthResult.NeedsRoleSetup(
                firebaseUser = user,
                email = user.email ?: "",
                displayName = user.displayName ?: ""
            )
        }
    }

    // Complete Google user setup if users/{uid} does not exist
    suspend fun completeGoogleRegistration(
        firebaseUser: FirebaseUser,
        fullName: String,
        username: String,
        role: UserRole,
        isIndependentTeacher: Boolean = false,
        schoolCodeInput: String = "",
        phoneNumber: String = ""
    ): AuthResult {
        val uid = firebaseUser.uid
        val cleanFullName = fullName.trim().ifBlank { firebaseUser.displayName ?: "User" }
        val cleanUsername = username.trim().lowercase().ifBlank {
            (firebaseUser.email ?: "user").substringBefore("@").replace(".", "_")
        }
        val cleanSchoolCode = schoolCodeInput.trim().uppercase()
        val cleanPhone = phoneNumber.trim()
        val email = firebaseUser.email ?: "$cleanUsername@attendance-app.local"

        val db = getDb()

        // Check username uniqueness if different from current uid
        try {
            val usernameDoc = db.collection("usernames").document(cleanUsername).get().await()
            if (usernameDoc.exists() && usernameDoc.getString("uid") != uid) {
                return AuthResult.Error("Username '$cleanUsername' is already taken.")
            }
        } catch (e: Exception) {
            return AuthResult.Error("Error checking username: ${e.localizedMessage ?: e.message}")
        }

        // Check school code
        if (role == UserRole.PRINCIPAL && cleanSchoolCode.isNotBlank()) {
            try {
                val codeDoc = db.collection("schoolCodes").document(cleanSchoolCode).get().await()
                if (codeDoc.exists() && codeDoc.getString("ownerUid") != uid) {
                    return AuthResult.Error("School code '$cleanSchoolCode' is already registered by another Principal.")
                }
            } catch (e: Exception) {
                return AuthResult.Error("Error verifying school code: ${e.localizedMessage ?: e.message}")
            }
        } else if ((role == UserRole.TEACHER || role == UserRole.CONTROLLER) && !isIndependentTeacher && cleanSchoolCode.isNotBlank()) {
            try {
                val codeDoc = db.collection("schoolCodes").document(cleanSchoolCode).get().await()
                if (!codeDoc.exists()) {
                    return AuthResult.Error("School code '$cleanSchoolCode' does not exist. Please check with your Principal.")
                }
            } catch (e: Exception) {
                return AuthResult.Error("Error verifying school code: ${e.localizedMessage ?: e.message}")
            }
        }

        val (workspaceId, status) = when {
            role == UserRole.PRINCIPAL && cleanSchoolCode.isNotBlank() -> {
                Pair("school_$cleanSchoolCode", AccountStatus.ACTIVE)
            }
            (role == UserRole.TEACHER || role == UserRole.CONTROLLER) && !isIndependentTeacher && cleanSchoolCode.isNotBlank() -> {
                Pair("school_$cleanSchoolCode", AccountStatus.PENDING)
            }
            else -> {
                Pair("ws_$uid", AccountStatus.ACTIVE)
            }
        }

        val isIndependent = (workspaceId == "ws_$uid")

        val batch = db.batch()
        val userDocRef = db.collection("users").document(uid)
        batch.set(userDocRef, hashMapOf<String, Any>(
            "name" to cleanFullName,
            "username" to cleanUsername,
            "email" to email,
            "role" to role.name,
            "phoneNumber" to cleanPhone,
            "schoolCode" to (if (isIndependent) "" else cleanSchoolCode),
            "workspaceId" to workspaceId,
            "isIndependent" to isIndependent,
            "status" to status.name,
            "provider" to "google",
            "createdAt" to FieldValue.serverTimestamp()
        ))

        val usernameDocRef = db.collection("usernames").document(cleanUsername)
        batch.set(usernameDocRef, hashMapOf<String, Any>(
            "uid" to uid,
            "email" to email
        ))

        if (role == UserRole.PRINCIPAL && cleanSchoolCode.isNotBlank()) {
            val codeDocRef = db.collection("schoolCodes").document(cleanSchoolCode)
            batch.set(codeDocRef, hashMapOf<String, Any>(
                "ownerUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            ))
        }

        try {
            batch.commit().await()
        } catch (e: Exception) {
            return AuthResult.Error("Failed to save Google account data: ${e.localizedMessage ?: e.message}")
        }

        val userAccount = UserAccount(
            username = cleanUsername,
            fullName = cleanFullName,
            passwordHash = "",
            salt = "",
            role = role,
            schoolCode = if (isIndependent) "" else cleanSchoolCode,
            workspaceId = workspaceId,
            isIndependent = isIndependent,
            status = status,
            phoneNumber = cleanPhone,
            biometricEnabled = true
        )
        authDao.insertUser(userAccount)

        return if (status == AccountStatus.PENDING) {
            auth.signOut()
            AuthResult.PendingApproval("waiting for principal approval")
        } else {
            AuthResult.Success(userAccount)
        }
    }

    // --- 4. Password Link, Change & Reset ---
    suspend fun setPasswordForGoogleUser(password: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("No signed-in user found."))
        val email = user.email ?: return Result.failure(Exception("User has no associated email address."))
        val cleanPassword = password.trim()
        if (cleanPassword.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters long."))
        }

        return try {
            val credential = EmailAuthProvider.getCredential(email, cleanPassword)
            user.linkWithCredential(credential).await()

            val username = email.substringBefore("@").replace(".", "_").lowercase()
            val db = getDb()
            db.collection("usernames").document(username).set(
                mapOf("uid" to user.uid, "email" to email)
            ).await()

            try {
                db.collection("users").document(user.uid).update("hasPassword", true).await()
            } catch (e: Exception) {
                android.util.Log.w("AuthRepository", "Failed to set hasPassword in users document: ${e.message}")
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("User not authenticated."))
        val email = user.email ?: return Result.failure(Exception("No email associated with account."))
        val cleanCurrent = currentPassword.trim()
        val cleanNew = newPassword.trim()

        if (cleanNew.length < 6) {
            return Result.failure(Exception("New password must be at least 6 characters long."))
        }

        return try {
            val credential = EmailAuthProvider.getCredential(email, cleanCurrent)
            user.reauthenticate(credential).await()
            user.updatePassword(cleanNew).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(emailInput: String): Result<Unit> {
        val clean = emailInput.trim().lowercase()
        if (!clean.contains("@") || clean.endsWith("@attendance-app.local")) {
            return Result.failure(Exception("Password reset via email is only available for real email accounts. If you are a school teacher, please contact your Principal."))
        }
        return try {
            auth.sendPasswordResetEmail(clean).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun needsPassword(userAccount: UserAccount? = null): Boolean {
        val user = auth.currentUser ?: return false
        val hasPassword = user.providerData.any { it.providerId == "password" }
        return !hasPassword
    }

    // --- 5. Session Restore & Logout ---
    suspend fun restoreSession(): UserAccount? {
        val currentUser = auth.currentUser ?: return null
        val uid = currentUser.uid
        val db = getDb()

        try {
            val doc = db.collection("users").document(uid).get().await()
            if (doc.exists()) {
                val statusStr = doc.getString("status") ?: AccountStatus.ACTIVE.name
                if (statusStr.equals(AccountStatus.PENDING.name, ignoreCase = true) ||
                    statusStr.equals(AccountStatus.DISABLED.name, ignoreCase = true)) {
                    auth.signOut()
                    return null
                }

                val storedRoleStr = doc.getString("role") ?: UserRole.TEACHER.name
                val role = UserRole.fromString(storedRoleStr)
                val fullName = doc.getString("name") ?: currentUser.displayName ?: "User"
                val email = doc.getString("email") ?: currentUser.email ?: ""
                val username = doc.getString("username") ?: if (email.endsWith("@attendance-app.local")) {
                    email.substringBefore("@attendance-app.local")
                } else {
                    email.substringBefore("@").replace(".", "_")
                }
                val schoolCode = doc.getString("schoolCode") ?: ""
                val workspaceId = doc.getString("workspaceId") ?: "ws_$uid"
                val isIndependent = doc.getBoolean("isIndependent") ?: (workspaceId == "ws_$uid")
                val phoneNumber = doc.getString("phoneNumber") ?: ""

                val userAccount = UserAccount(
                    username = username,
                    fullName = fullName,
                    passwordHash = "",
                    salt = "",
                    role = role,
                    schoolCode = schoolCode,
                    workspaceId = workspaceId,
                    isIndependent = isIndependent,
                    status = AccountStatus.ACTIVE,
                    phoneNumber = phoneNumber,
                    biometricEnabled = true
                )
                authDao.insertUser(userAccount)
                return userAccount
            }
        } catch (e: Exception) {
            android.util.Log.w("AuthRepository", "Failed to restore Firestore session: ${e.message}")
            // Fallback to room cache if offline
            val cached = authDao.getAllUsersDirect().firstOrNull()
            if (cached != null && cached.status == AccountStatus.ACTIVE) {
                return cached
            }
        }
        return null
    }

    fun logout() {
        auth.signOut()
    }

    // --- Biometric Authentication ---
    suspend fun loginWithBiometric(usernameInput: String): AuthResult {
        if (auth.currentUser == null) {
            return AuthResult.Error("Cloud session expired. Please sign in with password or Google.")
        }
        val username = usernameInput.trim().lowercase()
        val user = authDao.getUserByUsername(username)
            ?: return AuthResult.Error("No user account found for biometric login.")

        if (user.status == AccountStatus.DISABLED) {
            return AuthResult.Error("Account disabled by Principal.")
        }
        if (user.status == AccountStatus.PENDING) {
            return AuthResult.PendingApproval("Account pending approval by Principal.")
        }

        recordAudit(
            action = "LOGIN_BIOMETRIC",
            performedBy = user.username,
            userRole = user.role.name,
            workspaceId = user.workspaceId,
            target = user.username,
            details = "Successful biometric authentication"
        )
        return AuthResult.Success(user)
    }

    suspend fun setBiometricEnabled(username: String, enabled: Boolean) {
        authDao.setBiometricEnabled(username, enabled)
    }

    // --- Parent Portal Matching ---
    suspend fun findStudentsForParentPhone(phoneInput: String): List<MatchedParentStudent> {
        val cleanPhone = phoneInput.replace(Regex("[^0-9]"), "").takeLast(10)
        if (cleanPhone.length < 7) return emptyList()

        val matchingStudents = mutableListOf<MatchedParentStudent>()
        val candidates = schoolDao.getStudentsByParentPhone(phoneInput.trim())
        for (st in candidates) {
            val sClass = schoolDao.getClassById(st.classId)
            matchingStudents.add(
                MatchedParentStudent(
                    student = st,
                    schoolClass = sClass,
                    teacherName = if (st.createdByUsername.isNotBlank()) "Teacher: ${st.createdByUsername}" else "Class Incharge",
                    schoolName = if (st.workspaceId.startsWith("school_")) st.workspaceId.removePrefix("school_") else "Independent Workspace"
                )
            )
        }
        return matchingStudents
    }

    // --- Principal Management Functions ---
    // Teachers and controllers of a school, read live from Cloud Firestore.
    fun getTeachersBySchool(schoolCode: String): Flow<List<UserAccount>> = callbackFlow {
        val code = schoolCode.trim().uppercase()
        if (auth.currentUser == null || code.isBlank()) {
            trySend(emptyList<UserAccount>()).isSuccess
            awaitClose { }
        } else {
            val registration = getDb().collection("users")
                .whereEqualTo("schoolCode", code)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "users")
                        onError?.invoke(FirestoreErrorHandler.toUserFriendlyMessage(error, "Unable to load teachers list."))
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.mapNotNull { doc ->
                            val roleName = doc.getString("role") ?: return@mapNotNull null
                            if (roleName != "TEACHER" && roleName != "CONTROLLER") return@mapNotNull null
                            val statusName = doc.getString("status") ?: "ACTIVE"
                            UserAccount(
                                username = doc.getString("username") ?: return@mapNotNull null,
                                fullName = doc.getString("name") ?: "",
                                role = UserRole.fromString(roleName),
                                schoolCode = code,
                                workspaceId = doc.getString("workspaceId") ?: "",
                                isIndependent = doc.getBoolean("isIndependent") ?: false,
                                status = AccountStatus.entries.firstOrNull { it.name == statusName } ?: AccountStatus.PENDING,
                                phoneNumber = doc.getString("phoneNumber") ?: "",
                                createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                            )
                        }.sortedBy { it.fullName.lowercase() }
                        trySend(list).isSuccess
                    }
                }
            awaitClose { registration.remove() }
        }
    }

    fun getPendingTeachers(schoolCode: String): Flow<List<UserAccount>> =
        getTeachersBySchool(schoolCode).map { list ->
            list.filter { it.status == AccountStatus.PENDING }
        }

    suspend fun approveTeacher(teacherUsername: String, principalUsername: String, schoolCode: String) {
        val cleanCode = schoolCode.trim().uppercase()
        if (cleanCode.isBlank()) throw IllegalStateException("School code is required.")
        try {
            val db = getDb()
            val query = db.collection("users")
                .whereEqualTo("schoolCode", cleanCode)
                .whereEqualTo("username", teacherUsername.lowercase())
                .limit(1)
                .get()
                .await()
            if (query.documents.isEmpty()) {
                throw IllegalStateException("Teacher @$teacherUsername not found in school $cleanCode.")
            }
            for (doc in query.documents) {
                doc.reference.update("status", AccountStatus.ACTIVE.name).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users")
            throw e
        }
        authDao.updateUserStatus(teacherUsername, AccountStatus.ACTIVE)
        recordAudit(
            action = "APPROVE_TEACHER",
            performedBy = principalUsername,
            userRole = "PRINCIPAL",
            workspaceId = "school_$cleanCode",
            target = teacherUsername,
            details = "Principal approved teacher account to ACTIVE"
        )
    }

    suspend fun disableTeacher(teacherUsername: String, principalUsername: String, schoolCode: String) {
        val cleanCode = schoolCode.trim().uppercase()
        if (cleanCode.isBlank()) throw IllegalStateException("School code is required.")
        try {
            val db = getDb()
            val query = db.collection("users")
                .whereEqualTo("schoolCode", cleanCode)
                .whereEqualTo("username", teacherUsername.lowercase())
                .limit(1)
                .get()
                .await()
            if (query.documents.isEmpty()) {
                throw IllegalStateException("Teacher @$teacherUsername not found in school $cleanCode.")
            }
            for (doc in query.documents) {
                doc.reference.update("status", AccountStatus.DISABLED.name).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users")
            throw e
        }
        authDao.updateUserStatus(teacherUsername, AccountStatus.DISABLED)
        recordAudit(
            action = "DISABLE_TEACHER",
            performedBy = principalUsername,
            userRole = "PRINCIPAL",
            workspaceId = "school_$cleanCode",
            target = teacherUsername,
            details = "Principal disabled teacher account"
        )
    }

    suspend fun resetTeacherPassword(
        teacherUsername: String,
        newPassword: String,
        principalUsername: String,
        workspaceId: String = ""
    ) {
        if (workspaceId.isNotBlank() && workspaceId != "default_school") {
            recordAudit(
                action = "RESET_PASSWORD",
                performedBy = principalUsername,
                userRole = "PRINCIPAL",
                workspaceId = workspaceId,
                target = teacherUsername,
                details = "Principal requested password reset for teacher"
            )
        }
    }

    // --- Independent Teacher: Join & Leave School ---
    suspend fun joinSchool(teacherUsername: String, schoolCodeInput: String): Boolean {
        val cleanSchool = schoolCodeInput.trim().uppercase()
        if (cleanSchool.isBlank()) throw IllegalArgumentException("Please enter a valid School Code.")
        val currentUser = auth.currentUser ?: throw IllegalStateException("Please sign in first.")
        val newWorkspaceId = "school_$cleanSchool"
        val db = getDb()

        try {
            val codeDoc = db.collection("schoolCodes").document(cleanSchool).get().await()
            if (!codeDoc.exists()) {
                throw IllegalArgumentException("School code '$cleanSchool' does not exist. Please check with your Principal.")
            }
            db.collection("users").document(currentUser.uid).update(
                mapOf(
                    "schoolCode" to cleanSchool,
                    "workspaceId" to newWorkspaceId,
                    "isIndependent" to false,
                    "status" to AccountStatus.PENDING.name
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/${currentUser.uid}")
            throw e
        }

        val user = authDao.getUserByUsername(teacherUsername)
        if (user != null) {
            val oldWorkspaceId = user.workspaceId
            schoolDao.transferClassesWorkspace(oldWorkspaceId, newWorkspaceId)
            schoolDao.transferStudentsWorkspace(oldWorkspaceId, newWorkspaceId)
            authDao.attachTeacherToSchool(teacherUsername, cleanSchool, newWorkspaceId)
        }
        return true
    }

    suspend fun leaveSchool(teacherUsername: String): Boolean {
        val currentUser = auth.currentUser ?: throw IllegalStateException("Please sign in first.")
        val personalWorkspaceId = "ws_${currentUser.uid}"
        val db = getDb()

        try {
            db.collection("users").document(currentUser.uid).update(
                mapOf(
                    "schoolCode" to "",
                    "workspaceId" to personalWorkspaceId,
                    "isIndependent" to true,
                    "status" to AccountStatus.ACTIVE.name
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/${currentUser.uid}")
            throw e
        }

        val user = authDao.getUserByUsername(teacherUsername)
        authDao.detachTeacherToIndependent(teacherUsername, personalWorkspaceId)

        recordAudit(
            action = "LEAVE_SCHOOL",
            performedBy = teacherUsername,
            userRole = "TEACHER",
            workspaceId = personalWorkspaceId,
            target = user?.schoolCode ?: "",
            details = "Teacher left school ${user?.schoolCode ?: ""} to Independent Teacher mode"
        )
        return true
    }

    // --- Controller of Examination Functions ---
    suspend fun lockAttendanceForExam(
        examName: String,
        classId: Long,
        className: String,
        startDate: String,
        endDate: String,
        minPercentage: Float,
        controllerUsername: String,
        workspaceId: String,
        userRole: UserRole = UserRole.CONTROLLER
    ): Long {
        if (userRole != UserRole.PRINCIPAL && userRole != UserRole.CONTROLLER) {
            throw SecurityException("Only Principal or Controller can lock attendance.")
        }
        if (auth.currentUser == null || workspaceId.isBlank() || workspaceId == "default_school") {
            throw IllegalStateException("Active workspace authentication is required to lock attendance.")
        }
        val ms = System.currentTimeMillis()
        val rnd = java.util.concurrent.ThreadLocalRandom.current().nextInt(100, 999)
        val id = (ms * 1000L) + rnd
        val ws = workspaceId.trim()
        val lock = ExamLockRecord(
            id = id,
            examName = examName,
            classId = classId,
            className = className,
            startDate = startDate,
            endDate = endDate,
            minPercentage = minPercentage,
            isLocked = true,
            lockedBy = controllerUsername,
            lockedAt = ms
        )
        val map = mapOf(
            "id" to id,
            "examName" to examName,
            "classId" to classId,
            "className" to className,
            "startDate" to startDate,
            "endDate" to endDate,
            "minPercentage" to minPercentage,
            "isLocked" to true,
            "lockedBy" to controllerUsername,
            "lockedAt" to ms,
            "unlockedBy" to null,
            "unlockedAt" to null
        )
        val path = "workspaces/$ws/examLocks/$id"
        try {
            getDb().collection("workspaces").document(ws)
                .collection("examLocks").document(id.toString())
                .set(map)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }

        try { authDao.insertExamLock(lock) } catch (_: Exception) { }

        recordAudit(
            action = "LOCK_ATTENDANCE",
            performedBy = controllerUsername,
            userRole = userRole.name,
            workspaceId = ws,
            target = "$className ($examName)",
            details = "Attendance locked for dates $startDate to $endDate with min attendance requirement $minPercentage%"
        )
        return id
    }

    suspend fun unlockAttendance(
        lockId: Long,
        principalUsername: String,
        workspaceId: String,
        userRole: UserRole = UserRole.PRINCIPAL
    ) {
        if (userRole != UserRole.PRINCIPAL && userRole != UserRole.CONTROLLER) {
            throw SecurityException("Only Principal or Controller can unlock attendance.")
        }
        if (auth.currentUser == null || workspaceId.isBlank() || workspaceId == "default_school") {
            throw IllegalStateException("Active workspace authentication is required to unlock attendance.")
        }
        val ws = workspaceId.trim()
        val now = System.currentTimeMillis()
        val map = mapOf(
            "isLocked" to false,
            "unlockedBy" to principalUsername,
            "unlockedAt" to now
        )
        val path = "workspaces/$ws/examLocks/$lockId"
        try {
            getDb().collection("workspaces").document(ws)
                .collection("examLocks").document(lockId.toString())
                .update(map)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }

        try { authDao.unlockExam(lockId, principalUsername, now) } catch (_: Exception) { }

        recordAudit(
            action = "UNLOCK_ATTENDANCE",
            performedBy = principalUsername,
            userRole = userRole.name,
            workspaceId = ws,
            target = "Lock ID #$lockId",
            details = "Principal unlocked previously locked attendance exam period"
        )
    }

    suspend fun isAttendanceLocked(classId: Long, date: String, workspaceId: String = ""): Boolean {
        val ws = workspaceId.trim()
        if (auth.currentUser == null || ws.isBlank() || ws == "default_school") {
            val lock = authDao.getLockForClassAndDate(classId, date)
            return lock != null && lock.isLocked
        }
        val path = "workspaces/$ws/examLocks"
        return try {
            val snapshot = getDb().collection("workspaces").document(ws)
                .collection("examLocks")
                .whereEqualTo("classId", classId)
                .whereEqualTo("isLocked", true)
                .get()
                .await()
            val isLockedInCloud = snapshot.documents.any { doc ->
                val start = doc.getString("startDate") ?: ""
                val end = doc.getString("endDate") ?: ""
                start.isNotBlank() && end.isNotBlank() && date >= start && date <= end
            }
            if (isLockedInCloud) true else {
                val lock = authDao.getLockForClassAndDate(classId, date)
                lock != null && lock.isLocked
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
            val lock = authDao.getLockForClassAndDate(classId, date)
            lock != null && lock.isLocked
        }
    }

    fun getAllExamLocks(workspaceId: String = ""): Flow<List<ExamLockRecord>> = callbackFlow {
        val ws = workspaceId.trim()
        if (auth.currentUser == null || ws.isBlank() || ws == "default_school") {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val path = "workspaces/$ws/examLocks"
        val registration = getDb().collection("workspaces").document(ws)
            .collection("examLocks")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path)
                    onError?.invoke(FirestoreErrorHandler.toUserFriendlyMessage(error, "Unable to load exam locks."))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.map { doc ->
                        ExamLockRecord(
                            id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: 0L,
                            examName = doc.getString("examName") ?: "",
                            classId = doc.getLong("classId") ?: 0L,
                            className = doc.getString("className") ?: "",
                            startDate = doc.getString("startDate") ?: "",
                            endDate = doc.getString("endDate") ?: "",
                            minPercentage = (doc.getDouble("minPercentage") ?: 75.0).toFloat(),
                            isLocked = doc.getBoolean("isLocked") ?: false,
                            lockedBy = doc.getString("lockedBy") ?: "",
                            lockedAt = doc.getLong("lockedAt") ?: 0L,
                            unlockedBy = doc.getString("unlockedBy"),
                            unlockedAt = doc.getLong("unlockedAt")
                        )
                    }.sortedByDescending { it.lockedAt }
                    trySend(list).isSuccess
                }
            }
        awaitClose { registration.remove() }
    }
}
