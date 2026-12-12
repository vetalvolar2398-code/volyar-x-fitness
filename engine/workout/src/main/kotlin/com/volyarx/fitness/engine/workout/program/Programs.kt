package com.volyarx.fitness.engine.workout.program

import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.LocalizedText
import com.volyarx.fitness.engine.workout.TimelineCompiler
import com.volyarx.fitness.engine.workout.WorkoutItem
import com.volyarx.fitness.engine.workout.WorkoutPlan
import com.volyarx.fitness.engine.workout.WorkoutProtocol

enum class ProgramCategory { BEGINNER, INTERMEDIATE, ADVANCED, FULL_BODY, STRENGTH, FAT_LOSS, ENDURANCE, UPPER_BODY, LOWER_BODY, CORE, MOBILITY, EXPRESS }

/** Weight role of an exercise inside a program, used to pick a bell from the user's set. */
enum class Load { LIGHT, MEDIUM, HEAVY, NONE }

data class ProgramEntry(val exerciseId: String, val load: Load = Load.MEDIUM, val reps: Int? = null, val sets: Int = 1, val restBetweenSets: Int = 0)

data class ProgramTemplate(
    val id: String,
    val category: ProgramCategory,
    val level: FitnessLevel,
    val name: LocalizedText,
    val description: LocalizedText,
    val protocol: WorkoutProtocol,
    val entries: List<ProgramEntry>,
    val workSeconds: Int? = 40,
    val restSeconds: Int = 20,
    val roundRestSeconds: Int = 60,
    val defaultMinutes: Int = 20,
    val fixedRounds: Int? = null,
) {
    val exerciseIds: List<String> get() = entries.map { it.exerciseId }
}

object WarmUps {
    val standard = listOf(
        WorkoutItem("bw_march", workSeconds = 30), WorkoutItem("bw_arm_sweeps", workSeconds = 30),
        WorkoutItem("bw_hip_hinge", workSeconds = 30), WorkoutItem("bw_squat", workSeconds = 30),
    )
    val short = listOf(WorkoutItem("bw_march", workSeconds = 20), WorkoutItem("bw_hip_hinge", workSeconds = 20))
    val coolDown = listOf(WorkoutItem("bw_march", workSeconds = 30), WorkoutItem("bw_forward_fold", workSeconds = 45))
    val shortCoolDown = listOf(WorkoutItem("bw_forward_fold", workSeconds = 30))
}

/** Picks a bell for a load role from the weights the user owns (kg, any order). */
fun pickWeight(available: List<Int>, load: Load, level: FitnessLevel): Int? {
    if (load == Load.NONE || available.isEmpty()) return null
    val w = available.distinct().sorted()
    val base = when (level) { FitnessLevel.BEGINNER -> 0; FitnessLevel.INTERMEDIATE -> w.size / 2; FitnessLevel.ADVANCED -> w.lastIndex }
    val idx = when (load) { Load.LIGHT -> base - 1; Load.MEDIUM -> base; Load.HEAVY -> base + 1; Load.NONE -> base }
    return w[idx.coerceIn(0, w.lastIndex)]
}

object ProgramLibrary {
    private fun t(ru: String, en: String, it: String) = LocalizedText(ru, en, it)
    private fun e(id: String, load: Load = Load.MEDIUM) = ProgramEntry(id, load)

    val all: List<ProgramTemplate> = listOf(
        ProgramTemplate("beginner_foundations", ProgramCategory.BEGINNER, FitnessLevel.BEGINNER,
            t("Основы: первая неделя", "Foundations: Week One", "Fondamenti: prima settimana"),
            t("Тяга, присед, жим и тяга в наклоне — база техники в спокойном темпе 30/30.", "Deadlift, squat, press and row — the technical base at an easy 30/30 pace.", "Stacco, squat, press e rematore — la base tecnica con ritmo 30/30."),
            WorkoutProtocol.CIRCUIT, listOf(e("kb_deadlift", Load.HEAVY), e("kb_goblet_squat"), e("kb_single_arm_row"), e("kb_half_kneeling_press", Load.LIGHT), e("kb_farmer_carry")),
            workSeconds = 30, restSeconds = 30, roundRestSeconds = 60, defaultMinutes = 20),
        ProgramTemplate("intermediate_builder", ProgramCategory.INTERMEDIATE, FitnessLevel.INTERMEDIATE,
            t("Средний уровень: баллистика и сила", "Intermediate: Ballistics & Strength", "Intermedio: balistica e forza"),
            t("Мах одной рукой, взятие на грудь, сплит-присед, жим и тяга.", "One-arm swing, clean, split squat, press and row.", "Swing a un braccio, clean, split squat, press e rematore."),
            WorkoutProtocol.CIRCUIT, listOf(e("kb_one_hand_swing"), e("kb_single_clean"), e("kb_split_squat"), e("kb_strict_press", Load.LIGHT), e("kb_single_arm_row"), e("kb_russian_twist", Load.LIGHT)),
            workSeconds = 40, restSeconds = 20, defaultMinutes = 30),
        ProgramTemplate("advanced_athlete", ProgramCategory.ADVANCED, FitnessLevel.ADVANCED,
            t("Продвинутый атлет", "Advanced Athlete", "Atleta avanzato"),
            t("Рывок, двойной фронтальный присед, жимовой швунг и тяга на одной ноге.", "Snatch, double front squat, push press and single-leg deadlift.", "Strappo, squat frontale doppio, push press e stacco a una gamba."),
            WorkoutProtocol.CIRCUIT, listOf(e("kb_single_snatch"), e("kb_double_front_squat"), e("kb_push_press"), e("kb_single_leg_deadlift"), e("kb_clean_and_press"), e("kb_overhead_carry", Load.LIGHT)),
            workSeconds = 40, restSeconds = 20, defaultMinutes = 30),
        ProgramTemplate("full_body", ProgramCategory.FULL_BODY, FitnessLevel.BEGINNER,
            t("Всё тело", "Full Body", "Corpo intero"),
            t("Сбалансированная круговая тренировка всех мышечных групп.", "A balanced full-body circuit.", "Un circuito bilanciato per tutto il corpo."),
            WorkoutProtocol.CIRCUIT, listOf(e("kb_two_hand_swing"), e("kb_goblet_squat"), e("kb_floor_press"), e("kb_single_arm_row"), e("kb_romanian_deadlift"), e("kb_suitcase_carry")),
            workSeconds = 40, restSeconds = 20, defaultMinutes = 20),
        ProgramTemplate("strength_sets", ProgramCategory.STRENGTH, FitnessLevel.INTERMEDIATE,
            t("Сила: подходы и повторения", "Strength: Sets & Reps", "Forza: serie e ripetizioni"),
            t("Тяжёлые подходы по 5–8 повторений с полноценным отдыхом. Повторения подтверждаете вы.", "Heavy sets of 5–8 reps with full rest. You confirm the reps.", "Serie pesanti da 5–8 ripetizioni con recupero completo. Confermi tu le ripetizioni."),
            WorkoutProtocol.STRENGTH_SETS, listOf(
                ProgramEntry("kb_double_front_squat", Load.HEAVY, reps = 5, sets = 4, restBetweenSets = 90),
                ProgramEntry("kb_strict_press", Load.MEDIUM, reps = 5, sets = 3, restBetweenSets = 75),
                ProgramEntry("kb_sumo_deadlift", Load.HEAVY, reps = 8, sets = 3, restBetweenSets = 90),
                ProgramEntry("kb_single_arm_row", Load.HEAVY, reps = 8, sets = 3, restBetweenSets = 60)),
            workSeconds = null, restSeconds = 90, roundRestSeconds = 0, defaultMinutes = 45, fixedRounds = 1),
        ProgramTemplate("fat_loss_hiit", ProgramCategory.FAT_LOSS, FitnessLevel.INTERMEDIATE,
            t("Жиросжигание HIIT", "Fat Loss HIIT", "HIIT brucia grassi"),
            t("Интервалы 35/20 с махами, приседами и высокой тягой.", "35/20 intervals with swings, squats and high pulls.", "Intervalli 35/20 con swing, squat e high pull."),
            WorkoutProtocol.HIIT, listOf(e("kb_two_hand_swing"), e("kb_goblet_squat"), e("kb_high_pull"), e("kb_lateral_lunge", Load.LIGHT), e("kb_squat_to_press", Load.LIGHT), e("bw_march", Load.NONE)),
            workSeconds = 35, restSeconds = 20, roundRestSeconds = 60, defaultMinutes = 20),
        ProgramTemplate("endurance_emom", ProgramCategory.ENDURANCE, FitnessLevel.INTERMEDIATE,
            t("Выносливость EMOM", "Endurance EMOM", "Resistenza EMOM"),
            t("Каждую минуту: чётные — 12 махов, нечётные — 8 приседов. Остаток минуты — отдых.", "Every minute: swings and goblet squats alternate. Rest for the rest of the minute.", "Ogni minuto: swing e goblet squat alternati. Recupero per il resto del minuto."),
            WorkoutProtocol.EMOM, listOf(ProgramEntry("kb_two_hand_swing", reps = 12), ProgramEntry("kb_goblet_squat", reps = 8)),
            workSeconds = null, restSeconds = 0, roundRestSeconds = 0, defaultMinutes = 20),
        ProgramTemplate("upper_body", ProgramCategory.UPPER_BODY, FitnessLevel.BEGINNER,
            t("Верх тела", "Upper Body", "Parte superiore"),
            t("Жимы, тяги и руки.", "Presses, rows and arms.", "Spinte, trazioni e braccia."),
            WorkoutProtocol.TIMED, listOf(e("kb_half_kneeling_press", Load.LIGHT), e("kb_single_arm_row"), e("kb_floor_press"), e("kb_horn_curl", Load.LIGHT), e("kb_rack_carry", Load.LIGHT)),
            workSeconds = 40, restSeconds = 20, defaultMinutes = 20),
        ProgramTemplate("lower_body", ProgramCategory.LOWER_BODY, FitnessLevel.BEGINNER,
            t("Низ тела", "Lower Body", "Parte inferiore"),
            t("Приседы, тяги и выпады.", "Squats, hinges and lunges.", "Squat, stacchi e affondi."),
            WorkoutProtocol.TIMED, listOf(e("kb_goblet_squat"), e("kb_romanian_deadlift", Load.HEAVY), e("kb_split_squat", Load.LIGHT), e("kb_sumo_squat"), e("kb_suitcase_deadlift")),
            workSeconds = 40, restSeconds = 20, defaultMinutes = 25),
        ProgramTemplate("core_stability", ProgramCategory.CORE, FitnessLevel.BEGINNER,
            t("Кор и стабильность", "Core & Stability", "Core e stabilità"),
            t("Косые, пресс, переноски — корпус как монолит.", "Obliques, abs and carries for a rock-solid trunk.", "Obliqui, addome e trasporti per un tronco solido."),
            WorkoutProtocol.TIMED, listOf(e("kb_russian_twist", Load.LIGHT), e("kb_side_bend"), e("kb_sit_up", Load.LIGHT), e("kb_suitcase_carry"), e("kb_rack_carry", Load.LIGHT)),
            workSeconds = 35, restSeconds = 25, defaultMinutes = 15),
        ProgramTemplate("mobility_flow", ProgramCategory.MOBILITY, FitnessLevel.BEGINNER,
            t("Мобильность", "Mobility Flow", "Mobilità"),
            t("Спокойный поток для подвижности бёдер и плеч.", "A calm flow for hip and shoulder mobility.", "Un flusso tranquillo per anche e spalle."),
            WorkoutProtocol.TIMED, listOf(e("bw_arm_sweeps", Load.NONE), e("bw_hip_hinge", Load.NONE), e("bw_squat", Load.NONE), e("kb_lateral_lunge", Load.LIGHT), e("bw_forward_fold", Load.NONE)),
            workSeconds = 45, restSeconds = 15, roundRestSeconds = 30, defaultMinutes = 15),
        ProgramTemplate("express_tabata", ProgramCategory.EXPRESS, FitnessLevel.INTERMEDIATE,
            t("Экспресс Табата", "Express Tabata", "Tabata express"),
            t("Два блока Табата: 8 × (20 с работы / 10 с отдыха).", "Two Tabata blocks: 8 × (20 s work / 10 s rest).", "Due blocchi Tabata: 8 × (20 s lavoro / 10 s recupero)."),
            WorkoutProtocol.TABATA, listOf(e("kb_two_hand_swing"), e("kb_goblet_squat")),
            workSeconds = 20, restSeconds = 10, roundRestSeconds = 60, defaultMinutes = 10, fixedRounds = 1),
        ProgramTemplate("amrap_12", ProgramCategory.EXPRESS, FitnessLevel.INTERMEDIATE,
            t("AMRAP 12 минут", "AMRAP 12", "AMRAP 12"),
            t("Максимум кругов за 12 минут: 15 махов, 10 приседов, 10 тяг сумо.", "As many rounds as possible in 12 minutes: 15 swings, 10 squats, 10 sumo deadlifts.", "Più giri possibili in 12 minuti: 15 swing, 10 squat, 10 stacchi sumo."),
            WorkoutProtocol.AMRAP, listOf(ProgramEntry("kb_two_hand_swing", reps = 15), ProgramEntry("kb_goblet_squat", reps = 10), ProgramEntry("kb_sumo_deadlift", reps = 10)),
            workSeconds = 720, restSeconds = 0, defaultMinutes = 20, fixedRounds = 1),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** Instantiate a template for the user's bells and the requested duration (minutes). */
    fun build(tpl: ProgramTemplate, library: ExerciseLibrary, weights: List<Int>, level: FitnessLevel, minutes: Int): WorkoutPlan {
        val uni = { id: String -> library[id]?.unilateral == true }
        val short = minutes <= 10
        val warm = if (short) WarmUps.short else WarmUps.standard
        val cool = if (short) WarmUps.shortCoolDown else WarmUps.coolDown
        fun w(en: ProgramEntry) = pickWeight(weights, en.load, level).takeIf { library[en.exerciseId]?.equipmentCount != 0 }
        val items: List<WorkoutItem> = when (tpl.protocol) {
            WorkoutProtocol.TABATA -> tpl.entries.mapIndexed { i, en ->
                WorkoutItem(en.exerciseId, w(en), workSeconds = 20, sets = 8, restBetweenSetsSeconds = 10, restSeconds = if (i < tpl.entries.lastIndex) 60 else 0)
            }
            WorkoutProtocol.EMOM -> tpl.entries.map { en -> WorkoutItem(en.exerciseId, w(en), reps = en.reps, emom = true) }
            WorkoutProtocol.AMRAP -> listOf(WorkoutItem(tpl.entries.first().exerciseId, w(tpl.entries.first()),
                workSeconds = ((minutes - 5).coerceIn(5, 30)) * 60, amrapExerciseIds = tpl.exerciseIds, amrapReps = tpl.entries.map { it.reps ?: 10 }))
            WorkoutProtocol.STRENGTH_SETS, WorkoutProtocol.REPS -> tpl.entries.map { en ->
                WorkoutItem(en.exerciseId, w(en), reps = en.reps, sets = en.sets, restBetweenSetsSeconds = en.restBetweenSets, restSeconds = tpl.restSeconds, unilateral = uni(en.exerciseId))
            }
            else -> tpl.entries.map { en ->
                WorkoutItem(en.exerciseId, w(en), workSeconds = if (uni(en.exerciseId)) ((tpl.workSeconds ?: 40) * 3 / 4) else tpl.workSeconds, restSeconds = tpl.restSeconds, unilateral = uni(en.exerciseId))
            }
        }
        val base = WorkoutPlan(tpl.id, tpl.name.en, tpl.protocol, items, rounds = 1, roundRestSeconds = tpl.roundRestSeconds, warmUp = warm, coolDown = cool)
        val rounds = tpl.fixedRounds ?: fitRounds(base, minutes, uni)
        return base.copy(rounds = rounds)
    }

    /** Largest number of rounds that fits into [minutes] (at least one). */
    fun fitRounds(plan: WorkoutPlan, minutes: Int, uni: (String) -> Boolean): Int {
        val target = minutes * 60_000L
        var best = 1
        for (r in 1..20) {
            val d = TimelineCompiler.estimateDurationMs(TimelineCompiler.compile(plan.copy(rounds = r), uni))
            if (d <= target) best = r else break
        }
        return best
    }
}
