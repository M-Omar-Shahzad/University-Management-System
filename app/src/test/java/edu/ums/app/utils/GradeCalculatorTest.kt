package edu.ums.app.utils

import edu.ums.app.models.ResultRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeCalculatorTest {

    @Test
    fun calculate_returnsCorrectGradeAndGpa() {
        val a = GradeCalculator.calculate(midterm = 28.0, assignment = 18.0, finalExam = 45.0)
        assertEquals(91.0, a.totalMarks, 0.001)
        assertEquals("A", a.grade)
        assertEquals(4.00, a.gpaPoint, 0.001)

        val bPlus = GradeCalculator.calculate(midterm = 22.0, assignment = 15.0, finalExam = 39.0)
        assertEquals(76.0, bPlus.totalMarks, 0.001)
        assertEquals("B+", bPlus.grade)
        assertEquals(3.30, bPlus.gpaPoint, 0.001)

        val f = GradeCalculator.calculate(midterm = 10.0, assignment = 5.0, finalExam = 20.0)
        assertEquals(35.0, f.totalMarks, 0.001)
        assertEquals("F", f.grade)
        assertEquals(0.00, f.gpaPoint, 0.001)
    }

    @Test
    fun calculateCgpa_weightsByCreditHours() {
        val results = listOf(
            ResultRecord(creditHours = 4, gpaPoint = 4.0),
            ResultRecord(creditHours = 2, gpaPoint = 2.5)
        )
        // (4*4.0 + 2*2.5) / 6 = 21 / 6 = 3.5
        assertEquals(3.5, GradeCalculator.calculateCgpa(results), 0.001)
    }

    @Test
    fun calculateCgpa_emptyReturnsZero() {
        assertEquals(0.0, GradeCalculator.calculateCgpa(emptyList()), 0.001)
    }
}
