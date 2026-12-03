
package com.tayyibia.academy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import io.github.jan.supabase.auth.auth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

private val AttendanceGreen = Color(0xFF00543F)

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
    var students by remember { mutableStateOf(emptyList<AttendanceStudent>()) }
    var attendance by remember { mutableStateOf(mapOf<String, String>()) }
    var savedIds by remember { mutableStateOf(setOf<String>()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    suspend fun loadData() {
        loading = true
        message = ""
        try {
            val studentList = supabase.from("students").select {
                filter {
                    eq("department", department)
                    eq("class_name", className)
                }
            }.decodeList<AttendanceStudent>()

            students = studentList

            val records = supabase.from("student_attendance").select {
                filter {
                    eq("attendance_date", selectedDate)
                }
            }.decodeList<AttendanceRecord>()

            val classRecords = records.filter { record ->
                studentList.any { it.id == record.studentId }
            }

            attendance = classRecords.associate {
                it.studentId to it.status
            }

            savedIds = classRecords.map { it.studentId }.toSet()
        } catch (e: Exception) {
            message = "ریکارڈ لوڈ نہیں ہوا: ${e.message}"
        }
        loading = false
    }

    LaunchedEffect(department, className, selectedDate) {
        loadData()
    }

    val presentCount = attendance.values.count { it == "حاضر" }
    val absentCount = attendance.values.count { it == "غیر حاضر" }
    val leaveCount = attendance.values.count { it == "چھٹی" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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

        Text(department, color = AttendanceGreen)
        Text(
            className,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = AttendanceGreen
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = selectedDate,
            onValueChange = { selectedDate = it },
            label = { Text("تاریخ YYYY-MM-DD") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(10.dp))

        Text("کل طلبہ: ${students.size}")
        Text("حاضر: $presentCount   غیر حاضر: $absentCount   چھٹی: $leaveCount")

        if (message.isNotBlank()) {
            Text(message, color = Color.Red)
        }

        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(students) { student ->
                    val status = attendance[student.id] ?: ""

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "رول نمبر: ${student.rollNumber}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(student.fullName, fontSize = 18.sp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf("حاضر", "غیر حاضر", "چھٹی").forEach { option ->
                                    TextButton(
                                        onClick = {
                                            attendance =
                                                attendance + (student.id to option)
                                        }
                                    ) {
                                        Text(
                                            if (status == option) "✓ $option" else option,
                                            color = if (status == option)
                                                AttendanceGreen
                                            else Color.DarkGray
                                        )
                                    }
                                }
                            }

                            if (student.id in savedIds) {
                                Text(
                                    "محفوظ ہو چکی ہے",
                                    color = AttendanceGreen,
                                    fontSize = 12.sp
                                )
                            }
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
            enabled = !loading && !saving && attendance.isNotEmpty(),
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
                        val record = AttendanceRecord(
                            studentId = studentId,
                            attendanceDate = selectedDate,
                            status = status,
                            markedBy = userId
                        )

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
                            supabase.from("student_attendance").insert(record)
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
