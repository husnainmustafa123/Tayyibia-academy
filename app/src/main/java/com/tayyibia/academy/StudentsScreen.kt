
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import io.github.jan.supabase.postgrest.from

private val StudentGreen = Color(0xFF00543F)
private val StudentCream = Color(0xFFFFF8E7)

@Serializable
data class StudentRecord(
    val id: String? = null,

    @SerialName("full_name")
    val fullName: String,

    @SerialName("guardian_name")
    val guardianName: String? = null,

    @SerialName("guardian_phone")
    val guardianPhone: String? = null,

    @SerialName("class_name")
    val className: String? = null,

    val address: String? = null,

    @SerialName("is_active")
    val isActive: Boolean = true,

    @SerialName("created_at")
    val createdAt: String? = null,

    @SerialName("roll_number")
    val rollNumber: String? = null,

    val department: String? = null,

    @SerialName("school_class")
    val schoolClass: String? = null,

    @SerialName("date_of_birth")
    val dateOfBirth: String? = null,

    @SerialName("admission_date")
    val admissionDate: String? = null
)

private fun normalizeStudentText(value: String?): String {
    return value.orEmpty()
        .trim()
        .replace(Regex("\\s+"), "")
        .replace("ي", "ی")
        .replace("ك", "ک")
}

@Composable
fun StudentsScreen(
    department: String = "",
    className: String = "درجہ اول",
    onBack: () -> Unit = {}
) {
    var searchText by remember { mutableStateOf("") }
    var selectedStudent by remember {
        mutableStateOf<StudentRecord?>(null)
    }
    var showAddForm by remember { mutableStateOf(false) }

    var rollNumber by remember { mutableStateOf("") }
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var schoolClass by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var admissionDate by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    var students by remember {
        mutableStateOf(emptyList<StudentRecord>())
    }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    fun loadStudents() {
        scope.launch {
            loading = true
            message = ""

            try {
                // پہلے تمام طلبہ حاصل کریں
                val allRecords = supabase
                    .from("students")
                    .select()
                    .decodeList<StudentRecord>()

                // پھر منتخب شعبے اور جماعت کے مطابق فلٹر کریں
                val selectedDepartment =
                    normalizeStudentText(department)

                val selectedClass =
                    normalizeStudentText(className)

                students = allRecords.filter { student ->
                    normalizeStudentText(student.department) ==
                        selectedDepartment &&
                    normalizeStudentText(student.className) ==
                        selectedClass
                }

            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہوا: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(department, className) {
        loadStudents()
    }

    val filteredStudents = students.filter { student ->
        searchText.isBlank() ||
        student.rollNumber.orEmpty().contains(
            searchText.trim(),
            ignoreCase = true
        ) ||
        student.fullName.contains(
            searchText.trim(),
            ignoreCase = true
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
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
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudentGreen
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    department,
                    color = StudentGreen,
                    fontSize = 18.sp
                )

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
                        message = ""
                        showAddForm = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudentGreen
                    )
                ) {
                    Text(
                        "+ نیا طالب علم شامل کریں",
                        fontSize = 18.sp
                    )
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

                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(
                            Alignment.CenterHorizontally
                        ),
                        color = StudentGreen
                    )
                }

                if (message.isNotEmpty()) {
                    Text(
                        message,
                        color = Color.Red
                    )
                }

                if (!loading && filteredStudents.isEmpty() &&
                    message.isEmpty()
                ) {
                    Text(
                        "اس جماعت میں ابھی کوئی طالب علم موجود نہیں",
                        modifier = Modifier.padding(16.dp),
                        color = StudentGreen
                    )
                }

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
                                    "رول نمبر: ${student.rollNumber.orEmpty()}",
                                    color = StudentGreen,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    student.fullName,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "والد: ${student.guardianName.orEmpty()}"
                                )

                                Text(
                                    "مدرسہ جماعت: ${student.className.orEmpty()}"
                                )

                                Text(
                                    "اسکول کلاس: ${student.schoolClass.orEmpty()}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddForm) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) showAddForm = false
            },
            title = {
                Text("نیا طالب علم شامل کریں")
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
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
                        label = { Text("اسکول کلاس") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = dateOfBirth,
                        onValueChange = { dateOfBirth = it },
                        label = {
                            Text("تاریخ پیدائش (DD-MM-YYYY)")
                        },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = admissionDate,
                        onValueChange = { admissionDate = it },
                        label = {
                            Text("تاریخ داخلہ (DD-MM-YYYY)")
                        },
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

                    if (message.isNotEmpty()) {
                        Text(message, color = Color.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        when {
                            rollNumber.isBlank() ||
                            studentName.isBlank() ||
                            fatherName.isBlank() ||
                            schoolClass.isBlank() ||
                            dateOfBirth.isBlank() ||
                            admissionDate.isBlank() -> {
                                message = "تمام ضروری معلومات درج کریں"
                            }

                            !dateOfBirth.matches(
                                Regex("\\d{2}-\\d{2}-\\d{4}")
                            ) ||
                            !admissionDate.matches(
                                Regex("\\d{2}-\\d{2}-\\d{4}")
                            ) -> {
                                message = "تاریخ DD-MM-YYYY میں لکھیں"
                            }

                            students.any {
                                it.rollNumber.orEmpty() ==
                                    rollNumber.trim()
                            } -> {
                                message = "یہ رول نمبر پہلے سے موجود ہے"
                            }

                            else -> {
                                scope.launch {
                                    saving = true
                                    message = ""

                                    try {
                                        val dobParts =
                                            dateOfBirth.split("-")
                                        val admissionParts =
                                            admissionDate.split("-")

                                        val dob =
                                            "${dobParts[2]}-${dobParts[1]}-${dobParts[0]}"

                                        val admission =
                                            "${admissionParts[2]}-${admissionParts[1]}-${admissionParts[0]}"

                                        supabase.from("students").insert(
                                            StudentRecord(
                                                fullName = studentName.trim(),
                                                guardianName = fatherName.trim(),
                                                guardianPhone = phone.trim(),
                                                className = className,
                                                department = department,
                                                rollNumber = rollNumber.trim(),
                                                schoolClass = schoolClass.trim(),
                                                dateOfBirth = dob,
                                                admissionDate = admission
                                            )
                                        )

                                        showAddForm = false
                                        loadStudents()

                                    } catch (e: Exception) {
                                        message =
                                            "محفوظ نہیں ہوا: ${e.message}"
                                    } finally {
                                        saving = false
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        if (saving) "محفوظ ہو رہا ہے..." else "محفوظ کریں",
                        color = StudentGreen
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { showAddForm = false }
                ) {
                    Text("منسوخ")
                }
            }
        )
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
                    Text("رول نمبر: ${student.rollNumber.orEmpty()}")
                    Text("نام: ${student.fullName}")
                    Text("والد کا نام: ${student.guardianName.orEmpty()}")
                    Text("شعبہ: ${student.department.orEmpty()}")
                    Text("مدرسہ جماعت: ${student.className.orEmpty()}")
                    Text("اسکول کلاس: ${student.schoolClass.orEmpty()}")
                    Text("تاریخ پیدائش: ${student.dateOfBirth.orEmpty()}")
                    Text("تاریخ داخلہ: ${student.admissionDate.orEmpty()}")
                    Text("رابطہ نمبر: ${student.guardianPhone.orEmpty()}")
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
