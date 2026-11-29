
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
    val phone: String
)

@Composable
fun StudentsScreen(onBack: () -> Unit = {}) {

    val classes = listOf(
        "درجہ اول",
        "درجہ دوم",
        "درجہ سوم",
        "درجہ چہارم",
        "درجہ پنجم"
    )

    var selectedClass by remember { mutableStateOf<String?>(null) }
    var globalSearch by remember { mutableStateOf("") }
    var classSearch by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }
    var selectedStudent by remember { mutableStateOf<Student?>(null) }

    var rollNumber by remember { mutableStateOf("") }
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var formMessage by remember { mutableStateOf("") }

    var students by remember {
        mutableStateOf(
            listOf(
                Student("1", "محمد احمد", "محمد اسلم", "درجہ اول", "03000000000"),
                Student("2", "محمد حسن", "عبدالرحمن", "درجہ اول", "03000000000"),
                Student("1", "محمد عثمان", "محمد یوسف", "درجہ دوم", "03000000000")
            )
        )
    }

    val globalResults = students.filter {
        globalSearch.isNotBlank() &&
        (
            it.rollNumber.contains(globalSearch.trim(), ignoreCase = true) ||
            it.name.contains(globalSearch.trim(), ignoreCase = true)
        )
    }

    val currentClass = selectedClass

    val classResults = students.filter {
        it.className == currentClass &&
        (
            classSearch.isBlank() ||
            it.rollNumber.contains(classSearch.trim(), ignoreCase = true) ||
            it.name.contains(classSearch.trim(), ignoreCase = true)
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
                TextButton(
                    onClick = {
                        if (currentClass != null) {
                            selectedClass = null
                            classSearch = ""
                        } else {
                            onBack()
                        }
                    }
                ) {
                    Text("واپس", color = StudentGreen)
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "طلبہ کا ریکارڈ",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )
            }

            Spacer(Modifier.height(18.dp))

            if (currentClass == null) {

                Text(
                    "رول نمبر یا نام سے طالب علم تلاش کریں",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = globalSearch,
                    onValueChange = { globalSearch = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("رول نمبر یا طالب علم کا نام لکھیں")
                    },
                    singleLine = true
                )

                if (globalSearch.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))

                    Text(
                        "تلاش کے نتائج: ${globalResults.size}",
                        color = StudentGreen,
                        fontWeight = FontWeight.Bold
                    )

                    if (globalResults.isEmpty()) {
                        Text(
                            "کوئی طالب علم نہیں ملا",
                            color = Color.Red
                        )
                    }

                    globalResults.forEach { student ->
                        StudentCard(student) {
                            selectedStudent = student
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    "جماعت منتخب کریں",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )

                Spacer(Modifier.height(12.dp))

                classes.forEach { className ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable {
                                selectedClass = className
                                classSearch = ""
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                className,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudentGreen
                            )

                            Spacer(Modifier.weight(1f))

                            Text(
                                "کھولیں ←",
                                color = StudentGreen
                            )
                        }
                    }
                }

            } else {

                Text(
                    currentClass,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        rollNumber = ""
                        studentName = ""
                        fatherName = ""
                        phone = ""
                        formMessage = ""
                        showAddForm = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudentGreen
                    )
                ) {
                    Text("＋ نیا طالب علم شامل کریں")
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = classSearch,
                    onValueChange = { classSearch = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("اس جماعت میں رول نمبر یا نام تلاش کریں")
                    },
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "کل طلبہ: ${classResults.size}",
                    color = StudentGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {
                    items(classResults) { student ->
                        StudentCard(student) {
                            selectedStudent = student
                        }
                    }
                }
            }
        }
    }

    if (showAddForm && currentClass != null) {
        AlertDialog(
            onDismissRequest = { showAddForm = false },
            title = { Text("نیا طالب علم شامل کریں") },
            text = {
                Column {
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
                        label = { Text("رول نمبر") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )

                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("طالب علم کا نام") }
                    )

                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text("والد کا نام") }
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رابطہ نمبر") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        )
                    )

                    if (formMessage.isNotEmpty()) {
                        Text(formMessage, color = Color.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (
                            rollNumber.isBlank() ||
                            studentName.isBlank() ||
                            fatherName.isBlank()
                        ) {
                            formMessage = "ضروری معلومات درج کریں"
                        } else if (
                            students.any {
                                it.className == currentClass &&
                                it.rollNumber == rollNumber.trim()
                            }
                        ) {
                            formMessage = "یہ رول نمبر پہلے سے موجود ہے"
                        } else {
                            students = students + Student(
                                rollNumber.trim(),
                                studentName.trim(),
                                fatherName.trim(),
                                currentClass,
                                phone.trim()
                            )
                            showAddForm = false
                        }
                    }
                ) {
                    Text("محفوظ کریں")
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
            title = { Text("طالب علم کا ریکارڈ") },
            text = {
                Column {
                    Text("رول نمبر: ${student.rollNumber}")
                    Text("نام: ${student.name}")
                    Text("والد: ${student.fatherName}")
                    Text("جماعت: ${student.className}")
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

@Composable
private fun StudentCard(
    student: Student,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable(onClick = onClick),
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
            Text("جماعت: ${student.className}")
        }
    }
}
