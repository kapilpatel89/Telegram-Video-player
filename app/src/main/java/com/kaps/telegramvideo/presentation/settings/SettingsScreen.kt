package com.kaps.telegramvideo.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.kaps.telegramvideo.domain.model.SourceItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var input by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("Video Sources", style = MaterialTheme.typography.titleLarge)
            Text(
                "Add channels, groups or bots to your feed via username (e.g., @durov) or link (e.g., https://t.me/telegram).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            // Add Source Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Channel link, @username, or ID") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        viewModel.addSource(input)
                        input = ""
                    },
                    enabled = input.isNotBlank() && !uiState.isResolving
                ) {
                    if (uiState.isResolving) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Add")
                    }
                }
            }

            if (!uiState.resolveError.isNullOrBlank()) {
                Text(
                    text = uiState.resolveError ?: "Error finding source",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // List of sources
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.sources, key = { it.chatId }) { source ->
                    SourceListItem(
                        source = source,
                        onRemove = { viewModel.removeSource(source.chatId) }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            OutlinedButton(
                onClick = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(if (uiState.isLoggingOut) "Logging out..." else "Log Out")
            }
        }
    }
}

@Composable
fun SourceListItem(source: SourceItem, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Future placeholder for Coil to load photoPath if needed
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .padding(end = 12.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = androidx.compose.foundation.shape.CircleShape
                    )
            ) {
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(source.title, style = MaterialTheme.typography.titleMedium)
                if (source.username != null) {
                    Text("@${source.username} • ${source.type}", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(source.type.capitalize(), style = MaterialTheme.typography.bodySmall)
                }
                if (source.memberCount > 0) {
                    Text("${source.memberCount} subscribers", style = MaterialTheme.typography.labelSmall)
                }
            }
            
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove Source",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
