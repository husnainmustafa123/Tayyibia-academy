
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
    val phone: String? = null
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
    var showForm by remember { mutableStateOf(false) }
    var selectedTeacher by remember {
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
                message = "ریکارڈ حاصل نہیں ہوا: ${e.message}"
            } finally {
                loading = false
            }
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
        selectedTeacher = null
        message = ""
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
                val record = TeacherRecord(
                    id = editingTeacher?.id,
                    fullName = teacherName.trim(),
                    fatherName = fatherName.trim(),
                    phone = phone.trim()
                )

                if (editingTeacher == null) {
                    supabase.from("teachers").insert(record)
                } else {
                    val teacherId = editingTeacher?.id
                        ?: throw Exception("استاد کی شناخت نہیں ملی")

                    supabase.from("teachers").update({
                        set("full_name", record.fullName)
                        set("father_name", record.fatherName)
                        set("phone", record.phone)
                    }) {
                        filter {
                            eq("id", teacherId)
                        }
                    }
                }

                showForm = false
                loadTeachers()
            } catch (e: Exception) {
                message = "محفوظ نہیں ہوا: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadTeachers()
    }

    val filteredTeachers = teachers.filter { teacher ->
        searchText.isBlank() ||
            teacher.fullName.contains(
                searchText.trim(),
                ignoreCase = true
            ) ||
            teacher.fatherName.orEmpty().contains(
                searchText.trim(),
                ignoreCase = true
            ) ||
            teacher.phone.orEmpty().contains(
                searchText.trim(),
                ignoreCase = true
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

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = { openNewForm() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TeacherGreen
                )
            ) {
                Text("+ نیا استاد شامل کریں", fontSize = 18.sp)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("استاد کا نام یا نمبر تلاش کریں") },
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            Text(
                "کل اساتذہ: ${filteredTeachers.size}",
                color = TeacherGreen,
                fontWeight = FontWeight.Bold
            )

            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    ),
                    color = TeacherGreen
                )
            }

            if (message.isNotBlank() && !showForm) {
                Text(message, color = Color.Red)
            }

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
                            Text(
                                "والد کا نام: ${teacher.fatherName.orEmpty()}"
                            )
                            Text(
                                "رابطہ نمبر: ${teacher.phone.orEmpty()}"
                            )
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
                    onClick = { selectedTeacher = null }
                ) {
                    Text("بند کریں")
                }
            }
        )
    }
}
