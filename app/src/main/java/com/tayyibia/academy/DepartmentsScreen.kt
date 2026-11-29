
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection

private val DeptGreen = Color(0xFF00543F)
private val DeptCream = Color(0xFFFFF8E7)

@Composable
fun DepartmentsScreen(
    onBack: () -> Unit = {},
    onClassSelected: (String, String) -> Unit = { _, _ -> }
) {
    val departments = listOf("شعبہ حفظ", "شعبہ ناظرہ", "شعبہ درسِ نظامی")

    val classes = remember {
        mutableStateMapOf(
            "شعبہ حفظ" to (1..6).map { "حفظ جماعت $it" }.toMutableList(),
            "شعبہ ناظرہ" to (1..4).map { "ناظرہ جماعت $it" }.toMutableList(),
            "شعبہ درسِ نظامی" to mutableListOf(
                "عامہ اول",
                "عامہ دوم",
                "خاصہ اول",
                "خاصہ دوم",
                "عالیہ اول",
                "عالیہ دوم",
                "عالمیہ اول",
                "عالمیہ دوم"
            )
        )
    }

    var selectedDepartment by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newClassName by remember { mutableStateOf("") }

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
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (selectedDepartment != null) {
                                selectedDepartment = null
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

                Spacer(Modifier.height(28.dp))

                if (selectedDepartment == null) {
                    Text(
                        "شعبہ منتخب کریں",
                        color = DeptGreen,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(20.dp))

                    departments.forEach { department ->
                        DepartmentCard(department) {
                            selectedDepartment = department
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                } else {
                    Text(
                        selectedDepartment!!,
                        color = DeptGreen,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = {
                            newClassName = ""
                            showAddDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeptGreen
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            "+ نئی جماعت بنائیں",
                            fontSize = 19.sp
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        "جماعت منتخب کریں",
                        color = DeptGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    classes[selectedDepartment]?.forEach { className ->
                        DepartmentCard(className) {
                            onClassSelected(
                                selectedDepartment!!,
                                className
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("نئی جماعت بنائیں") },
            text = {
                OutlinedTextField(
                    value = newClassName,
                    onValueChange = { newClassName = it },
                    label = { Text("جماعت کا نام") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = newClassName.trim()
                        if (name.isNotEmpty()) {
                            classes[selectedDepartment]?.add(name)
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("محفوظ کریں", color = DeptGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("منسوخ")
                }
            }
        )
    }
}

@Composable
private fun DepartmentCard(
    title: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                title,
                color = DeptGreen,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
