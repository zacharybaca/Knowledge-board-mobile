package com.myknowledgeboard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myknowledgeboard.data.ArticleStatus
import com.myknowledgeboard.data.NotificationItem
import com.myknowledgeboard.data.OnboardingProgress
import com.myknowledgeboard.ui.theme.Amber100
import com.myknowledgeboard.ui.theme.Amber700
import com.myknowledgeboard.ui.theme.Emerald100
import com.myknowledgeboard.ui.theme.Emerald500
import com.myknowledgeboard.ui.theme.Emerald600
import com.myknowledgeboard.ui.theme.Red100
import com.myknowledgeboard.ui.theme.Red600
import com.myknowledgeboard.ui.theme.Slate100
import com.myknowledgeboard.ui.theme.Slate600
import com.myknowledgeboard.ui.theme.Slate900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

fun formatDateShort(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun daysUntilExpiry(expiresAtMillis: Long): Int {
    val diff = expiresAtMillis - System.currentTimeMillis()
    return ceil(diff / 86_400_000.0).toInt()
}

@Composable
fun BrandLogoMark(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val scale = w / 512f

        drawRoundRect(
            color = Slate900,
            cornerRadius = CornerRadius(112f * scale, 112f * scale),
            size = Size(w, h)
        )
        drawRoundRect(
            color = Emerald500,
            topLeft = Offset(152f * scale, 136f * scale),
            size = Size(48f * scale, 240f * scale),
            cornerRadius = CornerRadius(24f * scale, 24f * scale)
        )
        drawLine(
            color = Emerald500,
            start = Offset(360f * scale, 144f * scale),
            end = Offset(176f * scale, 256f * scale),
            strokeWidth = 48f * scale,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Emerald500,
            start = Offset(176f * scale, 256f * scale),
            end = Offset(360f * scale, 368f * scale),
            strokeWidth = 48f * scale,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Emerald500,
            radius = 32f * scale,
            center = Offset(360f * scale, 144f * scale)
        )
        drawCircle(
            color = Emerald500,
            radius = 32f * scale,
            center = Offset(360f * scale, 368f * scale)
        )
        drawCircle(
            color = Slate900,
            radius = 20f * scale,
            center = Offset(176f * scale, 256f * scale)
        )
    }
}

@Composable
fun StatusBadge(status: ArticleStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ArticleStatus.Draft -> Slate100 to Slate600
        ArticleStatus.Pending -> Amber100 to Amber700
        ArticleStatus.Approved -> Emerald100 to Emerald600
        ArticleStatus.Rejected -> Red100 to Red600
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Text(
            text = status.name.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DepartmentBadge(department: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Text(
            text = department,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ExpiryBadge(daysLeft: Int, modifier: Modifier = Modifier) {
    val (bg, fg, label, icon) = when {
        daysLeft < 0 -> Quadruple(Red100, Red600, "Expired ${abs(daysLeft)}d ago", Icons.Outlined.ErrorOutline)
        daysLeft <= 7 -> Quadruple(Red100, Red600, "${daysLeft}d left", Icons.Outlined.WarningAmber)
        daysLeft <= 14 -> Quadruple(Amber100, Amber700, "${daysLeft}d left", Icons.Outlined.Schedule)
        else -> Quadruple(Emerald100, Emerald600, "${daysLeft}d left", Icons.Outlined.CheckCircle)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun OnboardingChecklistCard(
    progress: OnboardingProgress,
    modifier: Modifier = Modifier
) {
    if (progress.isComplete) return

    val steps = listOf(
        "Join a workspace" to progress.joinedWorkspace,
        "Read your first article" to progress.readArticle,
        "Submit your first article" to progress.submittedArticle
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Getting Started", style = MaterialTheme.typography.titleMedium)
                val doneCount = steps.count { it.second }
                Text(
                    text = "$doneCount / ${steps.size} complete",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            steps.forEach { (label, done) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun ProrationCalculatorCard(modifier: Modifier = Modifier) {
    var monthlyRate by remember { mutableStateOf("50.00") }
    var daysActive by remember { mutableStateOf("12") }
    var daysInCycle by remember { mutableIntStateOf(30) }

    val prorated = remember(monthlyRate, daysActive, daysInCycle) {
        val rate = monthlyRate.toDoubleOrNull() ?: 0.0
        val active = daysActive.toIntOrNull() ?: 0
        if (daysInCycle <= 0) 0.0 else (rate / daysInCycle) * active
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("proration_widget_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Calculate,
                    contentDescription = "Proration Calculator",
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Quick Proration Calculator", style = MaterialTheme.typography.titleMedium)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = monthlyRate,
                    onValueChange = { monthlyRate = it },
                    label = { Text("Monthly Rate ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("proration_monthly_rate_input")
                )
                OutlinedTextField(
                    value = daysActive,
                    onValueChange = { daysActive = it },
                    label = { Text("Days Active") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("proration_days_active_input")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Billing Cycle:", style = MaterialTheme.typography.labelMedium)
                listOf(28, 30, 31).forEach { days ->
                    FilterChip(
                        selected = daysInCycle == days,
                        onClick = { daysInCycle = days },
                        label = { Text("$days d") }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondary)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Prorated Charge",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondary
                )
                Text(
                    text = String.format(Locale.US, "$%.2f", prorated),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Emerald500
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    notifications: List<NotificationItem>,
    onDismiss: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Notifications", style = MaterialTheme.typography.titleLarge)
                }
                if (notifications.any { !it.isRead }) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("mark_notifications_read_button")
                    ) {
                        Text("Mark all read")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Text(
                    text = "You're all caught up — no notifications right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.articleId != null) {
                                    item.articleId?.let {
                                        onDismiss()
                                        onOpenArticle(it)
                                    }
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.isRead) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                }
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        formatDateShort(item.createdAtMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(item.message, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
