package com.example.flashcards.data.srs

import com.example.flashcards.ui.review.ReviewMode

data class GradeResult(val grade: SrsGrade, val label: String)

object AutoGrader {

    private data class Thresholds(val easySec: Double, val goodSec: Double)

    private fun thresholdsFor(mode: ReviewMode) = when (mode) {
        ReviewMode.WRITE_CHAR -> Thresholds(8.0, 20.0)
        ReviewMode.HEAR_WRITE_CHAR -> Thresholds(12.0, 28.0)
        ReviewMode.HEAR_WRITE_ENGLISH -> Thresholds(8.0, 18.0)
        ReviewMode.SAY_CHINESE -> Thresholds(6.0, 15.0)
        ReviewMode.WRITE_ENGLISH -> Thresholds(5.0, 12.0)
    }

    fun computeGrade(
        mode: ReviewMode,
        correct: Boolean,
        attempts: Int,
        elapsedMs: Long
    ): GradeResult {
        if (!correct) return GradeResult(SrsGrade.AGAIN, "Again")
        if (attempts >= 3) return GradeResult(SrsGrade.AGAIN, "Again")

        val elapsedSec = elapsedMs / 1000.0
        val thresholds = thresholdsFor(mode)

        return when {
            attempts == 1 && elapsedSec < thresholds.easySec ->
                GradeResult(SrsGrade.EASY, "Easy!")
            attempts == 1 && elapsedSec < thresholds.goodSec ->
                GradeResult(SrsGrade.GOOD, "Good")
            attempts == 1 ->
                GradeResult(SrsGrade.HARD, "Hard")
            attempts == 2 ->
                GradeResult(SrsGrade.HARD, "Hard")
            else ->
                GradeResult(SrsGrade.AGAIN, "Again")
        }
    }
}
