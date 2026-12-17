package app.lockjaw.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.lockjaw.data.Password

/** First launch: choose the password that will be needed to turn blocking off. */
@Composable
fun SetupScreen(onPasswordChosen: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Welcome to Lockjaw", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Choose a password. You'll need it to turn blocking off or to remove a site from your list. " +
                    "Adding sites and turning blocking on never needs it.",
            )
            Text(
                "There is no way to recover a forgotten password except uninstalling the app, which also " +
                    "deletes your list. Pick one you'll remember (or ask someone else to set it for you).",
                color = MaterialTheme.colorScheme.error,
            )
            PasswordField(password, { password = it; error = null }, "Password")
            PasswordField(repeat, { repeat = it; error = null }, "Repeat password")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = {
                error = when {
                    password.length < Password.MIN_LENGTH -> "Use at least ${Password.MIN_LENGTH} characters"
                    password != repeat -> "The passwords don't match"
                    else -> null
                }
                if (error == null) onPasswordChosen(password)
            }) { Text("Set password") }
        }
    }
}
