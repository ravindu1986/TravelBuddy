package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SavedAttendeeTemplate
import com.example.domain.model.formatShareWeight
import com.example.domain.model.sanitizeShareWeight
import kotlin.math.abs
import com.example.ui.components.FrostedActionChip
import com.example.ui.components.FrostedGlassCard
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassChipUnselected
import com.example.ui.theme.GlassInputFocused
import com.example.ui.theme.GlassInputUnfocused
import com.example.ui.theme.GlassSubtleFill
import com.example.ui.theme.IceCyan
import com.example.ui.theme.OnAccent
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.capitalizeFirstLetter
import com.example.util.extractFirstName
import com.example.util.toFirstNameInput

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onToggleDarkMode: (Boolean) -> Unit,
    onSaveProfile: (adminName: String, startLocation: String, endLocation: String) -> Unit,
    onSaveSavedAttendee: (name: String, shareWeight: Double) -> Unit = { _, _ -> },
    onRemoveSavedAttendee: (name: String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var adminName by remember(settings.adminName) { mutableStateOf(settings.adminName) }
    var startLocation by remember(settings.defaultStartLocation) { mutableStateOf(settings.defaultStartLocation) }
    var endLocation by remember(settings.defaultEndLocation) { mutableStateOf(settings.defaultEndLocation) }
    var showSavedBanner by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = IceCyan,
        unfocusedBorderColor = GlassBorderLight,
        focusedContainerColor = GlassInputFocused,
        unfocusedContainerColor = GlassInputUnfocused,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = IceCyan,
        unfocusedLabelColor = TextSecondary
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GlassSubtleFill)
                        .border(1.dp, GlassBorderLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Theme & default tour profile",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        // Section 1: Theme Mode
        FrostedGlassCard(tintColor = IceCyan, contentPadding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (settings.isDarkMode) IceCyan.copy(alpha = 0.2f) else SunsetAmber.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (settings.isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = if (settings.isDarkMode) IceCyan else SunsetAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (settings.isDarkMode) "Dark mode (default)" else "Light mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
                Switch(
                    checked = settings.isDarkMode,
                    onCheckedChange = onToggleDarkMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnAccent,
                        checkedTrackColor = IceCyan,
                        uncheckedThumbColor = SunsetAmber,
                        uncheckedTrackColor = GlassChipUnselected
                    ),
                    modifier = Modifier.testTag("theme_mode_switch")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeChoiceCard(
                    label = "Dark",
                    subtitle = "Default",
                    selected = settings.isDarkMode,
                    icon = Icons.Rounded.DarkMode,
                    accentColor = IceCyan,
                    onClick = { onToggleDarkMode(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_dark_button")
                )
                ThemeChoiceCard(
                    label = "Light",
                    subtitle = "Glacial",
                    selected = !settings.isDarkMode,
                    icon = Icons.Rounded.LightMode,
                    accentColor = SunsetAmber,
                    onClick = { onToggleDarkMode(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_light_button")
                )
            }
        }

        // Section 2: Default Admin Traveler Profile
        FrostedGlassCard(tintColor = AuroraMint, contentPadding = 18.dp) {
            Text(
                text = "Admin & Default Locations",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Automatically fills your first name as an attendee and sets default start and end points when creating a new tour. You can always change them anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = adminName,
                onValueChange = {
                    adminName = it.toFirstNameInput()
                    showSavedBanner = false
                },
                label = { Text("Admin first name") },
                placeholder = { Text("e.g. Ruvi", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = IceCyan) },
                supportingText = { Text("First name only", color = TextMuted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_admin_name_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = startLocation,
                onValueChange = {
                    startLocation = it.capitalizeFirstLetter()
                    showSavedBanner = false
                },
                label = { Text("Default start location") },
                placeholder = { Text("e.g. Colombo, Airport, Home", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.TripOrigin, contentDescription = null, tint = AuroraMint) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_start_location_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = endLocation,
                onValueChange = {
                    endLocation = it.capitalizeFirstLetter()
                    showSavedBanner = false
                },
                label = { Text("Default end location (optional)") },
                placeholder = { Text("e.g. Colombo or Same as start", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = SunsetAmber) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_end_location_input")
            )

            if (startLocation.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FrostedActionChip(
                        label = "Same as start (Round trip)",
                        selected = endLocation.equals(startLocation.trim(), ignoreCase = true),
                        accentColor = AuroraMint,
                        onClick = {
                            endLocation = startLocation.trim().capitalizeFirstLetter()
                            showSavedBanner = false
                        },
                        modifier = Modifier.testTag("settings_same_as_start_chip")
                    )
                }
            }

            if (showSavedBanner) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = AuroraMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Default profile saved",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraMint
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    val cleanName = adminName.extractFirstName()
                    val cleanStart = startLocation.trim().capitalizeFirstLetter()
                    val cleanEnd = endLocation.trim().capitalizeFirstLetter()
                    adminName = cleanName
                    startLocation = cleanStart
                    endLocation = cleanEnd
                    onSaveProfile(cleanName, cleanStart, cleanEnd)
                    showSavedBanner = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_save_defaults_button")
            ) {
                Text("Save Defaults", fontWeight = FontWeight.Bold)
            }

            if (adminName.isNotBlank() || startLocation.isNotBlank() || endLocation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(
                        onClick = {
                            adminName = ""
                            startLocation = ""
                            endLocation = ""
                            onSaveProfile("", "", "")
                            showSavedBanner = false
                        },
                        modifier = Modifier.testTag("settings_clear_defaults_button")
                    ) {
                        Text("Clear Defaults", color = TextSecondary)
                    }
                }
            }
        }

        // Section 3: Saved Attendees for Future Tours
        var newSavedName by remember { mutableStateOf("") }
        var newSavedShares by remember { mutableStateOf("1") }

        FrostedGlassCard(tintColor = IceCyan, contentPadding = 18.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(IceCyan.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = IceCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saved Attendees",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Auto-filled when creating new tours. Saved automatically as you add travelers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSavedName,
                    onValueChange = { newSavedName = it.toFirstNameInput() },
                    label = { Text("First name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_saved_attendee_name_input")
                )
                OutlinedTextField(
                    value = newSavedShares,
                    onValueChange = { input ->
                        newSavedShares = input.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Shares") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .width(88.dp)
                        .testTag("settings_saved_attendee_share_input")
                )
                IconButton(
                    onClick = {
                        val clean = newSavedName.extractFirstName()
                        if (clean.isNotBlank()) {
                            val weight = sanitizeShareWeight(newSavedShares.toDoubleOrNull() ?: 1.0)
                            onSaveSavedAttendee(clean, weight)
                            newSavedName = ""
                            newSavedShares = "1"
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IceCyan)
                        .testTag("settings_add_saved_attendee_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Save attendee",
                        tint = OnAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (settings.savedAttendees.isEmpty()) {
                Text(
                    text = "No saved attendees yet. Add frequent travel companions here or they will be saved automatically from your tours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    settings.savedAttendees.forEach { tpl ->
                        val shareText = if (abs(tpl.shareWeight - 1.0) > 0.001) {
                            " • ${formatShareWeight(tpl.shareWeight)}x"
                        } else ""
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GlassSubtleFill)
                                .border(1.dp, GlassBorderLight, RoundedCornerShape(50))
                                .padding(start = 12.dp, end = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(tpl.avatarColorHex))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${tpl.name}$shareText",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            IconButton(
                                onClick = { onRemoveSavedAttendee(tpl.name) },
                                modifier = Modifier.testTag("remove_saved_attendee_${tpl.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove ${tpl.name}",
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // About info card
        FrostedGlassCard(contentPadding = 16.dp) {
            Text(
                text = "Travel Buddy",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Created by Ruvi • Settings are saved locally on this device.",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    label: String,
    subtitle: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(if (selected) accentColor.copy(alpha = 0.20f) else GlassSubtleFill)
            .border(
                BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accentColor.copy(alpha = 0.85f) else GlassBorderLight
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accentColor else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
