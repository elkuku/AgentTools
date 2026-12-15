package com.elkuku.agenttools.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elkuku.agenttools.R
import com.elkuku.agenttools.asString
import com.elkuku.agenttools.auth.GoogleSession
import com.elkuku.agenttools.data.AgentStatEntry
import com.elkuku.agenttools.data.AppUpdate
import com.elkuku.agenttools.data.CustomMedalTier
import com.elkuku.agenttools.data.UserRole
import com.elkuku.agenttools.ui.theme.AgentToolsTheme
import com.elkuku.agenttools.uiText
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * The home page: what the app does when signed out, general information about the user's stats and
 * profile after sign-in. The stats themselves are on [StatsScreen].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: UiState,
    serverUrl: String,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenAgents: () -> Unit,
    onOpenBanners: () -> Unit,
    onImport: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLinks: () -> Unit,
    onOpenAdminAgents: () -> Unit,
    onChooseVisibility: () -> Unit,
    onDismissVisibility: () -> Unit,
    onSaveMedalScan: (List<CustomMedalTier>) -> Unit,
    onDismissMedalScan: () -> Unit,
    update: AppUpdate? = null,
    onDismissUpdate: () -> Unit = {},
) {
    var importOpen by rememberSaveable { mutableStateOf(false) }
    if (importOpen) {
        ImportDialog(
            onChoose = {
                importOpen = false
                onImport()
            },
            onDismiss = { importOpen = false },
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { AppIcon(modifier = Modifier.padding(start = 12.dp, end = 4.dp), size = 32.dp) },
                title = { Text("AgentTools", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    if (state.session == null) {
                        // The events, history and links need no sign-in, as on web
                        FeatureMenu(onOpenAgents = null, onOpenEvents = onOpenEvents, onOpenHistory = onOpenHistory, onOpenLinks = onOpenLinks)
                        TextButton(onClick = onSignIn, enabled = !state.busy) { Text(stringResource(R.string.sign_in)) }
                    } else {
                        FeatureMenu(onOpenAgents = onOpenAgents, onOpenEvents = onOpenEvents, onOpenHistory = onOpenHistory, onOpenLinks = onOpenLinks, onOpenAdminAgents = onOpenAdminAgents.takeIf { state.role == UserRole.ADMIN })
                        AccountMenu(
                            email = state.session.email,
                            role = state.role,
                            avatar = state.avatar,
                            onOpenStats = onOpenStats,
                            onOpenTimeline = onOpenTimeline,
                            onOpenBanners = onOpenBanners,
                            onImport = { importOpen = true },
                            onOpenSettings = onOpenSettings,
                            onSignOut = onSignOut,
                            enabled = !state.busy,
                        )
                    }
                },
            )
        },
    ) { padding ->
        RefreshableColumn(state, onRefresh, Modifier.padding(padding)) {
            update?.let { UpdateCard(it, onDismissUpdate) }

            if (state.askVisibility) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.choose_visibility_prompt))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onChooseVisibility) { Text(stringResource(R.string.choose)) }
                            TextButton(onClick = onDismissVisibility) { Text(stringResource(R.string.later)) }
                        }
                    }
                }
            }

            if (state.session == null) {
                // Screenshots shared before sign-in; signed in, they are reviewed on the stats screen
                state.medalScan?.let { MedalScanReview(it, known = state.medalScanKnown, onSave = onSaveMedalScan, onDismiss = onDismissMedalScan) }
                Landing(serverUrl)
            } else {
                Home(state, serverUrl, onOpenStats = onOpenStats, onOpenTimeline = onOpenTimeline, onOpenBanners = onOpenBanners, onOpenAgents = onOpenAgents, onOpenSettings = onOpenSettings)
            }
        }
    }
}

/** What can be imported, before the file picker. */
@Composable
private fun ImportDialog(onChoose: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.import_stats)) },
        text = { Text(stringResource(R.string.import_intro), modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { Button(onClick = onChoose) { Text(stringResource(R.string.import_choose_file)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A newer release of the app: download it from its release page, or not now. */
@Composable
private fun UpdateCard(update: AppUpdate, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.update_available, update.version))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { uriHandler.openUri(update.url) }) { Text(stringResource(R.string.download)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.later)) }
            }
        }
    }
}

/**
 * The scrolling content of a screen, pulled down to reload (only when signed in), below what takes a
 * while or the loading bar and the status message.
 */
@Composable
internal fun RefreshableColumn(
    state: UiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The indicator only for a reload the user pulled
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(state.busy) { if (!state.busy) pulled = false }
    PullToRefreshBox(
        isRefreshing = pulled && state.busy,
        onRefresh = {
            if (state.session != null) {
                pulled = true
                onRefresh()
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProgressAndStatus(state, showBusy = !pulled)

            content()
        }
    }
}

/** What takes a while (or a bar while [UiState.busy] with [showBusy]) and the status message. */
@Composable
internal fun ProgressAndStatus(state: UiState, showBusy: Boolean = true) {
        val progress = state.progress
        if (progress != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Text(progress.asString(), style = MaterialTheme.typography.bodyLarge)
                }
            }
        } else if (state.busy && showBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.status?.let { status ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (status.isError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(status.text.asString(), modifier = Modifier.padding(12.dp))
            }
        }
}

/** The user's role, colored like the badges of web's user list (admins stand out). */
@Composable
internal fun RoleBadge(role: UserRole) {
    val (container, content) = when (role) {
        UserRole.USER -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        UserRole.ADMIN -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(stringResource(role.label), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
    val stats = buildJsonObject {
        put("datetime", JsonPrimitive("2026-10-19 15:35:56"))
        put("nickname", JsonPrimitive("TestAgent"))
        put("faction", JsonPrimitive("Enlightened"))
        put("level", JsonPrimitive(16))
        put("ap", JsonPrimitive(243517130))
        put("explorer", JsonPrimitive(27659))
        put("trekker", JsonPrimitive(10490))
    }
    AgentToolsTheme {
        MainScreen(
            state = UiState(
                session = GoogleSession("token", "jane@example.com", "Jane"),
                role = UserRole.USER,
                entries = listOf(AgentStatEntry.fromJson(stats)),
                status = Status(uiText(R.string.agent_stats_saved), false),
            ),
            serverUrl = "https://agent-tools.example.com",
            onSignIn = {},
            onSignOut = {},
            onRefresh = {},
            onOpenSettings = {},
            onOpenStats = {},
            onOpenTimeline = {},
            onOpenAgents = {},
            onOpenBanners = {},
            onImport = {},
            onOpenEvents = {},
            onOpenHistory = {},
            onOpenLinks = {},
            onOpenAdminAgents = {},
            onChooseVisibility = {},
            onDismissVisibility = {},
            onSaveMedalScan = {},
            onDismissMedalScan = {},
        )
    }
}
