package com.myknowledgeboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myknowledgeboard.data.Article
import com.myknowledgeboard.data.Company
import com.myknowledgeboard.data.NotificationItem
import com.myknowledgeboard.data.User
import com.myknowledgeboard.ui.components.DepartmentBadge
import com.myknowledgeboard.ui.components.NotificationsBottomSheet
import com.myknowledgeboard.ui.components.OnboardingChecklistCard
import com.myknowledgeboard.ui.components.StatusBadge
import com.myknowledgeboard.ui.theme.Amber100
import com.myknowledgeboard.ui.theme.Amber700
import com.myknowledgeboard.ui.theme.Emerald100
import com.myknowledgeboard.ui.theme.Emerald600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    user: User,
    company: Company?,
    pinnedArticles: List<Article>,
    recentArticles: List<Article>,
    mySubmissions: List<Article>,
    pendingArticles: List<Article>,
    notifications: List<NotificationItem>,
    onSearchSubmit: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenReview: (String) -> Unit,
    onWriteArticle: () -> Unit,
    onTogglePin: (String) -> Unit,
    onBulkApprove: (List<String>) -> Unit,
    onBulkReject: (List<String>, String) -> Unit,
    onMarkNotificationsRead: () -> Unit
) {
    var selectedTab by remember(user.id) { mutableIntStateOf(0) }
    var quickSearch by remember { mutableStateOf("") }
    var showNotifications by remember { mutableStateOf(false) }
    var selectedPendingIds by remember { mutableStateOf(setOf<String>()) }
    var showBulkRejectDialog by remember { mutableStateOf(false) }
    var bulkRejectReason by remember { mutableStateOf("") }

    val unreadCount = notifications.count { !it.isRead }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome, ${user.firstName}",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = company?.name ?: "Workspace Knowledge Base",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showNotifications = true },
                        modifier = Modifier.testTag("notifications_bell_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text("$unreadCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                        }
                    }
                    Button(
                        onClick = onWriteArticle,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("write_article_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Write")
                    }
                }
            }
        }

        if (user.isManagerOrAdmin) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Employee Hub", "Manager Overview").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            label = {
                                val badge = if (index == 1 && pendingArticles.isNotEmpty()) " (${pendingArticles.size})" else ""
                                Text("$label$badge")
                            }
                        )
                    }
                }
            }
        }

        if (selectedTab == 0 || !user.isManagerOrAdmin) {
            if (!user.onboarding.isComplete) {
                item {
                    OnboardingChecklistCard(progress = user.onboarding)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickSearch,
                        onValueChange = { quickSearch = it },
                        placeholder = { Text("Search the KnowledgeBase...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_search_input")
                    )
                    Button(
                        onClick = { onSearchSubmit(quickSearch) },
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("dashboard_search_button")
                    ) {
                        Text("Go")
                    }
                }
            }

            item {
                DashboardSectionCard(
                    title = "Pinned Articles",
                    icon = Icons.Outlined.PushPin
                ) {
                    if (pinnedArticles.isEmpty()) {
                        EmptySectionText("You have no pinned articles. Pin articles to access them quickly.")
                    } else {
                        pinnedArticles.forEachIndexed { idx, article ->
                            ArticleListRow(
                                article = article,
                                isPinned = true,
                                showStatus = false,
                                onClick = { onOpenArticle(article.id) },
                                onTogglePin = { onTogglePin(article.id) }
                            )
                            if (idx < pinnedArticles.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            item {
                DashboardSectionCard(
                    title = "Recently Published",
                    icon = Icons.Outlined.Book
                ) {
                    if (recentArticles.isEmpty()) {
                        EmptySectionText("No articles published yet.")
                    } else {
                        recentArticles.take(6).forEachIndexed { idx, article ->
                            ArticleListRow(
                                article = article,
                                isPinned = article.id in user.favoriteArticleIds,
                                showStatus = false,
                                onClick = { onOpenArticle(article.id) },
                                onTogglePin = { onTogglePin(article.id) }
                            )
                            if (idx < minOf(recentArticles.size, 6) - 1) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            item {
                DashboardSectionCard(
                    title = "My Submissions",
                    icon = Icons.Outlined.Article
                ) {
                    if (mySubmissions.isEmpty()) {
                        EmptySectionText("You haven't submitted any articles yet.")
                    } else {
                        mySubmissions.forEachIndexed { idx, article ->
                            ArticleListRow(
                                article = article,
                                isPinned = article.id in user.favoriteArticleIds,
                                showStatus = true,
                                onClick = { onOpenArticle(article.id) },
                                onTogglePin = { onTogglePin(article.id) }
                            )
                            if (idx < mySubmissions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricKpiCard(
                        value = "${pendingArticles.size}",
                        label = "Pending",
                        bg = Amber100,
                        accent = Amber700,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiCard(
                        value = "${mySubmissions.size}",
                        label = "Yours",
                        bg = Emerald100,
                        accent = Emerald600,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiCard(
                        value = "${recentArticles.size}",
                        label = "Published",
                        bg = Emerald100,
                        accent = Emerald600,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                DashboardSectionCard(
                    title = "Approval Queue",
                    icon = Icons.Outlined.AssignmentTurnedIn,
                    headerAction = {
                        if (selectedPendingIds.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = {
                                        onBulkApprove(selectedPendingIds.toList())
                                        selectedPendingIds = emptySet()
                                    },
                                    modifier = Modifier.testTag("bulk_approve_button")
                                ) {
                                    Text("Approve (${selectedPendingIds.size})")
                                }
                                TextButton(
                                    onClick = { showBulkRejectDialog = true },
                                    modifier = Modifier.testTag("bulk_reject_button")
                                ) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                ) {
                    if (pendingArticles.isEmpty()) {
                        EmptySectionText("No articles currently pending review.")
                    } else {
                        pendingArticles.forEachIndexed { idx, article ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReview(article.id) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = article.id in selectedPendingIds,
                                    onCheckedChange = { checked ->
                                        selectedPendingIds = if (checked) {
                                            selectedPendingIds + article.id
                                        } else selectedPendingIds - article.id
                                    }
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = article.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        article.departments.take(2).forEach { DepartmentBadge(it) }
                                        Text(
                                            text = "by ${article.authorName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenReview(article.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("review_article_${article.id}")
                                ) {
                                    Text("Review")
                                }
                            }
                            if (idx < pendingArticles.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            item {
                val topViewed = recentArticles.sortedByDescending { it.viewCount }.take(5)
                DashboardSectionCard(
                    title = "Top Viewed Articles",
                    icon = Icons.Outlined.TrendingUp
                ) {
                    if (topViewed.isEmpty()) {
                        EmptySectionText("No analytics data available yet.")
                    } else {
                        topViewed.forEachIndexed { idx, article ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenArticle(article.id) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = article.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${article.viewCount} views",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (idx < topViewed.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsBottomSheet(
            notifications = notifications,
            onDismiss = { showNotifications = false },
            onMarkAllRead = onMarkNotificationsRead,
            onOpenArticle = onOpenArticle
        )
    }

    if (showBulkRejectDialog) {
        AlertDialog(
            onDismissRequest = { showBulkRejectDialog = false },
            title = { Text("Bulk Reject Submissions") },
            text = {
                OutlinedTextField(
                    value = bulkRejectReason,
                    onValueChange = { bulkRejectReason = it },
                    label = { Text("Feedback for authors") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBulkReject(
                            selectedPendingIds.toList(),
                            bulkRejectReason.ifBlank { "Please revise and resubmit." }
                        )
                        selectedPendingIds = emptySet()
                        bulkRejectReason = ""
                        showBulkRejectDialog = false
                    }
                ) { Text("Reject Selected") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkRejectDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricKpiCard(
    value: String,
    label: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DashboardSectionCard(
    title: String,
    icon: ImageVector,
    headerAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                headerAction?.invoke()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArticleListRow(
    article: Article,
    isPinned: Boolean,
    showStatus: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("article_row_${article.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showStatus) {
                    StatusBadge(status = article.status)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                article.departments.take(2).forEach { DepartmentBadge(it) }
                Text(
                    text = "By ${article.authorName} • ${article.viewCount} views",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onTogglePin,
            modifier = Modifier.testTag("pin_button_${article.id}")
        ) {
            Icon(
                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (isPinned) "Unpin article" else "Pin article",
                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptySectionText(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(20.dp)
    )
}
