package com.sentinel.device

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class SecurityCheck(
    val title: String,
    val detail: String,
    val passed: Boolean?,
    val recommendation: String
)

class MainActivity : ComponentActivity() {
    private var checks by mutableStateOf<List<SecurityCheck>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checks = readLocalChecks(this)

        setContent {
            MaterialTheme {
                SentinelDashboard(
                    checks = checks,
                    openSettings = { action -> launchSettings(action) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checks = readLocalChecks(this)
    }

    private fun launchSettings(action: String) {
        runCatching {
            startActivity(Intent(action))
        }.onFailure {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}

private fun readLocalChecks(context: Context): List<SecurityCheck> {
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    val devicePolicy = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    val hasSecureLock = keyguard.isDeviceSecure

    val encryptionStatus = runCatching {
        devicePolicy.storageEncryptionStatus
    }.getOrNull()

    val encryptionActive = when (encryptionStatus) {
        DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE,
        DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER -> true
        DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE -> false
        else -> null
    }

    val usbDebuggingEnabled = runCatching {
        Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.ADB_ENABLED,
            0
        ) == 1
    }.getOrNull()

    val securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty()
    val hasTestKeys = Build.TAGS?.contains("test-keys") == true

    return listOf(
        SecurityCheck(
            title = "Screen lock",
            detail = if (hasSecureLock) {
                "Android reports a secure screen lock is configured."
            } else {
                "Android does not report a secure PIN, password, or pattern."
            },
            passed = hasSecureLock,
            recommendation = "Set a strong PIN or password in Android Security settings."
        ),
        SecurityCheck(
            title = "Storage encryption",
            detail = when (encryptionActive) {
                true -> "Android reports storage encryption is active."
                false -> "Android reports that storage encryption is not active."
                null -> "Android did not provide a conclusive encryption status to this app."
            },
            passed = encryptionActive,
            recommendation = "Check your device's Security settings or manufacturer documentation."
        ),
        SecurityCheck(
            title = "USB debugging",
            detail = when (usbDebuggingEnabled) {
                true -> "USB debugging appears to be enabled."
                false -> "USB debugging appears to be off."
                null -> "The debugging setting could not be read by this app."
            },
            passed = usbDebuggingEnabled?.not(),
            recommendation = "Turn off USB debugging in Developer options unless you actively need it."
        ),
        SecurityCheck(
            title = "Android security patch",
            detail = if (securityPatch.isNotBlank()) {
                "Android reports security patch level $securityPatch. Compare this date with the latest update offered by your device manufacturer."
            } else {
                "Android did not expose a security patch date."
            },
            passed = null,
            recommendation = "Open System settings and install all available security updates."
        ),
        SecurityCheck(
            title = "Build tag signal",
            detail = if (hasTestKeys) {
                "The system build includes test-keys. This deserves review, but is not proof of compromise."
            } else {
                "No test-keys tag was detected. This is only a weak signal, not an integrity check."
            },
            passed = if (hasTestKeys) false else null,
            recommendation = "Use official manufacturer software. This app cannot verify bootloader state or Android Verified Boot."
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun SentinelDashboard(
    checks: List<SecurityCheck>,
    openSettings: (String) -> Unit
) {
    val passingChecks = checks.count { it.passed == true }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Sentinel Security") })
        }
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Device security overview",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            "$passingChecks of " + checks.size + " checks currently pass",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "These checks are indicators, not a malware scan or a guarantee of safety.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            items(checks) { check ->
                SecurityCheckCard(check)
            }

            item {
                Text(
                    "Review Android settings",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "These buttons open Android settings. Review each setting and choose any changes yourself.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            item {
                SettingsButton("Security settings", Settings.ACTION_SECURITY_SETTINGS, openSettings)
            }
            item {
                SettingsButton("Privacy settings", Settings.ACTION_PRIVACY_SETTINGS, openSettings)
            }
            item {
                SettingsButton(
                    "Installed apps and permissions",
                    Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,
                    openSettings
                )
            }
            item {
                SettingsButton("System settings and updates", Settings.ACTION_SETTINGS, openSettings)
            }

            item {
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Recommended habits",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("• Keep Android and apps updated.")
                        Text("• Use a unique, strong screen-lock PIN or password.")
                        Text("• Keep Google Play Protect enabled in Google Play.")
                        Text("• Review app permissions and remove apps you do not recognize.")
                        Text("• Turn off Developer options and USB debugging when not needed.")
                        Text("• Avoid untrusted APK downloads and unknown USB accessories.")
                    }
                }
            }

            item {
                Text(
                    "Privacy: checks run locally. Sentinel has no network permission, analytics, advertising SDK, account system, or background scanner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SecurityCheckCard(check: SecurityCheck) {
    val status = when (check.passed) {
        true -> "Looks good"
        false -> "Needs review"
        null -> "Verify manually"
    }

    val statusColor = when (check.passed) {
        true -> MaterialTheme.colorScheme.primary
        false -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                check.title + " · " + status,
                style = MaterialTheme.typography.titleMedium,
                color = statusColor
            )
            Text(check.detail, style = MaterialTheme.typography.bodyMedium)
            if (check.passed != true) {
                Text(
                    check.recommendation,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SettingsButton(
    label: String,
    action: String,
    openSettings: (String) -> Unit
) {
    Button(
        onClick = { openSettings(action) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label)
    }
}
