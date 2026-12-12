package com.volyarx.fitness.ui

import com.volyarx.fitness.core.model.AppLanguage
import com.volyarx.fitness.core.model.Difficulty
import com.volyarx.fitness.core.model.ExerciseFamily
import com.volyarx.fitness.core.model.FitnessLevel
import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.core.model.Restriction
import com.volyarx.fitness.core.model.TrainingGoal
import com.volyarx.fitness.engine.workout.WorkoutProtocol
import com.volyarx.fitness.engine.workout.program.ProgramCategory

/** Localized labels for domain enums (kept next to the localized catalog data rather than in XML). */
private class L(val ru: String, val en: String, val it: String) {
    fun get(lang: AppLanguage) = when (lang) { AppLanguage.RU -> ru; AppLanguage.EN -> en; AppLanguage.IT -> it }
}

private val muscles = mapOf(
    Muscle.QUADRICEPS to L("Квадрицепсы", "Quadriceps", "Quadricipiti"),
    Muscle.HAMSTRINGS to L("Бицепс бедра", "Hamstrings", "Femorali"),
    Muscle.GLUTES to L("Ягодицы", "Glutes", "Glutei"),
    Muscle.ADDUCTORS to L("Приводящие", "Adductors", "Adduttori"),
    Muscle.CALVES to L("Икры", "Calves", "Polpacci"),
    Muscle.HIP_FLEXORS to L("Сгибатели бедра", "Hip flexors", "Flessori dell'anca"),
    Muscle.LOWER_BACK to L("Поясница", "Lower back", "Zona lombare"),
    Muscle.UPPER_BACK to L("Верх спины", "Upper back", "Dorso alto"),
    Muscle.LATS to L("Широчайшие", "Lats", "Dorsali"),
    Muscle.TRAPS to L("Трапеции", "Traps", "Trapezi"),
    Muscle.CHEST to L("Грудь", "Chest", "Petto"),
    Muscle.FRONT_DELTS to L("Передние дельты", "Front delts", "Deltoidi anteriori"),
    Muscle.SIDE_DELTS to L("Средние дельты", "Side delts", "Deltoidi laterali"),
    Muscle.REAR_DELTS to L("Задние дельты", "Rear delts", "Deltoidi posteriori"),
    Muscle.BICEPS to L("Бицепсы", "Biceps", "Bicipiti"),
    Muscle.TRICEPS to L("Трицепсы", "Triceps", "Tricipiti"),
    Muscle.FOREARMS to L("Предплечья", "Forearms", "Avambracci"),
    Muscle.ABS to L("Пресс", "Abs", "Addominali"),
    Muscle.OBLIQUES to L("Косые мышцы", "Obliques", "Obliqui"),
)

private val families = mapOf(
    ExerciseFamily.SWING to L("Махи", "Swings", "Swing"),
    ExerciseFamily.CLEAN to L("Взятия", "Cleans", "Clean"),
    ExerciseFamily.SNATCH to L("Рывки", "Snatches", "Strappi"),
    ExerciseFamily.PRESS to L("Жимы", "Presses", "Distensioni"),
    ExerciseFamily.SQUAT to L("Приседания", "Squats", "Squat"),
    ExerciseFamily.DEADLIFT to L("Тяги с пола", "Deadlifts", "Stacchi"),
    ExerciseFamily.ROW to L("Тяги", "Rows", "Rematori"),
    ExerciseFamily.LUNGE to L("Выпады", "Lunges", "Affondi"),
    ExerciseFamily.CORE to L("Кор", "Core", "Core"),
    ExerciseFamily.CARRY to L("Переноски", "Carries", "Trasporti"),
    ExerciseFamily.ARMS to L("Руки", "Arms", "Braccia"),
    ExerciseFamily.CHEST to L("Грудь", "Chest", "Petto"),
    ExerciseFamily.SHOULDERS to L("Плечи", "Shoulders", "Spalle"),
    ExerciseFamily.POSTERIOR_CHAIN to L("Задняя цепь", "Posterior chain", "Catena posteriore"),
    ExerciseFamily.GRIP to L("Хват", "Grip", "Presa"),
    ExerciseFamily.MOBILITY to L("Мобильность", "Mobility", "Mobilità"),
    ExerciseFamily.WARM_UP to L("Разминка", "Warm-up", "Riscaldamento"),
    ExerciseFamily.COOL_DOWN to L("Заминка", "Cool-down", "Defaticamento"),
    ExerciseFamily.SPORT to L("Гиревой спорт", "Girevoy sport", "Girevoy sport"),
    ExerciseFamily.COMPLEX to L("Комплексы", "Complexes", "Complessi"),
    ExerciseFamily.CONDITIONING to L("Кондиции", "Conditioning", "Condizionamento"),
)

fun Muscle.label(lang: AppLanguage) = muscles.getValue(this).get(lang)
fun ExerciseFamily.label(lang: AppLanguage) = families.getValue(this).get(lang)

fun Difficulty.label(lang: AppLanguage) = when (this) {
    Difficulty.BEGINNER -> L("Новичок", "Beginner", "Principiante")
    Difficulty.INTERMEDIATE -> L("Средний", "Intermediate", "Intermedio")
    Difficulty.ADVANCED -> L("Продвинутый", "Advanced", "Avanzato")
}.get(lang)

fun FitnessLevel.label(lang: AppLanguage) = when (this) {
    FitnessLevel.BEGINNER -> L("Новичок", "Beginner", "Principiante")
    FitnessLevel.INTERMEDIATE -> L("Средний", "Intermediate", "Intermedio")
    FitnessLevel.ADVANCED -> L("Продвинутый", "Advanced", "Avanzato")
}.get(lang)

fun TrainingGoal.label(lang: AppLanguage) = when (this) {
    TrainingGoal.FAT_LOSS -> L("Жиросжигание", "Fat loss", "Dimagrimento")
    TrainingGoal.STRENGTH -> L("Сила", "Strength", "Forza")
    TrainingGoal.ENDURANCE -> L("Выносливость", "Endurance", "Resistenza")
    TrainingGoal.GENERAL_FITNESS -> L("Общая форма", "General fitness", "Forma generale")
    TrainingGoal.MUSCLE_GAIN -> L("Мышечная масса", "Muscle gain", "Massa muscolare")
    TrainingGoal.MOBILITY -> L("Мобильность", "Mobility", "Mobilità")
}.get(lang)

fun Restriction.label(lang: AppLanguage) = when (this) {
    Restriction.LOWER_BACK -> L("Поясница", "Lower back", "Zona lombare")
    Restriction.KNEES -> L("Колени", "Knees", "Ginocchia")
    Restriction.SHOULDERS -> L("Плечи", "Shoulders", "Spalle")
    Restriction.WRISTS -> L("Запястья", "Wrists", "Polsi")
    Restriction.HIPS -> L("Тазобедренные суставы", "Hips", "Anche")
    Restriction.NECK -> L("Шея", "Neck", "Collo")
    Restriction.HIGH_BLOOD_PRESSURE -> L("Повышенное давление", "High blood pressure", "Pressione alta")
    Restriction.PREGNANCY -> L("Беременность", "Pregnancy", "Gravidanza")
}.get(lang)

fun WorkoutProtocol.label(lang: AppLanguage) = when (this) {
    WorkoutProtocol.TIMED -> L("По времени", "Timed", "A tempo")
    WorkoutProtocol.REPS -> L("Повторения", "Reps", "Ripetizioni")
    WorkoutProtocol.CIRCUIT -> L("Круговая", "Circuit", "Circuito")
    WorkoutProtocol.HIIT -> L("HIIT", "HIIT", "HIIT")
    WorkoutProtocol.TABATA -> L("Табата", "Tabata", "Tabata")
    WorkoutProtocol.EMOM -> L("EMOM", "EMOM", "EMOM")
    WorkoutProtocol.AMRAP -> L("AMRAP", "AMRAP", "AMRAP")
    WorkoutProtocol.STRENGTH_SETS -> L("Силовые подходы", "Strength sets", "Serie di forza")
    WorkoutProtocol.CUSTOM -> L("Своя", "Custom", "Personalizzato")
}.get(lang)

fun ProgramCategory.label(lang: AppLanguage) = when (this) {
    ProgramCategory.BEGINNER -> L("Новичок", "Beginner", "Principiante")
    ProgramCategory.INTERMEDIATE -> L("Средний", "Intermediate", "Intermedio")
    ProgramCategory.ADVANCED -> L("Продвинутый", "Advanced", "Avanzato")
    ProgramCategory.FULL_BODY -> L("Всё тело", "Full body", "Total body")
    ProgramCategory.STRENGTH -> L("Сила", "Strength", "Forza")
    ProgramCategory.FAT_LOSS -> L("Жиросжигание", "Fat loss", "Dimagrimento")
    ProgramCategory.ENDURANCE -> L("Выносливость", "Endurance", "Resistenza")
    ProgramCategory.UPPER_BODY -> L("Верх тела", "Upper body", "Parte superiore")
    ProgramCategory.LOWER_BODY -> L("Низ тела", "Lower body", "Parte inferiore")
    ProgramCategory.CORE -> L("Кор", "Core", "Core")
    ProgramCategory.MOBILITY -> L("Мобильность", "Mobility", "Mobilità")
    ProgramCategory.EXPRESS -> L("Экспресс", "Express", "Express")
}.get(lang)
