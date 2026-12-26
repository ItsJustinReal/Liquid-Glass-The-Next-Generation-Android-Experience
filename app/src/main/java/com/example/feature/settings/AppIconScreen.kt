package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SendToMobile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.core.ui.GlassSlideButton
import com.example.data.model.AppIconPreviewBadge
import com.example.data.model.AppIconStyle
import com.example.data.model.CustomIconStorage

/**
 * App Icon customization screen allowing users to select built-in glass styles
 * OR choose any custom image directly from a folder/files or gallery without
 * requesting broad storage permissions, and pin it as a real Home Screen shortcut.
 */
@Composable
fun AppIconScreen(
    selectedStyle: AppIconStyle,
    customIconPath: String?,
    onSelectBuiltInStyle: (AppIconStyle) -> Unit,
    onCustomImagePicked: (String) -> Unit,
    onResetDefault: () -> Unit,
    onShowFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = GlassTheme.palette
    val context = LocalContext.current

    // Zero-permission SAF folder/document picker for picking any image file from folders
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            CustomIconStorage.saveFromUri(context, uri)
                .onSuccess { path ->
                    onCustomImagePicked(path)
                    onShowFeedback("Custom icon image loaded from folder.")
                }
                .onFailure { err ->
                    onShowFeedback("Could not load image: ${err.message ?: "unsupported file"}")
                }
        }
    }

    // Zero-permission Android Photo Picker for gallery selection
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            CustomIconStorage.saveFromUri(context, uri)
                .onSuccess { path ->
                    onCustomImagePicked(path)
                    onShowFeedback("Custom icon image loaded from gallery.")
                }
                .onFailure { err ->
                    onShowFeedback("Could not load image: ${err.message ?: "unsupported file"}")
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("app_icon_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = palette.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = "App Icon",
                style = GlassTextStyles.NavTitle,
                color = palette.primaryText
            )
            IconButton(
                onClick = onResetDefault,
                modifier = Modifier.testTag("app_icon_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Reset to default icon",
                    tint = palette.accentBlue,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Live Preview Card
            item(key = "icon_preview") {
                val previewShape = RoundedCornerShape(GlassDimensions.RadiusPreview)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GlassDimensions.SettingsCardMargin)
                        .clip(previewShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (palette.isDark) {
                                    listOf(Color(0xFF0E1729), Color(0xFF191D2E), Color(0xFF231838))
                                } else {
                                    listOf(Color(0xFFE7ECF8), Color(0xFFECEAF6), Color(0xFFE2E6F4))
                                }
                            )
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
                            ),
                            shape = previewShape
                        )
                        .padding(vertical = 28.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AppIconPreviewBadge(
                            style = selectedStyle,
                            customIconPath = customIconPath,
                            size = 92.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Glass Phone",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.primaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedStyle.label,
                            fontSize = 13.sp,
                            color = palette.secondaryText
                        )
                    }
                }
            }

            // Custom Image Picker from Folder or Gallery
            item(key = "custom_folder_picker") {
                Column {
                    GlassSectionHeader("CUSTOM IMAGE")
                    GlassSettingsGroup {
                        GlassSettingsRow(
                            title = "Choose Image from Folder",
                            subtitle = "Browse device folders & files",
                            leadingIcon = Icons.Rounded.FolderOpen,
                            leadingIconTint = palette.accentBlue,
                            showChevron = true,
                            modifier = Modifier.testTag("pick_icon_folder"),
                            onClick = { folderPicker.launch(arrayOf("image/*")) }
                        )
                        GlassSettingsDivider(indentStart = true)
                        GlassSettingsRow(
                            title = "Choose from Gallery",
                            subtitle = "Pick a photo from your library",
                            leadingIcon = Icons.Rounded.PhotoLibrary,
                            leadingIconTint = palette.accentGreen,
                            showChevron = true,
                            modifier = Modifier.testTag("pick_icon_gallery"),
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        if (selectedStyle == AppIconStyle.CUSTOM_IMAGE && !customIconPath.isNullOrBlank()) {
                            GlassSettingsDivider(indentStart = true)
                            GlassSettingsRow(
                                title = "Remove Custom Image",
                                titleColor = palette.accentRed,
                                leadingIcon = Icons.Rounded.Replay,
                                leadingIconTint = palette.accentRed,
                                onClick = onResetDefault
                            )
                        }
                    }
                }
            }

            // Built-in Glass Icon Styles
            item(key = "builtin_styles") {
                Column {
                    GlassSectionHeader("ICON STYLES")
                    GlassSettingsGroup {
                        AppIconStyle.builtInStyles.forEachIndexed { index, style ->
                            val isSelected = selectedStyle == style
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("icon_style_${style.name.lowercase()}")
                                    .clickable { onSelectBuiltInStyle(style) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppIconPreviewBadge(
                                        style = style,
                                        customIconPath = null,
                                        size = 46.dp
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = style.label,
                                            style = GlassTextStyles.RowTitle,
                                            color = palette.primaryText
                                        )
                                        Text(
                                            text = style.subtitle,
                                            style = GlassTextStyles.RowSubtitle,
                                            color = palette.secondaryText
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(palette.accentBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected icon style",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (index < AppIconStyle.builtInStyles.lastIndex) {
                                GlassSettingsDivider()
                            }
                        }
                    }
                }
            }

            // Interactive Slide Button to Pin Icon Shortcut on Home Screen
            item(key = "pin_shortcut_slider") {
                Column(
                    modifier = Modifier.padding(horizontal = GlassDimensions.SettingsCardMargin),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "HOME SCREEN SHORTCUT",
                        style = GlassTextStyles.SectionHeader,
                        color = palette.secondaryText,
                        modifier = Modifier.padding(start = 14.dp)
                    )
                    GlassSlideButton(
                        text = "Slide to add icon to home",
                        completedText = "Shortcut Requested",
                        thumbIcon = Icons.Rounded.SendToMobile,
                        accentColor = palette.accentBlue,
                        testTag = "slide_pin_app_icon",
                        onSlideComplete = {
                            CustomIconStorage.requestPinCustomShortcut(
                                context = context,
                                style = selectedStyle,
                                customIconPath = customIconPath,
                                label = "Glass Phone"
                            ).onSuccess { supported ->
                                if (supported) {
                                    onShowFeedback("Pin shortcut prompt opened with your selected icon.")
                                } else {
                                    onShowFeedback("This launcher does not support pinned shortcuts.")
                                }
                            }.onFailure { err ->
                                onShowFeedback("Could not pin shortcut: ${err.message ?: "error"}")
                            }
                        }
                    )
                    Text(
                        text = "Android does not allow replacing the main installed app icon bitmap from a user photo at runtime; pinning creates a real home screen icon with your chosen image.",
                        style = GlassTextStyles.RowSubtitle,
                        color = palette.secondaryText,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}
