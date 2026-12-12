# Family-level methodological templates (RU / EN / IT). Per-exercise data lives in exercises.py.
SRC = {
    "enter": {"title": "Pavel Tsatsouline — Enter the Kettlebell! (Dragon Door, 2006)", "note": "general methodological reference"},
    "sf": {"title": "StrongFirst — kettlebell technique standards (public educational articles)", "note": "general methodological reference"},
    "nsca": {"title": "NSCA — Essentials of Strength Training and Conditioning, 4th ed. (2016)", "note": "exercise technique & programming principles"},
    "acsm": {"title": "ACSM's Guidelines for Exercise Testing and Prescription, 11th ed.", "note": "safety, intensity and progression guidance"},
    "iukl": {"title": "IUKL / IKFF — kettlebell sport (girevoy sport) competition rules", "note": "sport lifts: jerk, long cycle, snatch"},
    "gtg": {"title": "Dan John — Intervention / Easy Strength (On Target Publications)", "note": "loaded carries, goblet squat, complexes"},
}

FAM = {
 "SWING": dict(
   br=("Резкий выдох «тсс» в момент разгибания бёдер, вдох носом на опускании гири.", "Sharp 'tss' exhale as the hips snap forward, inhale through the nose as the bell drops.", "Espira con decisione quando le anche si estendono, inspira dal naso mentre la kettlebell scende."),
   safe=(["Начинайте только после освоения становой тяги с гирей.", "Спина нейтральна на протяжении всего движения.", "Остановите упражнение при боли в пояснице."],
         ["Learn the kettlebell deadlift first.", "Keep the spine neutral throughout.", "Stop if you feel lower-back pain."],
         ["Impara prima lo stacco con kettlebell.", "Mantieni la colonna neutra.", "Interrompi in caso di dolore lombare."]),
   mis=(["Приседание вместо наклона в тазобедренных суставах", "Подъём гири руками и плечами", "Округление поясницы в нижней точке", "Переразгибание поясницы в верхней точке"],
        ["Squatting instead of hinging", "Lifting the bell with the arms", "Rounding the lower back at the bottom", "Leaning back at the top"]),
   contra=["LOWER_BACK"], src=["enter", "sf", "nsca"]),
 "CLEAN": dict(
   br=("Выдох при фиксации гири в стойке, вдох при опускании.", "Exhale as the bell lands in the rack, inhale as it drops.", "Espira quando la kettlebell arriva in rack, inspira in discesa."),
   safe=(["Гиря «обтекает» кисть, а не бьёт по предплечью.", "Локоть прижат к корпусу в стойке.", "Освойте мах одной рукой до взятия на грудь."],
         ["The bell rolls around the hand instead of banging the forearm.", "Keep the elbow tight to the ribs in the rack.", "Master the one-arm swing before the clean."],
         ["La kettlebell ruota intorno alla mano senza colpire l'avambraccio.", "Gomito vicino al busto in rack.", "Padroneggia lo swing a un braccio prima del clean."]),
   mis=(["Широкая дуга траектории — удар гирей по предплечью", "Подъём гири бицепсом", "Локоть отходит от корпуса в стойке"],
        ["Wide arc — the bell bangs the forearm", "Curling the bell up", "Elbow flares away from the body in the rack"]),
   contra=["LOWER_BACK", "WRISTS"], src=["enter", "sf"]),
 "SNATCH": dict(
   br=("Выдох в момент «пробивания» гири вверх, короткий вдох в фиксации.", "Exhale as you punch through at the top, short inhale at lockout.", "Espira nella spinta finale, breve inspirazione in lockout."),
   safe=(["Требует уверенного маха и толчка/жима одной рукой.", "Следите за состоянием ладоней — используйте мел.", "Не выполняйте при ограниченной подвижности плеча."],
         ["Requires a solid one-arm swing and overhead lockout.", "Protect the palms; use chalk.", "Avoid with limited shoulder mobility."],
         ["Richiede uno swing solido e un lockout sopra la testa.", "Proteggi i palmi; usa la magnesite.", "Evita con mobilità della spalla limitata."]),
   mis=(["Удар гирей по предплечью в верхней точке", "Согнутый локоть в фиксации", "Округление спины при опускании"],
        ["Bell crashes onto the forearm at the top", "Bent elbow at lockout", "Rounded back on the drop"]),
   contra=["LOWER_BACK", "SHOULDERS", "WRISTS"], src=["enter", "sf", "iukl"]),
 "PRESS": dict(
   br=("Короткий вдох перед жимом, выдох после прохождения «мёртвой точки».", "Brief breath before pressing, exhale after the sticking point.", "Breve inspirazione prima della spinta, espira dopo il punto critico."),
   safe=(["Ягодицы и пресс напряжены, без прогиба в пояснице.", "Запястье прямое, гиря лежит на предплечье.", "Не жмите через боль в плече."],
         ["Squeeze glutes and abs, no arching of the lower back.", "Keep the wrist straight, bell resting on the forearm.", "Never press through shoulder pain."],
         ["Glutei e addome contratti, senza inarcare la zona lombare.", "Polso dritto, kettlebell appoggiata all'avambraccio.", "Non spingere con dolore alla spalla."]),
   mis=(["Прогиб в пояснице при жиме", "Сломанное (согнутое) запястье", "Локоть уходит далеко в сторону", "Неполная фиксация вверху"],
        ["Arching the lower back", "Bent wrist", "Elbow flaring far out", "Incomplete lockout"]),
   contra=["SHOULDERS", "HIGH_BLOOD_PRESSURE"], src=["enter", "sf", "nsca"]),
 "SQUAT": dict(
   br=("Вдох перед опусканием, выдох при подъёме после середины амплитуды.", "Inhale before descending, exhale past the midpoint of the ascent.", "Inspira prima di scendere, espira dopo metà della risalita."),
   safe=(["Колени двигаются по линии носков.", "Пятки не отрываются от пола.", "Глубина — в пределах подвижности без округления поясницы."],
         ["Knees track over the toes.", "Heels stay down.", "Depth only as far as you can keep a neutral spine."],
         ["Ginocchia in linea con le punte.", "Talloni a terra.", "Profondità solo finché la schiena resta neutra."]),
   mis=(["Колени заваливаются внутрь", "Отрыв пяток", "Округление поясницы внизу", "Сильный наклон корпуса вперёд"],
        ["Knees caving in", "Heels lifting", "Lower back rounding at the bottom", "Excessive forward lean"]),
   contra=["KNEES"], src=["gtg", "nsca"]),
 "DEADLIFT": dict(
   br=("Вдох и напряжение корпуса перед подъёмом, выдох в верхней точке.", "Brace with a breath before lifting, exhale at the top.", "Inspira e stabilizza prima di sollevare, espira in alto."),
   safe=(["Гиря над серединой стопы.", "Спина нейтральная, движение начинается с таза назад.", "Поднимайтесь за счёт ног и ягодиц, а не поясницы."],
         ["Bell over mid-foot.", "Neutral spine; start by pushing the hips back.", "Drive with legs and glutes, not the lower back."],
         ["Kettlebell sopra il centro del piede.", "Schiena neutra; inizia spingendo le anche indietro.", "Spingi con gambe e glutei, non con la zona lombare."]),
   mis=(["Округление спины", "Гиря далеко впереди стоп", "Рывок вместо плавного подъёма", "Переразгибание в верхней точке"],
        ["Rounded back", "Bell too far in front of the feet", "Jerking the weight", "Leaning back at lockout"]),
   contra=["LOWER_BACK"], src=["sf", "nsca"]),
 "ROW": dict(
   br=("Выдох при подтягивании гири, вдох при опускании.", "Exhale as you row, inhale as you lower.", "Espira tirando, inspira scendendo."),
   safe=(["Спина нейтральная, корпус неподвижен.", "Тяните локтем к тазу, а не кистью.", "Не скручивайте корпус для подъёма веса."],
         ["Neutral, motionless torso.", "Pull the elbow towards the hip.", "Don't twist the torso to lift the weight."],
         ["Busto neutro e fermo.", "Porta il gomito verso l'anca.", "Non ruotare il busto per sollevare."]),
   mis=(["Округление спины", "Рывок корпусом", "Подъём плеча к уху"], ["Rounded back", "Jerking with the torso", "Shrugging the shoulder"]),
   contra=["LOWER_BACK"], src=["nsca"]),
 "LUNGE": dict(
   br=("Вдох при опускании, выдох при подъёме.", "Inhale on the way down, exhale on the way up.", "Inspira scendendo, espira salendo."),
   safe=(["Колено передней ноги над стопой.", "Корпус вертикален.", "Опускайте заднее колено мягко, без удара о пол."],
         ["Front knee stays over the foot.", "Upright torso.", "Lower the back knee softly, never bang it on the floor."],
         ["Ginocchio anteriore sopra il piede.", "Busto eretto.", "Abbassa il ginocchio posteriore senza urtare il pavimento."]),
   mis=(["Колено заваливается внутрь", "Слишком короткий шаг", "Потеря равновесия"], ["Knee caving in", "Step too short", "Losing balance"]),
   contra=["KNEES"], src=["nsca"]),
 "CORE": dict(
   br=("Ровное дыхание; выдох на усилии, не задерживайте дыхание надолго.", "Steady breathing; exhale on effort, avoid long breath-holds.", "Respirazione regolare; espira nello sforzo, evita apnee lunghe."),
   safe=(["Контролируйте гирю взглядом в положениях над головой.", "Двигайтесь медленно и подконтрольно.", "Начинайте с лёгкого веса."],
         ["Keep your eyes on the bell when it is overhead.", "Move slowly and under control.", "Start light."],
         ["Guarda la kettlebell quando è sopra la testa.", "Muoviti lentamente e con controllo.", "Inizia leggero."]),
   mis=(["Рывковые движения", "Потеря нейтрального положения спины", "Слишком большой вес"], ["Jerky movement", "Losing a neutral spine", "Too much weight"]),
   contra=["LOWER_BACK"], src=["sf", "nsca"]),
 "CARRY": dict(
   br=("Спокойное ритмичное дыхание, корпус постоянно напряжён.", "Calm rhythmic breathing while keeping the trunk braced.", "Respirazione calma e ritmica, tronco sempre contratto."),
   safe=(["Стойте высоко, плечи опущены.", "Не наклоняйтесь в сторону веса.", "Ставьте гири на пол через присед/тягу, а не бросайте."],
         ["Stand tall, shoulders down.", "Don't lean towards the load.", "Set the bells down with a deadlift, never drop them."],
         ["Postura alta, spalle basse.", "Non inclinarti verso il carico.", "Appoggia le kettlebell con uno stacco, non lasciarle cadere."]),
   mis=(["Наклон корпуса", "Поднятые плечи", "Шарканье ногами"], ["Leaning", "Shrugged shoulders", "Shuffling feet"]),
   contra=[], src=["gtg"]),
 "ARMS": dict(
   br=("Выдох на подъёме, вдох на опускании.", "Exhale on the way up, inhale on the way down.", "Espira salendo, inspira scendendo."),
   safe=(["Локти неподвижны.", "Без раскачки корпусом.", "Контролируйте опускание."], ["Keep the elbows still.", "No body swing.", "Control the lowering."], ["Gomiti fermi.", "Nessuno slancio del corpo.", "Controlla la discesa."]),
   mis=(["Раскачка корпусом", "Неполная амплитуда"], ["Swinging the body", "Partial range"]), contra=[], src=["nsca"]),
 "CHEST": dict(
   br=("Выдох при жиме/сведении, вдох при опускании.", "Exhale while pressing, inhale while lowering.", "Espira spingendo, inspira scendendo."),
   safe=(["Лопатки сведены и опущены.", "Не роняйте гирю на корпус."], ["Shoulder blades set back and down.", "Never drop the bell onto the body."], ["Scapole addotte e depresse.", "Non lasciar cadere la kettlebell sul corpo."]),
   mis=(["Отрыв таза", "Резкое опускание"], ["Lifting the hips", "Dropping the weight fast"]), contra=["SHOULDERS"], src=["nsca"]),
 "SHOULDERS": dict(
   br=("Выдох на подъёме, вдох на опускании.", "Exhale lifting, inhale lowering.", "Espira salendo, inspira scendendo."),
   safe=(["Лёгкий вес, строгая техника.", "Не поднимайте плечи к ушам."], ["Light weight, strict form.", "Don't shrug."], ["Carico leggero, tecnica rigorosa.", "Non alzare le spalle."]),
   mis=(["Раскачка", "Подъём выше безболезненной амплитуды"], ["Swinging", "Going beyond a pain-free range"]), contra=["SHOULDERS"], src=["nsca"]),
 "POSTERIOR_CHAIN": dict(
   br=("Выдох при разгибании бёдер, вдох при опускании.", "Exhale as the hips extend, inhale as they lower.", "Espira estendendo le anche, inspira scendendo."),
   safe=(["Работают ягодицы, а не поясница.", "Без переразгибания в пояснице."], ["Glutes do the work, not the lower back.", "No lower-back hyperextension."], ["Lavorano i glutei, non la zona lombare.", "Nessuna iperestensione lombare."]),
   mis=(["Прогиб в пояснице", "Слишком быстрый темп"], ["Arching the lower back", "Rushing"]), contra=["LOWER_BACK"], src=["nsca"]),
 "GRIP": dict(
   br=("Ровное дыхание без задержек.", "Even breathing, no breath-holds.", "Respirazione regolare, senza apnee."),
   safe=(["Держите гирю над стопами, чтобы безопасно уронить её при утомлении.", "Прекратите при онемении пальцев."], ["Keep the bell over your feet area clear so it can be dropped safely.", "Stop if fingers go numb."], ["Tieni libera l'area dei piedi per poter lasciare la kettlebell in sicurezza.", "Fermati se le dita si intorpidiscono."]),
   mis=(["Сгибание запястья", "Задержка дыхания"], ["Bent wrist", "Holding the breath"]), contra=["WRISTS"], src=["gtg"]),
 "MOBILITY": dict(
   br=("Медленное глубокое дыхание, расслабление на выдохе.", "Slow deep breathing, relax on each exhale.", "Respirazione lenta e profonda, rilassati espirando."),
   safe=(["Без боли — только комфортное растяжение.", "Медленный темп."], ["No pain — only a comfortable stretch.", "Slow tempo."], ["Nessun dolore — solo un allungamento confortevole.", "Ritmo lento."]),
   mis=(["Пружинящие движения", "Задержка дыхания"], ["Bouncing", "Holding the breath"]), contra=[], src=["acsm"]),
 "WARM_UP": dict(
   br=("Свободное ритмичное дыхание.", "Relaxed rhythmic breathing.", "Respirazione libera e ritmica."),
   safe=(["Плавно увеличивайте амплитуду.", "Разминка не должна утомлять."], ["Increase the range gradually.", "The warm-up should not exhaust you."], ["Aumenta gradualmente l'ampiezza.", "Il riscaldamento non deve affaticare."]),
   mis=(["Слишком резкий темп"], ["Going too fast"]), contra=[], src=["acsm"]),
 "COOL_DOWN": dict(
   br=("Медленный вдох носом, длинный выдох ртом.", "Slow inhale through the nose, long exhale through the mouth.", "Inspira lentamente dal naso, espira a lungo dalla bocca."),
   safe=(["Растягивайтесь без боли.", "При головокружении медленно выпрямитесь."], ["Stretch without pain.", "If dizzy, come up slowly."], ["Allunga senza dolore.", "Se hai le vertigini, risali lentamente."]),
   mis=(["Пружинящие движения"], ["Bouncing"]), contra=[], src=["acsm"]),
 "SPORT": dict(
   br=("Несколько дыхательных циклов на каждый подъём; дыхание не задерживается.", "Several breaths per rep; never hold the breath.", "Più respiri per ripetizione; mai trattenere il fiato."),
   safe=(["Только для подготовленных атлетов.", "Изучайте технику под руководством тренера по гиревому спорту."], ["For trained athletes only.", "Learn with a qualified kettlebell sport coach."], ["Solo per atleti allenati.", "Impara con un allenatore qualificato di girevoy sport."]),
   mis=(["Силовой жим вместо работы ног", "Неполная фиксация"], ["Pressing instead of using the legs", "Incomplete fixation"]),
   contra=["LOWER_BACK", "SHOULDERS", "HIGH_BLOOD_PRESSURE"], src=["iukl"]),
 "COMPLEX": dict(
   br=("Выдох на каждом усилии, вдох в переходах.", "Exhale on each effort, inhale during transitions.", "Espira in ogni sforzo, inspira nelle transizioni."),
   safe=(["Каждое звено комплекса должно быть освоено отдельно.", "Вес выбирается по самому слабому упражнению."], ["Master every element separately first.", "Choose the weight for the weakest element."], ["Padroneggia prima ogni elemento.", "Scegli il carico in base all'esercizio più debole."]),
   mis=(["Потеря техники от утомления"], ["Technique breaking down with fatigue"]), contra=["LOWER_BACK"], src=["gtg"]),
 "CONDITIONING": dict(
   br=("Ритмичный выдох на каждом усилии.", "Rhythmic exhale on every effort.", "Espira ritmicamente in ogni sforzo."),
   safe=(["Сохраняйте технику при утомлении — иначе остановитесь.", "Пульс и самочувствие под контролем."], ["Keep technique under fatigue or stop.", "Monitor how you feel."], ["Mantieni la tecnica sotto fatica o fermati.", "Controlla come ti senti."]),
   mis=(["Работа руками вместо бёдер", "Округление спины"], ["Arms doing the work instead of hips", "Rounded back"]), contra=["LOWER_BACK"], src=["sf", "nsca"]),
}
