package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Token
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class GameMode(
    val titleTh: String,
    val subtitleTh: String,
    val gridSize: Int,
    val targetSeconds: Int?
) {
    RELAX(
        titleTh = "โหมดผ่อนคลาย",
        subtitleTh = "ตาราง 5×5 • ไม่จำกัดเวลา • เล่นเพลินไร้แรงกดดัน",
        gridSize = 5,
        targetSeconds = null
    ),
    CHALLENGE(
        titleTh = "โหมดท้าทาย",
        subtitleTh = "ตาราง 7×7 • แข่งกับเวลาเป้าหมาย • รับโบนัสความเร็ว",
        gridSize = 7,
        targetSeconds = 90
    ),
    TIME_ATTACK(
        titleTh = "โหมดจับเวลา 60 วิ",
        subtitleTh = "ตาราง 5×5 • พิชิตให้ได้มากที่สุดภายใน 60 วินาที",
        gridSize = 5,
        targetSeconds = 60
    )
}

enum class Direction(val bit: Int, val dRow: Int, val dCol: Int) {
    NORTH(1, -1, 0),
    EAST(2, 0, 1),
    SOUTH(4, 1, 0),
    WEST(8, 0, -1);

    fun opposite(): Direction = when (this) {
        NORTH -> SOUTH
        EAST -> WEST
        SOUTH -> NORTH
        WEST -> EAST
    }
}

fun rotateMaskClockwise(mask: Int, steps: Int): Int {
    var result = mask and 0xF
    val normalized = ((steps % 4) + 4) % 4
    repeat(normalized) {
        var next = 0
        if ((result and Direction.NORTH.bit) != 0) next = next or Direction.EAST.bit
        if ((result and Direction.EAST.bit) != 0) next = next or Direction.SOUTH.bit
        if ((result and Direction.SOUTH.bit) != 0) next = next or Direction.WEST.bit
        if ((result and Direction.WEST.bit) != 0) next = next or Direction.NORTH.bit
        result = next
    }
    return result
}

data class CircuitTile(
    val row: Int,
    val col: Int,
    val baseMask: Int,
    val rotation: Int = 0,
    val solutionRotation: Int = 0,
    val isSource: Boolean = false,
    val isAnchor: Boolean = false,
    val isBonusNode: Boolean = false,
    val isPowered: Boolean = false,
    val isHinted: Boolean = false,
    val tapCount: Int = 0
) {
    val activeMask: Int
        get() = rotateMaskClockwise(baseMask, rotation)

    val solutionMask: Int
        get() = rotateMaskClockwise(baseMask, solutionRotation)

    val isSymmetricAllAround: Boolean
        get() = baseMask == 0xF || baseMask == 0
}

data class CircuitBoardState(
    val mode: GameMode,
    val level: Int,
    val gridSize: Int,
    val tiles: List<CircuitTile>,
    val sourceRow: Int,
    val sourceCol: Int,
    val poweredCount: Int,
    val totalPipeCount: Int,
    val leakCount: Int,
    val bonusNodesPowered: Int,
    val totalBonusNodes: Int,
    val hintsRemaining: Int = 2,
    val moves: Int = 0,
    val solved: Boolean = false
)

data class UserProfile(
    val id: Long = 0L,
    val displayName: String = "ช่างนีออน",
    val avatarId: Int = 0,
    val totalScore: Long = 0L,
    val highestLevel: Int = 1,
    val circuitsSolved: Int = 0,
    val rankTitle: String = "ช่างฝึกหัดนีออน",
    val relaxLevel: Int = 1,
    val challengeLevel: Int = 1,
    val timeAttackBestScore: Long = 0L,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ScoreRecord(
    val id: Long = 0L,
    val profileId: Long = 0L,
    val playerName: String = "ช่างนีออน",
    val avatarId: Int = 0,
    val mode: GameMode = GameMode.RELAX,
    val level: Int = 1,
    val scoreEarned: Long = 0L,
    val moves: Int = 0,
    val elapsedSeconds: Int = 0,
    val bonusNodesPowered: Int = 0,
    val recordedAt: Long = System.currentTimeMillis()
)

data class CyberAvatar(
    val id: Int,
    val nameTh: String,
    val icon: ImageVector,
    val accentColor: Color
)

object CyberAvatarCatalog {
    val avatars: List<CyberAvatar> = listOf(
        CyberAvatar(0, "แกนพลังงาน", Icons.Rounded.Bolt, Color(0xFF00F5D4)),
        CyberAvatar(1, "หุ่นยนต์ไซเบอร์", Icons.Rounded.SmartToy, Color(0xFF00BBF9)),
        CyberAvatar(2, "ชิปควอนตัม", Icons.Rounded.Memory, Color(0xFFFEE440)),
        CyberAvatar(3, "เรดาร์คลื่นแสง", Icons.Rounded.Radar, Color(0xFFF15BB5)),
        CyberAvatar(4, "วิศวกรเทอร์มินัล", Icons.Rounded.Terminal, Color(0xFF00E676)),
        CyberAvatar(5, "โมดูลจรวด", Icons.Rounded.RocketLaunch, Color(0xFFFF9E44)),
        CyberAvatar(6, "ผู้พิทักษ์ระบบ", Icons.Rounded.Security, Color(0xFF9B5DE5)),
        CyberAvatar(7, "ดาวเทียมวงจร", Icons.Rounded.SatelliteAlt, Color(0xFF38BDF8)),
        CyberAvatar(8, "แขนกลอัจฉริยะ", Icons.Rounded.PrecisionManufacturing, Color(0xFFFB7185)),
        CyberAvatar(9, "ข้อต่อพลาสมา", Icons.Rounded.SettingsInputComponent, Color(0xFF34D399)),
        CyberAvatar(10, "โทเค็นดิจิทัล", Icons.Rounded.Token, Color(0xFFA78BFA)),
        CyberAvatar(11, "ประกายนีออน", Icons.Rounded.AutoAwesome, Color(0xFFFACC15))
    )

    fun byId(id: Int): CyberAvatar = avatars.getOrElse(id) { avatars.first() }
}

object ThaiRankSystem {
    fun rankForScore(totalScore: Long): String = when {
        totalScore >= 10000L -> "ปรมาจารย์ควอนตัมนีออน"
        totalScore >= 5000L -> "สถาปนิกวงจรแสงระดับสูง"
        totalScore >= 2500L -> "หัวหน้าวิศวกรไซเบอร์"
        totalScore >= 1000L -> "วิศวกรระบบไฟฟ้า"
        totalScore >= 350L -> "ช่างเทคนิคสายฟ้า"
        else -> "ช่างฝึกหัดนีออน"
    }
}
