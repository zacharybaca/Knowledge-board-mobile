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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myknowledgeboard.data.Article
import com.myknowledgeboard.data.ArticleStatus
import com.myknowledgeboard.data.User
import com.myknowledgeboard.ui.components.DepartmentBadge
import com.myknowledgeboard.ui.components.ExpiryBadge
import com.myknowledgeboard.ui.components.ProrationCalculatorCard
import com.myknowledgeboard.ui.components.StatusBadge
import com.myknowledgeboard.ui.components.daysUntilExpiry
import com.myknowledgeboard.ui.components.formatDateShort
import com.myknowledgeboard.ui.theme.Amber100
import com.myknowledgeboard.ui.theme.Amber700
import com.myknowledgeboard.ui.theme.JetBrainsMonoFontFamily
import com.myknowledgeboard.ui.theme.Red100
import com.myknowledgeboard.ui.theme.Red600
import com.myknowledgeboard.ui.theme.Slate900

private val TEMPLATE_VAR_REGEX = Regex("\\[([A-Za-z][A-Za-z0-9_ ]{1,32})\\]")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArticleDetailScreen(
    article: Article?,
    user: User,
    workspaceUsers: List<User>,
    relatedArticles: List<Article>,
    onBack: () -> Unit,
    onRecordView: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleSubscribe: (String) -> Unit,
    onVote: (String, Boolean) -> Unit,
    onSubmitFeedback: (String, Boolean, String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onEditArticle: (String) -> Unit,
    onDeleteArticle: (String) -> Unit,
    onRollbackRevision: (String, String) -> Unit,
    onCertifyArticle: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onCopySuccess: (String) -> Unit
) {
    if (article == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Article") },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Article not found.", style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    LaunchedEffect(article.id) {
        onRecordView(article.id)
    }

    val clipboardManager = LocalClipboardManager.current
    val isPinned = article.id in user.favoriteArticleIds
    val isSubscribed = user.id in article.subscriberUserIds
    val hasUpvoted = user.id in article.upvoteUserIds
    val hasDownvoted = user.id in article.downvoteUserIds
    val canModify = user.isManagerOrAdmin || article.authorId == user.id
    val daysLeft = daysUntilExpiry(article.expiresAtMillis)

    val templateVariables = remember(article.id, article.content) {
        TEMPLATE_VAR_REGEX.findAll(article.content)
            .map { it.groupValues[1] }
            .filterNot { it.startsWith("Widget:", ignoreCase = true) }
            .distinct()
            .toList()
    }
    val variableValues = remember(article.id) { mutableStateMapOf<String, String>() }

    val renderedContent = remember(article.content, variableValues.toMap()) {
        var result = article.content
        templateVariables.forEach { variable ->
            val value = variableValues[variable]
            if (!value.isNullOrBlank()) {
                result = result.replace("[$variable]", value)
            }
        }
        result
    }

    var feedbackSelection by remember(article.id) {
        mutableStateOf(article.feedback.firstOrNull { it.userId == user.id }?.isHelpful)
    }
    var feedbackComment by remember(article.id) {
        mutableStateOf(article.feedback.firstOrNull { it.userId == user.id }?.comment.orEmpty())
    }
    var commentDraft by remember { mutableStateOf("") }
    var showRevisionsDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val mentionQuery = remember(commentDraft) {
        val lastAt = commentDraft.lastIndexOf('@')
        if (lastAt >= 0) {
            val tail = commentDraft.substring(lastAt + 1)
            if (!tail.contains(' ')) tail else null
        } else null
    }
    val mentionMatches = remember(mentionQuery, workspaceUsers) {
        if (mentionQuery == null) emptyList()
        else workspaceUsers
            .filter {
                it.fullName.contains(mentionQuery, ignoreCase = true) ||
                    it.firstName.startsWith(mentionQuery, ignoreCase = true)
            }
            .take(4)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Knowledge Article", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onTogglePin(article.id) },
                        modifier = Modifier.testTag("detail_pin_button")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isPinned) "Unpin article" else "Pin article",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onToggleSubscribe(article.id) },
                        modifier = Modifier.testTag("detail_subscribe_button")
                    ) {
                        Icon(
                            imageVector = if (isSubscribed) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                            contentDescription = if (isSubscribed) "Unsubscribe" else "Subscribe to updates",
                            tint = if (isSubscribed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (article.revisions.isNotEmpty()) {
                        IconButton(
                            onClick = { showRevisionsDialog = true },
                            modifier = Modifier.testTag("detail_history_button")
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = "Revision history")
                        }
                    }
                    if (canModify) {
                        IconButton(
                            onClick = { onEditArticle(article.id) },
                            modifier = Modifier.testTag("detail_edit_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit article")
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button")
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete article",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (article.status == ArticleStatus.Rejected && !article.rejectionReason.isNullOrBlank()) {
                item {
                    Surface(
                        color = Red100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Red600)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Revision Requested", style = MaterialTheme.typography.titleSmall, color = Red600)
                                Text(article.rejectionReason, style = MaterialTheme.typography.bodySmall, color = Red600)
                            }
                        }
                    }
                }
            }

            if (article.status == ArticleStatus.Approved && daysLeft <= 30) {
                item {
                    Surface(
                        color = if (daysLeft < 0) Red100 else Amber100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (daysLeft < 0) Red600 else Amber700
                                )
                                Text(
                                    text = if (daysLeft < 0) "This article is overdue for content freshness review."
                                    else "Scheduled for content review in $daysLeft days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (daysLeft < 0) Red600 else Amber700
                                )
                            }
                            if (user.isManagerOrAdmin) {
                                TextButton(
                                    onClick = { onCertifyArticle(article.id) },
                                    modifier = Modifier.testTag("detail_certify_button")
                                ) {
                                    Text("Certify +180d")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = article.status)
                        if (article.status == ArticleStatus.Approved) {
                            ExpiryBadge(daysLeft = daysLeft)
                        }
                    }
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (article.summary.isNotBlank()) {
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        article.departments.forEach { DepartmentBadge(it) }
                        article.tags.forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "By ${article.authorName} • Updated ${formatDateShort(article.updatedAtMillis)} • ${article.viewCount} views",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    article.approverName?.let { approver ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Approved by $approver",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (templateVariables.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text("Template Variables", style = MaterialTheme.typography.titleMedium)
                                }
                                TextButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(renderedContent))
                                        onCopySuccess("Filled article copied to clipboard.")
                                    },
                                    modifier = Modifier.testTag("copy_template_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Filled")
                                }
                            }
                            templateVariables.forEach { variable ->
                                OutlinedTextField(
                                    value = variableValues[variable].orEmpty(),
                                    onValueChange = { variableValues[variable] = it },
                                    label = { Text(variable.replace('_', ' ')) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    StructuredArticleBody(
                        content = renderedContent,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rate this article", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onVote(article.id, true) },
                                    modifier = Modifier.testTag("upvote_article_button")
                                ) {
                                    Icon(
                                        imageVector = if (hasUpvoted) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                        contentDescription = "Upvote",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${article.upvoteUserIds.size}")
                                }
                                OutlinedButton(
                                    onClick = { onVote(article.id, false) },
                                    modifier = Modifier.testTag("downvote_article_button")
                                ) {
                                    Icon(
                                        imageVector = if (hasDownvoted) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                        contentDescription = "Downvote",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${article.downvoteUserIds.size}")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Was this guide helpful?", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { feedbackSelection = true },
                                modifier = Modifier.testTag("feedback_yes_button")
                            ) {
                                Text(if (feedbackSelection == true) "Yes (Selected)" else "Yes, helpful")
                            }
                            OutlinedButton(
                                onClick = { feedbackSelection = false },
                                modifier = Modifier.testTag("feedback_no_button")
                            ) {
                                Text(if (feedbackSelection == false) "Needs update (Selected)" else "Needs update")
                            }
                        }
                        if (feedbackSelection != null) {
                            OutlinedTextField(
                                value = feedbackComment,
                                onValueChange = { feedbackComment = it },
                                label = { Text("Optional feedback note") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    feedbackSelection?.let { helpful ->
                                        onSubmitFeedback(article.id, helpful, feedbackComment)
                                    }
                                },
                                modifier = Modifier.testTag("submit_feedback_button")
                            ) {
                                Text("Submit Feedback")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Discussion (${article.comments.size})",
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (mentionMatches.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "Mention a teammate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                    mentionMatches.forEach { teammate ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    val lastAt = commentDraft.lastIndexOf('@')
                                                    if (lastAt >= 0) {
                                                        val prefix = commentDraft.substring(0, lastAt)
                                                        val handle = teammate.firstName.lowercase()
                                                        commentDraft = "$prefix@$handle "
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(teammate.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text("@${teammate.firstName.lowercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commentDraft,
                                onValueChange = { commentDraft = it },
                                placeholder = { Text("Add a comment (use @ to mention)...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("article_comment_input")
                            )
                            IconButton(
                                onClick = {
                                    if (commentDraft.isNotBlank()) {
                                        onAddComment(article.id, commentDraft)
                                        commentDraft = ""
                                    }
                                },
                                enabled = commentDraft.isNotBlank(),
                                modifier = Modifier.testTag("article_comment_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post comment")
                            }
                        }

                        if (article.comments.isEmpty()) {
                            Text(
                                text = "No comments yet. Start the conversation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            article.comments.forEach { comment ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(comment.authorName, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                formatDateShort(comment.createdAtMillis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(comment.message, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (relatedArticles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Related Articles", style = MaterialTheme.typography.titleMedium)
                        relatedArticles.forEach { related ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenArticle(related.id) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = related.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = related.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRevisionsDialog) {
        AlertDialog(
            onDismissRequest = { showRevisionsDialog = false },
            title = { Text("Revision History") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(article.revisions, key = { it.id }) { rev ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(rev.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Saved by ${rev.updatedByName} • ${formatDateShort(rev.createdAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (canModify) {
                                    TextButton(
                                        onClick = {
                                            onRollbackRevision(article.id, rev.id)
                                            showRevisionsDialog = false
                                        }
                                    ) {
                                        Text("Restore this version")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRevisionsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Article?") },
            text = { Text("This will permanently remove \"${article.title}\" from the knowledge base.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteArticle(article.id)
                        onBack()
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun StructuredArticleBody(
    content: String,
    modifier: Modifier = Modifier
) {
    val lines = remember(content) { content.lines() }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        var inCodeBlock = false
        val codeBuffer = mutableListOf<String>()

        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    CodeBlockSurface(codeBuffer.joinToString("\n"))
                    codeBuffer.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                return@forEach
            }
            if (inCodeBlock) {
                codeBuffer.add(rawLine)
                return@forEach
            }

            when {
                trimmed.isEmpty() -> Spacer(modifier = Modifier.height(2.dp))
                trimmed.equals("[Widget:Proration]", ignoreCase = true) -> {
                    ProrationCalculatorCard()
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## ").trim(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### ").trim(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                trimmed.startsWith("- ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = trimmed.removePrefix("- ").trim(),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                trimmed.startsWith("`") && trimmed.endsWith("`") && trimmed.length > 2 -> {
                    CodeBlockSurface(trimmed.removeSurrounding("`"))
                }
                else -> {
                    Text(
                        text = rawLine,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        if (codeBuffer.isNotEmpty()) {
            CodeBlockSurface(codeBuffer.joinToString("\n"))
        }
    }
}

@Composable
private fun CodeBlockSurface(code: String) {
    Surface(
        color = Slate900,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = code,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.bodySmall,
            color = androidx.compose.ui.graphics.Color(0xFFE2E8F0),
            modifier = Modifier
                .fillMaxWidth()
                .background(Slate900)
                .padding(12.dp)
        )
    }
}
