package com.myknowledgeboard.data

object SeedData {
    private const val DAY_MS = 86_400_000L

    fun createInitialStore(now: Long = System.currentTimeMillis()): PersistedStore {
        val companyPrimary = Company(
            id = "comp_fullstack",
            name = "FullStack Operations",
            emailDomain = "fullstackbyzach.tech",
            isActive = true,
            departments = DepartmentCatalog.ALL
        )
        val companySecondary = Company(
            id = "comp_seedcorp",
            name = "Apex Workspace",
            emailDomain = "apexwork.example",
            isActive = true,
            departments = listOf(
                "Customer Service",
                "Tech Support",
                "Human Resources",
                "Engineering",
                "Operations",
                "Finance"
            )
        )

        val adminUser = User(
            id = "user_admin",
            companyId = companyPrimary.id,
            firstName = "Zach",
            lastName = "Admin",
            email = "admin@fullstackbyzach.tech",
            password = "testing",
            roles = listOf(UserRole.Admin, UserRole.Manager, UserRole.Employee),
            departments = DepartmentCatalog.ALL,
            favoriteArticleIds = listOf("art_1", "art_5"),
            onboarding = OnboardingProgress(joinedWorkspace = true, readArticle = true, submittedArticle = true)
        )
        val managerUser = User(
            id = "user_manager",
            companyId = companyPrimary.id,
            firstName = "Melissa",
            lastName = "Bowerson",
            email = "mbowerson@fullstackbyzach.tech",
            password = "testing",
            roles = listOf(UserRole.Manager, UserRole.Employee),
            departments = listOf("Customer Service", "Tech Support", "Human Resources", "Operations"),
            favoriteArticleIds = listOf("art_2"),
            onboarding = OnboardingProgress(joinedWorkspace = true, readArticle = true, submittedArticle = false)
        )
        val employeeUser = User(
            id = "user_employee",
            companyId = companyPrimary.id,
            firstName = "Efrain",
            lastName = "Chavez",
            email = "echavez@fullstackbyzach.tech",
            password = "testing",
            roles = listOf(UserRole.Employee),
            departments = listOf("Customer Service", "Tech Support", "Human Resources", "Engineering", "Finance"),
            favoriteArticleIds = listOf("art_1"),
            onboarding = OnboardingProgress(joinedWorkspace = true, readArticle = false, submittedArticle = false)
        )
        val extraEmployees = listOf(
            User(
                id = "user_avery",
                companyId = companyPrimary.id,
                firstName = "Avery",
                lastName = "Schoof",
                email = "aschoof@fullstackbyzach.tech",
                password = "testing",
                roles = listOf(UserRole.Employee),
                departments = listOf("Sales", "Marketing")
            ),
            User(
                id = "user_isabelle",
                companyId = companyPrimary.id,
                firstName = "Isabelle",
                lastName = "Voltz",
                email = "ivoltz@fullstackbyzach.tech",
                password = "testing",
                roles = listOf(UserRole.Employee),
                departments = listOf("Engineering", "Product")
            ),
            User(
                id = "user_daniel",
                companyId = companyPrimary.id,
                firstName = "Daniel",
                lastName = "Cigan",
                email = "dcigan@fullstackbyzach.tech",
                password = "testing",
                roles = listOf(UserRole.Employee),
                departments = listOf("Finance", "Legal")
            )
        )

        val articles = listOf(
            Article(
                id = "art_1",
                companyId = companyPrimary.id,
                authorId = adminUser.id,
                authorName = adminUser.fullName,
                title = "Refund, Return & Billing Proration Policy",
                summary = "Quick reference covering refund eligibility windows, customer response templates, and live proration calculation.",
                content = """
                    ## Eligibility
                    - Physical products: 30-day return window from delivery date.
                    - Digital products: Non-refundable after download unless defective.
                    - Subscription services: Pro-rated refund within 7 days of billing cycle start.

                    ## Live Proration Tool
                    Use the interactive calculator below when adjusting mid-cycle customer invoices:
                    [Widget:Proration]

                    ## Customer Confirmation Template
                    Hello [Customer_Name], your request for ticket #[Ticket_Number] has been processed. Your adjusted credit will appear within 3-5 business days on your original payment method.

                    ## Exceptions
                    Clearance items, customized products, and gift cards are non-refundable. Escalate edge cases to your manager.
                """.trimIndent(),
                departments = listOf("Customer Service", "Finance"),
                tags = listOf("refunds", "returns", "policy", "billing", "proration"),
                status = ArticleStatus.Approved,
                approverName = adminUser.fullName,
                viewCount = 148,
                upvoteUserIds = listOf(managerUser.id, employeeUser.id),
                comments = listOf(
                    ArticleComment(
                        id = "cmt_1",
                        userId = managerUser.id,
                        authorName = managerUser.fullName,
                        message = "@Efrain make sure to double-check the 30-day cycle selector for enterprise accounts.",
                        createdAtMillis = now - 2 * DAY_MS
                    )
                ),
                revisions = listOf(
                    ArticleRevision(
                        id = "rev_1",
                        title = "Refund and Return Policy",
                        content = "## Eligibility\n- Physical products: 30-day return window.\n- Digital products: Non-refundable after download.",
                        summary = "Initial refund policy draft.",
                        tags = listOf("refunds", "policy"),
                        departments = listOf("Customer Service"),
                        updatedByName = adminUser.fullName,
                        createdAtMillis = now - 60 * DAY_MS
                    )
                ),
                createdAtMillis = now - 45 * DAY_MS,
                updatedAtMillis = now - 10 * DAY_MS,
                lastReviewedAtMillis = now - 10 * DAY_MS,
                expiresAtMillis = now + 170 * DAY_MS
            ),
            Article(
                id = "art_2",
                companyId = companyPrimary.id,
                authorId = managerUser.id,
                authorName = managerUser.fullName,
                title = "How to Handle an Escalated Customer Complaint",
                summary = "Step-by-step guide for de-escalating difficult customer interactions and reaching a satisfactory resolution.",
                content = """
                    ## Overview
                    Escalated complaints require a calm, empathetic approach. This guide walks through the standard procedure for customers who have already spoken with a first-tier representative.

                    ## Step 1 – Acknowledge the Frustration
                    Validate the customer's feelings before explaining policy. Use phrases like "I completely understand why this is frustrating."

                    ## Step 2 – Review the History
                    Review all prior notes in the CRM. Never ask the customer to repeat information they already provided.

                    ## Step 3 – Offer a Concrete Resolution
                    Provide a specific fix, timeline, or credit where policy allows.

                    ## Step 4 – Follow Up
                    Send a follow-up email within 24 hours confirming the resolution and next steps.
                """.trimIndent(),
                departments = listOf("Customer Service"),
                tags = listOf("escalation", "complaints", "CRM", "customer satisfaction"),
                status = ArticleStatus.Approved,
                approverName = adminUser.fullName,
                viewCount = 112,
                upvoteUserIds = listOf(adminUser.id),
                createdAtMillis = now - 175 * DAY_MS,
                updatedAtMillis = now - 175 * DAY_MS,
                lastReviewedAtMillis = now - 175 * DAY_MS,
                expiresAtMillis = now + 5 * DAY_MS
            ),
            Article(
                id = "art_3",
                companyId = companyPrimary.id,
                authorId = adminUser.id,
                authorName = adminUser.fullName,
                title = "Diagnosing Network Connectivity Issues",
                summary = "Systematic troubleshooting workflow for diagnosing and resolving end-user network problems.",
                content = """
                    ## Initial Triage
                    Determine scope first: is the issue limited to one device, one office, or company-wide?

                    ## Step 1 – Verify Physical Layer
                    Confirm cables are seated, port LEDs are active, and Wi-Fi is enabled.

                    ## Step 2 – Test IP Configuration
                    Run `ipconfig /all` (Windows) or `ip addr` (Linux/macOS). If the IP shows `169.254.x.x`, DHCP is unreachable.

                    ## Step 3 – Ping the Gateway
                    Ping the default gateway. Failure indicates a local network issue; success with external failure points to routing or ISP.

                    ## Step 4 – DNS Check
                    Run `nslookup google.com`. If resolution fails, test against `8.8.8.8` to isolate DNS.
                """.trimIndent(),
                departments = listOf("Tech Support", "Engineering"),
                tags = listOf("networking", "troubleshooting", "DNS", "DHCP"),
                status = ArticleStatus.Approved,
                approverName = adminUser.fullName,
                viewCount = 96,
                createdAtMillis = now - 195 * DAY_MS,
                updatedAtMillis = now - 195 * DAY_MS,
                lastReviewedAtMillis = now - 195 * DAY_MS,
                expiresAtMillis = now - 15 * DAY_MS
            ),
            Article(
                id = "art_4",
                companyId = companyPrimary.id,
                authorId = adminUser.id,
                authorName = adminUser.fullName,
                title = "Paid Time Off (PTO) Policy",
                summary = "Summary of PTO accrual rates, request timelines, carryover limits, and separation payout rules.",
                content = """
                    ## Accrual Rates
                    - 0–2 years of service: 3.08 hours per pay period
                    - 2–5 years of service: 4.62 hours per pay period
                    - 5+ years of service: 6.15 hours per pay period

                    ## Requesting Time Off
                    Submit PTO requests in the HR portal at least 5 business days in advance for planned absences. Urgent requests should be communicated directly to your manager as early as possible.

                    ## Carryover
                    Employees may carry over a maximum of 40 hours (one week) of unused PTO into the next calendar year. Unused hours above this cap expire on December 31.

                    ## Separation Payout
                    Accrued, unused PTO up to the carryover cap is paid out upon voluntary resignation in good standing.
                """.trimIndent(),
                departments = listOf("Human Resources", "Operations"),
                tags = listOf("PTO", "time off", "leave policy", "benefits"),
                status = ArticleStatus.Approved,
                approverName = adminUser.fullName,
                viewCount = 204,
                upvoteUserIds = listOf(employeeUser.id, managerUser.id, adminUser.id),
                createdAtMillis = now - 40 * DAY_MS,
                updatedAtMillis = now - 20 * DAY_MS,
                lastReviewedAtMillis = now - 20 * DAY_MS,
                expiresAtMillis = now + 160 * DAY_MS
            ),
            Article(
                id = "art_5",
                companyId = companyPrimary.id,
                authorId = extraEmployees[1].id,
                authorName = extraEmployees[1].fullName,
                title = "Incident Response Runbook",
                summary = "How to detect, communicate, and resolve production incidents with minimal customer impact.",
                content = """
                    ## Severity Levels
                    - SEV-1: Complete outage or data loss — Immediate (24/7) response
                    - SEV-2: Degraded performance for majority of users — 30 min response
                    - SEV-3: Minor feature unavailable with workaround — 4 hour response

                    ## Response Steps
                    1. Declare: Open an incident channel and assign an Incident Commander.
                    2. Communicate: Post an initial status update within 15 minutes of detection.
                    3. Diagnose: Check dashboards, logs, and recent deployments for root cause.
                    4. Mitigate: Roll back or patch to restore service quickly.
                    5. Post-Mortem: Complete a blameless post-mortem within 5 business days.
                """.trimIndent(),
                departments = listOf("Engineering", "Tech Support"),
                tags = listOf("incident response", "runbook", "SRE", "on-call"),
                status = ArticleStatus.Approved,
                approverName = adminUser.fullName,
                viewCount = 131,
                createdAtMillis = now - 168 * DAY_MS,
                updatedAtMillis = now - 168 * DAY_MS,
                lastReviewedAtMillis = now - 168 * DAY_MS,
                expiresAtMillis = now + 12 * DAY_MS
            ),
            Article(
                id = "art_6",
                companyId = companyPrimary.id,
                authorId = extraEmployees[2].id,
                authorName = extraEmployees[2].fullName,
                title = "Expense Reimbursement Policy",
                summary = "Eligible business expenses, receipt requirements, submission deadlines, and payout schedules.",
                content = """
                    ## Eligible Expenses
                    - Business travel: flights, hotels, and ground transportation within policy limits.
                    - Client meals: up to $75/person with prior manager approval.
                    - Home office equipment: pre-approval required above $200.
                    - Professional development: courses, books, and conferences with pre-approval.

                    ## Required Documentation
                    Original itemized receipts are mandatory. Credit card statements alone are not accepted.

                    ## Submission & Payout
                    1. Submit within 30 days of incurring the expense.
                    2. Manager approves; Finance reviews within 5 business days.
                    3. Reimbursed via direct deposit on the next payroll cycle.
                """.trimIndent(),
                departments = listOf("Finance", "Human Resources"),
                tags = listOf("expenses", "reimbursement", "travel policy", "finance"),
                status = ArticleStatus.Approved,
                approverName = adminUser.fullName,
                viewCount = 89,
                createdAtMillis = now - 30 * DAY_MS,
                updatedAtMillis = now - 15 * DAY_MS,
                lastReviewedAtMillis = now - 15 * DAY_MS,
                expiresAtMillis = now + 165 * DAY_MS
            ),
            Article(
                id = "art_7",
                companyId = companyPrimary.id,
                authorId = employeeUser.id,
                authorName = employeeUser.fullName,
                title = "Password Reset Procedure for Active Directory",
                summary = "How to securely reset an AD user password and deliver temporary credentials out-of-band.",
                content = """
                    ## Pre-Requisites
                    You must hold the Help Desk Operator role in Active Directory Users and Computers (ADUC).

                    ## Steps
                    1. Open ADUC and locate the employee account.
                    2. Right-click and choose Reset Password.
                    3. Generate a 16-character temporary password in the approved vault.
                    4. Check "User must change password at next logon".
                    5. Deliver the temporary password via voice call or encrypted chat — never plain email.
                """.trimIndent(),
                departments = listOf("Tech Support"),
                tags = listOf("Active Directory", "password reset", "security", "IT"),
                status = ArticleStatus.Pending,
                viewCount = 14,
                createdAtMillis = now - 2 * DAY_MS,
                updatedAtMillis = now - 2 * DAY_MS,
                lastReviewedAtMillis = now - 2 * DAY_MS,
                expiresAtMillis = now + 178 * DAY_MS
            ),
            Article(
                id = "art_8",
                companyId = companyPrimary.id,
                authorId = extraEmployees[0].id,
                authorName = extraEmployees[0].fullName,
                title = "Sales Discovery Call Best Practices",
                summary = "Structured SPIN discovery call playbook for uncovering customer pain points.",
                content = """
                    ## Preparation
                    Research the prospect's company and recent news. Prepare 3–5 open-ended questions.

                    ## Call Structure
                    1. Introduction (5 min): Set agenda and confirm time.
                    2. Situation Questions (10 min): Map tools, team size, and workflows.
                    3. Problem Questions (10 min): Uncover pain points and impact.
                    4. Implication Questions (5 min): Build urgency around unresolved risk.
                    5. Next Steps (5 min): Agree on concrete next milestone and date.
                """.trimIndent(),
                departments = listOf("Sales", "Marketing"),
                tags = listOf("discovery", "sales process", "CRM"),
                status = ArticleStatus.Pending,
                viewCount = 9,
                createdAtMillis = now - 1 * DAY_MS,
                updatedAtMillis = now - 1 * DAY_MS,
                lastReviewedAtMillis = now - 1 * DAY_MS,
                expiresAtMillis = now + 179 * DAY_MS
            ),
            Article(
                id = "art_9",
                companyId = companyPrimary.id,
                authorId = employeeUser.id,
                authorName = employeeUser.fullName,
                title = "New Workstation Provisioning Draft",
                summary = "Checklist for unboxing, PXE imaging, and domain-joining new hire laptops.",
                content = """
                    ## Hardware Checklist
                    - Inspect laptop for shipping damage
                    - Ensure battery is above 20% before imaging
                    - Connect Ethernet to imaging VLAN port

                    ## Imaging
                    Press F12 at boot to launch PXE imaging (~25 minutes). Run `gpupdate /force` after domain join.
                """.trimIndent(),
                departments = listOf("Tech Support", "Operations"),
                tags = listOf("onboarding", "workstation", "provisioning"),
                status = ArticleStatus.Rejected,
                approverName = managerUser.fullName,
                rejectionReason = "Please add macOS FileVault enrollment steps and update the asset tagging portal URL.",
                viewCount = 6,
                createdAtMillis = now - 6 * DAY_MS,
                updatedAtMillis = now - 5 * DAY_MS,
                lastReviewedAtMillis = now - 5 * DAY_MS,
                expiresAtMillis = now + 174 * DAY_MS
            )
        )

        val notifications = listOf(
            NotificationItem(
                id = "notif_1",
                userId = adminUser.id,
                title = "Pending Approval",
                message = "Efrain Chavez submitted \"Password Reset Procedure for Active Directory\" for review.",
                articleId = "art_7",
                isRead = false,
                createdAtMillis = now - 2 * DAY_MS
            ),
            NotificationItem(
                id = "notif_2",
                userId = managerUser.id,
                title = "Article Expiring Soon",
                message = "\"How to Handle an Escalated Customer Complaint\" expires in 5 days.",
                articleId = "art_2",
                isRead = false,
                createdAtMillis = now - 1 * DAY_MS
            ),
            NotificationItem(
                id = "notif_3",
                userId = employeeUser.id,
                title = "Revisions Requested",
                message = "Melissa Bowerson requested updates on \"New Workstation Provisioning Draft\".",
                articleId = "art_9",
                isRead = false,
                createdAtMillis = now - 5 * DAY_MS
            )
        )

        val contentGaps = listOf(
            ContentGapLog(
                id = "gap_1",
                companyId = companyPrimary.id,
                question = "What is the parental leave policy for international contractors?",
                askedByName = employeeUser.fullName,
                createdAtMillis = now - 3 * DAY_MS
            ),
            ContentGapLog(
                id = "gap_2",
                companyId = companyPrimary.id,
                question = "What is the parental leave policy for international contractors?",
                askedByName = extraEmployees[0].fullName,
                createdAtMillis = now - 2 * DAY_MS
            ),
            ContentGapLog(
                id = "gap_3",
                companyId = companyPrimary.id,
                question = "How do I request a corporate VPN split-tunnel exception?",
                askedByName = extraEmployees[1].fullName,
                createdAtMillis = now - 1 * DAY_MS
            )
        )

        return PersistedStore(
            companies = listOf(companyPrimary, companySecondary),
            users = listOf(adminUser, managerUser, employeeUser) + extraEmployees,
            articles = articles,
            notifications = notifications,
            contentGaps = contentGaps,
            currentUserId = adminUser.id
        )
    }
}
