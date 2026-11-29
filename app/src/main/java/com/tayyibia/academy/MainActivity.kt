
package com.tayyibia.academy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

private val Green = Color(0xFF00543F)
private val Gold = Color(0xFFD4AF37)
private val Cream = Color(0xFFFFF8E7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TayyibiaApp()
            }
        }
    }
}

@Composable
fun TayyibiaApp() {
    var loggedIn by remember { mutableStateOf(false) }

    if (loggedIn) {
        DashboardScreen(
            onLogout = { loggedIn = false }
        )
    } else {
        LoginScreen(
            onLoginSuccess = { loggedIn = true }
        )
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var email by remember { mutableStateOf("bsft3001@gmail.com") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Cream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "بسم الله الرحمن الرحيم",
                    color = Green,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(22.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Green
                    ),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "دارالعلوم طیبیہ طاہریہ اکیڈمی",
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "مرکزی انتظامی نظام",
                            color = Gold,
                            fontSize = 18.sp
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "مرکزی منتظم کا لاگ اِن",
                            color = Green,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(24.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("ای میل درج کریں") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email
                            )
                        )

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("پاس ورڈ درج کریں") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation =
                                PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password
                            )
                        )

                        Spacer(Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (email.isBlank() || password.isBlank()) {
                                    message = "ای میل اور پاس ورڈ درج کریں"
                                } else {
                                    scope.launch {
                                        loading = true
                                        message = ""
                                        try {
                                            supabase.auth.signInWith(Email) {
                                                this.email = email.trim()
                                                this.password = password
                                            }
                                            onLoginSuccess()
                                        } catch (e: Exception) {
                                            message = "لاگ اِن ناکام: ${e.message}"
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(55.dp),
                            enabled = !loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Green
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text("لاگ اِن کریں", fontSize = 20.sp)
                            }
                        }

                        if (message.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                message,
                                color = Color.Red,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                Text(
                    "اللہ تعالیٰ ہمارے ادارے کو ترقی عطا فرمائے",
                    color = Green,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(onLogout: () -> Unit) {
    var selectedPage by remember { mutableStateOf("ڈیش بورڈ") }
    var selectedDepartment by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("") }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Cream
        ) {
            when (selectedPage) {
                "شعبہ جات" -> DepartmentsScreen(
                    onBack = { selectedPage = "ڈیش بورڈ" },
                    onClassSelected = { department, className ->
                        selectedDepartment = department
                        selectedClass = className
                        selectedPage = "طلبہ"
                    }
                )

                "طلبہ" -> StudentsScreen(
                    onBack = { selectedPage = "شعبہ جات" }
                )

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Green
                            ),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "دارالعلوم طیبیہ طاہریہ اکیڈمی",
                                    color = Color.White,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "مرکزی انتظامی ڈیش بورڈ",
                                    color = Gold,
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Text(
                            "ڈیش بورڈ",
                            color = Green,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(20.dp))

                        DashboardCard(
                            "طلبہ کی تعداد",
                            "طلبہ کا ریکارڈ"
                        ) {
                            selectedPage = "شعبہ جات"
                        }

                        DashboardCard(
                            "اساتذہ کی تعداد",
                            "اساتذہ کا ریکارڈ"
                        ) {
                            selectedPage = "اساتذہ کا ریکارڈ"
                        }

                        DashboardCard(
                            "آج کی حاضری",
                            "حاضری کا نظام"
                        ) {
                            selectedPage = "طلبہ کی حاضری"
                        }

                        DashboardCard(
                            "قرآن کریم",
                            "سبق، سبقی اور منزل"
                        ) {
                            selectedPage = "سبق، سبقی اور منزل"
                        }

                        Spacer(Modifier.height(20.dp))

                        Text(
                            "انتظامی شعبے",
                            color = Green,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )

                        val pages = listOf(
                            "ڈیش بورڈ",
                            "طلبہ کا ریکارڈ",
                            "اساتذہ کا ریکارڈ",
                            "طلبہ کی حاضری",
                            "اساتذہ کی حاضری",
                            "سبق، سبقی اور منزل",
                            "امتحانات اور نتائج",
                            "رپورٹس",
                            "صارفین اور اجازتیں"
                        )

                        pages.forEach { page ->
                            DashboardCard(page, "کھولیں") {
                                selectedPage = if (page == "طلبہ کا ریکارڈ") {
                                    "شعبہ جات"
                                } else {
                                    page
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("لاگ آؤٹ کریں", color = Green)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardCard(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                title,
                color = Green,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                description,
                color = Color.DarkGray,
                fontSize = 15.sp
            )
        }
    }
}
