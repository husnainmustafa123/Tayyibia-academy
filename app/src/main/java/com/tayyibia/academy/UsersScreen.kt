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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val UsersGreen = Color(0xFF176B45)

@Serializable
data class AppUser(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val email: String = "",
    val role: String = "teacher",
    @SerialName("is_active") val isActive: Boolean = true
)

@Composable
fun UsersScreen(onBack: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var accessChecked by remember { mutableStateOf(false) }
    var hasAccess by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("teacher") }
    var roleMenu by remember { mutableStateOf(false) }

    val currentUserId = supabase.auth.currentUserOrNull()?.id

    fun loadUsers() {
        if (!hasAccess) return
        scope.launch {
            loading = true
            message = ""
            try {
                users = withContext(Dispatchers.IO) {
                    supabase.from("profiles").select().decodeList<AppUser>()
                }
            } catch (e: Exception) {
                message = "صارفین کا ریکارڈ حاصل نہیں ہو سکا: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(currentUserId) {
        accessChecked = false
        hasAccess = false
        if (currentUserId == null) {
            message = "دوبارہ لاگ اِن کریں"
            accessChecked = true
            return@LaunchedEffect
        }
        try {
            val profile = withContext(Dispatchers.IO) {
                supabase.from("profiles").select {
                    filter { eq("id", currentUserId) }
                }.decodeList<AppUser>().firstOrNull()
            }
            hasAccess = profile != null && profile.isActive && profile.role == "super_admin"
            if (!hasAccess) {
                message = if (profile == null || profile?.isActive == false) {
                    "آپ کا اکاؤنٹ فعال نہیں ہے"
                } else {
                    "صارفین کے انتظام کی اجازت صرف مرکزی منتظم کو ہے"
                }
            }
        } catch (e: Exception) {
            message = "اجازت چیک نہیں ہو سکی: ${e.message}"
            hasAccess = false
        } finally {
            accessChecked = true
        }
        if (hasAccess) loadUsers()
    }

    fun createUser() {
        if (!hasAccess) {
            message = "صرف مرکزی منتظم نیا صارف بنا سکتا ہے"
            return
        }
        if (fullName.isBlank() || email.isBlank() || password.length < 8) {
            message = "نام، ای میل اور کم از کم 8 حروف کا پاس ورڈ درج کریں"
            return
        }
        scope.launch {
            saving = true
            message = ""
            try {
                val token = supabase.auth.currentSessionOrNull()?.accessToken
                    ?: throw Exception("دوبارہ لاگ اِن کریں")
                val payload = buildJsonObject {
                    put("email", email.trim())
                    put("password", password)
                    put("full_name", fullName.trim())
                    put("role", selectedRole)
                }
                val result = withContext(Dispatchers.IO) {
                    val client = HttpClient(Android)
                    try {
                        val response = client.post(
                            "https://bsnsgmnsuyvgkzclscjm.supabase.co/functions/v1/hyper-endpoint"
                        ) {
                            header("Authorization", "Bearer $token")
                            contentType(ContentType.Application.Json)
                            setBody(payload.toString())
                        }
                        response.status.value to response.bodyAsText()
                    } finally {
                        client.close()
                    }
                }
                if (result.first in 200..299) {
                    message = "صارف کا اکاؤنٹ بن گیا"
                    fullName = ""
                    email = ""
                    password = ""
                    selectedRole = "teacher"
                    showAddDialog = false
                    loadUsers()
                } else {
                    message = "اکاؤنٹ نہیں بنا: ${result.second}"
                }
            } catch (e: Exception) {
                message = "اکاؤنٹ بنانے میں مسئلہ: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when {
            !accessChecked -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = UsersGreen)
            }
            !hasAccess -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(message.ifBlank { "آپ کو اس صفحے کی اجازت حاصل نہیں" },
                    color = MaterialTheme.colorScheme.error, fontSize = 18.sp)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onBack) { Text("واپس جائیں") }
            }
            else -> Column(Modifier.fillMaxSize().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("واپس", color = UsersGreen) }
                    Spacer(Modifier.weight(1f))
                    Text("صارفین اور اجازتیں", fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, color = UsersGreen)
                }
                Text("مرکزی منتظم: مکمل اختیارات", color = UsersGreen,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "صارفین کا ریکارڈ اور اکاؤنٹ بنانے کا نظام فعال ہے۔ تفصیلی اختیارات کی فہرست اس وقت بند ہے کیونکہ اس کے لیے درکار ڈیٹابیس ٹیبل موجود نہیں۔",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { message = ""; showAddDialog = true },
                    modifier = Modifier.fillMaxWidth(), enabled = !saving,
                    colors = ButtonDefaults.buttonColors(containerColor = UsersGreen)) {
                    Text("نیا صارف شامل کریں")
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(message, color = if (message.contains("بن گیا")) UsersGreen
                        else MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                when {
                    loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = UsersGreen)
                    }
                    users.isEmpty() -> Text("ابھی کوئی صارف موجود نہیں")
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(users, key = { it.id }) { user ->
                            Card(Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(user.fullName.ifBlank { "نام درج نہیں" },
                                        fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(user.email)
                                    Text(when (user.role) {
                                        "super_admin" -> "مرکزی منتظم"
                                        "admin" -> "منتظم"
                                        else -> "استاد"
                                    })
                                    Text(if (user.isActive) "فعال" else "غیر فعال",
                                        color = if (user.isActive) UsersGreen
                                        else MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog && hasAccess) {
            AlertDialog(
                onDismissRequest = { if (!saving) showAddDialog = false },
                title = { Text("نیا صارف شامل کریں") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(fullName, { fullName = it },
                            label = { Text("مکمل نام") }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true)
                        OutlinedTextField(email, { email = it },
                            label = { Text("ای میل") }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true)
                        OutlinedTextField(password, { password = it },
                            label = { Text("پاس ورڈ، کم از کم 8 حروف") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            visualTransformation = PasswordVisualTransformation())
                        ExposedDropdownMenuBox(expanded = roleMenu,
                            onExpandedChange = { roleMenu = !roleMenu }) {
                            OutlinedTextField(
                                value = if (selectedRole == "admin") "منتظم" else "استاد",
                                onValueChange = {}, readOnly = true,
                                label = { Text("صارف کا عہدہ") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenu)
                                },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = roleMenu,
                                onDismissRequest = { roleMenu = false }) {
                                DropdownMenuItem(text = { Text("منتظم") }, onClick = {
                                    selectedRole = "admin"; roleMenu = false
                                })
                                DropdownMenuItem(text = { Text("استاد") }, onClick = {
                                    selectedRole = "teacher"; roleMenu = false
                                })
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { createUser() }, enabled = !saving) {
                        Text(if (saving) "انتظار کریں..." else "اکاؤنٹ بنائیں")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }, enabled = !saving) {
                        Text("منسوخ")
                    }
                }
            )
        }
    }
}
