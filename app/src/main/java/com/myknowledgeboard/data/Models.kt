package com.myknowledgeboard.data

import kotlinx.serialization.Serializable

object DepartmentCatalog {
    val ALL = listOf(
        "Customer Service",
        "Tech Support",
        "Human Resources",
        "Sales",
        "Marketing",
        "Engineering",
        "Product",
        "Finance",
        "Legal",
        "Operations",
        "Other"
    )
}

@Serializable
enum class UserRole {
    Employee,
    Manager,
    Admin
}

@Serializable
enum class ArticleStatus {
    Draft,
    Pending,
    Approved,
    Rejected
}

@Serializable
data class Company(
    val id: String,
    val name: String,
    val emailDomain: String,
    val isActive: Boolean = true,
    val departments: List<String> = DepartmentCatalog.ALL
)

@Serializable
data class OnboardingProgress(
    val joinedWorkspace: Boolean = true,
    val readArticle: Boolean = false,
    val submittedArticle: Boolean = false
) {
    val isComplete: Boolean
        get() = joinedWorkspace && readArticle && submittedArticle
}

@Serializable
data class User(
    val id: String,
    val companyId: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val roles: List<UserRole> = listOf(UserRole.Employee),
    val departments: List<String> = listOf("Other"),
    val favoriteArticleIds: List<String> = emptyList(),
    val isVerified: Boolean = true,
    val isSuspended: Boolean = false,
    val onboarding: OnboardingProgress = OnboardingProgress()
) {
    val fullName: String get() = "$firstName $lastName"
    val initials: String get() = "${firstName.firstOrNull() ?: ""}${lastName.firstOrNull() ?: ""}".uppercase()
    val isManagerOrAdmin: Boolean get() = roles.contains(UserRole.Manager) || roles.contains(UserRole.Admin)
    val isAdmin: Boolean get() = roles.contains(UserRole.Admin)
}

@Serializable
data class ArticleRevision(
    val id: String,
    val title: String,
    val content: String,
    val summary: String,
    val tags: List<String>,
    val departments: List<String>,
    val updatedByName: String,
    val createdAtMillis: Long
)

@Serializable
data class ArticleComment(
    val id: String,
    val userId: String,
    val authorName: String,
    val message: String,
    val createdAtMillis: Long
)

@Serializable
data class ArticleFeedbackEntry(
    val userId: String,
    val isHelpful: Boolean,
    val comment: String = "",
    val submittedAtMillis: Long
)

@Serializable
data class Article(
    val id: String,
    val companyId: String,
    val authorId: String,
    val authorName: String,
    val title: String,
    val summary: String,
    val content: String,
    val departments: List<String>,
    val tags: List<String>,
    val status: ArticleStatus,
    val approverName: String? = null,
    val rejectionReason: String? = null,
    val viewCount: Int = 0,
    val upvoteUserIds: List<String> = emptyList(),
    val downvoteUserIds: List<String> = emptyList(),
    val subscriberUserIds: List<String> = emptyList(),
    val feedback: List<ArticleFeedbackEntry> = emptyList(),
    val comments: List<ArticleComment> = emptyList(),
    val revisions: List<ArticleRevision> = emptyList(),
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val lastReviewedAtMillis: Long,
    val expiresAtMillis: Long
)

@Serializable
data class NotificationItem(
    val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val articleId: String? = null,
    val isRead: Boolean = false,
    val createdAtMillis: Long
)

@Serializable
data class ContentGapLog(
    val id: String,
    val companyId: String,
    val question: String,
    val askedByName: String,
    val createdAtMillis: Long
)

@Serializable
data class ChatSource(
    val articleId: String,
    val title: String,
    val citationNumber: Int
)

@Serializable
data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val sources: List<ChatSource> = emptyList()
)

data class ArticleTemplate(
    val key: String,
    val name: String,
    val description: String,
    val content: String
)

object ArticleTemplates {
    val ALL = listOf(
        ArticleTemplate(
            key = "policy",
            name = "Policy",
            description = "Formal policy structure with Purpose, Scope, Policy, and Procedures sections.",
            content = "## Purpose\nDescribe the purpose of this policy.\n\n## Scope\nDescribe who and what this policy applies to.\n\n## Policy\nState the policy in clear terms.\n\n## Procedures\nOutline the procedures for complying with this policy."
        ),
        ArticleTemplate(
            key = "sop",
            name = "SOP",
            description = "Standard Operating Procedure with numbered steps.",
            content = "## Overview\nBriefly describe the objective of this procedure.\n\n## Steps\n1. Step one.\n2. Step two.\n3. Step three.\n\n## Notes\nAdditional notes or exceptions."
        ),
        ArticleTemplate(
            key = "faq",
            name = "FAQ",
            description = "Question and answer format for common inquiries.",
            content = "## Frequently Asked Questions\n\nQ: Question one?\nA: Answer one.\n\nQ: Question two?\nA: Answer two."
        )
    )
}

@Serializable
data class PersistedStore(
    val companies: List<Company>,
    val users: List<User>,
    val articles: List<Article>,
    val notifications: List<NotificationItem>,
    val contentGaps: List<ContentGapLog>,
    val currentUserId: String? = null
)
