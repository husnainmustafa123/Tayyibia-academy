
package com.tayyibia.academy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SchoolSection(
    val id: String,
    @SerialName("section_name")
    val sectionName: String
)

@Serializable
data class SchoolClass(
    val id: String,
    @SerialName("section_id")
    val sectionId: String,
    @SerialName("class_name")
    val className: String
)

@Serializable
data class SchoolClassInsert(
    @SerialName("section_id")
    val sectionId: String,
    @SerialName("class_name")
    val className: String
)

@Composable
fun SchoolScreen(
    supabase: SupabaseClient,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var sections by remember { mutableStateOf<List<SchoolSection>>(emptyList()) }
    var classes by remember { mutableStateOf<List<SchoolClass>>(emptyList()) }
    var selectedSection by remember { mutableStateOf<SchoolSection?>(null) }
    var newClassName by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    suspend fun loadSchoolData() {
        loading = true
        try {
            sections = supabase
                .from("school_sections")
                .select()
                .decodeList<SchoolSection>()

            classes = supabase
                .from("school_classes")
                .select()
                .decodeList<SchoolClass>()
        } catch (e: Exception) {
            message = "ڈیٹا لوڈ نہیں ہو سکا: ${e.message ?: "نامعلوم خرابی"}"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadSchoolData()
    }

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
                Text("واپس")
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "اسکول",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "اسکول کے شعبہ جات",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        if (sections.isEmpty() && !loading) {
            Text(
                text = "کوئی شعبہ موجود نہیں۔ پہلے ڈیٹا بیس میں اسکول کے شعبے شامل کریں۔",
                color = MaterialTheme.colorScheme.error
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sections, key = { it.id }) { section ->

                val sectionClasses = classes.filter {
                    it.sectionId == section.id
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedSection = section
                        },
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 3.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = section.sectionName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "کل کلاسیں: ${sectionClasses.size}"
                        )

                        if (sectionClasses.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))

                            sectionClasses.forEach { schoolClass ->
                                Text(
                                    text = "• ${schoolClass.className}",
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "ابھی کوئی کلاس شامل نہیں کی گئی",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                selectedSection = section
                                newClassName = ""
                                showAddDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("اس شعبے میں کلاس شامل کریں")
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    loadSchoolData()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("دوبارہ لوڈ کریں")
        }
    }

    if (showAddDialog && selectedSection != null) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
            },
            title = {
                Text("نئی کلاس شامل کریں")
            },
            text = {
                Column {
                    Text("شعبہ: ${selectedSection!!.sectionName}")

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = newClassName,
                        onValueChange = {
                            newClassName = it
                        },
                        label = {
                            Text("کلاس کا نام")
                        },
                        placeholder = {
                            Text("مثلاً چوتھی")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = newClassName.isNotBlank(),
                    onClick = {
                        val section = selectedSection!!
                        val className = newClassName.trim()

                        scope.launch {
                            loading = true
                            try {
                                val alreadyExists = classes.any {
                                    it.sectionId == section.id &&
                                    it.className.equals(
                                        className,
                                        ignoreCase = true
                                    )
                                }

                                if (alreadyExists) {
                                    message = "یہ کلاس اس شعبے میں پہلے سے موجود ہے"
                                } else {
                                    supabase
                                        .from("school_classes")
                                        .insert(
                                            SchoolClassInsert(
                                                sectionId = section.id,
                                                className = className
                                            )
                                        )

                                    showAddDialog = false
                                    newClassName = ""
                                    message = "کلاس کامیابی سے شامل ہوگئی"
                                    loadSchoolData()
                                }
                            } catch (e: Exception) {
                                message = "کلاس شامل نہیں ہو سکی: ${e.message}"
                            } finally {
                                loading = false
                            }
                        }
                    }
                ) {
                    Text("محفوظ کریں")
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

    if (message.isNotBlank()) {
        AlertDialog(
            onDismissRequest = {
                message = ""
            },
            title = {
                Text("اطلاع")
            },
            text = {
                Text(message)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        message = ""
                    }
                ) {
                    Text("ٹھیک ہے")
                }
            }
        )
    }
}
