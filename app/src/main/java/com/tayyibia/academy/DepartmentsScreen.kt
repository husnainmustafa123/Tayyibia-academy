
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
    onClassSelected: (String, String) -> Unit = { _, _ -> },
    onGlobalSearch: (String) -> Unit = {}
) {
    val departments = listOf(
        "شعبہ حفظ",
        "شعبہ ناظرہ",
        "شعبہ درس نظامی"
    )

    val classes = remember {
        mutableStateMapOf(
            "شعبہ حفظ" to (1..6).map { "جماعت حفظ $it" },
            "شعبہ ناظرہ" to (1..4).map { "جماعت ناظرہ $it" },
            "شعبہ درس نظامی" to listOf(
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

    var selectedDepartment by remember {
        mutableStateOf<String?>(null)
    }

    var showAddDialog by remember {
        mutableStateOf(false)
    }

    var newClassName by remember {
        mutableStateOf("")
    }

    var searchText by remember {
        mutableStateOf("")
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
                        Text(
                            "واپس",
                            color = DeptGreen,
                            fontSize = 17.sp
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        "طلبہ کا ریکارڈ",
                        color = DeptGreen,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(25.dp))

                if (selectedDepartment == null) {

                    Text(
                        "طالب علم تلاش کریں",
                        color = DeptGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = {
                            searchText = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("نام یا رول نمبر لکھیں")
                        },
                        placeholder = {
                            Text("مثلاً حسین مصطفیٰ یا 112")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (searchText.isNotBlank()) {
                                onGlobalSearch(searchText.trim())
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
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
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(20.dp))

                    departments.forEach { department ->
                        DepartmentCard(
                            title = department,
                            subtitle = "${classes[department]?.size ?: 0} جماعتیں",
                            onClick = {
                                selectedDepartment = department
                            }
                        )

                        Spacer(Modifier.height(16.dp))
                    }

                } else {

                    Text(
                        selectedDepartment!!,
                        color = DeptGreen,
                        fontSize = 27.sp,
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
                            "+ نئی جماعت شامل کریں",
                            fontSize = 19.sp
                        )
                    }

                    Spacer(Modifier.height(25.dp))

                    Text(
                        "جماعت منتخب کریں",
                        color = DeptGreen,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(15.dp))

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

                        Spacer(Modifier.height(15.dp))
                    }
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
                showAddDialog = false
            },
            title = {
                Text("نئی جماعت بنائیں")
            },
            text = {
                OutlinedTextField(
                    value = newClassName,
                    onValueChange = {
                        newClassName = it
                    },
                    label = {
                        Text("جماعت کا نام لکھیں")
                    },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = newClassName.trim()

                        if (name.isNotEmpty()) {
                            val oldList =
                                classes[selectedDepartment] ?: emptyList()

                            if (!oldList.contains(name)) {
                                classes[selectedDepartment!!] =
                                    oldList + name
                            }

                            showAddDialog = false
                        }
                    }
                ) {
                    Text("محفوظ کریں", color = DeptGreen)
                }
            },
            dismissButton = {
                TextButton(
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
            .height(105.dp)
            .clickable {
                onClick()
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                title,
                color = DeptGreen,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                subtitle,
                color = Color.DarkGray,
                fontSize = 15.sp
            )
        }
    }
}
