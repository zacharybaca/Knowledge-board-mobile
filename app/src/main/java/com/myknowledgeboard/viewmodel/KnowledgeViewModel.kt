package com.myknowledgeboard.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.myknowledgeboard.data.Article
import com.myknowledgeboard.data.ArticleStatus
import com.myknowledgeboard.data.ChatMessage
import com.myknowledgeboard.data.Company
import com.myknowledgeboard.data.ContentGapLog
import com.myknowledgeboard.data.KnowledgeRepository
import com.myknowledgeboard.data.NotificationItem
import com.myknowledgeboard.data.PersistedStore
import com.myknowledgeboard.data.User
import com.myknowledgeboard.data.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class GapRankItem(
    val question: String,
    val count: Int,
    val lastAskedMillis: Long
)

class KnowledgeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KnowledgeRepository(application.applicationContext)

    val store: StateFlow<PersistedStore> = repository.store

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_bot",
                isUser = false,
                text = "Hello. I can answer questions regarding company policies and procedures. How can I help?"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun currentUser(s: PersistedStore = store.value): User? =
        s.users.firstOrNull { it.id == s.currentUserId }

    fun currentCompany(s: PersistedStore = store.value): Company? {
        val user = currentUser(s) ?: return null
        return s.companies.firstOrNull { it.id == user.companyId }
    }

    fun accessibleApprovedArticles(s: PersistedStore = store.value): List<Article> {
        val user = currentUser(s) ?: return emptyList()
        return s.articles
            .filter { a ->
                a.companyId == user.companyId &&
                    a.status == ArticleStatus.Approved &&
                    (user.isManagerOrAdmin || a.departments.any { it in user.departments })
            }
            .sortedByDescending { it.updatedAtMillis }
    }

    fun mySubmissions(s: PersistedStore = store.value): List<Article> {
        val user = currentUser(s) ?: return emptyList()
        return s.articles
            .filter { it.authorId == user.id }
            .sortedByDescending { it.updatedAtMillis }
    }

    fun pinnedArticles(s: PersistedStore = store.value): List<Article> {
        val user = currentUser(s) ?: return emptyList()
        val map = s.articles.associateBy { it.id }
        return user.favoriteArticleIds.mapNotNull { map[it] }
    }

    fun pendingArticles(s: PersistedStore = store.value): List<Article> {
        val user = currentUser(s) ?: return emptyList()
        return s.articles
            .filter { it.companyId == user.companyId && it.status == ArticleStatus.Pending }
            .sortedByDescending { it.createdAtMillis }
    }

    fun expiringOrExpiredArticles(
        s: PersistedStore = store.value,
        departmentFilter: String = ""
    ): List<Article> {
        val user = currentUser(s) ?: return emptyList()
        val threshold = System.currentTimeMillis() + 30L * 86_400_000L
        return s.articles
            .filter { a ->
                a.companyId == user.companyId &&
                    a.status == ArticleStatus.Approved &&
                    a.expiresAtMillis <= threshold &&
                    (departmentFilter.isBlank() || departmentFilter in a.departments)
            }
            .sortedBy { it.expiresAtMillis }
    }

    fun notificationsForCurrentUser(s: PersistedStore = store.value): List<NotificationItem> {
        val user = currentUser(s) ?: return emptyList()
        return s.notifications
            .filter { it.userId == user.id }
            .sortedByDescending { it.createdAtMillis }
    }

    fun rankedContentGaps(s: PersistedStore = store.value): List<GapRankItem> {
        val user = currentUser(s) ?: return emptyList()
        return s.contentGaps
            .filter { it.companyId == user.companyId }
            .groupBy { it.question.trim() }
            .map { (question, logs) ->
                GapRankItem(
                    question = question,
                    count = logs.size,
                    lastAskedMillis = logs.maxOf { it.createdAtMillis }
                )
            }
            .sortedByDescending { it.count }
    }

    fun recentContentGaps(s: PersistedStore = store.value): List<ContentGapLog> {
        val user = currentUser(s) ?: return emptyList()
        return s.contentGaps
            .filter { it.companyId == user.companyId }
            .sortedByDescending { it.createdAtMillis }
    }

    fun searchArticles(
        query: String,
        department: String,
        tag: String,
        s: PersistedStore = store.value
    ): List<Article> {
        val base = accessibleApprovedArticles(s)
        val filtered = base.filter { article ->
            val deptMatch = department.isBlank() || department in article.departments
            val tagMatch = tag.isBlank() || article.tags.any { it.equals(tag, ignoreCase = true) }
            deptMatch && tagMatch
        }
        val cleanQuery = query.trim().lowercase()
        if (cleanQuery.isBlank()) return filtered

        val terms = cleanQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        return filtered.mapNotNull { article ->
            var score = 0
            for (term in terms) {
                if (article.title.lowercase().contains(term)) score += 10
                if (article.tags.any { it.lowercase().contains(term) }) score += 5
                if (article.summary.lowercase().contains(term) || article.content.lowercase().contains(term)) score += 2
            }
            if (score > 0) article to score else null
        }.sortedByDescending { it.second }.map { it.first }
    }

    fun relatedArticles(article: Article, s: PersistedStore = store.value): List<Article> {
        return accessibleApprovedArticles(s)
            .filter { it.id != article.id }
            .map { candidate ->
                val sharedTags = candidate.tags.count { t -> article.tags.any { it.equals(t, ignoreCase = true) } }
                val sharedDepts = candidate.departments.count { it in article.departments }
                candidate to (sharedTags * 3 + sharedDepts)
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }

    fun login(email: String, password: String): Result<User> =
        repository.login(email, password).onSuccess {
            showToast("Signed in as ${it.fullName}")
        }

    fun quickSignIn(userId: String): Result<User> =
        repository.quickSignIn(userId).onSuccess {
            showToast("Signed in as ${it.fullName}")
        }

    fun registerUser(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        companyId: String,
        departments: List<String>
    ): Result<User> = repository.registerUser(firstName, lastName, email, password, companyId, departments)
        .onSuccess { showToast("Welcome to MyKnowledgeBoard, ${it.firstName}!") }

    fun registerCompany(
        companyName: String,
        emailDomain: String,
        adminFirstName: String,
        adminLastName: String,
        adminEmail: String,
        password: String
    ): Result<Company> = repository.registerCompany(
        companyName, emailDomain, adminFirstName, adminLastName, adminEmail, password
    ).onSuccess { showToast("Workspace ${it.name} created!") }

    fun logout() {
        repository.logout()
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome_bot",
                isUser = false,
                text = "Hello. I can answer questions regarding company policies and procedures. How can I help?"
            )
        )
    }

    fun updateProfile(firstName: String, lastName: String, email: String, newPassword: String?) {
        val user = currentUser() ?: return
        repository.updateProfile(user.id, firstName, lastName, email, newPassword)
        showToast("Profile updated successfully.")
    }

    fun recordArticleView(articleId: String) {
        val user = currentUser() ?: return
        repository.recordArticleView(articleId, user.id)
    }

    fun findPotentialDuplicates(title: String, excludeId: String? = null): List<Article> {
        val user = currentUser() ?: return emptyList()
        return repository.findPotentialDuplicates(user.companyId, title, excludeId)
    }

    fun saveArticle(
        existingId: String?,
        title: String,
        summary: String,
        content: String,
        departments: List<String>,
        tags: List<String>
    ): Article? {
        val user = currentUser() ?: return null
        val saved = repository.saveArticle(existingId, user, title, summary, content, departments, tags)
        val msg = when {
            existingId != null -> "Article updated."
            saved.status == ArticleStatus.Approved -> "Article published!"
            else -> "Article submitted for manager approval."
        }
        showToast(msg)
        return saved
    }

    fun deleteArticle(articleId: String) {
        repository.deleteArticle(articleId)
        showToast("Article deleted.")
    }

    fun togglePin(articleId: String) {
        val user = currentUser() ?: return
        repository.togglePin(user.id, articleId)
    }

    fun voteArticle(articleId: String, isUpvote: Boolean) {
        val user = currentUser() ?: return
        repository.voteArticle(articleId, user.id, isUpvote)
    }

    fun toggleSubscribe(articleId: String) {
        val user = currentUser() ?: return
        repository.toggleSubscribe(articleId, user.id)
    }

    fun submitFeedback(articleId: String, isHelpful: Boolean, comment: String) {
        val user = currentUser() ?: return
        repository.submitFeedback(articleId, user.id, isHelpful, comment)
        showToast("Thanks for your feedback!")
    }

    fun addComment(articleId: String, message: String) {
        val user = currentUser() ?: return
        if (message.isBlank()) return
        repository.addComment(articleId, user, message)
    }

    fun rollbackRevision(articleId: String, revisionId: String) {
        val user = currentUser() ?: return
        repository.rollbackRevision(articleId, revisionId, user)
        showToast("Article rolled back to selected revision.")
    }

    fun approveArticles(articleIds: List<String>) {
        val user = currentUser() ?: return
        if (articleIds.isEmpty()) return
        repository.reviewArticles(articleIds, user, ArticleStatus.Approved)
        showToast(
            if (articleIds.size == 1) "Article approved & published."
            else "${articleIds.size} articles approved."
        )
    }

    fun rejectArticles(articleIds: List<String>, reason: String) {
        val user = currentUser() ?: return
        if (articleIds.isEmpty()) return
        repository.reviewArticles(articleIds, user, ArticleStatus.Rejected, reason)
        showToast(
            if (articleIds.size == 1) "Article rejected with feedback."
            else "${articleIds.size} articles rejected."
        )
    }

    fun certifyArticle(articleId: String) {
        repository.certifyArticle(articleId)
        showToast("Article certified — expiry extended by 180 days.")
    }

    fun markNotificationsRead() {
        val user = currentUser() ?: return
        repository.markNotificationsRead(user.id)
    }

    fun toggleUserRole(targetUserId: String, role: UserRole) {
        repository.toggleUserRole(targetUserId, role)
        showToast("Updated user permissions.")
    }

    fun toggleUserSuspended(targetUserId: String) {
        repository.toggleUserSuspended(targetUserId)
        showToast("Updated account status.")
    }

    fun toggleWorkspaceActive(companyId: String) {
        repository.toggleWorkspaceActive(companyId)
        showToast("Workspace status updated.")
    }

    fun askAssistant(question: String) {
        val user = currentUser() ?: return
        val clean = question.trim()
        if (clean.isEmpty()) return
        val userMsg = ChatMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = clean
        )
        val reply = repository.answerQuestion(clean, user)
        _chatMessages.value = _chatMessages.value + userMsg + reply
    }

    fun enhanceDraft(content: String, mode: String): String =
        repository.enhanceDraft(content, mode)

    fun generateSummaryAndTags(title: String, content: String): Pair<String, List<String>> =
        repository.generateSummaryAndTags(title, content)
}
