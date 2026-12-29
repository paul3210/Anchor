package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.auth.AnchorAuthManager
import com.example.monetization.findActivity
import com.example.ui.components.AnchorCard
import com.example.ui.theme.AnchorTheme
import kotlinx.coroutines.launch

@Composable
fun GoogleAccountCard(onShowBanner: (String) -> Unit) {
    val context = LocalContext.current
    val auth = remember { AnchorAuthManager(context) }
    val account by auth.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    AnchorCard(contentPadding = PaddingValues(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val current = account
            if (current == null) {
                Text(
                    text = "Google Account",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Optional. Your progress stays on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = current.avatarUrl,
                        contentDescription = "Google profile photo",
                        modifier = Modifier.size(44.dp).clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = current.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = current.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                }
            }
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    val activity = context.findActivity() ?: return@OutlinedButton
                    busy = true
                    scope.launch {
                        if (account == null) {
                            auth.signIn(activity)
                                .onSuccess { onShowBanner("Signed in as ${it.email}") }
                                .onFailure { onShowBanner(it.message ?: "Google Sign-In failed.") }
                        } else {
                            auth.signOut()
                            onShowBanner("Signed out. Local progress kept.")
                        }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("google_sign_in_button"),
            ) {
                Text(if (account == null) "Sign in with Google" else "Sign out")
            }
        }
    }
}
