package ai.antigem.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.theme.ClaudeTerracotta
import ai.antigem.theme.GeminiBlue
import ai.antigem.i18n.L
import androidx.compose.ui.res.painterResource
import ai.antigem.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentSelectorBottomSheet(
    onPickImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFile: () -> Unit,
    onPickFromFiles: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ai.antigem.design.glassPanelColor(ai.antigem.design.isDesignDarkTheme(), ai.antigem.design.LocalPanelTransparency.current),
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = L.components.attachmentSelectorBottom.addToChat,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(14.dp))

            AttachmentOptionRow(
                icon = R.drawable.sicon_camera,
                iconColor = ClaudeTerracotta,
                title = L.components.attachmentSelectorBottom.cameraPhoto,
                subtitle = L.components.attachmentSelectorBottom.takeAPhotoWithYourCamera,
                onClick = {
                    onDismiss()
                    onTakePhoto()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            AttachmentOptionRow(
                icon = R.drawable.sicon_image,
                iconColor = ClaudeTerracotta,
                title = L.components.attachmentSelectorBottom.photoImage,
                subtitle = L.components.attachmentSelectorBottom.theModelSeesTheImageDirectly,
                onClick = {
                    onDismiss()
                    onPickImage()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            AttachmentOptionRow(
                icon = R.drawable.sicon_file_text,
                iconColor = GeminiBlue,
                title = L.components.attachmentSelectorBottom.documentFile,
                subtitle = L.components.attachmentSelectorBottom.copiedFromYourPhoneToThe,
                onClick = {
                    onDismiss()
                    onPickFile()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            AttachmentOptionRow(
                icon = R.drawable.sicon_folder,
                iconColor = ClaudeTerracotta,
                title = L.components.attachmentSelectorBottom.fromFiles,
                subtitle = L.components.attachmentSelectorBottom.attachAnyFileAnySizeNothing,
                onClick = {
                    onDismiss()
                    onPickFromFiles()
                }
            )
        }
    }
}

@Composable
private fun AttachmentOptionRow(
    icon: Int,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
