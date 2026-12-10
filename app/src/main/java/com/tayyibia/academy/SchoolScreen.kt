
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth

private val SchoolGreen = Color(0xFF00543F)
private val SchoolCream = Color(0xFFFFF8E7)

@Serializable
data class SchoolSection(
    val id: String,
    @SerialName("section_name")
    val sectionName: String
)

@Serializable
data class SchoolClass(
    val id: String,
    @SerialName("section_id")
    val sectionId: String,
    @SerialName("class_name")
    val className: String
)

@Serializable
data class SchoolClassInsert(
    @SerialName("section_id")
    val sectionId: String,
    @SerialName("class_name")
    val className: String
)

@Serializable
data class SchoolStudentRow(
    val id: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("roll_number")
    val rollNumber: String? = null,
    @SerialName("school_class_id")
    val schoolClassId: String? = null
)

@Serializable
data class SchoolStudentInsert(
    @SerialName("full_name") val fullName: String,
    @SerialName("father_name") val fatherName: String,
    @SerialName("phone") val phone: String? = null,
    @SerialName("roll_number") val rollNumber: String,
    @SerialName("department") val department: String = "اسکول",
    @SerialName("class_name") val className: String,
    @SerialName("school_class") val schoolClass: String,
    @SerialName("school_class_id") val schoolClassId: String,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
private data class SchoolStudentId(
    val id: String
)

@Serializable
data class SchoolAttendanceRow(
    val id: String? = null,
    @SerialName("student_id")
    val studentId: String,
    @SerialName("attendance_date")
    val attendanceDate: String,
    val status: String,
    @SerialName("marked_by")
    val markedBy: String? = null
)

@Serializable
data class SchoolAttendanceInsert(
    @SerialName("student_id")
    val studentId: String,
    @SerialName("attendance_date")
    val attendanceDate: String,
    val status: String,
    @SerialName("marked_by")
    val markedBy: String
)

@Serializable
private data class SchoolAssignmentTeacher(
    val id: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("user_id")
    val userId: String? = null,
    @SerialName("is_active")
    val isActive: Boolean = true,
    val department: String = ""
)

@Serializable
private data class SchoolAssignmentRow(
    val id: String,
    @SerialName("teacher_id")
    val teacherId: String,
    @SerialName("school_class_id")
    val schoolClassId: String
)

@Serializable
private data class SchoolAssignmentInsert(
    @SerialName("teacher_id")
    val teacherId: String,
    @SerialName("school_class_id")
    val schoolClassId: String,
    @SerialName("assigned_by")
    val assignedBy: String
)

private val schoolMonths = listOf(
    "جنوری", "فروری", "مارچ", "اپریل",
    "مئی", "جون", "جولائی", "اگست",
    "ستمبر", "اکتوبر", "نومبر", "دسمبر"
)

private val schoolYears = (2026..2040).toList()
@Serializable
private data class SchoolProfile(
    val id: String,
    val role: String,
    @SerialName("is_active")
    val isActive: Boolean = true
)

@Serializable
private data class SchoolPermission(
    @SerialName("permission_key")
    val permissionKey: String,
    @SerialName("is_allowed")
    val isAllowed: Boolean
)

@Composable
fun SchoolScreen(
    supabase: SupabaseClient,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var sections by remember { mutableStateOf(emptyList<SchoolSection>()) }
    var classes by remember { mutableStateOf(emptyList<SchoolClass>()) }
    var students by remember { mutableStateOf(emptyList<SchoolStudentRow>()) }
    var attendance by remember { mutableStateOf(emptyList<SchoolAttendanceRow>()) }

    var selectedSection by remember { mutableStateOf<SchoolSection?>(null) }
    var selectedClass by remember { mutableStateOf<SchoolClass?>(null) }

    var role by remember { mutableStateOf("") }
    var canManage by remember { mutableStateOf(false) }
    var canMark by remember { mutableStateOf(false) }

    var selectedYear by remember { mutableIntStateOf(LocalDate.now().year.coerceIn(2026, 2040)) }
    var selectedMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth) }

    var attendanceMarks by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    var showYearMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showDayMenu by remember { mutableStateOf(false) }

    var attendanceMode by remember { mutableStateOf(false) }
    var reportMode by remember { mutableStateOf(false) }

    var showTeacherAssignment by remember { mutableStateOf(false) }
    var showAddStudent by remember { mutableStateOf(false) }
    var newStudentName by remember { mutableStateOf("") }
    var newStudentFather by remember { mutableStateOf("") }
    var newStudentPhone by remember { mutableStateOf("") }
    var newStudentRoll by remember { mutableStateOf("") }

    val selectedDate = runCatching {
        LocalDate.of(selectedYear, selectedMonth, selectedDay).toString()
    }.getOrDefault(LocalDate.of(selectedYear, selectedMonth, 1).toString())

    suspend fun loadUserAccess() {
        val uid = supabase.auth.currentUserOrNull()?.id
            ?: throw Exception("دوبارہ لاگ اِن کریں")

        val profile = supabase.from("profiles")
            .select {
                filter { eq("id", uid) }
            }
            .decodeList<SchoolProfile>()
            .firstOrNull() ?: throw Exception("صارف کا پروفائل نہیں ملا")

        if (!profile.isActive) throw Exception("آپ کا اکاؤنٹ غیر فعال ہے")

        role = profile.role

        val permissions = supabase.from("user_permissions")
            .select {
                filter {
                    eq("user_id", uid)
                    eq("is_allowed", true)
                }
            }
            .decodeList<SchoolPermission>()

        canManage = role == "super_admin" ||
            (role == "admin" && permissions.any {
                it.permissionKey == "manage_school"
            })

        canMark = role == "super_admin" ||
            canManage ||
            (role == "teacher" && permissions.any {
                it.permissionKey == "mark_school_attendance"
            })
    }

    suspend fun loadSchoolData() {
        loading = true
        try {
            loadUserAccess()

            sections = supabase.from("school_sections")
                .select()
                .decodeList<SchoolSection>()

            classes = supabase.from("school_classes")
                .select()
                .decodeList<SchoolClass>()

            if (role == "teacher") {
                if (!canMark) throw Exception("آپ کو اسکول حاضری کی اجازت نہیں")

                val uid = supabase.auth.currentUserOrNull()?.id
                    ?: throw Exception("لاگ اِن صارف نہیں ملا")

                val teacher = supabase.from("teachers")
                    .select {
                        filter {
                            eq("user_id", uid)
                            eq("is_active", true)
                        }
                    }
                    .decodeList<SchoolAssignmentTeacher>()
                    .firstOrNull() ?: throw Exception("استاد کا ریکارڈ نہیں ملا")

                if (teacher.department != "اسکول") {
                    throw Exception("یہ سہولت صرف اسکول کے استاد کے لیے ہے")
                }

                val assignment = supabase.from("teacher_school_class_assignments")
                    .select {
                        filter { eq("teacher_id", teacher.id) }
                    }
                    .decodeList<SchoolAssignmentRow>()
                    .firstOrNull() ?: throw Exception("آپ کو کوئی اسکول جماعت مقرر نہیں")

                selectedClass = classes.firstOrNull {
                    it.id == assignment.schoolClassId
                } ?: throw Exception("مقررہ جماعت دستیاب نہیں")

                selectedSection = sections.firstOrNull {
                    it.id == selectedClass?.sectionId
                }
            }
        } catch (e: Exception) {
            message = e.message ?: "ڈیٹا حاصل نہیں ہو سکا"
        } finally {
            loading = false
        }
    }

    suspend fun loadAttendance() {
        val firstDay = YearMonth.of(selectedYear, selectedMonth).atDay(1)
        val lastDay = YearMonth.of(selectedYear, selectedMonth).atEndOfMonth()

        attendance = supabase.from("school_student_attendance")
            .select {
                filter {
                    gte("attendance_date", firstDay.toString())
                    lte("attendance_date", lastDay.toString())
                }
            }
            .decodeList<SchoolAttendanceRow>()
            .filter { record ->
                students.any { it.id == record.studentId }
            }

        attendanceMarks = emptyMap()
    }

    suspend fun loadClassData(classId: String) {
        loading = true
        try {
            students = supabase.from("students")
                .select {
                    filter { eq("school_class_id", classId) }
                }
                .decodeList<SchoolStudentRow>()

            loadAttendance()
        } catch (e: Exception) {
            message = "طلبہ کا ریکارڈ حاصل نہیں ہوا: ${e.message}"
        } finally {
            loading = false
        }
    }


    LaunchedEffect(Unit) {
        loadSchoolData()
    }

    LaunchedEffect(selectedYear, selectedMonth, selectedDay, selectedClass?.id) {
        if (selectedClass != null && students.isNotEmpty()) {
            runCatching { loadAttendance() }
                .onFailure { message = "حاضری حاصل نہیں ہوئی: ${it.message}" }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = SchoolCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = {
                            when {
                                reportMode -> reportMode = false
                                attendanceMode -> attendanceMode = false
                                role == "teacher" -> onBack()
                                selectedClass != null -> {
                                    selectedClass = null
                                    students = emptyList()
                                }
                                selectedSection != null -> selectedSection = null
                                else -> onBack()
                            }
                        }
                    ) {
                        Text("واپس", color = SchoolGreen)
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        if (reportMode) "ماہانہ رپورٹ"
                        else if (attendanceMode) "اسکول کی حاضری"
                        else selectedClass?.className ?: "اسکول",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )
                }

                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = SchoolGreen
                    )
                }

                if (message.isNotBlank()) {
                    Text(message, color = Color.Red)
                    TextButton(onClick = { message = "" }) {
                        Text("پیغام بند کریں")
                    }
                }

                // سال اور مہینہ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { showYearMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("سال: $selectedYear")
                        }
                        DropdownMenu(
                            expanded = showYearMenu,
                            onDismissRequest = { showYearMenu = false }
                        ) {
                            schoolYears.forEach { year ->
                                DropdownMenuItem(
                                    text = { Text(year.toString()) },
                                    onClick = {
                                        selectedYear = year
                                        selectedDay = 1
                                        showYearMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { showMonthMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(schoolMonths[selectedMonth - 1])
                        }
                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false }
                        ) {
                            schoolMonths.forEachIndexed { index, month ->
                                DropdownMenuItem(
                                    text = { Text(month) },
                                    onClick = {
                                        selectedMonth = index + 1
                                        selectedDay = 1
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Box {
                    OutlinedButton(
                        onClick = { showDayMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تاریخ: $selectedDate")
                    }

                    DropdownMenu(
                        expanded = showDayMenu,
                        onDismissRequest = { showDayMenu = false }
                    ) {
                        (1..YearMonth.of(selectedYear, selectedMonth).lengthOfMonth())
                            .forEach { day ->
                                DropdownMenuItem(
                                    text = { Text(day.toString()) },
                                    onClick = {
                                        selectedDay = day
                                        showDayMenu = false
                                    }
                                )
                            }
                    }
                }

                if (selectedClass == null && role != "teacher" && selectedSection == null) {
                    if (canManage) {
                        Button(
                            onClick = { showTeacherAssignment = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreen)
                        ) {
                            Text("استاد کو اسکول جماعت مقرر کریں")
                        }
                    }

                    LazyColumn(Modifier.weight(1f)) {
                        items(sections, key = { it.id }) { section ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clickable { selectedSection = section },
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Text(
                                    section.sectionName,
                                    modifier = Modifier.padding(18.dp),
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolGreen
                                )
                            }
                        }
                    }
                } else if (selectedClass == null && role != "teacher") {
                    val sectionClasses = classes.filter { it.sectionId == selectedSection?.id }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            selectedSection?.sectionName ?: "شعبہ",
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreen
                        )
                        TextButton(onClick = { selectedSection = null }) { Text("شعبہ جات") }
                    }
                    LazyColumn(Modifier.weight(1f)) {
                        items(sectionClasses, key = { it.id }) { schoolClass ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clickable {
                                        selectedClass = schoolClass
                                        scope.launch { loadClassData(schoolClass.id) }
                                    },
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Text(
                                    schoolClass.className,
                                    modifier = Modifier.padding(18.dp),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (selectedClass == null) {
                    Text("آپ کی مقررہ جماعت دستیاب نہیں")
                } else {
                    Text(
                        "جماعت: ${selectedClass!!.className}",
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )

                    if (canManage && !attendanceMode && !reportMode) {
                        Button(
                            onClick = {
                                newStudentName = ""
                                newStudentFather = ""
                                newStudentPhone = ""
                                newStudentRoll = ""
                                showAddStudent = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreen)
                        ) { Text("＋ نیا طالب علم شامل کریں") }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                attendanceMode = true
                                reportMode = false
                                scope.launch {
                                    loadClassData(selectedClass!!.id)
                                }
                            },
                            enabled = canMark,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("حاضری")
                        }

                        OutlinedButton(
                            onClick = {
                                reportMode = true
                                attendanceMode = false
                                scope.launch {
                                    loadClassData(selectedClass!!.id)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ماہانہ رپورٹ")
                        }
                    }

                    if (reportMode) {
                        val monthRecords = attendance.filter {
                            it.attendanceDate.startsWith(
                                "%04d-%02d".format(selectedYear, selectedMonth)
                            )
                        }

                        LazyColumn(Modifier.weight(1f)) {
                            items(students, key = { it.id }) { student ->
                                val records = monthRecords.filter {
                                    it.studentId == student.id
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            student.fullName,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("رول نمبر: ${student.rollNumber ?: "درج نہیں"}")
                                        Text("حاضر: ${records.count { it.status == "حاضر" }}")
                                        Text("غیر حاضر: ${records.count { it.status == "غیر حاضر" }}")
                                        Text("چھٹی: ${records.count { it.status == "چھٹی" }}")
                                    }
                                }
                            }
                        }
                    } else {
                        Text("منتخب تاریخ: $selectedDate")
                        Text(
                            "محفوظ شدہ حاضری تبدیل نہیں ہو سکتی۔",
                            color = Color.Red
                        )

                        LazyColumn(Modifier.weight(1f)) {
                            items(students, key = { it.id }) { student ->
                                val saved = attendance.firstOrNull {
                                    it.studentId == student.id &&
                                        it.attendanceDate == selectedDate
                                }

                                val chosen = saved?.status ?: attendanceMarks[student.id]

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            student.fullName,
                                            fontWeight = FontWeight.Bold,
                                            color = SchoolGreen
                                        )
                                        Text("رول نمبر: ${student.rollNumber ?: "درج نہیں"}")

                                        if (saved != null) {
                                            Text("محفوظ شدہ حاضری: ${saved.status}")
                                        } else if (canMark) {
                                            Row {
                                                listOf("حاضر", "غیر حاضر", "چھٹی")
                                                    .forEach { status ->
                                                        FilterChip(
                                                            selected = chosen == status,
                                                            onClick = {
                                                                attendanceMarks = attendanceMarks + (student.id to status)
                                                            },
                                                            label = { Text(status) }
                                                        )
                                                    }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    saving = true
                                    message = ""
                                    try {
                                        val markerId = supabase.auth.currentUserOrNull()?.id
                                            ?: throw Exception("دوبارہ لاگ اِن کریں")

                                        val newRecords = students.mapNotNull { student ->
                                            val status = attendanceMarks[student.id]
                                            val alreadySaved = attendance.any {
                                                it.studentId == student.id &&
                                                    it.attendanceDate == selectedDate
                                            }
                                            if (status != null && !alreadySaved) {
                                                SchoolAttendanceInsert(
                                                    studentId = student.id,
                                                    attendanceDate = selectedDate,
                                                    status = status,
                                                    markedBy = markerId
                                                )
                                            } else null
                                        }

                                        if (newRecords.isEmpty()) {
                                            message = "حاضری منتخب کریں یا اس تاریخ کی حاضری پہلے محفوظ ہے"
                                        } else {
                                            supabase.from("school_student_attendance").insert(newRecords)
                                            loadClassData(selectedClass!!.id)
                                            message = "حاضری کامیابی سے محفوظ ہوگئی"
                                        }
                                    } catch (e: Exception) {
                                        message = "حاضری محفوظ نہیں ہوئی: ${e.message}"
                                    } finally {
                                        saving = false
                                    }
                                }
                            },
                            enabled = canMark && !saving && attendanceMarks.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolGreen)
                        ) {
                            Text(if (saving) "محفوظ ہو رہی ہے..." else "حاضری محفوظ کریں")
                        }
                    }
                }
            }
        }
    }

    if (showTeacherAssignment) {
        SchoolTeacherAssignmentDialogV2(
            supabase = supabase,
            onDismiss = { showTeacherAssignment = false }
        )
    }

    if (showAddStudent) {
        AlertDialog(
            onDismissRequest = { if (!saving) showAddStudent = false },
            title = { Text("اسکول میں نیا طالب علم شامل کریں") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("جماعت: ${selectedClass?.className.orEmpty()}", color = SchoolGreen)
                    OutlinedTextField(
                        value = newStudentRoll,
                        onValueChange = { newStudentRoll = it },
                        label = { Text("رول نمبر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newStudentName,
                        onValueChange = { newStudentName = it },
                        label = { Text("طالب علم کا نام") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newStudentFather,
                        onValueChange = { newStudentFather = it },
                        label = { Text("والد کا نام") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newStudentPhone,
                        onValueChange = { newStudentPhone = it },
                        label = { Text("رابطہ نمبر (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && newStudentRoll.isNotBlank() &&
                        newStudentName.isNotBlank() && newStudentFather.isNotBlank() &&
                        selectedClass != null,
                    onClick = {
                        scope.launch {
                            saving = true
                            message = ""
                            try {
                                val schoolClass = selectedClass
                                    ?: throw Exception("اسکول جماعت منتخب نہیں")
                                val cleanRoll = newStudentRoll.trim()
                                val duplicate = supabase.from("students").select {
                                    filter { eq("roll_number", cleanRoll) }
                                }.decodeList<SchoolStudentRow>().isNotEmpty()
                                if (duplicate) throw Exception("یہ رول نمبر پہلے سے موجود ہے")

                                supabase.from("students").insert(
                                    SchoolStudentInsert(
                                        fullName = newStudentName.trim(),
                                        fatherName = newStudentFather.trim(),
                                        phone = newStudentPhone.trim().ifBlank { null },
                                        rollNumber = cleanRoll,
                                        className = schoolClass.className,
                                        schoolClass = schoolClass.className,
                                        schoolClassId = schoolClass.id
                                    )
                                )
                                showAddStudent = false
                                newStudentName = ""
                                newStudentFather = ""
                                newStudentPhone = ""
                                newStudentRoll = ""
                                loadClassData(schoolClass.id)
                                message = "طالب علم کامیابی سے شامل ہوگیا"
                            } catch (e: Exception) {
                                message = "طالب علم شامل نہیں ہوا: ${e.message}"
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) { Text(if (saving) "محفوظ ہو رہا ہے..." else "محفوظ کریں") }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { showAddStudent = false }
                ) { Text("منسوخ") }
            }
        )
    }
}

@Composable
private fun SchoolTeacherAssignmentDialogV2(
    supabase: SupabaseClient,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var teachers by remember {
        mutableStateOf(emptyList<SchoolAssignmentTeacher>())
    }
    var sections by remember {
        mutableStateOf(emptyList<SchoolSection>())
    }
    var classes by remember {
        mutableStateOf(emptyList<SchoolClass>())
    }
    var assignments by remember {
        mutableStateOf(emptyList<SchoolAssignmentRow>())
    }

    var selectedTeacher by remember {
        mutableStateOf<SchoolAssignmentTeacher?>(null)
    }
    var selectedSection by remember {
        mutableStateOf<SchoolSection?>(null)
    }
    var selectedClass by remember {
        mutableStateOf<SchoolClass?>(null)
    }

    var teacherMenu by remember { mutableStateOf(false) }
    var sectionMenu by remember { mutableStateOf(false) }
    var classMenu by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var allowed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    suspend fun loadData() {
        loading = true
        try {
            val uid = supabase.auth.currentUserOrNull()?.id
                ?: throw Exception("دوبارہ لاگ اِن کریں")

            val profile = supabase.from("profiles")
                .select {
                    filter { eq("id", uid) }
                }
                .decodeList<SchoolProfile>()
                .firstOrNull() ?: throw Exception("پروفائل نہیں ملا")

            val permissions = supabase.from("user_permissions")
                .select {
                    filter {
                        eq("user_id", uid)
                        eq("permission_key", "assign_school_class")
                        eq("is_allowed", true)
                    }
                }
                .decodeList<SchoolPermission>()

            allowed = profile.isActive &&
                (
                    profile.role == "super_admin" ||
                    (profile.role == "admin" && permissions.isNotEmpty())
                )

            if (!allowed) {
                throw Exception("آپ کو استاد کی جماعت مقرر کرنے کی اجازت نہیں")
            }

            teachers = supabase.from("teachers")
                .select()
                .decodeList<SchoolAssignmentTeacher>()
                .filter { it.isActive && it.userId != null && it.department == "اسکول" }

            sections = supabase.from("school_sections")
                .select()
                .decodeList<SchoolSection>()

            classes = supabase.from("school_classes")
                .select()
                .decodeList<SchoolClass>()

            assignments = supabase.from("teacher_school_class_assignments")
                .select()
                .decodeList<SchoolAssignmentRow>()

        } catch (e: Exception) {
            message = e.message ?: "ڈیٹا حاصل نہیں ہوا"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    AlertDialog(
        onDismissRequest = {
            if (!saving) onDismiss()
        },
        title = {
            Text(
                "استاد کو اسکول جماعت مقرر کریں",
                color = SchoolGreen,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (loading) {
                    CircularProgressIndicator(color = SchoolGreen)
                } else if (!allowed) {
                    Text(message, color = Color.Red)
                } else {
                    Text("استاد منتخب کریں")

                    Box {
                        OutlinedButton(
                            onClick = { teacherMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(selectedTeacher?.fullName ?: "استاد منتخب کریں")
                        }

                        DropdownMenu(
                            expanded = teacherMenu,
                            onDismissRequest = { teacherMenu = false }
                        ) {
                            teachers.forEach { teacher ->
                                DropdownMenuItem(
                                    text = { Text(teacher.fullName) },
                                    onClick = {
                                        selectedTeacher = teacher
                                        teacherMenu = false

                                        val old = assignments.firstOrNull {
                                            it.teacherId == teacher.id
                                        }

                                        selectedClass = classes.firstOrNull {
                                            it.id == old?.schoolClassId
                                        }

                                        selectedSection = sections.firstOrNull {
                                            it.id == selectedClass?.sectionId
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("شعبہ منتخب کریں")

                    Box {
                        OutlinedButton(
                            onClick = { sectionMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(selectedSection?.sectionName ?: "شعبہ منتخب کریں")
                        }

                        DropdownMenu(
                            expanded = sectionMenu,
                            onDismissRequest = { sectionMenu = false }
                        ) {
                            sections.forEach { section ->
                                DropdownMenuItem(
                                    text = { Text(section.sectionName) },
                                    onClick = {
                                        selectedSection = section
                                        selectedClass = null
                                        sectionMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("جماعت منتخب کریں")

                    Box {
                        OutlinedButton(
                            onClick = {
                                if (selectedSection != null) classMenu = true
                            },
                            enabled = selectedSection != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(selectedClass?.className ?: "جماعت منتخب کریں")
                        }

                        DropdownMenu(
                            expanded = classMenu,
                            onDismissRequest = { classMenu = false }
                        ) {
                            classes.filter {
                                it.sectionId == selectedSection?.id
                            }.forEach { schoolClass ->
                                DropdownMenuItem(
                                    text = { Text(schoolClass.className) },
                                    onClick = {
                                        selectedClass = schoolClass
                                        classMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "موجودہ استاد کی تفویضات",
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )

                    assignments.forEach { assignment ->
                        val teacher = teachers.firstOrNull {
                            it.id == assignment.teacherId
                        }
                        val schoolClass = classes.firstOrNull {
                            it.id == assignment.schoolClassId
                        }

                        if (teacher != null) {
                            Text(
                                "${teacher.fullName} — ${schoolClass?.className ?: "نامعلوم جماعت"}",
                                fontSize = 13.sp
                            )
                        }
                    }

                    if (message.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(message, color = Color.Red)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = allowed && !loading && !saving &&
                    selectedTeacher != null && selectedClass != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SchoolGreen
                ),
                onClick = {
                    scope.launch {
                        saving = true
                        message = ""

                        try {
                            val uid = supabase.auth.currentUserOrNull()?.id
                                ?: throw Exception("دوبارہ لاگ اِن کریں")

                            val teacher = selectedTeacher!!
                            val schoolClass = selectedClass!!

                            val existing = assignments.firstOrNull {
                                it.teacherId == teacher.id
                            }

                            if (existing != null) {
                                supabase.from("teacher_school_class_assignments")
                                    .update({
                                        set("school_class_id", schoolClass.id)
                                        set("assigned_by", uid)
                                    }) {
                                        filter { eq("id", existing.id) }
                                    }
                            } else {
                                supabase.from("teacher_school_class_assignments")
                                    .insert(
                                        SchoolAssignmentInsert(
                                            teacherId = teacher.id,
                                            schoolClassId = schoolClass.id,
                                            assignedBy = uid
                                        )
                                    )
                            }

                            message = "جماعت محفوظ ہوگئی"
                            loadData()

                        } catch (e: Exception) {
                            message = "محفوظ نہیں ہوئی: ${e.message}"
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                Text(if (saving) "محفوظ ہو رہا ہے..." else "جماعت مقرر کریں")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !saving
            ) {
                Text("بند کریں")
            }
        }
    )
}
