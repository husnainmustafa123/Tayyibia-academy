
package com.tayyibia.academy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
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
    var currentScreen by remember { mutableStateOf("login") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    var selectedDepartment by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Cream
        ) {
            when (currentScreen) {
                "login" -> {
                    LoginScreen(
                        email = email,
                        onEmailChange = { email = it },
                        password = password,
                        onPasswordChange = { password = it },
                        message = message,
                        loading = loading,
                        onLogin = {
                            if (email.isBlank() || password.isBlank()) {
                                message = "ای میل اور پاس ورڈ درج کریں"
                            } else {
                                scope.launch {
                                    loading = true
                                    message = ""
                                    try {
                                        supabase.auth.signInWith(Email) {
                                            this.email = email
                                            this.password = password
                                        }
                                        currentScreen = "dashboard"
                                    } catch (e: Exception) {
                                        message = e.message ?: "لاگ اِن نہیں ہو سکا"
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }
                    )
                }

                "dashboard" -> {
                    DashboardScreen(
                        onStudents = {
                            currentScreen = "departments"
                        },
                        onBack = {
                            currentScreen = "login"
                        }
                    )
                }

                "departments" -> {
                    DepartmentsScreen(
                        onBack = {
                            currentScreen = "dashboard"
                        },
                        onClassSelected = { department, className ->
                            selectedDepartment = department
                            selectedClass = className
                            currentScreen = "students"
                        }
                    )
                }

                "students" -> {
                    StudentsScreen(
                        department = selectedDepartment,
                        className = selectedClass,
                        onBack = {
                            currentScreen = "departments"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    message: String,
    loading: Boolean,
    onLogin: () -> Unit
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
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(25.dp))

        Text(
            "دارالعلوم طیبیہ طاہریہ اکیڈمی",
            color = Green,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "مرکزی انتظامی نظام",
            color = Gold,
            fontSize = 19.sp
        )

        Spacer(Modifier.height(35.dp))

        Text(
            "مرکزی منتظم کا لاگ اِن",
            color = Green,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("ای میل ایڈریس") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            )
        )

        Spacer(Modifier.height(15.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("پاس ورڈ") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            )
        )

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = onLogin,
            enabled = !loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green
            )
        ) {
            Text(
                if (loading) "انتظار کریں..." else "لاگ اِن کریں",
                fontSize = 19.sp
            )
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(15.dp))
            Text(
                message,
                color = Color.Red,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DashboardScreen(
    onStudents: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextButton(onClick = onBack) {
            Text("واپس", color = Green)
        }

        Spacer(Modifier.height(15.dp))

        Text(
            "دارالعلوم طیبیہ طاہریہ اکیڈمی",
            color = Green,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(30.dp))

        Text(
            "مرکزی انتظامی ڈیش بورڈ",
            color = Green,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(25.dp))

        DashboardButton("طلبہ کا ریکارڈ", onStudents)
        DashboardButton("اساتذہ کا ریکارڈ") {}
        DashboardButton("آج کی حاضری") {}
        DashboardButton("قرآن کریم") {}
        DashboardButton("امتحانات اور نتائج") {}
        DashboardButton("رپورٹس") {}
        DashboardButton("صارفین اور اجازتیں") {}
    }
}

@Composable
fun DashboardButton(
    title: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .height(65.dp),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Green
        )
    ) {
        Text(
            title,
            fontSize = 20.sp,
            color = Color.White
        )
    }
}
