
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StudentGreen = Color(0xFF00543F)
private val StudentCream = Color(0xFFFFF8E7)

data class Student(
    val rollNumber: String,
    val name: String,
    val fatherName: String,
    val className: String,
    val schoolClass: String,
    val dateOfBirth: String,
    val admissionDate: String,
    val phone: String
)

@Composable
fun StudentsScreen(
    department: String = "",
    className: String = "درجہ اول",
    onBack: () -> Unit = {}
) {
    var searchText by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var showAddForm by remember { mutableStateOf(false) }

    var rollNumber by remember { mutableStateOf("") }
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var schoolClass by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var admissionDate by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var formMessage by remember { mutableStateOf("") }

    var students by remember {
        mutableStateOf(emptyList<Student>())
    }

    val filteredStudents = students.filter {
        it.className == className &&
        (
            searchText.isBlank() ||
            it.rollNumber.contains(searchText.trim(), ignoreCase = true) ||
            it.name.contains(searchText.trim(), ignoreCase = true)
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudentCream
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
                TextButton(onClick = onBack) {
                    Text("واپس", color = StudentGreen)
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "طلبہ کا ریکارڈ",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )
            }

            Spacer(Modifier.height(14.dp))

            if (department.isNotBlank()) {
                Text(
                    department,
                    color = StudentGreen,
                    fontSize = 17.sp
                )
            }

            Text(
                className,
                color = StudentGreen,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    rollNumber = ""
                    studentName = ""
                    fatherName = ""
                    schoolClass = ""
                    dateOfBirth = ""
                    admissionDate = ""
                    phone = ""
                    formMessage = ""
                    showAddForm = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudentGreen
                )
            ) {
                Text("＋ نیا طالب علم شامل کریں", fontSize = 18.sp)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("رول نمبر یا نام تلاش کریں")
                },
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            Text(
                "کل طلبہ: ${filteredStudents.size}",
                color = StudentGreen,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(filteredStudents) { student ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                selectedStudent = student
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                "رول نمبر: ${student.rollNumber}",
                                color = StudentGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                student.name,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("والد: ${student.fatherName}")
                            Text("مدرسہ جماعت: ${student.className}")
                            Text("اسکول کلاس: ${student.schoolClass}")
                        }
                    }
                }
            }
        }
    }

    if (showAddForm) {
        AlertDialog(
            onDismissRequest = { showAddForm = false },
            title = {
                Text("نیا طالب علم شامل کریں")
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 480.dp)
                ) {
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = {
                            rollNumber = it
                            formMessage = ""
                        },
                        label = { Text("رول نمبر") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )

                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("طالب علم کا نام") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text("والد کا نام") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = schoolClass,
                        onValueChange = { schoolClass = it },
                        label = { Text("اسکول کلاس مثلاً پانچویں") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = dateOfBirth,
                        onValueChange = { dateOfBirth = it },
                        label = { Text("تاریخِ پیدائش (DD-MM-YYYY)") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = admissionDate,
                        onValueChange = { admissionDate = it },
                        label = { Text("تاریخِ داخلہ (DD-MM-YYYY)") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رابطہ نمبر") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        )
                    )

                    if (formMessage.isNotEmpty()) {
                        Text(
                            formMessage,
                            color = Color.Red
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            rollNumber.isBlank() ||
                            studentName.isBlank() ||
                            fatherName.isBlank() ||
                            schoolClass.isBlank() ||
                            dateOfBirth.isBlank() ||
                            admissionDate.isBlank() -> {
                                formMessage = "تمام ضروری معلومات درج کریں"
                            }

                            students.any {
                                it.className == className &&
                                it.rollNumber == rollNumber.trim()
                            } -> {
                                formMessage = "یہ رول نمبر پہلے سے موجود ہے"
                            }

                            else -> {
                                students = students + Student(
                                    rollNumber.trim(),
                                    studentName.trim(),
                                    fatherName.trim(),
                                    className,
                                    schoolClass.trim(),
                                    dateOfBirth.trim(),
                                    admissionDate.trim(),
                                    phone.trim()
                                )
                                showAddForm = false
                            }
                        }
                    }
                ) {
                    Text("محفوظ کریں", color = StudentGreen)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddForm = false }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }

    selectedStudent?.let { student ->
        AlertDialog(
            onDismissRequest = { selectedStudent = null },
            title = { Text("طالب علم کی مکمل معلومات") },
            text = {
                Column {
                    Text("رول نمبر: ${student.rollNumber}")
                    Text("نام: ${student.name}")
                    Text("والد کا نام: ${student.fatherName}")
                    Text("مدرسہ جماعت: ${student.className}")
                    Text("اسکول کلاس: ${student.schoolClass}")
                    Text("تاریخِ پیدائش: ${student.dateOfBirth}")
                    Text("تاریخِ داخلہ: ${student.admissionDate}")
                    Text("رابطہ نمبر: ${student.phone}")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedStudent = null }
                ) {
                    Text("بند کریں")
                }
            }
        )
    }
}
