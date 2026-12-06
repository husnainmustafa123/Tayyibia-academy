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
import java.time.ZoneOffset

private val StudentAttendanceGreen = Color(0xFF00543F)
private val StudentAttendanceCream = Color(0xFFFFF8E7)

@Serializable
data class AttendanceStudent(
    val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("roll_number") val rollNumber: String? = null,
    val department: String,
    @SerialName("class_name") val className: String
)

@Serializable
data class StudentAttendanceRow(
    val id: String? = null,
    @SerialName("student_id") val studentId: String,
    @SerialName("attendance_date") val attendanceDate: String,
    val status: String,
    @SerialName("marked_by") val markedBy: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    department: String,
    className: String,
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    var students by remember { mutableStateOf(emptyList<AttendanceStudent>()) }
    var savedAttendance by remember { mutableStateOf(emptyMap<String, String>()) }
    var selectedStatuses by remember { mutableStateOf(emptyMap<String, String>()) }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val today = LocalDate.now()
    var selectedYear by remember { mutableIntStateOf(today.year.coerceIn(2026, 2040)) }
    var selectedMonth by remember { mutableIntStateOf(today.monthValue) }
    var selectedDay by remember {
        mutableIntStateOf(today.dayOfMonth.coerceAtMost(YearMonth.of(today.year.coerceIn(2026, 2040), today.monthValue).lengthOfMonth()))
    }

    var yearMenu by remember { mutableStateOf(false) }
    var monthMenu by remember { mutableStateOf(false) }
    var dayPickerOpen by remember { mutableStateOf(false) }

    val months = listOf(
        "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
        "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )

    val daysInMonth = YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    val safeDay = selectedDay.coerceIn(1, daysInMonth)
    val selectedDate = LocalDate.of(selectedYear, selectedMonth, safeDay).toString()

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.of(selectedYear, selectedMonth, safeDay)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = 2026..2040
    )

    fun loadClassStudents() {
        scope.launch {
            loading = true
            message = ""
            try {
                students = supabase.from("students").select {
                    filter {
                        eq("department", department)
                        eq("class_name", className)
                    }
                }.decodeList<AttendanceStudent>()
            } catch (e: Exception) {
                message = "طلبہ کا ریکارڈ حاصل نہیں ہوا: ${e.message}"
            }
            loading = false
        }
    }

    fun loadDateAttendance(date: String) {
        scope.launch {
            loading = true
            message = ""
            try {
                val rows = supabase.from("student_attendance").select {
                    filter {
                        eq("attendance_date", date)
                    }
                }.decodeList<StudentAttendanceRow>()

                val classStudentIds = students.map { it.id }.toSet()
                val classRows = rows.filter { it.studentId in classStudentIds }

                savedAttendance = classRows.associate { it.studentId to it.status }
                selectedStatuses = emptyMap()
            } catch (e: Exception) {
                message = "حاضری حاصل نہیں ہوئی: ${e.message}"
            }
            loading = false
        }
    }

    fun saveAttendance() {
        scope.launch {
            saving = true
            message = ""
            try {
                val markedBy = supabase.auth.currentUserOrNull()?.id
                    ?: throw Exception("لاگ اِن صارف کی شناخت نہیں ملی")

                val newRows = students.mapNotNull { student ->
                    val status = selectedStatuses[student.id] ?: return@mapNotNull null
                    if (student.id in savedAttendance) return@mapNotNull null

                    StudentAttendanceRow(
                        studentId = student.id,
                        attendanceDate = selectedDate,
                        status = status,
                        markedBy = markedBy
                    )
                }

                if (newRows.isEmpty()) {
                    message = "حاضری منتخب کریں، یا یہ حاضری پہلے ہی محفوظ ہے"
                } else {
                    // صرف INSERT استعمال ہوتا ہے؛ محفوظ ریکارڈ پر UPDATE یا DELETE نہیں ہوتا۔
                    supabase.from("student_attendance").insert(newRows)
                    message = "طلبہ کی حاضری محفوظ ہوگئی"
                    loadDateAttendance(selectedDate)
                }
            } catch (e: Exception) {
                message = "حاضری محفوظ نہیں ہوئی: ${e.message}"
            }
            saving = false
        }
    }

    LaunchedEffect(department, className) {
        loadClassStudents()
    }

    LaunchedEffect(selectedDate, students) {
        if (students.isNotEmpty()) loadDateAttendance(selectedDate)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = StudentAttendanceCream
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) {
                        Text("واپس", color = StudentAttendanceGreen)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "طلبہ کی حاضری",
                        color = StudentAttendanceGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("شعبہ: $department", fontWeight = FontWeight.Bold, color = StudentAttendanceGreen)
                        Text("جماعت: $className", color = StudentAttendanceGreen)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "سال اور مہینہ منتخب کریں",
                    color = StudentAttendanceGreen,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { yearMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("سال: $selectedYear")
                        }
                        DropdownMenu(
                            expanded = yearMenu,
                            onDismissRequest = { yearMenu = false }
                        ) {
                            (2026..2040).forEach { year ->
                                DropdownMenuItem(
                                    text = { Text(year.toString()) },
                                    onClick = {
                                        selectedYear = year
                                        selectedDay = selectedDay.coerceAtMost(
                                            YearMonth.of(year, selectedMonth).lengthOfMonth()
                                        )
                                        yearMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { monthMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(months[selectedMonth - 1])
                        }
                        DropdownMenu(
                            expanded = monthMenu,
                            onDismissRequest = { monthMenu = false }
                        ) {
                            months.forEachIndexed { index, month ->
                                DropdownMenuItem(
                                    text = { Text(month) },
                                    onClick = {
                                        selectedMonth = index + 1
                                        selectedDay = selectedDay.coerceAtMost(
                                            YearMonth.of(selectedYear, index + 1).lengthOfMonth()
                                        )
                                        monthMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { dayPickerOpen = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تاریخ: $selectedDate  — دن منتخب کریں")
                }

                Text(
                    "حاضری محفوظ ہونے کے بعد تبدیل نہیں کی جا سکتی۔",
                    color = Color(0xFFB3261E),
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("طلبہ: ${students.size}", color = StudentAttendanceGreen, fontWeight = FontWeight.Bold)
                    Text("محفوظ: ${savedAttendance.size}", color = StudentAttendanceGreen, fontWeight = FontWeight.Bold)
                }

                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = StudentAttendanceGreen
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {
                    items(students, key = { it.id }) { student ->
                        val savedStatus = savedAttendance[student.id]
                        val chosenStatus = selectedStatuses[student.id]

                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(
                                    student.fullName,
                                    color = StudentAttendanceGreen,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("رول نمبر: ${student.rollNumber ?: "درج نہیں"}", fontSize = 13.sp)

                                if (savedStatus != null) {
                                    Text(
                                        "محفوظ حاضری: $savedStatus",
                                        color = StudentAttendanceGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        listOf("حاضر", "غیر حاضر", "چھٹی").forEach { status ->
                                            TextButton(
                                                enabled = !saving && !loading,
                                                onClick = {
                                                    selectedStatuses = selectedStatuses + (student.id to status)
                                                }
                                            ) {
                                                Text(
                                                    if (chosenStatus == status) "✓ $status" else status,
                                                    color = if (chosenStatus == status) StudentAttendanceGreen else Color.DarkGray,
                                                    fontWeight = if (chosenStatus == status) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (students.isEmpty() && !loading) {
                    Text(
                        "اس جماعت میں کوئی طالب علم موجود نہیں۔",
                        color = StudentAttendanceGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (message.isNotBlank()) {
                    Text(message, color = StudentAttendanceGreen, fontSize = 13.sp)
                }

                Button(
                    onClick = { saveAttendance() },
                    enabled = !saving && !loading && students.isNotEmpty() &&
                        selectedStatuses.any { it.key !in savedAttendance.keys },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudentAttendanceGreen)
                ) {
                    Text(if (saving) "محفوظ ہو رہی ہے..." else "حاضری محفوظ کریں", fontSize = 18.sp)
                }
            }
        }
    }

    if (dayPickerOpen) {
        DatePickerDialog(
            onDismissRequest = { dayPickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = LocalDate.ofEpochDay(millis / 86_400_000L)
                            selectedYear = picked.year
                            selectedMonth = picked.monthValue
                            selectedDay = picked.dayOfMonth
                        }
                        dayPickerOpen = false
                    }
                ) {
                    Text("منتخب کریں")
                }
            },
            dismissButton = {
                TextButton(onClick = { dayPickerOpen = false }) {
                    Text("منسوخ")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
