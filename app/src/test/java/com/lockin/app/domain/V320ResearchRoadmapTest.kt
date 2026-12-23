package com.lockin.app.domain

import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.MockExamSessionEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V320ResearchRoadmapTest {

    private val all16FrontierIds = listOf(
        "mastery_linalg_ode",
        "mastery_multivar_vector_calc",
        "mastery_prob_stochastic",
        "mastery_convex_opt",
        "mastery_classical_lagrangian",
        "mastery_em_optics_asml",
        "mastery_dsp_signals",
        "mastery_embedded_cpp",
        "mastery_control_kalman",
        "mastery_cuda_parallel",
        "mastery_cv_opencv",
        "mastery_ros2_autonomy",
        "mastery_deep_learning_3d",
        "mastery_rl_sim2real",
        "mastery_sensor_fusion_edge",
        "mastery_research_paper_craft"
    )

    @Test
    fun all16FrontierResearchBlocksGenerateValidLv1To4ProblemsAndPromotionExams() {
        for (nodeId in all16FrontierIds) {
            for (lvl in 1..4) {
                for (seed in 1L..5L) {
                    val p = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(nodeId, seed = seed * 37L, forcedLevel = lvl)
                    assertEquals(nodeId, p.nodeId)
                    assertNotNull("Expected numeric answer for $nodeId Lv$lvl", p.expectedNumericAnswer)
                    assertTrue("Missing FirstPrinciples intro for $nodeId Lv$lvl", p.firstPrincipleIntro.length >= 40)
                    assertEquals("Expected 3 surgical hints for $nodeId Lv$lvl", 3, p.hints.size)
                    assertTrue("Expected Langkah 1..N structure for $nodeId Lv$lvl", p.solutionSteps.first().startsWith("Langkah 1:"))
                    assertFalse("No em-dash in question/intro for $nodeId", p.firstPrincipleIntro.contains('\u2014'))
                }
            }
            // Verify Promotion Exam generates 10 varied questions for Frontier blocks too
            val promoItems = PromotionExamEngine.generatePromotionQuestions(nodeId, targetLevel = 2, seed = 99L)
            assertEquals(10, promoItems.size)
            assertTrue(promoItems.map { it.targetLevel }.distinct().size == 2)
        }
    }

    @Test
    fun all28BlockSummariesAndAll6ProjectTutorialsExistWithZeroEmDashes() {
        assertTrue(BlockSummaryRepository.allGuides.size >= 28)
        for (nodeId in all16FrontierIds) {
            val g = BlockSummaryRepository.guideFor(nodeId)
            assertEquals(nodeId, g.nodeId)
            assertTrue(g.subTopics.isNotEmpty())
            assertFalse("Em-dash in ${g.nodeId}", g.overviewWhyItMatters.contains('\u2014'))
        }

        val all6Projects = listOf(
            "proj_imu_kalman",
            "proj_cv_tracking",
            "proj_webots_autonomy",
            "proj_asml_wafer_control",
            "proj_cuda_bev",
            "proj_gps_denied_vio"
        )
        assertEquals(6, ProjectTutorialRepository.guides.size)
        for (pid in all6Projects) {
            val t = ProjectTutorialRepository.guideFor(pid)
            assertEquals(pid, t.projectId)
            assertTrue("Project $pid needs >=2 detailed steps", t.steps.size >= 2)
            t.steps.forEach { st ->
                assertTrue(st.mathIntuition.isNotBlank())
                assertTrue(st.codeBlueprint.isNotBlank())
                assertTrue(st.verificationMetric.isNotBlank())
                assertFalse("Em-dash in $pid step ${st.stepNumber}", st.commonBugFix.contains('\u2014'))
            }
        }
    }

    @Test
    fun frontierBlocksTrackBktAndPromotionSeparatelyWithoutDilutingScholarshipReadiness() {
        val now = 1_780_000_000_000L
        val nodes = listOf(
            MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Blok 1: Aljabar", "", 20, 0, 60, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("mastery_linalg_ode", "CONTROL_ROBOTICS", "EVERGREEN_MASTERY", 13, "Riset 1: Linear Algebra", "", 40, 0, 1200, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("mastery_multivar_vector_calc", "ADV_MATH", "EVERGREEN_MASTERY", 18, "Riset 2: Multivar Calc", "", 35, 0, 1200, 0, "UNSTARTED", "", "[]")
        )
        val attempts = listOf(
            PracticeAttemptEntity("f1", "mastery_linalg_ode", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 300_000),
            PracticeAttemptEntity("f2", "mastery_linalg_ode", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 200_000),
            PracticeAttemptEntity("f3", "mastery_linalg_ode", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 100_000)
        )
        val plan = AdaptiveLearningEngine.computePlan(now, nodes, attempts, emptyList(), mockExamSessions = emptyList())
        // Scholarship readiness remains strictly 0 (not polluted by frontier attempts)
        assertEquals(0, plan.overallReadinessPercent)
        // Frontier mastery tracks separately > 0 and triggers Promotion Exam!
        assertTrue(plan.frontierMasteryPercent > 0)
        val la = plan.skillStates.first { it.nodeId == "mastery_linalg_ode" }
        assertTrue(la.readyForPromotionExam)
        assertEquals("promo_mastery_linalg_ode_L2", la.pendingExamBlueprintId)
        // Riset 2 stays locked until Riset 1 clears Blok Promotion Exam (Lv 3)!
        val mv = plan.skillStates.first { it.nodeId == "mastery_multivar_vector_calc" }
        assertFalse(mv.prerequisitesMet)

        // Passing promo_mastery_linalg_ode_L3 at 83% unlocks Riset 2!
        val passedL3 = MockExamSessionEntity("m_la3", "promo_mastery_linalg_ode_L3", "mastery_linalg_ode", "Ujian Blok", 12, 10, 83, 800, "LULUS_PERBATASAN", createdAtEpoch = now)
        val plan2 = AdaptiveLearningEngine.computePlan(now, nodes, attempts, emptyList(), mockExamSessions = listOf(passedL3))
        assertTrue(plan2.skillStates.first { it.nodeId == "mastery_multivar_vector_calc" }.prerequisitesMet)
    }
}
