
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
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

private val teacherShifts = listOf(
    "فجر", "صبح", "ظہر", "عشاء", "مطالعہ"
)

@Serializable
data class TeacherRecord(
    val id: String? = null,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("father_name")
    val fatherName: String? = null,
    val phone: String? = null,
    @SerialName("is_active")
    val isActive: Boolean = true,
    val department: String
)

@Serializable
data class TeacherAttendanceRecord(
    @SerialName("teacher_id")
    val teacherId: String,
    @SerialName("attendance_date")
    val attendanceDate: String,
    val status: String,
    @SerialName("marked_by")
    val markedBy: String? = null,
    val shift: String? = null
)

@Serializable
data class TeacherShiftAssignment(
    val id: String? = null,
    @SerialName("teacher_id")
    val teacherId: String,
    val shift: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeachersScreen(
    onBack: () -> Unit = {},
    startWithAttendance: Boolean = false
) {
    val scope = rememberCoroutineScope()

    var teachers by remember { mutableStateOf(emptyList<TeacherRecord>()) }
    var assignments by remember {
        mutableStateOf(emptyList<TeacherShiftAssignment>())
    }

    var attendance by remember { mutableStateOf(emptyMap<String, String>()) }
    var savedIds by remember { mutableStateOf(emptySet<String>()) }

    var showAttendance by remember { mutableStateOf(startWithAttendance) }
    var selectedShift by remember { mutableStateOf("فجر") }

    var showForm by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var assignmentTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var selectedAssignments by remember { mutableStateOf(setOf<String>()) }

    var teacherName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var departmentMenu by remember { mutableStateOf(false) }

    var searchText by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.now()
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant().toEpochMilli(),
        yearRange = 2020..(LocalDate.now().year + 40)
    )

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    var reportMode by remember { mutableStateOf("") }
    var reportRecords by remember {
        mutableStateOf(emptyList<TeacherAttendanceRecord>())
    }
    var reportLoading by remember { mutableStateOf(false) }
    var reportMessage by remember { mutableStateOf("") }
    var reportMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var reportYear by remember { mutableIntStateOf(LocalDate.now().year) }
    var reportShift by remember { mutableStateOf("تمام شفٹیں") }
    var monthMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    var reportShiftMenu by remember { mutableStateOf(false) }

    val months = listOf(
        "جنوری", "فروری", "مارچ", "اپریل",
        "مئی", "جون", "جولائی", "اگست",
        "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )

    fun loadTeachers() {
        scope.launch {
            loading = true
            try {
                teachers = supabase.from("teachers")
                    .select().decodeList<TeacherRecord>()

                assignments = supabase.from("teacher_shift_assignments")
                    .select().decodeList<TeacherShiftAssignment>()
            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہوا: ${e.message}"
            }
            loading = false
        }
    }

    fun loadAttendance() {
        scope.launch {
            loading = true
            message = ""
            try {
                val records = supabase.from("teacher_attendance")
                    .select {
                        filter {
                            eq("attendance_date", selectedDate)
                            eq("shift", selectedShift)
                        }
                    }.decodeList<TeacherAttendanceRecord>()

                val activeIds = teachers
                    .filter { it.isActive }
                    .mapNotNull { it.id }
                    .toSet()

                val filtered = records.filter { it.teacherId in activeIds }

                attendance = filtered.associate {
                    it.teacherId to it.status
                }
                savedIds = filtered.map { it.teacherId }.toSet()
            } catch (e: Exception) {
                message = "حاضری حاصل نہیں ہوئی: ${e.message}"
            }
            loading = false
        }
    }

    fun loadReport(startDate: String, endDate: String) {
        scope.launch {
            reportLoading = true
            reportMessage = ""
            try {
                reportRecords = supabase.from("teacher_attendance")
                    .select {
                        filter {
                            gte("attendance_date", startDate)
                            lte("attendance_date", endDate)
                        }
                    }.decodeList<TeacherAttendanceRecord>()

                if (reportRecords.isEmpty()) {
                    reportMessage = "اس مدت کا کوئی ریکارڈ موجود نہیں"
                }
            } catch (e: Exception) {
                reportMessage = "رپورٹ حاصل نہیں ہوئی: ${e.message}"
            }
            reportLoading = false
        }
    }

    fun reportDates() {
        if (reportMode == "monthly") {
            val month = YearMonth.of(reportYear, reportMonth)
            loadReport(
                month.atDay(1).toString(),
                month.atEndOfMonth().toString()
            )
        } else if (reportMode == "yearly") {
            loadReport("$reportYear-01-01", "$reportYear-12-31")
        }
    }

    LaunchedEffect(Unit) {
        loadTeachers()
    }

    LaunchedEffect(showAttendance, selectedDate, selectedShift, teachers) {
        if (showAttendance && teachers.isNotEmpty()) {
            loadAttendance()
        }
    }

    val filteredTeachers = teachers.filter {
        it.isActive && (
            searchText.isBlank() ||
            it.fullName.contains(searchText.trim(), true) ||
            it.department.contains(searchText.trim(), true)
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = TeacherCream
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        if (showAttendance) {
                            showAttendance = false
                            message = ""
                        } else {
                            onBack()
                        }
                    }) {
                        Text("واپس", color = TeacherGreen)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (showAttendance) "اساتذہ کی حاضری"
                        else "اساتذہ کا ریکارڈ",
                        color = TeacherGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (!showAttendance) {
                    Button(
                        onClick = {
                            reportMode = "monthly"
                            reportMonth = LocalDate.now().monthValue
                            reportYear = LocalDate.now().year
                            reportShift = "تمام شفٹیں"
                            reportDates()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text("ماہانہ حاضری رپورٹ")
                    }

                    Spacer(Modifier.height(6.dp))

                    Button(
                        onClick = {
                            reportMode = "yearly"
                            reportYear = LocalDate.now().year
                            reportShift = "تمام شفٹیں"
                            reportDates()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text("سالانہ حاضری رپورٹ")
                    }

                    if (reportMode.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (reportMode == "monthly") "ماہانہ رپورٹ" else "سالانہ رپورٹ",
                            color = TeacherGreen,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (reportMode == "monthly") {
                            OutlinedButton(
                                onClick = { monthMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(months[reportMonth - 1])
                            }
                            DropdownMenu(
                                expanded = monthMenu,
                                onDismissRequest = { monthMenu = false }
                            ) {
                                months.forEachIndexed { index, name ->
                                    DropdownMenuItem(
                                        text = { Text(name) },
                                        onClick = {
                                            reportMonth = index + 1
                                            monthMenu = false
                                            reportDates()
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { yearMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("سال: $reportYear")
                        }
                        DropdownMenu(
                            expanded = yearMenu,
                            onDismissRequest = { yearMenu = false }
                        ) {
                            (2020..(LocalDate.now().year + 40))
                                .toList().reversed().forEach { year ->
                                    DropdownMenuItem(
                                        text = { Text(year.toString()) },
                                        onClick = {
                                            reportYear = year
                                            yearMenu = false
                                            reportDates()
                                        }
                                    )
                                }
                        }

                        OutlinedButton(
                            onClick = { reportShiftMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("رپورٹ کی شفٹ: $reportShift")
                        }
                        DropdownMenu(
                            expanded = reportShiftMenu,
                            onDismissRequest = { reportShiftMenu = false }
                        ) {
                            (listOf("تمام شفٹیں") + teacherShifts + "پرانا غیر مختص ریکارڈ")
                                .forEach { shift ->
                                    DropdownMenuItem(
                                        text = { Text(shift) },
                                        onClick = {
                                            reportShift = shift
                                            reportShiftMenu = false
                                        }
                                    )
                                }
                        }

                        if (reportLoading) {
                            CircularProgressIndicator(color = TeacherGreen)
                        } else {
                            if (reportMessage.isNotEmpty()) {
                                Text(reportMessage, color = TeacherGreen)
                            }

                            val shownRecords = when (reportShift) {
                                "تمام شفٹیں" -> reportRecords
                                "پرانا غیر مختص ریکارڈ" ->
                                    reportRecords.filter { it.shift == null }
                                else ->
                                    reportRecords.filter { it.shift == reportShift }
                            }

                            teachers.forEach { teacher ->
                                val id = teacher.id ?: ""
                                val records = shownRecords.filter {
                                    it.teacherId == id
                                }
                                val present = records.count {
                                    it.status == "حاضر" || it.status == "present"
                                }
                                val absent = records.count {
                                    it.status == "غیر حاضر" || it.status == "absent"
                                }
                                val leave = records.count {
                                    it.status == "چھٹی" || it.status == "leave"
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            teacher.fullName,
                                            color = TeacherGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("شعبہ: ${teacher.department}")
                                        Text("حاضر: $present")
                                        Text("غیر حاضر: $absent")
                                        Text("چھٹی: $leave")
                                        Text("کل اندراج: ${records.size}")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            editingTeacher = null
                            teacherName = ""
                            fatherName = ""
                            phone = ""
                            department = ""
                            message = ""
                            showForm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text("＋ نیا استاد شامل کریں")
                    }

                    Button(
                        onClick = {
                            showAttendance = true
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text("اساتذہ کی حاضری لگائیں")
                    }

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("استاد کا نام یا شعبہ تلاش کریں") },
                        singleLine = true
                    )

                    Text(
                        "کل فعال اساتذہ: ${filteredTeachers.size}",
                        color = TeacherGreen,
                        fontWeight = FontWeight.Bold
                    )

                    if (loading) {
                        CircularProgressIndicator(color = TeacherGreen)
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(filteredTeachers) { teacher ->
                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clickable { selectedTeacher = teacher },
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            teacher.fullName,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TeacherGreen
                                        )
                                        Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                                        Text("شعبہ: ${teacher.department}")
                                        Text("فون: ${teacher.phone.orEmpty()}")

                                        TextButton(onClick = {
                                            editingTeacher = teacher
                                            teacherName = teacher.fullName
                                            fatherName = teacher.fatherName.orEmpty()
                                            phone = teacher.phone.orEmpty()
                                            department = teacher.department
                                            showForm = true
                                        }) {
                                            Text("معلومات میں ترمیم")
                                        }

                                        Text(
                                            "مقررہ شفٹیں: " +
                                                assignments.filter {
                                                    it.teacherId == teacher.id
                                                }.joinToString("، ") { it.shift }
                                                    .ifBlank { "ابھی کوئی شفٹ مقرر نہیں" }
                                        )

                                        TextButton(onClick = {
                                            assignmentTeacher = teacher
                                            selectedAssignments = assignments
                                                .filter { it.teacherId == teacher.id }
                                                .map { it.shift }.toSet()
                                        }) {
                                            Text("شفٹیں مقرر کریں")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        "تاریخ: $selectedDate",
                        color = TeacherGreen,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تاریخ منتخب کریں")
                    }

                    Text("شفٹ منتخب کریں", color = TeacherGreen)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        color = Color.Red,
                        fontSize = 13.sp
                    )

                    if (loading) {
                        CircularProgressIndicator(color = TeacherGreen)
                    } else {
                        val assignedTeachers = teachers.filter { teacher ->
                            teacher.isActive &&
                                assignments.any {
                                    it.teacherId == teacher.id &&
                                        it.shift == selectedShift
                                }
                        }

                        if (assignedTeachers.isEmpty()) {
                            Text(
                                "اس شفٹ میں ابھی کوئی استاد مقرر نہیں۔ پہلے اساتذہ کے ریکارڈ میں شفٹ مقرر کریں۔",
                                color = TeacherGreen
                            )
                        }

                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(assignedTeachers) { teacher ->
                                val id = teacher.id ?: ""
                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(
                                            teacher.fullName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                        Text("شعبہ: ${teacher.department}")

                                        if (id in savedIds) {
                                            Text(
                                                "حاضری محفوظ ہے: ${attendance[id].orEmpty()}",
                                                color = TeacherGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                listOf("حاضر", "غیر حاضر", "چھٹی")
                                                    .forEach { option ->
                                                        TextButton(
                                                            enabled = !saving,
                                                            onClick = {
                                                                attendance =
                                                                    attendance + (id to option)
                                                            }
                                                        ) {
                                                            Text(
                                                                if (attendance[id] == option)
                                                                    "✓ $option" else option,
                                                                color = if (attendance[id] == option)
                                                                    TeacherGreen else Color.DarkGray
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

                    Button(
                        onClick = {
                            scope.launch {
                                saving = true
                                message = ""
                                try {
                                    val userId = supabase.auth
                                        .currentUserOrNull()?.id
                                        ?: throw Exception("منتظم لاگ اِن نہیں ہے")

                                    val newRecords = teachers
                                        .filter { teacher ->
                                            teacher.isActive &&
                                                assignments.any {
                                                    it.teacherId == teacher.id &&
                                                        it.shift == selectedShift
                                                }
                                        }
                                        .mapNotNull { teacher ->
                                            val id = teacher.id ?: return@mapNotNull null
                                            val status = attendance[id]
                                                ?: return@mapNotNull null
                                            if (id in savedIds) null
                                            else TeacherAttendanceRecord(
                                                teacherId = id,
                                                attendanceDate = selectedDate,
                                                status = status,
                                                markedBy = userId,
                                                shift = selectedShift
                                            )
                                        }

                                    if (newRecords.isEmpty()) {
                                        message = "نئی حاضری منتخب نہیں کی گئی"
                                    } else {
                                        supabase.from("teacher_attendance")
                                            .insert(newRecords)
                                        message = "حاضری محفوظ ہوگئی"
                                        loadAttendance()
                                    }
                                } catch (e: Exception) {
                                    message = "حاضری محفوظ نہیں ہوئی: ${e.message}"
                                }
                                saving = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving && !loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeacherGreen
                        )
                    ) {
                        Text(if (saving) "محفوظ ہو رہا ہے..." else "حاضری محفوظ کریں")
                    }
                }

                if (message.isNotBlank()) {
                    Text(message, color = TeacherGreen)
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { if (!saving) showForm = false },
            title = {
                Text(if (editingTeacher == null) "نیا استاد شامل کریں"
                else "استاد کی معلومات میں ترمیم")
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("استاد کا نام") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text("والد کا نام") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رابطہ نمبر") },
                        singleLine = true
                    )

                    Text("استاد کا شعبہ")
                    Box {
                        OutlinedButton(
                            onClick = { departmentMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(department.ifBlank { "شعبہ منتخب کریں" })
                        }
                        DropdownMenu(
                            expanded = departmentMenu,
                            onDismissRequest = { departmentMenu = false }
                        ) {
                            teacherDepartments.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item) },
                                    onClick = {
                                        department = item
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
                                    val id = old.id
                                        ?: throw Exception("استاد کی ID موجود نہیں")
                                    supabase.from("teachers").update({
                                        set("full_name", teacherName.trim())
                                        set("father_name", fatherName.trim())
                                        set("phone", phone.trim())
                                        set("department", department)
                                    }) {
                                        filter { eq("id", id) }
                                    }
                                }
                                showForm = false
                                loadTeachers()
                            } catch (e: Exception) {
                                message = "ریکارڈ محفوظ نہیں ہوا: ${e.message}"
                            }
                            saving = false
                        }
                    }
                ) {
                    Text("محفوظ کریں", color = TeacherGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) {
                    Text("منسوخ")
                }
            }
        )
    }

    assignmentTeacher?.let { teacher ->
        AlertDialog(
            onDismissRequest = { assignmentTeacher = null },
            title = { Text("${teacher.fullName} کی شفٹیں") },
            text = {
                Column {
                    Text("اس استاد کے لیے مطلوبہ شفٹیں منتخب کریں:")
                    teacherShifts.forEach { shift ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = shift in selectedAssignments,
                                onCheckedChange = { checked ->
                                    selectedAssignments =
                                        if (checked) selectedAssignments + shift
                                        else selectedAssignments - shift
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
                        val teacherId = teacher.id
                        if (teacherId == null) {
                            message = "استاد کی ID موجود نہیں"
                            assignmentTeacher = null
                            return@TextButton
                        }
                        scope.launch {
                            saving = true
                            try {
                                supabase.from("teacher_shift_assignments")
                                    .delete {
                                        filter { eq("teacher_id", teacherId) }
                                    }

                                if (selectedAssignments.isNotEmpty()) {
                                    val rows = selectedAssignments.map { shift ->
                                        TeacherShiftAssignment(
                                            teacherId = teacherId,
                                            shift = shift
                                        )
                                    }
                                    supabase.from("teacher_shift_assignments")
                                        .insert(rows)
                                }

                                assignmentTeacher = null
                                loadTeachers()
                                message = "استاد کی شفٹیں محفوظ ہوگئیں"
                            } catch (e: Exception) {
                                message = "شفٹیں محفوظ نہیں ہوئیں: ${e.message}"
                            }
                            saving = false
                        }
                    }
                ) {
                    Text("محفوظ کریں", color = TeacherGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { assignmentTeacher = null }) {
                    Text("منسوخ")
                }
            }
        )
    }

    selectedTeacher?.let { teacher ->
        AlertDialog(
            onDismissRequest = { selectedTeacher = null },
            title = { Text("استاد کی مکمل معلومات") },
            text = {
                Column {
                    Text("نام: ${teacher.fullName}")
                    Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                    Text("شعبہ: ${teacher.department}")
                    Text("رابطہ نمبر: ${teacher.phone.orEmpty()}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedTeacher = null }) {
                    Text("بند کریں")
                }
            }
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = LocalDate.ofEpochDay(millis / 86400000L)
                            .toString()
                    }
                    showDatePicker = false
                }) {
                    Text("تاریخ منتخب کریں")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("منسوخ")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
