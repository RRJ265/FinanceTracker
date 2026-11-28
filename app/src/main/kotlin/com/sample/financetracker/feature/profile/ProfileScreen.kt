package com.sample.financetracker.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sample.financetracker.core.designsystem.component.ErrorView
import com.sample.financetracker.core.designsystem.component.FinanceCard
import com.sample.financetracker.core.designsystem.component.FinanceTopBar
import com.sample.financetracker.core.designsystem.component.LoadingView
import com.sample.financetracker.core.designsystem.theme.Fixed
import com.sample.financetracker.core.ui.CollectMessages
import com.sample.financetracker.domain.model.ThemeMode

@Composable
fun ProfileScreen(snackbarHostState: SnackbarHostState, viewModel: ProfileViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    CollectMessages(viewModel.messages, snackbarHostState)

    Column(modifier = Modifier.fillMaxSize()) {
        FinanceTopBar("Profile", state.name)
        when {
            state.isLoading -> LoadingView()
            state.error != null -> ErrorView(state.error.orEmpty(), viewModel::retry)
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                ProfileCard(state, onEdit = { editing = true })
                ThemeCard(state.themeMode, viewModel::selectTheme)
            }
        }
    }

    if (editing) {
        ProfileEditSheet(
            initialName = state.name,
            initialEmail = state.email,
            viewModel = viewModel,
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun ProfileCard(state: ProfileUiState, onEdit: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FinanceCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier.size(72.dp).clip(CircleShape).background(Fixed.primaryFixed),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    state.name.firstOrNull()?.uppercase().orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Fixed.onPrimaryFixed,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(state.name, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    state.email.ifEmpty { "Add your email" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onEdit,
                colors = IconButtonDefaults.iconButtonColors(containerColor = scheme.surfaceContainer),
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit profile", tint = scheme.onSurface)
            }
        }
    }
}

@Composable
private fun ThemeCard(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("APP PREFERENCES", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
        FinanceCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = scheme.onSurface)
                    Text("Theme", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    when (selected) {
                        ThemeMode.System -> "Following system"
                        ThemeMode.Light -> "Light Mode Active"
                        ThemeMode.Dark -> "Dark Mode Active"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                )
            }
            Row(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(scheme.surfaceContainer)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeOption("System", Icons.Outlined.SettingsSuggest, selected == ThemeMode.System, Modifier.weight(1f)) { onSelect(ThemeMode.System) }
                ThemeOption("Light", Icons.Filled.LightMode, selected == ThemeMode.Light, Modifier.weight(1f)) { onSelect(ThemeMode.Light) }
                ThemeOption("Dark", Icons.Filled.DarkMode, selected == ThemeMode.Dark, Modifier.weight(1f)) { onSelect(ThemeMode.Dark) }
            }
        }
    }
}

@Composable
private fun ThemeOption(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) scheme.surfaceContainerLowest else scheme.surfaceContainer,
        contentColor = if (selected) scheme.primary else scheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
