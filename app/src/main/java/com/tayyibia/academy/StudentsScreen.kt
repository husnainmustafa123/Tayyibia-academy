package com.tayyibia.academy

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val StudentGreen = Color(0xFF00543F)
private val StudentCream = Color(0xFFFFF8E7)

@Serializable
data class StudentRecord(
    val id: String? = null,
    @SerialName("full_name") val fullName: String,
    @SerialName("father_name") val guardianName: String? = null,
    @SerialName("phone") val guardianPhone: String? = null,
    @SerialName("class_name") val className: String? = null,
    val address: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("roll_number") val rollNumber: String? = null,
    val department: String? = null,
    @SerialName("school_class") val schoolClass: String? = null,
    @SerialName("school_class_id") val schoolClassId: String? = null,
    @SerialName("date_of_birth") val dateOfBirth: String? = null,
    @SerialName("admission_date") val admissionDate: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("academy_class_id") val academyClassId: String? = null
)

private fun normalizeStudentText(value: String?): String =
    value.orEmpty().trim().replace(Regex("\\s+"), " ")
        .replace("ي", "ی").replace("ك", "ک")

@Composable
fun StudentsScreen(
    department: String = "",
    className: String = "درجہ اول",
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var students by remember { mutableStateOf(emptyList<StudentRecord>()) }
    var currentAcademyClassId by remember { mutableStateOf<String?>(null) }
    var schoolSections by remember { mutableStateOf(emptyList<SchoolSection>()) }
    var schoolClasses by remember { mutableStateOf(emptyList<SchoolClass>()) }

    var searchText by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    var rollNumber by remember { mutableStateOf("") }
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var schoolClass by remember { mutableStateOf("") }
    var selectedSchoolSection by remember { mutableStateOf<SchoolSection?>(null) }
    var showSectionMenu by remember { mutableStateOf(false) }
    var dateOfBirth by remember { mutableStateOf("") }
    var admissionDate by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var oldImageUrl by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> selectedImage = uri }

    fun loadStudents() {
        scope.launch {
            loading = true
            message = ""
            try {
                schoolSections = supabase.from("school_sections")
                    .select().decodeList<SchoolSection>()
                schoolClasses = supabase.from("school_classes")
                    .select().decodeList<SchoolClass>()

                // مستقل جماعت ID نام کی تبدیلی سے نہیں بدلتی۔
                val academyClass = supabase.from("academy_classes").select {
                    filter {
                        eq("department", department)
                        eq("class_name", className)
                    }
                }.decodeList<TeacherAcademyClass>().firstOrNull()
                    ?: throw Exception("یہ جماعت academy_classes میں نہیں ملی: $className")

                currentAcademyClassId = academyClass.id

                val allRecords = supabase.from("students")
                    .select().decodeList<StudentRecord>()

                students = allRecords.filter { student ->
                    student.academyClassId == academyClass.id
                }
            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہوا: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    fun openNewForm() {
        editingStudent = null
        rollNumber = ""
        studentName = ""
        fatherName = ""
        schoolClass = ""
        selectedSchoolSection = null
        dateOfBirth = ""
        admissionDate = ""
        phone = ""
        selectedImage = null
        oldImageUrl = null
        message = ""
        showForm = true
    }

    fun openEditForm(student: StudentRecord) {
        editingStudent = student
        rollNumber = student.rollNumber.orEmpty()
        studentName = student.fullName
        fatherName = student.guardianName.orEmpty()
        schoolClass = student.schoolClass.orEmpty()
        selectedSchoolSection = schoolClasses.firstOrNull {
            it.id == student.schoolClassId
        }?.let { linkedClass ->
            schoolSections.firstOrNull { it.id == linkedClass.sectionId }
        }
        dateOfBirth = student.dateOfBirth.orEmpty()
        admissionDate = student.admissionDate.orEmpty()
        phone = student.guardianPhone.orEmpty()
        oldImageUrl = student.imageUrl
        selectedImage = null
        message = ""
        selectedStudent = null
        showForm = true
    }

    suspend fun findOrCreateSchoolClass(section: SchoolSection, enteredClassName: String): SchoolClass {
        val cleanName = normalizeStudentText(enteredClassName)
        if (cleanName.isBlank()) throw Exception("اسکول کلاس کا نام درج کریں")

        val existing = supabase.from("school_classes").select {
            filter {
                eq("section_id", section.id)
                eq("class_name", cleanName)
            }
        }.decodeList<SchoolClass>().firstOrNull()

        if (existing != null) return existing

        // Unique index school_classes_section_id_class_name_key prevents duplicate classes.
        return try {
            supabase.from("school_classes")
                .insert(SchoolClassInsert(sectionId = section.id, className = cleanName)) {
                    select()
                }
                .decodeSingle<SchoolClass>()
        } catch (insertError: Exception) {
            // If another request created the same class at the same time, reuse it.
            val createdByOtherRequest = supabase.from("school_classes").select {
                filter {
                    eq("section_id", section.id)
                    eq("class_name", cleanName)
                }
            }.decodeList<SchoolClass>().firstOrNull()
            createdByOtherRequest ?: throw insertError
        }
    }

    fun saveStudent() {
        if (rollNumber.isBlank() || studentName.isBlank() || fatherName.isBlank() ||
            dateOfBirth.isBlank() || admissionDate.isBlank()
        ) {
            message = "نام، والد کا نام، رول نمبر اور تاریخیں درج کریں"
            return
        }

        // مدرسے کے طلبہ کے لیے اسکول سیکشن لازمی نہیں۔
        // اگر اسکول سیکشن منتخب کیا جائے تو کلاس کا نام بھی لازمی ہوگا۔
        if ((selectedSchoolSection == null) != schoolClass.isBlank()) {
            message = "اسکول سیکشن اور اسکول کلاس دونوں منتخب/درج کریں، یا دونوں خالی چھوڑ دیں"
            return
        }

        val datePattern = Regex("\\d{2}-\\d{2}-\\d{4}")
        if (!dateOfBirth.matches(datePattern) || !admissionDate.matches(datePattern)) {
            message = "تاریخ DD-MM-YYYY میں لکھیں"
            return
        }

        val duplicate = students.any {
            it.rollNumber.orEmpty() == rollNumber.trim() && it.id != editingStudent?.id
        }
        if (duplicate) {
            message = "یہ رول نمبر پہلے سے موجود ہے"
            return
        }

        if (currentAcademyClassId.isNullOrBlank()) {
            message = "جماعت کی مستقل شناخت نہیں ملی، پہلے جماعت کا ریکارڈ درست کریں"
            return
        }

        scope.launch {
            saving = true
            message = ""
            try {
                var imageUrl = oldImageUrl
                if (selectedImage != null) {
                    val bytes = context.contentResolver.openInputStream(selectedImage!!)
                        ?.use { it.readBytes() }
                        ?: throw Exception("تصویر نہیں پڑھی جا سکی")
                    val fileName = "${System.currentTimeMillis()}_${rollNumber.trim()}.jpg"
                    supabase.storage.from("student-photos").upload(fileName, bytes) {
                        upsert = true
                    }
                    imageUrl = supabase.storage.from("student-photos").publicUrl(fileName)
                }

                val dobParts = dateOfBirth.split("-")
                val admissionParts = admissionDate.split("-")
                val dob = "${dobParts[2]}-${dobParts[1]}-${dobParts[0]}"
                val admission = "${admissionParts[2]}-${admissionParts[1]}-${admissionParts[0]}"

                val linkedSchoolClass = selectedSchoolSection?.let { section ->
                    findOrCreateSchoolClass(section, schoolClass)
                }

                val record = StudentRecord(
                    id = editingStudent?.id,
                    fullName = studentName.trim(),
                    guardianName = fatherName.trim(),
                    guardianPhone = phone.trim(),
                    className = className,
                    department = department,
                    rollNumber = rollNumber.trim(),
                    schoolClass = linkedSchoolClass?.className,
                    schoolClassId = linkedSchoolClass?.id,
                    dateOfBirth = dob,
                    admissionDate = admission,
                    imageUrl = imageUrl,
                    academyClassId = currentAcademyClassId
                )

                if (editingStudent == null) {
                    supabase.from("students").insert(record)
                } else {
                    val studentId = editingStudent?.id
                        ?: throw Exception("طالب علم کی شناخت نہیں ملی")
                    supabase.from("students").update({
                        set("full_name", record.fullName)
                        set("father_name", record.guardianName)
                        set("phone", record.guardianPhone)
                        set("roll_number", record.rollNumber)
                        set("class_name", record.className)
                        set("department", record.department)
                        set("school_class", record.schoolClass)
                        set("school_class_id", record.schoolClassId)
                        set("date_of_birth", record.dateOfBirth)
                        set("admission_date", record.admissionDate)
                        set("image_url", record.imageUrl)
                        set("academy_class_id", record.academyClassId)
                    }) {
                        filter { eq("id", studentId) }
                    }
                }

                showForm = false
                selectedImage = null
                loadStudents()
            } catch (e: Exception) {
                message = "محفوظ نہیں ہوا: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    LaunchedEffect(department, className) { loadStudents() }

    val filteredStudents = students.filter { student ->
        searchText.isBlank() ||
            student.rollNumber.orEmpty().contains(searchText.trim(), ignoreCase = true) ||
            student.fullName.contains(searchText.trim(), ignoreCase = true)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(modifier = Modifier.fillMaxSize(), color = StudentCream) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) { Text("واپس", color = StudentGreen) }
                    Spacer(Modifier.weight(1f))
                    Text("طلبہ کا ریکارڈ", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = StudentGreen)
                }

                Spacer(Modifier.height(14.dp))
                Text(department, color = StudentGreen, fontSize = 18.sp)
                Text(className, color = StudentGreen, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { openNewForm() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = StudentGreen)
                ) { Text("+ نیا طالب علم شامل کریں", fontSize = 18.sp) }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("رول نمبر یا نام تلاش کریں") },
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Text("کل طلبہ: ${filteredStudents.size}", color = StudentGreen, fontWeight = FontWeight.Bold)

                if (loading) CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally), color = StudentGreen
                )
                if (message.isNotEmpty() && !showForm) Text(message, color = Color.Red)

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filteredStudents, key = { it.id ?: it.rollNumber.orEmpty() }) { student ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable {
                                selectedStudent = student
                            },
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!student.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = student.imageUrl,
                                        contentDescription = "طالب علم کی تصویر",
                                        modifier = Modifier.size(65.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("رول نمبر: ${student.rollNumber.orEmpty()}", color = StudentGreen, fontWeight = FontWeight.Bold)
                                    Text(student.fullName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Text("والد: ${student.guardianName.orEmpty()}")
                                    Text("مدرسہ جماعت: ${student.className.orEmpty()}")
                                    Text("اسکول کلاس: ${student.schoolClass.orEmpty()}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { if (!saving) showForm = false },
            title = { Text(if (editingStudent == null) "نیا طالب علم شامل کریں" else "طالب علم کی معلومات میں ترمیم") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())
                ) {
                    if (selectedImage != null) {
                        AsyncImage(model = selectedImage, contentDescription = "منتخب تصویر", modifier = Modifier.fillMaxWidth().height(140.dp))
                    } else if (!oldImageUrl.isNullOrBlank()) {
                        AsyncImage(model = oldImageUrl, contentDescription = "موجودہ تصویر", modifier = Modifier.fillMaxWidth().height(140.dp))
                    }
                    OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text("طالب علم کی تصویر منتخب کریں")
                    }

                    OutlinedTextField(
                        value = rollNumber, onValueChange = { rollNumber = it },
                        label = { Text("رول نمبر") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = studentName, onValueChange = { studentName = it },
                        label = { Text("طالب علم کا نام") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fatherName, onValueChange = { fatherName = it },
                        label = { Text("والد کا نام") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                    Text("اسکول کی معلومات (صرف اسکول کے طلبہ کے لیے)", color = StudentGreen, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { showSectionMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedSchoolSection?.sectionName ?: "فاؤنڈیشن / پرائمری / سیکنڈری")
                        }
                        DropdownMenu(expanded = showSectionMenu, onDismissRequest = { showSectionMenu = false }) {
                            schoolSections.forEach { section ->
                                DropdownMenuItem(
                                    text = { Text(section.sectionName) },
                                    onClick = {
                                        selectedSchoolSection = section
                                        showSectionMenu = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = schoolClass,
                        onValueChange = { schoolClass = it },
                        label = { Text("اسکول کلاس (مثلاً فاؤنڈیشن 2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "اسکول سیکشن اور کلاس صرف اسکول کے طالب علم کے لیے درج کریں۔ کلاس پہلے سے موجود ہو تو اسی میں طالب علم شامل ہوگا۔",
                        color = StudentGreen,
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = dateOfBirth, onValueChange = { dateOfBirth = it },
                        label = { Text("تاریخ پیدائش (DD-MM-YYYY)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = admissionDate, onValueChange = { admissionDate = it },
                        label = { Text("تاریخ داخلہ (DD-MM-YYYY)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone, onValueChange = { phone = it },
                        label = { Text("رابطہ نمبر") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (message.isNotEmpty()) Text(message, color = Color.Red)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = { saveStudent() }) {
                    Text(if (saving) "محفوظ ہو رہا ہے..." else "محفوظ کریں", color = StudentGreen)
                }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showForm = false }) { Text("منسوخ") }
            }
        )
    }

    selectedStudent?.let { student ->
        AlertDialog(
            onDismissRequest = { selectedStudent = null },
            title = { Text("طالب علم کی مکمل معلومات") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (!student.imageUrl.isNullOrBlank()) {
                        AsyncImage(model = student.imageUrl, contentDescription = "طالب علم کی تصویر", modifier = Modifier.fillMaxWidth().height(150.dp))
                    }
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
                TextButton(onClick = { openEditForm(student) }) { Text("ترمیم کریں", color = StudentGreen) }
            },
            dismissButton = {
                TextButton(onClick = { selectedStudent = null }) { Text("بند کریں") }
            }
        )
    }
}
