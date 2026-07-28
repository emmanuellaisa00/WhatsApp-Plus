package com.arena.wacompanion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Native surface reserved for an official WhatsApp Business Cloud API integration.
 * It intentionally cannot read a personal QR/phone-number-linked WhatsApp Web session.
 */
@Composable
fun BusinessInboxScreen(onUsePersonalCompanion: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Business Inbox", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("A separate, native mode for an official WhatsApp Business Cloud API account.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Icon(Icons.Outlined.BusinessCenter, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(12.dp))
                    Text("Business setup required", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("This native inbox activates only after a Meta Business portfolio, WhatsApp Business Account, business phone number, and secure backend are configured.")
                }
            }
        }
        item { BusinessStep("1", "Deploy the backend", "Use the business-backend folder in this repository. Keep Meta tokens and encryption keys in server secrets, never in the APK.") }
        item { BusinessStep("2", "Connect Meta Cloud API", "Register the backend HTTPS webhook, verify its token, and add the WhatsApp Business phone number and server-side access token.") }
        item { BusinessStep("3", "Authenticate business users", "Replace the starter’s development token with real user/device authentication before exposing business conversations to Android devices.") }
        item {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.Start) {
                    Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("Personal account boundary", fontWeight = FontWeight.SemiBold)
                    Text("Business mode does not use QR codes, phone-number device linking, WhatsApp Web cookies, or personal chats. Switch modes to link a personal account with the official Web flow.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = onUsePersonalCompanion) {
                        Icon(Icons.Outlined.PhoneAndroid, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Use Personal Web Companion")
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessStep(number: String, title: String, detail: String) = Card(shape = RoundedCornerShape(18.dp)) {
    Column(Modifier.fillMaxWidth().padding(18.dp)) {
        Text("STEP $number", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        Text(title, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
