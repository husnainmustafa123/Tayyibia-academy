
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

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

    var selectedClass by remember { mutableStateOf(classes[0]) }
    var searchText by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var showAddForm by remember { mutableStateOf(false) }

    var rollNumber by remember { mutableStateOf("") }
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var newClass by remember { mutableStateOf(classes[0]) }
    var formMessage by remember { mutableStateOf("") }
    var classMenuExpanded by remember { mutableStateOf(false) }

    var students by remember {
        mutableStateOf(
            listOf(
                Student("1", "محمد احمد", "محمد اسلم", "درجہ اول", "03000000000"),
                Student("2", "محمد حسن", "عبدالرحمن", "درجہ اول", "03000000000"),
                Student("1", "محمد عثمان", "محمد یوسف", "درجہ دوم", "03000000000")
            )
        )
    }

    val filteredStudents = students.filter {
        it.className == selectedClass &&
            (
                searchText.isBlank() ||
                it.rollNumber.contains(searchText.trim()) ||
                it.name.contains(searchText.trim())
            )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
    ) {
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
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudentGreen
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        rollNumber = ""
                        studentName = ""
                        fatherName = ""
                        phone = ""
                        newClass = selectedClass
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

                Spacer(Modifier.height(18.dp))

                Text(
                    "جماعت منتخب کریں",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )

                Spacer(Modifier.height(10.dp))

                classes.forEach { className ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                selectedClass = className
                                searchText = ""
                                selectedStudent = null
                            },
                        colors = CardDefaults.cardColors(
                            containerColor =
                                if (selectedClass == className)
                                    StudentGreen
                                else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            className,
                            modifier = Modifier.padding(15.dp),
                            color = if (selectedClass == className)
                                Color.White else StudentGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = searchText,
                    onValueChange = {
                        searchText = it
                        selectedStudent = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("رول نمبر یا طالب علم کا نام تلاش کریں")
                    },
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "$selectedClass کے طلبہ",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudentGreen
                )

                Text(
                    "کل طلبہ: ${filteredStudents.size}",
                    color = Color.DarkGray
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
                            )
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    "رول نمبر: ${student.rollNumber}",
                                    color = StudentGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    student.name,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("والد: ${student.fatherName}")
                                Text("جماعت: ${student.className}")
                            }
                        }
                    }
                }

                selectedStudent?.let { student ->
                    AlertDialog(
                        onDismissRequest = {
                            selectedStudent = null
                        },
                        title = {
                            Text("طالب علم کی مکمل معلومات")
                        },
                        text = {
                            Column {
                                Text("رول نمبر: ${student.rollNumber}")
                                Text("نام: ${student.name}")
                                Text("والد کا نام: ${student.fatherName}")
                                Text("جماعت: ${student.className}")
                                Text("رابطہ نمبر: ${student.phone}")
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    selectedStudent = null
                                }
                            ) {
                                Text("بند کریں")
                            }
                        }
                    )
                }

                if (showAddForm) {
                    AlertDialog(
                        onDismissRequest = {
                            showAddForm = false
                        },
                        title = {
                            Text("نیا طالب علم شامل کریں")
                        },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 430.dp)
                            ) {
                                OutlinedTextField(
                                    value = rollNumber,
                                    onValueChange = {
                                        rollNumber = it
                                        formMessage = ""
                                    },
                                    label = { Text("رول نمبر") },
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = studentName,
                                    onValueChange = {
                                        studentName = it
                                    },
                                    label = { Text("طالب علم کا نام") },
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = fatherName,
                                    onValueChange = {
                                        fatherName = it
                                    },
                                    label = { Text("والد کا نام") },
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = {
                                        phone = it
                                    },
                                    label = { Text("رابطہ نمبر") },
                                    singleLine = true
                                )

                                Spacer(Modifier.height(10.dp))

                                Box {
                                    OutlinedButton(
                                        onClick = {
                                            classMenuExpanded = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("جماعت: $newClass")
                                    }

                                    DropdownMenu(
                                        expanded = classMenuExpanded,
                                        onDismissRequest = {
                                            classMenuExpanded = false
                                        }
                                    ) {
                                        classes.forEach { item ->
                                            DropdownMenuItem(
                                                text = { Text(item) },
                                                onClick = {
                                                    newClass = item
                                                    classMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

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
                                            fatherName.isBlank() -> {
                                            formMessage =
                                                "رول نمبر، نام اور والد کا نام درج کریں"
                                        }

                                        students.any {
                                            it.className == newClass &&
                                                it.rollNumber == rollNumber.trim()
                                        } -> {
                                            formMessage =
                                                "اس جماعت میں یہ رول نمبر پہلے موجود ہے"
                                        }

                                        else -> {
                                            val newStudent = Student(
                                                rollNumber.trim(),
                                                studentName.trim(),
                                                fatherName.trim(),
                                                newClass,
                                                phone.trim()
                                            )

                                            students = students + newStudent
                                            selectedClass = newClass
                                            searchText = ""
                                            showAddForm = false
                                        }
                                    }
                                }
                            ) {
                                Text("محفوظ کریں")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showAddForm = false
                                }
                            ) {
                                Text("منسوخ")
                            }
                        }
                    )
                }
            }
        }
    }
}
