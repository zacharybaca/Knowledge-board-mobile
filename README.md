# MyKnowledgeBoard (Android)

**Knowledge. Within Reach.**

A native Android (Kotlin & Jetpack Compose) port of the multi-tenant internal knowledge base platform **MyKnowledgeBoard**.

## Features
- **Multi-Tenant Auth & Workspaces:** Sign in, employee registration, workspace creation, and quick role switching (Admin, Manager, Employee).
- **Employee & Manager Dashboards:** Pinned articles, recently published guides, personal submissions, onboarding checklist, notifications bell, and Manager Approval Queue with bulk approve/reject and top-viewed analytics.
- **Knowledge Base Search:** Weighted search across titles, tags, and content with department and tag filters.
- **Interactive Articles:** Structured reader with embedded Quick Proration Calculator (`[Widget:Proration]`), fillable `[Template_Variables]` with copy-to-clipboard, voting & helpfulness feedback, subscriptions, `@mention` comments, and revision history rollback.
- **Article Editor & Review:** Policy/SOP/FAQ templates, multi-department targeting, writing helpers, auto-generated summary & tags, duplicate detection, and dedicated manager review with rejection feedback.
- **Governance & Analytics:** Content Freshness tracking with one-tap 180-day certification, Content Gap Analysis from unanswered assistant queries, User Management, and Workspace Management.
- **MyKnowledge Assistant:** Floating conversational Q&A assistant that retrieves answers from approved workspace articles with clickable `[Source]` citations and logs knowledge gaps automatically.

## Tech Stack
- Kotlin, Jetpack Compose, Material Design 3
- Navigation Compose (type-safe `@Serializable` routes)
- Gradle Kotlin DSL (`compileSdk = 36`, `minSdk = 24`)
- Local persistent JSON storage via `SharedPreferences` + `kotlinx.serialization`
