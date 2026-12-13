package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MoodLog
import com.example.data.RegistrationBankSettings
import com.example.data.UNIVERSAL_REGISTRATION_FEE
import com.example.data.UserAccount
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MoodPill
import com.example.ui.components.RegistrationFeePassChip
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userAccount: UserAccount?,
    bankSettings: RegistrationBankSettings,
    isOwnerAdmin: Boolean,
    moodLogsState: UiState<List<MoodLog>>,
    isSubmitting: Boolean,
    onSavePreferences: (
        displayName: String,
        gender: String,
        lookingFor: String,
        age: Long,
        city: String,
        bio: String,
        publishToDiscover: Boolean,
        vibeTag: String,
        hourlyRate: Long
    ) -> Unit,
    onSaveBankSettings: (
        bankName: String,
        accountHolderName: String,
        accountNumber: String,
        routingOrIfsc: String,
        upiId: String,
        instructions: String,
        enabled: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var displayName by remember(userAccount?.displayName) {
        mutableStateOf(userAccount?.displayName.orEmpty())
    }
    var gender by remember(userAccount?.gender) {
        mutableStateOf(userAccount?.gender ?: "Boy")
    }
    var lookingFor by remember(userAccount?.lookingFor) {
        mutableStateOf(userAccount?.lookingFor ?: "All")
    }
    var city by remember(userAccount?.city) {
        mutableStateOf(userAccount?.city ?: "Lahore")
    }
    var bio by remember(userAccount?.bio) {
        mutableStateOf(userAccount?.bio.orEmpty())
    }
    var publishToDiscover by remember { mutableStateOf(true) }
    var vibeTag by remember { mutableStateOf("Coffee & Deep Talks") }
    var copiedAccount by remember { mutableStateOf(false) }

    var bankNameInput by remember(bankSettings.bankName) {
        mutableStateOf(bankSettings.bankName)
    }
    var accountHolderInput by remember(bankSettings.accountHolderName) {
        mutableStateOf(bankSettings.accountHolderName)
    }
    var accountNumberInput by remember(bankSettings.accountNumber) {
        mutableStateOf(bankSettings.accountNumber)
    }
    var routingInput by remember(bankSettings.routingOrIfsc) {
        mutableStateOf(bankSettings.routingOrIfsc)
    }
    var upiIdInput by remember(bankSettings.upiId) {
        mutableStateOf(bankSettings.upiId)
    }
    var instructionsInput by remember(bankSettings.instructions) {
        mutableStateOf(bankSettings.instructions)
    }
    var bankEnabled by remember(bankSettings.enabled) {
        mutableStateOf(bankSettings.enabled)
    }
    var bankValidationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Your Profile & Pass",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                RegistrationFeePassChip()
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rs. ${userAccount?.registrationFee ?: UNIVERSAL_REGISTRATION_FEE} Universal Member Pass",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Status: ${userAccount?.registrationStatus ?: "ACTIVE"} • Equal registration fee for everyone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val ref = userAccount?.paymentReference
                        if (!ref.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Bank Ref / TID: $ref",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (bankSettings.enabled || isOwnerAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_bank_summary_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Registration Fee Bank Account",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Rs. ${bankSettings.registrationFee}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${bankSettings.bankName} • ${bankSettings.accountHolderName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "A/C: ${bankSettings.accountNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "${bankSettings.bankName} Account Number",
                                            bankSettings.accountNumber
                                        )
                                    )
                                    copiedAccount = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("profile_copy_bank_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy bank account number",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (copiedAccount) "Copied" else "Copy")
                            }
                        }
                    }
                }
            }
        }

        if (isOwnerAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_bank_setup_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Owner Bank Account Setup",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Update receiving bank details for Rs. 500 registration fees",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = bankNameInput,
                            onValueChange = { bankNameInput = it.take(60) },
                            label = { Text("Bank Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_bank_name_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = accountHolderInput,
                            onValueChange = { accountHolderInput = it.take(80) },
                            label = { Text("Account Holder Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_account_holder_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = accountNumberInput,
                            onValueChange = { accountNumberInput = it.take(40) },
                            label = { Text("Account Number / IBAN") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_account_number_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = routingInput,
                            onValueChange = { routingInput = it.take(30) },
                            label = { Text("Branch / Bank Code") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_bank_code_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = upiIdInput,
                            onValueChange = { upiIdInput = it.take(80) },
                            label = { Text("Raast / Mobile Wallet ID (optional)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_wallet_id_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = instructionsInput,
                            onValueChange = { instructionsInput = it.take(240) },
                            label = { Text("Transfer Instructions") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_bank_instructions_input")
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Show on Registration",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = bankEnabled,
                                onCheckedChange = { bankEnabled = it },
                                modifier = Modifier.testTag("owner_bank_enabled_switch")
                            )
                        }

                        if (!bankValidationError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = bankValidationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                when {
                                    bankNameInput.trim().length < 2 ->
                                        bankValidationError = "Bank name must be at least 2 characters."
                                    accountHolderInput.trim().length < 2 ->
                                        bankValidationError = "Account holder name is required."
                                    accountNumberInput.trim().length < 4 ->
                                        bankValidationError = "Enter a valid account number."
                                    else -> {
                                        bankValidationError = null
                                        onSaveBankSettings(
                                            bankNameInput.trim(),
                                            accountHolderInput.trim(),
                                            accountNumberInput.trim(),
                                            routingInput.trim().ifBlank { "MEZN" },
                                            upiIdInput.trim(),
                                            instructionsInput.trim(),
                                            bankEnabled
                                        )
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_bank_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Save Bank Account")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Dating & Companion Settings", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(300) },
                        label = { Text("Bio") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))
                    Text("I am", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Boy", "Girl", "Non-Binary").forEach { option ->
                            FilterChip(
                                selected = gender == option,
                                onClick = { gender = option },
                                label = { Text(option) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Interested in", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All" to "Everyone", "Boy" to "Boys", "Girl" to "Girls").forEach { (value, label) ->
                            FilterChip(
                                selected = lookingFor == value,
                                onClick = { lookingFor = value },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (gender == "Boy" || gender == "Girl") {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Discoverable to other members",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = publishToDiscover,
                                onCheckedChange = { publishToDiscover = it }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSavePreferences(
                                displayName.ifBlank { userAccount?.displayName ?: "Friend" },
                                gender,
                                lookingFor,
                                userAccount?.age ?: 23L,
                                city.ifBlank { "Lahore" },
                                bio,
                                publishToDiscover,
                                vibeTag,
                                UNIVERSAL_REGISTRATION_FEE
                            )
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Save Preferences")
                    }
                }
            }
        }

        item {
            Text(
                text = "Recent Mood Check-Ins",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (moodLogsState) {
            UiState.Loading -> Unit
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Mood history unavailable",
                        subtitle = moodLogsState.message
                    )
                }
            }
            is UiState.Success -> {
                val logs = moodLogsState.data
                if (logs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "No mood check-ins yet",
                            subtitle = "Your emotional check-ins before companion chats will appear here."
                        )
                    }
                } else {
                    items(logs.take(10), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Chat with ${log.companionName}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (log.note.isNotBlank()) {
                                        Text(
                                            text = log.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                MoodPill(
                                    moodLabel = log.mood,
                                    toneLabel = log.preferredTone
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
