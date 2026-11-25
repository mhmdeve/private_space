package com.loopguy.privatespace

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun WorkProfileImportScreen(
    message: String?,
    onChooseApk: (Uri) -> Unit
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onChooseApk) }
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Icon(
            Icons.Rounded.Apps,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text("Import into Private Space", style = MaterialTheme.typography.headlineMedium)
        Text(
            "You are using the Private Space helper inside the managed profile. Choose an APK shared to this profile or stored in its accessible storage. Android will show its normal installation confirmation."
        )
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("APK installation", style = MaterialTheme.typography.titleMedium)
                Text(
                    "For an app in your personal profile, use Export APK and choose Private Space in the Work section of Android's share sheet. You can also select an APK already accessible to this profile."
                )
                Button(
                    onClick = {
                        picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Choose APK from storage")
                }
            }
        }
        if (message != null) {
            Text(message, color = MaterialTheme.colorScheme.primary)
        }
        Text(
            "Only install APKs from sources you trust. Personal app data, accounts and sign-in sessions are not copied.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
