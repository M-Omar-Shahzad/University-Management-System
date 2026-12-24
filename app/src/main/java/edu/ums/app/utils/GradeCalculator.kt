package edu.ums.app.utils

import edu.ums.app.models.ResultRecord

object GradeCalculator {

    data class GradeResult(
        val totalMarks: Double,
        val grade: String,
        val gpaPoint: Double
    )

    fun calculate(midterm: Double, assignment: Double, finalExam: Double): GradeResult {
        val total = (midterm + assignment + finalExam).coerceIn(0.0, 100.0)
        val (grade, gpa) = when {
            total >= 85.0 -> "A" to 4.00
            total >= 80.0 -> "A-" to 3.70
            total >= 75.0 -> "B+" to 3.30
            total >= 70.0 -> "B" to 3.00
            total >= 65.0 -> "B-" to 2.70
            total >= 60.0 -> "C+" to 2.30
            total >= 55.0 -> "C" to 2.00
            total >= 50.0 -> "D" to 1.00
            else -> "F" to 0.00
        }
        return GradeResult(totalMarks = total, grade = grade, gpaPoint = gpa)
    }

    fun calculateCgpa(results: List<ResultRecord>): Double {
        if (results.isEmpty()) return 0.0
        var totalCredits = 0
        var weightedPoints = 0.0
        results.forEach { result ->
            val credits = result.creditHours.coerceAtLeast(1)
            totalCredits += credits
            weightedPoints += result.gpaPoint * credits
        }
        return if (totalCredits == 0) 0.0 else weightedPoints / totalCredits
    }
}
