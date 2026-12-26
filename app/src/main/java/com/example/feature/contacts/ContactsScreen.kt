package com.example.feature.contacts

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.CircularGlassButton
import com.example.core.ui.LiquidGlassSurface
import com.example.data.model.ContactItem

@Composable
fun ContactsScreen(
    contacts: List<ContactItem>,
    favoriteIds: Set<String>,
    hasContactsPermission: Boolean,
    isUsingSampleData: Boolean,
    onRequestContactsPermission: () -> Unit,
    onToggleSampleData: (Boolean) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenNewContact: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Contacts",
                style = GlassTextStyles.LargeTitle,
                color = palette.primaryText
            )
            CircularGlassButton(
                size = 48.dp,
                backgroundColor = palette.glassSurface.copy(alpha = if (palette.isDark) 0.90f else 0.96f),
                borderColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                shadowElevation = if (palette.isDark) 0.dp else 6.dp,
                shadowColor = Color.Black.copy(alpha = 0.08f),
                rippleColorOverride = palette.accentBlue,
                soundEvent = SoundEvent.BUTTON,
                modifier = Modifier.testTag("contacts_add_button"),
                onClick = onOpenNewContact
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New Contact",
                    tint = palette.accentBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (contacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = GlassDimensions.FloatingNavContentClearance),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "No Contacts",
                        fontSize = 17.sp,
                        color = palette.secondaryText
                    )
                    if (!hasContactsPermission && !isUsingSampleData) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onRequestContactsPermission) {
                                Text("Allow Contacts", color = palette.accentBlue)
                            }
                            TextButton(onClick = { onToggleSampleData(true) }) {
                                Text("Preview Sample", color = palette.secondaryText)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 6.dp,
                    bottom = GlassDimensions.FloatingNavContentClearance
                )
            ) {
                itemsIndexed(
                    items = contacts.sortedBy { it.displayName.lowercase() },
                    key = { _, item -> item.id }
                ) { index, contact ->
                    val isFav = contact.id in favoriteIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCallContact(contact) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(contact.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.initials,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.displayName,
                                style = GlassTextStyles.RowTitle,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.phoneNumber,
                                fontSize = 13.sp,
                                color = palette.secondaryText,
                                maxLines = 1
                            )
                        }
                        CircularGlassButton(
                            size = 48.dp,
                            backgroundColor = Color.Transparent,
                            borderColor = Color.Transparent,
                            borderWidth = 0.dp,
                            rippleColorOverride = palette.accentYellow,
                            soundEvent = SoundEvent.BUTTON,
                            onClick = { onToggleFavorite(contact.id) }
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = if (isFav) "Remove favorite" else "Add favorite",
                                tint = if (isFav) palette.accentYellow else palette.tertiaryText,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        CircularGlassButton(
                            size = 48.dp,
                            backgroundColor = Color.Transparent,
                            borderColor = Color.Transparent,
                            borderWidth = 0.dp,
                            rippleColorOverride = palette.accentBlue,
                            soundEvent = SoundEvent.BUTTON,
                            onClick = { onCallContact(contact) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call ${contact.displayName}",
                                tint = palette.accentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < contacts.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 20.dp),
                            thickness = 0.6.dp,
                            color = palette.separator
                        )
                    }
                }
            }
        }
    }
}

/**
 * New Contact Bottom Sheet closely matching Reference 07:
 * Dimmed background, starts ~13% below top, large top corner radius, gray drag handle,
 * Cancel / New Contact / Done header, photo picker, First name / Last name / Company
 * prominently styled in large rounded outlined fields with white highlight borders.
 */
@Composable
fun NewContactBottomSheetOverlay(
    visible: Boolean,
    initialPhone: String = "",
    onDismiss: () -> Unit,
    onSave: (
        firstName: String,
        lastName: String,
        company: String,
        phone: String,
        email: String,
        notes: String
    ) -> Unit
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    val palette = GlassTheme.palette

    var firstName by remember(visible) { mutableStateOf("") }
    var lastName by remember(visible) { mutableStateOf("") }
    var company by remember(visible) { mutableStateOf("") }
    var phone by remember(visible, initialPhone) { mutableStateOf(initialPhone) }
    var email by remember(visible) { mutableStateOf("") }
    var notes by remember(visible) { mutableStateOf("") }
    var hasPickedPhoto by remember(visible) { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) hasPickedPhoto = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            val sheetShape = RoundedCornerShape(
                topStart = GlassDimensions.RadiusSheet,
                topEnd = GlassDimensions.RadiusSheet
            )
            Column(
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(290)),
                        exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(240))
                    )
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .clip(sheetShape)
                        .background(palette.background)
                        .border(
                            BorderStroke(1.dp, if (palette.isDark) Color(0xFF28282D) else Color.White.copy(alpha = 0.85f)),
                            sheetShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .imePadding()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.secondaryText.copy(alpha = 0.45f))
                        )
                    }

                    // Header row: Cancel | New Contact | Done
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("new_contact_cancel")
                        ) {
                            Text("Cancel", color = palette.accentBlue, fontSize = 17.sp)
                        }
                        Text(
                            text = "New Contact",
                            style = GlassTextStyles.NavTitle,
                            color = palette.primaryText
                        )
                        TextButton(
                            onClick = { onSave(firstName, lastName, company, phone, email, notes) },
                            modifier = Modifier.testTag("new_contact_done")
                        ) {
                            Text(
                                "Done",
                                color = palette.accentBlue,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Scrollable fields preserving Reference 07 spacing hierarchy
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Subtle optional avatar picker area
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasPickedPhoto) palette.accentBlue.copy(alpha = 0.22f)
                                        else if (palette.isDark) Color(0xFF1A1A1F) else Color(0xFFE7E6EE)
                                    )
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Add contact photo",
                                    tint = if (hasPickedPhoto) palette.accentBlue else palette.secondaryText,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        GlassSheetTextField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            placeholder = "First name",
                            testTag = "contact_first_name"
                        )
                        GlassSheetTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            placeholder = "Last name",
                            testTag = "contact_last_name"
                        )
                        GlassSheetTextField(
                            value = company,
                            onValueChange = { company = it },
                            placeholder = "Company",
                            testTag = "contact_company"
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        GlassSheetTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            placeholder = "Phone number",
                            testTag = "contact_phone"
                        )
                        GlassSheetTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = "Email",
                            testTag = "contact_email"
                        )
                        GlassSheetTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            placeholder = "Notes",
                            testTag = "contact_notes"
                        )
                    }
                }
            }
        }
    }

@Composable
private fun GlassSheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    val palette = GlassTheme.palette
    val shape = RoundedCornerShape(GlassDimensions.RadiusInput)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (palette.isDark) 0.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.05f),
                spotColor = Color.Black.copy(alpha = 0.05f)
            )
            .clip(shape)
            .background(if (palette.isDark) Color(0xFF141418) else Color(0xFFF9F9FC))
            .border(
                BorderStroke(
                    width = 1.dp,
                    color = if (palette.isDark) Color(0xFF28282E) else Color.White
                ),
                shape = shape
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = palette.secondaryText,
                fontSize = 17.sp
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = GlassTextStyles.RowTitle.copy(color = palette.primaryText),
            cursorBrush = SolidColor(palette.accentBlue),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
