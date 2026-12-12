package com.volyarx.fitness.engine.trainer

import com.volyarx.fitness.core.model.AnimationStatus
import com.volyarx.fitness.core.model.ExerciseLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** READY exercises must point to an existing motion that passes the automated checks. */
class CatalogMotionTest {
    private val lib = ExerciseLibrary.loadBundled()

    @Test fun readyExercisesHaveValidatedMotions() {
        for (e in lib.all.filter { it.animationStatus == AnimationStatus.READY }) {
            val m = MotionLibrary.forAsset(e.animationAsset)
            assertNotNull("${e.id} -> ${e.animationAsset}", m)
            assertTrue(e.id, MotionValidator.validate(m!!).isEmpty())
            assertEquals("${e.id} unilateral flag must match its motion", m.unilateral, e.unilateral)
        }
    }

    @Test fun everyMotionIsUsedByTheCatalog() {
        val used = lib.all.mapNotNull { it.animationAsset?.removePrefix("motion:") }.toSet()
        assertEquals(emptySet<String>(), MotionLibrary.all.map { it.id }.toSet() - used)
    }
}
