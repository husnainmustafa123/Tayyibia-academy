
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import io.github.jan.supabase.postgrest.from

private val DeptGreen = Color(0xFF00543F)
private val DeptCream = Color(0xFFFFF8E7)

@Serializable
data class AcademyClass(
    val department: String,
    @SerialName("class_name")
    val className: String
)

@Composable
fun DepartmentsScreen(
    onBack: () -> Unit = {},
    onClassSelected: (String, String) -> Unit = { _, _ -> },
    onGlobalSearch: (String) -> Unit = {}
) {
    val departments = listOf(
        "شعبہ حفظ",
        "شعبہ ناظرہ",
        "شعبہ درس نظامی"
    )

    val classes = remember {
        mutableStateMapOf<String, List<String>>()
    }

    var selectedDepartment by remember {
        mutableStateOf<String?>(null)
    }

    var searchText by remember { mutableStateOf("") }
    var newClassName by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    fun loadClasses() {
        scope.launch {
            loading = true
            message = ""

            try {
                val records = supabase
                    .from("academy_classes")
                    .select()
                    .decodeList<AcademyClass>()

                classes.clear()

                departments.forEach { department ->
                    classes[department] = records
                        .filter { it.department == department }
                        .map { it.className }
                        .distinct()
                }
            } catch (e: Exception) {
                message = "جماعتیں حاصل نہیں ہوئیں: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadClasses()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = DeptCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (selectedDepartment != null) {
                                selectedDepartment = null
                                message = ""
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Text("واپس", color = DeptGreen)
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        "طلبہ کا ریکارڈ",
                        color = DeptGreen,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(22.dp))

                if (selectedDepartment == null) {
                    Text(
                        "طالب علم تلاش کریں",
                        color = DeptGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("نام یا رول نمبر لکھیں")
                        },
                        singleLine = true
                    )

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (searchText.isNotBlank()) {
                                onGlobalSearch(searchText.trim())
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeptGreen
                        )
                    ) {
                        Text("تلاش کریں", fontSize = 18.sp)
                    }

                    Spacer(Modifier.height(28.dp))

                    Text(
                        "شعبہ منتخب کریں",
                        color = DeptGreen,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(18.dp))

                    departments.forEach { department ->
                        DepartmentCard(
                            title = department,
                            subtitle = "${classes[department]?.size ?: 0} جماعتیں",
                            onClick = {
                                selectedDepartment = department
                                message = ""
                            }
                        )

                        Spacer(Modifier.height(15.dp))
                    }
                } else {
                    Text(
                        selectedDepartment!!,
                        color = DeptGreen,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = {
                            newClassName = ""
                            message = ""
                            showAddDialog = true
                        },
                        enabled = !saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeptGreen
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text(
                            "+ نئی جماعت شامل کریں",
                            fontSize = 18.sp
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Text(
                        "جماعت منتخب کریں",
                        color = DeptGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(14.dp))

                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(
                                Alignment.CenterHorizontally
                            ),
                            color = DeptGreen
                        )
                    }

                    classes[selectedDepartment]?.forEach { className ->
                        DepartmentCard(
                            title = className,
                            subtitle = "طلبہ کا ریکارڈ کھولیں",
                            onClick = {
                                onClassSelected(
                                    selectedDepartment!!,
                                    className
                                )
                            }
                        )

                        Spacer(Modifier.height(13.dp))
                    }
                }

                if (message.isNotEmpty()) {
                    Text(
                        message,
                        color = Color.Red,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }

                Spacer(Modifier.height(25.dp))

                Text(
                    "دارالعلوم طیبیہ طاہریہ اکیڈمی",
                    modifier = Modifier.fillMaxWidth(),
                    color = DeptGreen,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showAddDialog && selectedDepartment != null) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) showAddDialog = false
            },
            title = {
                Text("نئی جماعت بنائیں")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = newClassName,
                        onValueChange = {
                            newClassName = it
                            message = ""
                        },
                        label = {
                            Text("جماعت کا نام لکھیں")
                        },
                        singleLine = true
                    )

                    if (message.isNotEmpty()) {
                        Text(
                            message,
                            color = Color.Red
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val name = newClassName.trim()
                        val department = selectedDepartment

                        when {
                            name.isEmpty() -> {
                                message = "جماعت کا نام لکھیں"
                            }

                            department == null -> {
                                message = "شعبہ منتخب نہیں ہے"
                            }

                            classes[department]
                                ?.contains(name) == true -> {
                                message = "یہ جماعت پہلے سے موجود ہے"
                            }

                            else -> {
                                scope.launch {
                                    saving = true
                                    message = ""

                                    try {
                                        supabase
                                            .from("academy_classes")
                                            .insert(
                                                AcademyClass(
                                                    department = department,
                                                    className = name
                                                )
                                            )

                                        classes[department] =
                                            (classes[department] ?: emptyList()) + name

                                        showAddDialog = false
                                        message = ""
                                    } catch (e: Exception) {
                                        message =
                                            "جماعت محفوظ نہیں ہوئی: ${e.message}"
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
                        color = DeptGreen
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        showAddDialog = false
                    }
                ) {
                    Text("منسوخ")
                }
            }
        )
    }
}

@Composable
private fun DepartmentCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                title,
                color = DeptGreen,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(7.dp))

            Text(
                subtitle,
                color = Color.DarkGray,
                fontSize = 15.sp
            )
        }
    }
}
