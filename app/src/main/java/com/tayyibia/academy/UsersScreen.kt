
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
import io.ktor.client.request.post
import io.ktor.client.request.header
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
    @SerialName("full_name")
    val fullName: String = "",
    val email: String = "",
    val role: String = "teacher",
    @SerialName("is_active")
    val isActive: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(
    onBack: () -> Unit = {}
) {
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
            try {
                users = withContext(Dispatchers.IO) {
                    supabase.from("profiles")
                        .select()
                        .decodeList<AppUser>()
                }
                message = ""
            } catch (e: Exception) {
                message = "صارفین کی فہرست حاصل نہیں ہو سکی: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    // موجودہ صارف کا عہدہ اور اجازت چیک کریں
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
                supabase.from("profiles")
                    .select {
                        filter {
                            eq("id", currentUserId)
                        }
                    }
                    .decodeList<AppUser>()
                    .firstOrNull()
            }

            hasAccess = profile != null &&
                profile.isActive &&
                (profile.role == "super_admin" || profile.role == "admin")

            if (hasAccess) {
                loadUsers()
            } else {
                message = "آپ کو اس صفحے کی اجازت حاصل نہیں"
            }
        } catch (e: Exception) {
            message = "اجازت چیک نہیں ہو سکی: ${e.message}"
            hasAccess = false
        } finally {
            accessChecked = true
        }
    }

    fun createUser() {
        if (!hasAccess) {
            message = "آپ کو صارف بنانے کی اجازت نہیں"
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
                        Pair(response.status.value, response.bodyAsText())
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

    fun changeUserStatus(user: AppUser) {
        if (!hasAccess) {
            message = "آپ کو یہ اجازت حاصل نہیں"
            return
        }

        if (user.role == "super_admin" || user.id == currentUserId) {
            message = "مرکزی منتظم یا اپنے اکاؤنٹ کی حیثیت یہاں سے تبدیل نہیں ہو سکتی"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                withContext(Dispatchers.IO) {
                    supabase.from("profiles").update({
                        set("is_active", !user.isActive)
                    }) {
                        filter {
                            eq("id", user.id)
                        }
                    }
                }

                message = if (user.isActive) {
                    "صارف غیر فعال کر دیا گیا"
                } else {
                    "صارف فعال کر دیا گیا"
                }

                loadUsers()
            } catch (e: Exception) {
                message = "حیثیت تبدیل نہیں ہو سکی: ${e.message}"
            } finally {
                saving = false
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        if (!accessChecked) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = UsersGreen)
            }
        } else if (!hasAccess) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    message.ifBlank { "آپ کو اس صفحے کی اجازت حاصل نہیں" },
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 18.sp
                )

                Spacer(Modifier.height(20.dp))

                Button(onClick = onBack) {
                    Text("واپس جائیں")
                }
            }
        } else {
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
                        Text("واپس", color = UsersGreen)
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        "صارفین اور اجازتیں",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = UsersGreen
                    )
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        message = ""
                        showAddDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UsersGreen
                    )
                ) {
                    Text("نیا صارف شامل کریں")
                }

                Spacer(Modifier.height(12.dp))

                if (message.isNotBlank()) {
                    Text(
                        message,
                        color = if (
                            message.contains("بن گیا") ||
                            message.contains("فعال کر دیا") ||
                            message.contains("غیر فعال کر دیا")
                        ) UsersGreen else MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (loading) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = UsersGreen)
                    }
                } else if (users.isEmpty()) {
                    Text("ابھی کوئی صارف موجود نہیں")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(users, key = { it.id }) { user ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        user.fullName.ifBlank { "نام درج نہیں" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )

                                    Text(user.email)

                                    Text(
                                        when (user.role) {
                                            "super_admin" -> "مرکزی منتظم"
                                            "admin" -> "منتظم"
                                            else -> "استاد"
                                        }
                                    )

                                    Text(
                                        if (user.isActive) "فعال" else "غیرفعال",
                                        color = if (user.isActive) UsersGreen
                                        else MaterialTheme.colorScheme.error
                                    )

                                    if (
                                        user.role != "super_admin" &&
                                        user.id != currentUserId
                                    ) {
                                        Spacer(Modifier.height(8.dp))

                                        OutlinedButton(
                                            onClick = {
                                                changeUserStatus(user)
                                            },
                                            enabled = !saving,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                if (user.isActive) {
                                                    "صارف کو غیر فعال کریں"
                                                } else {
                                                    "صارف کو دوبارہ فعال کریں"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog && hasAccess) {
            AlertDialog(
                onDismissRequest = {
                    if (!saving) showAddDialog = false
                },
                title = {
                    Text("نیا صارف شامل کریں")
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("مکمل نام") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("ای میل") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("پاس ورڈ، کم از کم 8 حروف") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )

                        ExposedDropdownMenuBox(
                            expanded = roleMenu,
                            onExpandedChange = {
                                roleMenu = !roleMenu
                            }
                        ) {
                            OutlinedTextField(
                                value = if (selectedRole == "admin") {
                                    "منتظم"
                                } else {
                                    "استاد"
                                },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("صارف کا عہدہ") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = roleMenu
                                    )
                                },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = roleMenu,
                                onDismissRequest = {
                                    roleMenu = false
                                }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("منتظم") },
                                    onClick = {
                                        selectedRole = "admin"
                                        roleMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("استاد") },
                                    onClick = {
                                        selectedRole = "teacher"
                                        roleMenu = false
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { createUser() },
                        enabled = !saving
                    ) {
                        Text(if (saving) "انتظار کریں..." else "اکاؤنٹ بنائیں")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showAddDialog = false },
                        enabled = !saving
                    ) {
                        Text("منسوخ")
                    }
                }
            )
        }
    }
}
