
package com.tayyibia.academy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

private val AssignmentGreen = Color(0xFF00543F)

@Serializable
private data class AssignmentTeacher(
    val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
private data class AssignmentRow(
    val id: String,
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("school_class_id") val schoolClassId: String
)

@Serializable
private data class AssignmentInsert(
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("school_class_id") val schoolClassId: String,
    @SerialName("assigned_by") val assignedBy: String
)

@Composable
fun SchoolTeacherAssignmentDialog(
    supabase: SupabaseClient,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var teachers by remember { mutableStateOf(emptyList<AssignmentTeacher>()) }
    var sections by remember { mutableStateOf(emptyList<SchoolSection>()) }
    var classes by remember { mutableStateOf(emptyList<SchoolClass>()) }
    var assignments by remember { mutableStateOf(emptyList<AssignmentRow>()) }

    var selectedTeacher by remember { mutableStateOf<AssignmentTeacher?>(null) }
    var selectedSection by remember { mutableStateOf<SchoolSection?>(null) }
    var selectedClass by remember { mutableStateOf<SchoolClass?>(null) }

    var teacherMenu by remember { mutableStateOf(false) }
    var sectionMenu by remember { mutableStateOf(false) }
    var classMenu by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var allowed by remember { mutableStateOf(false) }

    val currentUserId = supabase.auth.currentUserOrNull()?.id

    fun loadData() {
        scope.launch {
            loading = true
            message = ""

            try {
                val uid = currentUserId
                    ?: throw Exception("دوبارہ لاگ اِن کریں")

                val profile = supabase.from("profiles")
                    .select {
                        filter { eq("id", uid) }
                    }
                    .decodeList<AppUser>()
                    .firstOrNull()
                    ?: throw Exception("صارف کا پروفائل نہیں ملا")

                val permission = supabase.from("user_permissions")
                    .select {
                        filter {
                            eq("user_id", uid)
                            eq("permission_key", "assign_school_class")
                            eq("is_allowed", true)
                        }
                    }
                    .decodeList<UserPermissionRow>()
                    .isNotEmpty()

                allowed = profile.isActive &&
                    (profile.role == "super_admin" ||
                        (profile.role == "admin" && permission))

                if (!allowed) {
                    throw Exception("آپ کو استاد کی جماعت مقرر کرنے کی اجازت نہیں")
                }

                teachers = supabase.from("teachers")
                    .select()
                    .decodeList<AssignmentTeacher>()
                    .filter { it.isActive && it.userId != null }

                sections = supabase.from("school_sections")
                    .select()
                    .decodeList<SchoolSection>()

                classes = supabase.from("school_classes")
                    .select()
                    .decodeList<SchoolClass>()

                assignments = supabase.from("teacher_school_class_assignments")
                    .select()
                    .decodeList<AssignmentRow>()

            } catch (e: Exception) {
                message = e.message ?: "ریکارڈ حاصل نہیں ہو سکا"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) onDismiss()
            },
            title = {
                Text(
                    "استاد کو اسکول جماعت مقرر کریں",
                    color = AssignmentGreen,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 540.dp)
                ) {
                    if (loading) {
                        Box(
                            Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = AssignmentGreen
                            )
                        }
                    } else if (!allowed) {
                        Text(
                            message.ifBlank {
                                "آپ کو اجازت حاصل نہیں"
                            },
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            "استاد منتخب کریں",
                            fontWeight = FontWeight.Bold
                        )

                        Box {
                            OutlinedButton(
                                onClick = { teacherMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    selectedTeacher?.fullName
                                        ?: "استاد منتخب کریں"
                                )
                            }

                            DropdownMenu(
                                expanded = teacherMenu,
                                onDismissRequest = {
                                    teacherMenu = false
                                }
                            ) {
                                teachers.forEach { teacher ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(teacher.fullName)
                                        },
                                        onClick = {
                                            selectedTeacher = teacher
                                            teacherMenu = false

                                            val old = assignments
                                                .firstOrNull {
                                                    it.teacherId == teacher.id
                                                }

                                            selectedClass = classes
                                                .firstOrNull {
                                                    it.id == old?.schoolClassId
                                                }

                                            selectedSection = sections
                                                .firstOrNull {
                                                    it.id == selectedClass?.sectionId
                                                }
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            "اسکول کا شعبہ",
                            fontWeight = FontWeight.Bold
                        )

                        Box {
                            OutlinedButton(
                                onClick = { sectionMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    selectedSection?.sectionName
                                        ?: "شعبہ منتخب کریں"
                                )
                            }

                            DropdownMenu(
                                expanded = sectionMenu,
                                onDismissRequest = {
                                    sectionMenu = false
                                }
                            ) {
                                sections.forEach { section ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(section.sectionName)
                                        },
                                        onClick = {
                                            selectedSection = section
                                            selectedClass = null
                                            sectionMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            "اسکول کی جماعت",
                            fontWeight = FontWeight.Bold
                        )

                        Box {
                            OutlinedButton(
                                onClick = {
                                    if (selectedSection != null) {
                                        classMenu = true
                                    }
                                },
                                enabled = selectedSection != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    selectedClass?.className
                                        ?: "جماعت منتخب کریں"
                                )
                            }

                            DropdownMenu(
                                expanded = classMenu,
                                onDismissRequest = {
                                    classMenu = false
                                }
                            ) {
                                classes
                                    .filter {
                                        it.sectionId == selectedSection?.id
                                    }
                                    .forEach { schoolClass ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(schoolClass.className)
                                            },
                                            onClick = {
                                                selectedClass = schoolClass
                                                classMenu = false
                                            }
                                        )
                                    }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        val currentAssignment = assignments
                            .firstOrNull {
                                it.teacherId == selectedTeacher?.id
                            }

                        if (selectedTeacher != null) {
                            Text(
                                if (currentAssignment != null) {
                                    "اس استاد کو پہلے سے ایک جماعت مقرر ہے۔ نئی جماعت منتخب کرکے تبدیل کر سکتے ہیں۔"
                                } else {
                                    "اس استاد کو ابھی کوئی اسکول جماعت مقرر نہیں۔"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "موجودہ تفویضات",
                            fontWeight = FontWeight.Bold,
                            color = AssignmentGreen
                        )

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 130.dp)
                        ) {
                            items(
                                assignments,
                                key = { it.id }
                            ) { assignment ->
                                val teacher = teachers.firstOrNull {
                                    it.id == assignment.teacherId
                                }
                                val schoolClass = classes.firstOrNull {
                                    it.id == assignment.schoolClassId
                                }

                                if (teacher != null) {
                                    Text(
                                        "${teacher.fullName} — ${schoolClass?.className ?: "جماعت دستیاب نہیں"}",
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (message.isNotBlank() && allowed) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            message,
                            color = if (message.contains("محفوظ")) AssignmentGreen
                            else MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = allowed &&
                        !loading &&
                        !saving &&
                        selectedTeacher != null &&
                        selectedClass != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AssignmentGreen
                    ),
                    onClick = {
                        scope.launch {
                            saving = true
                            message = ""

                            try {
                                val uid = currentUserId
                                    ?: throw Exception("دوبارہ لاگ اِن کریں")

                                val teacher = selectedTeacher!!
                                val schoolClass = selectedClass!!

                                val existing = assignments.firstOrNull {
                                    it.teacherId == teacher.id
                                }

                                if (existing != null) {
                                    supabase.from(
                                        "teacher_school_class_assignments"
                                    ).update({
                                        set(
                                            "school_class_id",
                                            schoolClass.id
                                        )
                                        set("assigned_by", uid)
                                    }) {
                                        filter {
                                            eq("id", existing.id)
                                        }
                                    }
                                } else {
                                    supabase.from(
                                        "teacher_school_class_assignments"
                                    ).insert(
                                        AssignmentInsert(
                                            teacherId = teacher.id,
                                            schoolClassId = schoolClass.id,
                                            assignedBy = uid
                                        )
                                    )
                                }

                                message = "جماعت کامیابی سے محفوظ ہوگئی"
                                loadData()

                            } catch (e: Exception) {
                                message = "جماعت محفوظ نہیں ہوئی: ${e.message}"
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (saving) "محفوظ ہو رہا ہے..."
                        else "جماعت مقرر / تبدیل کریں"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    enabled = !saving
                ) {
                    Text("بند کریں")
                }
            }
        )
    }
}
