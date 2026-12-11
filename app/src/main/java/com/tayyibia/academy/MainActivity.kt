
package com.tayyibia.academy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val Green = Color(0xFF00543F)
private val Gold = Color(0xFFD4AF37)
private val Cream = Color(0xFFFFF8E7)

// لاگ اِن پروفائل
@Serializable
data class LoginProfile(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val role: String,
    @SerialName("is_active") val isActive: Boolean
)

// استاد کا ریکارڈ
@Serializable
private data class TeacherAccountLink(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("is_active") val isActive: Boolean,
    val department: String
)

// استاد کی ہر مقررہ مدرسہ جماعت
private data class DashboardMadrasaAssignment(
    val department: String,
    val classId: String,
    val className: String
)

// اسکول استاد کی مقررہ جماعت
@Serializable
private data class DashboardSchoolAssignment(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("school_class_id") val schoolClassId: String
)

@Serializable
private data class DashboardSchoolClass(
    val id: String,
    @SerialName("section_id") val sectionId: String,
    @SerialName("class_name") val className: String
)

// استاد کی اپنی حاضری
@Serializable
private data class OwnTeacherAttendance(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("attendance_date") val attendanceDate: String,
    val status: String,
    val shift: String? = null
)

// ڈیش بورڈ کی اجازتوں کے لیے الگ کلاس
// UsersScreen والی UserPermissionRow سے مختلف نام ہے
@Serializable
private data class DashboardPermissionRow(
    @SerialName("permission_key")
    val permissionKey: String,
    @SerialName("is_allowed")
    val isAllowed: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TayyibiaApp()
            }
        }
    }
}

@Composable
fun TayyibiaApp() {
    var userRole by remember { mutableStateOf<String?>(null) }
    var userId by remember { mutableStateOf<String?>(null) }

    if (userRole != null && userId != null) {
        DashboardScreen(
            role = userRole!!,
            userId = userId!!,
            onLogout = {
                userRole = null
                userId = null
            }
        )
    } else {
        LoginScreen { role, id ->
            userRole = role
            userId = id
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: (String, String) -> Unit) {
    var email by remember { mutableStateOf("bsft3001@gmail.com") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            Modifier.fillMaxSize(),
            color = Cream
        ) {
            Column(
                Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "بسم الله الرحمن الرحيم",
                    color = Green,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(22.dp))

                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Green
                    ),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "دارالعلوم طیبیہ طاہریہ اکیڈمی",
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "مرکزی انتظامی نظام",
                            color = Gold,
                            fontSize = 18.sp
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "لاگ اِن",
                            color = Green,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(24.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("ای میل درج کریں") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email
                            )
                        )

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("پاس ورڈ درج کریں") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation =
                                PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password
                            )
                        )

                        Spacer(Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (email.isBlank() || password.isBlank()) {
                                    message = "ای میل اور پاس ورڈ درج کریں"
                                } else {
                                    scope.launch {
                                        loading = true
                                        message = ""

                                        try {
                                            supabase.auth.signInWith(Email) {
                                                this.email = email.trim()
                                                this.password = password
                                            }

                                            val id = supabase.auth
                                                .currentUserOrNull()?.id
                                                ?: throw Exception(
                                                    "صارف کی شناخت نہیں ملی"
                                                )

                                            val profile = supabase
                                                .from("profiles")
                                                .select {
                                                    filter {
                                                        eq("id", id)
                                                    }
                                                }
                                                .decodeSingle<LoginProfile>()

                                            if (!profile.isActive) {
                                                throw Exception(
                                                    "آپ کا اکاؤنٹ بند ہے"
                                                )
                                            }

                                            if (
                                                profile.role !in listOf(
                                                    "super_admin",
                                                    "admin",
                                                    "teacher"
                                                )
                                            ) {
                                                throw Exception(
                                                    "آپ کے اکاؤنٹ کا رول درست نہیں"
                                                )
                                            }

                                            onLoginSuccess(
                                                profile.role,
                                                profile.id
                                            )

                                        } catch (e: Exception) {
                                            message =
                                                "لاگ اِن ناکام: ${e.message}"
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                                .height(55.dp),
                            enabled = !loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Green
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text("لاگ اِن کریں", fontSize = 20.sp)
                            }
                        }

                        if (message.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                message,
                                color = Color.Red,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    "اللہ تعالیٰ ہمارے ادارے کو ترقی عطا فرمائے",
                    color = Green,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(
    role: String,
    userId: String,
    onLogout: () -> Unit
) {
    var selectedPage by remember { mutableStateOf("ڈیش بورڈ") }

    var selectedDepartment by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("") }

    var assignedMadrasaClasses by remember {
        mutableStateOf(emptyList<DashboardMadrasaAssignment>())
    }
    var assignedSchoolClass by remember {
        mutableStateOf<DashboardSchoolClass?>(null)
    }
    var selectedTeacherDepartment by remember { mutableStateOf("") }
    var selectedTeacherClass by remember { mutableStateOf("") }

    var assignmentLoading by remember { mutableStateOf(false) }
    var assignmentMessage by remember { mutableStateOf("") }

    var permissions by remember {
        mutableStateOf(emptySet<String>())
    }

    var permissionLoading by remember {
        mutableStateOf(role == "admin")
    }

    var permissionMessage by remember {
        mutableStateOf("")
    }

    var searchResults by remember {
        mutableStateOf(emptyList<StudentRecord>())
    }

    var showSearchResults by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var searchMessage by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    val isSuperAdmin = role == "super_admin"
    val isAdmin = role == "admin"
    val isTeacher = role == "teacher"

    // ایڈمن کی اجازتیں ڈیٹابیس سے حاصل کریں
    LaunchedEffect(userId, role) {
        if (isAdmin) {
            permissionLoading = true
            permissionMessage = ""

            try {
                val rows = supabase
                    .from("user_permissions")
                    .select {
                        filter {
                            eq("user_id", userId)
                            eq("is_allowed", true)
                        }
                    }
                    .decodeList<DashboardPermissionRow>()

                permissions = rows.map {
                    it.permissionKey
                }.toSet()

            } catch (e: Exception) {
                permissions = emptySet()
                permissionMessage =
                    "اجازتیں حاصل نہیں ہو سکیں: ${e.message}"
            } finally {
                permissionLoading = false
            }
        }
    }

    fun hasPermission(key: String): Boolean {
        return isSuperAdmin || permissions.contains(key)
    }

    val canViewStudents =
        hasPermission("view_students") ||
        hasPermission("manage_students")

    val canManageStudentAttendance =
        hasPermission("mark_student_attendance")

    val canViewTeachers =
        hasPermission("view_teachers") ||
        hasPermission("manage_teachers") ||
        hasPermission("mark_teacher_attendance")

    val canManageSchool =
        hasPermission("manage_school")

    // استاد کی تمام مقررہ مدرسہ جماعتیں اور الگ اسکول جماعت حاصل کریں
    LaunchedEffect(userId, role) {
        if (isTeacher) {
            assignmentLoading = true
            assignmentMessage = ""
            assignedMadrasaClasses = emptyList()
            assignedSchoolClass = null
            try {
                val teacher = supabase.from("teachers").select {
                    filter {
                        eq("user_id", userId)
                        eq("is_active", true)
                    }
                }.decodeList<TeacherAccountLink>().firstOrNull()
                    ?: throw Exception("آپ کا استاد ریکارڈ یا اکاؤنٹ لنک موجود نہیں")

                val departmentRows = supabase
                    .from("teacher_department_assignments")
                    .select {
                        filter { eq("teacher_id", teacher.id) }
                    }
                    .decodeList<TeacherDepartmentAssignment>()

                val madrasaRows = departmentRows.filter {
                    it.department != "اسکول" && !it.classId.isNullOrBlank()
                }
                if (madrasaRows.isNotEmpty()) {
                    val academyClasses = supabase
                        .from("academy_classes")
                        .select()
                        .decodeList<TeacherAcademyClass>()

                    assignedMadrasaClasses = madrasaRows.mapNotNull { row ->
                        val academyClass = academyClasses.firstOrNull {
                            it.id == row.classId && it.department == row.department
                        }
                        academyClass?.let {
                            DashboardMadrasaAssignment(
                                department = row.department,
                                classId = it.id,
                                className = it.className
                            )
                        }
                    }.distinctBy { it.department }
                }

                // اسکول کی جماعت صرف اسی وقت لوڈ ہو جب استاد کو اسکول شعبہ بھی دیا گیا ہو
                val hasSchoolAssignment = departmentRows.any {
                    it.department == "اسکول"
                }
                if (hasSchoolAssignment) {
                    val schoolAssignment = supabase
                        .from("teacher_school_class_assignments")
                        .select {
                            filter { eq("teacher_id", teacher.id) }
                        }
                        .decodeList<DashboardSchoolAssignment>()
                        .firstOrNull()

                    if (schoolAssignment != null) {
                        assignedSchoolClass = supabase
                            .from("school_classes")
                            .select {
                                filter { eq("id", schoolAssignment.schoolClassId) }
                            }
                            .decodeList<DashboardSchoolClass>()
                            .firstOrNull()
                    }
                }

                if (assignedMadrasaClasses.isEmpty() && assignedSchoolClass == null) {
                    throw Exception("آپ کو ابھی کوئی مدرسہ یا اسکول جماعت مقرر نہیں کی گئی")
                }
            } catch (e: Exception) {
                assignmentMessage = e.message ?: "استاد کی مقررہ جماعتیں حاصل نہیں ہو سکیں"
            } finally {
                assignmentLoading = false
            }
        }
    }

    fun searchAllStudents(query: String) {
        if (query.isBlank()) {
            searchMessage = "رول نمبر یا نام درج کریں"
            showSearchResults = true
            return
        }

        scope.launch {
            searching = true
            searchMessage = ""
            searchResults = emptyList()
            showSearchResults = true

            try {
                val allStudents = supabase
                    .from("students")
                    .select()
                    .decodeList<StudentRecord>()

                searchResults = allStudents.filter { student ->
                    student.fullName.contains(
                        query.trim(),
                        ignoreCase = true
                    ) ||
                    student.rollNumber.orEmpty().contains(
                        query.trim(),
                        ignoreCase = true
                    )
                }

                if (searchResults.isEmpty()) {
                    searchMessage = "کوئی طالب علم نہیں ملا"
                }

            } catch (e: Exception) {
                searchMessage = "تلاش نہیں ہو سکی: ${e.message}"
            } finally {
                searching = false
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            Modifier.fillMaxSize(),
            color = Cream
        ) {
            when (selectedPage) {

                "اسکول" -> {
                    if (canManageSchool || (isTeacher && assignedSchoolClass != null)) {
                        SchoolScreen(
                            supabase = supabase,
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "شعبہ جات" -> {
                    if (canViewStudents) {
                        DepartmentsScreen(
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            },
                            onClassSelected = { dep, cls ->
                                selectedDepartment = dep
                                selectedClass = cls
                                selectedPage = "طلبہ"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "طلبہ" -> {
                    if (canViewStudents) {
                        StudentsScreen(
                            department = selectedDepartment,
                            className = selectedClass,
                            onBack = {
                                selectedPage = "شعبہ جات"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "حاضری کے شعبہ جات" -> {
                    if (canManageStudentAttendance) {
                        DepartmentsScreen(
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            },
                            onClassSelected = { dep, cls ->
                                selectedDepartment = dep
                                selectedClass = cls
                                selectedPage = "طلبہ کی حاضری"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "طلبہ کی حاضری" -> {
                    if (canManageStudentAttendance) {
                        AttendanceScreen(
                            department = selectedDepartment,
                            className = selectedClass,
                            onBack = {
                                selectedPage =
                                    "حاضری کے شعبہ جات"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "استاد کی اپنی جماعت" -> {
                    if (assignmentLoading) {
                        Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Green)
                        }
                    } else if (
                        selectedTeacherDepartment.isBlank() ||
                        selectedTeacherClass.isBlank()
                    ) {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    } else {
                        AttendanceScreen(
                            department = selectedTeacherDepartment,
                            className = selectedTeacherClass,
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            }
                        )
                    }
                }

                "میری حاضری" -> {
                    TeacherOwnAttendanceScreen(
                        userId = userId,
                        onBack = {
                            selectedPage = "ڈیش بورڈ"
                        }
                    )
                }

                "اساتذہ کا نظام" -> {
                    if (canViewTeachers) {
                        TeacherManagementMenu(
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            },
                            onTeacherData = {
                                selectedPage = "اساتذہ کی تعداد"
                            },
                            onTeacherAttendance = {
                                selectedPage = "اساتذہ کی حاضری"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "اساتذہ کی تعداد" -> {
                    if (
                        hasPermission("view_teachers") ||
                        hasPermission("manage_teachers")
                    ) {
                        TeachersScreen(
                            onBack = {
                                selectedPage = "اساتذہ کا نظام"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "اساتذہ کی حاضری" -> {
                    if (hasPermission("mark_teacher_attendance")) {
                        TeachersScreen(
                            startWithAttendance = true,
                            onBack = {
                                selectedPage = "اساتذہ کا نظام"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "صارفین اور اجازتیں" -> {
                    if (isSuperAdmin) {
                        UsersScreen(
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                else -> {
                    Column(
                        Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Green
                            ),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "دارالعلوم طیبیہ طاہریہ اکیڈمی",
                                    color = Color.White,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(10.dp))

                                Text(
                                    when {
                                        isSuperAdmin ->
                                            "سپر ایڈمن ڈیش بورڈ"
                                        isAdmin ->
                                            "ایڈمن ڈیش بورڈ"
                                        else ->
                                            "استاد کا ڈیش بورڈ"
                                    },
                                    color = Gold,
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Text(
                            "ڈیش بورڈ",
                            color = Green,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(20.dp))

                        if (isTeacher) {

                            if (assignmentLoading) {
                                CircularProgressIndicator(color = Green)
                            } else if (assignmentMessage.isNotBlank()) {
                                Text(
                                    assignmentMessage,
                                    color = Color.Red,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                if (assignedMadrasaClasses.isNotEmpty()) {
                                    Text(
                                        "مدرسے کی مقررہ جماعتیں",
                                        color = Green,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp
                                    )
                                    assignedMadrasaClasses.forEach { assignment ->
                                        DashboardCard(
                                            "${assignment.department} — ${assignment.className}",
                                            "اس مقررہ مدرسہ جماعت کے طلبہ کی حاضری"
                                        ) {
                                            selectedTeacherDepartment = assignment.department
                                            selectedTeacherClass = assignment.className
                                            selectedPage = "استاد کی اپنی جماعت"
                                        }
                                    }
                                }

                                if (assignedSchoolClass != null) {
                                    DashboardCard(
                                        "میری اسکول جماعت کی حاضری",
                                        "صرف اپنی مقررہ اسکول جماعت کے طلبہ کی حاضری"
                                    ) {
                                        selectedPage = "اسکول"
                                    }
                                }
                            }

                            DashboardCard(
                                "میری حاضری",
                                "اپنی استاد والی حاضری دیکھیں"
                            ) {
                                selectedPage = "میری حاضری"
                            }
                        } else if (permissionLoading) {

                            CircularProgressIndicator(color = Green)

                            Text(
                                "آپ کی اجازتیں حاصل کی جا رہی ہیں",
                                color = Green
                            )

                        } else {

                            if (permissionMessage.isNotBlank()) {
                                Text(
                                    permissionMessage,
                                    color = Color.Red,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (canViewStudents) {
                                DashboardCard(
                                    "طلبہ کا ریکارڈ",
                                    "شعبہ اور جماعت کے مطابق طلبہ"
                                ) {
                                    selectedPage = "شعبہ جات"
                                }
                            }

                            if (canManageStudentAttendance) {
                                DashboardCard(
                                    "طلبہ کی حاضری",
                                    "طلبہ کی حاضری کا نظام"
                                ) {
                                    selectedPage = "حاضری کے شعبہ جات"
                                }
                            }

                            if (canViewTeachers) {
                                DashboardCard(
                                    "اساتذہ کا نظام",
                                    "اساتذہ کا ریکارڈ اور حاضری"
                                ) {
                                    selectedPage = "اساتذہ کا نظام"
                                }
                            }

                            if (canManageSchool) {
                                DashboardCard(
                                    "اسکول",
                                    "فاؤنڈیشن، پرائمری اور سیکنڈری کا نظام"
                                ) {
                                    selectedPage = "اسکول"
                                }
                            }

                            if (isSuperAdmin) {
                                DashboardCard(
                                    "صارفین اور اجازتیں",
                                    "اکاؤنٹس اور اختیارات کا انتظام"
                                ) {
                                    selectedPage = "صارفین اور اجازتیں"
                                }
                            }

                            if (
                                !isSuperAdmin &&
                                permissions.isEmpty() &&
                                permissionMessage.isBlank()
                            ) {
                                Text(
                                    "مرکزی منتظم نے ابھی آپ کو کوئی اجازت نہیں دی۔",
                                    color = Color.Red,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (!isTeacher && !permissionLoading) {
                            Spacer(Modifier.height(20.dp))

                            if (isSuperAdmin || canViewStudents) {
                                Text(
                                    "طالب علم تلاش کریں",
                                    color = Green,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                OutlinedTextField(
                                    value = searchText,
                                    onValueChange = {
                                        searchText = it
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = {
                                        Text("رول نمبر یا طالب علم کا نام")
                                    },
                                    singleLine = true
                                )

                                Button(
                                    onClick = {
                                        searchAllStudents(searchText)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Green
                                    )
                                ) {
                                    Text("تلاش کریں")
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("لاگ آؤٹ کریں", color = Green)
                        }
                    }
                }
            }
        }
    }

    // طالب علم کی تلاش کے نتائج
    if (showSearchResults) {
        AlertDialog(
            onDismissRequest = {
                showSearchResults = false
            },
            title = {
                Text("طالب علم کی تلاش")
            },
            text = {
                Column(
                    Modifier.heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (searching) {
                        CircularProgressIndicator(
                            color = Green,
                            modifier = Modifier.align(
                                Alignment.CenterHorizontally
                            )
                        )
                    }

                    if (searchMessage.isNotEmpty()) {
                        Text(searchMessage, color = Color.Red)
                    }

                    searchResults.forEach { student ->
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clickable {
                                    selectedDepartment =
                                        student.department.orEmpty()

                                    selectedClass =
                                        student.className.orEmpty()

                                    selectedPage = "طلبہ"
                                    showSearchResults = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    student.fullName,
                                    color = Green,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )

                                Text(
                                    "رول نمبر: ${student.rollNumber.orEmpty()}"
                                )

                                Text(
                                    "شعبہ: ${student.department.orEmpty()}"
                                )

                                Text(
                                    "جماعت: ${student.className.orEmpty()}"
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSearchResults = false
                    }
                ) {
                    Text("بند کریں")
                }
            }
        )
    }
}

@Composable
fun TeacherOwnAttendanceScreen(
    userId: String,
    onBack: () -> Unit
) {
    var rows by remember {
        mutableStateOf(emptyList<OwnTeacherAttendance>())
    }

    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(userId) {
        loading = true

        try {
            val teacher = supabase.from("teachers").select {
                filter {
                    eq("user_id", userId)
                    eq("is_active", true)
                }
            }.decodeList<TeacherAccountLink>().firstOrNull()
                ?: throw Exception("استاد کا ریکارڈ نہیں ملا")

            rows = supabase.from("teacher_attendance").select {
                filter {
                    eq("teacher_id", teacher.id)
                }
            }.decodeList<OwnTeacherAttendance>()
                .sortedByDescending { it.attendanceDate }

        } catch (e: Exception) {
            message = "حاضری حاصل نہیں ہوئی: ${e.message}"
        }

        loading = false
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Column(
            Modifier.fillMaxSize().padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("واپس", color = Green)
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "میری حاضری",
                    color = Green,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "یہ صرف دیکھنے کے لیے ہے؛ استاد اپنی حاضری تبدیل نہیں کر سکتا۔",
                color = Color.Red
            )

            if (loading) {
                CircularProgressIndicator(
                    color = Green,
                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    )
                )
            }

            if (message.isNotBlank()) {
                Text(message, color = Color.Red)
            }

            rows.forEach { row ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(row.attendanceDate)
                        Text(row.shift ?: "شفٹ درج نہیں")
                        Text(
                            row.status,
                            color = Green,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (!loading && rows.isEmpty() && message.isBlank()) {
                Text("ابھی آپ کی حاضری درج نہیں ہوئی۔")
            }
        }
    }
}

@Composable
fun AccessDeniedScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "آپ کو اس حصے تک رسائی کی اجازت نہیں",
            color = Green,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = Green
            )
        ) {
            Text("واپس جائیں")
        }
    }
}

@Composable
fun DashboardCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth()
            .padding(vertical = 7.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                title,
                color = Green,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                subtitle,
                color = Color.DarkGray,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun TeacherManagementMenu(
    onTeacherData: () -> Unit,
    onTeacherAttendance: () -> Unit,
    onBack: () -> Unit
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("واپس", color = Green)
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "اساتذہ کا نظام",
                    color = Green,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(30.dp))

            DashboardCard(
                "اساتذہ کا ڈیٹا",
                "اساتذہ کی فہرست اور ریکارڈ",
                onTeacherData
            )

            DashboardCard(
                "اساتذہ کی حاضری",
                "اساتذہ کی حاضری کا انتظام",
                onTeacherAttendance
            )
        }
    }
}
