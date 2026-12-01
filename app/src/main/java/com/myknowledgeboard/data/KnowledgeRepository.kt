package com.myknowledgeboard.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class KnowledgeRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _store = MutableStateFlow(loadOrSeedStore())
    val store: StateFlow<PersistedStore> = _store.asStateFlow()

    private fun loadOrSeedStore(): PersistedStore {
        val raw = prefs.getString(KEY_STORE, null)
        if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<PersistedStore>(raw) }
                .onSuccess { return it }
        }
        return SeedData.createInitialStore().also { saveToPrefs(it) }
    }

    private fun saveToPrefs(updated: PersistedStore) {
        runCatching {
            prefs.edit().putString(KEY_STORE, json.encodeToString(updated)).apply()
        }
    }

    private fun persist(updated: PersistedStore) {
        _store.value = updated
        saveToPrefs(updated)
    }

    private fun updateStore(transform: (PersistedStore) -> PersistedStore) {
        persist(transform(_store.value))
    }

    fun login(email: String, password: String): Result<User> {
        val normalized = email.trim().lowercase()
        val user = _store.value.users.firstOrNull { it.email.lowercase() == normalized }
            ?: return Result.failure(IllegalArgumentException("No account found for $email."))
        if (user.password != password) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        if (user.isSuspended) {
            return Result.failure(IllegalStateException("This account has been suspended by an administrator."))
        }
        updateStore { it.copy(currentUserId = user.id) }
        return Result.success(user)
    }

    fun quickSignIn(userId: String): Result<User> {
        val user = _store.value.users.firstOrNull { it.id == userId }
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (user.isSuspended) {
            return Result.failure(IllegalStateException("This account is suspended."))
        }
        updateStore { it.copy(currentUserId = user.id) }
        return Result.success(user)
    }

    fun logout() {
        updateStore { it.copy(currentUserId = null) }
    }

    fun registerUser(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        companyId: String,
        departments: List<String>
    ): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        if (_store.value.users.any { it.email.lowercase() == trimmedEmail }) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }
        val newUser = User(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            companyId = companyId,
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = trimmedEmail,
            password = password,
            roles = listOf(UserRole.Employee),
            departments = departments.ifEmpty { listOf("Other") },
            onboarding = OnboardingProgress(joinedWorkspace = true)
        )
        updateStore { s ->
            s.copy(
                users = s.users + newUser,
                currentUserId = newUser.id
            )
        }
        return Result.success(newUser)
    }

    fun registerCompany(
        companyName: String,
        emailDomain: String,
        adminFirstName: String,
        adminLastName: String,
        adminEmail: String,
        password: String
    ): Result<Company> {
        val cleanDomain = emailDomain.trim().lowercase()
        if (_store.value.companies.any { it.emailDomain.equals(cleanDomain, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("A workspace for $cleanDomain already exists."))
        }
        val company = Company(
            id = "comp_${UUID.randomUUID().toString().take(8)}",
            name = companyName.trim(),
            emailDomain = cleanDomain,
            isActive = true
        )
        val admin = User(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            companyId = company.id,
            firstName = adminFirstName.trim(),
            lastName = adminLastName.trim(),
            email = adminEmail.trim().lowercase(),
            password = password,
            roles = listOf(UserRole.Admin, UserRole.Manager, UserRole.Employee),
            departments = DepartmentCatalog.ALL,
            onboarding = OnboardingProgress(joinedWorkspace = true)
        )
        updateStore { s ->
            s.copy(
                companies = s.companies + company,
                users = s.users + admin,
                currentUserId = admin.id
            )
        }
        return Result.success(company)
    }

    fun updateProfile(
        userId: String,
        firstName: String,
        lastName: String,
        email: String,
        newPassword: String?
    ): Result<Unit> {
        updateStore { s ->
            s.copy(
                users = s.users.map { u ->
                    if (u.id == userId) {
                        u.copy(
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            email = email.trim().lowercase(),
                            password = if (!newPassword.isNullOrBlank()) newPassword else u.password
                        )
                    } else u
                }
            )
        }
        return Result.success(Unit)
    }

    fun recordArticleView(articleId: String, userId: String) {
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) a.copy(viewCount = a.viewCount + 1) else a
                },
                users = s.users.map { u ->
                    if (u.id == userId && !u.onboarding.readArticle) {
                        u.copy(onboarding = u.onboarding.copy(readArticle = true))
                    } else u
                }
            )
        }
    }

    fun findPotentialDuplicates(companyId: String, title: String, excludeId: String? = null): List<Article> {
        val tokens = title.lowercase().split(Regex("\\W+")).filter { it.length > 3 }.toSet()
        if (tokens.isEmpty()) return emptyList()
        return _store.value.articles.filter { article ->
            article.companyId == companyId &&
                article.id != excludeId &&
                article.title.lowercase().split(Regex("\\W+")).count { it in tokens } >= 2
        }
    }

    fun saveArticle(
        existingId: String?,
        author: User,
        title: String,
        summary: String,
        content: String,
        departments: List<String>,
        tags: List<String>
    ): Article {
        val now = System.currentTimeMillis()
        val status = if (author.isManagerOrAdmin) ArticleStatus.Approved else ArticleStatus.Pending
        val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val cleanDepts = departments.ifEmpty { listOf("Other") }

        if (existingId != null) {
            var updatedArticle: Article? = null
            updateStore { s ->
                val newArticles = s.articles.map { current ->
                    if (current.id == existingId) {
                        val revision = ArticleRevision(
                            id = "rev_${UUID.randomUUID().toString().take(8)}",
                            title = current.title,
                            content = current.content,
                            summary = current.summary,
                            tags = current.tags,
                            departments = current.departments,
                            updatedByName = author.fullName,
                            createdAtMillis = now
                        )
                        current.copy(
                            title = title.trim(),
                            summary = summary.trim(),
                            content = content.trim(),
                            departments = cleanDepts,
                            tags = cleanTags,
                            status = status,
                            rejectionReason = if (status == ArticleStatus.Approved) null else current.rejectionReason,
                            revisions = listOf(revision) + current.revisions,
                            updatedAtMillis = now,
                            lastReviewedAtMillis = if (status == ArticleStatus.Approved) now else current.lastReviewedAtMillis
                        ).also { updatedArticle = it }
                    } else current
                }
                s.copy(articles = newArticles)
            }
            return updatedArticle!!
        }

        val created = Article(
            id = "art_${UUID.randomUUID().toString().take(8)}",
            companyId = author.companyId,
            authorId = author.id,
            authorName = author.fullName,
            title = title.trim(),
            summary = summary.trim(),
            content = content.trim(),
            departments = cleanDepts,
            tags = cleanTags,
            status = status,
            approverName = if (status == ArticleStatus.Approved) author.fullName else null,
            createdAtMillis = now,
            updatedAtMillis = now,
            lastReviewedAtMillis = now,
            expiresAtMillis = now + 180L * 86_400_000L
        )

        updateStore { s ->
            val managerNotifications = if (status == ArticleStatus.Pending) {
                s.users.filter { it.companyId == author.companyId && it.isManagerOrAdmin }
                    .map { mgr ->
                        NotificationItem(
                            id = "notif_${UUID.randomUUID().toString().take(8)}",
                            userId = mgr.id,
                            title = "New Submission Pending",
                            message = "${author.fullName} submitted \"${created.title}\" for approval.",
                            articleId = created.id,
                            createdAtMillis = now
                        )
                    }
            } else emptyList()

            s.copy(
                articles = listOf(created) + s.articles,
                notifications = managerNotifications + s.notifications,
                users = s.users.map { u ->
                    if (u.id == author.id && !u.onboarding.submittedArticle) {
                        u.copy(onboarding = u.onboarding.copy(submittedArticle = true))
                    } else u
                }
            )
        }
        return created
    }

    fun deleteArticle(articleId: String) {
        updateStore { s ->
            s.copy(
                articles = s.articles.filterNot { it.id == articleId },
                users = s.users.map { u ->
                    u.copy(favoriteArticleIds = u.favoriteArticleIds.filterNot { it == articleId })
                }
            )
        }
    }

    fun togglePin(userId: String, articleId: String) {
        updateStore { s ->
            s.copy(
                users = s.users.map { u ->
                    if (u.id == userId) {
                        val updated = if (articleId in u.favoriteArticleIds) {
                            u.favoriteArticleIds - articleId
                        } else {
                            listOf(articleId) + u.favoriteArticleIds
                        }
                        u.copy(favoriteArticleIds = updated)
                    } else u
                }
            )
        }
    }

    fun voteArticle(articleId: String, userId: String, isUpvote: Boolean) {
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) {
                        if (isUpvote) {
                            val newUp = if (userId in a.upvoteUserIds) a.upvoteUserIds - userId else a.upvoteUserIds + userId
                            a.copy(upvoteUserIds = newUp, downvoteUserIds = a.downvoteUserIds - userId)
                        } else {
                            val newDown = if (userId in a.downvoteUserIds) a.downvoteUserIds - userId else a.downvoteUserIds + userId
                            a.copy(downvoteUserIds = newDown, upvoteUserIds = a.upvoteUserIds - userId)
                        }
                    } else a
                }
            )
        }
    }

    fun toggleSubscribe(articleId: String, userId: String) {
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) {
                        val subs = if (userId in a.subscriberUserIds) {
                            a.subscriberUserIds - userId
                        } else {
                            a.subscriberUserIds + userId
                        }
                        a.copy(subscriberUserIds = subs)
                    } else a
                }
            )
        }
    }

    fun submitFeedback(articleId: String, userId: String, isHelpful: Boolean, comment: String) {
        val entry = ArticleFeedbackEntry(
            userId = userId,
            isHelpful = isHelpful,
            comment = comment.trim(),
            submittedAtMillis = System.currentTimeMillis()
        )
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) {
                        val filtered = a.feedback.filterNot { it.userId == userId }
                        a.copy(feedback = filtered + entry)
                    } else a
                }
            )
        }
    }

    fun addComment(articleId: String, author: User, message: String) {
        val comment = ArticleComment(
            id = "cmt_${UUID.randomUUID().toString().take(8)}",
            userId = author.id,
            authorName = author.fullName,
            message = message.trim(),
            createdAtMillis = System.currentTimeMillis()
        )
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) a.copy(comments = a.comments + comment) else a
                }
            )
        }
    }

    fun rollbackRevision(articleId: String, revisionId: String, actor: User) {
        val now = System.currentTimeMillis()
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) {
                        val target = a.revisions.firstOrNull { it.id == revisionId } ?: return@map a
                        val backup = ArticleRevision(
                            id = "rev_${UUID.randomUUID().toString().take(8)}",
                            title = a.title,
                            content = a.content,
                            summary = a.summary,
                            tags = a.tags,
                            departments = a.departments,
                            updatedByName = actor.fullName,
                            createdAtMillis = now
                        )
                        a.copy(
                            title = target.title,
                            content = target.content,
                            summary = target.summary,
                            tags = target.tags,
                            departments = target.departments,
                            revisions = listOf(backup) + a.revisions,
                            updatedAtMillis = now
                        )
                    } else a
                }
            )
        }
    }

    fun reviewArticles(
        articleIds: List<String>,
        approver: User,
        status: ArticleStatus,
        rejectionReason: String? = null
    ) {
        val now = System.currentTimeMillis()
        updateStore { s ->
            val newNotifs = mutableListOf<NotificationItem>()
            val updatedArticles = s.articles.map { a ->
                if (a.id in articleIds) {
                    newNotifs += NotificationItem(
                        id = "notif_${UUID.randomUUID().toString().take(8)}",
                        userId = a.authorId,
                        title = if (status == ArticleStatus.Approved) "Article Approved" else "Revisions Required",
                        message = if (status == ArticleStatus.Approved) {
                            "${approver.fullName} approved and published \"${a.title}\"."
                        } else {
                            "${approver.fullName} rejected \"${a.title}\": ${rejectionReason.orEmpty()}"
                        },
                        articleId = a.id,
                        createdAtMillis = now
                    )
                    a.copy(
                        status = status,
                        approverName = approver.fullName,
                        rejectionReason = if (status == ArticleStatus.Rejected) rejectionReason?.trim() else null,
                        lastReviewedAtMillis = now,
                        expiresAtMillis = if (status == ArticleStatus.Approved) now + 180L * 86_400_000L else a.expiresAtMillis,
                        updatedAtMillis = now
                    )
                } else a
            }
            s.copy(
                articles = updatedArticles,
                notifications = newNotifs + s.notifications
            )
        }
    }

    fun certifyArticle(articleId: String) {
        val now = System.currentTimeMillis()
        updateStore { s ->
            s.copy(
                articles = s.articles.map { a ->
                    if (a.id == articleId) {
                        a.copy(
                            lastReviewedAtMillis = now,
                            expiresAtMillis = now + 180L * 86_400_000L,
                            updatedAtMillis = now
                        )
                    } else a
                }
            )
        }
    }

    fun markNotificationsRead(userId: String) {
        updateStore { s ->
            s.copy(
                notifications = s.notifications.map { n ->
                    if (n.userId == userId) n.copy(isRead = true) else n
                }
            )
        }
    }

    fun toggleUserRole(targetUserId: String, role: UserRole) {
        updateStore { s ->
            s.copy(
                users = s.users.map { u ->
                    if (u.id == targetUserId) {
                        val updatedRoles = if (role in u.roles) {
                            (u.roles - role).ifEmpty { listOf(UserRole.Employee) }
                        } else {
                            u.roles + role
                        }
                        u.copy(roles = updatedRoles)
                    } else u
                }
            )
        }
    }

    fun toggleUserSuspended(targetUserId: String) {
        updateStore { s ->
            s.copy(
                users = s.users.map { u ->
                    if (u.id == targetUserId) u.copy(isSuspended = !u.isSuspended) else u
                }
            )
        }
    }

    fun toggleWorkspaceActive(companyId: String) {
        updateStore { s ->
            s.copy(
                companies = s.companies.map { c ->
                    if (c.id == companyId) c.copy(isActive = !c.isActive) else c
                }
            )
        }
    }

    fun answerQuestion(question: String, user: User): ChatMessage {
        val stopWords = setOf(
            "the", "and", "for", "with", "that", "this", "from", "what", "how",
            "when", "where", "does", "about", "into", "your", "have", "are", "can"
        )
        val tokens = question.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()

        val accessibleArticles = _store.value.articles.filter { article ->
            article.companyId == user.companyId &&
                article.status == ArticleStatus.Approved &&
                (user.isManagerOrAdmin || article.departments.any { it in user.departments })
        }

        val scored = accessibleArticles.map { article ->
            val titleLower = article.title.lowercase()
            val tagsLower = article.tags.joinToString(" ").lowercase()
            val bodyLower = "${article.summary} ${article.content}".lowercase()
            var score = 0
            for (token in tokens) {
                if (token in titleLower) score += 10
                if (token in tagsLower) score += 6
                if (token in bodyLower) score += 2
            }
            article to score
        }.filter { it.second >= 4 }
            .sortedByDescending { it.second }
            .take(3)

        if (scored.isEmpty()) {
            val gap = ContentGapLog(
                id = "gap_${UUID.randomUUID().toString().take(8)}",
                companyId = user.companyId,
                question = question.trim(),
                askedByName = user.fullName,
                createdAtMillis = System.currentTimeMillis()
            )
            updateStore { s -> s.copy(contentGaps = listOf(gap) + s.contentGaps) }
            return ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                isUser = false,
                text = "I couldn't find any specific information regarding that in our active policies. I've logged this as a content gap for managers — please try rephrasing or consult your manager.",
                sources = emptyList()
            )
        }

        val sources = scored.mapIndexed { index, (article, _) ->
            ChatSource(
                articleId = article.id,
                title = article.title,
                citationNumber = index + 1
            )
        }

        val answerBuilder = StringBuilder()
        scored.forEachIndexed { index, (article, _) ->
            val citation = index + 1
            val relevantLines = article.content
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("[Widget:") }
                .filter { line -> tokens.any { line.lowercase().contains(it) } }
                .take(3)

            val excerpt = if (relevantLines.isNotEmpty()) {
                relevantLines.joinToString(" ") { it.removePrefix("## ").removePrefix("- ") }
            } else {
                article.summary
            }

            if (index > 0) answerBuilder.append("\n\n")
            answerBuilder.append("According to \"${article.title}\" [Source $citation]: $excerpt")
        }

        return ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            isUser = false,
            text = answerBuilder.toString(),
            sources = sources
        )
    }

    fun enhanceDraft(content: String, mode: String): String {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return content
        return when (mode) {
            "professional" -> buildString {
                append("## Executive Summary\n")
                append(lines.first().replaceFirstChar { it.uppercase() })
                if (lines.size > 1) {
                    append("\n\n## Standard Policy Guidance\n")
                    lines.drop(1).forEach { line ->
                        append(line.replaceFirstChar { it.uppercase() }).append("\n")
                    }
                }
            }.trim()
            "simplify" -> lines.joinToString("\n") { line ->
                val cleaned = line.removePrefix("## ").removePrefix("- ")
                "- $cleaned"
            }
            "step-by-step" -> buildString {
                append("## Procedure Steps\n")
                lines.forEachIndexed { idx, line ->
                    val cleaned = line.removePrefix("## ").removePrefix("- ").replace(Regex("^\\d+\\.\\s*"), "")
                    append("${idx + 1}. $cleaned\n")
                }
            }.trim()
            else -> content
        }
    }

    fun generateSummaryAndTags(title: String, content: String): Pair<String, List<String>> {
        val plain = content.lines()
            .map { it.trim().removePrefix("## ").removePrefix("- ") }
            .filter { it.isNotBlank() && !it.startsWith("[Widget:") }
            .joinToString(" ")
        val summary = if (plain.length > 150) "${plain.take(147).trim()}..." else plain

        val stopWords = setOf(
            "this", "that", "with", "from", "have", "will", "your", "when", "into",
            "must", "should", "they", "them", "been", "were", "what", "step", "steps"
        )
        val freq = ("$title $plain").lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 && it !in stopWords }
            .groupingBy { it }
            .eachCount()
        val tags = freq.entries.sortedByDescending { it.value }.take(4).map { it.key }
        return summary to tags
    }

    companion object {
        private const val PREFS_NAME = "my_knowledge_board_prefs"
        private const val KEY_STORE = "persisted_store_v1"
    }
}
