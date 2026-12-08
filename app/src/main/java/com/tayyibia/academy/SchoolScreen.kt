
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

private val SchoolGreen = Color(0xFF00543F)
private val SchoolCream = Color(0xFFFFF8E7)

@Serializable
data class SchoolSection(
    val id: String,
    @SerialName("section_name")
    val sectionName: String
)

@Serializable
data class SchoolClass(
    val id: String,
    @SerialName("section_id")
    val sectionId: String,
    @SerialName("class_name")
    val className: String
)

@Serializable
data class SchoolClassInsert(
    @SerialName("section_id")
    val sectionId: String,
    @SerialName("class_name")
    val className: String
)

@Serializable
data class SchoolStudentRow(
    val id: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("roll_number")
    val rollNumber: String? = null,
    @SerialName("school_class_id")
    val schoolClassId: String? = null
)

@Serializable
data class SchoolAttendanceRow(
    val id: String? = null,
    @SerialName("student_id")
    val studentId: String,
    @SerialName("attendance_date")
    val attendanceDate: String,
    val status: String,
    @SerialName("marked_by")
    val markedBy: String? = null
)

@Serializable
data class SchoolAttendanceInsert(
    @SerialName("student_id")
    val studentId: String,
    @SerialName("attendance_date")
    val attendanceDate: String,
    val status: String,
    @SerialName("marked_by")
    val markedBy: String
)

@Composable
fun SchoolScreen(
    supabase: SupabaseClient,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var sections by remember { mutableStateOf(emptyList<SchoolSection>()) }
    var classes by remember { mutableStateOf(emptyList<SchoolClass>()) }

    var selectedSection by remember { mutableStateOf<SchoolSection?>(null) }
    var selectedClass by remember { mutableStateOf<SchoolClass?>(null) }

    var students by remember { mutableStateOf(emptyList<SchoolStudentRow>()) }
    var availableStudents by remember { mutableStateOf(emptyList<SchoolStudentRow>()) }
    var attendance by remember { mutableStateOf(emptyList<SchoolAttendanceRow>()) }

    var attendanceMarks by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    var showAddClass by remember { mutableStateOf(false) }
    var showAddStudent by remember { mutableStateOf(false) }
    var attendanceMode by remember { mutableStateOf(false) }

    var newClassName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val today = LocalDate.now().toString()

    suspend fun loadSchoolData() {
        loading = true
        try {
            sections = supabase
                .from("school_sections")
                .select()
                .decodeList<SchoolSection>()

            classes = supabase
                .from("school_classes")
                .select()
                .decodeList<SchoolClass>()
        } catch (e: Exception) {
            message = "اسکول کا ڈیٹا حاصل نہیں ہوا: ${e.message}"
        } finally {
            loading = false
        }
    }

    suspend fun loadClassStudents(classId: String) {
        loading = true
        try {
            students = supabase
                .from("students")
                .select {
                    filter {
                        eq("school_class_id", classId)
                    }
                }
                .decodeList<SchoolStudentRow>()

            attendance = supabase
                .from("school_student_attendance")
                .select {
                    filter {
                        eq("attendance_date", today)
                    }
                }
                .decodeList<SchoolAttendanceRow>()
                .filter { record ->
                    students.any { it.id == record.studentId }
                }

            attendanceMarks = attendance.associate {
                it.studentId to it.status
            }
        } catch (e: Exception) {
            message = "طلبہ کا ریکارڈ حاصل نہیں ہوا: ${e.message}"
        } finally {
            loading = false
        }
    }

    suspend fun loadAvailableStudents() {
        loading = true
        try {
            val all = supabase
                .from("students")
                .select()
                .decodeList<SchoolStudentRow>()

            availableStudents = all.filter {
                it.schoolClassId.isNullOrBlank()
            }
        } catch (e: Exception) {
            message = "طلبہ کی فہرست حاصل نہیں ہوئی: ${e.message}"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadSchoolData()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = SchoolCream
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
                            when {
                                attendanceMode -> attendanceMode = false
                                selectedClass != null -> {
                                    selectedClass = null
                                    students = emptyList()
                                }
                                selectedSection != null -> selectedSection = null
                                else -> onBack()
                            }
                        }
                    ) {
                        Text("واپس", color = SchoolGreen)
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        when {
                            attendanceMode -> "اسکول کی حاضری"
                            selectedClass != null -> selectedClass!!.className
                            selectedSection != null -> selectedSection!!.sectionName
                            else -> "اسکول"
                        },
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (loading) {
                    CircularProgressIndicator(
                        color = SchoolGreen,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                if (message.isNotBlank()) {
                    Text(message, color = Color.Red)
                    TextButton(onClick = { message = "" }) {
                        Text("پیغام بند کریں")
                    }
                }

                // شعبہ جات کی فہرست
                if (selectedSection == null) {
                    Text(
                        "اسکول کے شعبہ جات",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sections, key = { it.id }) { section ->
                            val sectionClasses = classes.filter {
                                it.sectionId == section.id
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp)
                                ) {
                                    Text(
                                        section.sectionName,
                                        fontSize = 25.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreen
                                    )

                                    Spacer(Modifier.height(8.dp))

                                    Text("کل کلاسیں: ${sectionClasses.size}")

                                    sectionClasses.forEach { schoolClass ->
                                        Text(
                                            "• ${schoolClass.className}",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedSection = section
                                                    selectedClass = schoolClass
                                                    scope.launch {
                                                        loadClassStudents(schoolClass.id)
                                                    }
                                                }
                                                .padding(vertical = 6.dp),
                                            fontSize = 17.sp
                                        )
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    Button(
                                        onClick = {
                                            selectedSection = section
                                            newClassName = ""
                                            showAddClass = true
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SchoolGreen
                                        )
                                    ) {
                                        Text("اس شعبے میں کلاس شامل کریں")
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch { loadSchoolData() }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("دوبارہ لوڈ کریں")
                    }
                }

                // منتخب شعبے کی کلاسیں
                else if (selectedClass == null) {
                    Text(
                        selectedSection!!.sectionName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )

                    val sectionClasses = classes.filter {
                        it.sectionId == selectedSection!!.id
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f)
                    ) {
                        items(sectionClasses, key = { it.id }) { schoolClass ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clickable {
                                        selectedClass = schoolClass
                                        scope.launch {
                                            loadClassStudents(schoolClass.id)
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                )
                            ) {
                                Column(Modifier.padding(18.dp)) {
                                    Text(
                                        schoolClass.className,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreen
                                    )
                                    Text("کلاس کھولنے کے لیے یہاں دبائیں")
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            newClassName = ""
                            showAddClass = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SchoolGreen
                        )
                    ) {
                        Text("+ نئی کلاس شامل کریں")
                    }
                }

                // منتخب کلاس کے طلبہ
                else if (!attendanceMode) {
                    Text(
                        "کلاس: ${selectedClass!!.className}",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )

                    Text("کل طلبہ: ${students.size}")

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                loadAvailableStudents()
                                showAddStudent = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SchoolGreen
                        )
                    ) {
                        Text("+ پہلے سے موجود طالب علم شامل کریں")
                    }

                    Button(
                        onClick = {
                            attendanceMode = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6546A5)
                        )
                    ) {
                        Text("اسکول کی حاضری لگائیں")
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f)
                    ) {
                        items(students, key = { it.id }) { student ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                )
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(
                                        student.fullName,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreen
                                    )
                                    Text(
                                        "رول نمبر: ${student.rollNumber ?: "درج نہیں"}"
                                    )
                                }
                            }
                        }
                    }
                }

                // اسکول کی حاضری
                else {
                    Text(
                        "تاریخ: $today",
                        color = SchoolGreen,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "حاضری محفوظ ہونے کے بعد تبدیل نہیں ہو سکے گی۔",
                        color = Color.Red
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f)
                    ) {
                        items(students, key = { it.id }) { student ->
                            val savedStatus = attendance.find {
                                it.studentId == student.id
                            }?.status

                            val selectedStatus =
                                savedStatus ?: attendanceMarks[student.id]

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
                                        student.fullName,
                                        fontWeight = FontWeight.Bold,
                                        color = SchoolGreen
                                    )

                                    Text(
                                        "رول نمبر: ${student.rollNumber ?: "درج نہیں"}"
                                    )

                                    if (savedStatus != null) {
                                        Text(
                                            "محفوظ شدہ حاضری: $savedStatus",
                                            color = SchoolGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            listOf(
                                                "حاضر",
                                                "غیر حاضر",
                                                "چھٹی"
                                            ).forEach { status ->
                                                FilterChip(
                                                    selected = selectedStatus == status,
                                                    onClick = {
                                                        attendanceMarks =
                                                            attendanceMarks +
                                                            (student.id to status)
                                                    },
                                                    label = { Text(status) }
                                                )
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
                                try {
                                    val adminId = supabase.auth
                                        .currentUserOrNull()?.id
                                        ?: throw Exception("لاگ اِن صارف نہیں ملا")

                                    val newRecords = students.mapNotNull { student ->
                                        val status = attendanceMarks[student.id]

                                        if (
                                            status != null &&
                                            attendance.none {
                                                it.studentId == student.id
                                            }
                                        ) {
                                            SchoolAttendanceInsert(
                                                studentId = student.id,
                                                attendanceDate = today,
                                                status = status,
                                                markedBy = adminId
                                            )
                                        } else {
                                            null
                                        }
                                    }

                                    if (newRecords.isEmpty()) {
                                        message = "نئی حاضری منتخب کریں"
                                    } else {
                                        supabase
                                            .from("school_student_attendance")
                                            .insert(newRecords)

                                        loadClassStudents(selectedClass!!.id)
                                        message = "اسکول کی حاضری محفوظ ہوگئی"
                                    }
                                } catch (e: Exception) {
                                    message = "حاضری محفوظ نہیں ہوئی: ${e.message}"
                                } finally {
                                    saving = false
                                }
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SchoolGreen
                        )
                    ) {
                        Text(
                            if (saving) "محفوظ ہو رہی ہے..." else "حاضری محفوظ کریں"
                        )
                    }
                }
            }
        }
    }

    // نئی کلاس شامل کرنے کا ڈائیلاگ
    if (showAddClass && selectedSection != null) {
        AlertDialog(
            onDismissRequest = { showAddClass = false },
            title = { Text("نئی کلاس شامل کریں") },
            text = {
                Column {
                    Text("شعبہ: ${selectedSection!!.sectionName}")
                    OutlinedTextField(
                        value = newClassName,
                        onValueChange = { newClassName = it },
                        label = { Text("کلاس کا نام") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val section = selectedSection!!
                        val name = newClassName.trim()

                        if (name.isNotBlank()) {
                            scope.launch {
                                saving = true
                                try {
                                    val exists = classes.any {
                                        it.sectionId == section.id &&
                                            it.className.equals(
                                                name,
                                                ignoreCase = true
                                            )
                                    }

                                    if (exists) {
                                        message = "یہ کلاس پہلے سے موجود ہے"
                                    } else {
                                        supabase.from("school_classes").insert(
                                            SchoolClassInsert(
                                                sectionId = section.id,
                                                className = name
                                            )
                                        )
                                        showAddClass = false
                                        loadSchoolData()
                                        message = "کلاس شامل ہوگئی"
                                    }
                                } catch (e: Exception) {
                                    message = "کلاس شامل نہیں ہوئی: ${e.message}"
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }
                ) {
                    Text("محفوظ کریں")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddClass = false }) {
                    Text("منسوخ")
                }
            }
        )
    }

    // پہلے سے موجود طالب علم کو اسکول کلاس میں شامل کرنا
    if (showAddStudent && selectedClass != null) {
        AlertDialog(
            onDismissRequest = { showAddStudent = false },
            title = { Text("موجودہ طالب علم شامل کریں") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "یہاں سے موجودہ طالب علم منتخب کریں۔ نیا ریکارڈ نہیں بنے گا۔"
                    )

                    if (availableStudents.isEmpty()) {
                        Text("کوئی غیر منسلک طالب علم موجود نہیں")
                    }

                    availableStudents.forEach { student ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    scope.launch {
                                        saving = true
                                        try {
                                            supabase.from("students").update({
                                                set(
                                                    "school_class_id",
                                                    selectedClass!!.id
                                                )
                                            }) {
                                                filter {
                                                    eq("id", student.id)
                                                }
                                            }

                                            showAddStudent = false
                                            loadClassStudents(selectedClass!!.id)
                                            message = "طالب علم اسکول کلاس میں شامل ہوگیا"
                                        } catch (e: Exception) {
                                            message = "شامل نہیں ہوا: ${e.message}"
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    student.fullName,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("رول نمبر: ${student.rollNumber ?: "درج نہیں"}")
                                Text("شامل کرنے کے لیے دبائیں")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddStudent = false }) {
                    Text("بند کریں")
                }
            }
        )
    }
}
