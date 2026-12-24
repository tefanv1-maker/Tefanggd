package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.CircuitGenerator
import com.example.model.CircuitBoardState
import com.example.model.CircuitTile
import com.example.model.Direction
import com.example.model.GameMode
import com.example.ui.components.CyberGridBackdrop
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanGlow
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.SlateUnpowered
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameplayUiState
import com.example.viewmodel.LevelCompleteSummary
import com.example.viewmodel.TimeAttackSummary

@Composable
fun GameScreen(
    state: GameplayUiState,
    hapticsEnabled: Boolean,
    onTileTapped: (Int, Int) -> Boolean,
    onUseHint: () -> Boolean,
    onResetBoard: () -> Unit,
    onNextLevel: () -> Unit,
    onRestartTimeAttack: () -> Unit,
    onExit: () -> Unit,
    onOpenTutorial: () -> Unit
) {
    BackHandler(onBack = onExit)

    val haptic = LocalHapticFeedback.current
    val board = state.board ?: return

    LaunchedEffect(board.solved) {
        if (board.solved && hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(state.lockedTileRejectTick) {
        if (state.lockedTileRejectTick > 0 && hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "circuitPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        CyberGridBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar & Telemetry HUD
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "กลับหน้าหลัก",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = board.mode.titleTh,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                        Text(
                            text = "ด่านที่ ${board.level} • ตาราง ${board.gridSize}×${board.gridSize}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    // Timer / Score badge
                    when (board.mode) {
                        GameMode.RELAX -> {
                            HudBadge(
                                icon = Icons.Rounded.Bolt,
                                label = "เดิน ${board.moves} ครั้ง",
                                color = NeonCyan
                            )
                        }
                        GameMode.CHALLENGE -> {
                            val rem = state.remainingSeconds ?: 0
                            HudBadge(
                                icon = Icons.Rounded.Timer,
                                label = "เป้าหมาย ${rem}วิ",
                                color = if (rem <= 15) NeonAmber else NeonBlue
                            )
                        }
                        GameMode.TIME_ATTACK -> {
                            val rem = state.remainingSeconds ?: 0
                            HudBadge(
                                icon = Icons.Rounded.Timer,
                                label = "${rem}วิ • ${state.timeAttackScore} แต้ม",
                                color = if (rem <= 10) CyberError else NeonMagenta
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = "คู่มือการเล่น",
                            tint = NeonAmber
                        )
                    }
                }

                // Live BFS Circuit Status Bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurface,
                    border = BorderStroke(
                        1.dp,
                        if (board.solved) NeonCyan else CyberOutline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ไฟเดินแล้ว ${board.poweredCount}/${board.totalPipeCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (board.poweredCount == board.totalPipeCount) NeonCyan else Color.White
                        )
                        if (board.totalBonusNodes > 0) {
                            Text(
                                text = "โหนดโบนัส ${board.bonusNodesPowered}/${board.totalBonusNodes} (+50)",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonAmber
                            )
                        }
                        Text(
                            text = if (board.leakCount == 0) "จุดรั่ว 0" else "จุดรั่ว ${board.leakCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (board.leakCount == 0) NeonGreen else CyberError
                        )
                    }
                }
            }

            // Center Circuit Board
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxBoardSide = minOf(maxWidth, maxHeight, 520.dp)
                Surface(
                    modifier = Modifier
                        .size(maxBoardSide)
                        .aspectRatio(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = CyberSurface,
                    border = BorderStroke(
                        width = if (board.solved) 2.5.dp else 1.5.dp,
                        color = if (board.solved) NeonCyan else CyberOutline
                    )
                ) {
                    CircuitGridBoard(
                        board = board,
                        pulseAlpha = pulseAlpha,
                        onCellClick = { r, c ->
                            val rotated = onTileTapped(r, c)
                            if (rotated && hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
            }

            // Bottom Action Controls
            Row(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (onUseHint() && hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    enabled = board.hintsRemaining > 0 && !board.solved,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (board.hintsRemaining > 0) NeonAmber else CyberOutline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CyberSurface,
                        contentColor = NeonAmber
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                        .testTag("hint_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = "ตัวช่วย",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ตัวช่วย (${board.hintsRemaining})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onResetBoard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CyberOutline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CyberSurface,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("reset_board_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "สุ่มใหม่",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "กระดานใหม่",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Level Complete Dialog
        state.levelCompleteSummary?.let { summary ->
            LevelCompleteDialog(
                summary = summary,
                onNextLevel = onNextLevel,
                onExitHome = onExit
            )
        }

        // Time Attack Summary Dialog
        state.timeAttackSummary?.let { taSummary ->
            TimeAttackSummaryDialog(
                summary = taSummary,
                onPlayAgain = onRestartTimeAttack,
                onExitHome = onExit
            )
        }
    }
}

@Composable
private fun HudBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CircuitGridBoard(
    board: CircuitBoardState,
    pulseAlpha: Float,
    onCellClick: (Int, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (r in 0 until board.gridSize) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (c in 0 until board.gridSize) {
                    val tile = board.tiles[r * board.gridSize + c]
                    CircuitTileCell(
                        board = board,
                        tile = tile,
                        pulseAlpha = pulseAlpha,
                        onClick = { onCellClick(r, c) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun CircuitTileCell(
    board: CircuitBoardState,
    tile: CircuitTile,
    pulseAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedAngle by animateFloatAsState(
        targetValue = tile.tapCount * 90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tileRotation_${tile.row}_${tile.col}"
    )

    val tileBg = when {
        tile.isSource -> Color(0xFF0A2A2A)
        tile.isAnchor -> Color(0xFF262A36)
        tile.isHinted -> Color(0xFF1A2B2E)
        else -> CyberObsidian
    }

    val tileBorder = when {
        tile.isSource -> NeonCyan.copy(alpha = 0.85f)
        tile.isAnchor -> NeonAmber.copy(alpha = 0.55f)
        tile.isHinted -> NeonCyan.copy(alpha = 0.45f)
        tile.isPowered -> NeonCyan.copy(alpha = 0.22f)
        else -> Color(0xFF282C3A)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tileBg)
            .border(width = 1.dp, color = tileBorder, shape = RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("tile_${tile.row}_${tile.col}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeMain = size.minDimension * 0.20f
            val strokeGlow = size.minDimension * 0.40f
            val strokeInner = size.minDimension * 0.08f

            // Rotate the baseMask pipes smoothly around tile center
            rotate(degrees = animatedAngle, pivot = center) {
                drawPipeMask(
                    mask = tile.baseMask,
                    isPowered = tile.isPowered,
                    pulseAlpha = pulseAlpha,
                    strokeMain = strokeMain,
                    strokeGlow = strokeGlow,
                    strokeInner = strokeInner
                )
            }

            // Draw subtle leak spark indicators on currently mismatched open ports
            if (tile.isPowered && !board.solved) {
                for (dir in Direction.entries) {
                    if (CircuitGenerator.hasOpenPortLeak(board, tile, dir)) {
                        val tip = when (dir) {
                            Direction.NORTH -> Offset(center.x, size.height * 0.08f)
                            Direction.EAST -> Offset(size.width * 0.92f, center.y)
                            Direction.SOUTH -> Offset(center.x, size.height * 0.92f)
                            Direction.WEST -> Offset(size.width * 0.08f, center.y)
                        }
                        drawCircle(
                            color = CyberError.copy(alpha = 0.35f * pulseAlpha),
                            radius = size.minDimension * 0.11f,
                            center = tip
                        )
                        drawCircle(
                            color = CyberError,
                            radius = size.minDimension * 0.055f,
                            center = tip
                        )
                    }
                }
            }

            // Center Power Source Reactor Core
            if (tile.isSource) {
                val outerR = size.minDimension * 0.30f
                drawCircle(
                    color = NeonCyan.copy(alpha = 0.28f * pulseAlpha),
                    radius = outerR * 1.25f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF062020),
                    radius = outerR,
                    center = center
                )
                drawCircle(
                    color = NeonCyan,
                    radius = outerR,
                    center = center,
                    style = Stroke(width = size.minDimension * 0.07f)
                )
                drawCircle(
                    color = NeonCyanGlow,
                    radius = size.minDimension * 0.12f,
                    center = center
                )
            } else if (tile.isBonusNode) {
                // Bonus Energy Node (+50 pts) diamond capacitor
                val r = size.minDimension * 0.22f
                val diamond = Path().apply {
                    moveTo(center.x, center.y - r)
                    lineTo(center.x + r, center.y)
                    lineTo(center.x, center.y + r)
                    lineTo(center.x - r, center.y)
                    close()
                }
                val nodeColor = if (tile.isPowered) NeonAmber else Color(0xFF7B6C24)
                if (tile.isPowered) {
                    drawCircle(
                        color = NeonAmber.copy(alpha = 0.32f * pulseAlpha),
                        radius = r * 1.4f,
                        center = center
                    )
                }
                drawPath(path = diamond, color = nodeColor)
                drawPath(
                    path = diamond,
                    color = Color.White.copy(alpha = if (tile.isPowered) 0.9f else 0.3f),
                    style = Stroke(width = size.minDimension * 0.035f)
                )
            }

            // Anchor metallic corner rivets
            if (tile.isAnchor) {
                val inset = size.minDimension * 0.14f
                val rivetR = size.minDimension * 0.042f
                val rivetColor = NeonAmber.copy(alpha = 0.75f)
                drawCircle(rivetColor, rivetR, Offset(inset, inset))
                drawCircle(rivetColor, rivetR, Offset(size.width - inset, inset))
                drawCircle(rivetColor, rivetR, Offset(inset, size.height - inset))
                drawCircle(rivetColor, rivetR, Offset(size.width - inset, size.height - inset))
            }
        }

        if (tile.isAnchor) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CyberObsidian.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "จุดยึดล็อก",
                    tint = NeonAmber,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawPipeMask(
    mask: Int,
    isPowered: Boolean,
    pulseAlpha: Float,
    strokeMain: Float,
    strokeGlow: Float,
    strokeInner: Float
) {
    val w = size.width
    val h = size.height
    val center = Offset(w / 2f, h / 2f)
    val endpoints = buildList {
        if ((mask and Direction.NORTH.bit) != 0) add(Offset(center.x, 0f))
        if ((mask and Direction.EAST.bit) != 0) add(Offset(w, center.y))
        if ((mask and Direction.SOUTH.bit) != 0) add(Offset(center.x, h))
        if ((mask and Direction.WEST.bit) != 0) add(Offset(0f, center.y))
    }

    val mainColor = if (isPowered) NeonCyan else SlateUnpowered
    val innerColor = if (isPowered) NeonCyanGlow else Color(0xFF2D3442)

    if (isPowered) {
        for (end in endpoints) {
            drawLine(
                color = NeonCyan.copy(alpha = 0.24f * pulseAlpha),
                start = center,
                end = end,
                strokeWidth = strokeGlow,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = NeonCyan.copy(alpha = 0.24f * pulseAlpha),
            radius = strokeGlow * 0.55f,
            center = center
        )
    }

    for (end in endpoints) {
        drawLine(
            color = mainColor,
            start = center,
            end = end,
            strokeWidth = strokeMain,
            cap = StrokeCap.Round
        )
    }

    if (endpoints.isNotEmpty()) {
        drawCircle(
            color = mainColor,
            radius = strokeMain * 0.58f,
            center = center
        )
    }

    for (end in endpoints) {
        drawLine(
            color = innerColor,
            start = center,
            end = end,
            strokeWidth = strokeInner,
            cap = StrokeCap.Round
        )
    }

    if (endpoints.size == 1) {
        // Terminal node cap
        drawCircle(
            color = mainColor,
            radius = strokeMain * 0.85f,
            center = center
        )
        drawCircle(
            color = innerColor,
            radius = strokeMain * 0.42f,
            center = center
        )
    }
}

@Composable
private fun LevelCompleteDialog(
    summary: LevelCompleteSummary,
    onNextLevel: () -> Unit,
    onExitHome: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CyberSurface,
            border = BorderStroke(1.5.dp, NeonCyan)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(NeonCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "สำเร็จ",
                        tint = NeonCyan,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Text(
                    text = "เชื่อมต่อวงจรสำเร็จ!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                Text(
                    text = "${summary.mode.titleTh} • ด่านที่ ${summary.level}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoreLine("คะแนนผ่านด่าน", "+${summary.baseScore}", Color.White)
                        if (summary.nodeBonus > 0) {
                            ScoreLine("โบนัสโหนดพลังงาน", "+${summary.nodeBonus}", NeonAmber)
                        }
                        if (summary.timeBonus > 0) {
                            ScoreLine("โบนัสความเร็ว", "+${summary.timeBonus}", NeonBlue)
                        }
                        ScoreLine("รวมคะแนนที่ได้รับ", "+${summary.totalEarned}", NeonCyan, bold = true)
                    }
                }

                AnimatedVisibility(visible = summary.rankPromoted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonAmber.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonAmber)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "เลื่อนยศใหม่: ${summary.newRank}",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "บันทึกสถิติในเครื่องแล้ว",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onNextLevel,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = Color(0xFF00201B)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("next_level_button")
                ) {
                    Text(
                        text = "ไปด่านถัดไป (ด่าน ${summary.level + 1})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onExitHome,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CyberOutline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("กลับหน้าหลัก", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TimeAttackSummaryDialog(
    summary: TimeAttackSummary,
    onPlayAgain: () -> Unit,
    onExitHome: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CyberSurface,
            border = BorderStroke(1.5.dp, NeonMagenta)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "หมดเวลา",
                    tint = NeonMagenta,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "หมดเวลา 60 วินาที!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = NeonMagenta
                )
                if (summary.isNewBest) {
                    Text(
                        text = "ทำลายสถิติสูงสุดใหม่ของคุณ!",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoreLine("วงจรที่แก้ได้ในรอบนี้", "${summary.circuitsSolved} วงจร", Color.White)
                        ScoreLine("คะแนนรวมในรอบ 60 วิ", "${summary.totalRunScore} แต้ม", NeonCyan, bold = true)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "บันทึกสถิติในเครื่องแล้ว",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonMagenta,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("ท้าทายอีกครั้ง (60 วิ)", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onExitHome,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CyberOutline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("กลับหน้าหลัก")
                }
            }
        }
    }
}

@Composable
private fun ScoreLine(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (bold) Color.White else TextSecondary,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}
