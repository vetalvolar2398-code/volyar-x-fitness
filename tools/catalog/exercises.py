# Per-exercise data. E(...) fields:
# id, ru, en, it, family, bells, difficulty B/I/A, primary, secondary, pattern, motion|None,
# description (ru, en), steps_ru, steps_en, and keyword options.
M = dict(Q="QUADRICEPS", H="HAMSTRINGS", G="GLUTES", AD="ADDUCTORS", C="CALVES", HF="HIP_FLEXORS", LB="LOWER_BACK",
         UB="UPPER_BACK", LT="LATS", TR="TRAPS", CH="CHEST", FD="FRONT_DELTS", SD="SIDE_DELTS", RD="REAR_DELTS",
         BI="BICEPS", TRI="TRICEPS", FA="FOREARMS", AB="ABS", OB="OBLIQUES")
X = []

def E(id, ru, en, it, fam, n, diff, prim, sec, pat, motion, d, sru, sen, **kw):
    X.append(dict(id=id, ru=ru, en=en, it=it, fam=fam, n=n, diff=diff, prim=prim.split(), sec=sec.split(), pat=pat,
                  motion=motion, d=d, sru=sru, sen=sen, **kw))

# ---------------- SWING ----------------
E("kb_two_hand_swing", "Мах гирей двумя руками", "Two-Hand Swing", "Swing a due mani", "SWING", 1, "B", "G H", "LB AB FA FD", "HINGE", "kb_swing_2h",
  ("Базовое баллистическое движение: гиря разгоняется мощным разгибанием тазобедренных суставов.", "The foundational ballistic hinge: the bell is driven by a powerful hip snap."),
  ["Встаньте чуть шире плеч, гиря в 30 см перед стопами.", "Наклонитесь в тазобедренных суставах, возьмите гирю двумя руками и «закиньте» её назад между бёдер.", "Резко разогните бёдра и колени — гиря по инерции поднимается до уровня груди, руки расслаблены.", "В верхней точке тело прямое: ягодицы и пресс напряжены. Встречайте гирю наклоном, а не приседом."],
  ["Stand slightly wider than shoulders, bell a foot in front of you.", "Hinge, grip the handle with both hands and hike it back between the thighs.", "Snap the hips and knees straight — the bell floats to chest height, arms relaxed.", "At the top form a straight plank: glutes and abs tight. Meet the bell with a hinge, not a squat."],
  ball=True, reps=(10, 20), dur=(20, 40), alt=["kb_one_hand_swing", "kb_deadlift"], pre=["kb_deadlift"])
E("kb_one_hand_swing", "Мах гирей одной рукой", "One-Hand Swing", "Swing a un braccio", "SWING", 1, "I", "G H", "LB OB FA LT", "HINGE", "kb_swing_1h",
  ("Мах одной рукой добавляет антиротационную нагрузку на корпус и хват.", "The one-arm swing adds anti-rotation demand on the trunk and grip."),
  ["Исходное положение как в махе двумя руками, хват одной рукой.", "Закиньте гирю назад, не позволяя плечу и корпусу разворачиваться.", "Мощно разогните бёдра, гиря поднимается до уровня груди.", "Свободная рука движется естественно, плечи остаются ровными."],
  ["Set up as for the two-hand swing, gripping with one hand.", "Hike the bell back without letting the shoulder or torso rotate.", "Snap the hips; the bell floats to chest height.", "The free arm moves naturally while the shoulders stay square."],
  ball=True, uni=True, reps=(8, 15), dur=(20, 40), alt=["kb_two_hand_swing"], pre=["kb_two_hand_swing"])
E("kb_alternating_swing", "Мах со сменой рук", "Alternating Swing", "Swing alternato", "SWING", 1, "I", "G H", "FA OB LB", "HINGE", None,
  ("Мах одной рукой с передачей гири в другую руку в верхней точке.", "One-arm swing with a hand switch at the top of each rep."),
  ["Выполните мах одной рукой.", "В верхней точке, в момент «невесомости», передайте ручку другой руке.", "Закиньте гирю назад и продолжайте, чередуя руки."],
  ["Perform a one-arm swing.", "At the weightless top, pass the handle to the other hand.", "Hike back and keep alternating."],
  ball=True, reps=(10, 20), alt=["kb_one_hand_swing"], pre=["kb_one_hand_swing"])
E("kb_dead_stop_swing", "Мах с остановкой", "Dead-Stop Swing", "Swing con arresto", "SWING", 1, "B", "G H", "LB LT FA", "HINGE", None,
  ("Каждый повтор начинается с гири, стоящей на полу, — отличный способ отработать «закидывание».", "Each rep starts from the floor, drilling a clean hike pass."),
  ["Гиря на полу перед стопами, наклон в тазобедренных суставах.", "Напрягите широчайшие и закиньте гирю назад.", "Выполните один мах и верните гирю на пол в исходное положение."],
  ["Bell on the floor in front of you, hinge to grip it.", "Engage the lats and hike it back.", "Do one swing and park the bell back on the floor."],
  ball=True, reps=(5, 10), alt=["kb_two_hand_swing"], pre=["kb_deadlift"])
E("kb_double_swing", "Мах двумя гирями", "Double Kettlebell Swing", "Swing con due kettlebell", "SWING", 2, "A", "G H", "LB UB FA", "HINGE", None,
  ("Мах двумя гирями требует широкой стойки и сильного корпуса.", "Swinging two bells requires a wider stance and a strong trunk."),
  ["Встаньте шире обычного, гири между стоп.", "Закиньте обе гири назад, руки близко друг к другу.", "Мощное разгибание бёдер, гири до уровня груди."],
  ["Take a wider stance, bells between the feet.", "Hike both bells back, hands close together.", "Snap the hips, bells float to chest height."],
  ball=True, reps=(5, 10), alt=["kb_two_hand_swing"], pre=["kb_one_hand_swing"])

# ---------------- CLEAN ----------------
E("kb_single_clean", "Взятие гири на грудь", "Single Kettlebell Clean", "Clean con una kettlebell", "CLEAN", 1, "I", "G H", "FA UB FD AB", "HINGE", "kb_clean",
  ("Перевод гири из маха в положение «стойка» (rack) у груди.", "Bringing the bell from the swing into the front-rack position."),
  ["Начните как мах одной рукой.", "При разгибании бёдер ведите гирю близко к корпусу, локоть у рёбер.", "Пропустите кисть в ручку — гиря мягко ложится на предплечье.", "Опустите гирю обратно между ног с наклоном в тазобедренных суставах."],
  ["Start like a one-arm swing.", "As the hips extend, keep the bell close, elbow by the ribs.", "Spear the hand through the handle so the bell lands softly on the forearm.", "Drop the bell back between the legs with a hinge."],
  ball=True, uni=True, reps=(5, 10), alt=["kb_dead_clean"], pre=["kb_one_hand_swing"])
E("kb_double_clean", "Взятие двух гирь на грудь", "Double Clean", "Clean con due kettlebell", "CLEAN", 2, "A", "G H", "FA UB AB", "HINGE", None,
  ("Одновременное взятие двух гирь в стойку.", "Cleaning two bells simultaneously to the rack."),
  ["Две гири между стоп, широкая стойка.", "Закиньте гири назад, затем мощно разогните бёдра.", "Локти у корпуса, гири ложатся на предплечья одновременно."],
  ["Two bells between the feet, wider stance.", "Hike back, then snap the hips.", "Elbows tight; both bells land on the forearms together."],
  ball=True, reps=(3, 8), alt=["kb_single_clean"], pre=["kb_single_clean"])
E("kb_dead_clean", "Взятие на грудь с пола", "Dead Clean", "Clean da terra", "CLEAN", 1, "I", "G H", "FA UB", "HINGE", None,
  ("Взятие на грудь от пола без предварительного маха.", "A clean from a dead stop on the floor."),
  ["Гиря на полу между стопами.", "Взрывное разгибание бёдер, гиря идёт вертикально вверх близко к телу.", "Гиря ложится в стойку, опустите её на пол наклоном."],
  ["Bell on the floor between the feet.", "Explode up; the bell travels vertically close to the body.", "Receive in the rack, then return it to the floor with a hinge."],
  ball=True, uni=True, reps=(3, 8), alt=["kb_single_clean"], pre=["kb_deadlift"])
E("kb_hang_clean", "Взятие на грудь из виса", "Hang Clean", "Hang clean", "CLEAN", 1, "I", "G H", "FA UB", "HINGE", None,
  ("Взятие на грудь из положения гири у колен, без полного маха.", "A clean started with the bell hanging at knee height."),
  ["Гиря в руке у колена, лёгкий наклон.", "Короткое мощное разгибание бёдер.", "Гиря ложится в стойку, локоть у корпуса."],
  ["Bell hangs at knee height, slight hinge.", "Short powerful hip extension.", "Receive in the rack, elbow tight."],
  ball=True, uni=True, reps=(5, 8), alt=["kb_single_clean"], pre=["kb_one_hand_swing"])
E("kb_clean_and_press", "Взятие на грудь и жим", "Clean and Press", "Clean e press", "CLEAN", 1, "I", "G FD TRI", "H UB AB FA", "COMPLEX", "kb_clean_and_press",
  ("Классическое сочетание взятия на грудь и строгого жима.", "The classic combination of a clean and a strict press."),
  ["Возьмите гирю на грудь.", "Из стойки выжмите гирю вверх до прямой руки.", "Опустите в стойку, затем маховым движением между ног и повторите."],
  ["Clean the bell to the rack.", "Press it overhead to a straight arm.", "Lower to the rack, drop it into the backswing and repeat."],
  ball=True, uni=True, reps=(3, 8), alt=["kb_strict_press", "kb_single_clean"], pre=["kb_single_clean", "kb_strict_press"])
E("kb_clean_and_squat", "Взятие на грудь и присед", "Clean and Front Squat", "Clean e squat frontale", "CLEAN", 1, "I", "Q G", "H AB UB", "COMPLEX", None,
  ("Взятие гири на грудь с последующим приседом в стойке.", "A clean followed by a front-rack squat."),
  ["Возьмите гирю на грудь.", "Выполните присед, удерживая гирю в стойке.", "Встаньте и опустите гирю в мах."],
  ["Clean the bell.", "Squat while holding the rack.", "Stand up and drop into the next clean."],
  ball=True, uni=True, reps=(3, 8), alt=["kb_front_rack_squat"], pre=["kb_single_clean", "kb_goblet_squat"])

# ---------------- SNATCH ----------------
E("kb_single_snatch", "Рывок гири", "Kettlebell Snatch", "Strappo con kettlebell", "SNATCH", 1, "A", "G H RD", "UB TR FA FD AB", "HINGE", "kb_snatch",
  ("Подъём гири от маха до фиксации над головой одним слитным движением.", "Taking the bell from the backswing to overhead lockout in one movement."),
  ["Начните как мах одной рукой.", "После разгибания бёдер продолжайте вести гирю вверх близко к телу.", "«Пробейте» рукой ручку — гиря мягко ложится на предплечье над головой.", "Опустите гирю дугой перед собой в мах."],
  ["Start like a one-arm swing.", "After the hip snap keep guiding the bell up close to the body.", "Punch the hand through so the bell lands softly overhead.", "Drop it in an arc in front of you into the backswing."],
  ball=True, uni=True, reps=(5, 10), dur=(20, 40), alt=["kb_half_snatch", "kb_high_pull"], pre=["kb_one_hand_swing", "kb_strict_press"])
E("kb_half_snatch", "Полурывок", "Half Snatch", "Mezzo strappo", "SNATCH", 1, "I", "G H RD", "UB FA", "HINGE", None,
  ("Рывок, при котором гиря опускается сначала в стойку, а затем в мах — меньше нагрузки на хват.", "Snatch with the drop going via the rack, sparing the grip."),
  ["Выполните рывок до фиксации.", "Опустите гирю в стойку у груди.", "Из стойки опустите в мах и повторите."],
  ["Snatch to lockout.", "Lower the bell to the rack.", "From the rack drop into the swing and repeat."],
  ball=True, uni=True, reps=(5, 10), alt=["kb_single_snatch"], pre=["kb_single_clean"])
E("kb_double_snatch", "Рывок двух гирь", "Double Snatch", "Strappo con due kettlebell", "SNATCH", 2, "A", "G H RD", "UB TR AB", "HINGE", None,
  ("Одновременный рывок двух гирь — для продвинутых.", "Snatching two bells at once — advanced."),
  ["Широкая стойка, две гири.", "Мощное разгибание бёдер, гири идут вверх близко к телу.", "Одновременная фиксация над головой."],
  ["Wide stance with two bells.", "Powerful hip snap, bells travel close to the body.", "Lock out both overhead together."],
  ball=True, reps=(3, 6), alt=["kb_single_snatch"], pre=["kb_single_snatch", "kb_double_swing"])
E("kb_dead_snatch", "Рывок с пола", "Dead Snatch", "Strappo da terra", "SNATCH", 1, "A", "G H", "UB TR FA", "HINGE", None,
  ("Рывок от пола без маха.", "A snatch from a dead stop."),
  ["Гиря на полу между стопами.", "Взрывное разгибание, гиря идёт вертикально.", "Фиксация над головой, возврат на пол."],
  ["Bell on the floor between the feet.", "Explode up; the bell travels vertically.", "Lock out overhead, return to the floor."],
  ball=True, uni=True, reps=(3, 6), alt=["kb_single_snatch"], pre=["kb_single_snatch"])

# ---------------- PRESS ----------------
E("kb_strict_press", "Жим гири стоя", "Strict Press", "Press rigoroso", "PRESS", 1, "B", "FD TRI", "SD UB AB", "PUSH_VERTICAL", "kb_strict_press",
  ("Строгий жим одной гири из стойки без участия ног.", "A strict one-arm press from the rack without leg drive."),
  ["Гиря в стойке, предплечье вертикально, запястье прямое.", "Напрягите ягодицы и пресс.", "Выжмите гирю вверх, рука выпрямляется у уха.", "Подконтрольно опустите в стойку."],
  ["Bell in the rack, forearm vertical, wrist straight.", "Squeeze glutes and abs.", "Press up until the arm is straight next to the ear.", "Lower under control to the rack."],
  uni=True, reps=(5, 10), alt=["kb_half_kneeling_press", "kb_push_press"])
E("kb_military_press", "Армейский жим", "Military Press", "Military press", "PRESS", 1, "I", "FD TRI", "SD AB G", "PUSH_VERTICAL", None,
  ("Строгий жим с пятками вместе — повышенное требование к стабилизации.", "Strict press with heels together — higher stability demand."),
  ["Пятки вместе, гиря в стойке.", "Тело напряжено как монолит.", "Выжмите гирю, сохраняя корпус неподвижным."],
  ["Heels together, bell in the rack.", "Tense the whole body.", "Press without moving the torso."],
  uni=True, reps=(3, 8), alt=["kb_strict_press"], pre=["kb_strict_press"])
E("kb_push_press", "Швунг жимовой", "Push Press", "Push press", "PRESS", 1, "I", "FD TRI", "Q G AB", "PUSH_VERTICAL", "kb_push_press",
  ("Жим с подседом: ноги помогают пройти нижнюю часть траектории.", "A press with a short dip so the legs help start the bell."),
  ["Гиря в стойке.", "Короткий подсед коленями, корпус вертикален.", "Мощно разогните ноги и дожмите гирю рукой.", "Опустите в стойку, мягко амортизируя коленями."],
  ["Bell in the rack.", "Short knee dip, torso upright.", "Drive the legs and finish with the arm.", "Lower to the rack absorbing with the knees."],
  uni=True, reps=(5, 8), alt=["kb_strict_press"], pre=["kb_strict_press"])
E("kb_double_press", "Жим двух гирь", "Double Press", "Press con due kettlebell", "PRESS", 2, "I", "FD TRI", "SD UB AB", "PUSH_VERTICAL", "kb_double_press",
  ("Одновременный жим двух гирь из стойки.", "Pressing two bells simultaneously from the rack."),
  ["Две гири в стойке.", "Напрягите корпус, не прогибайтесь.", "Выжмите обе гири одновременно.", "Опустите подконтрольно."],
  ["Two bells in the rack.", "Brace; don't arch.", "Press both together.", "Lower with control."],
  reps=(3, 8), alt=["kb_strict_press"], pre=["kb_strict_press"])
E("kb_bottoms_up_press", "Жим гири дном вверх", "Bottoms-Up Press", "Press bottoms-up", "PRESS", 1, "A", "FD TRI FA", "SD RD AB", "PUSH_VERTICAL", None,
  ("Жим гири, удерживаемой дном вверх, — тренирует хват и стабильность плеча.", "Pressing a bell held upside down; builds grip and shoulder stability."),
  ["Возьмите гирю на грудь дном вверх, крепко сжимая ручку.", "Удерживая баланс, выжмите гирю.", "Опустите медленно."],
  ["Clean the bell bottoms-up, crushing the handle.", "Balance it and press.", "Lower slowly."],
  uni=True, reps=(3, 6), alt=["kb_strict_press"], pre=["kb_strict_press"])
E("kb_seated_press", "Жим сидя", "Seated Press", "Press da seduto", "PRESS", 1, "I", "FD TRI", "AB UB", "PUSH_VERTICAL", None,
  ("Жим сидя на полу исключает помощь ног и требует подвижности.", "Pressing while seated on the floor removes leg drive and demands mobility."),
  ["Сядьте на пол, ноги врозь, спина прямая.", "Гиря в стойке.", "Выжмите вверх без отклонения корпуса назад."],
  ["Sit on the floor, legs apart, tall spine.", "Bell in the rack.", "Press without leaning back."],
  uni=True, reps=(5, 8), alt=["kb_half_kneeling_press"], pre=["kb_strict_press"])
E("kb_half_kneeling_press", "Жим с колена", "Half-Kneeling Press", "Press in mezza ginocchiata", "PRESS", 1, "B", "FD TRI", "AB G OB", "PUSH_VERTICAL", "kb_half_kneeling_press",
  ("Жим из полуколенного положения — меньше компенсаций поясницей.", "Pressing from half-kneeling limits lower-back compensation."),
  ["Встаньте на колено со стороны рабочей руки, другая нога впереди.", "Ягодица опорной ноги напряжена.", "Выжмите гирю вверх, корпус вертикален."],
  ["Kneel on the working-side knee, other foot forward.", "Squeeze the glute of the down leg.", "Press up with a vertical torso."],
  uni=True, reps=(5, 10), alt=["kb_strict_press"], contra_extra=["KNEES"])
E("kb_tall_kneeling_press", "Жим стоя на коленях", "Tall-Kneeling Press", "Press in ginocchio", "PRESS", 1, "B", "FD TRI", "G AB", "PUSH_VERTICAL", None,
  ("Жим стоя на обоих коленях — учит напрягать ягодицы и корпус.", "Pressing on both knees; teaches glute and trunk tension."),
  ["Встаньте на колени, бёдра выпрямлены.", "Гиря в стойке, ягодицы напряжены.", "Выжмите гирю вверх."],
  ["Kneel tall with hips extended.", "Bell in the rack, glutes tight.", "Press overhead."],
  uni=True, reps=(5, 10), alt=["kb_half_kneeling_press"])
E("kb_floor_press", "Жим гири лёжа на полу", "Single-Arm Floor Press", "Floor press a un braccio", "PRESS", 1, "B", "CH TRI", "FD AB", "PUSH_HORIZONTAL", "kb_floor_press",
  ("Жим лёжа на полу: локоть касается пола, что ограничивает амплитуду и бережёт плечо.", "Floor press: the elbow touches the floor, limiting range and sparing the shoulder."),
  ["Лягте на спину, колени согнуты, гиря у груди.", "Локоть на полу под углом около 45° к корпусу, предплечье вертикально.", "Выжмите гирю вверх до прямой руки.", "Опустите до касания локтем пола."],
  ["Lie on your back, knees bent, bell at the chest.", "Elbow on the floor about 45° from the torso, forearm vertical.", "Press up to a straight arm.", "Lower until the elbow touches the floor."],
  uni=True, reps=(8, 12), alt=["kb_double_floor_press"])
E("kb_double_floor_press", "Жим двух гирь лёжа на полу", "Double Floor Press", "Floor press con due kettlebell", "PRESS", 2, "I", "CH TRI", "FD", "PUSH_HORIZONTAL", None,
  ("Жим двух гирь лёжа на полу.", "Floor press with two bells."),
  ["Лягте на спину, две гири у груди.", "Выжмите обе гири вертикально.", "Опустите до касания локтями пола."],
  ["Lie down with two bells at the chest.", "Press both vertically.", "Lower until the elbows touch."],
  reps=(6, 10), alt=["kb_floor_press"], pre=["kb_floor_press"])
E("kb_see_saw_press", "Попеременный жим двух гирь", "See-Saw Press", "Press alternato", "PRESS", 2, "I", "FD TRI", "OB AB", "PUSH_VERTICAL", None,
  ("Две гири: одна выжимается, пока другая опускается.", "Two bells: one goes up as the other comes down."),
  ["Одна гиря вверху, другая в стойке.", "Одновременно опускайте верхнюю и выжимайте нижнюю.", "Корпус неподвижен."],
  ["One bell overhead, the other racked.", "Lower one while pressing the other.", "Keep the torso still."],
  reps=(6, 10), alt=["kb_double_press"], pre=["kb_strict_press"])
E("kb_double_push_press", "Жимовой швунг двух гирь", "Double Push Press", "Push press con due kettlebell", "PRESS", 2, "A", "FD TRI Q", "G AB", "PUSH_VERTICAL", None,
  ("Жимовой швунг с двумя гирями.", "Push press with two bells."),
  ["Две гири в стойке.", "Подсед и мощный толчок ногами.", "Дожмите обе гири руками."],
  ["Two bells racked.", "Dip and drive with the legs.", "Finish with the arms."],
  reps=(3, 8), alt=["kb_push_press"], pre=["kb_push_press", "kb_double_press"])

# ---------------- SQUAT ----------------
E("kb_goblet_squat", "Гоблет-присед", "Goblet Squat", "Goblet squat", "SQUAT", 1, "B", "Q G", "AD AB UB", "SQUAT", "kb_goblet_squat",
  ("Присед с гирей у груди — лучший способ освоить технику приседания.", "Squat holding the bell at the chest — the best way to learn the squat."),
  ["Держите гирю за «рога» у груди, локти вниз.", "Стопы на ширине плеч, носки слегка развёрнуты.", "Опускайтесь между бёдер, колени по линии носков, спина прямая.", "Встаньте, отталкиваясь всей стопой."],
  ["Hold the bell by the horns at the chest, elbows down.", "Feet shoulder-width, toes slightly out.", "Sit down between the thighs, knees over toes, back neutral.", "Stand up driving through the whole foot."],
  reps=(8, 15), dur=(30, 45), alt=["bw_squat", "kb_sumo_squat"])
E("kb_front_rack_squat", "Присед с гирей в стойке", "Front Rack Squat", "Squat in front rack", "SQUAT", 1, "I", "Q G", "AB OB UB", "SQUAT", None,
  ("Присед с одной гирей в стойке — асимметричная нагрузка на корпус.", "Squat with one racked bell — an asymmetric trunk challenge."),
  ["Гиря в стойке, свободная рука в сторону.", "Присед, корпус вертикален, без наклона в сторону.", "Встаньте."],
  ["Bell in the rack, free arm out.", "Squat with an upright torso, no side lean.", "Stand up."],
  uni=True, reps=(6, 10), alt=["kb_goblet_squat"], pre=["kb_goblet_squat", "kb_single_clean"])
E("kb_double_front_squat", "Присед с двумя гирями в стойке", "Double Front Squat", "Squat frontale con due kettlebell", "SQUAT", 2, "I", "Q G", "AB UB", "SQUAT", "kb_double_front_squat",
  ("Мощное упражнение для ног и корпуса с двумя гирями в стойке.", "A heavy leg and trunk builder with two racked bells."),
  ["Две гири в стойке, локти у корпуса.", "Опускайтесь, сохраняя вертикальный корпус.", "Встаньте, удерживая гири."],
  ["Two bells racked, elbows tucked.", "Descend keeping the torso upright.", "Stand up holding the rack."],
  reps=(5, 10), alt=["kb_goblet_squat"], pre=["kb_goblet_squat", "kb_double_clean"])
E("kb_sumo_squat", "Присед сумо с гирей", "Sumo Squat", "Squat sumo", "SQUAT", 1, "B", "Q G AD", "H AB", "SQUAT", "kb_sumo_squat",
  ("Присед в широкой стойке с гирей в опущенных руках — акцент на приводящие мышцы.", "Wide-stance squat with the bell hanging — emphasises the adductors."),
  ["Широкая стойка, носки развёрнуты наружу.", "Гиря в опущенных руках между ног.", "Опускайтесь, разводя колени по линии носков.", "Поднимитесь, сохраняя спину прямой."],
  ["Wide stance, toes turned out.", "Hold the bell with straight arms between the legs.", "Sit down pushing the knees out over the toes.", "Stand up with a neutral back."],
  reps=(10, 15), alt=["kb_goblet_squat"])
E("kb_split_squat", "Сплит-присед с гирей", "Goblet Split Squat", "Split squat con kettlebell", "LUNGE", 1, "B", "Q G", "AD AB", "LUNGE", "kb_goblet_split_squat",
  ("Статический выпад: обе стопы неподвижны, работает передняя нога.", "A static lunge with both feet fixed; the front leg does the work."),
  ["Разножка: одна нога впереди, другая сзади на носке.", "Гиря у груди.", "Опускайтесь вертикально, пока заднее колено почти не коснётся пола.", "Поднимитесь за счёт передней ноги."],
  ["Split stance: one foot forward, the back foot on its toes.", "Bell at the chest.", "Lower straight down until the back knee nearly touches the floor.", "Drive up through the front leg."],
  uni=True, reps=(8, 12), alt=["kb_reverse_lunge"], contra_extra=["KNEES"])
E("kb_bulgarian_split_squat", "Болгарский сплит-присед", "Bulgarian Split Squat", "Split squat bulgaro", "LUNGE", 1, "I", "Q G", "AD AB", "LUNGE", None,
  ("Сплит-присед с задней ногой на опоре.", "Split squat with the rear foot elevated."),
  ["Задняя стопа на скамье, гиря у груди.", "Опускайтесь на передней ноге.", "Поднимитесь, колено по линии носка."],
  ["Rear foot on a bench, bell at the chest.", "Lower on the front leg.", "Stand up, knee tracking the toes."],
  uni=True, reps=(6, 10), alt=["kb_split_squat"], pre=["kb_split_squat"])
E("kb_squat_to_press", "Присед с жимом (трастер)", "Squat to Press (Thruster)", "Squat con press (thruster)", "SQUAT", 1, "I", "Q G FD", "TRI AB", "COMPLEX", "kb_squat_to_press",
  ("Присед с гирей в стойке, переходящий в жим над головой.", "A front-rack squat flowing into an overhead press."),
  ["Гиря в стойке.", "Выполните присед.", "Вставая, используйте импульс ног и выжмите гирю вверх.", "Опустите в стойку и повторите."],
  ["Bell in the rack.", "Squat down.", "Stand and use the leg drive to press overhead.", "Return to the rack and repeat."],
  uni=True, reps=(6, 10), alt=["kb_goblet_squat", "kb_push_press"], pre=["kb_goblet_squat", "kb_strict_press"])
E("kb_overhead_squat", "Присед с гирей над головой", "Overhead Squat", "Overhead squat", "SQUAT", 1, "A", "Q G SD", "AB OB UB", "SQUAT", None,
  ("Присед с гирей на прямой руке над головой — высокое требование к подвижности.", "Squat with the bell locked out overhead — high mobility demand."),
  ["Зафиксируйте гирю над головой.", "Приседайте, рука вертикальна, взгляд вперёд.", "Встаньте."],
  ["Lock the bell out overhead.", "Squat keeping the arm vertical.", "Stand up."],
  uni=True, reps=(3, 6), alt=["kb_goblet_squat"], pre=["kb_goblet_squat", "kb_strict_press"])
E("kb_cossack_squat", "Казачий присед", "Cossack Squat", "Squat cosacco", "SQUAT", 1, "I", "Q G AD", "H", "SQUAT", None,
  ("Глубокий боковой присед на одну ногу, другая прямая.", "A deep lateral squat onto one leg with the other leg straight."),
  ["Очень широкая стойка, гиря у груди.", "Опуститесь на одну ногу, другая прямая, носок вверх.", "Перейдите на другую сторону."],
  ["Very wide stance, bell at the chest.", "Sit onto one leg, the other straight with toes up.", "Shift to the other side."],
  uni=True, reps=(5, 8), alt=["kb_lateral_lunge"], pre=["kb_goblet_squat"])

# ---------------- DEADLIFT ----------------
E("kb_deadlift", "Становая тяга с гирей", "Kettlebell Deadlift", "Stacco con kettlebell", "DEADLIFT", 1, "B", "G H", "LB Q FA", "HINGE", "kb_deadlift",
  ("Основа всех упражнений с гирей: шарнирное движение в тазобедренных суставах.", "The foundation of kettlebell training: a hip hinge."),
  ["Гиря между стопами на уровне середины стопы.", "Отведите таз назад, колени слегка согнуты, спина нейтральна.", "Возьмите гирю, напрягите широчайшие.", "Встаньте, выталкивая таз вперёд; опустите тем же путём."],
  ["Bell between the feet over mid-foot.", "Push the hips back, soft knees, neutral spine.", "Grip the handle and engage the lats.", "Stand up driving the hips forward; lower the same way."],
  reps=(8, 15), alt=["kb_sumo_deadlift", "kb_romanian_deadlift"])
E("kb_sumo_deadlift", "Становая тяга сумо", "Sumo Deadlift", "Stacco sumo", "DEADLIFT", 1, "B", "G Q AD", "H LB", "HINGE", "kb_sumo_deadlift",
  ("Тяга в широкой стойке с более вертикальным корпусом.", "Deadlift from a wide stance with a more upright torso."),
  ["Широкая стойка, носки наружу, гиря между стоп.", "Опуститесь, разводя колени, спина прямая.", "Возьмите гирю и встаньте."],
  ["Wide stance, toes out, bell between the feet.", "Sit down pushing the knees out, back neutral.", "Grip and stand up."],
  reps=(8, 15), alt=["kb_deadlift"])
E("kb_romanian_deadlift", "Румынская тяга", "Romanian Deadlift", "Stacco rumeno", "DEADLIFT", 1, "B", "H G", "LB FA", "HINGE", "kb_romanian_deadlift",
  ("Тяга с почти прямыми ногами из положения стоя — акцент на заднюю поверхность бедра.", "A hinge from standing with soft knees — targets the hamstrings."),
  ["Стоя, гиря в опущенных руках.", "Отводите таз назад, гиря скользит вдоль бёдер.", "Опуститесь до ощущения растяжения бицепса бедра.", "Вернитесь в исходное положение за счёт ягодиц."],
  ["Stand holding the bell with straight arms.", "Push the hips back, the bell slides along the thighs.", "Lower until you feel the hamstrings stretch.", "Return by squeezing the glutes."],
  reps=(8, 12), alt=["kb_deadlift"])
E("kb_single_leg_deadlift", "Тяга на одной ноге", "Single-Leg Deadlift", "Stacco a una gamba", "DEADLIFT", 1, "I", "H G", "AB OB AD", "HINGE", "kb_single_leg_deadlift",
  ("Тяга на одной ноге: баланс, сила ягодиц и задней поверхности бедра.", "A one-leg hinge for balance, glute and hamstring strength."),
  ["Гиря в руке противоположной опорной ноге.", "Наклоняйтесь, отводя свободную ногу назад в линию с корпусом.", "Таз ровный, без разворота.", "Вернитесь в вертикальное положение."],
  ["Hold the bell in the hand opposite the standing leg.", "Hinge, extending the free leg behind in line with the torso.", "Keep the hips square.", "Return upright."],
  uni=True, reps=(6, 10), alt=["kb_romanian_deadlift"], pre=["kb_romanian_deadlift"])
E("kb_suitcase_deadlift", "Тяга «чемодан»", "Suitcase Deadlift", "Stacco suitcase", "DEADLIFT", 1, "B", "G Q", "OB AB FA", "HINGE", "kb_suitcase_deadlift",
  ("Тяга одной гири, стоящей сбоку от стопы — антилатеральная нагрузка на корпус.", "Deadlift of one bell beside the foot — anti-lateral-flexion trunk work."),
  ["Гиря сбоку от стопы.", "Присядьте с наклоном, возьмите гирю, плечи ровно.", "Встаньте, не наклоняясь в сторону гири."],
  ["Bell beside one foot.", "Hinge and squat to grip it, shoulders level.", "Stand up without leaning towards the bell."],
  uni=True, reps=(6, 10), alt=["kb_deadlift"])
E("kb_double_deadlift", "Становая тяга с двумя гирями", "Double Kettlebell Deadlift", "Stacco con due kettlebell", "DEADLIFT", 2, "I", "G H", "LB Q FA", "HINGE", None,
  ("Тяга двух гирь, стоящих по бокам от стоп.", "Deadlifting two bells placed beside the feet."),
  ["Гири по бокам от стоп.", "Наклон, хват, напряжение корпуса.", "Встаньте, плечи над гирями."],
  ["Bells beside the feet.", "Hinge, grip, brace.", "Stand up."],
  reps=(6, 10), alt=["kb_deadlift"], pre=["kb_deadlift"])
E("kb_staggered_deadlift", "Тяга в разножке", "Staggered-Stance Deadlift", "Stacco con piedi sfalsati", "DEADLIFT", 1, "I", "H G", "LB", "HINGE", None,
  ("Тяга с одной ногой чуть позади — переходное упражнение к тяге на одной ноге.", "A deadlift with one foot slightly back — a step towards the single-leg version."),
  ["Одна стопа позади на носке.", "Вес на передней ноге, наклон.", "Встаньте."],
  ["One foot back on its toes.", "Weight on the front leg, hinge.", "Stand up."],
  uni=True, reps=(6, 10), alt=["kb_single_leg_deadlift"], pre=["kb_deadlift"])

# ---------------- ROW ----------------
E("kb_single_arm_row", "Тяга гири в наклоне одной рукой", "Single-Arm Bent-Over Row", "Rematore a un braccio", "ROW", 1, "B", "LT UB", "RD BI FA", "PULL_HORIZONTAL", "kb_bent_over_row",
  ("Тяга одной гири в наклоне — спина и широчайшие.", "A one-arm row in a hinge — lats and upper back."),
  ["Наклон 45–60°, спина прямая, свободная рука на колене.", "Гиря висит под плечом.", "Тяните локоть к тазу.", "Опустите гирю подконтрольно."],
  ["Hinge 45–60°, flat back, free hand on the knee.", "Bell hangs below the shoulder.", "Pull the elbow to the hip.", "Lower under control."],
  uni=True, reps=(8, 12), alt=["kb_supported_row"], pre=["kb_deadlift"])
E("kb_bent_over_row", "Тяга двух гирь в наклоне", "Bent-Over Row", "Rematore piegato", "ROW", 2, "I", "LT UB", "RD BI LB", "PULL_HORIZONTAL", None,
  ("Тяга двух гирь одновременно в наклоне.", "Rowing two bells at once in a hinge."),
  ["Наклон, гири под плечами.", "Тяните локти назад к тазу.", "Опустите подконтрольно."],
  ["Hinge with the bells under the shoulders.", "Row the elbows back to the hips.", "Lower slowly."],
  reps=(8, 12), alt=["kb_single_arm_row"], pre=["kb_single_arm_row"])
E("kb_double_row", "Попеременная тяга двух гирь", "Alternating Double Row", "Rematore alternato", "ROW", 2, "I", "LT UB", "OB AB", "PULL_HORIZONTAL", None,
  ("Попеременная тяга двух гирь в наклоне с антиротацией корпуса.", "Alternating rows with two bells, resisting trunk rotation."),
  ["Наклон, две гири.", "Тяните одну гирю, удерживая вторую внизу.", "Чередуйте стороны."],
  ["Hinge with two bells.", "Row one while the other hangs.", "Alternate."],
  reps=(6, 10), alt=["kb_bent_over_row"])
E("kb_renegade_row", "Тяга в планке (ренегат)", "Renegade Row", "Renegade row", "ROW", 2, "A", "LT AB", "OB CH TRI", "ANTI_ROTATION", None,
  ("Тяга гири в упоре лёжа — сила корпуса против вращения.", "Rowing from a plank — strong anti-rotation."),
  ["Упор лёжа на рукоятках двух гирь, ноги широко.", "Подтяните одну гирю, не разворачивая таз.", "Поставьте и повторите другой рукой."],
  ["Plank on two bells, feet wide.", "Row one bell without rotating the hips.", "Set it down and switch."],
  reps=(5, 8), alt=["kb_single_arm_row"], contra_extra=["WRISTS"])
E("kb_gorilla_row", "Тяга «горилла»", "Gorilla Row", "Gorilla row", "ROW", 2, "I", "LT UB", "H OB", "PULL_HORIZONTAL", None,
  ("Попеременная тяга от пола из глубокого наклона в широкой стойке.", "Alternating rows from the floor in a deep wide-stance hinge."),
  ["Широкая стойка, гири между стоп на полу.", "Наклон, руки на рукоятках.", "Тяните гирю, отталкиваясь от другой."],
  ["Wide stance, bells on the floor between the feet.", "Hinge and grip both.", "Row one bell while pushing into the other."],
  reps=(6, 10), alt=["kb_double_row"])
E("kb_supported_row", "Тяга с опорой", "Supported Row", "Rematore con appoggio", "ROW", 1, "B", "LT UB", "BI RD", "PULL_HORIZONTAL", None,
  ("Тяга одной рукой с опорой свободной руки на скамью — меньше нагрузки на поясницу.", "One-arm row with the free hand on a bench — less lower-back stress."),
  ["Свободная рука и колено на скамье.", "Спина параллельна полу.", "Тяните локоть к тазу."],
  ["Free hand and knee on a bench.", "Back parallel to the floor.", "Row the elbow to the hip."],
  uni=True, reps=(8, 12), alt=["kb_single_arm_row"])

# ---------------- LUNGE ----------------
for (id_, ru, en, it, motion, d, sru, sen, extra) in [
  ("kb_forward_lunge", "Выпад вперёд", "Forward Lunge", "Affondo in avanti", None, ("Шаг вперёд с опусканием заднего колена.", "Stepping forward and lowering the back knee."),
   ["Гиря у груди.", "Шаг вперёд, опуститесь до угла около 90° в коленях.", "Оттолкнитесь передней ногой назад."], ["Bell at the chest.", "Step forward, lower to about 90° at the knees.", "Push back with the front leg."], {}),
  ("kb_reverse_lunge", "Обратный выпад", "Reverse Lunge", "Affondo inverso", None, ("Шаг назад — бережнее для колен, чем выпад вперёд.", "Stepping back — kinder to the knees than a forward lunge."),
   ["Гиря у груди.", "Шаг назад, опустите заднее колено к полу.", "Вернитесь, отталкиваясь передней ногой."], ["Bell at the chest.", "Step back and lower the back knee.", "Return driving through the front leg."], {}),
  ("kb_walking_lunge", "Выпады в движении", "Walking Lunge", "Affondi camminati", None, ("Последовательные выпады с продвижением вперёд.", "Continuous lunges travelling forward."),
   ["Гиря у груди или две гири в руках.", "Шаг вперёд в выпад.", "Подтяните заднюю ногу в следующий выпад."], ["Bell at the chest or bells in hands.", "Step into a lunge.", "Bring the back leg through into the next lunge."], {}),
  ("kb_goblet_lunge", "Гоблет-выпад", "Goblet Lunge", "Affondo goblet", None, ("Выпад с гирей у груди.", "Lunge holding the bell goblet-style."),
   ["Гиря за рога у груди.", "Выпад, корпус вертикален.", "Вернитесь в стойку."], ["Hold the bell by the horns.", "Lunge with an upright torso.", "Return to standing."], {}),
  ("kb_front_rack_lunge", "Выпад с гирей в стойке", "Front Rack Lunge", "Affondo in front rack", None, ("Выпад с гирей в стойке — асимметрия нагрузки.", "Lunge with a racked bell — offset load."),
   ["Гиря в стойке.", "Выпад без наклона корпуса.", "Вернитесь."], ["Bell in the rack.", "Lunge without leaning.", "Return."], {"pre": ["kb_single_clean"]}),
  ("kb_overhead_lunge", "Выпад с гирей над головой", "Overhead Lunge", "Affondo overhead", None, ("Выпад с гирей на прямой руке над головой.", "Lunge with the bell locked out overhead."),
   ["Гиря над головой.", "Выпад, рука вертикальна.", "Вернитесь."], ["Bell locked out overhead.", "Lunge keeping the arm vertical.", "Return."], {"diff": "A", "pre": ["kb_strict_press"]}),
  ("kb_curtsy_lunge", "Перекрёстный выпад", "Curtsy Lunge", "Affondo incrociato", None, ("Шаг назад по диагонали за опорную ногу.", "Stepping back diagonally behind the standing leg."),
   ["Гиря у груди.", "Шаг назад-накрест.", "Вернитесь."], ["Bell at the chest.", "Step back and across.", "Return."], {}),
  ("kb_step_up", "Зашагивание с гирей", "Kettlebell Step-Up", "Step-up con kettlebell", None, ("Зашагивание на устойчивую опору.", "Stepping up onto a stable box."),
   ["Встаньте перед устойчивой опорой.", "Поставьте ногу полностью и поднимитесь.", "Опуститесь подконтрольно."], ["Face a stable box.", "Place the whole foot and step up.", "Step down with control."], {}),
]:
    E(id_, ru, en, it, "LUNGE", 1, extra.get("diff", "I" if "overhead" in id_ or "rack" in id_ else "B"), "Q G", "AD AB", "LUNGE", motion, d, sru, sen,
      uni=True, reps=(6, 12), alt=["kb_split_squat"], pre=extra.get("pre", []), contra_extra=["KNEES"])
E("kb_lateral_lunge", "Боковой выпад с гирей", "Goblet Lateral Lunge", "Affondo laterale", "LUNGE", 1, "I", "Q G AD", "H AB", "LUNGE", "kb_goblet_lateral_lunge",
  ("Перенос веса в сторону с приседом на одну ногу — подвижность и сила приводящих.", "Shifting sideways into a one-leg squat — adductor mobility and strength."),
  ["Широкая стойка, гиря у груди.", "Перенесите вес на одну ногу, отводя таз назад; другая нога прямая.", "Вернитесь в центр и повторите в другую сторону."],
  ["Wide stance, bell at the chest.", "Shift onto one leg pushing the hips back; the other leg stays straight.", "Return to centre and repeat to the other side."],
  uni=True, reps=(6, 10), alt=["kb_cossack_squat"], contra_extra=["KNEES"])

# ---------------- CORE ----------------
E("kb_turkish_get_up", "Турецкий подъём", "Turkish Get-Up", "Turkish get-up", "CORE", 1, "A", "AB OB FD", "G Q SD TRI", "GET_UP", None,
  ("Многоэтапный подъём из положения лёжа в стойку с гирей над головой.", "A multi-stage rise from lying to standing with the bell overhead."),
  ["Лёжа, гиря на прямой руке над грудью.", "Перекат на локоть, затем на ладонь.", "Мост тазом, заведение ноги, колено.", "Встаньте, взгляд на гирю; опуститесь в обратном порядке."],
  ["Lie with the bell locked out over the chest.", "Roll to the elbow, then to the hand.", "Bridge, sweep the leg through, kneel.", "Stand up eyes on the bell; reverse to lie down."],
  uni=True, reps=(1, 5), alt=["kb_half_get_up"], pre=["kb_strict_press", "kb_half_get_up"], contra_extra=["SHOULDERS"])
E("kb_half_get_up", "Половина турецкого подъёма", "Half Turkish Get-Up", "Mezzo Turkish get-up", "CORE", 1, "I", "AB OB FD", "G SD", "GET_UP", None,
  ("Первая половина турецкого подъёма — до опоры на ладонь и моста.", "The first half of the get-up — to the hand and the bridge."),
  ["Лёжа, гиря над грудью.", "Перекат на локоть и ладонь.", "Мост тазом, вернитесь обратно."],
  ["Lie with the bell over the chest.", "Roll to elbow and hand.", "Bridge, then reverse."],
  uni=True, reps=(3, 5), alt=["kb_turkish_get_up"], contra_extra=["SHOULDERS"])
E("kb_windmill", "Мельница", "Kettlebell Windmill", "Mulino", "CORE", 1, "A", "OB G", "H SD AB", "HINGE", None,
  ("Боковой наклон с гирей над головой — подвижность бёдер и стабильность плеча.", "A side hinge with the bell overhead — hip mobility and shoulder stability."),
  ["Гиря над головой, стопы развёрнуты от неё.", "Отведите таз в сторону рабочей руки и наклонитесь.", "Свободная рука скользит по ноге к полу, взгляд на гирю.", "Вернитесь вверх."],
  ["Bell overhead, feet turned away from it.", "Push the hip towards the bell side and hinge.", "Slide the free hand down the leg, eyes on the bell.", "Return up."],
  uni=True, reps=(3, 6), alt=["kb_side_bend"], pre=["kb_strict_press"], contra_extra=["SHOULDERS"])
E("kb_halo", "Гало", "Halo", "Halo", "CORE", 1, "B", "SD FD", "AB UB TRI", "MOBILITY", None,
  ("Круговое движение гири вокруг головы — подвижность плеч.", "Circling the bell around the head — shoulder mobility."),
  ["Гиря за рога дном вверх у груди.", "Проведите вокруг головы близко к ней.", "Смените направление."],
  ["Hold the bell bottom-up by the horns.", "Circle it close around the head.", "Change direction."],
  reps=(5, 10), alt=["bw_arm_sweeps"], contra_extra=["SHOULDERS"])
E("kb_around_the_world", "Передача вокруг корпуса", "Around the World", "Giro intorno al corpo", "CORE", 1, "B", "AB OB FA", "SD", "ROTATION", None,
  ("Передача гири из руки в руку вокруг пояса.", "Passing the bell hand to hand around the waist."),
  ["Стойка прямо, гиря в руке.", "Передавайте гирю за спиной и перед собой.", "Корпус неподвижен."],
  ["Stand tall, bell in one hand.", "Pass it behind and in front of you.", "Keep the trunk still."],
  reps=(5, 10), alt=["kb_halo"])
E("kb_figure_eight", "Восьмёрка", "Figure Eight", "Otto", "CORE", 1, "I", "AB OB FA", "G H", "ROTATION", None,
  ("Передача гири восьмёркой между ног в наклоне.", "Passing the bell in a figure-eight between the legs while hinged."),
  ["Наклон, гиря в руке.", "Передавайте гирю между ног вокруг бёдер восьмёркой.", "Спина нейтральна."],
  ["Hinge with the bell in hand.", "Pass it between the legs in a figure eight.", "Keep a neutral spine."],
  reps=(6, 12), alt=["kb_around_the_world"], pre=["kb_deadlift"])
E("kb_russian_twist", "Русский твист с гирей", "Russian Twist", "Russian twist", "CORE", 1, "I", "OB AB", "HF", "ROTATION", "kb_russian_twist",
  ("Скручивания сидя с гирей — косые мышцы живота.", "Seated rotations holding a bell — obliques."),
  ["Сядьте, колени согнуты, корпус отклонён назад, спина прямая.", "Держите гирю у корпуса.", "Поворачивайте корпус поочерёдно в стороны.", "Движение из грудного отдела, без рывков."],
  ["Sit with knees bent, lean back with a straight spine.", "Hold the bell close.", "Rotate the torso side to side.", "Turn from the upper back, without jerking."],
  reps=(10, 20), dur=(20, 40), alt=["kb_side_bend"], contra_extra=["LOWER_BACK"])
E("kb_plank_drag", "Протяжка гири в планке", "Plank Drag", "Plank drag", "CORE", 1, "I", "AB OB", "FD CH", "ANTI_ROTATION", None,
  ("Планка с протягиванием гири под корпусом.", "Plank while dragging a bell under the body."),
  ["Упор лёжа, гиря сбоку.", "Одной рукой протяните гирю под корпусом на другую сторону.", "Таз неподвижен."],
  ["High plank with the bell beside you.", "Drag it under the body to the other side.", "Keep the hips still."],
  reps=(6, 12), alt=["kb_renegade_row"], contra_extra=["WRISTS"])
E("kb_sit_up", "Подъём корпуса с гирей", "Kettlebell Sit-Up", "Sit-up con kettlebell", "CORE", 1, "I", "AB HF", "OB", "CORE_FLEXION", "kb_sit_up",
  ("Подъём корпуса из положения лёжа с гирей у груди.", "Sitting up from lying while holding a bell at the chest."),
  ["Лёжа на спине, колени согнуты, гиря у груди.", "Поднимите корпус до вертикали, стопы на полу.", "Опуститесь медленно."],
  ["Lie down, knees bent, bell at the chest.", "Sit up to vertical, feet on the floor.", "Lower slowly."],
  reps=(8, 15), alt=["kb_russian_twist"], contra_extra=["LOWER_BACK", "NECK"])
E("kb_side_bend", "Наклоны в сторону с гирей", "Side Bend", "Piegamenti laterali", "CORE", 1, "B", "OB", "AB LB", "LATERAL_FLEXION", "kb_side_bend",
  ("Наклоны в сторону с гирей в опущенной руке.", "Lateral bends with a bell in one hand."),
  ["Стоя, гиря в одной руке.", "Медленно наклонитесь в сторону гири.", "Вернитесь, напрягая противоположную сторону корпуса."],
  ["Stand holding a bell in one hand.", "Slowly bend towards the bell.", "Return using the opposite side of the trunk."],
  uni=True, reps=(10, 15), alt=["kb_suitcase_carry"])
E("kb_dead_bug", "«Мёртвый жук» с гирей", "Kettlebell Dead Bug", "Dead bug con kettlebell", "CORE", 1, "B", "AB", "HF OB", "ANTI_ROTATION", None,
  ("Стабилизация корпуса лёжа с гирей на прямых руках.", "Supine trunk stability holding the bell on straight arms."),
  ["Лёжа, гиря на прямых руках над грудью, ноги подняты.", "Опускайте ноги поочерёдно, поясница прижата.", "Вернитесь."],
  ["Lie with the bell held above the chest, legs up.", "Lower one leg at a time, lower back down.", "Return."],
  reps=(6, 12), alt=["kb_sit_up"])
E("kb_pullover", "Пуловер с гирей", "Kettlebell Pullover", "Pullover con kettlebell", "CHEST", 1, "B", "LT CH", "TRI AB", "PULL_VERTICAL", None,
  ("Пуловер лёжа на полу — широчайшие и грудные.", "A floor pullover — lats and chest."),
  ["Лёжа, гиря за рога над грудью.", "Опускайте гирю за голову на прямых руках.", "Верните над грудь."],
  ["Lie down holding the bell by the horns above the chest.", "Lower it behind the head with long arms.", "Return over the chest."],
  reps=(8, 12), alt=["kb_floor_press"], contra_extra=["SHOULDERS"])

# ---------------- CARRY ----------------
E("kb_farmer_carry", "Прогулка фермера", "Farmer Carry", "Farmer carry", "CARRY", 2, "B", "FA TR AB", "G Q OB", "CARRY", "kb_farmer_march",
  ("Перенос двух гирь в опущенных руках. Тренер демонстрирует движение маршем на месте.", "Carrying two bells at the sides. The trainer demonstrates it as marching on the spot."),
  ["Возьмите гири тягой.", "Встаньте прямо, плечи опущены.", "Идите короткими шагами (или маршируйте на месте), корпус неподвижен."],
  ["Deadlift the bells up.", "Stand tall, shoulders down.", "Walk with short steps (or march on the spot), trunk still."],
  reps=None, dur=(30, 60), alt=["kb_suitcase_carry"])
E("kb_suitcase_carry", "Переноска «чемодан»", "Suitcase Carry", "Suitcase carry", "CARRY", 1, "B", "OB FA", "AB TR G", "CARRY", "kb_suitcase_march",
  ("Перенос одной гири сбоку — сильная антилатеральная нагрузка. Демонстрация маршем на месте.", "Carrying one bell at the side — strong anti-lateral work. Demonstrated as marching on the spot."),
  ["Одна гиря в руке.", "Плечи ровные, без наклона.", "Шагайте спокойно."], ["One bell in one hand.", "Shoulders level, no lean.", "Walk calmly."],
  uni=True, reps=None, dur=(30, 60), alt=["kb_farmer_carry"])
E("kb_rack_carry", "Переноска в стойке", "Rack Carry", "Rack carry", "CARRY", 1, "B", "AB OB", "FD UB", "CARRY", "kb_rack_march",
  ("Перенос гири в положении стойки. Демонстрация маршем на месте.", "Carrying a bell in the rack. Demonstrated as marching on the spot."),
  ["Гиря в стойке, локоть у корпуса.", "Корпус вертикален.", "Шагайте спокойно."], ["Bell in the rack, elbow tight.", "Upright torso.", "Walk calmly."],
  uni=True, reps=None, dur=(30, 60), alt=["kb_suitcase_carry"], pre=["kb_single_clean"])
E("kb_overhead_carry", "Переноска над головой", "Overhead Carry", "Overhead carry", "CARRY", 1, "I", "SD AB", "TR TRI OB", "CARRY", "kb_overhead_march",
  ("Перенос гири на прямой руке над головой. Демонстрация маршем на месте.", "Carrying a bell locked out overhead. Demonstrated as marching on the spot."),
  ["Зафиксируйте гирю над головой.", "Рука вертикальна, плечо «упаковано».", "Шагайте спокойно."], ["Lock the bell out overhead.", "Arm vertical, shoulder packed.", "Walk calmly."],
  uni=True, reps=None, dur=(20, 45), alt=["kb_rack_carry"], pre=["kb_strict_press"], contra_extra=["SHOULDERS"])
E("kb_bottoms_up_carry", "Переноска дном вверх", "Bottoms-Up Carry", "Carry bottoms-up", "CARRY", 1, "A", "FA SD", "AB", "CARRY", None,
  ("Перенос гири дном вверх у плеча — хват и стабильность плеча.", "Carrying a bell bottoms-up at the shoulder — grip and shoulder stability."),
  ["Гиря дном вверх у плеча.", "Крепкий хват.", "Медленные шаги."], ["Bell bottom-up at the shoulder.", "Crush grip.", "Slow steps."],
  uni=True, reps=None, dur=(20, 40), alt=["kb_rack_carry"])
E("kb_marching_carry", "Марш с гирями", "Marching Carry", "Marcia con kettlebell", "CARRY", 2, "B", "AB HF FA", "G TR", "CARRY", "kb_farmer_march",
  ("Марш на месте с высоким подъёмом колена и двумя гирями в руках.", "Marching on the spot with high knees and two bells at the sides."),
  ["Две гири в опущенных руках.", "Поочерёдно поднимайте колени до уровня таза.", "Корпус не наклоняется."], ["Two bells at the sides.", "Lift the knees alternately to hip height.", "Don't lean."],
  reps=None, dur=(30, 60), alt=["kb_farmer_carry"])
E("kb_double_rack_carry", "Переноска двух гирь в стойке", "Double Rack Carry", "Rack carry doppio", "CARRY", 2, "I", "AB UB", "FD", "CARRY", None,
  ("Перенос двух гирь в стойке.", "Carrying two racked bells."), ["Две гири в стойке.", "Дышите спокойно.", "Шагайте."], ["Two bells racked.", "Breathe calmly.", "Walk."],
  reps=None, dur=(30, 60), alt=["kb_rack_carry"], pre=["kb_double_clean"])
E("kb_mixed_carry", "Смешанная переноска", "Mixed Carry", "Carry misto", "CARRY", 2, "I", "AB OB", "SD FA", "CARRY", None,
  ("Одна гиря над головой, другая в опущенной руке.", "One bell overhead, the other at the side."),
  ["Гиря над головой и гиря в опущенной руке.", "Корпус вертикален.", "Шагайте, затем смените руки."], ["One bell overhead, one at the side.", "Upright trunk.", "Walk, then switch."],
  uni=True, reps=None, dur=(20, 45), alt=["kb_overhead_carry"], pre=["kb_overhead_carry"])

# ---------------- ARMS / CHEST / SHOULDERS / POSTERIOR / GRIP ----------------
E("kb_horn_curl", "Сгибание рук с гирей за рога", "Horn Curl", "Curl con presa alle corna", "ARMS", 1, "B", "BI", "FA", "PULL_VERTICAL", "kb_horn_curl",
  ("Сгибание рук, удерживая гирю за рога.", "Biceps curl holding the bell by the horns."),
  ["Стоя, гиря за рога у бёдер.", "Согните руки, локти неподвижны.", "Медленно опустите."], ["Stand holding the bell by the horns.", "Curl it up, elbows still.", "Lower slowly."],
  reps=(10, 15), alt=["kb_single_curl"])
E("kb_single_curl", "Сгибание руки с гирей", "Single-Arm Curl", "Curl a un braccio", "ARMS", 1, "B", "BI", "FA", "PULL_VERTICAL", None,
  ("Сгибание одной руки с гирей за ручку.", "One-arm curl holding the handle."), ["Гиря в опущенной руке.", "Согните руку.", "Опустите."], ["Bell in one hand.", "Curl.", "Lower."],
  uni=True, reps=(10, 15), alt=["kb_horn_curl"])
E("kb_overhead_triceps_extension", "Разгибание рук из-за головы", "Overhead Triceps Extension", "Estensioni tricipiti sopra la testa", "ARMS", 1, "B", "TRI", "AB", "PUSH_VERTICAL", None,
  ("Разгибание рук с гирей за головой.", "Extending the arms with the bell behind the head."), ["Гиря за рога над головой.", "Опустите за голову, локти вверх.", "Разогните руки."],
  ["Hold the bell by the horns overhead.", "Lower behind the head, elbows up.", "Extend."], reps=(10, 15), alt=["kb_skull_crusher"], contra_extra=["SHOULDERS"])
E("kb_skull_crusher", "Французский жим лёжа", "Lying Triceps Extension", "French press", "ARMS", 1, "B", "TRI", "", "PUSH_HORIZONTAL", None,
  ("Разгибание рук лёжа на полу.", "Lying triceps extension on the floor."), ["Лёжа, гиря над грудью.", "Согните локти, опуская гирю ко лбу.", "Разогните руки."],
  ["Lie down, bell over the chest.", "Bend the elbows lowering the bell towards the forehead.", "Extend."], reps=(10, 15), alt=["kb_overhead_triceps_extension"])
E("kb_kickback", "Разгибание руки в наклоне", "Triceps Kickback", "Kickback", "ARMS", 1, "B", "TRI", "RD", "PUSH_HORIZONTAL", None,
  ("Разгибание руки назад в наклоне.", "Extending the arm back in a hinge."), ["Наклон, локоть у корпуса.", "Разогните руку назад.", "Вернитесь."],
  ["Hinge, elbow by the side.", "Extend the arm back.", "Return."], uni=True, reps=(10, 15), alt=["kb_skull_crusher"])
E("kb_push_up_on_bells", "Отжимания на гирях", "Kettlebell Push-Up", "Piegamenti sulle kettlebell", "CHEST", 2, "I", "CH TRI", "FD AB", "PUSH_HORIZONTAL", None,
  ("Отжимания с упором на рукоятки гирь — большая амплитуда.", "Push-ups on bell handles — extra range."), ["Упор лёжа на рукоятках.", "Опуститесь, локти под 45°.", "Выжмите себя вверх."],
  ["Plank on the handles.", "Lower, elbows at 45°.", "Push up."], reps=(6, 15), alt=["kb_floor_press"], contra_extra=["WRISTS"])
E("kb_floor_flye", "Разведение рук лёжа на полу", "Floor Flye", "Croci a terra", "CHEST", 2, "I", "CH", "FD", "PUSH_HORIZONTAL", None,
  ("Разведение рук с гирями лёжа на полу.", "Flyes with bells lying on the floor."), ["Лёжа, гири над грудью.", "Разведите руки до касания пола локтями.", "Сведите."],
  ["Lie down with bells over the chest.", "Open the arms until the elbows touch the floor.", "Bring together."], reps=(8, 12), alt=["kb_floor_press"])
E("kb_upright_row", "Тяга к подбородку", "Upright Row", "Tirata al mento", "SHOULDERS", 1, "I", "SD TR", "BI", "PULL_VERTICAL", None,
  ("Тяга гири вдоль корпуса до уровня груди.", "Pulling the bell up along the body to chest height."), ["Гиря двумя руками внизу.", "Тяните вверх, локти выше кистей.", "Опустите."],
  ["Bell in both hands below.", "Pull up leading with the elbows.", "Lower."], reps=(8, 12), alt=["kb_high_pull"])
E("kb_front_raise", "Подъём гири перед собой", "Front Raise", "Alzate frontali", "SHOULDERS", 1, "B", "FD", "SD AB", "PUSH_VERTICAL", None,
  ("Подъём гири на прямых руках до уровня плеч.", "Raising the bell with straight arms to shoulder height."), ["Гиря за рога внизу.", "Поднимите до уровня плеч.", "Опустите."],
  ["Bell by the horns below.", "Raise to shoulder height.", "Lower."], reps=(8, 12), alt=["kb_halo"])
E("kb_lateral_raise", "Подъём гирь в стороны", "Lateral Raise", "Alzate laterali", "SHOULDERS", 2, "B", "SD", "TR", "PUSH_VERTICAL", None,
  ("Отведение рук в стороны с лёгкими гирями.", "Raising light bells out to the sides."), ["Лёгкие гири в руках.", "Поднимите в стороны до плеч.", "Опустите."],
  ["Light bells in hands.", "Raise out to shoulder height.", "Lower."], reps=(10, 15), alt=["kb_front_raise"])
E("kb_arm_bar", "Армбар", "Kettlebell Arm Bar", "Arm bar", "MOBILITY", 1, "I", "SD RD", "AB OB", "MOBILITY", None,
  ("Перекат на бок с гирей на прямой руке — подвижность и стабильность плеча.", "Rolling onto the side with the bell locked out — shoulder mobility and stability."),
  ["Лёжа, гиря на прямой руке.", "Перекатитесь на живот, рука вертикальна.", "Задержитесь и вернитесь."], ["Lie with the bell locked out.", "Roll towards prone keeping the arm vertical.", "Hold and return."],
  uni=True, reps=(3, 5), alt=["kb_half_get_up"], contra_extra=["SHOULDERS"])
E("kb_glute_bridge", "Ягодичный мост с гирей", "Kettlebell Glute Bridge", "Ponte glutei", "POSTERIOR_CHAIN", 1, "B", "G", "H AB", "HINGE", None,
  ("Подъём таза лёжа с гирей на бёдрах.", "Lifting the hips while lying with the bell on the hips."), ["Лёжа, колени согнуты, гиря на тазу.", "Поднимите таз, сжимая ягодицы.", "Опустите."],
  ["Lie with knees bent, bell on the hips.", "Lift the hips squeezing the glutes.", "Lower."], reps=(10, 20), alt=["kb_hip_thrust"])
E("kb_hip_thrust", "Ягодичный мост с опорой", "Kettlebell Hip Thrust", "Hip thrust", "POSTERIOR_CHAIN", 1, "I", "G", "H", "HINGE", None,
  ("Подъём таза с опорой лопаток на скамью.", "Hip thrust with the shoulders on a bench."), ["Лопатки на скамье, гиря на тазу.", "Поднимите таз до горизонтали.", "Опустите."],
  ["Shoulders on a bench, bell on the hips.", "Drive the hips up level.", "Lower."], reps=(8, 15), alt=["kb_glute_bridge"])
E("kb_good_morning", "Наклоны с гирей у груди", "Goblet Good Morning", "Good morning goblet", "POSTERIOR_CHAIN", 1, "I", "H G", "LB", "HINGE", None,
  ("Наклон в тазобедренных суставах с гирей у груди.", "A hip hinge holding the bell at the chest."), ["Гиря у груди.", "Отведите таз назад, спина прямая.", "Вернитесь."],
  ["Bell at the chest.", "Push the hips back, neutral back.", "Return."], reps=(8, 12), alt=["kb_romanian_deadlift"])
E("kb_bottoms_up_hold", "Удержание гири дном вверх", "Bottoms-Up Hold", "Tenuta bottoms-up", "GRIP", 1, "I", "FA", "SD", "CARRY", None,
  ("Статическое удержание гири дном вверх.", "Static bottoms-up hold."), ["Гиря дном вверх у плеча.", "Удерживайте баланс.", "Дышите ровно."],
  ["Bell bottom-up at the shoulder.", "Balance it.", "Breathe evenly."], uni=True, reps=None, dur=(15, 30), alt=["kb_bottoms_up_carry"])
E("kb_hand_to_hand_pass", "Перехваты гири", "Hand-to-Hand Pass", "Passaggio mano-mano", "GRIP", 1, "I", "FA", "AB", "ROTATION", None,
  ("Подбрасывание и ловля гири другой рукой перед собой.", "Small tosses catching the bell with the other hand."), ["Гиря в руке перед собой.", "Небольшой подброс и перехват.", "Работайте над мягким хватом."],
  ["Bell in hand in front.", "Small toss and catch with the other hand.", "Keep a soft catch."], reps=(10, 20), alt=["kb_around_the_world"])
E("kb_horn_hold", "Удержание за рога", "Horn Pinch Hold", "Presa alle corna", "GRIP", 1, "B", "FA", "", "CARRY", None,
  ("Удержание гири за рога щипковым хватом.", "Pinch-gripping the bell by the horns."), ["Возьмите гирю за рога.", "Удерживайте у пояса.", "Дышите."],
  ["Grip the horns.", "Hold at the waist.", "Breathe."], reps=None, dur=(20, 40), alt=["kb_farmer_carry"])

# ---------------- MOBILITY / WARM-UP / COOL-DOWN (bodyweight helpers, 0 bells) ----------------
E("bw_squat", "Приседание без веса", "Bodyweight Squat", "Squat a corpo libero", "WARM_UP", 0, "B", "Q G", "AD", "SQUAT", "bw_squat",
  ("Приседание с собственным весом для разминки.", "A bodyweight squat for warming up."), ["Стопы на ширине плеч.", "Присядьте, вынося руки вперёд.", "Встаньте."],
  ["Feet shoulder-width.", "Squat reaching the arms forward.", "Stand up."], reps=(10, 15), dur=(30, 45), alt=["kb_goblet_squat"], eq="BODYWEIGHT")
E("bw_hip_hinge", "Наклон в тазобедренных суставах", "Hip Hinge Drill", "Esercizio di hip hinge", "WARM_UP", 0, "B", "H G", "LB", "HINGE", "bw_hip_hinge",
  ("Отработка наклона руками на поясе — подготовка к махам и тягам.", "Hands-on-hips hinge practice — preparation for swings and deadlifts."), ["Руки на поясе.", "Отведите таз назад, спина прямая.", "Вернитесь, сжимая ягодицы."],
  ["Hands on hips.", "Push the hips back with a flat back.", "Return squeezing the glutes."], reps=(10, 15), dur=(30, 45), alt=["kb_deadlift"], eq="BODYWEIGHT")
E("bw_arm_sweeps", "Махи руками", "Arm Sweeps", "Slanci delle braccia", "WARM_UP", 0, "B", "FD SD", "UB", "MOBILITY", "bw_arm_sweeps",
  ("Плавные движения руками вверх и в стороны для разогрева плеч.", "Smooth overhead and lateral arm sweeps to warm up the shoulders."), ["Стоя прямо.", "Поднимите руки вперёд-вверх.", "Опустите через стороны."],
  ["Stand tall.", "Raise the arms forward and up.", "Lower out to the sides."], reps=(10, 15), dur=(30, 45), alt=["kb_halo"], eq="BODYWEIGHT")
E("bw_march", "Марш на месте", "March in Place", "Marcia sul posto", "WARM_UP", 0, "B", "HF Q", "C AB", "LOCOMOTION", "bw_march",
  ("Ходьба на месте с подъёмом коленей для разогрева.", "Marching on the spot with knee lifts to warm up."), ["Стоя прямо.", "Поочерёдно поднимайте колени.", "Работайте руками."],
  ["Stand tall.", "Lift the knees alternately.", "Swing the arms."], reps=None, dur=(30, 60), alt=["kb_marching_carry"], eq="BODYWEIGHT")
E("bw_forward_fold", "Наклон вперёд стоя", "Standing Forward Fold", "Piegamento in avanti", "COOL_DOWN", 0, "B", "H", "LB C", "MOBILITY", "bw_forward_fold",
  ("Мягкое растяжение задней поверхности ног в заминке.", "A gentle hamstring stretch for the cool-down."), ["Стопы вместе, колени мягкие.", "Медленно наклонитесь, руки тянутся к полу.", "Дышите и расслабляйтесь."],
  ["Feet together, soft knees.", "Slowly fold forward, hands towards the floor.", "Breathe and relax."], reps=None, dur=(30, 60), alt=["kb_hip_flexor_stretch"], eq="BODYWEIGHT")
E("kb_goblet_prying_squat", "Гоблет-присед с удержанием", "Goblet Prying Squat", "Goblet squat con tenuta", "MOBILITY", 1, "B", "AD G", "Q", "MOBILITY", None,
  ("Удержание нижней точки гоблет-приседа с мягким раскачиванием.", "Holding the bottom of a goblet squat, gently prying the hips open."), ["Гоблет-присед в нижней точке.", "Локтями мягко разводите колени.", "Дышите и расслабляйтесь."],
  ["Sit in the bottom of a goblet squat.", "Use the elbows to gently push the knees out.", "Breathe and relax."], reps=None, dur=(30, 60), alt=["kb_goblet_squat"])
E("kb_hip_flexor_stretch", "Растяжка сгибателей бедра", "Half-Kneeling Hip Flexor Stretch", "Allungamento flessori dell'anca", "COOL_DOWN", 0, "B", "HF", "Q", "MOBILITY", None,
  ("Растяжка в полуколенном положении.", "A half-kneeling hip flexor stretch."), ["Встаньте на одно колено.", "Сожмите ягодицу задней ноги и подайте таз вперёд.", "Удерживайте 30 секунд."],
  ["Kneel on one knee.", "Squeeze the back-leg glute and shift the hips forward.", "Hold for 30 seconds."], uni=True, reps=None, dur=(30, 45), alt=["bw_forward_fold"], eq="BODYWEIGHT")
E("bw_childs_pose", "Поза ребёнка", "Child's Pose", "Posizione del bambino", "COOL_DOWN", 0, "B", "LT LB", "G", "MOBILITY", None,
  ("Расслабляющее положение для спины в заминке.", "A relaxing back stretch for the cool-down."), ["Сядьте на пятки.", "Вытяните руки вперёд, лоб к полу.", "Дышите медленно."],
  ["Sit back on the heels.", "Reach the arms forward, forehead down.", "Breathe slowly."], reps=None, dur=(30, 60), alt=["bw_forward_fold"], eq="BODYWEIGHT")

# ---------------- SPORT / COMPLEX / CONDITIONING ----------------
E("kb_jerk", "Толчок гири", "Kettlebell Jerk", "Slancio", "SPORT", 1, "A", "Q FD TRI", "G AB C", "PUSH_VERTICAL", None,
  ("Соревновательный толчок: двойной подсед и выталкивание гири ногами.", "The sport jerk: double dip and leg drive."), ["Гиря в стойке на корпусе.", "Подсед, выталкивание, второй подсед под гирю.", "Выпрямитесь и зафиксируйте."],
  ["Bell racked on the body.", "Dip, drive, second dip under the bell.", "Stand up and fix."], uni=True, reps=(5, 10), alt=["kb_push_press"], pre=["kb_push_press"])
E("kb_double_jerk", "Толчок двух гирь", "Double Jerk", "Slancio con due kettlebell", "SPORT", 2, "A", "Q FD TRI", "G AB", "PUSH_VERTICAL", None,
  ("Толчок двух гирь — классическое упражнение гиревого спорта.", "Two-bell jerk — a classic kettlebell sport lift."), ["Две гири в стойке.", "Двойной подсед и выталкивание.", "Фиксация."],
  ["Two bells racked.", "Double dip and drive.", "Fixation."], reps=(5, 10), alt=["kb_double_push_press"], pre=["kb_jerk"])
E("kb_long_cycle", "Толчок по длинному циклу", "Long Cycle Clean and Jerk", "Slancio lungo ciclo", "SPORT", 2, "A", "G Q FD", "H TRI AB FA", "COMPLEX", None,
  ("Взятие на грудь + толчок в каждом повторении.", "A clean plus a jerk on every rep."), ["Взятие двух гирь на грудь.", "Толчок.", "Опускание в мах и повтор."],
  ["Clean the bells.", "Jerk them.", "Drop into the swing and repeat."], reps=(5, 10), alt=["kb_double_clean"], pre=["kb_double_clean", "kb_double_jerk"])
E("kb_complex_swing_clean_press", "Комплекс: мах + взятие + жим", "Complex: Swing–Clean–Press", "Complesso: swing–clean–press", "COMPLEX", 1, "I", "G H FD", "TRI AB", "COMPLEX", None,
  ("Связка из маха, взятия на грудь и жима без постановки гири.", "A swing, clean and press chain without setting the bell down."), ["5 махов.", "5 взятий на грудь.", "5 жимов. Смените руку."],
  ["5 swings.", "5 cleans.", "5 presses. Switch hands."], uni=True, reps=(3, 5), alt=["kb_clean_and_press"], pre=["kb_single_clean", "kb_strict_press"])
E("kb_complex_double_clean_press", "Комплекс: взятие двух гирь и жим", "Complex: Double Clean & Press", "Complesso: clean e press doppio", "COMPLEX", 2, "A", "G FD TRI", "H UB AB", "COMPLEX", None,
  ("Два взятия на грудь, жим и приседы с двумя гирями.", "Two double cleans, a press and squats with two bells."), ["2 взятия двух гирь.", "1 жим.", "3 приседа в стойке."],
  ["2 double cleans.", "1 double press.", "3 front squats."], reps=(3, 5), alt=["kb_double_press"], pre=["kb_double_clean", "kb_double_press"])
E("kb_complex_deadlift_swing_squat", "Комплекс: тяга + мах + присед", "Complex: Deadlift–Swing–Squat", "Complesso: stacco–swing–squat", "COMPLEX", 1, "B", "G H Q", "AB", "COMPLEX", None,
  ("Простая связка для начинающих.", "A beginner-friendly chain."), ["5 становых тяг.", "10 махов.", "5 гоблет-приседов."], ["5 deadlifts.", "10 swings.", "5 goblet squats."],
  reps=(2, 4), alt=["kb_two_hand_swing"], pre=["kb_deadlift"])
E("kb_high_pull", "Высокая тяга", "Kettlebell High Pull", "High pull", "CONDITIONING", 1, "I", "G TR", "H UB RD", "HINGE", "kb_high_pull",
  ("Взрывная тяга гири двумя руками до уровня груди с высокими локтями.", "An explosive two-hand pull to chest height with high elbows."),
  ["Широкая стойка, гиря между стоп.", "Мощное разгибание бёдер.", "Подтяните гирю к груди, локти выше кистей.", "Опустите тем же путём."],
  ["Wide stance, bell between the feet.", "Snap the hips.", "Pull the bell to the chest, elbows high.", "Lower the same way."],
  ball=True, reps=(8, 15), alt=["kb_upright_row", "kb_single_snatch"], pre=["kb_two_hand_swing"])
E("kb_swing_burpee", "Бёрпи с махом", "Swing Burpee", "Burpee con swing", "CONDITIONING", 1, "A", "G Q CH", "AB TRI", "COMPLEX", None,
  ("Бёрпи с последующим махом гирей — высокая метаболическая нагрузка.", "A burpee followed by a swing — high metabolic demand."), ["Бёрпи с упором на ручку гири.", "Встаньте.", "Выполните мах."],
  ["Burpee with the hands on the bell.", "Stand up.", "Do a swing."], ball=True, reps=(5, 10), alt=["kb_two_hand_swing"], pre=["kb_two_hand_swing"], contra_extra=["HIGH_BLOOD_PRESSURE"])
