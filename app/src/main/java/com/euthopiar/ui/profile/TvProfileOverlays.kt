package com.euthopiar.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.data.profile.ProfileType
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.data.profile.defaultAvatarPresets
import com.euthopiar.data.profile.hashPin
import com.euthopiar.ui.components.EuthopiarGlassDialog
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.settings.tv.TvSettingsActionRow
import com.euthopiar.ui.settings.tv.TvSettingsSegmentedRow
import com.euthopiar.ui.settings.tv.TvSettingsTextInputDialog
import com.euthopiar.ui.settings.tv.TvSettingsToggleRow
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import dev.chrisbanes.haze.HazeState

@Composable
fun TvProfileSwitcherDialog(
    onDismiss: () -> Unit,
    onManageProfilesClick: (() -> Unit)? = null,
    allowInlineManagement: Boolean = true,
    dismissOnProfileSelect: Boolean = false,
    hazeState: HazeState? = null,
    isAmoled: Boolean = LocalAmoledMode.current,
) {
    val context = LocalContext.current
    val profileManager = remember(context) { ProfileManager.getInstance(context) }
    val profiles by profileManager.profiles.collectAsState()
    val activeProfile by profileManager.activeProfile.collectAsState()

    var editingProfile by remember { mutableStateOf<UserProfile?>(null) }
    var creatingNew by remember { mutableStateOf(false) }
    var pendingUnlock by remember { mutableStateOf<UserProfile?>(null) }
    var invokeManageOnDismiss by remember { mutableStateOf(false) }
    val initialFocus = remember { FocusRequester() }

    CompositionLocalProvider(
        LocalAmoledMode provides isAmoled,
        LocalTvContentFocusMemory provides null
    ) {
        TvModalGlassContainer(
            onDismissRequest = {
                val shouldManage = invokeManageOnDismiss
                invokeManageOnDismiss = false
                if (shouldManage && onManageProfilesClick != null) {
                    onManageProfilesClick()
                } else {
                    onDismiss()
                }
            },
            maxWidth = 820.dp,
            horizontalMargin = 24.dp,
            verticalMargin = 16.dp,
            contentPadding = PaddingValues(28.dp),
            hazeState = hazeState,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            initialFocusRequester = initialFocus
        ) { dismiss ->
            TvProfileSwitcherStageContent(
                profiles = profiles,
                activeProfile = activeProfile,
                allowInlineManagement = allowInlineManagement,
                onManageProfilesClick = onManageProfilesClick,
                initialFocus = initialFocus,
                onSelectProfile = { profile ->
                    if (profile.id != activeProfile.id) {
                        if (profile.isPinLocked) {
                            pendingUnlock = profile
                        } else {
                            profileManager.unlockProfile(profile.id)
                            profileManager.switchProfile(profile.id)
                            if (dismissOnProfileSelect) dismiss()
                        }
                    } else if (dismissOnProfileSelect) {
                        dismiss()
                    }
                },
                onEditCurrent = {
                    editingProfile = activeProfile
                    creatingNew = false
                },
                onAddProfile = {
                    editingProfile = null
                    creatingNew = true
                },
                onManageProfiles = {
                    invokeManageOnDismiss = true
                    dismiss()
                },
                onDismiss = dismiss
            )
        }
    }

    if (allowInlineManagement && (creatingNew || editingProfile != null)) {
        val target = editingProfile
        val canDelete = target != null && profiles.size > 1 && target.type != ProfileType.ADMIN &&
            target.id != "default_user" && target.id != "primary_profile"
        TvProfileStudioDialog(
            existingProfile = target,
            existingProfiles = profiles,
            canDelete = canDelete,
            onDismiss = {
                editingProfile = null
                creatingNew = false
            },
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
                    profileManager.addProfile(
                        name = name,
                        avatarPresetId = avatarId,
                        pin = plainPin,
                        pinHash = pinHash,
                        isKids = isKids,
                        type = role
                    )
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
                if (dismissOnProfileSelect) {
                    onDismiss()
                }
            },
            hazeState = hazeState,
            isAmoled = isAmoled
        )
    }
}

@Composable
private fun TvProfileSwitcherStageContent(
    profiles: List<UserProfile>,
    activeProfile: UserProfile,
    allowInlineManagement: Boolean,
    onManageProfilesClick: (() -> Unit)?,
    initialFocus: FocusRequester,
    onSelectProfile: (UserProfile) -> Unit,
    onEditCurrent: () -> Unit,
    onAddProfile: () -> Unit,
    onManageProfiles: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeIdx = remember(profiles, activeProfile.id) {
        profiles.indexOfFirst { it.id == activeProfile.id }.coerceAtLeast(0)
    }
    var lastTileFocus by remember { mutableStateOf(initialFocus) }
    val footerLeftFocus = remember { FocusRequester() }
    val footerRightFocus = remember { FocusRequester() }
    val hasTwoFooterButtons = allowInlineManagement || onManageProfilesClick != null
    val tileDownTarget = if (hasTwoFooterButtons) footerRightFocus else footerLeftFocus

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Who's watching?",
                style = EuthopiarGlassTokens.HeaderTitle
            )
            Text(
                text = if (allowInlineManagement) {
                    "Select a profile to switch, or edit the active profile"
                } else {
                    "Switch profile to personalize your catalog"
                },
                style = EuthopiarGlassTokens.HeaderSubtitle
            )
        }

        HorizontalDivider(
            thickness = HairlineWidth,
            color = EuthopiarGlassTokens.HairlineDivider
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            itemsIndexed(profiles, key = { _, p -> p.id }) { index, profile ->
                val isSelected = profile.id == activeProfile.id
                val tileRequester = if (index == activeIdx) initialFocus else remember(profile.id) { FocusRequester() }
                TvProfileStageTile(
                    profile = profile,
                    isSelected = isSelected,
                    onClick = { onSelectProfile(profile) },
                    onFocused = { lastTileFocus = tileRequester },
                    modifier = Modifier
                        .focusRequester(tileRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            down = tileDownTarget
                            if (index == 0) left = FocusRequester.Cancel
                            if (index == profiles.lastIndex && !(allowInlineManagement && profiles.size < 5)) {
                                right = FocusRequester.Cancel
                            }
                        }
                )
            }
            if (allowInlineManagement && profiles.size < 5) {
                item(key = "add_profile_tile") {
                    val addRequester = if (profiles.isEmpty()) initialFocus else remember { FocusRequester() }
                    TvAddProfileTile(
                        onClick = onAddProfile,
                        onFocused = { lastTileFocus = addRequester },
                        modifier = Modifier
                            .focusRequester(addRequester)
                            .focusProperties {
                                up = FocusRequester.Cancel
                                down = tileDownTarget
                                if (profiles.isEmpty()) left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = HairlineWidth,
            color = EuthopiarGlassTokens.HairlineDivider
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                allowInlineManagement -> {
                    TvModalPillButton(
                        text = "Edit Current",
                        isPrimary = false,
                        onClick = onEditCurrent,
                        modifier = Modifier
                            .focusRequester(footerLeftFocus)
                            .focusProperties {
                                up = lastTileFocus
                                left = FocusRequester.Cancel
                                right = footerRightFocus
                                down = FocusRequester.Cancel
                            }
                    )
                    TvModalPillButton(
                        text = "Done",
                        isPrimary = true,
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(footerRightFocus)
                            .focusProperties {
                                up = lastTileFocus
                                left = footerLeftFocus
                                right = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                            }
                    )
                }
                onManageProfilesClick != null -> {
                    TvModalPillButton(
                        text = "Cancel",
                        isPrimary = false,
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(footerLeftFocus)
                            .focusProperties {
                                up = lastTileFocus
                                left = FocusRequester.Cancel
                                right = footerRightFocus
                                down = FocusRequester.Cancel
                            }
                    )
                    TvModalPillButton(
                        text = "Manage Profiles",
                        isPrimary = true,
                        icon = LucideIcons.Settings,
                        onClick = onManageProfiles,
                        modifier = Modifier
                            .focusRequester(footerRightFocus)
                            .focusProperties {
                                up = lastTileFocus
                                left = footerLeftFocus
                                right = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                            }
                    )
                }
                else -> {
                    TvModalPillButton(
                        text = "Cancel",
                        isPrimary = false,
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(footerLeftFocus)
                            .focusProperties {
                                up = lastTileFocus
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                            }
                    )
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
    onFocused: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.045f)
    }
    val fg = if (focused) Color(0xFF0B0B0F) else Color.White
    val subFg = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.68f) else EuthopiarGlassTokens.TextWhite72

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 128.dp, minHeight = 148.dp)
            .width(128.dp)
            .tvClickable(
                shape = shape,
                role = Role.Tab,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { nowFocused ->
                    focused = nowFocused
                    if (nowFocused) onFocused()
                },
                onClickLabel = profile.name,
                onClick = onClick
            )
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isSelected && !focused) {
                    Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.30f), shape)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 16.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            ProfileAvatarImage(
                avatarId = profile.avatarId,
                size = 62.dp,
                modifier = Modifier.clip(CircleShape)
            )
            if (profile.isPinLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B0B0F))
                        .border(HairlineWidth, Color.White.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Text(
            text = profile.name,
            style = AppTypography.labelLarge.copy(
                fontWeight = if (isSelected || focused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 16.sp,
                color = fg
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (profile.isKids) "Kids" else profile.type.displayName,
            style = AppTypography.bodySmall.copy(
                fontSize = 16.sp,
                color = subFg
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvAddProfileTile(
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val fg = if (focused) Color(0xFF0B0B0F) else Color.White

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 128.dp, minHeight = 148.dp)
            .width(128.dp)
            .tvClickable(
                shape = shape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { nowFocused ->
                    focused = nowFocused
                    if (nowFocused) onFocused()
                },
                onClickLabel = "Add Profile",
                onClick = onClick
            )
            .clip(shape)
            .background(if (focused) Color.White else Color.White.copy(alpha = 0.045f), shape)
            .then(
                if (!focused) Modifier.border(HairlineWidth, EuthopiarGlassTokens.HairlineBorder, shape)
                else Modifier
            )
            .padding(vertical = 24.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = LucideIcons.Add,
            contentDescription = "Add profile",
            tint = fg,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = "Add Profile",
            style = AppTypography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = fg
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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

    CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        TvModalGlassContainer(
            onDismissRequest = onDismiss,
            maxWidth = 860.dp,
            horizontalMargin = 20.dp,
            verticalMargin = 16.dp,
            contentPadding = PaddingValues(26.dp),
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            initialFocusRequester = saveFocus
        ) { dismiss ->
            TvProfileStudioCard(
                isEditing = existingProfile != null,
                name = name,
                errorMsg = errorMsg,
                selectedAvatar = selectedAvatar,
                selectedRole = selectedRole,
                isKids = isKids,
                isPinActive = !pinHash.isNullOrBlank() || !plainPin.isNullOrBlank(),
                canDelete = canDelete,
                saveFocus = saveFocus,
                onSelectAvatar = { selectedAvatar = it },
                onOpenNameInput = { showNameInput = true },
                onSelectRole = { selectedRole = it },
                onKidsChange = { isKids = it },
                onPinToggle = { enable ->
                    if (enable) {
                        showPinCreator = true
                    } else {
                        pinHash = null
                        plainPin = null
                    }
                },
                onRequestDelete = { showDeleteConfirm = true },
                onDismiss = dismiss,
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
        onNameConfirmed = { v ->
            name = v.take(20)
            errorMsg = null
            showNameInput = false
        },
        onPinConfirmed = { rawPin ->
            plainPin = rawPin
            pinHash = hashPin(rawPin)
            showPinCreator = false
        },
        onDeleteConfirmed = {
            showDeleteConfirm = false
            onDelete()
        },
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
    val deleteFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isEditing) "Edit Profile" else "New Profile",
            style = EuthopiarGlassTokens.HeaderTitle
        )
        HorizontalDivider(
            thickness = HairlineWidth,
            color = EuthopiarGlassTokens.HairlineDivider
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Top
        ) {
            TvAvatarPresetGridColumn(
                selectedAvatar = selectedAvatar,
                displayName = name.ifBlank { "New Profile" },
                onSelect = onSelectAvatar,
                modifier = Modifier.width(248.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TvSettingsActionRow(
                    title = "Profile name",
                    subtitle = errorMsg ?: "Maximum 20 characters",
                    valueText = name.ifBlank { "Enter name" },
                    onClick = onOpenNameInput
                )
                TvSettingsSegmentedRow(
                    title = "Profile role",
                    options = listOf(ProfileType.STANDARD, ProfileType.ADMIN, ProfileType.GUEST),
                    selected = selectedRole,
                    labelProvider = { it.displayName },
                    onSelected = onSelectRole
                )
                TvSettingsToggleRow(
                    title = "Kids profile",
                    subtitle = "Restrict mature titles across discovery",
                    checked = isKids,
                    onCheckedChange = onKidsChange
                )
                TvSettingsToggleRow(
                    title = "4-digit PIN lock",
                    subtitle = if (isPinActive) "PIN protection enabled" else "Require PIN on TV startup",
                    checked = isPinActive,
                    showDivider = false,
                    onCheckedChange = onPinToggle
                )
            }
        }
        HorizontalDivider(
            thickness = HairlineWidth,
            color = EuthopiarGlassTokens.HairlineDivider
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canDelete) {
                TvModalPillButton(
                    text = "Delete Profile",
                    isPrimary = false,
                    isDestructive = true,
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .focusRequester(deleteFocus)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = cancelFocus
                            down = FocusRequester.Cancel
                        }
                )
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvModalPillButton(
                    text = "Cancel",
                    isPrimary = false,
                    onClick = onDismiss,
                    modifier = Modifier
                        .focusRequester(cancelFocus)
                        .focusProperties {
                            left = if (canDelete) deleteFocus else FocusRequester.Cancel
                            right = saveFocus
                            down = FocusRequester.Cancel
                        }
                )
                TvModalPillButton(
                    text = "Save Profile",
                    isPrimary = true,
                    onClick = onSaveClick,
                    modifier = Modifier
                        .focusRequester(saveFocus)
                        .focusProperties {
                            left = cancelFocus
                            right = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                        }
                )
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
            .border(HairlineWidth, EuthopiarGlassTokens.HairlineBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProfileAvatarImage(
            avatarId = selectedAvatar,
            size = 76.dp,
            modifier = Modifier.clip(CircleShape)
        )
        Text(
            text = displayName,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = Color.White
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowPresets.forEach { preset ->
                        val isSelected = selectedAvatar == preset.id
                        var focused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = Dimens.minTouchTarget, minHeight = Dimens.minTouchTarget)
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
                                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                    unfocusedBorderWidth = 0.dp,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderWidth = 0.dp,
                                    focusedElevation = 0.dp,
                                    onFocusChange = { focused = it },
                                    onClickLabel = preset.label,
                                    onClick = { onSelect(preset.id) }
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarImage(
                                avatarId = preset.id,
                                size = 40.dp,
                                modifier = Modifier.clip(CircleShape)
                            )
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
