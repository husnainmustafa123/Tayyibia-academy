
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
import io.github.jan.supabase.postgrest.postgrest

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

@Serializable
data class PermissionItem(
    @SerialName("permission_key")
    val permissionKey: String,
    @SerialName("permission_name")
    val permissionName: String,
    val description: String? = null
)

@Serializable
data class UserPermissionRow(
    @SerialName("user_id")
    val userId: String,
    @SerialName("permission_key")
    val permissionKey: String,
    @SerialName("is_allowed")
    val isAllowed: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    var users by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var permissionCatalog by remember {
        mutableStateOf<List<PermissionItem>>(emptyList())
    }
    var permissionsByUser by remember {
        mutableStateOf<Map<String, List<UserPermissionRow>>>(emptyMap())
    }

    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    var accessChecked by remember { mutableStateOf(false) }
    var hasAccess by remember { mutableStateOf(false) }
    var isSuperAdmin by remember { mutableStateOf(false) }

    var showAddDialog by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var selectedRole by remember { mutableStateOf("teacher") }
    var roleMenu by remember { mutableStateOf(false) }

    val currentUserId = supabase.auth.currentUserOrNull()?.id

    // صارفین اور اجازتوں کی فہرست
    fun loadUsers() {
        if (!hasAccess) return

        scope.launch {
            loading = true

            try {
                val result = withContext(Dispatchers.IO) {
                    val userList = supabase.from("profiles")
                        .select()
                        .decodeList<AppUser>()

                    val catalog = supabase.from("permission_catalog")
                        .select()
                        .decodeList<PermissionItem>()

                    val permissionRows = supabase.from("user_permissions")
                        .select()
                        .decodeList<UserPermissionRow>()

                    Triple(userList, catalog, permissionRows)
                }

                users = result.first
                permissionCatalog = result.second
                permissionsByUser = result.third.groupBy {
                    it.userId
                }

                message = ""

            } catch (e: Exception) {
                message = "ریکارڈ حاصل نہیں ہو سکا: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    // موجودہ صارف کی اجازت چیک کریں
    LaunchedEffect(currentUserId) {
        accessChecked = false
        hasAccess = false
        isSuperAdmin = false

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

            if (profile == null || !profile.isActive) {
                message = "آپ کا اکاؤنٹ فعال نہیں ہے"
                return@LaunchedEffect
            }

            isSuperAdmin = profile.role == "super_admin"

            if (isSuperAdmin) {
                hasAccess = true
            } else if (profile.role == "admin") {

                val ownPermissions = withContext(Dispatchers.IO) {
                    supabase.from("user_permissions")
                        .select {
                            filter {
                                eq("user_id", currentUserId)
                                eq("permission_key", "manage_users")
                                eq("is_allowed", true)
                            }
                        }
                        .decodeList<UserPermissionRow>()
                }

                hasAccess = ownPermissions.isNotEmpty()

            } else {
                hasAccess = false
            }

            if (hasAccess) {
                loadUsers()
            } else {
                message = "آپ کو صارفین اور اجازتوں کی اسکرین کی اجازت نہیں"
            }

        } catch (e: Exception) {
            message = "اجازت چیک نہیں ہو سکی: ${e.message}"
            hasAccess = false
        } finally {
            accessChecked = true
        }
    }

    // نیا صارف بنانا
    fun createUser() {
        if (!hasAccess) {
            message = "آپ کو اجازت حاصل نہیں"
            return
        }

        if (!isSuperAdmin && selectedRole != "teacher") {
            message = "صرف مرکزی منتظم نیا منتظم بنا سکتا ہے"
            return
        }

        if (
            fullName.isBlank() ||
            email.isBlank() ||
            password.length < 8
        ) {
            message = "نام، ای میل اور کم از کم 8 حروف کا پاس ورڈ درج کریں"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                val token = supabase.auth.currentSessionOrNull()
                    ?.accessToken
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

                        Pair(
                            response.status.value,
                            response.bodyAsText()
                        )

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

    // مرکزی منتظم کی طرف سے اجازت تبدیل کرنا
    fun changePermission(
        user: AppUser,
        permission: PermissionItem,
        allowed: Boolean
    ) {
        if (!isSuperAdmin) {
            message = "صرف مرکزی منتظم اجازت تبدیل کر سکتا ہے"
            return
        }

        if (user.role != "admin" || !user.isActive) {
            message = "صرف فعال منتظم کی اجازت تبدیل ہو سکتی ہے"
            return
        }

        scope.launch {
            saving = true
            message = ""

            try {
                withContext(Dispatchers.IO) {
                    supabase.postgrest.rpc(
                        "set_user_permission",
                        parameters = buildJsonObject {
                            put("p_user_id", user.id)
                            put("p_permission_key", permission.permissionKey)
                            put("p_is_allowed", allowed)
                        }
                    )
                }

                message = if (allowed) {
                    "${permission.permissionName}: اجازت دے دی گئی"
                } else {
                    "${permission.permissionName}: اجازت بند کر دی گئی"
                }

                loadUsers()

            } catch (e: Exception) {
                message = "اجازت تبدیل نہیں ہو سکی: ${e.message}"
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
                    message.ifBlank {
                        "آپ کو اس صفحے کی اجازت حاصل نہیں"
                    },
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

                // ہیڈر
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

                Spacer(Modifier.height(8.dp))

                Text(
                    if (isSuperAdmin) {
                        "مرکزی منتظم: مکمل اختیارات"
                    } else {
                        "منتظم: منظور شدہ اختیارات"
                    },
                    color = UsersGreen,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                // نیا صارف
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
                            message.contains("اجازت دے دی") ||
                            message.contains("اجازت بند")
                        ) UsersGreen
                        else MaterialTheme.colorScheme.error,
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        user.fullName.ifBlank {
                                            "نام درج نہیں"
                                        },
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
                                        if (user.isActive) "فعال" else "غیر فعال",
                                        color = if (user.isActive) UsersGreen
                                        else MaterialTheme.colorScheme.error
                                    )

                                    // صرف مرکزی منتظم کو اجازتوں کے بٹن
                                    if (
                                        isSuperAdmin &&
                                        user.role == "admin" &&
                                        user.isActive
                                    ) {

                                        HorizontalDivider(
                                            modifier = Modifier.padding(
                                                vertical = 12.dp
                                            )
                                        )

                                        Text(
                                            "منتظم کی اجازتیں",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = UsersGreen
                                        )

                                        Spacer(Modifier.height(8.dp))

                                        permissionCatalog.forEach { permission ->

                                            val isAllowed =
                                                permissionsByUser[user.id]
                                                    ?.firstOrNull {
                                                        it.permissionKey ==
                                                            permission.permissionKey
                                                    }
                                                    ?.isAllowed ?: false

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 5.dp),
                                                verticalAlignment =
                                                    Alignment.CenterVertically
                                            ) {

                                                Column(
                                                    modifier = Modifier.weight(1f)
                                                ) {

                                                    Text(
                                                        permission.permissionName,
                                                        fontWeight = FontWeight.Medium
                                                    )

                                                    permission.description?.let {
                                                        Text(
                                                            it,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }

                                                Switch(
                                                    checked = isAllowed,
                                                    onCheckedChange = {
                                                        changePermission(
                                                            user,
                                                            permission,
                                                            it
                                                        )
                                                    },
                                                    enabled = !saving
                                                )
                                            }
                                        }
                                    }

                                    if (user.role == "teacher") {
                                        Text(
                                            "استاد کے اختیارات صرف اپنی حاضری اور مقررہ جماعت کی حاضری تک محدود ہوں گے۔",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // نیا صارف ڈائیلاگ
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
                            label = {
                                Text("پاس ورڈ، کم از کم 8 حروف")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation =
                                PasswordVisualTransformation()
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

                                if (isSuperAdmin) {
                                    DropdownMenuItem(
                                        text = { Text("منتظم") },
                                        onClick = {
                                            selectedRole = "admin"
                                            roleMenu = false
                                        }
                                    )
                                }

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
                        Text(
                            if (saving) "انتظار کریں..."
                            else "اکاؤنٹ بنائیں"
                        )
                    }
                },

                dismissButton = {
                    TextButton(
                        onClick = {
                            showAddDialog = false
                        },
                        enabled = !saving
                    ) {
                        Text("منسوخ")
                    }
                }
            )
        }
    }
}
