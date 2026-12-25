package com.example.yaad.feature.exam.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AgreementTest {

    @Test
    fun testAllAgree() {
        val pairs = listOf(
            AgreementPair("Q1", mine = true, judge = true),
            AgreementPair("Q2", mine = false, judge = false),
            AgreementPair("Q3", mine = true, judge = true)
        )

        val result = agreement(pairs)
        assertEquals(3, result.total)
        assertEquals(3, result.same)
        assertEquals(100.0, result.percent, 0.001)
        assertEquals(0, result.judgeKinder)
        assertEquals(0, result.judgeHarsher)
        assertEquals(0, result.notJudged)
        assertEquals(result.total, result.same + result.judgeKinder + result.judgeHarsher)
    }

    @Test
    fun testAllDisagree() {
        val pairs = listOf(
            AgreementPair("Q1", mine = true, judge = false),  // harder
            AgreementPair("Q2", mine = false, judge = true)   // kinder
        )

        val result = agreement(pairs)
        assertEquals(2, result.total)
        assertEquals(0, result.same)
        assertEquals(0.0, result.percent, 0.001)
        assertEquals(1, result.judgeKinder)
        assertEquals(1, result.judgeHarsher)
        assertEquals(0, result.notJudged)
        assertEquals(result.total, result.same + result.judgeKinder + result.judgeHarsher)
    }

    @Test
    fun testMixed() {
        val pairs = listOf(
            AgreementPair("Q1", mine = true, judge = true),   // same
            AgreementPair("Q2", mine = false, judge = false),  // same
            AgreementPair("Q3", mine = false, judge = true),   // judgeKinder (mine=false, judge=true)
            AgreementPair("Q4", mine = true, judge = false),   // judgeHarsher (mine=true, judge=false)
            AgreementPair("Q5", mine = true, judge = true)    // same
        )

        val result = agreement(pairs)
        assertEquals(5, result.total)
        assertEquals(3, result.same)
        assertEquals(60.0, result.percent, 0.001)
        assertEquals(1, result.judgeKinder)
        assertEquals(1, result.judgeHarsher)
        assertEquals(0, result.notJudged)
        assertEquals(result.total, result.same + result.judgeKinder + result.judgeHarsher)
    }

    @Test
    fun testOneNotJudged() {
        val pairs = listOf(
            AgreementPair("Q1", mine = true, judge = true),   // same
            AgreementPair("Q2", mine = true, judge = false),  // judgeHarsher
            AgreementPair("Q3", mine = true, judge = null)    // notJudged
        )

        val result = agreement(pairs)
        assertEquals(2, result.total)
        assertEquals(1, result.same)
        assertEquals(50.0, result.percent, 0.001)
        assertEquals(0, result.judgeKinder)
        assertEquals(1, result.judgeHarsher)
        assertEquals(1, result.notJudged)
        assertEquals(result.total, result.same + result.judgeKinder + result.judgeHarsher)
    }

    @Test
    fun testAgreementEmpty() {
        val result = agreement(emptyList())
        assertEquals(0, result.total)
        assertEquals(0, result.same)
        assertEquals(0.0, result.percent, 0.001)
        assertEquals(0, result.judgeKinder)
        assertEquals(0, result.judgeHarsher)
        assertEquals(0, result.notJudged)
        assertEquals(result.total, result.same + result.judgeKinder + result.judgeHarsher)
    }
}
