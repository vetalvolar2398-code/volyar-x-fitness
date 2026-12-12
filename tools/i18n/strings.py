#!/usr/bin/env python3
"""Single source of UI strings (RU default, EN, IT). Run to regenerate app/src/main/res/values*/strings.xml."""
import os
from xml.sax.saxutils import escape

S = {
 "app_name": ("VOLYAR X", "VOLYAR X", "VOLYAR X"),
 "tab_home": ("Главная", "Home", "Home"),
 "tab_library": ("Упражнения", "Exercises", "Esercizi"),
 "tab_programs": ("Программы", "Programs", "Programmi"),
 "tab_progress": ("Прогресс", "Progress", "Progressi"),
 "tab_profile": ("Профиль", "Profile", "Profilo"),
 "back": ("Назад", "Back", "Indietro"),
 "start": ("Старт", "Start", "Inizia"),
 "pause": ("Пауза", "Pause", "Pausa"),
 "resume": ("Продолжить", "Resume", "Riprendi"),
 "play": ("Воспроизвести", "Play", "Riproduci"),
 "skip": ("Пропустить", "Skip", "Salta"),
 "restart": ("Заново", "Restart", "Ricomincia"),
 "stop": ("Завершить", "Stop", "Termina"),
 "save": ("Сохранить", "Save", "Salva"),
 "saved_update": ("Обновить", "Update", "Aggiorna"),
 "cancel": ("Отмена", "Cancel", "Annulla"),
 "delete": ("Удалить", "Delete", "Elimina"),
 "edit": ("Изменить", "Edit", "Modifica"),
 "add": ("Добавить", "Add", "Aggiungi"),
 "done": ("Готово", "Done", "Fatto"),
 "discard": ("Не сохранять", "Discard", "Scarta"),
 "search": ("Поиск упражнений", "Search exercises", "Cerca esercizi"),
 "name": ("Имя", "Name", "Nome"),
 "favorite": ("Избранное", "Favorite", "Preferito"),
 "kg": ("%1$d кг", "%1$d kg", "%1$d kg"),
 "minutes_short": ("%1$d мин", "%1$d min", "%1$d min"),
 "minutes_approx": ("≈ %1$d мин", "≈ %1$d min", "≈ %1$d min"),
 "seconds_short": ("%1$d с", "%1$d s", "%1$d s"),
 "seconds_range": ("%1$d–%2$d с", "%1$d–%2$d s", "%1$d–%2$d s"),
 "sets_x": ("%1$d подх.", "%1$d sets", "%1$d serie"),
 "per_side": ("на сторону", "per side", "per lato"),
 "amrap_block": ("AMRAP-блок · %1$d упр.", "AMRAP block · %1$d exercises", "Blocco AMRAP · %1$d esercizi"),
 "warm_up": ("Разминка", "Warm-up", "Riscaldamento"),
 "cool_down": ("Заминка", "Cool-down", "Defaticamento"),
 "main_block": ("Основная часть", "Main block", "Parte principale"),
 # home
 "home_greeting": ("Готов к тренировке?", "Ready to train?", "Pronto ad allenarti?"),
 "home_greeting_name": ("%1$s, готов к тренировке?", "%1$s, ready to train?", "%1$s, pronto ad allenarti?"),
 "home_resume_title": ("Незавершённая тренировка", "Unfinished workout", "Allenamento non terminato"),
 "home_resume_body": ("Тренировка на паузе. Нажмите, чтобы продолжить.", "Your workout is paused. Tap to continue.", "L'allenamento è in pausa. Tocca per continuare."),
 "home_today": ("Тренировка на сегодня", "Today's workout", "Allenamento di oggi"),
 "home_generate": ("Собрать тренировку", "Build my workout", "Crea allenamento"),
 "home_programs_for_you": ("Программы для вас", "Programs for you", "Programmi per te"),
 "home_last_workout": ("Последняя тренировка", "Last workout", "Ultimo allenamento"),
 "home_library": ("Энциклопедия", "Encyclopedia", "Enciclopedia"),
 "home_library_body": ("%1$d упражнений с гирями, %2$d с анимацией тренера. Техника, дыхание, ошибки и безопасность.", "%1$d kettlebell exercises, %2$d with trainer animation. Technique, breathing, mistakes and safety.", "%1$d esercizi con kettlebell, %2$d con animazione. Tecnica, respirazione, errori e sicurezza."),
 "stat_streak": ("дней подряд", "day streak", "giorni di fila"),
 "stat_minutes": ("минут", "minutes", "minuti"),
 "stat_workouts": ("тренировок", "workouts", "allenamenti"),
 "stat_reps": ("повторений", "reps", "ripetizioni"),
 "stat_rpe": ("средний RPE", "average RPE", "RPE medio"),
 "disclaimer_short": ("Приложение не заменяет консультацию врача или тренера. Прекратите упражнение при боли или плохом самочувствии.", "This app does not replace advice from a doctor or coach. Stop if you feel pain or unwell.", "L'app non sostituisce il parere di un medico o di un allenatore. Fermati in caso di dolore o malessere."),
 "disclaimer_title": ("Важно о безопасности", "Safety first", "Sicurezza prima di tutto"),
 "disclaimer_full": ("VOLYAR X — информационный тренировочный помощник, а не медицинское изделие. Он не ставит диагнозы и не даёт медицинских рекомендаций. Перед началом тренировок проконсультируйтесь с врачом, особенно при заболеваниях, травмах, беременности или повышенном давлении. Анимации техники прошли автоматические биомеханические проверки, но не проверены сертифицированным специалистом. Тренируйтесь на свободном месте, начинайте с лёгкого веса и прекращайте упражнение при боли, головокружении или плохом самочувствии.",
                     "VOLYAR X is an informational training assistant, not a medical device. It does not diagnose and gives no medical advice. Consult a doctor before training, especially with illnesses, injuries, pregnancy or high blood pressure. Technique animations passed automated biomechanical checks but have not been reviewed by a certified specialist. Train in a clear space, start light and stop if you feel pain, dizziness or unwell.",
                     "VOLYAR X è un assistente informativo all'allenamento, non un dispositivo medico. Non fa diagnosi né fornisce consigli medici. Consulta un medico prima di allenarti, soprattutto in caso di malattie, infortuni, gravidanza o pressione alta. Le animazioni della tecnica hanno superato controlli biomeccanici automatici ma non sono state verificate da uno specialista certificato. Allenati in uno spazio libero, inizia leggero e fermati in caso di dolore, vertigini o malessere."),
 "disclaimer_accept": ("Я прочитал(а) и принимаю", "I have read and accept", "Ho letto e accetto"),
 "onboarding_subtitle": ("Виртуальный тренер по гирям. Офлайн, без регистрации.", "Virtual kettlebell coach. Offline, no sign-up.", "Coach virtuale per kettlebell. Offline, senza registrazione."),
 "about_you": ("О вас", "About you", "Su di te"),
 "get_started": ("Начать", "Get started", "Inizia"),
 # generator
 "generator_title": ("Генератор", "Generator", "Generatore"),
 "generator_body": ("Тренировка под ваш уровень, цель и гири", "A workout for your level, goal and bells", "Allenamento per livello, obiettivo e kettlebell"),
 "generator_notes": ("Корректировки", "Adjustments", "Adattamenti"),
 "generated_title": ("Тренировка на %1$d мин", "%1$d-min workout", "Allenamento da %1$d min"),
 "regenerate": ("Другая", "Shuffle", "Un'altra"),
 "edit_profile": ("Изменить профиль", "Edit profile", "Modifica profilo"),
 "note_deload_rpe": ("Прошлая тренировка была очень тяжёлой (RPE 9–10): объём снижен, отдых увеличен.", "Last workout was very hard (RPE 9–10): volume reduced, rest increased.", "L'ultimo allenamento è stato molto duro (RPE 9–10): volume ridotto, recupero aumentato."),
 "note_progression": ("Последние тренировки были лёгкими: объём немного увеличен.", "Recent workouts felt easy: volume slightly increased.", "Gli ultimi allenamenti erano facili: volume leggermente aumentato."),
 "note_deload_frequency": ("5+ тренировок за неделю: объём снижен для восстановления.", "5+ workouts this week: volume reduced for recovery.", "5+ allenamenti questa settimana: volume ridotto per il recupero."),
 "note_age": ("Консервативная нагрузка с учётом возраста.", "Conservative load for your age.", "Carico prudente in base all'età."),
 "note_ballistics_locked": ("Махи, взятия и рывки откроются после 6 тренировок — сначала база техники.", "Swings, cleans and snatches unlock after 6 workouts — technique basics first.", "Swing, clean e strappi si sbloccano dopo 6 allenamenti — prima le basi."),
 "note_restrictions": ("Исключены упражнения, противопоказанные при указанных ограничениях.", "Exercises contraindicated for your restrictions are excluded.", "Esclusi gli esercizi controindicati per le tue limitazioni."),
 "note_limited_pool": ("Мало подходящих упражнений — тренировка упрощена.", "Few suitable exercises — the workout is simplified.", "Pochi esercizi adatti — allenamento semplificato."),
 # library
 "library_counts": ("%1$d упражнений · %2$d с анимацией", "%1$d exercises · %2$d animated", "%1$d esercizi · %2$d animati"),
 "filter_animated": ("С анимацией", "Animated", "Animati"),
 "filter_favorites": ("Избранное", "Favorites", "Preferiti"),
 "bells_0": ("Без гири", "No bell", "Senza kettlebell"),
 "bells_1": ("1 гиря", "1 bell", "1 kettlebell"),
 "bells_2": ("2 гири", "2 bells", "2 kettlebell"),
 "nothing_found": ("Ничего не найдено", "Nothing found", "Nessun risultato"),
 "animation_pending": ("Анимация в разработке", "Animation pending", "Animazione in arrivo"),
 "animation_pending_body": ("Для этого упражнения ещё нет проверенной анимации, поэтому оно не используется в автоматических тренировках. Описание техники доступно ниже.", "This exercise has no validated animation yet, so it is not used in automatic workouts. The technique description is available below.", "Questo esercizio non ha ancora un'animazione validata, quindi non è usato negli allenamenti automatici. La descrizione della tecnica è qui sotto."),
 "animation_ready": ("Готова", "Ready", "Pronta"),
 "animation": ("Анимация", "Animation", "Animazione"),
 "verification": ("Проверка техники", "Technique review", "Verifica tecnica"),
 "verification_unverified": ("Не проверено", "Not reviewed", "Non verificata"),
 "verification_automated": ("Автоматические проверки пройдены", "Automated checks passed", "Controlli automatici superati"),
 "verification_expert": ("Проверено специалистом", "Expert reviewed", "Verificata da esperto"),
 "verification_note": ("Автоматические проверки контролируют биомеханику модели (стопы, баланс, суставы, траекторию гири), но не заменяют оценку сертифицированного тренера.", "Automated checks validate the model's biomechanics (feet, balance, joints, bell path) but do not replace review by a certified coach.", "I controlli automatici verificano la biomeccanica del modello (piedi, equilibrio, articolazioni, traiettoria) ma non sostituiscono la revisione di un istruttore certificato."),
 "drag_to_rotate": ("Потяните, чтобы повернуть", "Drag to rotate", "Trascina per ruotare"),
 "muscles": ("Мышцы", "Muscles", "Muscoli"),
 "side_left": ("Левая", "Left", "Sinistra"),
 "side_right": ("Правая", "Right", "Destra"),
 "unilateral": ("Одна сторона", "Single side", "Un lato"),
 "ballistic": ("Баллистика", "Ballistic", "Balistico"),
 "recommended_reps": ("Повторения", "Reps", "Ripetizioni"),
 "recommended_duration": ("Время", "Duration", "Durata"),
 "technique": ("Техника", "Technique", "Tecnica"),
 "breathing": ("Дыхание", "Breathing", "Respirazione"),
 "common_mistakes": ("Частые ошибки", "Common mistakes", "Errori comuni"),
 "safety": ("Безопасность", "Safety", "Sicurezza"),
 "contraindications": ("Ограничения", "Limitations", "Limitazioni"),
 "contraindications_body": ("Не рекомендуется без консультации специалиста при проблемах: %1$s.", "Not recommended without professional advice if you have issues with: %1$s.", "Sconsigliato senza parere professionale in caso di problemi a: %1$s."),
 "prerequisites": ("Сначала освойте", "Master first", "Prima impara"),
 "alternatives": ("Альтернативы", "Alternatives", "Alternative"),
 "sources": ("Методические источники", "Methodology sources", "Fonti metodologiche"),
 # programs
 "builder_title": ("Конструктор", "Builder", "Costruttore"),
 "builder_body": ("Соберите свою тренировку", "Create your own workout", "Crea il tuo allenamento"),
 "builder_default_name": ("Моя тренировка", "My workout", "Il mio allenamento"),
 "builder_empty": ("Добавьте упражнения", "Add exercises", "Aggiungi esercizi"),
 "builder_only_ready": ("Доступны только упражнения с проверенной анимацией.", "Only exercises with validated animation are available.", "Disponibili solo esercizi con animazione validata."),
 "add_exercise": ("Добавить упражнение", "Add exercise", "Aggiungi esercizio"),
 "my_workouts": ("Мои тренировки", "My workouts", "I miei allenamenti"),
 "programs_library": ("Готовые программы", "Programs", "Programmi pronti"),
 "delete_workout_q": ("Удалить тренировку?", "Delete workout?", "Eliminare l'allenamento?"),
 "program_above_level": ("Программа выше вашего уровня. Начните с лёгкого веса или выберите программу проще.", "This program is above your level. Start light or choose an easier one.", "Programma sopra il tuo livello. Inizia leggero o scegline uno più facile."),
 "protocol": ("Формат", "Format", "Formato"),
 "rounds_label": ("Раунды", "Rounds", "Giri"),
 "rounds_emom": ("Минуты (раунды)", "Minutes (rounds)", "Minuti (giri)"),
 "work_seconds": ("Работа, с", "Work, s", "Lavoro, s"),
 "rest_seconds": ("Отдых, с", "Rest, s", "Recupero, s"),
 "set_rest_seconds": ("Отдых между подходами, с", "Rest between sets, s", "Recupero tra serie, s"),
 "round_rest_seconds": ("Отдых между раундами, с", "Rest between rounds, s", "Recupero tra giri, s"),
 "include_warm_up": ("Разминка и заминка", "Warm-up and cool-down", "Riscaldamento e defaticamento"),
 "exercises": ("Упражнения", "Exercises", "Esercizi"),
 "reps_label": ("Повторения", "Reps", "Ripetizioni"),
 "sets_label": ("Подходы", "Sets", "Serie"),
 "move_up": ("Выше", "Move up", "Su"),
 "move_down": ("Ниже", "Move down", "Giù"),
 # live workout
 "state_preparation": ("Приготовьтесь", "Get ready", "Preparati"),
 "state_warm_up": ("Разминка", "Warm-up", "Riscaldamento"),
 "state_countdown": ("Внимание", "Ready", "Pronti"),
 "state_active": ("Работа", "Work", "Lavoro"),
 "state_side_switch": ("Смена стороны", "Switch sides", "Cambio lato"),
 "state_rest": ("Отдых", "Rest", "Recupero"),
 "state_round_rest": ("Отдых между раундами", "Round rest", "Recupero tra giri"),
 "state_cool_down": ("Заминка", "Cool-down", "Defaticamento"),
 "state_completed": ("Готово", "Completed", "Completato"),
 "state_cancelled": ("Остановлено", "Stopped", "Interrotto"),
 "state_paused": ("Пауза", "Paused", "In pausa"),
 "state_emom_rest": ("Отдых до конца минуты", "Rest until the minute ends", "Recupero fino al minuto"),
 "next_up": ("Далее", "Next", "Prossimo"),
 "next_exercise": ("Далее: %1$s", "Next: %1$s", "Prossimo: %1$s"),
 "progress_line": ("Упражнение %1$d/%2$d · Раунд %3$d/%4$d", "Exercise %1$d/%2$d · Round %3$d/%4$d", "Esercizio %1$d/%2$d · Giro %3$d/%4$d"),
 "elapsed": ("прошло", "elapsed", "trascorso"),
 "set_done": ("Подход выполнен", "Set done", "Serie completata"),
 "amrap_next": ("Следующее упражнение", "Next exercise", "Esercizio successivo"),
 "amrap_rounds": ("Кругов: %1$d", "Rounds: %1$d", "Giri: %1$d"),
 "voice_fallback": ("Голос недоступен — звуковые сигналы", "Voice unavailable — using beeps", "Voce non disponibile — segnali acustici"),
 "restored_note": ("Тренировка восстановлена после перезапуска приложения и поставлена на паузу.", "Workout restored after the app restarted and paused.", "Allenamento ripristinato dopo il riavvio e messo in pausa."),
 "stop_q": ("Завершить тренировку?", "Stop the workout?", "Terminare l'allenamento?"),
 "stop_body": ("Выполненные подходы сохранятся в итогах.", "Completed sets will be kept in the summary.", "Le serie completate restano nel riepilogo."),
 "continue_workout": ("Продолжить", "Keep going", "Continua"),
 "confirm_reps": ("Подтвердите повторения", "Confirm reps", "Conferma ripetizioni"),
 "confirm_reps_body": ("Сколько повторений вы сделали? Приложение не считает повторения автоматически.", "How many reps did you do? The app does not count reps automatically.", "Quante ripetizioni hai fatto? L'app non conta le ripetizioni in automatico."),
 "skip_count": ("Не указывать", "Don't record", "Non registrare"),
 # summary
 "summary_completed": ("Тренировка завершена!", "Workout complete!", "Allenamento completato!"),
 "summary_stopped": ("Тренировка остановлена", "Workout stopped", "Allenamento interrotto"),
 "active_time": ("активное время", "active time", "tempo attivo"),
 "volume_kg": ("объём, кг", "volume, kg", "volume, kg"),
 "rpe_title": ("Насколько было тяжело? (RPE)", "How hard was it? (RPE)", "Quanto è stato duro? (RPE)"),
 "rpe_body": ("1 — очень легко, 10 — максимум. Помогает подобрать следующую нагрузку.", "1 — very easy, 10 — maximal. Helps adjust your next workout.", "1 — molto facile, 10 — massimale. Aiuta ad adattare il prossimo allenamento."),
 "summary_reps_body": ("Укажите фактические повторения — они учитываются в объёме и прогрессе.", "Enter the reps you actually did — they count towards volume and progress.", "Inserisci le ripetizioni effettive — contano per volume e progressi."),
 "round_n": ("Раунд %1$d", "Round %1$d", "Giro %1$d"),
 "skipped": ("пропущено", "skipped", "saltato"),
 # progress
 "progress_empty": ("Здесь появится статистика после первой тренировки.", "Your stats will appear after the first workout.", "Le statistiche appariranno dopo il primo allenamento."),
 "chart_minutes_7d": ("Минуты за 7 дней", "Minutes, last 7 days", "Minuti, ultimi 7 giorni"),
 "chart_volume_8w": ("Объём по неделям, кг", "Weekly volume, kg", "Volume settimanale, kg"),
 "this_week_short": ("нед.", "now", "ora"),
 "top_exercises": ("Чаще всего", "Most trained", "I più allenati"),
 "history": ("История", "History", "Cronologia"),
 "stopped_early": ("прервана", "stopped early", "interrotto"),
 "delete_session_q": ("Удалить запись?", "Delete this entry?", "Eliminare questa voce?"),
 # profile
 "age": ("Возраст", "Age", "Età"),
 "height_cm": ("Рост, см", "Height, cm", "Altezza, cm"),
 "weight_kg": ("Вес, кг", "Weight, kg", "Peso, kg"),
 "level": ("Уровень", "Level", "Livello"),
 "goal": ("Цель", "Goal", "Obiettivo"),
 "my_kettlebells": ("Мои гири", "My kettlebells", "Le mie kettlebell"),
 "pair_available": ("Есть пара одинаковых гирь", "I have a matching pair", "Ho una coppia uguale"),
 "restrictions": ("Ограничения", "Limitations", "Limitazioni"),
 "restrictions_body": ("Отметьте, если есть проблемы — генератор исключит неподходящие упражнения. Это не медицинская оценка.", "Mark any issues — the generator will exclude unsuitable exercises. This is not a medical assessment.", "Segna eventuali problemi — il generatore escluderà gli esercizi non adatti. Non è una valutazione medica."),
 "language": ("Язык", "Language", "Lingua"),
 "voice_and_sound": ("Голос и звук", "Voice & sound", "Voce e suono"),
 "voice_coach": ("Голосовой тренер", "Voice coach", "Coach vocale"),
 "voice_status_ready": ("Голос готов (синтез речи на устройстве)", "Voice ready (on-device speech)", "Voce pronta (sintesi sul dispositivo)"),
 "voice_status_missing": ("Нет голоса для выбранного языка — установите его в настройках синтеза речи Android. Пока используются сигналы.", "No voice for this language — install it in Android text-to-speech settings. Beeps are used meanwhile.", "Nessuna voce per questa lingua — installala nelle impostazioni di sintesi vocale di Android. Nel frattempo si usano segnali."),
 "voice_status_unavailable": ("Синтез речи недоступен на устройстве — используются сигналы.", "Text-to-speech is unavailable on this device — beeps are used.", "Sintesi vocale non disponibile — si usano segnali."),
 "voice_status_disabled": ("Голос выключен", "Voice is off", "Voce disattivata"),
 "voice_status_init": ("Подготовка голоса…", "Preparing voice…", "Preparazione voce…"),
 "beeps": ("Звуковые сигналы", "Beeps", "Segnali acustici"),
 "vibration": ("Вибрация", "Vibration", "Vibrazione"),
 "volume": ("Громкость подсказок", "Cue volume", "Volume indicazioni"),
 "speech_rate": ("Скорость речи", "Speech rate", "Velocità voce"),
 "test_voice": ("Проверить голос", "Test voice", "Prova voce"),
 "workout_settings": ("Тренировка", "Workout", "Allenamento"),
 "keep_screen_on": ("Не гасить экран во время тренировки", "Keep screen on during workouts", "Schermo sempre acceso durante l'allenamento"),
 "weekly_goal": ("Цель: %1$d тренировок в неделю", "Goal: %1$d workouts per week", "Obiettivo: %1$d allenamenti a settimana"),
 "privacy": ("Конфиденциальность", "Privacy", "Privacy"),
 "privacy_body": ("Все данные хранятся только на этом устройстве. Нет регистрации, рекламы, аналитики и передачи данных. Приложению не нужен интернет.", "All data stays on this device. No sign-up, ads, analytics or data sharing. The app needs no internet.", "Tutti i dati restano su questo dispositivo. Nessuna registrazione, pubblicità, analisi o condivisione. L'app non richiede internet."),
 "clear_history": ("Удалить историю тренировок", "Delete workout history", "Elimina cronologia"),
 "clear_history_q": ("Удалить всю историю тренировок?", "Delete the entire workout history?", "Eliminare tutta la cronologia?"),
 "about": ("О приложении", "About", "Informazioni"),
 "about_body": ("Каталог: %1$d упражнений, %2$d с анимацией процедурного 3D-тренера. Работает офлайн.", "Catalog: %1$d exercises, %2$d with procedural 3D trainer animation. Works offline.", "Catalogo: %1$d esercizi, %2$d con animazione del trainer 3D procedurale. Funziona offline."),
 # voice
 "voice_prepare": ("Приготовьтесь. Первое упражнение: %1$s", "Get ready. First exercise: %1$s", "Preparati. Primo esercizio: %1$s"),
 "voice_warm_up": ("Разминка. %1$s", "Warm-up. %1$s", "Riscaldamento. %1$s"),
 "voice_cool_down": ("Заминка. %1$s", "Cool-down. %1$s", "Defaticamento. %1$s"),
 "voice_switch_side": ("Смена стороны", "Switch sides", "Cambia lato"),
 "voice_rest": ("Отдых", "Rest", "Recupero"),
 "voice_rest_next": ("Отдых. Далее: %1$s", "Rest. Next: %1$s", "Recupero. Prossimo: %1$s"),
 "voice_round_rest": ("Раунд %1$d завершён. Отдых", "Round %1$d done. Rest", "Giro %1$d completato. Recupero"),
 "voice_right_side": ("Правая сторона", "Right side", "Lato destro"),
 "voice_left_side": ("Левая сторона", "Left side", "Lato sinistro"),
 "voice_emom": ("Начало минуты", "Minute starts", "Inizia il minuto"),
 "voice_amrap_go": ("Максимум кругов. Начали!", "As many rounds as possible. Go!", "Più giri possibili. Via!"),
 "voice_half_time": ("Половина", "Halfway", "Metà"),
 "voice_paused": ("Пауза", "Paused", "Pausa"),
 "voice_resumed": ("Продолжаем", "Resuming", "Riprendiamo"),
 "voice_completed": ("Тренировка завершена. Отличная работа!", "Workout complete. Great job!", "Allenamento completato. Ottimo lavoro!"),
 "voice_cancelled": ("Тренировка остановлена", "Workout stopped", "Allenamento interrotto"),
 "voice_test": ("Голосовой тренер готов к работе", "Voice coach is ready", "Il coach vocale è pronto"),
}

P = {
 "reps": (("%d повторение", "%d повторения", "%d повторений", "%d повторения"), ("%d rep", "%d reps"), ("%d ripetizione", "%d ripetizioni", "%d ripetizioni")),
 "rounds": (("%d раунд", "%d раунда", "%d раундов", "%d раунда"), ("%d round", "%d rounds"), ("%d giro", "%d giri", "%d giri")),
 "sets_done": (("%d подход", "%d подхода", "%d подходов", "%d подхода"), ("%d set", "%d sets"), ("%d serie", "%d serie", "%d serie")),
 "voice_reps": (("%d повторение", "%d повторения", "%d повторений", "%d повторения"), ("%d rep", "%d reps"), ("%d ripetizione", "%d ripetizioni", "%d ripetizioni")),
 "voice_seconds": (("%d секунда", "%d секунды", "%d секунд", "%d секунды"), ("%d second", "%d seconds"), ("%d secondo", "%d secondi", "%d secondi")),
 "voice_seconds_left": (("Осталась %d секунда", "Осталось %d секунды", "Осталось %d секунд", "Осталось %d секунды"), ("%d second left", "%d seconds left"), ("Manca %d secondo", "Mancano %d secondi", "Mancano %d secondi")),
}

def esc(s):
    s = escape(s).replace("'", "\\'").replace('"', '\\"')
    if s.startswith("@") or s.startswith("?"):
        s = "\\" + s
    return s

def write(folder, idx):
    out = ['<?xml version="1.0" encoding="utf-8"?>', '<!-- Generated by tools/i18n/strings.py. Do not edit by hand. -->', '<resources>']
    for k, v in S.items():
        attr = ' translatable="false"' if k == "app_name" and idx else ""
        if k == "app_name" and idx:
            continue
        out.append(f'    <string name="{k}"{attr}>{esc(v[idx])}</string>')
    for k, v in P.items():
        forms = v[idx]
        out.append(f'    <plurals name="{k}">')
        if idx == 0:
            for q, f in zip(("one", "few", "many", "other"), forms):
                out.append(f'        <item quantity="{q}">{esc(f)}</item>')
        elif idx == 1:
            for q, f in zip(("one", "other"), forms):
                out.append(f'        <item quantity="{q}">{esc(f)}</item>')
        else:
            for q, f in zip(("one", "many", "other"), forms):
                out.append(f'        <item quantity="{q}">{esc(f)}</item>')
        out.append('    </plurals>')
    out.append('</resources>')
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, "strings.xml"), "w", encoding="utf-8") as fh:
        fh.write("\n".join(out) + "\n")

if __name__ == "__main__":
    root = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res")
    write(os.path.join(root, "values"), 0)
    write(os.path.join(root, "values-en"), 1)
    write(os.path.join(root, "values-it"), 2)
    print(f"{len(S)} strings, {len(P)} plurals x 3 languages")
