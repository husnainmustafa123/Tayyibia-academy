
package com.tayyibia.academy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth

private val AttendanceGreen = Color(0xFF00543F)
private val AttendanceCream = Color(0xFFFFF8E7)

@Serializable
data class AttendanceStudent(
    val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("roll_number") val rollNumber: String,
    val department: String,
    @SerialName("class_name") val className: String
)

@Serializable
data class AttendanceRecord(
    @SerialName("student_id") val studentId: String,
    @SerialName("attendance_date") val attendanceDate: String,
    val status: String,
    @SerialName("marked_by") val markedBy: String
)

@Composable
fun AttendanceScreen(
    department: String,
    className: String,
    onBack: () -> Unit = {}
) {
    val today = LocalDate.now()

    var selectedYear by remember { mutableIntStateOf(today.year) }
    var selectedMonth by remember { mutableIntStateOf(today.monthValue) }
    var selectedDay by remember { mutableIntStateOf(today.dayOfMonth) }

    var students by remember {
        mutableStateOf(emptyList<AttendanceStudent>())
    }

    var attendance by remember {
        mutableStateOf(mapOf<String, String>())
    }

    var savedIds by remember {
        mutableStateOf(setOf<String>())
    }

    var monthRecords by remember {
        mutableStateOf(emptyList<AttendanceRecord>())
    }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    var yearMenu by remember { mutableStateOf(false) }
    var monthMenu by remember { mutableStateOf(false) }
    var dayMenu by remember { mutableStateOf(false) }

    val months = listOf(
        "جنوری", "فروری", "مارچ", "اپریل",
        "مئی", "جون", "جولائی", "اگست",
        "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )

    val daysInMonth = remember(selectedYear, selectedMonth) {
        YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    }

    LaunchedEffect(selectedYear, selectedMonth) {
        if (selectedDay > daysInMonth) {
            selectedDay = daysInMonth
        }
    }

    val selectedDate = remember(
        selectedYear,
        selectedMonth,
        selectedDay
    ) {
        LocalDate.of(
            selectedYear,
            selectedMonth,
            selectedDay
        ).toString()
    }

    suspend fun loadData() {
        loading = true
        message = ""

        try {
            val studentList = supabase
                .from("students")
                .select {
                    filter {
                        eq("department", department)
                        eq("class_name", className)
                    }
                }
                .decodeList<AttendanceStudent>()

            students = studentList

            val allRecords = supabase
                .from("student_attendance")
                .select()
                .decodeList<AttendanceRecord>()

            val monthPrefix = String.format(
                "%04d-%02d",
                selectedYear,
                selectedMonth
            )

            val classMonthRecords = allRecords.filter { record ->
                record.attendanceDate.startsWith(monthPrefix) &&
                    studentList.any { it.id == record.studentId }
            }

            monthRecords = classMonthRecords

            val dayRecords = classMonthRecords.filter {
                it.attendanceDate == selectedDate
            }

            attendance = dayRecords.associate {
                it.studentId to it.status
            }

            savedIds = dayRecords.map {
                it.studentId
            }.toSet()

        } catch (e: Exception) {
            message = "ریکارڈ لوڈ نہیں ہوا: ${e.message}"
        }

        loading = false
    }

    LaunchedEffect(
        department,
        className,
        selectedDate,
        selectedYear,
        selectedMonth
    ) {
        loadData()
    }

    val presentCount = attendance.values.count {
        it == "حاضر"
    }

    val absentCount = attendance.values.count {
        it == "غیر حاضر"
    }

    val leaveCount = attendance.values.count {
        it == "چھٹی"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("واپس")
            }

            Spacer(Modifier.weight(1f))

            Text(
                "بچوں کی حاضری",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = AttendanceGreen
            )
        }

        Text(
            department,
            color = AttendanceGreen
        )

        Text(
            className,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = AttendanceGreen
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "سال منتخب کریں",
            fontWeight = FontWeight.Bold
        )

        Box {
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
                (today.year - 5..today.year + 1).forEach { year ->
                    DropdownMenuItem(
                        text = { Text(year.toString()) },
                        onClick = {
                            selectedYear = year
                            yearMenu = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            "مہینہ منتخب کریں",
            fontWeight = FontWeight.Bold
        )

        Box {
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
                            monthMenu = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            "تاریخ منتخب کریں",
            fontWeight = FontWeight.Bold
        )

        Box {
            OutlinedButton(
                onClick = { dayMenu = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    String.format(
                        "%04d-%02d-%02d",
                        selectedYear,
                        selectedMonth,
                        selectedDay
                    )
                )
            }

            DropdownMenu(
                expanded = dayMenu,
                onDismissRequest = { dayMenu = false }
            ) {
                (1..daysInMonth).forEach { day ->
                    DropdownMenuItem(
                        text = { Text(day.toString()) },
                        onClick = {
                            selectedDay = day
                            dayMenu = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "کل طلبہ: ${students.size}",
            fontWeight = FontWeight.Bold
        )

        Text(
            "حاضر: $presentCount   غیر حاضر: $absentCount   چھٹی: $leaveCount"
        )

        if (message.isNotBlank()) {
            Text(
                message,
                color = Color.Red
            )
        }

        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = AttendanceGreen
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(students) { student ->
                    val status = attendance[student.id] ?: ""

                    val studentMonthRecords =
                        monthRecords.filter {
                            it.studentId == student.id
                        }

                    val monthlyPresent =
                        studentMonthRecords.count {
                            it.status == "حاضر"
                        }

                    val monthlyAbsent =
                        studentMonthRecords.count {
                            it.status == "غیر حاضر"
                        }

                    val monthlyLeave =
                        studentMonthRecords.count {
                            it.status == "چھٹی"
                        }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                "رول نمبر: ${student.rollNumber}",
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                student.fullName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement =
                                    Arrangement.SpaceBetween
                            ) {
                                listOf(
                                    "حاضر",
                                    "غیر حاضر",
                                    "چھٹی"
                                ).forEach { option ->
                                    TextButton(
                                        onClick = {
                                            attendance =
                                                attendance +
                                                    (student.id to option)
                                        }
                                    ) {
                                        Text(
                                            if (status == option)
                                                "✓ $option"
                                            else
                                                option,
                                            color =
                                                if (status == option)
                                                    AttendanceGreen
                                                else
                                                    Color.DarkGray
                                        )
                                    }
                                }
                            }

                            if (student.id in savedIds) {
                                Text(
                                    "آج کی حاضری محفوظ ہو چکی ہے",
                                    color = AttendanceGreen,
                                    fontSize = 12.sp
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Text(
                                "ماہانہ رپورٹ: ${months[selectedMonth - 1]} $selectedYear",
                                color = AttendanceGreen,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "حاضر: $monthlyPresent   غیر حاضر: $monthlyAbsent   چھٹی: $monthlyLeave"
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                saving = true
                message = ""
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading &&
                !saving &&
                attendance.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(
                containerColor = AttendanceGreen
            )
        ) {
            Text("حاضری محفوظ کریں")
        }

        if (saving) {
            LaunchedEffect(saving) {
                try {
                    val userId = supabase.auth.currentUserOrNull()?.id
                        ?: throw Exception("دوبارہ لاگ اِن کریں")

                    attendance.forEach { (studentId, status) ->
                        if (studentId in savedIds) {
                            supabase.from("student_attendance").update({
                                set("status", status)
                                set("marked_by", userId)
                            }) {
                                filter {
                                    eq("student_id", studentId)
                                    eq("attendance_date", selectedDate)
                                }
                            }
                        } else {
                            val record = AttendanceRecord(
                                studentId = studentId,
                                attendanceDate = selectedDate,
                                status = status,
                                markedBy = userId
                            )

                            supabase
                                .from("student_attendance")
                                .insert(record)
                        }
                    }

                    message = "حاضری کامیابی سے محفوظ ہو گئی"
                    loadData()

                } catch (e: Exception) {
                    message = "محفوظ نہیں ہوئی: ${e.message}"
                }

                saving = false
            }
        }
    }
}
