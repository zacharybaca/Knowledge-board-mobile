package com.myknowledgeboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.myknowledgeboard.data.Article
import com.myknowledgeboard.data.ArticleTemplates
import com.myknowledgeboard.data.Company
import com.myknowledgeboard.data.DepartmentCatalog
import com.myknowledgeboard.data.User

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArticleEditorScreen(
    existingArticle: Article?,
    user: User,
    company: Company?,
    onBack: () -> Unit,
    onFindDuplicates: (title: String, excludeId: String?) -> List<Article>,
    onEnhanceDraft: (content: String, mode: String) -> String,
    onGenerateSummaryAndTags: (title: String, content: String) -> Pair<String, List<String>>,
    onSave: (
        existingId: String?,
        title: String,
        summary: String,
        content: String,
        departments: List<String>,
        tags: List<String>
    ) -> Unit
) {
    var title by remember(existingArticle?.id) { mutableStateOf(existingArticle?.title.orEmpty()) }
    var summary by remember(existingArticle?.id) { mutableStateOf(existingArticle?.summary.orEmpty()) }
    var content by remember(existingArticle?.id) { mutableStateOf(existingArticle?.content.orEmpty()) }
    var tagsText by remember(existingArticle?.id) {
        mutableStateOf(existingArticle?.tags?.joinToString(", ").orEmpty())
    }
    var selectedDepartments by remember(existingArticle?.id) {
        mutableStateOf(
            existingArticle?.departments?.toSet()
                ?: user.departments.take(1).toSet().ifEmpty { setOf("Customer Service") }
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var duplicateMatches by remember { mutableStateOf<List<Article>>(emptyList()) }

    val availableDepartments = company?.departments ?: DepartmentCatalog.ALL

    fun commitSave() {
        val parsedTags = tagsText.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotBlank() }
            .distinct()
        onSave(
            existingArticle?.id,
            title.trim(),
            summary.trim(),
            content.trim(),
            selectedDepartments.toList(),
            parsedTags
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (existingArticle == null) "Write Article" else "Edit Article")
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (title.isBlank() || content.isBlank()) {
                                validationError = "Please enter both a title and article content."
                                return@Button
                            }
                            if (selectedDepartments.isEmpty()) {
                                validationError = "Select at least one department."
                                return@Button
                            }
                            validationError = null
                            val matches = onFindDuplicates(title, existingArticle?.id)
                            if (matches.isNotEmpty()) {
                                duplicateMatches = matches
                            } else {
                                commitSave()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("editor_save_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                existingArticle != null -> "Save"
                                user.isManagerOrAdmin -> "Publish"
                                else -> "Submit"
                            }
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            validationError?.let { err ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Quick-Start Templates", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArticleTemplates.ALL.forEach { template ->
                            AssistChip(
                                onClick = {
                                    content = if (content.isBlank()) template.content
                                    else "$content\n\n${template.content}"
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("${template.name} Template") },
                                modifier = Modifier.testTag("template_chip_${template.key}")
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Article Title") },
                    placeholder = { Text("e.g., Customer Refund & Proration Policy") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Target Departments", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableDepartments.forEach { dept ->
                            FilterChip(
                                selected = dept in selectedDepartments,
                                onClick = {
                                    selectedDepartments = if (dept in selectedDepartments) {
                                        selectedDepartments - dept
                                    } else selectedDepartments + dept
                                },
                                label = { Text(dept) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Article Content", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Supports ## Headings, - Bullets, [Variables]",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        placeholder = { Text("Write clear procedures, policies, or FAQs...") },
                        minLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_content_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "professional" to "Polish Tone",
                            "simplify" to "Simplify",
                            "step-by-step" to "Step-by-Step"
                        ).forEach { (mode, label) ->
                            AssistChip(
                                onClick = {
                                    if (content.isNotBlank()) {
                                        content = onEnhanceDraft(content, mode)
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("enhance_${mode}_chip")
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Summary & Metadata", style = MaterialTheme.typography.titleSmall)
                            OutlinedButton(
                                onClick = {
                                    val (genSummary, genTags) = onGenerateSummaryAndTags(title, content)
                                    summary = genSummary
                                    tagsText = genTags.joinToString(", ")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("auto_generate_meta_button")
                            ) {
                                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto-Generate")
                            }
                        }

                        OutlinedTextField(
                            value = summary,
                            onValueChange = { summary = it },
                            label = { Text("Short Summary") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_summary_input")
                        )

                        OutlinedTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = { Text("Tags (comma separated)") },
                            placeholder = { Text("billing, refunds, policy") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_tags_input")
                        )
                    }
                }
            }
        }
    }

    if (duplicateMatches.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { duplicateMatches = emptyList() },
            icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null) },
            title = { Text("Possible Duplicate Detected") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Similar articles already exist in this workspace:")
                    duplicateMatches.forEach { dup ->
                        Text("• ${dup.title}", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Do you still want to save this article?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        duplicateMatches = emptyList()
                        commitSave()
                    },
                    modifier = Modifier.testTag("confirm_save_duplicate_button")
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { duplicateMatches = emptyList() }) {
                    Text("Keep Editing")
                }
            }
        )
    }
}
