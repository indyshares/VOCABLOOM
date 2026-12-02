package com.example.domain.logic

import com.example.domain.model.Achievement
import com.example.domain.model.AchievementCategory
import com.example.domain.model.AchievementTier
import com.example.domain.model.EmblemShape
import com.example.domain.model.LearningJourneyRealm
import com.example.domain.model.LevelInfo
import com.example.domain.model.MascotMood
import com.example.domain.model.PartOfSpeech
import com.example.domain.model.QuestDifficulty
import com.example.domain.model.QuestProgress
import com.example.domain.model.WordbookCatalog
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object GamificationEngine {

    const val MAX_LEVEL = 100

    fun xpRequiredForLevel(level: Int): Int {
        val safeLevel = level.coerceIn(1, MAX_LEVEL)
        return 100 + 25 * (safeLevel - 1)
    }

    fun computeLevelInfo(totalXp: Int): LevelInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        var level = 1
        var thresholdStart = 0
        var stepSize = xpRequiredForLevel(1)

        while (level < MAX_LEVEL && safeXp >= thresholdStart + stepSize) {
            thresholdStart += stepSize
            level += 1
            stepSize = xpRequiredForLevel(level)
        }

        val xpIntoLevel = if (level >= MAX_LEVEL) stepSize else (safeXp - thresholdStart)
        val rank = com.example.domain.model.PlayerRank.forLevel(level)
        val title = "${rank.titleEn} • Lv.$level"
        val fraction = if (level >= MAX_LEVEL) 1f else (xpIntoLevel.toFloat() / stepSize.toFloat()).coerceIn(0f, 1f)

        return LevelInfo(
            level = level,
            title = title,
            currentLevelXp = xpIntoLevel,
            nextLevelRequiredXp = stepSize,
            progressFraction = fraction
        )
    }

    fun buildLevelMilestones(
        claimedLevels: Set<Int> = emptySet()
    ): List<com.example.domain.model.LevelMilestoneReward> {
        val milestoneLevels = buildList {
            for (lvl in 1..MAX_LEVEL) {
                val isRankBoundary = lvl in listOf(1, 11, 26, 41, 56, 71, 86, 100)
                if (lvl % 5 == 0 || isRankBoundary) add(lvl)
            }
        }.distinct().sorted()

        val milestoneCosmetics = mapOf(
            1 to "cos_outfit_001",
            5 to "cos_headwear_005",
            10 to "cos_frame_010",
            11 to "cos_outfit_011",
            15 to "cos_companion_015",
            20 to "cos_flashcard_theme_020",
            25 to "cos_aura_trail_025",
            26 to "cos_outfit_026",
            30 to "cos_correct_effect_030",
            35 to "cos_emote_pose_035",
            40 to "cos_profile_background_040",
            41 to "cos_outfit_041",
            45 to "cos_learning_scene_045",
            50 to "cos_frame_050",
            55 to "cos_companion_055",
            56 to "cos_outfit_056",
            60 to "cos_aura_trail_060",
            65 to "cos_headwear_065",
            70 to "cos_sound_pack_070",
            71 to "cos_outfit_071",
            75 to "cos_correct_effect_075",
            80 to "cos_learning_scene_080",
            85 to "cos_companion_085",
            86 to "cos_outfit_086",
            90 to "cos_aura_trail_090",
            95 to "cos_frame_095",
            100 to "cos_outfit_100"
        )

        return milestoneLevels.map { lvl ->
            val rank = com.example.domain.model.PlayerRank.forLevel(lvl)
            val isRankTransition = lvl in listOf(1, 11, 26, 41, 56, 71, 86)
            val isMajorTen = lvl % 10 == 0
            val coins = when {
                lvl == 100 -> 1000
                isMajorTen -> 120 + lvl
                isRankTransition -> 90 + lvl
                else -> 40 + (lvl / 2)
            }
            val freeCosmetic = milestoneCosmetics[lvl]
            val titleEn = if (isRankTransition || lvl == 100) "${rank.symbol} ${rank.titleEn}" else null
            val titleTh = if (isRankTransition || lvl == 100) "${rank.symbol} ${rank.titleTh}" else null
            val descTh = buildString {
                append("รับฟรี $coins เหรียญ")
                if (freeCosmetic != null) append(" + ไอเทมพิเศษ")
                if (titleTh != null) append(" + ฉายา $titleTh")
            }
            val descEn = buildString {
                append("Free $coins Coins")
                if (freeCosmetic != null) append(" + Exclusive Item")
                if (titleEn != null) append(" + Title $titleEn")
            }
            com.example.domain.model.LevelMilestoneReward(
                level = lvl,
                rank = rank,
                freeCoinBonus = coins,
                freeCosmeticItemId = freeCosmetic,
                titleUnlockedEn = titleEn,
                titleUnlockedTh = titleTh,
                descriptionTh = descTh,
                descriptionEn = descEn,
                isClaimed = lvl in claimedLevels
            )
        }
    }

    fun updateStreak(
        currentStreak: Int,
        longestStreak: Int,
        lastActiveDate: String?,
        todayDate: String
    ): Pair<Int, Int> {
        if (lastActiveDate == null) {
            return 1 to maxOf(1, longestStreak)
        }
        if (lastActiveDate == todayDate) {
            val safeCurrent = maxOf(1, currentStreak)
            return safeCurrent to maxOf(safeCurrent, longestStreak)
        }
        return try {
            val prev = LocalDate.parse(lastActiveDate)
            val today = LocalDate.parse(todayDate)
            val diff = ChronoUnit.DAYS.between(prev, today)
            val newStreak = if (diff == 1L) currentStreak + 1 else 1
            newStreak to maxOf(newStreak, longestStreak)
        } catch (_: Exception) {
            1 to maxOf(1, longestStreak)
        }
    }

    fun computeMascotMood(
        currentStreak: Int,
        todayActivityCount: Int,
        justCelebrated: Boolean = false
    ): MascotMood {
        if (justCelebrated) return MascotMood.CELEBRATING
        if (currentStreak == 0 && todayActivityCount == 0) return MascotMood.SLEEPY
        if (currentStreak >= 3 && todayActivityCount > 0) return MascotMood.CELEBRATING
        return MascotMood.HAPPY
    }

    fun dailyRewardForCycleDay(dayCycle: Int): Pair<Int, Int> {
        // Returns (xpReward, coinReward) for Days 1..7
        return when (dayCycle.coerceIn(1, 7)) {
            1 -> 20 to 15
            2 -> 30 to 20
            3 -> 40 to 30
            4 -> 50 to 40
            5 -> 65 to 50
            6 -> 80 to 65
            else -> 120 to 100
        }
    }

    fun defaultDailyQuests(cycleDate: String): List<QuestProgress> = listOf(
        QuestProgress(
            questId = "quest_pick_cards",
            cycleDate = cycleDate,
            title = "เรียนรู้คำศัพท์วันนี้ 10 คำ",
            description = "เปิดดูและเรียนรู้คำศัพท์ 10 คำ",
            targetCount = 10,
            currentCount = 0,
            xpReward = 50,
            coinReward = 20,
            difficulty = QuestDifficulty.EASY,
            isClaimed = false
        ),
        QuestProgress(
            questId = "quest_quiz_answers",
            cycleDate = cycleDate,
            title = "ตอบควิซถูก 5 ข้อ",
            description = "ตอบคำถามควิซถูกต้องอย่างน้อย 5 ข้อ",
            targetCount = 5,
            currentCount = 0,
            xpReward = 60,
            coinReward = 25,
            difficulty = QuestDifficulty.MEDIUM,
            isClaimed = false
        ),
        QuestProgress(
            questId = "quest_pronunciation",
            cycleDate = cycleDate,
            title = "ฝึกออกเสียง 3 คำ",
            description = "ฝึกพูดและฟังเสียงคำศัพท์ 3 คำ",
            targetCount = 3,
            currentCount = 0,
            xpReward = 50,
            coinReward = 20,
            difficulty = QuestDifficulty.MEDIUM,
            isClaimed = false
        ),
        QuestProgress(
            questId = "quest_srs_reviews",
            cycleDate = cycleDate,
            title = "ทบทวน SRS 10 คำ",
            description = "ทบทวนความจำด้วยระบบ SRS 10 ครั้ง",
            targetCount = 10,
            currentCount = 0,
            xpReward = 80,
            coinReward = 40,
            difficulty = QuestDifficulty.HARD,
            isClaimed = false
        )
    )

    fun questDifficultyFor(questId: String): QuestDifficulty = when (questId) {
        "quest_pick_cards" -> QuestDifficulty.EASY
        "quest_quiz_answers", "quest_pronunciation" -> QuestDifficulty.MEDIUM
        else -> QuestDifficulty.HARD
    }

    fun buildLearningJourneyRealms(
        cefrBreakdown: Map<String, Pair<Int, Int>>,
        overallQuizAccuracyPercent: Int
    ): List<LearningJourneyRealm> {
        val specs = listOf(
            Triple("A1", "Sprout Village", "หมู่บ้านต้นกล้า"),
            Triple("A2", "Bloom Forest", "ป่าผลิบาน"),
            Triple("B1", "Word Valley", "หุบเขาคำศัพท์"),
            Triple("B2", "Wisdom Mountain", "ขุนเขาปัญญา"),
            Triple("C1", "Fluent Kingdom", "อาณาจักรคล่องแคล่ว"),
            Triple("C2", "Mastery Realm", "ดินแดนปรมาจารย์")
        )

        var previousRealmCleared = true
        return specs.mapIndexed { idx, (cefr, nameEn, nameTh) ->
            val (learned, total) = cefrBreakdown[cefr] ?: (0 to 0)
            val isUnlocked = idx == 0 || previousRealmCleared || learned > 0
            val masteryRatio = if (total > 0) learned.toFloat() / total.toFloat() else 0f
            val isMastered = total > 0 && masteryRatio >= 0.7f && overallQuizAccuracyPercent >= 70
            // Previous realm counts as cleared for progression once >= 12 words or >= 15% of that realm are learned
            previousRealmCleared = total == 0 || learned >= 12 || masteryRatio >= 0.15f
            LearningJourneyRealm(
                cefrLevel = cefr,
                nameEn = nameEn,
                nameTh = nameTh,
                totalWords = total,
                learnedWords = learned,
                quizAccuracyPercent = overallQuizAccuracyPercent,
                isUnlocked = isUnlocked,
                isMastered = isMastered
            )
        }
    }

    data class AchievementMetrics(
        val learnedWordsCount: Int = 0,
        val totalReviewsCompleted: Int = 0,
        val masteredWordsCount: Int = 0,
        val quizCorrectCount: Int = 0,
        val quizTotalCount: Int = 0,
        val quizSessionsCompleted: Int = 0,
        val perfectQuizzesCompleted: Int = 0,
        val pronunciationsPracticed: Int = 0,
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val favoritesCount: Int = 0,
        val customDecksCount: Int = 0,
        val level: Int = 1,
        val totalXp: Int = 0,
        val coins: Int = 0,
        val questsClaimedCount: Int = 0,
        val multiPosHeadwordsCount: Int = 0,
        val pickedCardsCount: Int = 0,
        val cefrLearnedCounts: Map<String, Int> = emptyMap(),
        val wordbookLearnedCounts: Map<String, Int> = emptyMap(),
        val posLearnedCounts: Map<PartOfSpeech, Int> = emptyMap(),
        val saCompletedLessonsCount: Int = 0,
        val saCompletedModulesCount: Int = 0,
        val saPassedExercisesCount: Int = 0,
        val saModulesCompletedIds: Set<String> = emptySet()
    )

    data class AchievementSpec(
        val id: String,
        val titleEn: String,
        val titleTh: String,
        val descEn: String,
        val descTh: String,
        val badgeIcon: String,
        val category: AchievementCategory,
        val tier: AchievementTier,
        val emblemShape: EmblemShape,
        val emblemSeed: Int,
        val target: Int,
        val progressSelector: (AchievementMetrics) -> Int
    )

    val achievementCatalog: List<AchievementSpec> by lazy { buildFullCatalog() }

    private fun tierForRatio(index: Int, total: Int): AchievementTier {
        val pct = index.toFloat() / total.coerceAtLeast(1).toFloat()
        return when {
            pct < 0.22f -> AchievementTier.BRONZE
            pct < 0.44f -> AchievementTier.SILVER
            pct < 0.65f -> AchievementTier.GOLD
            pct < 0.82f -> AchievementTier.EMERALD
            pct < 0.94f -> AchievementTier.SAPPHIRE
            else -> AchievementTier.MYTHIC
        }
    }

    private fun buildFullCatalog(): List<AchievementSpec> {
        val list = ArrayList<AchievementSpec>(1200)
        var seedCounter = 100

        // Preserve core legacy IDs seamlessly
        list += AchievementSpec(
            id = "first_pick",
            titleEn = "First Pick!",
            titleTh = "เปิดการ์ดใบแรก",
            descEn = "Reveal your very first flashcard",
            descTh = "เปิดดูคำแปลแฟลชการ์ดใบแรกของคุณ",
            badgeIcon = "auto_awesome",
            category = AchievementCategory.VOCABULARY,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.STAR_BURST,
            emblemSeed = seedCounter++,
            target = 1,
            progressSelector = { maxOf(it.pickedCardsCount, it.learnedWordsCount) }
        )
        list += AchievementSpec(
            id = "ten_words",
            titleEn = "Curious Mind",
            titleTh = "นักสำรวจคำศัพท์ 10 คำ",
            descEn = "Learn 10 different word entries",
            descTh = "เรียนรู้คำศัพท์ครบ 10 รายการ",
            badgeIcon = "menu_book",
            category = AchievementCategory.VOCABULARY,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.SHIELD,
            emblemSeed = seedCounter++,
            target = 10,
            progressSelector = { it.learnedWordsCount }
        )
        list += AchievementSpec(
            id = "streak_3",
            titleEn = "3-Day Spark",
            titleTh = "ไฟแรงต่อเนื่อง 3 วัน",
            descEn = "Keep a 3-day personal study streak",
            descTh = "เรียนต่อเนื่องติดต่อกัน 3 วัน",
            badgeIcon = "local_fire_department",
            category = AchievementCategory.STREAK,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.CIRCLE,
            emblemSeed = seedCounter++,
            target = 3,
            progressSelector = { it.longestStreak }
        )
        list += AchievementSpec(
            id = "streak_7",
            titleEn = "Weekly Habit",
            titleTh = "วินัยรายสัปดาห์ 7 วัน",
            descEn = "Keep a 7-day personal study streak",
            descTh = "เรียนต่อเนื่องติดต่อกันครบ 7 วัน",
            badgeIcon = "bolt",
            category = AchievementCategory.STREAK,
            tier = AchievementTier.SILVER,
            emblemShape = EmblemShape.HEXAGON,
            emblemSeed = seedCounter++,
            target = 7,
            progressSelector = { it.longestStreak }
        )
        list += AchievementSpec(
            id = "quiz_ace",
            titleEn = "Quiz Ace",
            titleTh = "เซียนควิซ 100%",
            descEn = "Score 100% on a quiz session",
            descTh = "ทำคะแนนควิซเต็ม 100% ในรอบเดียว",
            badgeIcon = "workspace_premium",
            category = AchievementCategory.QUIZ,
            tier = AchievementTier.GOLD,
            emblemShape = EmblemShape.CROWN_CREST,
            emblemSeed = seedCounter++,
            target = 1,
            progressSelector = { it.perfectQuizzesCompleted }
        )
        list += AchievementSpec(
            id = "collector_5",
            titleEn = "Bookmark Buddy",
            titleTh = "นักสะสมคำโปรด",
            descEn = "Save 5 favorite word entries",
            descTh = "บันทึกคำโปรดครบ 5 คำ",
            badgeIcon = "favorite",
            category = AchievementCategory.COLLECTION,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.ROSETTE,
            emblemSeed = seedCounter++,
            target = 5,
            progressSelector = { it.favoritesCount }
        )
        list += AchievementSpec(
            id = "pos_polymath",
            titleEn = "Grammar Explorer",
            titleTh = "ผู้เข้าใจหลายหน้าที่คำ",
            descEn = "Review 2 parts of speech for the same headword",
            descTh = "ทบทวนคำเดียวกันที่มีมากกว่า 1 ชนิดของคำ",
            badgeIcon = "style",
            category = AchievementCategory.GRAMMAR,
            tier = AchievementTier.SILVER,
            emblemShape = EmblemShape.DIAMOND,
            emblemSeed = seedCounter++,
            target = 1,
            progressSelector = { it.multiPosHeadwordsCount }
        )
        list += AchievementSpec(
            id = "level_3",
            titleEn = "Rising Star",
            titleTh = "ดาวรุ่งเลเวล 3",
            descEn = "Reach Level 3 in your personal journey",
            descTh = "พัฒนาตัวละครถึงระดับ Level 3",
            badgeIcon = "star",
            category = AchievementCategory.LEVEL_COINS,
            tier = AchievementTier.BRONZE,
            emblemShape = EmblemShape.STAR_BURST,
            emblemSeed = seedCounter++,
            target = 3,
            progressSelector = { it.level }
        )

        val shapes = EmblemShape.entries

        // 1. Vocabulary Learned (120 additional milestones -> up to 1,320)
        val vocabTargets = buildList {
            for (i in 1..30) if (i != 10) add(i)
            for (i in 35..150 step 5) add(i)
            for (i in 160..500 step 10) add(i)
            for (i in 525..1350 step 25) add(i)
        }.take(120)
        vocabTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "vocab_learned_$target",
                titleEn = "Word Collector $target",
                titleTh = "นักสะสมคำศัพท์ $target คำ",
                descEn = "Learn $target unique vocabulary entries",
                descTh = "เรียนรู้คำศัพท์สะสมครบ $target คำ",
                badgeIcon = "menu_book",
                category = AchievementCategory.VOCABULARY,
                tier = tierForRatio(idx, vocabTargets.size),
                emblemShape = shapes[(idx + 0) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.learnedWordsCount }
            )
        }

        // 2. Cards Picked in Flashcards (60)
        val pickTargets = ((1..25).map { it * 2 } + (6..40).map { it * 10 }).distinct().take(60)
        pickTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "flashcard_pick_$target",
                titleEn = "Card Flipper $target",
                titleTh = "นักเปิดแฟลชการ์ด $target ครั้ง",
                descEn = "Reveal & inspect $target flashcards",
                descTh = "พลิกดูแฟลชการ์ดสะสม $target ครั้ง",
                badgeIcon = "style",
                category = AchievementCategory.VOCABULARY,
                tier = tierForRatio(idx, pickTargets.size),
                emblemShape = shapes[(idx + 2) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.pickedCardsCount }
            )
        }

        // 3. Quiz Correct Answers (75) + Quiz Perfects & Sessions (35) = 110
        val quizCorrectTargets = buildList {
            addAll(1..20)
            for (i in 25..150 step 5) add(i)
            for (i in 175..600 step 25) add(i)
            for (i in 650..1200 step 50) add(i)
        }.take(75)
        quizCorrectTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quiz_correct_$target",
                titleEn = "Quiz Sharpshooter $target",
                titleTh = "แม่นยำควิซ $target ข้อ",
                descEn = "Answer $target quiz questions correctly",
                descTh = "ตอบคำถามควิซถูกต้องสะสม $target ข้อ",
                badgeIcon = "quiz",
                category = AchievementCategory.QUIZ,
                tier = tierForRatio(idx, quizCorrectTargets.size),
                emblemShape = shapes[(idx + 1) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.quizCorrectCount }
            )
        }

        val sessionTargets = (1..20).toList()
        sessionTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quiz_session_$target",
                titleEn = "Quiz Challenger $target",
                titleTh = "ผู้ท้าทายควิซ $target รอบ",
                descEn = "Complete $target full quiz sessions",
                descTh = "เล่นควิซจบครบ $target รอบ",
                badgeIcon = "emoji_events",
                category = AchievementCategory.QUIZ,
                tier = tierForRatio(idx, sessionTargets.size),
                emblemShape = shapes[(idx + 3) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.quizSessionsCompleted }
            )
        }

        val perfectTargets = listOf(2, 3, 5, 7, 10, 15, 20, 25, 30, 40, 50, 65, 80, 100, 150)
        perfectTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quiz_perfect_$target",
                titleEn = "Flawless Streak $target",
                titleTh = "ควิซไร้พ่าย $target รอบ",
                descEn = "Score 100% accuracy in $target quiz rounds",
                descTh = "ทำคะแนนเต็ม 100% ได้ครบ $target รอบ",
                badgeIcon = "workspace_premium",
                category = AchievementCategory.QUIZ,
                tier = tierForRatio(idx, perfectTargets.size),
                emblemShape = EmblemShape.CROWN_CREST,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.perfectQuizzesCompleted }
            )
        }

        // 4. Streaks (75)
        val streakTargets = buildList {
            for (d in 1..30) if (d != 3 && d != 7) add(d)
            for (d in 35..180 step 5) add(d)
            for (d in 190..365 step 10) add(d)
        }.take(75)
        streakTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "streak_day_$target",
                titleEn = "$target-Day Flame",
                titleTh = "สถิติต่อเนื่อง $target วัน",
                descEn = "Maintain a study streak of $target days",
                descTh = "ฝึกฝนภาษาอังกฤษต่อเนื่องครบ $target วัน",
                badgeIcon = "local_fire_department",
                category = AchievementCategory.STREAK,
                tier = tierForRatio(idx, streakTargets.size),
                emblemShape = shapes[(idx + 4) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.longestStreak }
            )
        }

        // 5. Pronunciation Studio (80)
        val pronTargets = buildList {
            addAll(1..25)
            for (i in 30..150 step 5) add(i)
            for (i in 175..500 step 25) add(i)
            for (i in 550..1300 step 50) add(i)
        }.take(80)
        pronTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "pron_practice_$target",
                titleEn = "Voice Artist $target",
                titleTh = "นักฝึกออกเสียง $target คำ",
                descEn = "Practice pronunciation for $target words",
                descTh = "ฝึกออกเสียงคำศัพท์ครบ $target ครั้ง",
                badgeIcon = "graphic_eq",
                category = AchievementCategory.PRONUNCIATION,
                tier = tierForRatio(idx, pronTargets.size),
                emblemShape = shapes[(idx + 5) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.pronunciationsPracticed }
            )
        }

        // 6. SRS Reviews & Mastered Words (110)
        val srsTargets = buildList {
            addAll(1..20)
            for (i in 25..200 step 5) add(i)
            for (i in 225..800 step 25) add(i)
            for (i in 850..1500 step 50) add(i)
        }.take(70)
        srsTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "srs_review_$target",
                titleEn = "Memory Guard $target",
                titleTh = "นักทบทวน SRS $target ครั้ง",
                descEn = "Complete $target spaced-repetition reviews",
                descTh = "ทบทวนความจำด้วยระบบ SRS สะสม $target ครั้ง",
                badgeIcon = "psychology",
                category = AchievementCategory.SRS,
                tier = tierForRatio(idx, srsTargets.size),
                emblemShape = shapes[(idx + 6) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.totalReviewsCompleted }
            )
        }

        val masteredTargets = buildList {
            addAll(1..15)
            for (i in 20..120 step 5) add(i)
            for (i in 150..500 step 25) add(i)
        }.take(40)
        masteredTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "srs_mastered_$target",
                titleEn = "Long-Term Master $target",
                titleTh = "จำแม่นระยะยาว $target คำ",
                descEn = "Master $target words via multiple SRS intervals",
                descTh = "ทบทวนคำศัพท์จนจำแม่นขึ้นใจ $target คำ",
                badgeIcon = "verified",
                category = AchievementCategory.SRS,
                tier = tierForRatio(idx, masteredTargets.size),
                emblemShape = EmblemShape.SHIELD,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.masteredWordsCount }
            )
        }

        // 7. Wordbooks Mastery: 15 Wordbooks x 22 tiers = 330 Achievements!
        val bookTiers = listOf(1, 2, 3, 5, 8, 10, 12, 15, 20, 25, 30, 40, 50, 60, 75, 90, 110, 130, 160, 200, 250, 300)
        WordbookCatalog.allWordbooks.forEachIndexed { bookIdx, book ->
            bookTiers.forEachIndexed { tierIdx, target ->
                list += AchievementSpec(
                    id = "book_${book.id}_$target",
                    titleEn = "${book.shortLabel} Scholar $target",
                    titleTh = "คลัง ${book.shortLabel} $target คำ",
                    descEn = "Learn $target words from ${book.displayName}",
                    descTh = "เรียนรู้คำศัพท์จากชุด ${book.shortLabel} ครบ $target คำ",
                    badgeIcon = "auto_stories",
                    category = AchievementCategory.WORDBOOKS,
                    tier = tierForRatio(tierIdx, bookTiers.size),
                    emblemShape = shapes[(bookIdx + tierIdx) % shapes.size],
                    emblemSeed = seedCounter++,
                    target = target,
                    progressSelector = { it.wordbookLearnedCounts[book.id] ?: 0 }
                )
            }
        }

        // 8. CEFR Realms A1..C2: 6 Levels x 20 tiers = 120 Achievements!
        val cefrTiers = listOf(1, 3, 5, 8, 10, 15, 20, 25, 35, 45, 60, 75, 90, 110, 130, 150, 175, 200, 225, 250)
        WordbookCatalog.cefrLevels.forEachIndexed { cIdx, level ->
            cefrTiers.forEachIndexed { tierIdx, target ->
                list += AchievementSpec(
                    id = "cefr_${level}_$target",
                    titleEn = "CEFR $level Pioneer $target",
                    titleTh = "ผู้พิชิต $level ครบ $target คำ",
                    descEn = "Learn $target vocabulary words at CEFR $level",
                    descTh = "เรียนรู้คำศัพท์ระดับ $level สะสมครบ $target คำ",
                    badgeIcon = "explore",
                    category = AchievementCategory.CEFR,
                    tier = tierForRatio(tierIdx, cefrTiers.size),
                    emblemShape = shapes[(cIdx * 2 + tierIdx) % shapes.size],
                    emblemSeed = seedCounter++,
                    target = target,
                    progressSelector = { it.cefrLearnedCounts[level] ?: 0 }
                )
            }
        }

        // 9. Part of Speech Mastery: 8 POS x 14 tiers = 112 Achievements!
        val posTiers = listOf(1, 3, 5, 10, 15, 20, 30, 40, 50, 75, 100, 150, 200, 250)
        PartOfSpeech.entries.forEachIndexed { pIdx, pos ->
            posTiers.forEachIndexed { tierIdx, target ->
                list += AchievementSpec(
                    id = "pos_${pos.name.lowercase()}_$target",
                    titleEn = "${pos.label.replaceFirstChar { it.uppercase() }} Guru $target",
                    titleTh = "เชี่ยวชาญ ${pos.shortCode} $target คำ",
                    descEn = "Learn $target ${pos.label} entries",
                    descTh = "เรียนรู้คำชนิด ${pos.label} ครบ $target คำ",
                    badgeIcon = "category",
                    category = AchievementCategory.GRAMMAR,
                    tier = tierForRatio(tierIdx, posTiers.size),
                    emblemShape = shapes[(pIdx + tierIdx + 1) % shapes.size],
                    emblemSeed = seedCounter++,
                    target = target,
                    progressSelector = { it.posLearnedCounts[pos] ?: 0 }
                )
            }
        }

        // 10. Collection, Favorites, Levels, XP, Coins & Missions (110+)
        val favTargets = listOf(1, 2, 3, 10, 15, 20, 25, 35, 50, 75, 100, 150, 200, 300, 500)
        favTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "fav_count_$target",
                titleEn = "Heart Keeper $target",
                titleTh = "คลังหัวใจ $target คำ",
                descEn = "Favorite $target words in your library",
                descTh = "กดถูกใจคำศัพท์สะสม $target คำ",
                badgeIcon = "favorite",
                category = AchievementCategory.COLLECTION,
                tier = tierForRatio(idx, favTargets.size),
                emblemShape = EmblemShape.ROSETTE,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.favoritesCount }
            )
        }

        val deckTargets = listOf(1, 2, 3, 5, 7, 10, 15, 20, 25, 30)
        deckTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "custom_decks_$target",
                titleEn = "Deck Architect $target",
                titleTh = "นักจัดชุดคำศัพท์ $target ชุด",
                descEn = "Create $target personal vocabulary decks",
                descTh = "สร้างชุดคำศัพท์ส่วนตัวครบ $target ชุด",
                badgeIcon = "collections_bookmark",
                category = AchievementCategory.COLLECTION,
                tier = tierForRatio(idx, deckTargets.size),
                emblemShape = EmblemShape.BANNER,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.customDecksCount }
            )
        }

        val levelTargets = (2..35).filter { it != 3 }
        levelTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "player_level_$target",
                titleEn = "Rank Level $target",
                titleTh = "นักผจญภัย Level $target",
                descEn = "Level up your profile to Level $target",
                descTh = "อัปเลเวลผู้เล่นถึงระดับ $target",
                badgeIcon = "star",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, levelTargets.size),
                emblemShape = shapes[(idx + 3) % shapes.size],
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.level }
            )
        }

        val xpTargets = listOf(50, 100, 200, 350, 500, 750, 1000, 1500, 2000, 3000, 5000, 7500, 10000, 15000, 20000, 30000, 50000)
        xpTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "xp_total_$target",
                titleEn = "XP Legend $target",
                titleTh = "สะสมพลัง $target XP",
                descEn = "Earn $target total XP across all modes",
                descTh = "สะสมประสบการณ์รวมครบ $target XP",
                badgeIcon = "bolt",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, xpTargets.size),
                emblemShape = EmblemShape.DIAMOND,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.totalXp }
            )
        }

        val coinTargets = listOf(20, 50, 100, 150, 250, 400, 600, 800, 1000, 1500, 2500, 4000, 6000, 10000)
        coinTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "coins_total_$target",
                titleEn = "Gold Hoard $target",
                titleTh = "นักสะสม $target เหรียญ",
                descEn = "Collect $target Vocabloom Coins",
                descTh = "สะสมเหรียญ Vocabloom ครบ $target เหรียญ",
                badgeIcon = "monetization_on",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, coinTargets.size),
                emblemShape = EmblemShape.CIRCLE,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.coins }
            )
        }

        val questTargets = listOf(1, 3, 5, 10, 15, 20, 30, 50, 75, 100, 150, 200)
        questTargets.forEachIndexed { idx, target ->
            list += AchievementSpec(
                id = "quests_claimed_$target",
                titleEn = "Mission Hero $target",
                titleTh = "ผู้พิชิตภารกิจ $target ครั้ง",
                descEn = "Complete and claim $target daily missions",
                descTh = "ทำภารกิจรายวันและรับรางวัลครบ $target ครั้ง",
                badgeIcon = "flag",
                category = AchievementCategory.LEVEL_COINS,
                tier = tierForRatio(idx, questTargets.size),
                emblemShape = EmblemShape.BANNER,
                emblemSeed = seedCounter++,
                target = target,
                progressSelector = { it.questsClaimedCount }
            )
        }

        list += SoundAcademyAchievements.buildSpecs(seedCounter)
        seedCounter += 11

        return list
    }

    fun evaluateNewAchievementUnlocks(
        alreadyUnlockedIds: Set<String>,
        metrics: AchievementMetrics
    ): List<String> {
        val newlyUnlocked = ArrayList<String>()
        for (spec in achievementCatalog) {
            if (spec.id !in alreadyUnlockedIds) {
                val progress = spec.progressSelector(metrics)
                if (progress >= spec.target) {
                    newlyUnlocked.add(spec.id)
                }
            }
        }
        return newlyUnlocked
    }

    fun buildAchievementsList(
        unlockedMap: Map<String, Long>,
        metrics: AchievementMetrics = AchievementMetrics()
    ): List<Achievement> {
        return achievementCatalog.map { spec ->
            val unlockedAt = unlockedMap[spec.id]
            val current = spec.progressSelector(metrics).coerceAtMost(spec.target)
            Achievement(
                id = spec.id,
                title = spec.titleEn,
                titleTh = spec.titleTh,
                description = spec.descEn,
                descriptionTh = spec.descTh,
                badgeIcon = spec.badgeIcon,
                category = spec.category,
                tier = spec.tier,
                emblemShape = spec.emblemShape,
                emblemSeed = spec.emblemSeed,
                progressCurrent = if (unlockedAt != null) spec.target else current,
                progressTarget = spec.target,
                isUnlocked = unlockedAt != null,
                unlockedAtMs = unlockedAt
            )
        }
    }
}
