package com.example.yaad.feature.snap.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
fun SnapSheetRoute(
    onPhotoReady: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriString = cameraUriString
        if (success && uriString != null) {
            onPhotoReady(uriString)
        } else {
            if (uriString != null) {
                deleteCameraTempFile(context, uriString)
            }
            onDismiss()
        }
        cameraUriString = null
    }

    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoReady(uri.toString())
        } else {
            onDismiss()
        }
    }

    SnapSheetContent(
        onTakePhoto = {
            val uri = createCameraTempUri(context)
            cameraUriString = uri.toString()
            takePictureLauncher.launch(uri)
        },
        onChoosePhoto = {
            pickVisualMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onDismiss = onDismiss,
        modifier = modifier
    )
}
