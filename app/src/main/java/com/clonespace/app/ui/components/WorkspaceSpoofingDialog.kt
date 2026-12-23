package com.clonespace.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clonespace.app.data.repository.WorkspaceSpoofConfig
import com.clonespace.app.ui.theme.CardBackgroundDark

@Composable
fun WorkspaceSpoofingDialog(
    targetUserId: Int,
    initialConfig: WorkspaceSpoofConfig = WorkspaceSpoofConfig(),
    onDismiss: () -> Unit,
    onApply: (WorkspaceSpoofConfig) -> Unit
) {
    var deviceModel by remember { mutableStateOf(initialConfig.deviceModel) }
    var deviceBrand by remember { mutableStateOf(initialConfig.deviceBrand) }
    var androidVersion by remember { mutableStateOf(initialConfig.androidVersion) }
    var fakeSimNumber by remember { mutableStateOf(initialConfig.fakeSimNumber) }
    var operatorName by remember { mutableStateOf(initialConfig.operatorName) }
    var countryCode by remember { mutableStateOf(initialConfig.countryCode) }
    var mcc by remember { mutableStateOf(initialConfig.mcc) }
    var mnc by remember { mutableStateOf(initialConfig.mnc) }
    var latitude by remember { mutableStateOf(initialConfig.latitude.toString()) }
    var longitude by remember { mutableStateOf(initialConfig.longitude.toString()) }
    var mockLocationEnabled by remember { mutableStateOf(initialConfig.mockLocationEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackgroundDark,
        title = {
            Text(
                text = "Workspace Spoofing & Privacy (UID $targetUserId)",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Configure country/region locale, MCC/MNC carrier codes, GPS coordinates, device model, fake SIM, and location spoofing for this workspace profile.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = countryCode,
                    onValueChange = { countryCode = it },
                    label = { Text("Country / Region Code (e.g. US, GB, IN, JP)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = mcc,
                        onValueChange = { mcc = it },
                        label = { Text("MCC (e.g. 310)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = mnc,
                        onValueChange = { mnc = it },
                        label = { Text("MNC (e.g. 410)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { latitude = it },
                        label = { Text("Latitude") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { longitude = it },
                        label = { Text("Longitude") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = deviceModel,
                    onValueChange = { deviceModel = it },
                    label = { Text("Device Model / Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = deviceBrand,
                    onValueChange = { deviceBrand = it },
                    label = { Text("Device Brand / Manufacturer") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = androidVersion,
                    onValueChange = { androidVersion = it },
                    label = { Text("Android Version (e.g. 14, 15)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = fakeSimNumber,
                    onValueChange = { fakeSimNumber = it },
                    label = { Text("Fake SIM / Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = operatorName,
                    onValueChange = { operatorName = it },
                    label = { Text("Carrier Operator Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mock Location / GPS", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Enable mock GPS provider & location overrides", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = mockLocationEnabled,
                        onCheckedChange = { mockLocationEnabled = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        initialConfig.copy(
                            deviceModel = deviceModel,
                            deviceBrand = deviceBrand,
                            androidVersion = androidVersion,
                            fakeSimNumber = fakeSimNumber,
                            operatorName = operatorName,
                            countryCode = countryCode,
                            mcc = mcc,
                            mnc = mnc,
                            latitude = latitude.toDoubleOrNull() ?: initialConfig.latitude,
                            longitude = longitude.toDoubleOrNull() ?: initialConfig.longitude,
                            mockLocationEnabled = mockLocationEnabled
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Apply Spoofing", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
