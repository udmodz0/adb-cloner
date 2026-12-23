package com.clonespace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clonespace.app.data.model.AppCloneItem
import com.clonespace.app.data.model.UserProfile
import com.clonespace.app.ui.theme.CardBackgroundDark

@Composable
fun GroupFreezerDialog(
    profiles: List<UserProfile>,
    allApps: List<AppCloneItem>,
    onDismiss: () -> Unit,
    onExecuteBatchFreeze: (Int, List<String>, Boolean) -> Unit,
    onPinShortcut: (Int, String, List<String>, Boolean) -> Unit
) {
    var selectedProfileId by remember { mutableStateOf(profiles.firstOrNull()?.id ?: 0) }
    val selectedPackages = remember { mutableStateMapOf<String, Boolean>() }
    var shortcutName by remember { mutableStateOf("Group Freezer") }

    val profileApps = allApps.filter { it.isInstalledIn(selectedProfileId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackgroundDark,
        title = {
            Text(
                text = "Group App Freezer & Unfreezer",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select apps and batch freeze (disable) or unfreeze (enable) them across work profiles, or pin a home screen shortcut.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (profiles.isNotEmpty()) {
                    ScrollableTabRow(
                        selectedTabIndex = profiles.indexOfFirst { it.id == selectedProfileId }.coerceAtLeast(0),
                        edgePadding = 0.dp
                    ) {
                        profiles.forEach { profile ->
                            Tab(
                                selected = profile.id == selectedProfileId,
                                onClick = { selectedProfileId = profile.id },
                                text = { Text(profile.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = shortcutName,
                    onValueChange = { shortcutName = it },
                    label = { Text("Shortcut Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(
                    text = "Select Apps (${selectedPackages.values.count { it }} selected):",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    if (profileApps.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No apps found in this profile.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(profileApps) { app ->
                                val isChecked = selectedPackages[app.packageName] == true
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.appLabel,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    )
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedPackages[app.packageName] = checked
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val pkgs = selectedPackages.filter { it.value }.keys.toList()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (pkgs.isNotEmpty()) {
                            onExecuteBatchFreeze(selectedProfileId, pkgs, false) // Freeze
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Freeze Selected", color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (pkgs.isNotEmpty()) {
                            onExecuteBatchFreeze(selectedProfileId, pkgs, true) // Unfreeze
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Unfreeze Selected", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    val pkgs = selectedPackages.filter { it.value }.keys.toList()
                    if (pkgs.isNotEmpty()) {
                        onPinShortcut(selectedProfileId, shortcutName, pkgs, true)
                        onDismiss()
                    }
                }
            ) {
                Text("Pin Shortcut", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}
