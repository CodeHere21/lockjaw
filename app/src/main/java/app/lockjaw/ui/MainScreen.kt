package app.lockjaw.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.lockjaw.data.Category
import app.lockjaw.data.Domains
import app.lockjaw.data.Settings
import app.lockjaw.data.Store

/** Things the screen asks the activity to do, since they need Android permissions or system screens. */
class ScreenActions(
    val turnOn: () -> Unit,
    val turnOff: () -> Unit,
    val enableUninstallProtection: () -> Unit,
    val disableUninstallProtection: () -> Unit,
    val openVpnSettings: () -> Unit,
)

/** Something that weakens blocking and so waits for the password. */
private class Pending(val reason: String, val action: () -> Unit)

@Composable
fun MainScreen(settings: Settings, running: Boolean, adminActive: Boolean, actions: ScreenActions) {
    var pending by remember { mutableStateOf<Pending?>(null) }
    var changingPassword by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<Category?>(null) }

    Scaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item { Text("Lockjaw", style = MaterialTheme.typography.headlineMedium) }

            item {
                StatusCard(
                    on = settings.blockingOn,
                    running = running,
                    onToggle = { wantOn ->
                        if (wantOn) {
                            actions.turnOn()
                        } else {
                            pending = Pending("Turn blocking off?", actions.turnOff)
                        }
                    },
                    onReconnect = actions.turnOn,
                )
            }

            item { SectionTitle("Your sites") }
            item { AddSiteRow(existing = settings.sites) }
            if (settings.sites.isEmpty()) {
                item { Text("No sites yet. Type one above, like ebay.com.", style = MaterialTheme.typography.bodyMedium) }
            }
            items(settings.sites, key = { it }) { site ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(site, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        pending = Pending("Remove $site from your list?") { Store.removeSite(site) }
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Remove $site") }
                }
            }

            item { SectionTitle("Categories") }
            items(Category.entries, key = { it.name }) { category ->
                val on = category in settings.categories
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            expanded = if (expanded == category) null else category
                        },
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(category.title)
                            Text(
                                "${category.domains.size} sites · tap to ${if (expanded == category) "hide" else "see"} them",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(checked = on, onCheckedChange = { wantOn ->
                            if (wantOn) {
                                Store.setCategory(category, true)
                            } else {
                                pending = Pending("Stop blocking ${category.title}?") {
                                    Store.setCategory(category, false)
                                }
                            }
                        })
                    }
                    if (expanded == category) {
                        Text(
                            category.domains.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            item { SectionTitle("Protection") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Uninstall protection")
                        Text(
                            "Android won't let Lockjaw be uninstalled until this is turned off here.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(checked = adminActive, onCheckedChange = { wantOn ->
                        if (wantOn) {
                            actions.enableUninstallProtection()
                        } else {
                            pending = Pending("Turn off uninstall protection?", actions.disableUninstallProtection)
                        }
                    })
                }
            }
            item {
                Column {
                    Text("Always-on VPN")
                    Text(
                        "In the next screen, tap the gear next to Lockjaw and turn on \"Always-on VPN\" and " +
                            "\"Block connections without VPN\". Lockjaw then restarts by itself if it's stopped.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = actions.openVpnSettings) { Text("Open VPN settings") }
                }
            }
            item { OutlinedButton(onClick = { changingPassword = true }) { Text("Change password") } }

            item { SectionTitle("If a blocked site still opens") }
            item {
                Text(
                    "• Chrome: Settings > Privacy and security > Use secure DNS: turn it off.\n" +
                        "• Android: Settings > Network & internet > Private DNS: set it to Off or Automatic.\n" +
                        "• Close and reopen the browser, since it may remember the site for a minute.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }

    pending?.let { p ->
        ConfirmWithPasswordDialog(
            reason = p.reason,
            onDismiss = { pending = null },
            onConfirmed = {
                p.action()
                pending = null
            },
        )
    }
    if (changingPassword) ChangePasswordDialog(onDismiss = { changingPassword = false })
}

@Composable
private fun StatusCard(on: Boolean, running: Boolean, onToggle: (Boolean) -> Unit, onReconnect: () -> Unit) {
    val colors = if (on) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(colors = colors, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (on) "Blocking is ON" else "Blocking is OFF",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (on) "Sites on your list won't open." else "Nothing is blocked right now.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(checked = on, onCheckedChange = onToggle)
            }
            if (on && !running) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Blocking is on but disconnected (another VPN may have taken over, or it was stopped " +
                        "in Android settings).",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = onReconnect) { Text("Reconnect") }
            }
        }
    }
}

@Composable
private fun AddSiteRow(existing: List<String>) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    fun add() {
        val domain = Domains.normalize(text)
        error = when {
            domain == null -> "That doesn't look like a website"
            domain in existing -> "$domain is already on your list"
            else -> null
        }
        if (domain != null && error == null) {
            Store.addSite(domain)
            text = ""
        }
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; error = null },
                label = { Text("Website, e.g. ebay.com") },
                singleLine = true,
                isError = error != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = ::add, enabled = text.isNotBlank()) { Text("Add") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Column {
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
