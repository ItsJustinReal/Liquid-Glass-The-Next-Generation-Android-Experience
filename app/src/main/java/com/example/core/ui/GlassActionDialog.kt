package com.example.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme

@Immutable
data class GlassDialogAction(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    val isSelected: Boolean = false,
    val isCancel: Boolean = false
)

/**
 * Reusable Liquid Glass centered modal matching References 04 (Call Options),
 * 08 (Incoming Calls), 09 (Screen/Silence Unknown Callers), and 10 (Announce Calls).
 */
@Composable
fun GlassActionDialogOverlay(
    visible: Boolean,
    title: String,
    actions: List<GlassDialogAction>,
    onActionClick: (GlassDialogAction) -> Unit,
    onDismiss: () -> Unit,
    scrimColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    val backdropColor = scrimColor ?: palette.overlayScrim

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            val dialogShape = RoundedCornerShape(GlassDimensions.RadiusDialog)
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(initialScale = 0.92f, animationSpec = tween(260)) + fadeIn(tween(220)),
                        exit = scaleOut(targetScale = 0.94f, animationSpec = tween(180)) + fadeOut(tween(160))
                    )
                    .padding(horizontal = GlassDimensions.DialogHorizontalMargin)
                    .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = 20.dp,
                            shape = dialogShape,
                            ambientColor = Color.Black.copy(alpha = 0.25f),
                            spotColor = Color.Black.copy(alpha = 0.28f)
                        )
                        .clip(dialogShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xF0EAECEF),
                                    Color(0xE8E2E6EC),
                                    Color(0xE4DCE1E7)
                                )
                            )
                        )
                        .border(
                            BorderStroke(1.2.dp, Color.White.copy(alpha = 0.72f)),
                            shape = dialogShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Consume taps inside dialog
                        )
                        .padding(GlassDimensions.DialogPadding)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = title,
                            style = GlassTextStyles.DialogTitle,
                            color = palette.dialogText,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 6.dp)
                        )

                        actions.forEach { action ->
                            val pillShape = RoundedCornerShape(GlassDimensions.DialogPillHeight / 2)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(GlassDimensions.DialogPillHeight)
                                    .clip(pillShape)
                                    .background(
                                        if (action.isSelected) Color(0xFFB7BCC4).copy(alpha = 0.72f)
                                        else Color(0xFFB5B9C1).copy(alpha = 0.56f)
                                    )
                                    .border(
                                        BorderStroke(0.6.dp, Color.White.copy(alpha = 0.35f)),
                                        pillShape
                                    )
                                    .testTag("dialog_action_${action.id}")
                                    .clickable {
                                        if (action.isCancel) onDismiss() else onActionClick(action)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    if (action.isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF0A84FF),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    } else if (action.icon != null) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = null,
                                            tint = palette.dialogText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = action.label,
                                        style = GlassTextStyles.DialogOption,
                                        fontWeight = if (action.isSelected) FontWeight.Medium else FontWeight.Normal,
                                        color = palette.dialogText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }
}
