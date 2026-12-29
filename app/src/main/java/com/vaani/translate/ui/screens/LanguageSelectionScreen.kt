package com.vaani.translate.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.domain.model.LanguageInfo
import com.vaani.translate.domain.model.LanguagePack
import com.vaani.translate.domain.model.ModelPackStatus
import com.vaani.translate.domain.model.ModelPackType
import com.vaani.translate.ui.components.CapabilityBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
    title: String,
    selectedCode: String,
    favouriteCodes: Set<String>,
    allPacks: List<LanguagePack>,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onToggleFavourite: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

    val packLookup = remember(allPacks) {
        allPacks.associateBy { it.id }
    }

    val filteredIndian = remember(query) {
        LanguageCatalogue.indianLanguages().filter { matches(it, query) }
    }
    val filteredIntl = remember(query) {
        LanguageCatalogue.internationalLanguages().filter { matches(it, query) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("lang_select_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search Indian & international languages") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("language_search_input")
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredIndian.isNotEmpty()) {
                    item {
                        Text(
                            text = "Indian Languages (${filteredIndian.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(filteredIndian, key = { "in_${it.code}" }) { lang ->
                        LanguageCapabilityRow(
                            lang = lang,
                            isSelected = lang.code == selectedCode,
                            isFavourite = lang.code in favouriteCodes,
                            packLookup = packLookup,
                            onSelect = { onSelect(lang.code) },
                            onToggleFav = { onToggleFavourite(lang.code) }
                        )
                    }
                }

                if (filteredIntl.isNotEmpty()) {
                    item {
                        Text(
                            text = "International (${filteredIntl.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
                        )
                    }
                    items(filteredIntl, key = { "intl_${it.code}" }) { lang ->
                        LanguageCapabilityRow(
                            lang = lang,
                            isSelected = lang.code == selectedCode,
                            isFavourite = lang.code in favouriteCodes,
                            packLookup = packLookup,
                            onSelect = { onSelect(lang.code) },
                            onToggleFav = { onToggleFavourite(lang.code) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun LanguageCapabilityRow(
    lang: LanguageInfo,
    isSelected: Boolean,
    isFavourite: Boolean,
    packLookup: Map<String, LanguagePack>,
    onSelect: () -> Unit,
    onToggleFav: () -> Unit
) {
    val trStatus = packLookup["${ModelPackType.TRANSLATION.name}:${lang.code}"]?.status
    val asrStatus = packLookup["${ModelPackType.SPEECH_RECOGNITION.name}:${lang.code}"]?.status
    val ttsStatus = packLookup["${ModelPackType.SPEECH_SYNTHESIS.name}:${lang.code}"]?.status

    val trInstalled = trStatus == ModelPackStatus.INSTALLED || trStatus == ModelPackStatus.BUNDLED
    val asrInstalled = asrStatus == ModelPackStatus.INSTALLED
    val ttsInstalled = ttsStatus == ModelPackStatus.INSTALLED

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("lang_item_${lang.code}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = lang.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${lang.code})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = lang.nativeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleFav) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(R.string.cd_toggle_favourite),
                        tint = if (isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CapabilityBadge(
                    label = if (trInstalled) "Translate ✓" else if (lang.supportsTranslation) "Translate" else "No Translate",
                    supported = lang.supportsTranslation,
                    installed = trInstalled
                )
                CapabilityBadge(
                    label = if (asrInstalled) "Speech ✓" else if (lang.supportsOfflineAsr) "Speech" else "No ASR",
                    supported = lang.supportsOfflineAsr,
                    installed = asrInstalled
                )
                CapabilityBadge(
                    label = if (ttsInstalled) "Voice ✓" else "No Voice",
                    supported = ttsInstalled,
                    installed = ttsInstalled
                )
                if (lang.supportsOcr) {
                    CapabilityBadge(label = "OCR ✓", supported = true, installed = true)
                }
            }
        }
    }
}

private fun matches(lang: LanguageInfo, query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim().lowercase()
    return lang.name.lowercase().contains(q) ||
        lang.nativeName.lowercase().contains(q) ||
        lang.code.lowercase().contains(q)
}
