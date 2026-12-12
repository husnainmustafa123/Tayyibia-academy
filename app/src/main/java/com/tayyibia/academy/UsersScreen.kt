
package com.tayyibia.academy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val UsersGreen = Color(0xFF176B45)

@Serializable
data class AppUser(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val email: String = "",
    val role: String = "teacher",
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class PermissionItem(
    @SerialName("permission_key") val permissionKey: String,
    @SerialName("permission_name") val permissionName: String,
    val description: String? = null
)

@Serializable
data class UserPermissionRow(
    @SerialName("user_id") val userId: String,
    @SerialName("permission_key") val permissionKey: String,
    @SerialName("is_allowed") val isAllowed: Boolean
)

@Serializable
private data class UsersTeacherRow(
    val id: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("full_name") val fullName: String = "",
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
private data class TeacherDepartmentAssignmentRow(
    @SerialName("teacher_id") val teacherId: String,
    val department: String,
    @SerialName("class_id") val classId: String? = null
)

@Serializable
private data class TeacherSchoolDepartmentInsert(
    @SerialName("teacher_id") val teacherId: String,
    val department: String
)

@Serializable
private data class TeacherSchoolAssignmentRow(
    val id: String,
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("school_class_id") val schoolClassId: String
)

@Serializable
private data class TeacherSchoolAssignmentInsert(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("school_class_id") val schoolClassId: String,
    @SerialName("assigned_by") val assignedBy: String
)

@Composable
fun UsersScreen(onBack: () -> Unit = {}) {
    val scope = rememberCoroutineScope()

    var users by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var permissionCatalog by remember {
        mutableStateOf<List<PermissionItem>>(emptyList())
    }
    var permissionsByUser by remember {
        mutableStateOf<Map<String, List<UserPermissionRow>>>(emptyMap())
    }

    var teacherRecords by remember {
        mutableStateOf<List<UsersTeacherRow>>(emptyList())
    }
    var schoolSections by remember {
        mutableStateOf<List<SchoolSection>>(emptyList())
    }
    var schoolClasses by remember {
        mutableStateOf<List<SchoolClass>>(emptyList())
    }
    var assignments by remember {
        mutableStateOf<List<TeacherSchoolAssignmentRow>>(emptyList())
    }
    var departmentAssignments by remember {
        mutableStateOf<List<TeacherDepartmentAssignmentRow>>(emptyList())
    }
    var selectedClassByTeacher by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var accessChecked by remember { mutableStateOf(false) }
    var hasAccess by remember { mutableStateOf(false) }

    var showAddDialog by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("teacher") }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    var expandedTeacherMenu by remember {
        mutableStateOf<String?>(null)
    }

    val currentUserId = supabase.auth.currentUserOrNull()?.id

    fun loadUsers() {
        if (!hasAccess) return

        scope.launch {
            loading = true
            message = ""

            try {
                val result = withContext(Dispatchers.IO) {
                    val userList = supabase.from("profiles")
                        .select()
                        .decodeList<AppUser>()

                    val catalog = supabase.from("permission_catalog")
                        .select()
                        .decodeList<PermissionItem>()

                    val permissionRows = supabase.from("user_permissions")
                        .select()
                        .decodeList<UserPermissionRow>()

                    val teachers = supabase.from("teachers")
                        .select()
                        .decodeList<UsersTeacherRow>()

                    val sections = supabase.from("school_sections")
                        .select()
                        .decodeList<SchoolSection>()

                    val classes = supabase.from("school_classes")
                        .select()
                        .decodeList<SchoolClass>()

                    val teacherAssignments = supabase
                        .from("teacher_school_class_assignments")
                        .select()
                        .decodeList<TeacherSchoolAssignmentRow>()

                    val departmentRows = supabase
                        .from("teacher_department_assignments")
                        .select()
                        .decodeList<TeacherDepartmentAssignmentRow>()

                    Triple(
                        Triple(userList, catalog, permissionRows),
                        Triple(teachers, sections, classes),
                        Pair(teacherAssignments, departmentRows)
                    )
                }

                users = result.first.first
                permissionCatalog = result.first.second
                permissionsByUser = result.first.third.groupBy { row -> row.userId }

                teacherRecords = result.second.first
                schoolSections = result.second.second
                schoolClasses = result.second.third

                assignments = result.third.first
                departmentAssignments = result.third.second

                selectedClassByTeacher = assignments.associate { assignment ->
                    assignment.teacherId to assignment.schoolClassId
                }

            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہو سکا: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(currentUserId) {
        accessChecked = false
        hasAccess = false

        if (currentUserId == null) {
            message = "دوبارہ لاگ اِن کریں"
            accessChecked = true
            return@LaunchedEffect
        }

        try {
            val currentProfile = withContext(Dispatchers.IO) {
                supabase.from("profiles")
                    .select {
                        filter { eq("id", currentUserId) }
                    }
                    .decodeList<AppUser>()
                    .firstOrNull()
            }

            hasAccess = currentProfile != null &&
                currentProfile.isActive &&
                currentProfile.role == "super_admin"

            if (!hasAccess) {
                message = "صارفین اور اجازتوں کی اسکرین صرف مرکزی منتظم کے لیے ہے"
            }

        } catch (e: Exception) {
            message = "اجازت چیک نہیں ہو سکی: ${e.message}"
            hasAccess = false
        } finally {
            accessChecked = true
        }

        if (hasAccess) loadUsers()
    }

    fun createUser() {
        if (!hasAccess) {
            message = "صرف مرکزی منتظم نیا صارف بنا سکتا ہے"
            return
        }

        if (fullName.isBlank() || email.isBlank() || password.length < 8) {
            message = "نام، ای میل اور کم از کم 8 حروف کا پاس ورڈ درج کریں"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                val token = supabase.auth.currentSessionOrNull()
                    ?.accessToken ?: throw Exception("دوبارہ لاگ اِن کریں")

                val payload = buildJsonObject {
                    put("email", email.trim())
                    put("password", password)
                    put("full_name", fullName.trim())
                    put("role", selectedRole)
                }

                val result = withContext(Dispatchers.IO) {
                    val client = HttpClient(Android)

                    try {
                        val response = client.post(
                            "https://bsnsgmnsuyvgkzclscjm.supabase.co/functions/v1/hyper-endpoint"
                        ) {
                            header("Authorization", "Bearer $token")
                            contentType(ContentType.Application.Json)
                            setBody(payload.toString())
                        }

                        response.status.value to response.bodyAsText()
                    } finally {
                        client.close()
                    }
                }

                if (result.first in 200..299) {
                    message = "صارف کا اکاؤنٹ بن گیا"
                    fullName = ""
                    email = ""
                    password = ""
                    selectedRole = "teacher"
                    showAddDialog = false
                    loadUsers()
                } else {
                    message = "اکاؤنٹ نہیں بنا: ${result.second}"
                }

            } catch (e: Exception) {
                message = "اکاؤنٹ بنانے میں مسئلہ: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    fun changePermission(
        user: AppUser,
        permission: PermissionItem,
        allowed: Boolean
    ) {
        if (!hasAccess || !user.isActive) {
            message = "یہ اجازت تبدیل نہیں کی جا سکتی"
            return
        }

        val permittedForRole = when (user.role) {
            "admin" -> permission.permissionKey != "mark_school_attendance"
            "teacher" -> permission.permissionKey == "mark_school_attendance" &&
                teacherRecords.firstOrNull { it.userId == user.id }?.let { teacher ->
                    departmentAssignments.any {
                        it.teacherId == teacher.id && it.department == "اسکول"
                    }
                } == true
            else -> false
        }

        if (!permittedForRole) {
            message = "یہ اجازت اس صارف کے عہدے کے لیے دستیاب نہیں"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                withContext(Dispatchers.IO) {
                    supabase.postgrest.rpc(
                        "set_user_permission",
                        parameters = buildJsonObject {
                            put("p_user_id", user.id)
                            put("p_permission_key", permission.permissionKey)
                            put("p_is_allowed", allowed)
                        }
                    )
                }

                message = if (allowed) {
                    "${permission.permissionName}: اجازت دے دی گئی"
                } else {
                    "${permission.permissionName}: اجازت بند کر دی گئی"
                }

                loadUsers()

            } catch (e: Exception) {
                message = "اجازت تبدیل نہیں ہو سکی: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    fun changeUserActive(user: AppUser, active: Boolean) {
        if (!hasAccess || user.role == "super_admin" || user.id == currentUserId) {
            message = "مرکزی منتظم یا موجودہ اکاؤنٹ کی حیثیت یہاں تبدیل نہیں کی جا سکتی"
            return
        }

        scope.launch {
            saving = true
            message = ""
            try {
                withContext(Dispatchers.IO) {
                    supabase.from("profiles").update({
                        set("is_active", active)
                    }) {
                        filter { eq("id", user.id) }
                    }

                    if (user.role == "teacher") {
                        val teacher = teacherRecords.firstOrNull { it.userId == user.id }
                        if (teacher != null) {
                            supabase.from("teachers").update({
                                set("is_active", active)
                            }) {
                                filter { eq("id", teacher.id) }
                            }
                        }
                    }
                }
                message = if (active) "صارف دوبارہ فعال کر دیا گیا" else "صارف غیر فعال کر دیا گیا"
                loadUsers()
            } catch (e: Exception) {
                message = "حیثیت تبدیل نہیں ہو سکی: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    fun saveTeacherClass(user: AppUser) {
        if (!hasAccess || !user.isActive) {
            message = "استاد فعال نہیں ہے"
            return
        }

        val teacher = teacherRecords.firstOrNull {
            it.userId == user.id && it.isActive
        }

        if (teacher == null) {
            message = "اس استاد کا فعال ٹیچر ریکارڈ یا لاگ اِن لنک موجود نہیں۔ پہلے استاد کے ریکارڈ میں user_id درست کریں۔"
            return
        }

        val classId = selectedClassByTeacher[teacher.id]

        if (classId.isNullOrBlank()) {
            message = "پہلے اسکول کی جماعت منتخب کریں"
            return
        }

        if (schoolClasses.none { it.id == classId }) {
            message = "منتخب جماعت موجود نہیں، دوبارہ لوڈ کریں"
            return
        }

        val adminId = currentUserId ?: run {
            message = "مرکزی منتظم کا اکاؤنٹ نہیں ملا"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                withContext(Dispatchers.IO) {
                    supabase.from("teacher_school_class_assignments")
                        .delete {
                            filter { eq("teacher_id", teacher.id) }
                        }

                    supabase.from("teacher_school_class_assignments")
                        .insert(
                            TeacherSchoolAssignmentInsert(
                                teacherId = teacher.id,
                                schoolClassId = classId,
                                assignedBy = adminId
                            )
                        )
                }

                message = "${user.fullName}: اسکول کی جماعت مقرر ہوگئی"
                loadUsers()

            } catch (e: Exception) {
                message = "جماعت مقرر نہیں ہو سکی: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        when {
            !accessChecked -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = UsersGreen)
                }
            }

            !hasAccess -> {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        message.ifBlank { "آپ کو اس صفحے کی اجازت حاصل نہیں" },
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 18.sp
                    )

                    Spacer(Modifier.height(20.dp))

                    Button(onClick = onBack) {
                        Text("واپس جائیں")
                    }
                }
            }

            else -> {
                Column(
                    Modifier.fillMaxSize().padding(16.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onBack) {
                            Text("واپس", color = UsersGreen)
                        }

                        Spacer(Modifier.weight(1f))

                        Text(
                            "صارفین اور اجازتیں",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = UsersGreen
                        )
                    }

                    Text(
                        "مرکزی منتظم: مکمل اختیارات",
                        color = UsersGreen,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "منتظمین اور اساتذہ کو الگ الگ اجازتیں دی جا سکتی ہیں۔ استاد کو اسکول کی جماعت بھی مقرر کی جا سکتی ہے۔",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            message = ""
                            showAddDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UsersGreen
                        )
                    ) {
                        Text("نیا صارف شامل کریں")
                    }

                    if (message.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))

                        Text(
                            message,
                            color = if (
                                message.contains("بن گیا") ||
                                message.contains("اجازت دے دی") ||
                                message.contains("اجازت بند") ||
                                message.contains("مقرر ہوگئی")
                            ) UsersGreen else MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    when {
                        loading -> {
                            Box(
                                Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = UsersGreen)
                            }
                        }

                        users.isEmpty() -> {
                            Text("ابھی کوئی صارف موجود نہیں")
                        }

                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(users, key = { it.id }) { user ->

                                    Card(
                                        Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text(
                                                user.fullName.ifBlank { "نام درج نہیں" },
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp
                                            )

                                            Text(user.email)

                                            Text(
                                                when (user.role) {
                                                    "super_admin" -> "مرکزی منتظم"
                                                    "admin" -> "منتظم"
                                                    else -> "استاد"
                                                }
                                            )

                                            Text(
                                                if (user.isActive) "فعال" else "غیر فعال",
                                                color = if (user.isActive) UsersGreen
                                                else MaterialTheme.colorScheme.error
                                            )

                                            if (user.role != "super_admin" && user.id != currentUserId) {
                                                OutlinedButton(
                                                    onClick = { changeUserActive(user, !user.isActive) },
                                                    enabled = !saving,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(if (user.isActive) "غیر فعال کریں" else "دوبارہ فعال کریں")
                                                }
                                            }

                                            val userPermissions = when (user.role) {
                                                "admin" -> permissionCatalog.filter {
                                                    it.permissionKey != "mark_school_attendance"
                                                }

                                                "teacher" -> {
                                                    val linkedTeacher = teacherRecords.firstOrNull {
                                                        it.userId == user.id
                                                    }
                                                    if (linkedTeacher != null &&
                                                        departmentAssignments.any {
                                                            it.teacherId == linkedTeacher.id &&
                                                                it.department == "اسکول"
                                                        }
                                                    ) {
                                                        permissionCatalog.filter {
                                                            it.permissionKey == "mark_school_attendance"
                                                        }
                                                    } else emptyList()
                                                }

                                                else -> emptyList()
                                            }

                                            if (
                                                user.isActive &&
                                                userPermissions.isNotEmpty()
                                            ) {
                                                HorizontalDivider(
                                                    Modifier.padding(vertical = 10.dp)
                                                )

                                                Text(
                                                    if (user.role == "admin") {
                                                        "منتظم کی تفصیلی اجازتیں"
                                                    } else {
                                                        "استاد کی اجازتیں"
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    color = UsersGreen,
                                                    fontSize = 16.sp
                                                )

                                                userPermissions.forEach { permission ->
                                                    val checked =
                                                        permissionsByUser[user.id]
                                                            ?.firstOrNull {
                                                                it.permissionKey ==
                                                                    permission.permissionKey
                                                            }?.isAllowed ?: false

                                                    Row(
                                                        Modifier.fillMaxWidth()
                                                            .padding(vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            permission.permissionName,
                                                            modifier = Modifier.weight(1f),
                                                            fontWeight = FontWeight.Medium
                                                        )

                                                        Switch(
                                                            checked = checked,
                                                            onCheckedChange = {
                                                                changePermission(
                                                                    user,
                                                                    permission,
                                                                    it
                                                                )
                                                            },
                                                            enabled = !saving
                                                        )
                                                    }

                                                    permission.description?.let {
                                                        Text(
                                                            it,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            // استاد کے لیے اسکول جماعت مقرر کریں
                                            val teacherForSchool = teacherRecords.firstOrNull {
                                                it.userId == user.id
                                            }
                                            val hasSchoolDepartment = teacherForSchool != null &&
                                                departmentAssignments.any {
                                                    it.teacherId == teacherForSchool.id &&
                                                        it.department == "اسکول"
                                                }

                                            if (
                                                user.role == "teacher" &&
                                                user.isActive &&
                                                teacherForSchool != null &&
                                                !hasSchoolDepartment
                                            ) {
                                                HorizontalDivider(
                                                    Modifier.padding(vertical = 10.dp)
                                                )
                                                Text(
                                                    "اس استاد کو اسکول میں بھی پڑھانے کے لیے مقرر کریں",
                                                    fontWeight = FontWeight.Bold,
                                                    color = UsersGreen,
                                                    fontSize = 15.sp
                                                )
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            saving = true
                                                            try {
                                                                withContext(Dispatchers.IO) {
                                                                    supabase.from("teacher_department_assignments")
                                                                        .insert(
                                                                            TeacherSchoolDepartmentInsert(
                                                                                teacherId = teacherForSchool.id,
                                                                                department = "اسکول"
                                                                            )
                                                                        )
                                                                }
                                                                message = "${user.fullName}: اسکول میں پڑھانے کی اجازت مقرر ہوگئی"
                                                                loadUsers()
                                                            } catch (e: Exception) {
                                                                message = "اسکول کی اسائنمنٹ نہیں بنی: ${e.message}"
                                                            } finally {
                                                                saving = false
                                                            }
                                                        }
                                                    },
                                                    enabled = !saving,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text("اسکول میں بھی مقرر کریں")
                                                }
                                            }

                                            if (
                                                user.role == "teacher" &&
                                                user.isActive &&
                                                hasSchoolDepartment
                                            ) {
                                                HorizontalDivider(
                                                    Modifier.padding(vertical = 10.dp)
                                                )

                                                Text(
                                                    "استاد کی اسکول جماعت",
                                                    fontWeight = FontWeight.Bold,
                                                    color = UsersGreen,
                                                    fontSize = 16.sp
                                                )

                                                val teacher = teacherRecords.firstOrNull {
                                                    it.userId == user.id
                                                }

                                                if (teacher == null) {
                                                    Text(
                                                        "اس استاد کا ٹیچر ریکارڈ ابھی لاگ اِن اکاؤنٹ سے منسلک نہیں ہے۔",
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontSize = 12.sp
                                                    )
                                                } else {
                                                    val currentClassId =
                                                        selectedClassByTeacher[teacher.id]

                                                    val currentClass =
                                                        schoolClasses.firstOrNull {
                                                            it.id == currentClassId
                                                        }

                                                    val currentSection =
                                                        schoolSections.firstOrNull {
                                                            it.id == currentClass?.sectionId
                                                        }

                                                    Text(
                                                        if (currentClass != null) {
                                                            "موجودہ جماعت: ${currentSection?.sectionName ?: ""} - ${currentClass.className}"
                                                        } else {
                                                            "ابھی کوئی اسکول جماعت مقرر نہیں"
                                                        },
                                                        fontSize = 13.sp
                                                    )

                                                    Spacer(Modifier.height(8.dp))

                                                    OutlinedButton(
                                                        onClick = {
                                                            expandedTeacherMenu = teacher.id
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        enabled = !saving
                                                    ) {
                                                        Text(
                                                            currentClass?.className
                                                                ?: "اسکول کی جماعت منتخب کریں"
                                                        )
                                                    }

                                                    DropdownMenu(
                                                        expanded = expandedTeacherMenu == teacher.id,
                                                        onDismissRequest = {
                                                            expandedTeacherMenu = null
                                                        }
                                                    ) {
                                                        schoolClasses.forEach { schoolClass ->
                                                            val sectionName =
                                                                schoolSections.firstOrNull {
                                                                    it.id == schoolClass.sectionId
                                                                }?.sectionName ?: "شعبہ"

                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        "$sectionName - ${schoolClass.className}"
                                                                    )
                                                                },
                                                                onClick = {
                                                                    selectedClassByTeacher =
                                                                        selectedClassByTeacher +
                                                                        (teacher.id to schoolClass.id)

                                                                    expandedTeacherMenu = null
                                                                }
                                                            )
                                                        }
                                                    }

                                                    Button(
                                                        onClick = {
                                                            saveTeacherClass(user)
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        enabled = !saving &&
                                                            schoolClasses.isNotEmpty(),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = UsersGreen
                                                        )
                                                    ) {
                                                        Text(
                                                            if (saving) "محفوظ ہو رہا ہے..."
                                                            else "استاد کی جماعت محفوظ کریں"
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog && hasAccess) {
            AlertDialog(
                onDismissRequest = {
                    if (!saving) showAddDialog = false
                },
                title = { Text("نیا صارف شامل کریں") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("مکمل نام") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("ای میل") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("پاس ورڈ، کم از کم 8 حروف") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )

                        Box {
                            OutlinedButton(
                                onClick = { roleMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (selectedRole == "admin") {
                                        "عہدہ: منتظم"
                                    } else {
                                        "عہدہ: استاد"
                                    }
                                )
                            }

                            DropdownMenu(
                                expanded = roleMenuExpanded,
                                onDismissRequest = { roleMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("منتظم") },
                                    onClick = {
                                        selectedRole = "admin"
                                        roleMenuExpanded = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("استاد") },
                                    onClick = {
                                        selectedRole = "teacher"
                                        roleMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { createUser() },
                        enabled = !saving
                    ) {
                        Text(if (saving) "انتظار کریں..." else "اکاؤنٹ بنائیں")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showAddDialog = false },
                        enabled = !saving
                    ) {
                        Text("منسوخ")
                    }
                }
            )
        }
    }
}
