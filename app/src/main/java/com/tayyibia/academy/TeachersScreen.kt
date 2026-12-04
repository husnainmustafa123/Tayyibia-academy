
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import io.github.jan.supabase.auth.auth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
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
    val markedBy: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeachersScreen(
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    var teachers by remember {
        mutableStateOf(emptyList<TeacherRecord>())
    }

    var attendance by remember {
        mutableStateOf(emptyMap<String, String>())
    }

    var savedIds by remember {
        mutableStateOf(emptySet<String>())
    }

    var showAttendance by remember {
        mutableStateOf(false)
    }

    var showForm by remember {
        mutableStateOf(false)
    }

    var editingTeacher by remember {
        mutableStateOf<TeacherRecord?>(null)
    }

    var selectedTeacher by remember {
        mutableStateOf<TeacherRecord?>(null)
    }

    var teacherName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var departmentMenu by remember { mutableStateOf(false) }

    var searchText by remember { mutableStateOf("") }
    var selectedDate by remember {
        mutableStateOf(LocalDate.now().toString())
    }
    var showDatePicker by remember { mutableStateOf(false) }

val datePickerState = rememberDatePickerState(
    initialSelectedDateMillis = LocalDate.now()
        .atStartOfDay(java.time.ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli(),
    yearRange = LocalDate.now().year..(LocalDate.now().year + 40)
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

var reportMonth by remember {
    mutableIntStateOf(LocalDate.now().monthValue)
}

var reportYear by remember {
    mutableIntStateOf(LocalDate.now().year)
}

var monthMenu by remember { mutableStateOf(false) }
var yearMenu by remember { mutableStateOf(false) }

    fun loadTeachers() {
        scope.launch {
            loading = true
            message = ""
            try {
                teachers = supabase
                    .from("teachers")
                    .select()
                    .decodeList<TeacherRecord>()
            } catch (e: Exception) {
                message = "اساتذہ کا ریکارڈ حاصل نہیں ہوا: ${e.message}"
            }
            loading = false
        }
    }

    fun loadAttendance() {
    scope.launch {
        loading = true
        message = ""

        try {
            val records = supabase
                .from("teacher_attendance")
                .select {
                    filter {
                        eq("attendance_date", selectedDate)
                    }
                }
                .decodeList<TeacherAttendanceRecord>()

            val activeIds = teachers.mapNotNull { it.id }.toSet()

            val todayRecords = records.filter {
                it.teacherId in activeIds
            }

            attendance = todayRecords.associate {
                it.teacherId to it.status
            }

            savedIds = todayRecords.map {
                it.teacherId
            }.toSet()

        } catch (e: Exception) {
            message = "حاضری کا ریکارڈ حاصل نہیں ہوا: ${e.message}"
        }

        loading = false
    }
    }

    LaunchedEffect(Unit) {
        loadTeachers()
    }
    fun loadTeacherReport(startDate: String, endDate: String) {
    scope.launch {
        reportLoading = true
        reportMessage = ""

        try {
            reportRecords = supabase
                .from("teacher_attendance")
                .select {
                    filter {
                        gte("attendance_date", startDate)
                        lte("attendance_date", endDate)
                    }
                }
                .decodeList<TeacherAttendanceRecord>()

            if (reportRecords.isEmpty()) {
                reportMessage = "اس مدت کا کوئی حاضری ریکارڈ موجود نہیں"
            }
        } catch (e: Exception) {
            reportMessage = "رپورٹ حاصل نہیں ہوئی: ${e.message}"
        }

        reportLoading = false
    }
    }

    LaunchedEffect(showAttendance, selectedDate, teachers) {
    if (
        showAttendance &&
        teachers.isNotEmpty() &&
        runCatching {
            LocalDate.parse(selectedDate)
        }.isSuccess
    ) {
        loadAttendance()
    }
    }
    val filteredTeachers = teachers.filter {
        it.isActive &&
        (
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
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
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
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (!showAttendance) {
                    Button(
    onClick = {
        reportMode = "monthly"
        reportMonth = LocalDate.now().monthValue
        reportYear = LocalDate.now().year

        val month = YearMonth.of(reportYear, reportMonth)

        loadTeacherReport(
            month.atDay(1).toString(),
            month.atEndOfMonth().toString()
        )
    },
    modifier = Modifier.fillMaxWidth(),
    colors = ButtonDefaults.buttonColors(
        containerColor = TeacherGreen
    )
) {
    Text("ماہانہ حاضری رپورٹ")
}

Spacer(Modifier.height(8.dp))

Button(
    onClick = {
        reportMode = "yearly"
        reportYear = LocalDate.now().year

        loadTeacherReport(
            "$reportYear-01-01",
            "$reportYear-12-31"
        )
    },
    modifier = Modifier.fillMaxWidth(),
    colors = ButtonDefaults.buttonColors(
        containerColor = TeacherGreen
    )
) {
    Text("سالانہ حاضری رپورٹ")
}

Spacer(Modifier.height(8.dp))
if (reportMode.isNotEmpty()) {
    Spacer(Modifier.height(16.dp))

    Text(
        if (reportMode == "monthly")
            "ماہانہ حاضری رپورٹ"
        else
            "سالانہ حاضری رپورٹ",
        color = TeacherGreen,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold
    )
    if (reportMode == "monthly") {
    Spacer(Modifier.height(10.dp))

    Text("مہینہ منتخب کریں", color = TeacherGreen)

    Box {
        OutlinedButton(
            onClick = { monthMenu = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                listOf(
                    "جنوری", "فروری", "مارچ", "اپریل",
                    "مئی", "جون", "جولائی", "اگست",
                    "ستمبر", "اکتوبر", "نومبر", "دسمبر"
                )[reportMonth - 1]
            )
        }

        DropdownMenu(
            expanded = monthMenu,
            onDismissRequest = { monthMenu = false }
        ) {
            listOf(
                "جنوری", "فروری", "مارچ", "اپریل",
                "مئی", "جون", "جولائی", "اگست",
                "ستمبر", "اکتوبر", "نومبر", "دسمبر"
            ).forEachIndexed { index, name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        reportMonth = index + 1
                        monthMenu = false

                        val month = YearMonth.of(
                            reportYear,
                            reportMonth
                        )

                        loadTeacherReport(
                            month.atDay(1).toString(),
                            month.atEndOfMonth().toString()
                        )
                    }
                )
            }
        }
    }
}

Spacer(Modifier.height(8.dp))

Text("سال منتخب کریں", color = TeacherGreen)

Box {
    OutlinedButton(
        onClick = { yearMenu = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(reportYear.toString())
    }

    DropdownMenu(
        expanded = yearMenu,
        onDismissRequest = { yearMenu = false }
    ) {
        (2020..(LocalDate.now().year + 40)).toList().reversed().forEach { year ->
            DropdownMenuItem(
                text = { Text(year.toString()) },
                onClick = {
                    reportYear = year
                    yearMenu = false

                    if (reportMode == "monthly") {
                        val month = YearMonth.of(
                            reportYear,
                            reportMonth
                        )

                        loadTeacherReport(
                            month.atDay(1).toString(),
                            month.atEndOfMonth().toString()
                        )
                    } else {
                        loadTeacherReport(
                            "$reportYear-01-01",
                            "$reportYear-12-31"
                        )
                    }
                }
            )
        }
    }
}

    if (reportLoading) {
        CircularProgressIndicator(color = TeacherGreen)
    } else {
        if (reportMessage.isNotEmpty()) {
            Text(reportMessage, color = TeacherGreen)
        }

        teachers.forEach { teacher ->
            val teacherId = teacher.id ?: ""

            val records = reportRecords.filter {
                it.teacherId == teacherId
            }

            val present = records.count { it.status == "حاضر" }
            val absent = records.count { it.status == "غیر حاضر" }
            val leave = records.count { it.status == "چھٹی" }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        teacher.fullName,
                        color = TeacherGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("شعبہ: ${teacher.department}")
                    Text("حاضر: $present دن")
                    Text("غیر حاضر: $absent دن")
                    Text("چھٹی: $leave دن")
                    Text("کل حاضری اندراج: ${records.size} دن")
                }
            }
        }
    }
}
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

                    Spacer(Modifier.height(8.dp))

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

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("استاد کا نام یا شعبہ تلاش کریں")
                        },
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "کل اساتذہ: ${filteredTeachers.size}",
                        color = TeacherGreen,
                        fontWeight = FontWeight.Bold
                    )

                    if (loading) {
                        CircularProgressIndicator(
                            color = TeacherGreen
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredTeachers) { teacher ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clickable {
                                            selectedTeacher = teacher
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(15.dp)
                                    ) {
                                        Text(
                                            teacher.fullName,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TeacherGreen
                                        )
                                        Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                                        Text("شعبہ: ${teacher.department}")
                                        Text("رابطہ نمبر: ${teacher.phone.orEmpty()}")

                                        TextButton(
                                            onClick = {
                                                editingTeacher = teacher
                                                teacherName = teacher.fullName
                                                fatherName = teacher.fatherName.orEmpty()
                                                phone = teacher.phone.orEmpty()
                                                department = teacher.department
                                                showForm = true
                                            }
                                        ) {
                                            Text("معلومات میں ترمیم")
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
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
    onClick = { showDatePicker = true },
    modifier = Modifier.fillMaxWidth()
) {
    Text("تاریخ منتخب کریں: $selectedDate")
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "ہر استاد کے سامنے حاضری منتخب کریں",
                        color = TeacherGreen,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "محفوظ شدہ حاضری دوبارہ تبدیل نہیں ہو سکتی۔",
                        color = Color.Red,
                        fontSize = 13.sp
                    )

                    if (loading) {
                        CircularProgressIndicator(
                            color = TeacherGreen
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f)
                        ) {
                            items(teachers.filter { it.isActive }) { teacher ->
                                val id = teacher.id ?: ""

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            teacher.fullName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                        Text("شعبہ: ${teacher.department}")

                                        if (id in savedIds) {
                                            Text(
                                                "حاضری محفوظ ہو چکی ہے: ${attendance[id].orEmpty()}",
                                                color = TeacherGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                listOf(
                                                    "حاضر",
                                                    "غیر حاضر",
                                                    "چھٹی"
                                                ).forEach { option ->
                                                    TextButton(
                                                        enabled = !saving,
                                                        onClick = {
                                                            attendance =
                                                                attendance + (id to option)
                                                        }
                                                    ) {
                                                        Text(
                                                            if (attendance[id] == option)
                                                                "✓ $option"
                                                            else option,
                                                            color = if (attendance[id] == option)
                                                                TeacherGreen
                                                            else Color.DarkGray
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
                                        .filter { it.isActive }
                                        .mapNotNull { teacher ->
                                            val id = teacher.id ?: return@mapNotNull null
                                            val status = attendance[id]
                                                ?: return@mapNotNull null

                                            if (id in savedIds) {
                                                null
                                            } else {
                                                TeacherAttendanceRecord(
                                                    teacherId = id,
                                                    attendanceDate = selectedDate,
                                                    status = status,
                                                    markedBy = userId
                                                )
                                            }
                                        }

                                    if (newRecords.isEmpty()) {
                                        message = "نئی حاضری منتخب نہیں کی گئی"
                                    } else {
                                        supabase
                                            .from("teacher_attendance")
                                            .insert(newRecords)

                                        message = "حاضری کامیابی سے محفوظ ہو گئی"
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
                        Text(
                            if (saving) "محفوظ ہو رہا ہے..."
                            else "حاضری محفوظ کریں"
                        )
                    }
                }

                if (message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        color = TeacherGreen
                    )
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) showForm = false
            },
            title = {
                Text(
                    if (editingTeacher == null)
                        "نیا استاد شامل کریں"
                    else "استاد کی معلومات میں ترمیم"
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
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

                    Spacer(Modifier.height(8.dp))

                    Text("استاد کا شعبہ منتخب کریں")

                    Box {
                        OutlinedButton(
                            onClick = { departmentMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (department.isBlank())
                                    "شعبہ منتخب کریں"
                                else department
                            )
                        }

                        DropdownMenu(
                            expanded = departmentMenu,
                            onDismissRequest = {
                                departmentMenu = false
                            }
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

                    if (message.isNotBlank()) {
                        Text(message, color = Color.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        if (teacherName.isBlank() || department.isBlank()) {
                            message = "استاد کا نام اور شعبہ لازمی درج کریں"
                            return@TextButton
                        }

                        scope.launch {
                            saving = true
                            message = ""

                            try {
                                val oldTeacher = editingTeacher

                                if (oldTeacher == null) {
                                    supabase.from("teachers").insert(
                                        TeacherRecord(
                                            fullName = teacherName.trim(),
                                            fatherName = fatherName.trim(),
                                            phone = phone.trim(),
                                            department = department
                                        )
                                    )
                                } else {
                                    val id = oldTeacher.id
                                        ?: throw Exception("استاد کا شناختی نمبر موجود نہیں")

                                    supabase.from("teachers").update({
                                        set("full_name", teacherName.trim())
                                        set("father_name", fatherName.trim())
                                        set("phone", phone.trim())
                                        set("department", department)
                                    }) {
                                        filter {
                                            eq("id", id)
                                        }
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
                TextButton(
                    onClick = { showForm = false }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }

        selectedTeacher?.let { teacher ->
        AlertDialog(
            onDismissRequest = {
                selectedTeacher = null
            },
            title = {
                Text("استاد کی مکمل معلومات")
            },
            text = {
                Column {
                    Text("نام: ${teacher.fullName}")
                    Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                    Text("شعبہ: ${teacher.department}")
                    Text("رابطہ نمبر: ${teacher.phone.orEmpty()}")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedTeacher = null
                    }
                ) {
                    Text("بند کریں")
                }
            }
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = LocalDate
                                .ofEpochDay(millis / 86400000L)
                                .toString()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("تاریخ منتخب کریں")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                    }
                ) {
                    Text("منسوخ")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
