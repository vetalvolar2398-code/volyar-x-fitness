package com.volyarx.fitness.engine.trainer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionLibraryTest {

    @Test fun everyMotionPassesAutomatedBiomechanicalChecks() {
        val problems = MotionLibrary.all.flatMap { m ->
            MotionValidator.validate(m) + if (m.unilateral) MotionValidator.validate(m.mirrored()) else emptyList()
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test fun checksHoldForLightAndHeavyBells() {
        for (kg in listOf(8, 24)) {
            val problems = MotionLibrary.all.flatMap { MotionValidator.validate(it, kbKg = kg) }
                .filter { it.check == "collision" || it.check == "floor" }
            assertTrue("kg=$kg\n" + problems.joinToString("\n"), problems.isEmpty())
        }
    }

    @Test fun idsAreUnique() {
        assertEquals(MotionLibrary.all.size, MotionLibrary.all.map { it.id }.toSet().size)
    }

    @Test fun validatorDetectsBrokenMotion() {
        // a "deadlift" whose bottom never reaches the floor and leans the body out of balance must be rejected
        val bad = MotionLibrary.deadlift.copy(
            id = "broken",
            keys = listOf(
                Key(0f, Pose.STAND), Key(0.5f, Pose.STAND.copy(trunkPitch = 70f).legs(-25f, 0f).arms(70f)), Key(1f, Pose.STAND),
            ),
        )
        val issues = MotionValidator.validate(bad)
        assertTrue(issues.any { it.check == "floor-contact" })
        assertTrue(issues.any { it.check == "balance" })
    }

    @Test fun loopIsSeamless() {
        for (m in MotionLibrary.all) {
            val a = m.poseAt(0f).toArray(); val b = m.poseAt(0.99999f).toArray()
            for (i in a.indices) assertEquals("${m.id}[$i]", a[i], b[i], 0.05f)
        }
    }

    @Test fun mirroringSwapsSides() {
        val m = MotionLibrary.strictPress.mirrored()
        assertEquals(KbHold.LEFT, m.hold)
        val f = m.frameAt(0.5f)
        assertTrue("left hand overhead", f[Joint.L_HAND].y > f[Joint.HEAD].y)
    }
}
