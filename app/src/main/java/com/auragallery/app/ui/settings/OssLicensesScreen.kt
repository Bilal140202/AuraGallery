package com.auragallery.app.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.auragallery.app.R

private data class OssLicense(val name: String, val license: String, val url: String)

private val OSS_LICENSES = listOf(
    OssLicense("AndroidX (Core, Lifecycle, Activity, Compose, Navigation)", "Apache 2.0", "https://developer.android.com/jetpack"),
    OssLicense("Kotlin Coroutines", "Apache 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    OssLicense("Material Components for Android", "Apache 2.0", "https://github.com/material-components/material-components-android"),
    OssLicense("Hilt (Dagger)", "Apache 2.0", "https://dagger.dev/hilt/"),
    OssLicense("Room", "Apache 2.0", "https://developer.android.com/training/data-storage/room"),
    OssLicense("WorkManager", "Apache 2.0", "https://developer.android.com/topic/libraries/architecture/workmanager"),
    OssLicense("TensorFlow Lite", "Apache 2.0", "https://www.tensorflow.org/lite"),
    OssLicense("Coil", "Apache 2.0", "https://coil-kt.github.io/coil/"),
    OssLicense("Telephoto", "MIT", "https://github.com/saket/telephoto"),
    OssLicense("Accompanist Permissions", "Apache 2.0", "https://github.com/google/accompanist"),
    OssLicense("DataStore", "Apache 2.0", "https://developer.android.com/topic/libraries/architecture/datastore"),
    OssLicense("kotlinx-serialization", "Apache 2.0", "https://github.com/Kotlin/kotlinx.serialization"),
    OssLicense("Biometric", "Apache 2.0", "https://developer.android.com/training/sign-in/biometric-auth"),
    OssLicense("Reorderable", "Apache 2.0", "https://github.com/Calvin-LL/Reorderable"),
    OssLicense("Media3 ExoPlayer", "Apache 2.0", "https://github.com/androidx/media"),
    OssLicense("Google Fonts (Inter, Sora, IBM Plex Mono)", "OFL", "https://fonts.google.com"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OssLicensesScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_about_oss)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) }
                }
            )
        }
    ) { inner ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(inner)) {
            items(OSS_LICENSES) { lic ->
                ListItem(
                    headlineContent = { Text(lic.name) },
                    supportingContent = { Text("${lic.license}  ·  ${lic.url}") },
                )
            }
        }
    }
}
