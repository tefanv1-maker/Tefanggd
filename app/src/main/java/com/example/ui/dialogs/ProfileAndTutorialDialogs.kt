package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.CyberAvatarCatalog
import com.example.model.UserProfile
import com.example.ui.components.CyberAvatarBadge
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ProfileActionUiState

@Composable
private fun cyberTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = CyberOutline,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextSecondary,
    cursorColor = NeonCyan,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = CyberSurfaceElevated,
    unfocusedContainerColor = CyberSurfaceElevated
)

@Composable
fun ProfileSettingsDialog(
    profile: UserProfile,
    allProfiles: List<UserProfile>,
    hapticsEnabled: Boolean,
    actionState: ProfileActionUiState,
    onToggleHaptics: (Boolean) -> Unit,
    onUpdateProfile: (String, Int) -> Unit,
    onCreateProfile: (String, Int) -> Unit,
    onSwitchProfile: (Long) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onResetStats: () -> Unit,
    onDismiss: () -> Unit
) {
    var editName by remember(profile.id, profile.displayName) { mutableStateOf(profile.displayName) }
    var editAvatarId by remember(profile.id, profile.avatarId) { mutableIntStateOf(profile.avatarId) }

    var showCreateForm by remember { mutableStateOf(false) }
    var newPlayerName by remember { mutableStateOf("") }
    var newPlayerAvatarId by remember { mutableIntStateOf(1) }

    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingDeleteProfile by remember { mutableStateOf<UserProfile?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "โปรไฟล์และการตั้งค่า",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "ปิด", tint = TextSecondary)
                    }
                }

                // Offline Storage Status Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "โหมดออฟไลน์ • ข้อมูลเก็บในเครื่องเท่านั้น",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen
                        )
                    }
                }

                actionState.feedbackMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (actionState.isError) CyberError.copy(alpha = 0.14f) else NeonGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (actionState.isError) CyberError else NeonGreen)
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Edit Current Player Name & Avatar
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it.take(30) },
                    label = { Text("ชื่อผู้เล่นปัจจุบัน") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = NeonCyan) },
                    colors = cyberTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                AvatarPickerGrid(
                    selectedAvatarId = editAvatarId,
                    onSelectAvatar = { editAvatarId = it }
                )

                Button(
                    onClick = { onUpdateProfile(editName, editAvatarId) },
                    enabled = !actionState.isProcessing && editName.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_profile_button")
                ) {
                    Text("บันทึกชื่อและไอคอน", fontWeight = FontWeight.Bold)
                }

                // Haptic Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurfaceElevated
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "สั่นตอบสนองเมื่อแตะท่อ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyberObsidian,
                                checkedTrackColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("haptics_switch")
                        )
                    }
                }

                HorizontalDivider(color = CyberOutline)

                // Multi-player local switcher section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ผู้เล่นในเครื่อง (${allProfiles.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    TextButton(
                        onClick = { showCreateForm = !showCreateForm },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_add_profile_button")
                    ) {
                        Icon(
                            imageVector = if (showCreateForm) Icons.Rounded.Close else Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showCreateForm) "ซ่อน" else "เพิ่มผู้เล่นใหม่",
                            color = NeonAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AnimatedVisibility(visible = showCreateForm) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CyberSurfaceElevated,
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "สร้างโปรไฟล์ผู้เล่นใหม่",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = NeonAmber
                            )
                            OutlinedTextField(
                                value = newPlayerName,
                                onValueChange = { newPlayerName = it.take(30) },
                                label = { Text("ชื่อผู้เล่นใหม่") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = NeonAmber) },
                                colors = cyberTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_profile_name_input")
                            )
                            AvatarPickerGrid(
                                selectedAvatarId = newPlayerAvatarId,
                                onSelectAvatar = { newPlayerAvatarId = it }
                            )
                            Button(
                                onClick = {
                                    onCreateProfile(newPlayerName, newPlayerAvatarId)
                                    newPlayerName = ""
                                    showCreateForm = false
                                },
                                enabled = !actionState.isProcessing && newPlayerName.trim().isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonAmber,
                                    contentColor = CyberObsidian
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("create_profile_button")
                            ) {
                                Text("สร้างผู้เล่น", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val profilesToShow = if (allProfiles.isEmpty()) listOf(profile) else allProfiles
                    profilesToShow.forEach { item ->
                        val isActive = item.id == profile.id
                        LocalProfileRow(
                            item = item,
                            isActive = isActive,
                            canDelete = profilesToShow.size > 1,
                            onSelect = {
                                if (!isActive) onSwitchProfile(item.id)
                            },
                            onRequestDelete = { pendingDeleteProfile = item }
                        )
                    }
                }

                HorizontalDivider(color = CyberOutline)

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberError),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_stats_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("รีเซ็ตสถิติผู้เล่นนี้", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = CyberSurface,
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text("ยืนยันการรีเซ็ตสถิติ", fontWeight = FontWeight.Bold) },
            text = {
                Text("คะแนน ด่านสูงสุด และประวัติการเล่นของ \"${profile.displayName}\" จะถูกรีเซ็ตกลับเป็นค่าเริ่มต้น")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetStats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberError, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_reset_stats_button")
                ) {
                    Text("รีเซ็ตเลย", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("ยกเลิก", color = TextSecondary)
                }
            }
        )
    }

    pendingDeleteProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            containerColor = CyberSurface,
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text("ลบโปรไฟล์ผู้เล่น", fontWeight = FontWeight.Bold) },
            text = {
                Text("ต้องการลบ \"${target.displayName}\" และประวัติการเล่นทั้งหมดของผู้เล่นนี้ออกจากเครื่องหรือไม่?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteProfile = null
                        onDeleteProfile(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberError, contentColor = Color.White)
                ) {
                    Text("ลบโปรไฟล์", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProfile = null }) {
                    Text("ยกเลิก", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AvatarPickerGrid(
    selectedAvatarId: Int,
    onSelectAvatar: (Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        contentPadding = PaddingValues(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
    ) {
        items(CyberAvatarCatalog.avatars, key = { it.id }) { avatar ->
            val selected = avatar.id == selectedAvatarId
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) avatar.accentColor.copy(alpha = 0.24f) else CyberSurfaceElevated
                    )
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) NeonCyan else CyberOutline,
                        shape = CircleShape
                    )
                    .clickable { onSelectAvatar(avatar.id) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = avatar.icon,
                    contentDescription = avatar.nameTh,
                    tint = avatar.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LocalProfileRow(
    item: UserProfile,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) NeonCyan.copy(alpha = 0.14f) else CyberSurfaceElevated,
        border = BorderStroke(1.dp, if (isActive) NeonCyan else CyberOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .testTag("local_profile_row_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CyberAvatarBadge(
                avatarId = item.avatarId,
                size = 38.dp,
                isHighlighted = isActive
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.displayName.ifBlank { "ช่างนีออน" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) NeonCyan else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "ใช้งานอยู่",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${item.totalScore} คะแนน • ด่าน ${item.highestLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            if (canDelete) {
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "ลบผู้เล่น",
                        tint = CyberError.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun TutorialDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CyberSurface,
            border = BorderStroke(1.5.dp, NeonCyan),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "คู่มือการเล่น วงจรนีออน",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "ปิด", tint = TextSecondary)
                    }
                }

                TutorialStepItem(
                    icon = Icons.Rounded.RotateRight,
                    color = NeonCyan,
                    title = "1. แตะเพื่อหมุนท่อ 90 องศา",
                    description = "แตะที่ช่องวงจรใดก็ได้เพื่อหมุนตามเข็มนาฬิกา เชื่อมต่อเส้นทางจากแกนพลังงานตรงกลางให้ครบทุกช่อง"
                )
                TutorialStepItem(
                    icon = Icons.Rounded.Bolt,
                    color = NeonCyan,
                    title = "2. ไฟสว่างสีฟ้านีออน & ไร้จุดรั่ว",
                    description = "ท่อที่เชื่อมต่อถึงแหล่งจ่ายไฟจะสว่างสีฟ้านีออน ส่วนท่อที่ยังไม่ถึงจะเป็นสีเทา ด่านจะผ่านเมื่อไฟเดินครบทุกช่องและจุดรั่วเป็น 0"
                )
                TutorialStepItem(
                    icon = Icons.Rounded.Lock,
                    color = NeonAmber,
                    title = "3. จุดยึดล็อก (ตั้งแต่ด่าน 3 ขึ้นไป)",
                    description = "ช่องที่มีไอคอนแม่กุญแจสีทองจะถูกยึดตายตัว ไม่สามารถหมุนได้ ใช้เป็นจุดอ้างอิงในการวางแผนเชื่อมต่อ"
                )
                TutorialStepItem(
                    icon = Icons.Rounded.Star,
                    color = NeonAmber,
                    title = "4. โหนดพลังงานโบนัส (+50 คะแนน)",
                    description = "ช่องที่มีเพชรสีทองจะมอบโบนัส +50 คะแนนทันทีเมื่อกระแสไฟเดินทางไปถึงและผ่านด่าน"
                )
                TutorialStepItem(
                    icon = Icons.Rounded.Lightbulb,
                    color = NeonBlue,
                    title = "5. ตัวช่วย 2 ครั้งต่อด่าน",
                    description = "หากติดขัด กดปุ่ม 'ตัวช่วย' เพื่อหมุนท่อ 1 ชิ้นให้ตรงตำแหน่งที่ถูกต้องโดยอัตโนมัติ"
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tutorial_close_button")
                ) {
                    Text("เข้าใจแล้ว ลุยเลย!", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TutorialStepItem(
    icon: ImageVector,
    color: Color,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyberSurfaceElevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
