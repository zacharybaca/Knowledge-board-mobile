package com.myknowledgeboard.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.myknowledgeboard.ui.components.BrandLogoMark
import com.myknowledgeboard.ui.screens.AdminHubScreen
import com.myknowledgeboard.ui.screens.ArticleDetailScreen
import com.myknowledgeboard.ui.screens.ArticleEditorScreen
import com.myknowledgeboard.ui.screens.ArticleReviewScreen
import com.myknowledgeboard.ui.screens.AuthScreen
import com.myknowledgeboard.ui.screens.ChatbotBottomSheet
import com.myknowledgeboard.ui.screens.DashboardScreen
import com.myknowledgeboard.ui.screens.ProfileSettingsScreen
import com.myknowledgeboard.ui.screens.SearchScreen
import com.myknowledgeboard.viewmodel.KnowledgeViewModel
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data class SearchRoute(val initialQuery: String = "")

@Serializable
data object AdminHubRoute

@Serializable
data object ProfileRoute

@Serializable
data class ArticleDetailRoute(val articleId: String)

@Serializable
data class ArticleEditorRoute(val articleId: String? = null)

@Serializable
data class ArticleReviewRoute(val articleId: String)

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun MyKnowledgeBoardApp(viewModel: KnowledgeViewModel) {
    val store by viewModel.store.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showChatbot by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val currentUser = viewModel.currentUser(store)
    if (currentUser == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AuthScreen(
                    companies = store.companies,
                    demoUsers = store.users,
                    onLogin = viewModel::login,
                    onQuickSignIn = viewModel::quickSignIn,
                    onRegisterUser = viewModel::registerUser,
                    onRegisterCompany = viewModel::registerCompany
                )
            }
        }
        return
    }

    val currentCompany = viewModel.currentCompany(store)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val topLevelDestinations = remember(currentUser.isManagerOrAdmin) {
        buildList {
            add(TopLevelDestination(DashboardRoute, "Home", Icons.Outlined.Dashboard, "nav_home"))
            add(TopLevelDestination(SearchRoute(), "Search", Icons.Outlined.Search, "nav_search"))
            if (currentUser.isManagerOrAdmin) {
                add(TopLevelDestination(AdminHubRoute, "Admin", Icons.Outlined.AdminPanelSettings, "nav_admin"))
            }
            add(TopLevelDestination(ProfileRoute, "Profile", Icons.Outlined.Person, "nav_profile"))
        }
    }

    val isTopLevelRoute = currentDestination == null ||
        currentDestination.hasRoute<DashboardRoute>() ||
        currentDestination.hasRoute<SearchRoute>() ||
        currentDestination.hasRoute<AdminHubRoute>() ||
        currentDestination.hasRoute<ProfileRoute>()

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(DashboardRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && isTopLevelRoute) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    BrandLogoMark(size = 36.dp)
                    Spacer(modifier = Modifier.padding(top = 12.dp))
                    topLevelDestinations.forEach { dest ->
                        val selected = when (dest.route) {
                            is DashboardRoute -> currentDestination?.hasRoute<DashboardRoute>() == true
                            is SearchRoute -> currentDestination?.hasRoute<SearchRoute>() == true
                            is AdminHubRoute -> currentDestination?.hasRoute<AdminHubRoute>() == true
                            is ProfileRoute -> currentDestination?.hasRoute<ProfileRoute>() == true
                            else -> false
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && isTopLevelRoute) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            topLevelDestinations.forEach { dest ->
                                val selected = when (dest.route) {
                                    is DashboardRoute -> currentDestination?.hasRoute<DashboardRoute>() == true
                                    is SearchRoute -> currentDestination?.hasRoute<SearchRoute>() == true
                                    is AdminHubRoute -> currentDestination?.hasRoute<AdminHubRoute>() == true
                                    is ProfileRoute -> currentDestination?.hasRoute<ProfileRoute>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (isTopLevelRoute) {
                        FloatingActionButton(
                            onClick = { showChatbot = true },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("assistant_fab")
                        ) {
                            BrandLogoMark(size = 36.dp)
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 900.dp)
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                user = currentUser,
                                company = currentCompany,
                                pinnedArticles = viewModel.pinnedArticles(store),
                                recentArticles = viewModel.accessibleApprovedArticles(store),
                                mySubmissions = viewModel.mySubmissions(store),
                                pendingArticles = viewModel.pendingArticles(store),
                                notifications = viewModel.notificationsForCurrentUser(store),
                                onSearchSubmit = { q ->
                                    navController.navigate(SearchRoute(initialQuery = q)) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenArticle = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onOpenReview = { id -> navController.navigate(ArticleReviewRoute(id)) },
                                onWriteArticle = { navController.navigate(ArticleEditorRoute(null)) },
                                onTogglePin = viewModel::togglePin,
                                onBulkApprove = viewModel::approveArticles,
                                onBulkReject = viewModel::rejectArticles,
                                onMarkNotificationsRead = viewModel::markNotificationsRead
                            )
                        }

                        composable<SearchRoute> { entry ->
                            val args = entry.toRoute<SearchRoute>()
                            SearchScreen(
                                initialQuery = args.initialQuery,
                                user = currentUser,
                                company = currentCompany,
                                allApprovedArticles = viewModel.accessibleApprovedArticles(store),
                                searchProvider = { query, dept, tag ->
                                    viewModel.searchArticles(query, dept, tag, store)
                                },
                                onOpenArticle = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onTogglePin = viewModel::togglePin
                            )
                        }

                        composable<AdminHubRoute> {
                            val workspaceUsers = remember(store.users, currentUser.companyId) {
                                store.users.filter { it.companyId == currentUser.companyId }
                            }
                            AdminHubScreen(
                                currentUser = currentUser,
                                currentCompany = currentCompany,
                                expiringArticlesProvider = { dept ->
                                    viewModel.expiringOrExpiredArticles(store, dept)
                                },
                                rankedGaps = viewModel.rankedContentGaps(store),
                                recentGaps = viewModel.recentContentGaps(store),
                                workspaceUsers = workspaceUsers,
                                allCompanies = store.companies,
                                onOpenArticle = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onCertifyArticle = viewModel::certifyArticle,
                                onToggleUserRole = viewModel::toggleUserRole,
                                onToggleUserSuspended = viewModel::toggleUserSuspended,
                                onToggleWorkspaceActive = viewModel::toggleWorkspaceActive
                            )
                        }

                        composable<ProfileRoute> {
                            ProfileSettingsScreen(
                                user = currentUser,
                                company = currentCompany,
                                demoUsers = store.users,
                                onUpdateProfile = viewModel::updateProfile,
                                onQuickSwitchUser = { id ->
                                    viewModel.quickSignIn(id)
                                    navController.navigate(DashboardRoute) {
                                        popUpTo(DashboardRoute) { inclusive = true }
                                    }
                                },
                                onLogout = viewModel::logout
                            )
                        }

                        composable<ArticleDetailRoute> { entry ->
                            val args = entry.toRoute<ArticleDetailRoute>()
                            val article = store.articles.firstOrNull { it.id == args.articleId }
                            val workspaceUsers = remember(store.users, currentUser.companyId) {
                                store.users.filter { it.companyId == currentUser.companyId }
                            }
                            val related = remember(article, store.articles) {
                                article?.let { viewModel.relatedArticles(it, store) } ?: emptyList()
                            }
                            ArticleDetailScreen(
                                article = article,
                                user = currentUser,
                                workspaceUsers = workspaceUsers,
                                relatedArticles = related,
                                onBack = { navController.popBackStack() },
                                onRecordView = viewModel::recordArticleView,
                                onTogglePin = viewModel::togglePin,
                                onToggleSubscribe = viewModel::toggleSubscribe,
                                onVote = viewModel::voteArticle,
                                onSubmitFeedback = viewModel::submitFeedback,
                                onAddComment = viewModel::addComment,
                                onEditArticle = { id -> navController.navigate(ArticleEditorRoute(id)) },
                                onDeleteArticle = viewModel::deleteArticle,
                                onRollbackRevision = viewModel::rollbackRevision,
                                onCertifyArticle = viewModel::certifyArticle,
                                onOpenArticle = { id -> navController.navigate(ArticleDetailRoute(id)) },
                                onCopySuccess = viewModel::showToast
                            )
                        }

                        composable<ArticleEditorRoute> { entry ->
                            val args = entry.toRoute<ArticleEditorRoute>()
                            val existing = args.articleId?.let { id ->
                                store.articles.firstOrNull { it.id == id }
                            }
                            ArticleEditorScreen(
                                existingArticle = existing,
                                user = currentUser,
                                company = currentCompany,
                                onBack = { navController.popBackStack() },
                                onFindDuplicates = viewModel::findPotentialDuplicates,
                                onEnhanceDraft = viewModel::enhanceDraft,
                                onGenerateSummaryAndTags = viewModel::generateSummaryAndTags,
                                onSave = { existingId, title, summary, content, departments, tags ->
                                    val saved = viewModel.saveArticle(
                                        existingId, title, summary, content, departments, tags
                                    )
                                    if (saved != null) {
                                        navController.navigate(ArticleDetailRoute(saved.id)) {
                                            popUpTo(ArticleEditorRoute(existingId)) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        composable<ArticleReviewRoute> { entry ->
                            val args = entry.toRoute<ArticleReviewRoute>()
                            val article = store.articles.firstOrNull { it.id == args.articleId }
                            ArticleReviewScreen(
                                article = article,
                                onBack = { navController.popBackStack() },
                                onApprove = { id -> viewModel.approveArticles(listOf(id)) },
                                onReject = { id, reason -> viewModel.rejectArticles(listOf(id), reason) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showChatbot) {
        ChatbotBottomSheet(
            messages = chatMessages,
            onSendQuestion = viewModel::askAssistant,
            onOpenArticle = { id -> navController.navigate(ArticleDetailRoute(id)) },
            onDismiss = { showChatbot = false }
        )
    }
}
