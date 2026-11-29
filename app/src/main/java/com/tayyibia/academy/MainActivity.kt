
package com.tayyibia.academy

import android.content.Intent
import io.github.jan.supabase.auth.auth
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import io.github.jan.supabase.auth.handleDeepLinks
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

private val Green = Color(0xFF00543F)
private val Gold = Color(0xFFD4AF37)
private val Cream = Color(0xFFFFF8E7)

class MainActivity : ComponentActivity() {
    private var recoveryMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recoveryMode = intent?.data?.scheme == "com.tayyibia.academy"
        supabase.handleDeepLinks(intent)

        setContent {
            MaterialTheme {
                AcademyApp(recoveryMode)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recoveryMode = intent.data?.scheme == "com.tayyibia.academy"
        supabase.handleDeepLinks(intent)
    }
}

@Composable
fun AcademyApp(isRecovery: Boolean) {
    var email by remember { mutableStateOf("bsft3001@gmail.com") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var loggedIn by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Cream
        ) {
            if (loggedIn) {
                Dashboard(
                    onLogout = {
                        scope.launch {
                            supabase.auth.signOut()
                            loggedIn = false
                            password = ""
                            message = ""
                        }
                    }
                )
            } else {
                LoginScreen(
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = { password = it },
                    confirmPassword = confirmPassword,
                    onConfirmPasswordChange = { confirmPassword = it },
                    message = message,
                    loading = loading,
                    isRecovery = isRecovery,
                    onLogin = {
                        if (email.isBlank() || password.isBlank()) {
                            message = "براہ کرم ای میل اور پاس ورڈ درج کریں"
                        } else {
                            scope.launch {
                                loading = true
                                message = ""
                                try {
                                    supabase.auth.signInWith(Email) {
                                        this.email = email.trim()
                                        this.password = password
                                    }
                                    loggedIn = true
                                    message = ""
                                } catch (e: Exception) {
                                    message = "لاگ اِن ناکام: ${e.message}"
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    },
                    onResetPassword = {
                        if (password.length < 8) {
                            message = "پاس ورڈ کم از کم 8 حروف کا ہونا چاہیے"
                        } else if (password != confirmPassword) {
                            message = "دونوں پاس ورڈ ایک جیسے نہیں"
                        } else {
                            scope.launch {
                                loading = true
                                message = ""
                                try {
                                    supabase.auth.updateUser {
                                        this.password = password
                                    }
                                    message = "الحمدللہ! پاس ورڈ تبدیل ہوگیا"
                                } catch (e: Exception) {
                                    message = "خرابی: ${e.message}"
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    }
                )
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
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    message: String,
    loading: Boolean,
    isRecovery: Boolean,
    onLogin: () -> Unit,
    onResetPassword: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Green)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "بسم الله الرحمن الرحيم",
                    color = Gold,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(18.dp))
                Image(
                    painter = painterResource(R.drawable.madrasa),
                    contentDescription = "مدرسے کی تصویر",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "دارالعلوم طیبیہ طاہریہ اکیڈمی",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text("مرکزی انتظامی نظام", color = Gold, fontSize = 17.sp)
            }
        }

        Spacer(Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (isRecovery) "نیا پاس ورڈ مقرر کریں"
                    else "مرکزی منتظم کا لاگ اِن",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Green
                )

                Spacer(Modifier.height(24.dp))

                if (!isRecovery) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = onEmailChange,
                        label = { Text("ای میل درج کریں") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        )
                    )
                    Spacer(Modifier.height(16.dp))
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = {
                        Text(if (isRecovery) "نیا پاس ورڈ" else "پاس ورڈ درج کریں")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    )
                )

                if (isRecovery) {
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        label = { Text("پاس ورڈ دوبارہ درج کریں") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (isRecovery) onResetPassword() else onLogin()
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
                            modifier = Modifier.size(25.dp)
                        )
                    } else {
                        Text(
                            if (isRecovery) "پاس ورڈ تبدیل کریں"
                            else "لاگ اِن کریں",
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (message.isNotEmpty()) {
                    Text(
                        message,
                        color = if (
                            message.contains("کامیاب") ||
                            message.contains("تبدیل ہوگیا")
                        ) Green else Color.Red,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "اللہ تعالیٰ ہمارے ادارے کو ترقی عطا فرمائے",
            color = Green,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Dashboard(onLogout: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "دارالعلوم طیبیہ طاہریہ اکیڈمی",
            color = Green,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "مرکزی منتظم کا ڈیش بورڈ",
            color = Gold,
            fontSize = 20.sp
        )
        Spacer(Modifier.height(25.dp))

        DashboardItem("طلبہ کا ریکارڈ")
        DashboardItem("اساتذہ کا ریکارڈ")
        DashboardItem("اساتذہ کی حاضری")
        DashboardItem("قرآن، سبقی اور منزل")
        DashboardItem("رپورٹس اور نتائج")
        DashboardItem("صارفین اور اجازتیں")

        Spacer(Modifier.height(25.dp))

        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green
            )
        ) {
            Text("لاگ آؤٹ", fontSize = 19.sp)
        }
    }
}

@Composable
fun DashboardItem(title: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Text(
            title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            color = Green,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
