
package com.tayyibia.academy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

private val Green = Color(0xFF00543F)
private val Gold = Color(0xFFD4AF37)
private val Cream = Color(0xFFFFF8E7)

class MainActivity : ComponentActivity() {

    private var recoveryMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        recoveryMode =
            intent?.data?.scheme == "com.tayyibia.academy"

        supabase.handleDeeplinks(intent)

        setContent {
            AcademyApp(recoveryMode)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        recoveryMode =
            intent.data?.scheme == "com.tayyibia.academy"

        supabase.handleDeeplinks(intent)
    }
}

@Composable
fun AcademyApp(isRecovery: Boolean) {

    var email by remember {
        mutableStateOf("bsft3001@gmail.com")
    }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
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
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Green
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "بسم الله الرحمن الرحيم",
                            color = Gold,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(20.dp))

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

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "مرکزی انتظامی نظام",
                            color = Gold,
                            fontSize = 17.sp
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = if (isRecovery)
                                "نیا پاس ورڈ مقرر کریں"
                            else
                                "مرکزی منتظم کا لاگ اِن",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Green
                        )

                        Spacer(Modifier.height(24.dp))

                        if (!isRecovery) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it
                                    message = ""
                                },
                                label = {
                                    Text("ای میل درج کریں")
                                },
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
                            onValueChange = {
                                password = it
                                message = ""
                            },
                            label = {
                                Text(
                                    if (isRecovery)
                                        "نیا پاس ورڈ درج کریں"
                                    else
                                        "پاس ورڈ درج کریں"
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation =
                                PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password
                            )
                        )

                        if (isRecovery) {
                            Spacer(Modifier.height(16.dp))

                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    message = ""
                                },
                                label = {
                                    Text("پاس ورڈ دوبارہ درج کریں")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation =
                                    PasswordVisualTransformation()
                            )
                        }

                        Spacer(Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (password.isBlank()) {
                                    message = "پاس ورڈ درج کریں"
                                } else if (
                                    isRecovery && password.length < 8
                                ) {
                                    message =
                                        "پاس ورڈ کم از کم 8 حروف کا ہو"
                                } else if (
                                    isRecovery &&
                                    password != confirmPassword
                                ) {
                                    message =
                                        "دونوں پاس ورڈ ایک جیسے نہیں"
                                } else if (
                                    !isRecovery && email.isBlank()
                                ) {
                                    message = "ای میل درج کریں"
                                } else {
                                    scope.launch {
                                        loading = true
                                        message = ""

                                        try {
                                            if (isRecovery) {
                                                supabase.auth.updateUser {
                                                    this.password =
                                                        password
                                                }

                                                message =
                                                    "الحمدللہ! پاس ورڈ تبدیل ہوگیا"
                                            } else {
                                                supabase.auth.signInWith(
                                                    Email
                                                ) {
                                                    this.email =
                                                        email.trim()
                                                    this.password =
                                                        password
                                                }

                                                message =
                                                    "الحمدللہ! لاگ اِن کامیاب ہوا"
                                            }
                                        } catch (e: Exception) {
                                            message =
                                                "خرابی: ${e.message}"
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
                                    modifier = Modifier.size(25.dp)
                                )
                            } else {
                                Text(
                                    if (isRecovery)
                                        "پاس ورڈ تبدیل کریں"
                                    else
                                        "لاگ اِن کریں",
                                    fontSize = 20.sp,
                                    color = Color.White
                                )
                            }
                        }

                        if (!isRecovery) {
                            Spacer(Modifier.height(12.dp))

                            TextButton(
                                enabled = !loading,
                                onClick = {
                                    if (email.isBlank()) {
                                        message =
                                            "پہلے اپنی ای میل درج کریں"
                                    } else {
                                        scope.launch {
                                            loading = true
                                            message = ""

                                            try {
                                                supabase.auth
                                                    .resetPasswordForEmail(
                                                        email = email.trim(),
                                                        redirectUrl =
                                                            "com.tayyibia.academy://login-callback"
                                                    )

                                                message =
                                                    "پاس ورڈ ری سیٹ ای میل بھیج دی گئی ہے"
                                            } catch (e: Exception) {
                                                message =
                                                    "خرابی: ${e.message}"
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    "پاس ورڈ بھول گئے؟",
                                    color = Green,
                                    fontSize = 16.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        if (message.isNotEmpty()) {
                            Text(
                                text = message,
                                color = if (
                                    message.contains("کامیاب") ||
                                    message.contains("تبدیل ہوگیا") ||
                                    message.contains("بھیج دی گئی")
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
    }
}
