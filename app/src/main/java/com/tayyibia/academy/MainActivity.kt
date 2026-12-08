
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

@Serializable
data class LoginProfile(
    val id: String,
    @SerialName("full_name")
    val fullName: String,
    val role: String,
    @SerialName("is_active")
    val isActive: Boolean
)

@Serializable
data class UserPermissionRow(
    @SerialName("user_id")
    val userId: String,
    @SerialName("permission_key")
    val permissionKey: String,
    @SerialName("is_allowed")
    val isAllowed: Boolean
)

@Serializable
private data class TeacherAccountLink(
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("is_active")
    val isActive: Boolean,
    val department: String
)

@Serializable
private data class OwnTeacherAttendance(
    @SerialName("teacher_id")
    val teacherId: String,
    @SerialName("attendance_date")
    val attendanceDate: String,
    val status: String,
    val shift: String? = null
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(Modifier.fillMaxSize(), color = Cream) {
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
                    colors = CardDefaults.cardColors(containerColor = Green),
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
                        Text("مرکزی انتظامی نظام", color = Gold, fontSize = 18.sp)
                    }
                }

                Spacer(Modifier.height(28.dp))

                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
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
                            visualTransformation = PasswordVisualTransformation(),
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

                                            val id = supabase.auth.currentUserOrNull()?.id
                                                ?: throw Exception("صارف کی شناخت نہیں ملی")

                                            val profile = supabase.from("profiles").select {
                                                filter { eq("id", id) }
                                            }.decodeSingle<LoginProfile>()

                                            if (!profile.isActive) {
                                                throw Exception("آپ کا اکاؤنٹ بند ہے")
                                            }

                                            if (profile.role !in listOf(
                                                    "super_admin",
                                                    "admin",
                                                    "teacher"
                                                )
                                            ) {
                                                throw Exception("آپ کے اکاؤنٹ کا رول درست نہیں")
                                            }

                                            onLoginSuccess(profile.role, profile.id)

                                        } catch (e: Exception) {
                                            message = "لاگ اِن ناکام: ${e.message}"
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(55.dp),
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

    var assignedDepartment by remember { mutableStateOf("") }
    var assignedClass by remember { mutableStateOf("") }
    var assignmentLoading by remember { mutableStateOf(false) }
    var assignmentMessage by remember { mutableStateOf("") }

    var userPermissions by remember {
        mutableStateOf<Set<String>>(emptySet())
    }
    var permissionsLoading by remember { mutableStateOf(false) }
    var permissionsError by remember { mutableStateOf("") }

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

    fun hasPermission(key: String): Boolean {
        return isSuperAdmin || key in userPermissions
    }

    val canManageStudents =
        hasPermission("manage_students")

    val canViewStudents =
        canManageStudents || hasPermission("view_students")

    val canMarkStudentAttendance =
        hasPermission("mark_student_attendance")

    val canManageTeachers =
        hasPermission("manage_teachers")

    val canViewTeachers =
        canManageTeachers || hasPermission("view_teachers")

    val canMarkTeacherAttendance =
        hasPermission("mark_teacher_attendance")

    val canViewReports =
        hasPermission("view_reports")

    val canManageSchool =
        hasPermission("manage_school")

    LaunchedEffect(userId, role) {
        userPermissions = emptySet()
        permissionsError = ""

        if (isAdmin) {
            permissionsLoading = true

            try {
                val rows = supabase.from("user_permissions").select {
                    filter {
                        eq("user_id", userId)
                        eq("is_allowed", true)
                    }
                }.decodeList<UserPermissionRow>()

                userPermissions = rows
                    .filter { it.isAllowed }
                    .map { it.permissionKey }
                    .toSet()

            } catch (e: Exception) {
                userPermissions = emptySet()
                permissionsError =
                    "اجازتیں حاصل نہیں ہو سکیں: ${e.message}"
            } finally {
                permissionsLoading = false
            }
        }
    }

    LaunchedEffect(userId, role) {
        if (isTeacher) {
            assignmentLoading = true
            assignmentMessage = ""

            try {
                val teacher = supabase.from("teachers").select {
                    filter {
                        eq("user_id", userId)
                        eq("is_active", true)
                    }
                }.decodeList<TeacherAccountLink>().firstOrNull()
                    ?: throw Exception("آپ کا استاد ریکارڈ یا اکاؤنٹ لنک موجود نہیں")

                val assignment = supabase.from("teacher_class_assignments").select {
                    filter { eq("teacher_id", teacher.id) }
                }.decodeList<TeacherClassAssignment>().firstOrNull()
                    ?: throw Exception("آپ کو ابھی کوئی جماعت مقرر نہیں کی گئی")

                val academyClass = supabase.from("academy_classes").select {
                    filter { eq("id", assignment.classId) }
                }.decodeList<TeacherAcademyClass>().firstOrNull()
                    ?: throw Exception("آپ کی مقررہ جماعت نہیں ملی")

                assignedDepartment = academyClass.department
                assignedClass = academyClass.className

            } catch (e: Exception) {
                assignmentMessage = e.message
                    ?: "استاد کی جماعت حاصل نہیں ہو سکی"
            }

            assignmentLoading = false
        }
    }

    fun openPage(page: String) {
        val allowed = when (page) {
            "شعبہ جات", "طلبہ" -> canManageStudents
            "حاضری کے شعبہ جات", "طلبہ کی حاضری" ->
                canMarkStudentAttendance
            "اساتذہ کا نظام", "اساتذہ کی تعداد" ->
                canManageTeachers || canViewTeachers
            "اساتذہ کی حاضری" -> canMarkTeacherAttendance
            "اسکول" -> canManageSchool
            "صارفین اور اجازتیں" -> isSuperAdmin
            "استاد کی اپنی جماعت", "میری حاضری" -> isTeacher
            else -> true
        }

        if (allowed) {
            selectedPage = page
        } else {
            selectedPage = "رسائی بند"
        }
    }

    fun searchAllStudents(query: String) {
        if (!canViewStudents) {
            searchMessage = "آپ کو طلبہ کا ریکارڈ دیکھنے کی اجازت نہیں"
            showSearchResults = true
            return
        }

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
                val allStudents = supabase.from("students")
                    .select()
                    .decodeList<StudentRecord>()

                searchResults = allStudents.filter { student ->
                    student.fullName.contains(
                        query.trim(),
                        ignoreCase = true
                    ) || student.rollNumber.orEmpty().contains(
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

                "رسائی بند" -> AccessDeniedScreen {
                    selectedPage = "ڈیش بورڈ"
                }

                "اسکول" -> {
                    if (canManageSchool) {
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
                    if (canManageStudents) {
                        DepartmentsScreen(
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            },
                            onClassSelected = { dep, cls ->
                                selectedDepartment = dep
                                selectedClass = cls
                                openPage("طلبہ")
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "طلبہ" -> {
                    if (canManageStudents) {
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
                    if (canMarkStudentAttendance) {
                        DepartmentsScreen(
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            },
                            onClassSelected = { dep, cls ->
                                selectedDepartment = dep
                                selectedClass = cls
                                openPage("طلبہ کی حاضری")
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "طلبہ کی حاضری" -> {
                    if (canMarkStudentAttendance) {
                        AttendanceScreen(
                            department = selectedDepartment,
                            className = selectedClass,
                            onBack = {
                                selectedPage = "حاضری کے شعبہ جات"
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "استاد کی اپنی جماعت" -> {
                    if (isTeacher) {
                        if (assignmentLoading) {
                            Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Green)
                            }
                        } else if (
                            assignedDepartment.isBlank() ||
                            assignedClass.isBlank()
                        ) {
                            AccessDeniedScreen {
                                selectedPage = "ڈیش بورڈ"
                            }
                        } else {
                            AttendanceScreen(
                                department = assignedDepartment,
                                className = assignedClass,
                                onBack = {
                                    selectedPage = "ڈیش بورڈ"
                                }
                            )
                        }
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "میری حاضری" -> {
                    if (isTeacher) {
                        TeacherOwnAttendanceScreen(
                            userId = userId,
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

                "اساتذہ کا نظام" -> {
                    if (canManageTeachers || canViewTeachers ||
                        canMarkTeacherAttendance
                    ) {
                        TeacherManagementMenu(
                            showTeacherData = canManageTeachers,
                            showTeacherAttendance = canMarkTeacherAttendance,
                            onBack = {
                                selectedPage = "ڈیش بورڈ"
                            },
                            onTeacherData = {
                                openPage("اساتذہ کی تعداد")
                            },
                            onTeacherAttendance = {
                                openPage("اساتذہ کی حاضری")
                            }
                        )
                    } else {
                        AccessDeniedScreen {
                            selectedPage = "ڈیش بورڈ"
                        }
                    }
                }

                "اساتذہ کی تعداد" -> {
                    if (canManageTeachers) {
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
                    if (canMarkTeacherAttendance) {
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
                                        isSuperAdmin -> "سپر ایڈمن ڈیش بورڈ"
                                        isAdmin -> "ایڈمن ڈیش بورڈ"
                                        else -> "استاد کا ڈیش بورڈ"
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

                        if (isAdmin && permissionsLoading) {
                            CircularProgressIndicator(color = Green)
                            Text("اجازتیں حاصل کی جا رہی ہیں...")
                        } else if (
                            isAdmin && permissionsError.isNotBlank()
                        ) {
                            Text(
                                permissionsError,
                                color = Color.Red,
                                textAlign = TextAlign.Center
                            )

                            Button(
                                onClick = {
                                    scope.launch {
                                        permissionsLoading = true
                                        permissionsError = ""
                                        try {
                                            val rows = supabase
                                                .from("user_permissions")
                                                .select {
                                                    filter {
                                                        eq("user_id", userId)
                                                        eq("is_allowed", true)
                                                    }
                                                }
                                                .decodeList<UserPermissionRow>()

                                            userPermissions = rows
                                                .filter { it.isAllowed }
                                                .map { it.permissionKey }
                                                .toSet()
                                        } catch (e: Exception) {
                                            permissionsError =
                                                "اجازتیں حاصل نہیں ہو سکیں: ${e.message}"
                                        } finally {
                                            permissionsLoading = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Green
                                )
                            ) {
                                Text("دوبارہ کوشش کریں")
                            }
                        } else if (isTeacher) {

                            if (assignmentMessage.isNotBlank()) {
                                Text(
                                    assignmentMessage,
                                    color = Color.Red,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Text(
                                    "مقررہ جماعت: ${
                                        if (assignedClass.isBlank()) {
                                            "لوڈ ہو رہی ہے..."
                                        } else {
                                            assignedClass
                                        }
                                    }",
                                    color = Green,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            DashboardCard(
                                "میری جماعت کی حاضری",
                                "اپنی مقررہ جماعت کے طلبہ کی حاضری"
                            ) {
                                openPage("استاد کی اپنی جماعت")
                            }

                            DashboardCard(
                                "میری حاضری",
                                "اپنی استاد والی حاضری دیکھیں"
                            ) {
                                openPage("میری حاضری")
                            }

                        } else if (isSuperAdmin || isAdmin) {

                            if (canManageStudents) {
                                DashboardCard(
                                    "طلبہ کا ریکارڈ",
                                    "شعبہ اور جماعت کے مطابق طلبہ"
                                ) {
                                    openPage("شعبہ جات")
                                }
                            }

                            if (canMarkStudentAttendance) {
                                DashboardCard(
                                    "طلبہ کی حاضری",
                                    "طلبہ کی حاضری کا نظام"
                                ) {
                                    openPage("حاضری کے شعبہ جات")
                                }
                            }

                            if (
                                canManageTeachers ||
                                canViewTeachers ||
                                canMarkTeacherAttendance
                            ) {
                                DashboardCard(
                                    "اساتذہ کا نظام",
                                    "اساتذہ کا ریکارڈ اور حاضری"
                                ) {
                                    openPage("اساتذہ کا نظام")
                                }
                            }

                            if (canManageSchool) {
                                DashboardCard(
                                    "اسکول",
                                    "فاؤنڈیشن، پرائمری اور سیکنڈری کا نظام"
                                ) {
                                    openPage("اسکول")
                                }
                            }

                            if (canViewReports) {
                                DashboardCard(
                                    "رپورٹس",
                                    "ادارے کی رپورٹس اور کارکردگی"
                                ) {
                                    openPage("رپورٹس")
                                }
                            }

                            if (isSuperAdmin) {
                                DashboardCard(
                                    "صارفین اور اجازتیں",
                                    "اکاؤنٹس اور اختیارات کا انتظام"
                                ) {
                                    openPage("صارفین اور اجازتیں")
                                }
                            }

                            val hasAnyAccess =
                                canManageStudents ||
                                canMarkStudentAttendance ||
                                canManageTeachers ||
                                canViewTeachers ||
                                canMarkTeacherAttendance ||
                                canManageSchool ||
                                canViewReports

                            if (!isSuperAdmin && !hasAnyAccess) {
                                Text(
                                    "آپ کو ابھی کوئی انتظامی اجازت نہیں دی گئی۔ مرکزی منتظم سے رابطہ کریں۔",
                                    color = Color.Red,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (!isTeacher && canViewStudents) {
                            Spacer(Modifier.height(20.dp))

                            Text(
                                "طالب علم تلاش کریں",
                                color = Green,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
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
                            modifier = Modifier.align(Alignment.CenterHorizontally)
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
                                    if (canManageStudents) {
                                        selectedDepartment =
                                            student.department.orEmpty()
                                        selectedClass =
                                            student.className.orEmpty()
                                        selectedPage = "طلبہ"
                                    } else {
                                        searchMessage =
                                            "آپ کو طالب علم کے مکمل ریکارڈ میں داخل ہونے کی اجازت نہیں"
                                    }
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
                                Text("رول نمبر: ${student.rollNumber.orEmpty()}")
                                Text("شعبہ: ${student.department.orEmpty()}")
                                Text("جماعت: ${student.className.orEmpty()}")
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
                filter { eq("teacher_id", teacher.id) }
            }.decodeList<OwnTeacherAttendance>()
                .sortedByDescending { it.attendanceDate }

        } catch (e: Exception) {
            message = "حاضری حاصل نہیں ہوئی: ${e.message}"
        }

        loading = false
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.align(Alignment.CenterHorizontally)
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
            colors = ButtonDefaults.buttonColors(containerColor = Green)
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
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

            Text(subtitle, color = Color.DarkGray, fontSize = 16.sp)
        }
    }
}

@Composable
fun TeacherManagementMenu(
    showTeacherData: Boolean,
    showTeacherAttendance: Boolean,
    onTeacherData: () -> Unit,
    onTeacherAttendance: () -> Unit,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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

            if (showTeacherData) {
                DashboardCard(
                    "اساتذہ کا ڈیٹا",
                    "اساتذہ کی فہرست اور ریکارڈ",
                    onTeacherData
                )
            }

            if (showTeacherAttendance) {
                DashboardCard(
                    "اساتذہ کی حاضری",
                    "اساتذہ کی حاضری کا انتظام",
                    onTeacherAttendance
                )
            }

            if (!showTeacherData && !showTeacherAttendance) {
                Text(
                    "آپ کو اس حصے کی اجازت نہیں",
                    color = Color.Red
                )
            }
        }
    }
}
