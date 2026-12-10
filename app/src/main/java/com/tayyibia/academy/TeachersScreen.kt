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
    "شعبہ درس نظامی",
    "اسکول"
)

private val teacherShifts = listOf("فجر", "صبح", "ظہر", "عشاء", "مطالعہ")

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
data class TeacherAttendanceRecord(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("attendance_date") val attendanceDate: String,
    val status: String,
    @SerialName("marked_by") val markedBy: String? = null,
    val shift: String? = null
)

@Serializable
data class TeacherShiftAssignment(
    val id: String? = null,
    @SerialName("teacher_id") val teacherId: String,
    val shift: String
)

@Serializable
data class TeacherAcademyClass(
    val id: String,
    val department: String,
    @SerialName("class_name") val className: String
)

@Serializable
data class TeacherClassAssignment(
    val id: String? = null,
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("class_id") val classId: String
)

// اسکول کے سیکشن، جماعت اور استاد کی الگ اسائنمنٹ
@Serializable
data class TeacherSchoolSection(
    val id: String,
    @SerialName("section_name") val sectionName: String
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeachersScreen(
    onBack: () -> Unit = {},
    startWithAttendance: Boolean = false
) {
    val scope = rememberCoroutineScope()

    var teachers by remember { mutableStateOf(emptyList<TeacherRecord>()) }
    var shiftAssignments by remember { mutableStateOf(emptyList<TeacherShiftAssignment>()) }
    var classes by remember { mutableStateOf(emptyList<TeacherAcademyClass>()) }
    var classAssignments by remember { mutableStateOf(emptyList<TeacherClassAssignment>()) }
    var schoolSections by remember { mutableStateOf(emptyList<TeacherSchoolSection>()) }
    var schoolClasses by remember { mutableStateOf(emptyList<TeacherSchoolClass>()) }
    var schoolClassAssignments by remember { mutableStateOf(emptyList<TeacherSchoolClassAssignment>()) }
    var attendanceRecords by remember { mutableStateOf(emptyList<TeacherAttendanceRecord>()) }

    var showAttendance by remember { mutableStateOf(startWithAttendance) }
    var showInactive by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    var showTeacherForm by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var detailTeacher by remember { mutableStateOf<TeacherRecord?>(null) }

    var teacherName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var departmentMenu by remember { mutableStateOf(false) }

    var shiftTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedShifts by remember { mutableStateOf(setOf<String>()) }

    var classTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedClassId by remember { mutableStateOf("") }
    var classMenu by remember { mutableStateOf(false) }

    var schoolClassTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedSchoolSectionId by remember { mutableStateOf("") }
    var selectedSchoolClassId by remember { mutableStateOf("") }
    var schoolSectionMenu by remember { mutableStateOf(false) }
    var schoolClassMenu by remember { mutableStateOf(false) }

    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedShift by remember { mutableStateOf("فجر") }
    var attendance by remember { mutableStateOf(emptyMap<String, String>()) }
    var savedIds by remember { mutableStateOf(emptySet<String>()) }
    var datePickerOpen by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.now()
            .atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = 2026..2040
    )

    var reportOpen by remember { mutableStateOf(false) }
    var reportMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var reportYear by remember { mutableIntStateOf(LocalDate.now().year.coerceIn(2026, 2040)) }
    var reportMonthMenu by remember { mutableStateOf(false) }
    var reportYearMenu by remember { mutableStateOf(false) }
    var reportShift by remember { mutableStateOf("تمام شفٹیں") }
    var reportShiftMenu by remember { mutableStateOf(false) }

    val months = listOf(
        "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
        "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )

    fun reloadAll() {
        scope.launch {
            loading = true
            message = ""
            try {
                teachers = supabase.from("teachers").select()
                    .decodeList<TeacherRecord>()
                shiftAssignments = supabase.from("teacher_shift_assignments").select()
                    .decodeList<TeacherShiftAssignment>()
                classes = supabase.from("academy_classes").select()
                    .decodeList<TeacherAcademyClass>()
                classAssignments = supabase.from("teacher_class_assignments").select()
                    .decodeList<TeacherClassAssignment>()
                schoolSections = supabase.from("school_sections").select()
                    .decodeList<TeacherSchoolSection>()
                schoolClasses = supabase.from("school_classes").select()
                    .decodeList<TeacherSchoolClass>()
                schoolClassAssignments = supabase.from("teacher_school_class_assignments").select()
                    .decodeList<TeacherSchoolClassAssignment>()
            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہوا: ${e.message}"
            }
            loading = false
        }
    }

    fun loadDayAttendance() {
        scope.launch {
            loading = true
            message = ""
            try {
                val rows = supabase.from("teacher_attendance").select {
                    filter {
                        eq("attendance_date", selectedDate)
                        eq("shift", selectedShift)
                    }
                }.decodeList<TeacherAttendanceRecord>()
                val activeIds = teachers.filter { it.isActive }.mapNotNull { it.id }.toSet()
                val visible = rows.filter { it.teacherId in activeIds }
                attendance = visible.associate { it.teacherId to it.status }
                savedIds = visible.map { it.teacherId }.toSet()
            } catch (e: Exception) {
                message = "حاضری حاصل نہیں ہوئی: ${e.message}"
            }
            loading = false
        }
    }

    fun saveTeacherAttendance() {
        scope.launch {
            saving = true
            message = ""
            try {
                val adminId = supabase.auth.currentUserOrNull()?.id
                    ?: throw Exception("منتظم لاگ اِن نہیں ہے")
                val assigned = teachers.filter { t ->
                    t.isActive && shiftAssignments.any {
                        it.teacherId == t.id && it.shift == selectedShift
                    }
                }
                val newRows = assigned.mapNotNull { teacher ->
                    val id = teacher.id ?: return@mapNotNull null
                    val status = attendance[id] ?: return@mapNotNull null
                    if (id in savedIds) null else TeacherAttendanceRecord(
                        teacherId = id,
                        attendanceDate = selectedDate,
                        status = status,
                        markedBy = adminId,
                        shift = selectedShift
                    )
                }
                if (newRows.isEmpty()) {
                    message = "نئی حاضری منتخب نہیں کی گئی"
                } else {
                    // صرف نیا اندراج؛ محفوظ ریکارڈ کبھی update نہیں ہوتا۔
                    supabase.from("teacher_attendance").insert(newRows)
                    message = "حاضری محفوظ ہوگئی"
                    loadDayAttendance()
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
            message = ""
            try {
                val start: String
                val end: String
                val month = YearMonth.of(reportYear, reportMonth)
                if (reportOpen) {
                    start = month.atDay(1).toString()
                    end = month.atEndOfMonth().toString()
                } else {
                    start = "$reportYear-01-01"
                    end = "$reportYear-12-31"
                }
                attendanceRecords = supabase.from("teacher_attendance").select {
                    filter {
                        gte("attendance_date", start)
                        lte("attendance_date", end)
                    }
                }.decodeList<TeacherAttendanceRecord>()
            } catch (e: Exception) {
                message = "رپورٹ حاصل نہیں ہوئی: ${e.message}"
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reloadAll() }
    LaunchedEffect(showAttendance, selectedDate, selectedShift, teachers, shiftAssignments) {
        if (showAttendance && teachers.isNotEmpty()) loadDayAttendance()
    }

    val visibleTeachers = teachers.filter {
        it.isActive == !showInactive &&
            (search.isBlank() ||
                it.fullName.contains(search.trim(), true) ||
                it.department.contains(search.trim(), true))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(Modifier.fillMaxSize(), color = TeacherCream) {
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        if (reportOpen) reportOpen = false
                        else if (showAttendance) showAttendance = false
                        else onBack()
                    }) { Text("واپس", color = TeacherGreen) }
                    Spacer(Modifier.weight(1f))
                    Text(
                        when {
                            reportOpen -> "حاضری کی رپورٹ"
                            showAttendance -> "اساتذہ کی حاضری"
                            else -> "اساتذہ کا ریکارڈ"
                        },
                        color = TeacherGreen,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (reportOpen) {
                    OutlinedButton(
                        onClick = { reportMonthMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(months[reportMonth - 1]) }
                    DropdownMenu(reportMonthMenu, { reportMonthMenu = false }) {
                        months.forEachIndexed { i, m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    reportMonth = i + 1
                                    reportMonthMenu = false
                                    loadReport()
                                }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { reportYearMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("سال: $reportYear") }
                    DropdownMenu(reportYearMenu, { reportYearMenu = false }) {
                        (2026..2040).forEach { y ->
                            DropdownMenuItem(
                                text = { Text(y.toString()) },
                                onClick = {
                                    reportYear = y
                                    reportYearMenu = false
                                    loadReport()
                                }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { reportShiftMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("شفٹ: $reportShift") }
                    DropdownMenu(reportShiftMenu, { reportShiftMenu = false }) {
                        (listOf("تمام شفٹیں") + teacherShifts + "پرانا غیر مختص ریکارڈ")
                            .forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s) },
                                    onClick = {
                                        reportShift = s
                                        reportShiftMenu = false
                                    }
                                )
                            }
                    }
                    Button(
                        onClick = { loadReport() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TeacherGreen)
                    ) { Text("رپورٹ دکھائیں") }

                    val shown = when (reportShift) {
                        "تمام شفٹیں" -> attendanceRecords
                        "پرانا غیر مختص ریکارڈ" -> attendanceRecords.filter { it.shift == null }
                        else -> attendanceRecords.filter { it.shift == reportShift }
                    }
                    LazyColumn(Modifier.weight(1f)) {
                        items(teachers) { t ->
                            val rows = shown.filter { it.teacherId == t.id }
                            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(t.fullName, fontWeight = FontWeight.Bold, color = TeacherGreen)
                                    Text("حاضر: ${rows.count { it.status == "حاضر" || it.status == "present" }}")
                                    Text("غیر حاضر: ${rows.count { it.status == "غیر حاضر" || it.status == "absent" }}")
                                    Text("چھٹی: ${rows.count { it.status == "چھٹی" || it.status == "leave" }}")
                                    Text("کل اندراج: ${rows.size}")
                                }
                            }
                        }
                    }
                } else if (showAttendance) {
                    Text("تاریخ: $selectedDate", color = TeacherGreen, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { datePickerOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تاریخ منتخب کریں (2026 تا 2040)") }
                    Text("شفٹ منتخب کریں", color = TeacherGreen)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        teacherShifts.forEach { s ->
                            FilterChip(
                                selected = selectedShift == s,
                                onClick = { selectedShift = s },
                                label = { Text(s) }
                            )
                        }
                    }
                    Text("محفوظ شدہ حاضری دوبارہ تبدیل نہیں ہو سکتی۔", color = Color.Red)
                    val assigned = teachers.filter { t ->
                        t.isActive && shiftAssignments.any {
                            it.teacherId == t.id && it.shift == selectedShift
                        }
                    }
                    LazyColumn(Modifier.weight(1f)) {
                        items(assigned) { t ->
                            val id = t.id.orEmpty()
                            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(t.fullName, fontWeight = FontWeight.Bold)
                                    if (id in savedIds) {
                                        Text("محفوظ حاضری: ${attendance[id]}", color = TeacherGreen)
                                    } else {
                                        Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                                            listOf("حاضر", "غیر حاضر", "چھٹی").forEach { status ->
                                                TextButton(
                                                    enabled = !saving,
                                                    onClick = { attendance = attendance + (id to status) }
                                                ) {
                                                    Text(
                                                        if (attendance[id] == status) "✓ $status" else status,
                                                        color = if (attendance[id] == status) TeacherGreen else Color.DarkGray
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
                        onClick = { saveTeacherAttendance() },
                        enabled = !saving && !loading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TeacherGreen)
                    ) { Text(if (saving) "محفوظ ہو رہا ہے..." else "حاضری محفوظ کریں") }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                reportOpen = true
                                loadReport()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TeacherGreen)
                        ) { Text("حاضری رپورٹ") }
                        Button(
                            onClick = { showAttendance = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TeacherGreen)
                        ) { Text("حاضری لگائیں") }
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
                        colors = ButtonDefaults.buttonColors(containerColor = TeacherGreen)
                    ) { Text("＋ نیا استاد شامل کریں") }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showInactive = !showInactive }) {
                            Text(if (showInactive) "فعال اساتذہ دکھائیں" else "غیر فعال اساتذہ دکھائیں")
                        }
                        Spacer(Modifier.weight(1f))
                        Text("کل: ${visibleTeachers.size}", color = TeacherGreen)
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("استاد کا نام یا شعبہ تلاش کریں") },
                        singleLine = true
                    )
                    LazyColumn(Modifier.weight(1f)) {
                        items(visibleTeachers) { t ->
                            val id = t.id.orEmpty()
                            val assignedClass = classAssignments.firstOrNull { it.teacherId == id }
                                ?.let { a -> classes.firstOrNull { it.id == a.classId } }
                            val schoolAssignment = schoolClassAssignments.firstOrNull { it.teacherId == id }
                            val assignedSchoolClass = schoolAssignment?.let { a ->
                                schoolClasses.firstOrNull { it.id == a.schoolClassId }
                            }
                            val assignedSchoolSection = assignedSchoolClass?.let { c ->
                                schoolSections.firstOrNull { it.id == c.sectionId }
                            }
                            val shifts = shiftAssignments.filter { it.teacherId == id }.joinToString("، ") { it.shift }
                            Card(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp)
                                    .clickable { detailTeacher = t }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(t.fullName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TeacherGreen)
                                    Text("والد کا نام: ${t.fatherName.orEmpty()}")
                                    Text("شعبہ: ${t.department}")
                                    Text("فون: ${t.phone.orEmpty()}")
                                    if (t.department == "اسکول") {
                                        Text("سیکشن: ${assignedSchoolSection?.sectionName ?: "ابھی مقرر نہیں"}")
                                        Text("اسکول جماعت: ${assignedSchoolClass?.className ?: "ابھی مقرر نہیں"}")
                                    } else {
                                        Text("جماعت: ${assignedClass?.className ?: "ابھی مقرر نہیں"}")
                                    }
                                    Text("شفٹیں: ${shifts.ifBlank { "مقرر نہیں" }}")
                                    Row {
                                        TextButton(onClick = {
                                            editingTeacher = t
                                            teacherName = t.fullName
                                            fatherName = t.fatherName.orEmpty()
                                            phone = t.phone.orEmpty()
                                            department = t.department
                                            showTeacherForm = true
                                        }) { Text("ترمیم") }
                                        TextButton(onClick = {
                                            shiftTeacher = t
                                            selectedShifts = shiftAssignments.filter { it.teacherId == id }.map { it.shift }.toSet()
                                        }) { Text("شفٹیں") }
                                        TextButton(onClick = {
                                            if (t.department == "اسکول") {
                                                schoolClassTeacher = t
                                                selectedSchoolClassId = assignedSchoolClass?.id.orEmpty()
                                                selectedSchoolSectionId = assignedSchoolClass?.sectionId.orEmpty()
                                            } else {
                                                classTeacher = t
                                                selectedClassId = assignedClass?.id.orEmpty()
                                            }
                                        }) { Text("جماعت مقرر کریں") }
                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    saving = true
                                                    try {
                                                        supabase.from("teachers").update({
                                                            set("is_active", !t.isActive)
                                                        }) { filter { eq("id", id) } }
                                                        message = if (t.isActive) "استاد غیر فعال ہوگیا" else "استاد فعال ہوگیا"
                                                        reloadAll()
                                                    } catch (e: Exception) {
                                                        message = "حالت تبدیل نہیں ہوئی: ${e.message}"
                                                    }
                                                    saving = false
                                                }
                                            }
                                        ) { Text(if (t.isActive) "غیر فعال کریں" else "فعال کریں") }
                                    }
                                }
                            }
                        }
                    }
                }

                if (loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = TeacherGreen)
                }
                if (message.isNotBlank()) {
                    Text(message, color = TeacherGreen, fontSize = 13.sp)
                }
            }
        }
    }

    if (showTeacherForm) {
        AlertDialog(
            onDismissRequest = { if (!saving) showTeacherForm = false },
            title = { Text(if (editingTeacher == null) "نیا استاد" else "استاد کی معلومات میں ترمیم") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    OutlinedTextField(teacherName, { teacherName = it }, label = { Text("استاد کا نام") }, singleLine = true)
                    OutlinedTextField(fatherName, { fatherName = it }, label = { Text("والد کا نام") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("رابطہ نمبر") }, singleLine = true)
                    Box {
                        OutlinedButton(onClick = { departmentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(department.ifBlank { "شعبہ منتخب کریں" })
                        }
                        DropdownMenu(departmentMenu, { departmentMenu = false }) {
                            teacherDepartments.forEach { d ->
                                DropdownMenuItem(text = { Text(d) }, onClick = {
                                    department = d
                                    departmentMenu = false
                                })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    if (teacherName.isBlank() || department.isBlank()) {
                        message = "استاد کا نام اور شعبہ لازمی ہے"
                        return@TextButton
                    }
                    scope.launch {
                        saving = true
                        try {
                            val old = editingTeacher
                            if (old == null) {
                                supabase.from("teachers").insert(
                                    TeacherRecord(
                                        fullName = teacherName.trim(),
                                        fatherName = fatherName.trim(),
                                        phone = phone.trim(),
                                        department = department
                                    )
                                )
                            } else {
                                val teacherId = old.id ?: throw Exception("استاد کی شناخت موجود نہیں")
                                supabase.from("teachers").update({
                                    set("full_name", teacherName.trim())
                                    set("father_name", fatherName.trim())
                                    set("phone", phone.trim())
                                    set("department", department)
                                }) { filter { eq("id", teacherId) } }
                                // پرانی جماعت کی اسائنمنٹ محفوظ رہتی ہے؛ متعلقہ شعبے کا نظام
                                // صرف اپنی اسائنمنٹ استعمال کرے گا۔
                            }
                            showTeacherForm = false
                            reloadAll()
                            message = "استاد کا ریکارڈ محفوظ ہوگیا"
                        } catch (e: Exception) {
                            message = "ریکارڈ محفوظ نہیں ہوا: ${e.message}"
                        }
                        saving = false
                    }
                }) { Text("محفوظ کریں", color = TeacherGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showTeacherForm = false }) { Text("منسوخ") }
            }
        )
    }

    shiftTeacher?.let { t ->
        AlertDialog(
            onDismissRequest = { shiftTeacher = null },
            title = { Text("${t.fullName} کی شفٹیں") },
            text = {
                Column {
                    teacherShifts.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = s in selectedShifts,
                                onCheckedChange = { checked ->
                                    selectedShifts = if (checked) selectedShifts + s else selectedShifts - s
                                }
                            )
                            Text(s)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    val id = t.id ?: return@TextButton
                    scope.launch {
                        saving = true
                        try {
                            supabase.from("teacher_shift_assignments").delete {
                                filter { eq("teacher_id", id) }
                            }
                            if (selectedShifts.isNotEmpty()) {
                                supabase.from("teacher_shift_assignments").insert(
                                    selectedShifts.map { TeacherShiftAssignment(teacherId = id, shift = it) }
                                )
                            }
                            shiftTeacher = null
                            reloadAll()
                            message = "شفٹیں محفوظ ہوگئیں"
                        } catch (e: Exception) {
                            message = "شفٹیں محفوظ نہیں ہوئیں: ${e.message}"
                        }
                        saving = false
                    }
                }) { Text("محفوظ کریں") }
            },
            dismissButton = { TextButton(onClick = { shiftTeacher = null }) { Text("منسوخ") } }
        )
    }

    classTeacher?.let { t ->
        val matchingClasses = classes.filter { it.department == t.department }
        AlertDialog(
            onDismissRequest = { classTeacher = null },
            title = { Text("${t.fullName} کی جماعت") },
            text = {
                Column {
                    Text("صرف ${t.department} کی ایک جماعت منتخب کریں۔")
                    Box {
                        OutlinedButton(onClick = { classMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(matchingClasses.firstOrNull { it.id == selectedClassId }?.className ?: "جماعت منتخب کریں")
                        }
                        DropdownMenu(classMenu, { classMenu = false }) {
                            matchingClasses.forEach { c ->
                                DropdownMenuItem(text = { Text(c.className) }, onClick = {
                                    selectedClassId = c.id
                                    classMenu = false
                                })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving && selectedClassId.isNotBlank(), onClick = {
                    val teacherId = t.id ?: return@TextButton
                    scope.launch {
                        saving = true
                        try {
                            // پہلے موجودہ ایک جماعت کا تعلق ختم، پھر نیا تعلق محفوظ۔
                            supabase.from("teacher_class_assignments").delete {
                                filter { eq("teacher_id", teacherId) }
                            }
                            supabase.from("teacher_class_assignments").insert(
                                TeacherClassAssignment(teacherId = teacherId, classId = selectedClassId)
                            )
                            classTeacher = null
                            reloadAll()
                            message = "استاد کی جماعت محفوظ ہوگئی"
                        } catch (e: Exception) {
                            message = "جماعت محفوظ نہیں ہوئی: ${e.message}"
                        }
                        saving = false
                    }
                }) { Text("محفوظ کریں") }
            },
            dismissButton = { TextButton(onClick = { classTeacher = null }) { Text("منسوخ") } }
        )
    }

    schoolClassTeacher?.let { t ->
        val sectionClasses = schoolClasses.filter { it.sectionId == selectedSchoolSectionId }
        AlertDialog(
            onDismissRequest = { if (!saving) schoolClassTeacher = null },
            title = { Text("${t.fullName} کی اسکول جماعت") },
            text = {
                Column {
                    Text("پہلے سیکشن، پھر اس کی ایک جماعت منتخب کریں۔")
                    Box {
                        OutlinedButton(
                            onClick = { schoolSectionMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                schoolSections.firstOrNull { it.id == selectedSchoolSectionId }?.sectionName
                                    ?: "سیکشن منتخب کریں"
                            )
                        }
                        DropdownMenu(schoolSectionMenu, { schoolSectionMenu = false }) {
                            schoolSections.forEach { section ->
                                DropdownMenuItem(
                                    text = { Text(section.sectionName) },
                                    onClick = {
                                        selectedSchoolSectionId = section.id
                                        selectedSchoolClassId = ""
                                        schoolSectionMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedButton(
                            onClick = { if (selectedSchoolSectionId.isNotBlank()) schoolClassMenu = true },
                            enabled = selectedSchoolSectionId.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                sectionClasses.firstOrNull { it.id == selectedSchoolClassId }?.className
                                    ?: "جماعت منتخب کریں"
                            )
                        }
                        DropdownMenu(schoolClassMenu, { schoolClassMenu = false }) {
                            sectionClasses.forEach { schoolClass ->
                                DropdownMenuItem(
                                    text = { Text(schoolClass.className) },
                                    onClick = {
                                        selectedSchoolClassId = schoolClass.id
                                        schoolClassMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && selectedSchoolSectionId.isNotBlank() &&
                        selectedSchoolClassId.isNotBlank(),
                    onClick = {
                        val teacherId = t.id ?: return@TextButton
                        scope.launch {
                            saving = true
                            try {
                                // ہر اسکول استاد کی صرف ایک فعال جماعت مقرر ہوگی۔
                                supabase.from("teacher_school_class_assignments").delete {
                                    filter { eq("teacher_id", teacherId) }
                                }
                                supabase.from("teacher_school_class_assignments").insert(
                                    TeacherSchoolClassAssignment(
                                        teacherId = teacherId,
                                        schoolClassId = selectedSchoolClassId
                                    )
                                )
                                schoolClassTeacher = null
                                reloadAll()
                                message = "اسکول استاد کی جماعت محفوظ ہوگئی"
                            } catch (e: Exception) {
                                message = "اسکول جماعت محفوظ نہیں ہوئی: ${e.message}"
                            }
                            saving = false
                        }
                    }
                ) { Text("محفوظ کریں", color = TeacherGreen) }
            },
            dismissButton = {
                TextButton(onClick = { schoolClassTeacher = null }) { Text("منسوخ") }
            }
        )
    }

    detailTeacher?.let { t ->
        AlertDialog(
            onDismissRequest = { detailTeacher = null },
            title = { Text("استاد کی معلومات") },
            text = {
                Column {
                    Text("نام: ${t.fullName}")
                    Text("والد کا نام: ${t.fatherName.orEmpty()}")
                    Text("شعبہ: ${t.department}")
                    Text("فون: ${t.phone.orEmpty()}")
                    Text("حالت: ${if (t.isActive) "فعال" else "غیر فعال"}")
                }
            },
            confirmButton = { TextButton(onClick = { detailTeacher = null }) { Text("بند کریں") } }
        )
    }

    if (datePickerOpen) {
        DatePickerDialog(
            onDismissRequest = { datePickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = LocalDate.ofEpochDay(millis / 86400000L).toString()
                    }
                    datePickerOpen = false
                }) { Text("منتخب کریں") }
            },
            dismissButton = { TextButton(onClick = { datePickerOpen = false }) { Text("منسوخ") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
