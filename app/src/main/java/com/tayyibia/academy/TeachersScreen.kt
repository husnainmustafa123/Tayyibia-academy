
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth

private val TeacherGreen = Color(0xFF00543F)
private val TeacherCream = Color(0xFFFFF8E7)

private val teacherDepartments = listOf(
    "شعبہ حفظ",
    "شعبہ ناظرہ",
    "شعبہ درس نظامی"
)

// بنیادی شعبہ اسکول بھی ہوسکتا ہے؛ مدرسہ کی اضافی جماعتیں الگ مقرر ہوں گی۔
private val teacherBaseDepartments = teacherDepartments + "اسکول"

private val teacherShifts = listOf(
    "فجر", "صبح", "ظہر", "عشاء", "مطالعہ"
)

@Serializable
data class TeacherScreenProfile(val role: String)

@Serializable
data class TeacherRecord(
    val id: String? = null,
    @SerialName("full_name") val fullName: String,
    @SerialName("father_name") val fatherName: String? = null,
    val phone: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    val department: String
)

@Serializable
data class TeacherAcademyClass(
    val id: String,
    val department: String,
    @SerialName("class_name") val className: String
)

@Serializable
data class TeacherDepartmentAssignment(
    val id: String? = null,
    @SerialName("teacher_id") val teacherId: String,
    val department: String,
    @SerialName("class_id") val classId: String? = null
)

@Serializable
data class TeacherSchoolClass(
    val id: String,
    @SerialName("section_id") val sectionId: String,
    @SerialName("class_name") val className: String
)

@Serializable
data class TeacherSchoolClassAssignment(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("school_class_id") val schoolClassId: String
)

@Serializable
data class TeacherShiftAssignment(
    val id: String? = null,
    @SerialName("teacher_id") val teacherId: String,
    val shift: String
)

@Serializable
data class TeacherAttendanceRecord(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("attendance_date") val attendanceDate: String,
    val status: String,
    @SerialName("marked_by") val markedBy: String? = null,
    val shift: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeachersScreen(
    onBack: () -> Unit = {},
    startWithAttendance: Boolean = false
) {
    val scope = rememberCoroutineScope()

    var teachers by remember { mutableStateOf(emptyList<TeacherRecord>()) }
    var classes by remember { mutableStateOf(emptyList<TeacherAcademyClass>()) }
    var assignments by remember {
        mutableStateOf(emptyList<TeacherDepartmentAssignment>())
    }
    var schoolClasses by remember { mutableStateOf(emptyList<TeacherSchoolClass>()) }
    var schoolAssignments by remember { mutableStateOf(emptyList<TeacherSchoolClassAssignment>()) }
    var shiftAssignments by remember {
        mutableStateOf(emptyList<TeacherShiftAssignment>())
    }
    var attendanceRecords by remember {
        mutableStateOf(emptyList<TeacherAttendanceRecord>())
    }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var isSuperAdmin by remember { mutableStateOf(false) }
    var showRenameClasses by remember { mutableStateOf(false) }
    var renameClassTarget by remember { mutableStateOf<TeacherAcademyClass?>(null) }
    var renameClassName by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    var showInactive by remember { mutableStateOf(false) }
    var showAttendance by remember { mutableStateOf(startWithAttendance) }
    var showReport by remember { mutableStateOf(false) }

    var showTeacherForm by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }

    var teacherName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var departmentMenu by remember { mutableStateOf(false) }

    var classTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedDepartment by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf("") }
    var departmentMenuForAssignment by remember { mutableStateOf(false) }
    var classMenu by remember { mutableStateOf(false) }

    var shiftTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedShifts by remember { mutableStateOf(setOf<String>()) }

    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedShift by remember { mutableStateOf("فجر") }
    var attendance by remember { mutableStateOf(emptyMap<String, String>()) }
    var savedIds by remember { mutableStateOf(emptySet<String>()) }
    var datePickerOpen by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.now()
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant().toEpochMilli(),
        yearRange = 2026..2040
    )

    var reportMonth by remember {
        mutableIntStateOf(LocalDate.now().monthValue)
    }
    var reportYear by remember {
        mutableIntStateOf(LocalDate.now().year.coerceIn(2026, 2040))
    }
    var reportMonthMenu by remember { mutableStateOf(false) }
    var reportYearMenu by remember { mutableStateOf(false) }

    val months = listOf(
        "جنوری", "فروری", "مارچ", "اپریل",
        "مئی", "جون", "جولائی", "اگست",
        "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )

    fun reloadAll() {
        scope.launch {
            loading = true
            message = ""
            try {
                val currentUserId = supabase.auth.currentUserOrNull()?.id
                isSuperAdmin = if (currentUserId == null) {
                    false
                } else {
                    supabase.from("profiles").select {
                        filter { eq("id", currentUserId) }
                    }.decodeList<TeacherScreenProfile>()
                        .firstOrNull()?.role == "super_admin"
                }

                teachers = supabase.from("teachers")
                    .select()
                    .decodeList<TeacherRecord>()

                classes = supabase.from("academy_classes")
                    .select()
                    .decodeList<TeacherAcademyClass>()

                assignments = supabase
                    .from("teacher_department_assignments")
                    .select()
                    .decodeList<TeacherDepartmentAssignment>()

                schoolClasses = supabase.from("school_classes")
                    .select().decodeList<TeacherSchoolClass>()

                schoolAssignments = supabase.from("teacher_school_class_assignments")
                    .select().decodeList<TeacherSchoolClassAssignment>()

                shiftAssignments = supabase
                    .from("teacher_shift_assignments")
                    .select()
                    .decodeList<TeacherShiftAssignment>()

            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہوا: ${e.message}"
            }
            loading = false
        }
    }

    fun loadDayAttendance() {
        scope.launch {
            loading = true
            try {
                val rows = supabase.from("teacher_attendance").select {
                    filter {
                        eq("attendance_date", selectedDate)
                        eq("shift", selectedShift)
                    }
                }.decodeList<TeacherAttendanceRecord>()

                val activeIds = teachers.filter { it.isActive }
                    .mapNotNull { it.id }.toSet()

                val visible = rows.filter { it.teacherId in activeIds }

                attendance = visible.associate {
                    it.teacherId to it.status
                }
                savedIds = visible.map { it.teacherId }.toSet()

            } catch (e: Exception) {
                message = "حاضری حاصل نہیں ہوئی: ${e.message}"
            }
            loading = false
        }
    }

    fun saveAttendance() {
        scope.launch {
            saving = true
            try {
                val adminId = supabase.auth.currentUserOrNull()?.id
                    ?: throw Exception("منتظم لاگ اِن نہیں ہے")

                val assignedTeachers = teachers.filter { teacher ->
                    teacher.isActive &&
                        shiftAssignments.any {
                            it.teacherId == teacher.id &&
                                it.shift == selectedShift
                        }
                }

                val newRows = assignedTeachers.mapNotNull { teacher ->
                    val id = teacher.id ?: return@mapNotNull null
                    val status = attendance[id] ?: return@mapNotNull null

                    if (id in savedIds) null
                    else TeacherAttendanceRecord(
                        teacherId = id,
                        attendanceDate = selectedDate,
                        status = status,
                        markedBy = adminId,
                        shift = selectedShift
                    )
                }

                if (newRows.isNotEmpty()) {
                    supabase.from("teacher_attendance").insert(newRows)
                    message = "حاضری محفوظ ہوگئی"
                    loadDayAttendance()
                } else {
                    message = "نئی حاضری منتخب نہیں کی گئی"
                }

            } catch (e: Exception) {
                message = "حاضری محفوظ نہیں ہوئی: ${e.message}"
            }
            saving = false
        }
    }

    fun loadReport() {
        scope.launch {
            loading = true
            try {
                val month = YearMonth.of(reportYear, reportMonth)

                attendanceRecords = supabase
                    .from("teacher_attendance")
                    .select {
                        filter {
                            gte(
                                "attendance_date",
                                month.atDay(1).toString()
                            )
                            lte(
                                "attendance_date",
                                month.atEndOfMonth().toString()
                            )
                        }
                    }.decodeList<TeacherAttendanceRecord>()

            } catch (e: Exception) {
                message = "رپورٹ حاصل نہیں ہوئی: ${e.message}"
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadAll()
    }

    LaunchedEffect(
        showAttendance,
        selectedDate,
        selectedShift,
        teachers,
        shiftAssignments
    ) {
        if (showAttendance && teachers.isNotEmpty()) {
            loadDayAttendance()
        }
    }

    val visibleTeachers = teachers.filter {
        it.isActive == !showInactive &&
            (
                search.isBlank() ||
                    it.fullName.contains(search.trim(), true) ||
                    it.department.contains(search.trim(), true)
            )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            Modifier.fillMaxSize(),
            color = TeacherCream
        ) {
            Column(
                Modifier.fillMaxSize().padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            when {
                                showReport -> showReport = false
                                showAttendance -> showAttendance = false
                                else -> onBack()
                            }
                        }
                    ) {
                        Text("واپس", color = TeacherGreen)
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        when {
                            showReport -> "حاضری کی رپورٹ"
                            showAttendance -> "اساتذہ کی حاضری"
                            else -> "اساتذہ کا ریکارڈ"
                        },
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeacherGreen
                    )
                }

                if (showReport) {
                    OutlinedButton(
                        onClick = { reportMonthMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(months[reportMonth - 1])
                    }

                    DropdownMenu(
                        reportMonthMenu,
                        { reportMonthMenu = false }
                    ) {
                        months.forEachIndexed { index, month ->
                            DropdownMenuItem(
                                text = { Text(month) },
                                onClick = {
                                    reportMonth = index + 1
                                    reportMonthMenu = false
                                    loadReport()
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { reportYearMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("سال: $reportYear")
                    }

                    DropdownMenu(
                        reportYearMenu,
                        { reportYearMenu = false }
                    ) {
                        (2026..2040).forEach { year ->
                            DropdownMenuItem(
                                text = { Text(year.toString()) },
                                onClick = {
                                    reportYear = year
                                    reportYearMenu = false
                                    loadReport()
                                }
                            )
                        }
                    }

                    Button(
                        onClick = { loadReport() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text("رپورٹ دکھائیں")
                    }

                    LazyColumn(Modifier.weight(1f)) {
                        items(teachers) { teacher ->
                            val rows = attendanceRecords.filter {
                                it.teacherId == teacher.id
                            }

                            Card(
                                Modifier.fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        teacher.fullName,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "حاضر: ${
                                            rows.count {
                                                it.status == "حاضر" ||
                                                    it.status == "present"
                                            }
                                        }"
                                    )
                                    Text(
                                        "غیر حاضر: ${
                                            rows.count {
                                                it.status == "غیر حاضر" ||
                                                    it.status == "absent"
                                            }
                                        }"
                                    )
                                    Text("کل اندراج: ${rows.size}")
                                }
                            }
                        }
                    }

                } else if (showAttendance) {

                    Text(
                        "تاریخ: $selectedDate",
                        color = TeacherGreen,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = { datePickerOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تاریخ منتخب کریں (2026 تا 2040)")
                    }

                    Text("شفٹ منتخب کریں", color = TeacherGreen)

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        teacherShifts.forEach { shift ->
                            FilterChip(
                                selected = selectedShift == shift,
                                onClick = { selectedShift = shift },
                                label = { Text(shift) }
                            )
                        }
                    }

                    Text(
                        "محفوظ شدہ حاضری دوبارہ تبدیل نہیں ہو سکتی۔",
                        color = Color.Red
                    )

                    val assignedTeachers = teachers.filter { teacher ->
                        teacher.isActive &&
                            shiftAssignments.any {
                                it.teacherId == teacher.id &&
                                    it.shift == selectedShift
                            }
                    }

                    LazyColumn(Modifier.weight(1f)) {
                        items(assignedTeachers) { teacher ->
                            val id = teacher.id.orEmpty()

                            Card(
                                Modifier.fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(
                                        teacher.fullName,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (id in savedIds) {
                                        Text(
                                            "محفوظ حاضری: ${attendance[id]}",
                                            color = TeacherGreen
                                        )
                                    } else {
                                        Row(
                                            horizontalArrangement =
                                                Arrangement.SpaceEvenly
                                        ) {
                                            listOf(
                                                "حاضر",
                                                "غیر حاضر",
                                                "چھٹی"
                                            ).forEach { status ->
                                                TextButton(
                                                    enabled = !saving,
                                                    onClick = {
                                                        attendance =
                                                            attendance +
                                                                (id to status)
                                                    }
                                                ) {
                                                    Text(
                                                        if (attendance[id] == status)
                                                            "✓ $status"
                                                        else status
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { saveAttendance() },
                        enabled = !saving && !loading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text(
                            if (saving) "محفوظ ہو رہا ہے..."
                            else "حاضری محفوظ کریں"
                        )
                    }

                } else {

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                showReport = true
                                loadReport()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeacherGreen
                            )
                        ) {
                            Text("حاضری رپورٹ")
                        }

                        Button(
                            onClick = { showAttendance = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeacherGreen
                            )
                        ) {
                            Text("حاضری لگائیں")
                        }
                    }

                    Button(
                        onClick = {
                            editingTeacher = null
                            teacherName = ""
                            fatherName = ""
                            phone = ""
                            department = ""
                            showTeacherForm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text("＋ نیا استاد شامل کریں")
                    }

                    if (isSuperAdmin) {
                        OutlinedButton(
                            onClick = { showRenameClasses = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("حفظ / ناظرہ کی جماعتوں کے نام تبدیل کریں")
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                showInactive = !showInactive
                            }
                        ) {
                            Text(
                                if (showInactive)
                                    "فعال اساتذہ دکھائیں"
                                else "غیر فعال اساتذہ دکھائیں"
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        Text(
                            "کل: ${visibleTeachers.size}",
                            color = TeacherGreen
                        )
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("استاد کا نام یا شعبہ تلاش کریں")
                        },
                        singleLine = true
                    )

                    LazyColumn(Modifier.weight(1f)) {
                        items(visibleTeachers) { teacher ->
                            val id = teacher.id.orEmpty()

                            val teacherAssignments =
                                assignments.filter {
                                    it.teacherId == id
                                }

                            val shifts =
                                shiftAssignments.filter {
                                    it.teacherId == id
                                }.joinToString("، ") { it.shift }

                            Card(
                                Modifier.fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clickable { }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        teacher.fullName,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TeacherGreen
                                    )

                                    Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                                    Text("بنیادی شعبہ: ${teacher.department}")
                                    Text("فون: ${teacher.phone.orEmpty()}")

                                    Text(
                                        "مقرر کردہ جماعتیں:",
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (teacherAssignments.isEmpty()) {
                                        Text("ابھی کوئی جماعت مقرر نہیں")
                                    } else {
                                        teacherAssignments.forEach { assignment ->
                                            val className =
                                                classes.firstOrNull {
                                                    it.id == assignment.classId
                                                }?.className
                                                    ?: "جماعت مقرر نہیں"

                                            Text(
                                                "${assignment.department}: $className"
                                            )
                                        }
                                    }

                                    schoolAssignments.firstOrNull { it.teacherId == id }?.let { a ->
                                        val schoolName = schoolClasses.firstOrNull { it.id == a.schoolClassId }?.className
                                            ?: "اسکول کی جماعت مقرر نہیں"
                                        Text("شعبہ اسکول: $schoolName")
                                    }

                                    Text(
                                        "شفٹیں: ${
                                            shifts.ifBlank { "مقرر نہیں" }
                                        }"
                                    )

                                    Row {
                                        TextButton(
                                            onClick = {
                                                editingTeacher = teacher
                                                teacherName = teacher.fullName
                                                fatherName = teacher.fatherName.orEmpty()
                                                phone = teacher.phone.orEmpty()
                                                department = teacher.department
                                                showTeacherForm = true
                                            }
                                        ) {
                                            Text("ترمیم")
                                        }

                                        TextButton(
                                            onClick = {
                                                shiftTeacher = teacher
                                                selectedShifts =
                                                    shifts.split("، ")
                                                        .filter { it.isNotBlank() }
                                                        .toSet()
                                            }
                                        ) {
                                            Text("شفٹیں")
                                        }

                                        TextButton(
                                            onClick = {
                                                classTeacher = teacher
                                                selectedDepartment = teacherAssignments.firstOrNull()?.department
                                                    ?: if (schoolAssignments.any { it.teacherId == id }) "اسکول" else teacher.department
                                                selectedClassId = if (selectedDepartment == "اسکول") {
                                                    schoolAssignments.firstOrNull { it.teacherId == id }?.schoolClassId.orEmpty()
                                                } else {
                                                    teacherAssignments.firstOrNull { it.department == selectedDepartment }?.classId.orEmpty()
                                                }
                                            }
                                        ) {
                                            Text("شعبہ / جماعت")
                                        }

                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    saving = true
                                                    try {
                                                        supabase.from("teachers")
                                                            .update({
                                                                set(
                                                                    "is_active",
                                                                    !teacher.isActive
                                                                )
                                                            }) {
                                                                filter {
                                                                    eq("id", id)
                                                                }
                                                            }

                                                        message =
                                                            if (teacher.isActive)
                                                                "استاد غیر فعال ہوگیا"
                                                            else "استاد فعال ہوگیا"

                                                        reloadAll()
                                                    } catch (e: Exception) {
                                                        message =
                                                            "حالت تبدیل نہیں ہوئی: ${e.message}"
                                                    }
                                                    saving = false
                                                }
                                            }
                                        ) {
                                            Text(
                                                if (teacher.isActive)
                                                    "غیر فعال کریں"
                                                else "فعال کریں"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (loading) {
                    LinearProgressIndicator(
                        Modifier.fillMaxWidth(),
                        color = TeacherGreen
                    )
                }

                if (message.isNotBlank()) {
                    Text(message, color = TeacherGreen, fontSize = 13.sp)
                }
            }
        }
    }

    if (showTeacherForm) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) showTeacherForm = false
            },
            title = {
                Text(
                    if (editingTeacher == null)
                        "نیا استاد"
                    else "استاد کی معلومات میں ترمیم"
                )
            },
            text = {
                Column(
                    Modifier.heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        teacherName,
                        { teacherName = it },
                        label = { Text("استاد کا نام") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        fatherName,
                        { fatherName = it },
                        label = { Text("والد کا نام") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        phone,
                        { phone = it },
                        label = { Text("رابطہ نمبر") },
                        singleLine = true
                    )

                    Box {
                        OutlinedButton(
                            onClick = { departmentMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                department.ifBlank { "بنیادی شعبہ منتخب کریں" }
                            )
                        }

                        DropdownMenu(
                            departmentMenu,
                            { departmentMenu = false }
                        ) {
                            teacherBaseDepartments.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d) },
                                    onClick = {
                                        department = d
                                        departmentMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        if (
                            teacherName.isBlank() ||
                            department.isBlank()
                        ) {
                            message = "استاد کا نام اور شعبہ لازمی ہے"
                            return@TextButton
                        }

                        scope.launch {
                            saving = true
                            try {
                                val old = editingTeacher

                                if (old == null) {
                                    val newTeacher = TeacherRecord(
                                        fullName = teacherName.trim(),
                                        fatherName = fatherName.trim(),
                                        phone = phone.trim(),
                                        department = department
                                    )

                                    supabase.from("teachers").insert(newTeacher)

                                    message =
                                        "استاد محفوظ ہوگیا۔ اب اس کی جماعت مقرر کریں۔"

                                } else {
                                    val teacherId = old.id
                                        ?: throw Exception("استاد کی شناخت موجود نہیں")

                                    supabase.from("teachers").update({
                                        set("full_name", teacherName.trim())
                                        set("father_name", fatherName.trim())
                                        set("phone", phone.trim())
                                    }) {
                                        filter {
                                            eq("id", teacherId)
                                        }
                                    }

                                    // شعبہ یا جماعت کی اسائنمنٹ حذف نہیں کی جاتی۔
                                    message = "استاد کی معلومات محفوظ ہوگئیں"
                                }

                                showTeacherForm = false
                                reloadAll()

                            } catch (e: Exception) {
                                message =
                                    "ریکارڈ محفوظ نہیں ہوا: ${e.message}"
                            }

                            saving = false
                        }
                    }
                ) {
                    Text("محفوظ کریں", color = TeacherGreen)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTeacherForm = false }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }

    if (showRenameClasses && isSuperAdmin) {
        val renameableClasses = classes.filter {
            it.department == "شعبہ حفظ" || it.department == "شعبہ ناظرہ"
        }.sortedWith(compareBy<TeacherAcademyClass> { it.department }.thenBy { it.className })

        AlertDialog(
            onDismissRequest = {
                if (!saving) {
                    showRenameClasses = false
                    renameClassTarget = null
                }
            },
            title = { Text("حفظ / ناظرہ کی جماعتوں کے نام") },
            text = {
                Column(
                    Modifier.heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "صرف مرکزی منتظم جماعت کا نام تبدیل کر سکتا ہے۔ طلبہ، حاضری اور استاد کی اسائنمنٹ جماعت کے ریکارڈ ID کے ساتھ محفوظ رہیں گے۔",
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    renameableClasses.forEach { academyClass ->
                        Card(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    academyClass.department,
                                    color = TeacherGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(academyClass.className)
                                TextButton(
                                    onClick = {
                                        renameClassTarget = academyClass
                                        renameClassName = academyClass.className
                                    }
                                ) {
                                    Text("نام تبدیل کریں")
                                }
                            }
                        }
                    }
                    if (renameableClasses.isEmpty()) {
                        Text("حفظ یا ناظرہ کی کوئی جماعت موجود نہیں۔")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showRenameClasses = false
                    renameClassTarget = null
                }) { Text("بند کریں") }
            }
        )
    }

    renameClassTarget?.let { target ->
        AlertDialog(
            onDismissRequest = {
                if (!saving) renameClassTarget = null
            },
            title = { Text("جماعت کا نام تبدیل کریں") },
            text = {
                Column {
                    Text(target.department, color = TeacherGreen)
                    OutlinedTextField(
                        value = renameClassName,
                        onValueChange = { renameClassName = it },
                        label = { Text("نیا جماعت نام") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && renameClassName.isNotBlank() &&
                        renameClassName.trim() != target.className,
                    onClick = {
                        if (!isSuperAdmin) {
                            message = "صرف مرکزی منتظم یہ تبدیلی کر سکتا ہے"
                            renameClassTarget = null
                            return@TextButton
                        }
                        scope.launch {
                            saving = true
                            try {
                                // Update by immutable class UUID. Related student,
                                // attendance and assignment foreign keys stay intact.
                                supabase.from("academy_classes").update({
                                    set("class_name", renameClassName.trim())
                                }) {
                                    filter { eq("id", target.id) }
                                }
                                message = "جماعت کا نام کامیابی سے تبدیل ہوگیا"
                                renameClassTarget = null
                                showRenameClasses = false
                                reloadAll()
                            } catch (e: Exception) {
                                message = "جماعت کا نام تبدیل نہیں ہوا: ${e.message}"
                            }
                            saving = false
                        }
                    }
                ) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { renameClassTarget = null }) {
                    Text("منسوخ")
                }
            }
        )
    }

    classTeacher?.let { teacher ->
        val matchingClasses = classes.filter {
            it.department == selectedDepartment
        }
        val matchingSchoolClasses = schoolClasses

        val existingAssignment = assignments.firstOrNull {
            it.teacherId == teacher.id &&
                it.department == selectedDepartment
        }

        AlertDialog(
            onDismissRequest = {
                classTeacher = null
            },
            title = {
                Text("${teacher.fullName} کی شعبہ وار جماعت")
            },
            text = {
                Column {
                    Text("ایک استاد کو درسِ نظامی اور اسکول سمیت متعدد شعبوں میں الگ الگ جماعت دی جا سکتی ہے۔")
                    Text("پہلے شعبہ منتخب کریں")

                    Box {
                        OutlinedButton(
                            onClick = {
                                departmentMenuForAssignment = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                selectedDepartment.ifBlank {
                                    "شعبہ منتخب کریں"
                                }
                            )
                        }

                        DropdownMenu(
                            departmentMenuForAssignment,
                            { departmentMenuForAssignment = false }
                        ) {
                            (teacherDepartments + "اسکول").forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d) },
                                    onClick = {
                                        selectedDepartment = d
                                        selectedClassId = if (d == "اسکول") {
                                            schoolAssignments.firstOrNull { it.teacherId == teacher.id }?.schoolClassId.orEmpty()
                                        } else {
                                            assignments.firstOrNull { it.teacherId == teacher.id && it.department == d }?.classId.orEmpty()
                                        }
                                        departmentMenuForAssignment = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "اس شعبے میں ایک ہی جماعت مقرر ہوسکتی ہے۔"
                    )

                    Box {
                        OutlinedButton(
                            onClick = {
                                classMenu = true
                            },
                            enabled = selectedDepartment.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (selectedDepartment == "اسکول") {
                                    matchingSchoolClasses.firstOrNull { it.id == selectedClassId }?.className ?: "اسکول کی جماعت منتخب کریں"
                                } else {
                                    matchingClasses.firstOrNull { it.id == selectedClassId }?.className ?: "جماعت منتخب کریں"
                                }
                            )
                        }

                        DropdownMenu(
                            classMenu,
                            { classMenu = false }
                        ) {
                            if (selectedDepartment == "اسکول") {
                                matchingSchoolClasses.forEach { c ->
                                    DropdownMenuItem(text = { Text(c.className) }, onClick = { selectedClassId = c.id; classMenu = false })
                                }
                            } else {
                                matchingClasses.forEach { c ->
                                    DropdownMenuItem(text = { Text(c.className) }, onClick = { selectedClassId = c.id; classMenu = false })
                                }
                            }
                        }
                    }

                    if (existingAssignment != null) {
                        Text(
                            "اس شعبے میں پہلے سے جماعت مقرر ہے۔ نئی جماعت منتخب کرنے سے اسی شعبے کی پرانی جماعت بدلے گی۔",
                            color = TeacherGreen,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        selectedClassId.isNotBlank() &&
                        selectedDepartment.isNotBlank() &&
                        (if (selectedDepartment == "اسکول") matchingSchoolClasses.any { it.id == selectedClassId } else matchingClasses.any { it.id == selectedClassId }),
                    onClick = {
                        val teacherId = teacher.id
                            ?: return@TextButton

                        scope.launch {
                            saving = true
                            try {
                                if (selectedDepartment == "اسکول") {
                                    val schoolClass = schoolClasses.firstOrNull { it.id == selectedClassId }
                                        ?: throw Exception("اسکول کی درست جماعت منتخب کریں")
                                    supabase.from("teacher_school_class_assignments").delete {
                                        filter { eq("teacher_id", teacherId) }
                                    }
                                    supabase.from("teacher_school_class_assignments").insert(
                                        TeacherSchoolClassAssignment(teacherId, schoolClass.id)
                                    )
                                    // ڈیش بورڈ کے لیے اسکول شعبے کی موجودگی بھی محفوظ کریں۔
                                    supabase.from("teacher_department_assignments").delete {
                                        filter { eq("teacher_id", teacherId); eq("department", "اسکول") }
                                    }
                                    supabase.from("teacher_department_assignments").insert(
                                        TeacherDepartmentAssignment(teacherId = teacherId, department = "اسکول", classId = null)
                                    )
                                } else {
                                    val classRow = classes.firstOrNull { it.id == selectedClassId && it.department == selectedDepartment }
                                        ?: throw Exception("منتخب جماعت اس شعبے سے تعلق نہیں رکھتی")
                                    // صرف منتخب شعبے کی اسائنمنٹ بدلے گی؛ باقی برقرار رہیں گی۔
                                    supabase.from("teacher_department_assignments").delete {
                                        filter { eq("teacher_id", teacherId); eq("department", selectedDepartment) }
                                    }
                                    supabase.from("teacher_department_assignments").insert(
                                        TeacherDepartmentAssignment(teacherId = teacherId, department = selectedDepartment, classId = classRow.id)
                                    )
                                }

                                classTeacher = null
                                message = "شعبہ وار جماعت محفوظ ہوگئی"
                                reloadAll()

                            } catch (e: Exception) {
                                message =
                                    "جماعت محفوظ نہیں ہوئی: ${e.message}"
                            }

                            saving = false
                        }
                    }
                ) {
                    Text("محفوظ کریں")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { classTeacher = null }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }

    shiftTeacher?.let { teacher ->
        AlertDialog(
            onDismissRequest = {
                shiftTeacher = null
            },
            title = {
                Text("${teacher.fullName} کی شفٹیں")
            },
            text = {
                Column {
                    teacherShifts.forEach { shift ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = shift in selectedShifts,
                                onCheckedChange = { checked ->
                                    selectedShifts =
                                        if (checked)
                                            selectedShifts + shift
                                        else
                                            selectedShifts - shift
                                }
                            )
                            Text(shift)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val id = teacher.id
                            ?: return@TextButton

                        scope.launch {
                            saving = true
                            try {
                                supabase.from(
                                    "teacher_shift_assignments"
                                ).delete {
                                    filter {
                                        eq("teacher_id", id)
                                    }
                                }

                                if (selectedShifts.isNotEmpty()) {
                                    supabase.from(
                                        "teacher_shift_assignments"
                                    ).insert(
                                        selectedShifts.map {
                                            TeacherShiftAssignment(
                                                teacherId = id,
                                                shift = it
                                            )
                                        }
                                    )
                                }

                                shiftTeacher = null
                                message = "شفٹیں محفوظ ہوگئیں"
                                reloadAll()

                            } catch (e: Exception) {
                                message =
                                    "شفٹیں محفوظ نہیں ہوئیں: ${e.message}"
                            }
                            saving = false
                        }
                    }
                ) {
                    Text("محفوظ کریں")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { shiftTeacher = null }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }

    if (datePickerOpen) {
        DatePickerDialog(
            onDismissRequest = {
                datePickerOpen = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = LocalDate.ofEpochDay(
                                millis / 86400000L
                            ).toString()
                        }
                        datePickerOpen = false
                    }
                ) {
                    Text("منتخب کریں")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { datePickerOpen = false }
                ) {
                    Text("منسوخ")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
