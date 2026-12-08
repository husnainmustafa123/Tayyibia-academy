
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
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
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
private data class SchoolStudentId(
    val id: String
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

    var showSectionMenu by remember { mutableStateOf(false) }
    var showClassMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf("") }
    var renameId by remember { mutableStateOf("") }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf("") }

    var newClassName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val today = LocalDate.now().toString()

    suspend fun loadSchoolData() {
        loading = true
        try {
            sections = supabase.from("school_sections")
                .select().decodeList<SchoolSection>()

            classes = supabase.from("school_classes")
                .select().decodeList<SchoolClass>()

            selectedSection?.let { old ->
                selectedSection = sections.firstOrNull { it.id == old.id }
            }

            selectedClass?.let { old ->
                selectedClass = classes.firstOrNull { it.id == old.id }
            }
        } catch (e: Exception) {
            message = "اسکول کا ڈیٹا حاصل نہیں ہوا: ${e.message}"
        } finally {
            loading = false
        }
    }

    suspend fun loadClassStudents(classId: String) {
        loading = true
        try {
            students = supabase.from("students").select {
                filter { eq("school_class_id", classId) }
            }.decodeList<SchoolStudentRow>()

            attendance = supabase.from("school_student_attendance").select {
                filter { eq("attendance_date", today) }
            }.decodeList<SchoolAttendanceRow>()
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
            val all = supabase.from("students")
                .select().decodeList<SchoolStudentRow>()

            availableStudents = all.filter {
                it.schoolClassId.isNullOrBlank()
            }
        } catch (e: Exception) {
            message = "طلبہ کی فہرست حاصل نہیں ہوئی: ${e.message}"
        } finally {
            loading = false
        }
    }

    fun openRenameSection(section: SchoolSection) {
        renameTarget = "section"
        renameId = section.id
        renameText = section.sectionName
        showRenameDialog = true
        showSectionMenu = false
    }

    fun openRenameClass(schoolClass: SchoolClass) {
        renameTarget = "class"
        renameId = schoolClass.id
        renameText = schoolClass.className
        showRenameDialog = true
        showClassMenu = false
    }

    fun openDeleteSection(section: SchoolSection) {
        deleteTarget = "section"
        deleteId = section.id
        showDeleteDialog = true
        showSectionMenu = false
    }

    fun openDeleteClass(schoolClass: SchoolClass) {
        deleteTarget = "class"
        deleteId = schoolClass.id
        showDeleteDialog = true
        showClassMenu = false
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
                modifier = Modifier.fillMaxSize().padding(16.dp)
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

                // تمام شعبے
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
                                Column(Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            section.sectionName,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SchoolGreen,
                                            modifier = Modifier.weight(1f)
                                        )

                                        TextButton(
                                            onClick = {
                                                selectedSection = section
                                                showSectionMenu = true
                                            }
                                        ) {
                                            Text("انتظام")
                                        }
                                    }

                                    Text("کل کلاسیں: ${sectionClasses.size}")

                                    Spacer(Modifier.height(8.dp))

                                    sectionClasses.forEach { schoolClass ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "• ${schoolClass.className}",
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        selectedSection = section
                                                        selectedClass = schoolClass
                                                        scope.launch {
                                                            loadClassStudents(schoolClass.id)
                                                        }
                                                    }
                                                    .padding(vertical = 8.dp),
                                                fontSize = 17.sp
                                            )

                                            TextButton(
                                                onClick = {
                                                    selectedSection = section
                                                    selectedClass = schoolClass
                                                    showClassMenu = true
                                                }
                                            ) {
                                                Text("انتظام")
                                            }
                                        }
                                    }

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
                        onClick = { scope.launch { loadSchoolData() } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("دوبارہ لوڈ کریں")
                    }
                }

                // کسی شعبے کے اندر کلاسیں
                else if (selectedClass == null) {
                    val section = selectedSection!!

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            section.sectionName,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = SchoolGreen,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(onClick = { showSectionMenu = true }) {
                            Text("شعبے کا انتظام")
                        }
                    }

                    val sectionClasses = classes.filter {
                        it.sectionId == section.id
                    }

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(sectionClasses, key = { it.id }) { schoolClass ->
                            Card(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                            .clickable {
                                                selectedClass = schoolClass
                                                scope.launch {
                                                    loadClassStudents(schoolClass.id)
                                                }
                                            }
                                    ) {
                                        Text(
                                            schoolClass.className,
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SchoolGreen
                                        )
                                        Text("کلاس کھولنے کے لیے یہاں دبائیں")
                                    }

                                    TextButton(
                                        onClick = {
                                            selectedClass = schoolClass
                                            showClassMenu = true
                                        }
                                    ) {
                                        Text("انتظام")
                                    }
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

                // کلاس کے طلبہ
                else if (!attendanceMode) {
                    Text(
                        "کلاس: ${selectedClass!!.className}",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolGreen
                    )

                    Text("کل طلبہ: ${students.size}")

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
                        onClick = { attendanceMode = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6546A5)
                        )
                    ) {
                        Text("اسکول کی حاضری لگائیں")
                    }

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(students, key = { it.id }) { student ->
                            Card(
                                modifier = Modifier.fillMaxWidth()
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
                                    Text("رول نمبر: ${student.rollNumber ?: "درج نہیں"}")
                                }
                            }
                        }
                    }
                }

                // اسکول حاضری
                else {
                    Text("تاریخ: $today", color = SchoolGreen)
                    Text(
                        "محفوظ شدہ حاضری تبدیل نہیں ہو سکے گی۔",
                        color = Color.Red
                    )

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(students, key = { it.id }) { student ->
                            val savedStatus = attendance.find {
                                it.studentId == student.id
                            }?.status

                            val selectedStatus =
                                savedStatus ?: attendanceMarks[student.id]

                            Card(
                                modifier = Modifier.fillMaxWidth()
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
                                    Text("رول نمبر: ${student.rollNumber ?: "درج نہیں"}")

                                    if (savedStatus != null) {
                                        Text(
                                            "محفوظ شدہ حاضری: $savedStatus",
                                            color = SchoolGreen
                                        )
                                    } else {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf("حاضر", "غیر حاضر", "چھٹی").forEach { status ->
                                                FilterChip(
                                                    selected = selectedStatus == status,
                                                    onClick = {
                                                        attendanceMarks =
                                                            attendanceMarks + (student.id to status)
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
                                            attendance.none { it.studentId == student.id }
                                        ) {
                                            SchoolAttendanceInsert(
                                                studentId = student.id,
                                                attendanceDate = today,
                                                status = status,
                                                markedBy = adminId
                                            )
                                        } else null
                                    }

                                    if (newRecords.isEmpty()) {
                                        message = "نئی حاضری منتخب کریں"
                                    } else {
                                        supabase.from("school_student_attendance")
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
                        Text(if (saving) "محفوظ ہو رہی ہے..." else "حاضری محفوظ کریں")
                    }
                }
            }
        }
    }

    // سیکشن انتظام
    if (showSectionMenu && selectedSection != null) {
        AlertDialog(
            onDismissRequest = { showSectionMenu = false },
            title = { Text("شعبے کا انتظام") },
            text = { Text("شعبہ: ${selectedSection!!.sectionName}") },
            confirmButton = {
                TextButton(
                    onClick = { openRenameSection(selectedSection!!) }
                ) {
                    Text("نام تبدیل کریں")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = { openDeleteSection(selectedSection!!) }
                    ) {
                        Text("حذف کریں")
                    }
                    TextButton(onClick = { showSectionMenu = false }) {
                        Text("بند کریں")
                    }
                }
            }
        )
    }

    // کلاس انتظام
    if (showClassMenu && selectedClass != null) {
        AlertDialog(
            onDismissRequest = { showClassMenu = false },
            title = { Text("کلاس کا انتظام") },
            text = { Text("کلاس: ${selectedClass!!.className}") },
            confirmButton = {
                TextButton(
                    onClick = { openRenameClass(selectedClass!!) }
                ) {
                    Text("نام تبدیل کریں")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = { openDeleteClass(selectedClass!!) }
                    ) {
                        Text("حذف کریں")
                    }
                    TextButton(onClick = { showClassMenu = false }) {
                        Text("بند کریں")
                    }
                }
            }
        )
    }

    // نام تبدیل کرنے کا ڈائیلاگ
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = {
                Text(
                    if (renameTarget == "section") "شعبے کا نام تبدیل کریں"
                    else "کلاس کا نام تبدیل کریں"
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("نیا نام") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameText.isNotBlank() && !saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            try {
                                if (renameTarget == "section") {
                                    supabase.from("school_sections").update({
                                        set("section_name", renameText.trim())
                                    }) {
                                        filter { eq("id", renameId) }
                                    }
                                } else {
                                    supabase.from("school_classes").update({
                                        set("class_name", renameText.trim())
                                    }) {
                                        filter { eq("id", renameId) }
                                    }
                                }

                                showRenameDialog = false
                                loadSchoolData()
                                message = "نام کامیابی سے تبدیل ہوگیا"
                            } catch (e: Exception) {
                                message = "نام تبدیل نہیں ہوا: ${e.message}"
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text("محفوظ کریں")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("منسوخ")
                }
            }
        )
    }

    // حذف کرنے کی تصدیق
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف کرنے کی تصدیق") },
            text = {
                Text(
                    if (deleteTarget == "section") {
                        "کیا آپ یہ شعبہ حذف کرنا چاہتے ہیں؟ اس میں کلاسیں موجود ہوں تو حذف نہیں ہوگا۔"
                    } else {
                        "کیا آپ یہ کلاس حذف کرنا چاہتے ہیں؟ اس میں طلبہ موجود ہوں تو حذف نہیں ہوگی۔"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            try {
                                if (deleteTarget == "section") {
                                    val sectionClasses = classes.filter {
                                        it.sectionId == deleteId
                                    }

                                    if (sectionClasses.isNotEmpty()) {
                                        throw Exception(
                                            "اس شعبے میں کلاسیں موجود ہیں۔ پہلے کلاسیں منتقل یا حذف کریں۔"
                                        )
                                    }

                                    supabase.from("school_sections").delete {
                                        filter { eq("id", deleteId) }
                                    }

                                    selectedSection = null
                                } else {
                                    val assignedStudents = supabase
                                        .from("students").select {
                                            filter {
                                                eq("school_class_id", deleteId)
                                            }
                                        }.decodeList<SchoolStudentId>()

                                    if (assignedStudents.isNotEmpty()) {
                                        throw Exception(
                                            "اس کلاس میں طلبہ موجود ہیں۔ پہلے طلبہ دوسری کلاس میں منتقل کریں۔"
                                        )
                                    }

                                    supabase.from("school_classes").delete {
                                        filter { eq("id", deleteId) }
                                    }

                                    selectedClass = null
                                    students = emptyList()
                                }

                                showDeleteDialog = false
                                loadSchoolData()
                                message = "حذف کامیابی سے مکمل ہوگیا"
                            } catch (e: Exception) {
                                message = e.message ?: "حذف نہیں ہو سکا"
                                showDeleteDialog = false
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text("ہاں، حذف کریں")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("واپس")
                }
            }
        )
    }

    // نئی کلاس شامل کرنا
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
                    enabled = newClassName.isNotBlank() && !saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            try {
                                val section = selectedSection!!
                                val exists = classes.any {
                                    it.sectionId == section.id &&
                                        it.className.equals(
                                            newClassName.trim(),
                                            ignoreCase = true
                                        )
                                }

                                if (exists) {
                                    throw Exception("یہ کلاس پہلے سے موجود ہے")
                                }

                                supabase.from("school_classes").insert(
                                    SchoolClassInsert(
                                        sectionId = section.id,
                                        className = newClassName.trim()
                                    )
                                )

                                showAddClass = false
                                loadSchoolData()
                                message = "کلاس شامل ہوگئی"
                            } catch (e: Exception) {
                                message = "کلاس شامل نہیں ہوئی: ${e.message}"
                            } finally {
                                saving = false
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

    // پہلے سے موجود طالب علم شامل کرنا
    if (showAddStudent && selectedClass != null) {
        AlertDialog(
            onDismissRequest = { showAddStudent = false },
            title = { Text("موجودہ طالب علم شامل کریں") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("موجودہ طالب علم منتخب کریں۔ نیا ریکارڈ نہیں بنے گا۔")

                    if (availableStudents.isEmpty()) {
                        Text("کوئی غیر منسلک طالب علم موجود نہیں")
                    }

                    availableStudents.forEach { student ->
                        Card(
                            modifier = Modifier.fillMaxWidth()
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
                                                filter { eq("id", student.id) }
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
                                Text(student.fullName, fontWeight = FontWeight.Bold)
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
