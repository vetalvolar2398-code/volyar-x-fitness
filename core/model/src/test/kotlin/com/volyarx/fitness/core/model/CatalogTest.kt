package com.volyarx.fitness.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    private val lib = ExerciseLibrary.loadBundled()

    @Test fun catalogSizeWithinTarget() {
        assertTrue("size=${lib.all.size}", lib.all.size in 100..150)
        assertEquals(1, lib.catalog.schemaVersion)
    }

    @Test fun idsAndSlugsUnique() {
        assertEquals(lib.all.size, lib.all.map { it.id }.toSet().size)
        assertEquals(lib.all.size, lib.all.map { it.slug }.toSet().size)
    }

    @Test fun referencesResolve() {
        for (e in lib.all) for (r in e.alternativeExercises + e.prerequisites) assertTrue("${e.id} -> $r", lib[r] != null)
    }

    @Test fun everyRecordComplete() {
        for (e in lib.all) {
            assertTrue(e.id, e.nameRu.isNotBlank() && e.nameEn.isNotBlank() && e.nameIt.isNotBlank())
            assertTrue(e.id, e.instructions.ru.size >= 3 && e.instructions.en.size == e.instructions.ru.size)
            assertTrue(e.id, e.primaryMuscles.isNotEmpty())
            assertTrue(e.id, e.commonMistakes.ru.isNotEmpty() && e.safetyWarnings.ru.isNotEmpty())
            assertTrue(e.id, e.sourceReferences.isNotEmpty())
            assertTrue(e.id, e.recommendedReps != null || e.recommendedDuration != null)
        }
    }

    @Test fun animationStatusIsConsistent() {
        for (e in lib.all) {
            if (e.animationStatus == AnimationStatus.READY) assertTrue(e.id, e.animationAsset != null)
            else assertTrue(e.id, e.animationAsset == null && e.verificationStatus == VerificationStatus.UNVERIFIED)
            assertTrue("nothing is expert-verified automatically", e.verificationStatus != VerificationStatus.EXPERT_VERIFIED)
        }
        assertTrue(lib.workoutReady.size >= 15)
    }

    @Test fun localizationFallback() {
        val e = lib.require("kb_two_hand_swing")
        assertEquals(e.instructions.en, e.instructions.get(AppLanguage.IT))
        assertEquals("Swing a due mani", e.name(AppLanguage.IT))
    }
}
