package com.auragallery.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auragallery.app.BuildConfig
import com.auragallery.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onRebuildIndex: () -> Unit,
    onOpenOss: () -> Unit,
    onOpenProUnlock: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_settings)) },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // ----- Privacy -----
            item {
                SectionHeader(stringResource(R.string.settings_section_privacy))
            }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_privacy_local_only)) },
                        supportingContent = { Text(stringResource(R.string.settings_privacy_local_only_desc)) },
                        leadingContent = { Icon(Icons.Rounded.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    )
                }
            }

            // ----- Indexing -----
            item { SectionHeader(stringResource(R.string.settings_section_indexing)) }
            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.settings_indexing_on_charging),
                    subtitle = stringResource(R.string.settings_indexing_on_charging_desc),
                    checked = state.prefs.onlyIndexWhenCharging,
                    onCheckedChange = viewModel::setOnlyCharging,
                )
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.settings_indexing_battery_saver),
                    subtitle = stringResource(R.string.settings_indexing_battery_saver_desc),
                    checked = state.prefs.batterySaverMode,
                    onCheckedChange = viewModel::setBatterySaver,
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_indexing_force_rebuild)) },
                    supportingContent = { Text(stringResource(R.string.settings_indexing_force_rebuild_desc)) },
                    leadingContent = { Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = {
                        TextButton(onClick = {
                            viewModel.rebuildIndexNow()
                            onRebuildIndex()
                        }) { Text("Rebuild") }
                    },
                    modifier = Modifier.clickable {
                        viewModel.rebuildIndexNow()
                        onRebuildIndex()
                    }
                )
            }

            // ----- Vault -----
            item { SectionHeader(stringResource(R.string.nav_settings)) }
            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.pro_feature_vault),
                    subtitle = stringResource(R.string.pro_unlock_body),
                    checked = state.prefs.vaultEnabled,
                    onCheckedChange = viewModel::setVaultEnabled,
                )
            }

            // ----- About -----
            item { SectionHeader(stringResource(R.string.settings_section_about)) }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_about_version)) },
                    supportingContent = { Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})") },
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_about_oss)) },
                    supportingContent = { Text(stringResource(R.string.settings_about_oss_desc)) },
                    modifier = Modifier.clickable { onOpenOss() }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.pro_unlock_title)) },
                    supportingContent = { Text(stringResource(R.string.pro_unlock_body)) },
                    modifier = Modifier.clickable { onOpenProUnlock() }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    )
    HorizontalDivider()
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
    )
}


