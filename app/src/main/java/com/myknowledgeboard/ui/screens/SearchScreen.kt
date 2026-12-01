package com.myknowledgeboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myknowledgeboard.data.Article
import com.myknowledgeboard.data.Company
import com.myknowledgeboard.data.DepartmentCatalog
import com.myknowledgeboard.data.User
import com.myknowledgeboard.ui.components.DepartmentBadge
import com.myknowledgeboard.ui.components.formatDateShort

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialQuery: String,
    user: User,
    company: Company?,
    allApprovedArticles: List<Article>,
    searchProvider: (query: String, department: String, tag: String) -> List<Article>,
    onOpenArticle: (String) -> Unit,
    onTogglePin: (String) -> Unit
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedDepartment by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }

    val availableTags = remember(allApprovedArticles) {
        allApprovedArticles.flatMap { it.tags }.distinct().sorted()
    }
    val departments = company?.departments ?: DepartmentCatalog.ALL
    val results = remember(query, selectedDepartment, selectedTag, allApprovedArticles) {
        searchProvider(query, selectedDepartment, selectedTag)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Knowledge Base Search", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Search across ${company?.name ?: "your organization"}'s policies, process guides, and SOPs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search keywords, titles, or tags...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_query_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showAdvanced || selectedDepartment.isNotEmpty(),
                    onClick = { showAdvanced = !showAdvanced },
                    leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            if (selectedDepartment.isNotEmpty()) "Department: $selectedDepartment"
                            else "Department Filter"
                        )
                    },
                    modifier = Modifier.testTag("toggle_department_filter")
                )
                if (selectedDepartment.isNotEmpty() || selectedTag.isNotEmpty() || query.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            query = ""
                            selectedDepartment = ""
                            selectedTag = ""
                        },
                        modifier = Modifier.testTag("clear_search_filters_button")
                    ) {
                        Text("Clear all")
                    }
                }
            }
        }

        if (showAdvanced) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedDepartment.isEmpty(),
                        onClick = { selectedDepartment = "" },
                        label = { Text("All Departments") }
                    )
                    departments.forEach { dept ->
                        FilterChip(
                            selected = selectedDepartment == dept,
                            onClick = {
                                selectedDepartment = if (selectedDepartment == dept) "" else dept
                            },
                            label = { Text(dept) }
                        )
                    }
                }
            }
        }

        if (availableTags.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableTags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) "" else tag },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Found ${results.size} result${if (results.size == 1) "" else "s"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (results.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text("No articles found", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Try adjusting your keywords or clearing active department and tag filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(results, key = { it.id }) { article ->
                val isPinned = article.id in user.favoriteArticleIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenArticle(article.id) }
                        .testTag("search_result_card_${article.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onTogglePin(article.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (isPinned) "Unpin" else "Pin",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (article.summary.isNotBlank()) {
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            article.departments.forEach { DepartmentBadge(it) }
                            article.tags.take(3).forEach { tag ->
                                SuggestionChip(
                                    onClick = { selectedTag = tag },
                                    label = { Text("#$tag", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text(
                            text = "By ${article.authorName} • ${formatDateShort(article.updatedAtMillis)} • ${article.viewCount} views",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
