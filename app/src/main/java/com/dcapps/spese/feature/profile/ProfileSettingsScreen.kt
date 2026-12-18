package com.dcapps.spese.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import com.dcapps.spese.ui.theme.ThemeTokens
import com.dcapps.spese.ui.theme.DefaultTokens
import com.dcapps.spese.ui.theme.LightTokens
import com.dcapps.spese.ui.theme.DarkTokens
import com.dcapps.spese.ui.theme.LegacyTokens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dcapps.spese.R
import com.dcapps.spese.core.locale.LocaleManager
import com.dcapps.spese.ui.components.SpeseTopAppBar
import com.dcapps.spese.ui.theme.SpeseTheme

/** Impostazioni: selettori lingua e tema. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            SpeseTopAppBar(
                title = stringResource(R.string.profile_settings),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Lingua — sezione a righe (stile app: intestazione + chip + divisore).
            SettingsSection(title = stringResource(R.string.profile_language)) {
                val currentLang = user?.appLanguagePreference?.takeIf { it.isNotBlank() }
                    ?: LocaleManager.currentLanguage().ifBlank { LocalConfiguration.current.locales[0].language }
                SelectableChip(stringResource(R.string.profile_language_it), currentLang == "it") { viewModel.setLanguage("it") }
                SelectableChip(stringResource(R.string.profile_language_en), currentLang == "en") { viewModel.setLanguage("en") }
            }

            HorizontalDivider(color = SpeseTheme.colors.divider)

            // Tema
            SettingsSection(title = stringResource(R.string.profile_theme)) {
                val guestTheme by viewModel.guestTheme.collectAsStateWithLifecycle()
                val current = user?.appThemePreference ?: guestTheme
                listOf(
                    Triple("default", R.string.profile_theme_default, listOf(DefaultTokens)),
                    Triple("light", R.string.profile_theme_light, listOf(LightTokens)),
                    Triple("dark", R.string.profile_theme_dark, listOf(DarkTokens)),
                    Triple("legacy", R.string.profile_theme_legacy, listOf(LegacyTokens)),
                    // Automatico: metà chiaro e metà scuro, segue il sistema.
                    Triple("auto", R.string.profile_theme_auto, listOf(LightTokens, DarkTokens)),
                ).forEach { (key, label, tokens) ->
                    ThemeTile(stringResource(label), tokens, current == key) { viewModel.setTheme(key) }
                }
            }

            HorizontalDivider(color = SpeseTheme.colors.divider)

            // Sincronizzazione — flag per mostrare/nascondere il badge "in attesa" sulle righe.
            val showPending by viewModel.showPendingSyncBadges.collectAsStateWithLifecycle()
            SwitchRow(
                title = stringResource(R.string.profile_sync_badges),
                subtitle = stringResource(R.string.profile_sync_badges_desc),
                checked = showPending,
                onCheckedChange = { viewModel.setShowPendingSyncBadges(it) },
            )
        }
    }
}

/** Scelta del tema: una miniatura con i colori veri (sfondo, card, primario) e il nome sotto. */
@Composable
private fun ThemeTile(label: String, tokens: List<ThemeTokens>, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(96.dp)
            .padding(bottom = 8.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(14.dp),
                ),
        ) {
            tokens.forEach { t ->
                Column(
                    Modifier.weight(1f).fillMaxHeight().background(t.bgPage).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(28.dp).background(t.bgCard, RoundedCornerShape(6.dp)))
                    Box(Modifier.fillMaxWidth(0.7f).height(14.dp).background(t.brand, RoundedCornerShape(7.dp)))
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Riga impostazioni con titolo/descrizione a sinistra e interruttore a destra. */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Sezione impostazioni: intestazione + contenuto a chip (FlowRow), coerente con lo stile app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSection(title: String, content: @Composable FlowRowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}
