package com.euthopiar.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.data.profile.ProfileType
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.data.profile.defaultAvatarPresets
import com.euthopiar.data.profile.hashPin
import com.euthopiar.tv.companion.TvDialogPillButton
import com.euthopiar.ui.components.EuthopiarGlassDialog
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.settings.tv.TvSettingsActionRow
import com.euthopiar.ui.settings.tv.TvSettingsSegmentedRow
import com.euthopiar.ui.settings.tv.TvSettingsTextInputDialog
import com.euthopiar.ui.settings.tv.TvSettingsToggleRow
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor

@Composable
fun TvProfileSwitcherDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvProfileSwitcherMood")
    val profileManager = remember(context) { ProfileManager.getInstance(context) }
    val profiles by profileManager.profiles.collectAsState()
    val activeProfile by profileManager.activeProfile.collectAsState()

    var editingProfile by remember { mutableStateOf<UserProfile?>(null) }
    var creatingNew by remember { mutableStateOf(false) }
    var pendingUnlock by remember { mutableStateOf<UserProfile?>(null) }
    val initialFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocus.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            TvProfileSwitcherStageCard(
                profiles = profiles,
                activeProfile = activeProfile,
                moodColor = moodColor,
                isAmoled = isAmoled,
                initialFocus = initialFocus,
                onSelectProfile = { profile ->
                    if (profile.id != activeProfile.id) {
                        if (profile.isPinLocked) {
                            pendingUnlock = profile
                        } else {
                            profileManager.unlockProfile(profile.id)
                            profileManager.switchProfile(profile.id)
                        }
                    }
                },
                onEditCurrent = { editingProfile = activeProfile; creatingNew = false },
                onAddProfile = { editingProfile = null; creatingNew = true },
                onDismiss = onDismiss
            )
        }
    }

    if (creatingNew || editingProfile != null) {
        val target = editingProfile
        val canDelete = target != null && profiles.size > 1 && target.type != ProfileType.ADMIN &&
            target.id != "default_user" && target.id != "primary_profile"
        TvProfileStudioDialog(
            existingProfile = target,
            existingProfiles = profiles,
            canDelete = canDelete,
            onDismiss = { editingProfile = null; creatingNew = false },
            onSave = { name, avatarId, role, isKids, plainPin, pinHash ->
                if (target != null) {
                    profileManager.updateProfile(
                        target.copy(
                            name = name,
                            avatarId = avatarId,
                            avatarPresetId = avatarId,
                            type = role,
                            isKids = isKids,
                            pin = plainPin,
                            pinHash = pinHash,
                            isLocked = !pinHash.isNullOrBlank() || !plainPin.isNullOrBlank()
                        )
                    )
                } else {
                    profileManager.addProfile(name = name, avatarPresetId = avatarId, pin = plainPin, pinHash = pinHash, isKids = isKids, type = role)
                }
                editingProfile = null
                creatingNew = false
            },
            onDelete = {
                target?.let { profileManager.deleteProfile(it.id) }
                editingProfile = null
                creatingNew = false
            }
        )
    }

    pendingUnlock?.let { locked ->
        PinChallengeDialog(
            profile = locked,
            onDismissRequest = { pendingUnlock = null },
            onSuccess = {
                profileManager.unlockProfile(locked.id)
                profileManager.switchProfile(locked.id)
                pendingUnlock = null
            }
        )
    }
}

@Composable
private fun TvProfileSwitcherStageCard(
    profiles: List<UserProfile>,
    activeProfile: UserProfile,
    moodColor: Color,
    isAmoled: Boolean,
    initialFocus: FocusRequester,
    onSelectProfile: (UserProfile) -> Unit,
    onEditCurrent: () -> Unit,
    onAddProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape)) {
                    onDismiss(); true
                } else false
            }
            .focusGroup(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 640.dp, max = 780.dp)
                .heroMoodGlassSurface(shape = RoundedCornerShape(24.dp), moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.94f, useWindowBlurTranslucentFill = true)
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(text = "Who's watching?", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = Color.White))
                    Text(text = "Select a profile to switch, or edit the active profile", style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.56f)))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvDialogPillButton(text = "Edit Current", isPrimary = false, onClick = onEditCurrent)
                    TvDialogPillButton(text = "Done", isPrimary = true, onClick = onDismiss)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                profiles.forEach { profile ->
                    val isSelected = profile.id == activeProfile.id
                    TvProfileStageTile(
                        profile = profile,
                        isSelected = isSelected,
                        onClick = { onSelectProfile(profile) },
                        modifier = if (isSelected) Modifier.focusRequester(initialFocus) else Modifier
                    )
                }
                if (profiles.size < 5) {
                    TvAddProfileTile(onClick = onAddProfile)
                }
            }
        }
    }
}

@Composable
private fun TvProfileStageTile(
    profile: UserProfile,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.11f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val fg = if (focused) Color(0xFF0B0B0F) else Color.White
    val subFg = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.54f)

    Column(
        modifier = modifier
            .width(120.dp)
            .clip(shape)
            .background(bg, shape)
            .then(if (isSelected && !focused) Modifier.border(0.75.dp, Color.White.copy(alpha = 0.28f), shape) else Modifier)
            .tvClickable(
                shape = shape,
                focusedScale = 1.04f,
                pressScale = 0.97f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(vertical = 16.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            ProfileAvatarImage(avatarId = profile.avatarId, size = 62.dp, modifier = Modifier.clip(CircleShape))
            if (profile.isPinLocked) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(Color(0xFF0B0B0F)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Outlined.Lock, contentDescription = "Locked", tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
        Text(text = profile.name, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = if (profile.isKids) "Kids" else profile.type.displayName, style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.sp, color = subFg))
    }
}

@Composable
private fun TvAddProfileTile(onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .width(120.dp)
            .clip(shape)
            .background(if (focused) Color.White else Color.White.copy(alpha = 0.04f), shape)
            .tvClickable(
                shape = shape,
                focusedScale = 1.04f,
                pressScale = 0.97f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(vertical = 24.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add profile", tint = if (focused) Color(0xFF0B0B0F) else Color.White, modifier = Modifier.size(32.dp))
        Text(text = "Add Profile", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, color = if (focused) Color(0xFF0B0B0F) else Color.White))
    }
}

@Composable
fun TvProfileStudioDialog(
    existingProfile: UserProfile?,
    existingProfiles: List<UserProfile>,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, avatarId: String, role: ProfileType, isKids: Boolean, pin: String?, pinHash: String?) -> Unit,
    onDelete: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvProfileStudioMood")

    var name by remember { mutableStateOf(existingProfile?.name.orEmpty()) }
    var selectedAvatar by remember { mutableStateOf(existingProfile?.avatarId ?: "avatar_1") }
    var selectedRole by remember { mutableStateOf(existingProfile?.type ?: ProfileType.STANDARD) }
    var isKids by remember { mutableStateOf(existingProfile?.isKidsProfile ?: false) }
    var pinHash by remember { mutableStateOf(existingProfile?.pinHash) }
    var plainPin by remember { mutableStateOf(existingProfile?.pin) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showNameInput by remember { mutableStateOf(false) }
    var showPinCreator by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val saveFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { withFrameNanos { }; runCatching { saveFocus.requestFocus() } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            TvProfileStudioCard(
                isEditing = existingProfile != null,
                name = name,
                errorMsg = errorMsg,
                selectedAvatar = selectedAvatar,
                selectedRole = selectedRole,
                isKids = isKids,
                isPinActive = !pinHash.isNullOrBlank() || !plainPin.isNullOrBlank(),
                canDelete = canDelete,
                moodColor = moodColor,
                isAmoled = isAmoled,
                saveFocus = saveFocus,
                onSelectAvatar = { selectedAvatar = it },
                onOpenNameInput = { showNameInput = true },
                onSelectRole = { selectedRole = it },
                onKidsChange = { isKids = it },
                onPinToggle = { enable -> if (enable) showPinCreator = true else { pinHash = null; plainPin = null } },
                onRequestDelete = { showDeleteConfirm = true },
                onDismiss = onDismiss,
                onSaveClick = {
                    val clean = name.trim()
                    val dup = existingProfiles.any { it.id != existingProfile?.id && it.name.trim().equals(clean, true) }
                    when {
                        clean.isEmpty() -> errorMsg = "Enter a profile name first"
                        dup -> errorMsg = "That profile name is already taken"
                        else -> onSave(clean, selectedAvatar, selectedRole, isKids, plainPin, pinHash)
                    }
                }
            )
        }
    }

    TvProfileStudioSubDialogs(
        existingProfileName = existingProfile?.name.orEmpty(),
        currentName = name,
        showNameInput = showNameInput,
        showPinCreator = showPinCreator,
        showDeleteConfirm = showDeleteConfirm,
        onNameConfirmed = { v -> name = v.take(20); errorMsg = null; showNameInput = false },
        onPinConfirmed = { rawPin -> plainPin = rawPin; pinHash = hashPin(rawPin); showPinCreator = false },
        onDeleteConfirmed = { showDeleteConfirm = false; onDelete() },
        onDismissName = { showNameInput = false },
        onDismissPin = { showPinCreator = false },
        onDismissDelete = { showDeleteConfirm = false }
    )
}

@Composable
private fun TvProfileStudioCard(
    isEditing: Boolean,
    name: String,
    errorMsg: String?,
    selectedAvatar: String,
    selectedRole: ProfileType,
    isKids: Boolean,
    isPinActive: Boolean,
    canDelete: Boolean,
    moodColor: Color,
    isAmoled: Boolean,
    saveFocus: FocusRequester,
    onSelectAvatar: (String) -> Unit,
    onOpenNameInput: () -> Unit,
    onSelectRole: (ProfileType) -> Unit,
    onKidsChange: (Boolean) -> Unit,
    onPinToggle: (Boolean) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit,
    onSaveClick: () -> Unit
) {
    // Two-column horizontal TV sheet: fits 100% inside 540dp viewport with zero scrolling
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape)) {
                    onDismiss(); true
                } else false
            }
            .focusGroup(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 740.dp, max = 820.dp)
                .heroMoodGlassSurface(shape = RoundedCornerShape(24.dp), moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.95f, useWindowBlurTranslucentFill = true)
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = if (isEditing) "Edit Profile" else "New Profile", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 22.sp, color = Color.White))
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
                TvAvatarPresetGridColumn(selectedAvatar = selectedAvatar, displayName = name.ifBlank { "New Profile" }, onSelect = onSelectAvatar, modifier = Modifier.width(248.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TvSettingsActionRow(title = "Profile name", subtitle = errorMsg ?: "Maximum 20 characters", valueText = name.ifBlank { "Enter name" }, onClick = onOpenNameInput)
                    TvSettingsSegmentedRow(title = "Profile role", options = listOf(ProfileType.STANDARD, ProfileType.ADMIN, ProfileType.GUEST), selected = selectedRole, labelProvider = { it.displayName }, onSelected = onSelectRole)
                    TvSettingsToggleRow(title = "Kids profile", subtitle = "Restrict mature titles across discovery", checked = isKids, onCheckedChange = onKidsChange)
                    TvSettingsToggleRow(title = "4-digit PIN lock", subtitle = if (isPinActive) "PIN protection enabled" else "Require PIN on TV startup", checked = isPinActive, showDivider = false, onCheckedChange = onPinToggle)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (canDelete) TvDialogPillButton(text = "Delete Profile", isPrimary = false, onClick = onRequestDelete) else Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvDialogPillButton(text = "Cancel", isPrimary = false, onClick = onDismiss)
                    TvDialogPillButton(text = "Save Profile", isPrimary = true, onClick = onSaveClick, modifier = Modifier.focusRequester(saveFocus))
                }
            }
        }
    }
}

@Composable
private fun TvAvatarPresetGridColumn(
    selectedAvatar: String,
    displayName: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember { defaultAvatarPresets.take(8).chunked(4) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ProfileAvatarImage(avatarId = selectedAvatar, size = 76.dp, modifier = Modifier.clip(CircleShape))
        Text(text = displayName, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowPresets.forEach { preset ->
                        val isSelected = selectedAvatar == preset.id
                        var focused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (focused) 2.5.dp else if (isSelected) 1.5.dp else 0.dp,
                                    color = if (focused) Color.White else if (isSelected) Color.White.copy(alpha = 0.65f) else Color.Transparent,
                                    shape = CircleShape
                                )
                                .tvClickable(
                                    shape = CircleShape,
                                    focusedScale = 1.08f,
                                    unfocusedBorderWidth = 0.dp,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderWidth = 0.dp,
                                    focusedElevation = 0.dp,
                                    onFocusChange = { focused = it },
                                    onClick = { onSelect(preset.id) }
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarImage(avatarId = preset.id, size = 40.dp, modifier = Modifier.clip(CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvProfileStudioSubDialogs(
    existingProfileName: String,
    currentName: String,
    showNameInput: Boolean,
    showPinCreator: Boolean,
    showDeleteConfirm: Boolean,
    onNameConfirmed: (String) -> Unit,
    onPinConfirmed: (String) -> Unit,
    onDeleteConfirmed: () -> Unit,
    onDismissName: () -> Unit,
    onDismissPin: () -> Unit,
    onDismissDelete: () -> Unit
) {
    if (showNameInput) {
        TvSettingsTextInputDialog(
            title = "Profile Name",
            subtitle = "Enter up to 20 characters for this TV profile.",
            initialValue = currentName,
            placeholder = "Living Room",
            confirmText = "Set Name",
            onConfirm = onNameConfirmed,
            onDismiss = onDismissName
        )
    }
    if (showPinCreator) {
        PinCreatorDialog(onDismissRequest = onDismissPin, onPinConfirmed = onPinConfirmed)
    }
    if (showDeleteConfirm) {
        EuthopiarGlassDialog(
            title = "Delete Profile?",
            message = "Removes \"$existingProfileName\" and its watch history and watchlist from this TV.",
            confirmText = "Delete",
            dismissText = "Keep",
            isDestructive = true,
            onConfirm = onDeleteConfirmed,
            onDismiss = onDismissDelete
        )
    }
}
