package com.example.domain.logic

import com.example.domain.model.WordEntry
import kotlin.random.Random

enum class QuizQuestionType(val label: String) {
    MEANING_EN_TO_TH("Meaning Match"),
    HEADWORD_FROM_MEANING("Word Recall"),
    CONTEXT_CLOZE("Sentence Blank"),
    PART_OF_SPEECH("Part of Speech")
}

data class QuizQuestion(
    val id: String,
    val wordEntry: WordEntry,
    val type: QuizQuestionType,
    val prompt: String,
    val subtitleHint: String?,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String
)

object QuizGenerator {

    fun generateQuestions(
        pool: List<WordEntry>,
        questionCount: Int = 8,
        random: Random = Random.Default,
        distractorPool: List<WordEntry> = pool
    ): List<QuizQuestion> {
        if (pool.isEmpty() || distractorPool.size < 4) return emptyList()
        val selected = pool.shuffled(random).take(questionCount.coerceAtMost(pool.size))
        return selected.mapIndexedNotNull { idx, target ->
            val availableTypes = buildList {
                if (target.meanings.any { it.languageCode == "th" }) {
                    add(QuizQuestionType.MEANING_EN_TO_TH)
                    add(QuizQuestionType.HEADWORD_FROM_MEANING)
                } else if (target.meanings.isNotEmpty()) {
                    add(QuizQuestionType.MEANING_EN_TO_TH)
                    add(QuizQuestionType.HEADWORD_FROM_MEANING)
                }
                if (target.examples.any { ex ->
                        ex.sentence.contains(target.lemma, ignoreCase = true)
                    }) {
                    add(QuizQuestionType.CONTEXT_CLOZE)
                }
                add(QuizQuestionType.PART_OF_SPEECH)
            }
            val type = availableTypes[idx % availableTypes.size]
            buildQuestion(idx, target, distractorPool, type, random)
        }
    }

    private fun buildQuestion(
        idx: Int,
        target: WordEntry,
        pool: List<WordEntry>,
        type: QuizQuestionType,
        random: Random
    ): QuizQuestion? {
        val primaryMeaning = target.meanings.firstOrNull { it.languageCode == "th" }?.definition
            ?: target.meanings.firstOrNull()?.definition
            ?: return null

        return when (type) {
            QuizQuestionType.MEANING_EN_TO_TH -> {
                val distractors = pool.filter { it.id != target.id }
                    .mapNotNull { entry ->
                        entry.meanings.firstOrNull { m -> m.languageCode == "th" }?.definition
                            ?: entry.meanings.firstOrNull()?.definition
                    }
                    .distinct()
                    .filter { it != primaryMeaning }
                    .shuffled(random)
                    .take(3)
                if (distractors.size < 3) return null
                val options = (distractors + primaryMeaning).shuffled(random)
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = target.lemma,
                    subtitleHint = "Part of speech: ${target.partOfSpeech.label} • ${target.ukIpa ?: target.usIpa ?: ""}",
                    options = options,
                    correctOptionIndex = options.indexOf(primaryMeaning),
                    explanation = "${target.lemma} (${target.partOfSpeech.shortCode}) means \"$primaryMeaning\""
                )
            }

            QuizQuestionType.HEADWORD_FROM_MEANING -> {
                val distractors = pool.filter { it.lemma != target.lemma }
                    .map { it.lemma }
                    .distinct()
                    .shuffled(random)
                    .take(3)
                if (distractors.size < 3) return null
                val options = (distractors + target.lemma).shuffled(random)
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = primaryMeaning,
                    subtitleHint = "Choose the matching ${target.partOfSpeech.label}",
                    options = options,
                    correctOptionIndex = options.indexOf(target.lemma),
                    explanation = "\"$primaryMeaning\" matches ${target.lemma} (${target.partOfSpeech.label})"
                )
            }

            QuizQuestionType.CONTEXT_CLOZE -> {
                val example = target.examples.firstOrNull {
                    it.sentence.contains(target.lemma, ignoreCase = true)
                } ?: return null
                val blanked = example.sentence.replace(
                    Regex("\\b${Regex.escape(target.lemma)}\\b", RegexOption.IGNORE_CASE),
                    "_____"
                )
                val distractors = pool.filter { it.lemma != target.lemma }
                    .map { it.lemma }
                    .distinct()
                    .shuffled(random)
                    .take(3)
                if (distractors.size < 3) return null
                val options = (distractors + target.lemma).shuffled(random)
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = blanked,
                    subtitleHint = example.translation ?: "Pick the word that fits best (${target.partOfSpeech.label})",
                    options = options,
                    correctOptionIndex = options.indexOf(target.lemma),
                    explanation = "Full sentence: \"${example.sentence}\""
                )
            }

            QuizQuestionType.PART_OF_SPEECH -> {
                val exampleSentence = target.examples.firstOrNull()?.sentence
                val correctPos = target.partOfSpeech.label
                val allPos = listOf("noun", "verb", "adjective", "adverb", "preposition", "phrase")
                val distractors = allPos.filter { it != correctPos }.shuffled(random).take(3)
                val options = (distractors + correctPos).shuffled(random)
                QuizQuestion(
                    id = "q_${idx}_${target.id}",
                    wordEntry = target,
                    type = type,
                    prompt = if (exampleSentence != null) {
                        "What part of speech is \"${target.lemma}\" here?\n\"$exampleSentence\""
                    } else {
                        "What part of speech is \"${target.lemma}\" for \"$primaryMeaning\"?"
                    },
                    subtitleHint = "Meaning: $primaryMeaning",
                    options = options,
                    correctOptionIndex = options.indexOf(correctPos),
                    explanation = "In this sense (\"$primaryMeaning\"), \"${target.lemma}\" is a $correctPos."
                )
            }
        }
    }
}
