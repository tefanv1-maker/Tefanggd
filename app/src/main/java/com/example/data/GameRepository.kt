package com.example.data

import android.content.Context
import com.example.data.local.NeonCircuitDao
import com.example.data.local.NeonCircuitDatabase
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.ScoreRecordEntity
import com.example.model.GameMode
import com.example.model.ScoreRecord
import com.example.model.ThaiRankSystem
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(
    private val dao: NeonCircuitDao,
    private val localCache: LocalCacheDataStore
) {
    constructor(context: Context) : this(
        dao = NeonCircuitDatabase.getInstance(context.applicationContext).neonCircuitDao(),
        localCache = LocalCacheDataStore(context.applicationContext)
    )

    fun observeHapticsEnabled(): Flow<Boolean> = localCache.hapticsEnabled
    fun observeHasSeenTutorial(): Flow<Boolean> = localCache.hasSeenTutorial

    suspend fun setHapticsEnabled(enabled: Boolean) {
        localCache.setHapticsEnabled(enabled)
    }

    suspend fun markTutorialSeen() {
        localCache.setTutorialSeen(true)
    }

    fun observeActiveProfile(): Flow<UserProfile?> = dao.observeActiveProfile()
        .map { it?.toDomain() }

    fun observeTopLeaderboard(): Flow<List<UserProfile>> = dao.observeTopProfiles()
        .map { list -> list.map { it.toDomain() } }

    fun observeRecentScores(): Flow<List<ScoreRecord>> = dao.observeRecentScores()
        .map { list -> list.map { it.toDomain() } }

    suspend fun ensureDefaultProfile(): UserProfile {
        val active = dao.getActiveProfileSnapshot()
        if (active != null) return active.toDomain()

        val existingProfiles = dao.getAllProfilesSnapshot()
        if (existingProfiles.isNotEmpty()) {
            val first = existingProfiles.first()
            dao.switchActiveProfile(first.id)
            return first.copy(isActive = true).toDomain()
        }

        val now = System.currentTimeMillis()
        val defaultEntity = PlayerProfileEntity(
            displayName = "ช่างนีออน",
            avatarId = 0,
            totalScore = 0L,
            highestLevel = 1,
            circuitsSolved = 0,
            rankTitle = ThaiRankSystem.rankForScore(0L),
            relaxLevel = 1,
            challengeLevel = 1,
            timeAttackBestScore = 0L,
            isActive = true,
            createdAt = now,
            updatedAt = now
        )
        val newId = dao.insertProfile(defaultEntity)
        return defaultEntity.copy(id = newId).toDomain()
    }

    suspend fun createLocalProfile(displayName: String, avatarId: Int): Result<UserProfile> = runCatching {
        val cleanName = displayName.trim().take(30)
        require(cleanName.isNotEmpty()) { "กรุณากรอกชื่อผู้เล่น 1-30 ตัวอักษร" }
        val now = System.currentTimeMillis()
        dao.deactivateAllProfiles()
        val entity = PlayerProfileEntity(
            displayName = cleanName,
            avatarId = avatarId.coerceIn(0, 11),
            totalScore = 0L,
            highestLevel = 1,
            circuitsSolved = 0,
            rankTitle = ThaiRankSystem.rankForScore(0L),
            relaxLevel = 1,
            challengeLevel = 1,
            timeAttackBestScore = 0L,
            isActive = true,
            createdAt = now,
            updatedAt = now
        )
        val newId = dao.insertProfile(entity)
        entity.copy(id = newId).toDomain()
    }

    suspend fun switchActiveProfile(profileId: Long) {
        dao.switchActiveProfile(profileId)
    }

    suspend fun deleteLocalProfile(profileId: Long): Result<Unit> = runCatching {
        val all = dao.getAllProfilesSnapshot()
        require(all.size > 1) { "ต้องมีผู้เล่นในเครื่องอย่างน้อย 1 คน" }
        val target = all.firstOrNull { it.id == profileId } ?: return@runCatching
        dao.deleteProfileById(target.id)
        if (target.isActive) {
            val next = all.firstOrNull { it.id != profileId }
            if (next != null) {
                dao.switchActiveProfile(next.id)
            }
        }
    }

    suspend fun updateProfileInfo(profileId: Long, displayName: String, avatarId: Int): Result<UserProfile> = runCatching {
        val cleanName = displayName.trim().take(30)
        require(cleanName.isNotEmpty()) { "กรุณากรอกชื่อผู้เล่น 1-30 ตัวอักษร" }
        val existing = dao.getProfileById(profileId) ?: ensureDefaultProfile().toEntity()
        val updated = existing.copy(
            displayName = cleanName,
            avatarId = avatarId.coerceIn(0, 11),
            updatedAt = System.currentTimeMillis()
        )
        dao.updateProfile(updated)
        updated.toDomain()
    }

    suspend fun resetProfileStats(profileId: Long): Result<UserProfile> = runCatching {
        val existing = dao.getProfileById(profileId) ?: ensureDefaultProfile().toEntity()
        val reset = existing.copy(
            totalScore = 0L,
            highestLevel = 1,
            circuitsSolved = 0,
            rankTitle = ThaiRankSystem.rankForScore(0L),
            relaxLevel = 1,
            challengeLevel = 1,
            timeAttackBestScore = 0L,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateProfile(reset)
        dao.deleteRecordsForProfile(reset.id)
        reset.toDomain()
    }

    suspend fun saveLevelCompletion(
        mode: GameMode,
        levelCompleted: Int,
        scoreEarned: Long,
        moves: Int,
        elapsedSeconds: Int,
        bonusNodesPowered: Int,
        timeAttackRunScore: Long,
        currentProfile: UserProfile,
        recordHistoryEntry: Boolean = true
    ): UserProfile {
        val existing = dao.getProfileById(currentProfile.id)
            ?: dao.getActiveProfileSnapshot()
            ?: ensureDefaultProfile().toEntity()

        val now = System.currentTimeMillis()
        val newTotalScore = (existing.totalScore + scoreEarned).coerceAtLeast(0L)
        val newSolved = if (recordHistoryEntry) existing.circuitsSolved + 1 else existing.circuitsSolved
        val newRelaxLevel = if (mode == GameMode.RELAX) {
            maxOf(existing.relaxLevel, levelCompleted + 1)
        } else {
            existing.relaxLevel
        }
        val newChallengeLevel = if (mode == GameMode.CHALLENGE) {
            maxOf(existing.challengeLevel, levelCompleted + 1)
        } else {
            existing.challengeLevel
        }
        val newHighestLevel = maxOf(
            existing.highestLevel,
            levelCompleted,
            newRelaxLevel,
            newChallengeLevel
        )
        val newTimeAttackBest = if (mode == GameMode.TIME_ATTACK) {
            maxOf(existing.timeAttackBestScore, timeAttackRunScore)
        } else {
            existing.timeAttackBestScore
        }
        val newRank = ThaiRankSystem.rankForScore(newTotalScore)

        val updated = existing.copy(
            totalScore = newTotalScore,
            highestLevel = newHighestLevel,
            circuitsSolved = newSolved,
            rankTitle = newRank,
            relaxLevel = newRelaxLevel,
            challengeLevel = newChallengeLevel,
            timeAttackBestScore = newTimeAttackBest,
            updatedAt = now
        )
        dao.updateProfile(updated)

        if (recordHistoryEntry && scoreEarned > 0L) {
            dao.insertScoreRecord(
                ScoreRecordEntity(
                    profileId = updated.id,
                    playerName = updated.displayName,
                    avatarId = updated.avatarId,
                    mode = mode.name,
                    level = levelCompleted,
                    scoreEarned = scoreEarned,
                    moves = moves,
                    elapsedSeconds = elapsedSeconds,
                    bonusNodesPowered = bonusNodesPowered,
                    recordedAt = now
                )
            )
        }
        return updated.toDomain()
    }

    private fun PlayerProfileEntity.toDomain(): UserProfile = UserProfile(
        id = id,
        displayName = displayName,
        avatarId = avatarId,
        totalScore = totalScore,
        highestLevel = highestLevel,
        circuitsSolved = circuitsSolved,
        rankTitle = rankTitle,
        relaxLevel = relaxLevel,
        challengeLevel = challengeLevel,
        timeAttackBestScore = timeAttackBestScore,
        isActive = isActive,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun UserProfile.toEntity(): PlayerProfileEntity = PlayerProfileEntity(
        id = id,
        displayName = displayName,
        avatarId = avatarId,
        totalScore = totalScore,
        highestLevel = highestLevel,
        circuitsSolved = circuitsSolved,
        rankTitle = rankTitle,
        relaxLevel = relaxLevel,
        challengeLevel = challengeLevel,
        timeAttackBestScore = timeAttackBestScore,
        isActive = isActive,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ScoreRecordEntity.toDomain(): ScoreRecord = ScoreRecord(
        id = id,
        profileId = profileId,
        playerName = playerName,
        avatarId = avatarId,
        mode = GameMode.entries.firstOrNull { it.name == mode } ?: GameMode.RELAX,
        level = level,
        scoreEarned = scoreEarned,
        moves = moves,
        elapsedSeconds = elapsedSeconds,
        bonusNodesPowered = bonusNodesPowered,
        recordedAt = recordedAt
    )
}
