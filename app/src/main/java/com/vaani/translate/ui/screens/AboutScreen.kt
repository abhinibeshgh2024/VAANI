package com.vaani.translate.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.vaani.translate.ui.components.VaaniLogoMark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About Vaani Translate") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back")) {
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VaaniLogoMark(size = 56.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Version 1.0 • Native Android Offline Interpreter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            InfoSectionCard(
                title = "Privacy by Architecture",
                body = "Vaani Translate performs speech recognition (Vosk), text translation (ML Kit On-Device), OCR text extraction (ML Kit Text Recognition v2), and voice synthesis (offline Android TTS) locally on your device. No user accounts, no cloud translation APIs, no microphone uploads, no ads, and no analytics trackers."
            )

            InfoSectionCard(
                title = "Translation Engine & Limitations",
                body = "On-device text translation uses Google ML Kit Translation via RemoteModelManager. Non-English language pairs (for example, Hindi to French or Gujarati to Telugu) use English as an intermediate pivot model on-device. Machine translation is helpful for everyday communication and travel, but is not equivalent to a professional human translator."
            )

            InfoSectionCard(
                title = "Speech Recognition & Voices",
                body = "Live offline speech recognition uses Vosk Android (Apache 2.0) with verified official small acoustic models from alphacephei.com/vosk/models. Languages without an official verified small model are transparently marked unavailable instead of silently falling back to online speech services. Speech output strictly prefers non-network voices installed in Android System TTS."
            )

            InfoSectionCard(
                title = "On-Device OCR Scripts",
                body = "Camera and gallery text extraction bundle Latin, Devanagari (Hindi, Marathi, Nepali, Sanskrit, Konkani, Bodo, Dogri), Chinese, Japanese, and Korean scripts directly in the app. Other scripts are clearly flagged as unavailable rather than uploading images to a server."
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun InfoSectionCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
