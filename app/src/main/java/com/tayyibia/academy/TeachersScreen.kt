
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val TeacherGreen = Color(0xFF00543F)
private val TeacherCream = Color(0xFFFFF8E7)

@Serializable
data class TeacherRecord(
    val id: String? = null,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("father_name")
    val fatherName: String? = null,
    val phone: String? = null,
    @SerialName("is_active")
    val isActive: Boolean = true
)

@Composable
fun TeachersScreen(
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    var teachers by remember {
        mutableStateOf(emptyList<TeacherRecord>())
    }

    var searchText by remember { mutableStateOf("") }
    var showInactive by remember { mutableStateOf(false) }
    var showForm by remember { mutableStateOf(false) }
    var selectedTeacher by remember {
        mutableStateOf<TeacherRecord?>(null)
    }
    var teacherToChange by remember {
        mutableStateOf<TeacherRecord?>(null)
    }

    var editingTeacher by remember {
        mutableStateOf<TeacherRecord?>(null)
    }

    var teacherName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun loadTeachers() {
        scope.launch {
            loading = true
            message = ""

            try {
                teachers = supabase
                    .from("teachers")
                    .select()
                    .decodeList<TeacherRecord>()
            } catch (e: Exception) {
                message = "اساتذہ کا ریکارڈ حاصل نہیں ہوا: ${e.message}"
            }

            loading = false
        }
    }

    fun openNewForm() {
        editingTeacher = null
        teacherName = ""
        fatherName = ""
        phone = ""
        message = ""
        showForm = true
    }

    fun openEditForm(teacher: TeacherRecord) {
        editingTeacher = teacher
        teacherName = teacher.fullName
        fatherName = teacher.fatherName.orEmpty()
        phone = teacher.phone.orEmpty()
        message = ""
        selectedTeacher = null
        showForm = true
    }

    fun saveTeacher() {
        if (teacherName.isBlank()) {
            message = "استاد کا نام درج کریں"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                val oldTeacher = editingTeacher

                if (oldTeacher == null) {
                    val newTeacher = TeacherRecord(
                        fullName = teacherName.trim(),
                        fatherName = fatherName.trim(),
                        phone = phone.trim(),
                        isActive = true
                    )

                    supabase.from("teachers").insert(newTeacher)
                } else {
                    val teacherId = oldTeacher.id
                        ?: throw Exception("استاد کی شناخت موجود نہیں")

                    supabase.from("teachers").update({
                        set("full_name", teacherName.trim())
                        set("father_name", fatherName.trim())
                        set("phone", phone.trim())
                    }) {
                        filter {
                            eq("id", teacherId)
                        }
                    }
                }

                showForm = false
                message = "استاد کا ریکارڈ محفوظ ہو گیا"
                loadTeachers()

            } catch (e: Exception) {
                message = "ریکارڈ محفوظ نہیں ہوا: ${e.message}"
            }

            saving = false
        }
    }

    fun changeTeacherStatus(teacher: TeacherRecord) {
        scope.launch {
            saving = true
            message = ""

            try {
                val teacherId = teacher.id
                    ?: throw Exception("استاد کی شناخت موجود نہیں")

                supabase.from("teachers").update({
                    set("is_active", !teacher.isActive)
                }) {
                    filter {
                        eq("id", teacherId)
                    }
                }

                teacherToChange = null
                selectedTeacher = null
                message = if (teacher.isActive) {
                    "استاد غیر فعال ہو گیا"
                } else {
                    "استاد دوبارہ فعال ہو گیا"
                }

                loadTeachers()

            } catch (e: Exception) {
                message = "تبدیلی محفوظ نہیں ہوئی: ${e.message}"
            }

            saving = false
        }
    }

    LaunchedEffect(Unit) {
        loadTeachers()
    }

    val filteredTeachers = teachers.filter { teacher ->
        teacher.isActive != showInactive &&
        (
            searchText.isBlank() ||
            teacher.fullName.contains(searchText.trim(), true) ||
            teacher.fatherName.orEmpty().contains(searchText.trim(), true) ||
            teacher.phone.orEmpty().contains(searchText.trim(), true)
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = TeacherCream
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
                    Text("واپس", color = TeacherGreen)
                }

                Spacer(Modifier.weight(1f))

                Text(
                    "اساتذہ کا ریکارڈ",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = TeacherGreen
                )
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { openNewForm() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TeacherGreen
                )
            ) {
                Text("＋ نیا استاد شامل کریں", fontSize = 18.sp)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showInactive,
                    onClick = { showInactive = false },
                    label = { Text("فعال اساتذہ") }
                )

                FilterChip(
                    selected = showInactive,
                    onClick = { showInactive = true },
                    label = { Text("غیر فعال اساتذہ") }
                )
            }

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("استاد کا نام، والد کا نام یا نمبر تلاش کریں") },
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))

            Text(
                "کل اساتذہ: ${filteredTeachers.size}",
                color = TeacherGreen,
                fontWeight = FontWeight.Bold
            )

            if (message.isNotBlank()) {
                Text(message, color = TeacherGreen)
            }

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TeacherGreen)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredTeachers) { teacher ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clickable {
                                    selectedTeacher = teacher
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    teacher.fullName,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeacherGreen
                                )

                                Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                                Text("رابطہ نمبر: ${teacher.phone.orEmpty()}")

                                Text(
                                    if (teacher.isActive) "فعال استاد"
                                    else "غیر فعال استاد",
                                    color = TeacherGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) showForm = false
            },
            title = {
                Text(
                    if (editingTeacher == null)
                        "نیا استاد شامل کریں"
                    else
                        "استاد کی معلومات میں ترمیم"
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("استاد کا نام") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text("والد کا نام") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رابطہ نمبر") },
                        singleLine = true
                    )

                    if (message.isNotBlank()) {
                        Text(message, color = Color.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { saveTeacher() }
                ) {
                    Text(
                        if (saving) "محفوظ ہو رہا ہے..." else "محفوظ کریں",
                        color = TeacherGreen
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { showForm = false }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }

    selectedTeacher?.let { teacher ->
        AlertDialog(
            onDismissRequest = {
                selectedTeacher = null
            },
            title = {
                Text("استاد کی مکمل معلومات")
            },
            text = {
                Column {
                    Text("نام: ${teacher.fullName}")
                    Text("والد کا نام: ${teacher.fatherName.orEmpty()}")
                    Text("رابطہ نمبر: ${teacher.phone.orEmpty()}")
                    Text(
                        if (teacher.isActive) "حیثیت: فعال"
                        else "حیثیت: غیر فعال"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { openEditForm(teacher) }
                ) {
                    Text("ترمیم کریں", color = TeacherGreen)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        teacherToChange = teacher
                        selectedTeacher = null
                    }
                ) {
                    Text(
                        if (teacher.isActive) "غیر فعال کریں"
                        else "دوبارہ فعال کریں",
                        color = TeacherGreen
                    )
                }
            }
        )
    }

    teacherToChange?.let { teacher ->
        AlertDialog(
            onDismissRequest = {
                if (!saving) teacherToChange = null
            },
            title = {
                Text(
                    if (teacher.isActive)
                        "استاد کو غیر فعال کریں؟"
                    else
                        "استاد کو دوبارہ فعال کریں؟"
                )
            },
            text = {
                Text(
                    if (teacher.isActive)
                        "استاد کی معلومات محفوظ رہیں گی، صرف فعال فہرست سے ہٹ جائیں گی۔"
                    else
                        "یہ استاد دوبارہ فعال اساتذہ کی فہرست میں شامل ہو جائے گا۔"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        changeTeacherStatus(teacher)
                    }
                ) {
                    Text("جی، تصدیق کریں", color = TeacherGreen)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { teacherToChange = null }
                ) {
                    Text("واپس")
                }
            }
        )
    }
}
