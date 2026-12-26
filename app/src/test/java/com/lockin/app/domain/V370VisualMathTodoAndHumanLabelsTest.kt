package com.lockin.app.domain

import com.lockin.app.data.local.StudyScheduleBlockEntity
import com.lockin.app.data.preferences.LockInSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class V370VisualMathTodoAndHumanLabelsTest {

    @Test
    fun humanLabelMapperNeverLeavesUnderscoresOrRawSystemTokens() {
        val sampleErrorTags = listOf(
            "LANCAR", "SALAH_TANDA", "TERBURU_BURU", "SELISIH_HITUNG", "FAKTOR_DUA",
            "TERBALIK_RASIO", "SALAH_DESIMAL_10X", "KONSEP_ATURAN", "JEBAKAN_KONSEP",
            "AKAR_PALSU", "SALAH_DOMAIN", "SALAH_SATUAN", "SALAH_KUADRAN", "SLIP_SALIN_CANVAS",
            "RAGU_TAPI_BENAR", "BENAR_PAKAI_HINT", "LAMBAT_TAPI_BENAR", "BELUM_TAHU",
            "YAKIN_TAPI_SALAH", "WR_LOW_COMPLEX_SENTENCE", "WR_NO_CONTRAST_LINK",
            "WR_WORD_REPETITION", "WR_INFORMAL_REGISTER", "WR_PARAGRAPH_STRUCTURE",
            "WR_NO_HEDGING", "WR_MECHANICS", "SPK_LONG_PAUSE", "SPK_FILLER_STUMBLE",
            "SPK_MONOTONE", "SPK_DISCOURSE", "CUSTOM_UNKNOWN_CODE"
        )
        sampleErrorTags.forEach { raw ->
            val label = HumanLabelMapper.errorTagLabel(raw)
            assertTrue("Label for $raw must not be blank", label.isNotBlank())
            assertFalse("Label for $raw must not contain underscore: $label", label.contains('_'))
        }

        listOf("LULUS_KOMPETITIF", "LULUS_PERBATASAN", "BELUM_LULUS").forEach { v ->
            val lbl = HumanLabelMapper.examVerdictLabel(v)
            assertFalse(lbl.contains('_'))
        }
        listOf("AKTIF_KRONIS", "KAMBUH", "MEMBAIK", "SEMBUH").forEach { s ->
            val lbl = HumanLabelMapper.dnaStatusLabel(s)
            assertFalse(lbl.contains('_'))
        }
        listOf("NOT_STARTED", "LEARNED", "PRACTICED", "PROVEN", "TERKENDALA", "TERKUNCI").forEach { st ->
            val lbl = HumanLabelMapper.masteryStageLabel(st)
            assertFalse(lbl.contains('_'))
        }
        assertEquals("Matematika", HumanLabelMapper.pillarLabel("MATH"))
        assertEquals("Fisika", HumanLabelMapper.pillarLabel("PHYSICS"))
        assertEquals("Bahasa Inggris", HumanLabelMapper.pillarLabel("ENGLISH"))
    }

    @Test
    fun visualMathStepParserExtractsEquationsArrowsCancellationsAndDomainLine() {
        val rawSteps = listOf(
            "Langkah 1: Kunci Syarat Batas\nKarena hasil akar tidak negatif:\nx - 2 >= 0 => x >= 2",
            "Langkah 2: Kuadratkan Kedua Ruas\nAkar dan kuadrat saling meniadakan:\n(sqrt(x + 18))^2 = (x - 2)^2",
            "Langkah 3: Pindah Ruas & Faktorkan\nPindahkan semua suku ke kiri:\nx + 18 = x^2 - 4x + 4\nx^2 - 5x - 14 = 0",
            "Langkah 4: Validasi Akar Palsu\nUji x = -2 gagal (extraneous), sedangkan x = 7 valid.\nx = 7"
        )
        val parsed = VisualMathStepParser.parseSteps(rawSteps)
        assertEquals(4, parsed.size)

        assertEquals(VisualMathKind.DOMAIN_NUMBER_LINE, parsed[0].visualKind)
        assertTrue(parsed[0].equations.any { it.contains("x >= 2") })

        assertEquals(VisualMathKind.CANCEL_BOTH_SIDES, parsed[1].visualKind)
        assertTrue(parsed[1].cancelTokens != null)

        assertEquals(VisualMathKind.TRANSFER_ARROW, parsed[2].visualKind)
        assertTrue(parsed[2].transferSpec != null)
        assertTrue(parsed[2].equations.any { it.contains("x^2 - 5x - 14 = 0") })

        assertEquals(VisualMathKind.DOMAIN_NUMBER_LINE, parsed[3].visualKind)
        assertEquals("x = 7", parsed[3].domainCheck?.validValue)
        assertEquals("x = -2", parsed[3].domainCheck?.rejectedValue)
    }

    @Test
    fun mockExamGradeAlwaysPreservesOriginalQuestionAndSolutionSteps() {
        val bp = ScholarshipExamBlueprintEngine.blueprints.first()
        val items = ScholarshipExamBlueprintEngine.generateMockExam(bp, seed = 42L)
        val report = ScholarshipExamBlueprintEngine.gradeMockExam(
            blueprint = bp,
            items = items,
            answersByIndex = emptyMap(),
            durationsByIndex = emptyMap(),
            totalElapsedSeconds = 60
        )
        assertEquals(items.size, report.records.size)
        report.records.forEach { rec ->
            assertTrue("Record #${rec.questionIndex} must preserve non-blank questionText", rec.questionText.isNotBlank())
            assertTrue("Record #${rec.questionIndex} must preserve solutionSteps", rec.solutionSteps.isNotEmpty())
        }
    }

    @Test
    fun widgetDailyVibeTracksLiveAndCompletedTodoBlocksAccurately() {
        val wibNow = ZonedDateTime.now(WibTimeConverter.WIB_ZONE).withHour(10).withMinute(15)
        val today = wibNow.toLocalDate()
        val dow = today.dayOfWeek.value
        val blocks = listOf(
            StudyScheduleBlockEntity("b1", dow, 8 * 60, 45, "MATH", "math_b1_algebra", "Aljabar Pagi", true, 10, true),
            StudyScheduleBlockEntity("b2", dow, 10 * 60, 60, "PHYSICS", "phys_mext_core", "Fisika Live", true, 10, true),
            StudyScheduleBlockEntity("b3", dow, 19 * 60, 45, "ENGLISH", "eng_oral_math", "Speaking Sore", true, 10, true)
        )
        val vibe = WidgetDataAggregator.buildDailyVibe(
            nowEpoch = wibNow.toInstant().toEpochMilli(),
            sessions = emptyList(),
            attempts = emptyList(),
            oralRecordings = emptyList(),
            masteryNodes = emptyList(),
            schedules = blocks,
            settings = LockInSettings(
                completedScheduleDateWib = today.toString(),
                completedScheduleIdsCsv = "b1"
            )
        )
        assertEquals(1, vibe.todayDoneBlocks)
        assertEquals(3, vibe.todayTotalBlocks)
        assertEquals("Fisika Live", vibe.liveBlockTitle)
        assertTrue(vibe.nextWindowLabel.startsWith("LIVE"))

        val vibeAllDone = WidgetDataAggregator.buildDailyVibe(
            nowEpoch = wibNow.toInstant().toEpochMilli(),
            sessions = emptyList(),
            attempts = emptyList(),
            oralRecordings = emptyList(),
            masteryNodes = emptyList(),
            schedules = blocks,
            settings = LockInSettings(
                completedScheduleDateWib = today.toString(),
                completedScheduleIdsCsv = "b1,b2,b3"
            )
        )
        assertEquals(3, vibeAllDone.todayDoneBlocks)
        assertEquals("3/3 beres!", vibeAllDone.nextWindowLabel)
        assertEquals(WidgetMascotMood.CROWN_SLAY, vibeAllDone.mood)
    }
}
