package com.example.flashcards.data.srs

import com.example.flashcards.data.local.entity.CardReviewState
import kotlin.math.max
import kotlin.math.roundToLong

enum class SrsGrade { AGAIN, HARD, GOOD, EASY }

enum class SrsCardState { NEW, LEARNING, REVIEW, RELEARNING }

object SrsAlgorithm {

    private val LEARNING_STEPS_MIN = listOf(1.0, 10.0)
    private val RELEARNING_STEPS_MIN = listOf(10.0)

    private const val GRADUATING_INTERVAL_DAYS = 1.0
    private const val EASY_INTERVAL_DAYS = 4.0
    private const val MINIMUM_EASE = 1.3f
    private const val EASY_BONUS = 1.3
    private const val HARD_INTERVAL_MULTIPLIER = 1.2
    private const val MINIMUM_INTERVAL_DAYS = 1.0

    private const val MILLIS_PER_MINUTE = 60_000L
    private const val MILLIS_PER_DAY = 86_400_000L

    fun computeNextState(
        current: CardReviewState,
        grade: SrsGrade,
        now: Long = System.currentTimeMillis()
    ): CardReviewState {
        return when (SrsCardState.valueOf(current.srsState)) {
            SrsCardState.NEW, SrsCardState.LEARNING -> handleLearning(current, grade, now)
            SrsCardState.REVIEW -> handleReview(current, grade, now)
            SrsCardState.RELEARNING -> handleRelearning(current, grade, now)
        }
    }

    fun projectedIntervals(current: CardReviewState): Map<SrsGrade, String> {
        val now = System.currentTimeMillis()
        return SrsGrade.entries.associateWith { grade ->
            val next = computeNextState(current, grade, now)
            formatInterval(next.nextReviewAt - now)
        }
    }

    private fun handleLearning(
        current: CardReviewState,
        grade: SrsGrade,
        now: Long
    ): CardReviewState {
        val steps = LEARNING_STEPS_MIN
        return when (grade) {
            SrsGrade.AGAIN -> current.copy(
                srsState = SrsCardState.LEARNING.name,
                learningStep = 0,
                nextReviewAt = now + (steps[0] * MILLIS_PER_MINUTE).toLong()
            )
            SrsGrade.HARD -> {
                val cur = steps.getOrElse(current.learningStep) { steps.last() }
                val nxt = steps.getOrElse(current.learningStep + 1) { cur }
                val intervalMs = ((cur + nxt) / 2 * MILLIS_PER_MINUTE).toLong()
                current.copy(
                    srsState = SrsCardState.LEARNING.name,
                    nextReviewAt = now + intervalMs
                )
            }
            SrsGrade.GOOD -> {
                val nextStep = current.learningStep + 1
                if (nextStep >= steps.size) {
                    graduate(current, GRADUATING_INTERVAL_DAYS, now)
                } else {
                    current.copy(
                        srsState = SrsCardState.LEARNING.name,
                        learningStep = nextStep,
                        nextReviewAt = now + (steps[nextStep] * MILLIS_PER_MINUTE).toLong()
                    )
                }
            }
            SrsGrade.EASY -> graduate(current, EASY_INTERVAL_DAYS, now, easeBonus = 0.15f)
        }
    }

    private fun handleReview(
        current: CardReviewState,
        grade: SrsGrade,
        now: Long
    ): CardReviewState {
        val intervalDays = current.intervalMillis.toDouble() / MILLIS_PER_DAY
        return when (grade) {
            SrsGrade.AGAIN -> {
                current.copy(
                    srsState = SrsCardState.RELEARNING.name,
                    learningStep = 0,
                    easeFactor = max(MINIMUM_EASE, current.easeFactor - 0.20f),
                    lapses = current.lapses + 1,
                    // Keep old interval for after relearning graduates
                    nextReviewAt = now + (RELEARNING_STEPS_MIN[0] * MILLIS_PER_MINUTE).toLong()
                )
            }
            SrsGrade.HARD -> {
                val newInterval = max(MINIMUM_INTERVAL_DAYS, intervalDays * HARD_INTERVAL_MULTIPLIER)
                current.copy(
                    easeFactor = max(MINIMUM_EASE, current.easeFactor - 0.15f),
                    intervalMillis = (newInterval * MILLIS_PER_DAY).toLong(),
                    nextReviewAt = now + (newInterval * MILLIS_PER_DAY).toLong()
                )
            }
            SrsGrade.GOOD -> {
                val newInterval = max(intervalDays + 1, intervalDays * current.easeFactor)
                current.copy(
                    intervalMillis = (newInterval * MILLIS_PER_DAY).toLong(),
                    nextReviewAt = now + (newInterval * MILLIS_PER_DAY).toLong()
                )
            }
            SrsGrade.EASY -> {
                val newInterval = max(intervalDays + 1, intervalDays * current.easeFactor * EASY_BONUS)
                current.copy(
                    easeFactor = current.easeFactor + 0.15f,
                    intervalMillis = (newInterval * MILLIS_PER_DAY).toLong(),
                    nextReviewAt = now + (newInterval * MILLIS_PER_DAY).toLong()
                )
            }
        }
    }

    private fun handleRelearning(
        current: CardReviewState,
        grade: SrsGrade,
        now: Long
    ): CardReviewState {
        val steps = RELEARNING_STEPS_MIN
        return when (grade) {
            SrsGrade.AGAIN -> current.copy(
                learningStep = 0,
                nextReviewAt = now + (steps[0] * MILLIS_PER_MINUTE).toLong()
            )
            SrsGrade.HARD -> {
                val stepMin = steps.getOrElse(current.learningStep) { steps.last() }
                current.copy(
                    nextReviewAt = now + (stepMin * MILLIS_PER_MINUTE).toLong()
                )
            }
            SrsGrade.GOOD -> {
                // Graduate back to review; use the interval that was set on lapse
                val intervalDays = max(MINIMUM_INTERVAL_DAYS, current.intervalMillis.toDouble() / MILLIS_PER_DAY)
                current.copy(
                    srsState = SrsCardState.REVIEW.name,
                    learningStep = 0,
                    nextReviewAt = now + (intervalDays * MILLIS_PER_DAY).toLong()
                )
            }
            SrsGrade.EASY -> {
                val intervalDays = max(MINIMUM_INTERVAL_DAYS, current.intervalMillis.toDouble() / MILLIS_PER_DAY) + 1
                current.copy(
                    srsState = SrsCardState.REVIEW.name,
                    learningStep = 0,
                    easeFactor = current.easeFactor + 0.15f,
                    intervalMillis = (intervalDays * MILLIS_PER_DAY).toLong(),
                    nextReviewAt = now + (intervalDays * MILLIS_PER_DAY).toLong()
                )
            }
        }
    }

    private fun graduate(
        state: CardReviewState,
        intervalDays: Double,
        now: Long,
        easeBonus: Float = 0f
    ): CardReviewState {
        return state.copy(
            srsState = SrsCardState.REVIEW.name,
            learningStep = 0,
            easeFactor = state.easeFactor + easeBonus,
            intervalMillis = (intervalDays * MILLIS_PER_DAY).toLong(),
            nextReviewAt = now + (intervalDays * MILLIS_PER_DAY).toLong()
        )
    }

    fun formatInterval(millis: Long): String {
        val minutes = millis / 60_000.0
        return when {
            minutes < 1 -> "<1m"
            minutes < 60 -> "${minutes.roundToLong()}m"
            minutes < 1440 -> "${(minutes / 60).roundToLong()}h"
            minutes < 43200 -> "${(minutes / 1440).roundToLong()}d"
            else -> {
                val months = minutes / 43200
                if (months < 12) "${months.roundToLong()}mo"
                else "${(months / 12).roundToLong()}y"
            }
        }
    }
}
