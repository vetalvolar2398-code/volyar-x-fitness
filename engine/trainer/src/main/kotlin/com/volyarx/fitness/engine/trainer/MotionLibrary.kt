package com.volyarx.fitness.engine.trainer

/**
 * Hand-authored kettlebell motions (keyframes in joint space).
 * Every motion is checked by [MotionValidator] in unit tests; a motion that fails is not shipped as READY.
 * Add a new exercise animation by adding a Motion here and referencing "motion:<id>" from the catalog.
 * Unilateral motions are authored with the RIGHT side working and mirrored at runtime for the left side.
 */
object MotionLibrary {
    private val S = Pose.STAND
    /** Two-hand grip: arms adducted so both hands meet on the handle. */
    private const val GRIP2 = -11f
    private val RACK = KbOffset.RACK
    private val OVER = KbOffset.OVERHEAD
    private val HANG = KbOffset.HANG

    /** Single-arm front rack: elbow tucked, forearm vertical, bell on the back of the forearm. */
    private fun Pose.rRack() = rArm(24f, 9f, 150f).rKb(RACK)
    private fun Pose.lRack() = lArm(24f, 9f, 150f).lKb(RACK)
    private fun Pose.rPressMid() = rArm(85f, 42f, 95f).rKb(-0.02f, 0.09f, 0.07f)
    private fun Pose.lPressMid() = lArm(85f, 42f, 95f).lKb(-0.02f, 0.09f, 0.07f)
    private fun Pose.rLockout() = rArm(176f, 6f, 3f).rKb(OVER)
    private fun Pose.lLockout() = lArm(176f, 6f, 3f).lKb(OVER)
    /** Free (non-working) arm relaxed slightly away from the body for balance. */
    private fun Pose.lFree(flex: Float = 5f) = lArm(flex, 18f, 15f)
    private fun Pose.goblet(flex: Float = 22f, elbow: Float = 128f) = arms(flex, -12f, elbow)

    // ---------------- HINGE ----------------
    val deadlift = Motion(
        id = "kb_deadlift", cycleMs = 3800, hold = KbHold.TWO_HAND, camera = CameraPreset.SIDE, kbFloorAt = 0.5f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 11f).arms(8f, GRIP2), hold = true),
            Key(0.5f, S.copy(trunkPitch = 60f).legs(60f, 80f, abd = 11f).arms(52f, GRIP2), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 11f).arms(8f, GRIP2), hold = true),
        ),
    )

    val sumoDeadlift = Motion(
        id = "kb_sumo_deadlift", cycleMs = 3800, hold = KbHold.TWO_HAND, camera = CameraPreset.THREE_QUARTER, turnout = 30f, kbFloorAt = 0.5f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 17f).arms(5f, GRIP2 - 2f), hold = true),
            Key(0.5f, S.copy(trunkPitch = 40f).legs(83f, 95f, abd = 17f).arms(42f, GRIP2 - 2f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 17f).arms(5f, GRIP2 - 2f), hold = true),
        ),
    )

    val romanianDeadlift = Motion(
        id = "kb_romanian_deadlift", cycleMs = 4000, hold = KbHold.TWO_HAND, camera = CameraPreset.SIDE,
        keys = listOf(
            Key(0f, S.legs(0f, 3f, abd = 8f).arms(8f, GRIP2), hold = true),
            Key(0.5f, S.copy(trunkPitch = 72f).legs(24f, 24f, abd = 8f).arms(64f, GRIP2), hold = true),
            Key(1f, S.legs(0f, 3f, abd = 8f).arms(8f, GRIP2), hold = true),
        ),
    )

    val suitcaseDeadlift = Motion(
        id = "kb_suitcase_deadlift", cycleMs = 3800, hold = KbHold.RIGHT, camera = CameraPreset.FRONT, unilateral = true, kbFloorAt = 0.5f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 6f).rArm(0f, 14f, 3f).lFree(), hold = true),
            Key(0.5f, S.copy(trunkPitch = 42f).legs(83f, 95f, abd = 6f).rArm(46f, 14f, 3f).lArm(45f, 18f, 15f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 6f).rArm(0f, 14f, 3f).lFree(), hold = true),
        ),
    )

    val singleLegDeadlift = Motion(
        id = "kb_single_leg_deadlift", cycleMs = 4400, hold = KbHold.RIGHT, anchor = Anchor.LEFT_FOOT, camera = CameraPreset.SIDE,
        unilateral = true, feetPlanted = false,
        keys = listOf(
            Key(0f, S.lLeg(0f, 4f, -1f).rLeg(-4f, 18f, 4f, 0f).rArm(12f, 2f, 3f).lFree(), hold = true),
            Key(0.25f, S.copy(trunkPitch = 36f).lLeg(9f, 12f, -1f).rLeg(-34f, 10f, 2f, 40f).rArm(36f, -4f, 3f).lArm(30f, 30f, 10f)),
            Key(0.5f, S.copy(trunkPitch = 72f).lLeg(18f, 22f, -1f).rLeg(-68f, 4f, 2f, 72f).rArm(72f, -4f, 3f).lArm(60f, 35f, 10f), hold = true),
            Key(0.75f, S.copy(trunkPitch = 36f).lLeg(9f, 12f, -1f).rLeg(-34f, 10f, 2f, 40f).rArm(36f, -4f, 3f).lArm(30f, 30f, 10f)),
            Key(1f, S.lLeg(0f, 4f, -1f).rLeg(-4f, 18f, 4f, 0f).rArm(12f, 2f, 3f).lFree(), hold = true),
        ),
    )

    // ---------------- BALLISTIC ----------------
    private fun swingKeys(armR: (Pose, Float) -> Pose) = listOf(
        Key(0f, armR(S.copy(trunkPitch = -3f).legs(0f, 3f, abd = 14f), 88f)),
        Key(0.25f, armR(S.copy(trunkPitch = 18f).legs(2f, 8f, abd = 14f), 45f)),
        Key(0.5f, armR(S.copy(trunkPitch = 60f).legs(22f, 28f, abd = 14f), 12f)),
        Key(0.75f, armR(S.copy(trunkPitch = 20f).legs(4f, 10f, abd = 14f), 40f)),
        Key(1f, armR(S.copy(trunkPitch = -3f).legs(0f, 3f, abd = 14f), 88f)),
    )

    val swing2h = Motion(
        id = "kb_swing_2h", cycleMs = 1500, hold = KbHold.TWO_HAND, camera = CameraPreset.SIDE, ballistic = true,
        keys = swingKeys { p, flex -> p.arms(flex, GRIP2) },
    )

    val swing1h = Motion(
        id = "kb_swing_1h", cycleMs = 1500, hold = KbHold.RIGHT, camera = CameraPreset.SIDE, ballistic = true, unilateral = true,
        keys = swingKeys { p, flex -> p.rArm(flex, -15f).lArm(flex * 0.45f, 20f, 20f) },
    )

    val clean = Motion(
        id = "kb_clean", cycleMs = 2400, hold = KbHold.RIGHT, camera = CameraPreset.THREE_QUARTER, ballistic = true, unilateral = true,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 14f).rRack().lFree(), hold = true),
            Key(0.25f, S.copy(trunkPitch = 22f).legs(4f, 10f, abd = 14f).rArm(35f, -12f, 25f).rKb(0.12f, 0.05f, 0f).lFree(15f)),
            Key(0.5f, S.copy(trunkPitch = 58f).legs(22f, 28f, abd = 14f).rArm(14f, -16f, 5f).rKb(HANG).lArm(30f, 20f, 20f)),
            Key(0.72f, S.copy(trunkPitch = 8f).legs(2f, 6f, abd = 14f).rArm(48f, -4f, 85f).rKb(0.05f, 0.11f, 0f).lFree(15f)),
            Key(1f, S.legs(0f, 2f, abd = 14f).rRack().lFree(), hold = true),
        ),
    )

    val cleanAndPress = Motion(
        id = "kb_clean_and_press", cycleMs = 4200, hold = KbHold.RIGHT, camera = CameraPreset.THREE_QUARTER, ballistic = true, unilateral = true,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 14f).rRack().lFree(), hold = true),
            Key(0.14f, S.legs(0f, 2f, abd = 14f).rPressMid().lFree()),
            Key(0.28f, S.legs(0f, 2f, abd = 14f).rLockout().lFree(), hold = true),
            Key(0.42f, S.legs(0f, 2f, abd = 14f).rPressMid().lFree()),
            Key(0.54f, S.legs(0f, 2f, abd = 14f).rRack().lFree()),
            Key(0.66f, S.copy(trunkPitch = 22f).legs(4f, 10f, abd = 14f).rArm(35f, -12f, 25f).rKb(0.12f, 0.05f, 0f).lFree(15f)),
            Key(0.78f, S.copy(trunkPitch = 58f).legs(22f, 28f, abd = 14f).rArm(14f, -16f, 5f).rKb(HANG).lArm(30f, 20f, 20f)),
            Key(0.9f, S.copy(trunkPitch = 8f).legs(2f, 6f, abd = 14f).rArm(48f, -4f, 85f).rKb(0.05f, 0.11f, 0f).lFree(15f)),
            Key(1f, S.legs(0f, 2f, abd = 14f).rRack().lFree(), hold = true),
        ),
    )

    val snatch = Motion(
        id = "kb_snatch", cycleMs = 2600, hold = KbHold.RIGHT, camera = CameraPreset.THREE_QUARTER, ballistic = true, unilateral = true,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 14f).rLockout().lFree(), hold = true),
            Key(0.22f, S.copy(trunkPitch = 12f).legs(2f, 6f, abd = 14f).rArm(115f, 4f, 15f).rKb(0.1f, 0.04f, 0.05f).lFree(10f)),
            Key(0.48f, S.copy(trunkPitch = 58f).legs(22f, 28f, abd = 14f).rArm(14f, -16f, 5f).rKb(HANG).lArm(30f, 20f, 20f)),
            Key(0.66f, S.copy(trunkPitch = 10f).legs(3f, 6f, abd = 14f).rArm(70f, -8f, 35f).rKb(0.14f, 0.02f, 0f).lFree(15f)),
            Key(0.82f, S.legs(0f, 3f, abd = 14f).rArm(140f, 6f, 55f).rKb(0.02f, 0.06f, 0.1f).lFree()),
            Key(1f, S.legs(0f, 2f, abd = 14f).rLockout().lFree(), hold = true),
        ),
    )

    val highPull = Motion(
        id = "kb_high_pull", cycleMs = 1800, hold = KbHold.TWO_HAND, camera = CameraPreset.THREE_QUARTER, ballistic = true, turnout = 25f,
        keys = listOf(
            Key(0f, S.legs(0f, 3f, abd = 18f).arms(4f, GRIP2 - 2f)),
            Key(0.3f, S.copy(trunkPitch = 40f).legs(45f, 70f, abd = 18f).arms(40f, GRIP2 - 2f), hold = true),
            Key(0.6f, S.legs(0f, 3f, abd = 18f).arms(8f, GRIP2 - 2f)),
            Key(0.8f, S.legs(0f, 2f, abd = 18f).arms(48f, 55f, 125f).bothKb(0.13f, 0f, 0f), hold = true),
            Key(1f, S.legs(0f, 3f, abd = 18f).arms(4f, GRIP2 - 2f)),
        ),
    )

    // ---------------- SQUAT / LUNGE ----------------
    val gobletSquat = Motion(
        id = "kb_goblet_squat", cycleMs = 3400, hold = KbHold.GOBLET, camera = CameraPreset.THREE_QUARTER, turnout = 18f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 12f).goblet(), hold = true),
            Key(0.5f, S.copy(trunkPitch = 28f).legs(80f, 118f, abd = 12f).goblet(48f, 132f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 12f).goblet(), hold = true),
        ),
    )

    val sumoSquat = Motion(
        id = "kb_sumo_squat", cycleMs = 3400, hold = KbHold.TWO_HAND, camera = CameraPreset.FRONT, turnout = 35f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 18f).arms(3f, GRIP2 - 3f), hold = true),
            Key(0.5f, S.copy(trunkPitch = 15f).legs(70f, 100f, abd = 18f).arms(15f, GRIP2 - 3f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 18f).arms(3f, GRIP2 - 3f), hold = true),
        ),
    )

    val doubleFrontSquat = Motion(
        id = "kb_double_front_squat", cycleMs = 3600, hold = KbHold.BOTH, camera = CameraPreset.THREE_QUARTER, turnout = 18f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 12f).rRack().lRack(), hold = true),
            Key(0.5f, S.copy(trunkPitch = 22f).legs(80f, 118f, abd = 12f).rArm(36f, 9f, 150f).lArm(36f, 9f, 150f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 12f).rRack().lRack(), hold = true),
        ),
    )

    val squatToPress = Motion(
        id = "kb_squat_to_press", cycleMs = 3600, hold = KbHold.RIGHT, camera = CameraPreset.THREE_QUARTER, turnout = 18f, unilateral = true,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 12f).rRack().lFree(20f), hold = true),
            Key(0.35f, S.copy(trunkPitch = 22f).legs(80f, 118f, abd = 12f).rArm(36f, 9f, 150f).rKb(RACK).lArm(60f, 25f, 10f), hold = true),
            Key(0.55f, S.copy(trunkPitch = 4f).legs(10f, 15f, abd = 12f).rPressMid().lFree(20f)),
            Key(0.72f, S.legs(0f, 2f, abd = 12f).rLockout().lFree(20f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 12f).rRack().lFree(20f), hold = true),
        ),
    )

    val splitSquat = Motion(
        id = "kb_goblet_split_squat", cycleMs = 3600, hold = KbHold.GOBLET, camera = CameraPreset.SIDE, unilateral = true,
        stanceZ = 0.34f to -0.34f, feetPlanted = false,
        keys = listOf(
            Key(0f, S.copy(trunkPitch = 4f).rLeg(22f, 8f, 3f).lLeg(-22f, 12f, 3f, 50f).goblet(), hold = true),
            Key(0.5f, S.copy(trunkPitch = 6f).rLeg(70f, 88f, 3f).lLeg(-12f, 98f, 3f, 50f).goblet(), hold = true),
            Key(1f, S.copy(trunkPitch = 4f).rLeg(22f, 8f, 3f).lLeg(-22f, 12f, 3f, 50f).goblet(), hold = true),
        ),
    )

    val lateralLunge = Motion(
        id = "kb_goblet_lateral_lunge", cycleMs = 3600, hold = KbHold.GOBLET, camera = CameraPreset.FRONT, unilateral = true, turnout = 15f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 24f).goblet(), hold = true),
            Key(0.5f, S.copy(trunkPitch = 30f, trunkSide = -6f).rLeg(75f, 105f, 8f).lLeg(5f, 2f, 40f).goblet(55f, 130f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 24f).goblet(), hold = true),
        ),
    )

    // ---------------- PRESS ----------------
    val strictPress = Motion(
        id = "kb_strict_press", cycleMs = 3200, hold = KbHold.RIGHT, camera = CameraPreset.THREE_QUARTER, unilateral = true,
        keys = listOf(
            Key(0f, S.rRack().lFree(), hold = true),
            Key(0.25f, S.rPressMid().lFree()),
            Key(0.5f, S.rLockout().lFree(), hold = true),
            Key(0.75f, S.rPressMid().lFree()),
            Key(1f, S.rRack().lFree(), hold = true),
        ),
    )

    val doublePress = Motion(
        id = "kb_double_press", cycleMs = 3400, hold = KbHold.BOTH, camera = CameraPreset.FRONT,
        keys = listOf(
            Key(0f, S.rRack().lRack(), hold = true),
            Key(0.25f, S.rPressMid().lPressMid()),
            Key(0.5f, S.rLockout().lLockout(), hold = true),
            Key(0.75f, S.rPressMid().lPressMid()),
            Key(1f, S.rRack().lRack(), hold = true),
        ),
    )

    val pushPress = Motion(
        id = "kb_push_press", cycleMs = 2800, hold = KbHold.RIGHT, camera = CameraPreset.THREE_QUARTER, unilateral = true,
        keys = listOf(
            Key(0f, S.legs(0f, 2f).rRack().lFree(), hold = true),
            Key(0.15f, S.legs(14f, 28f).rRack().lFree()),
            Key(0.3f, S.legs(0f, 2f).rPressMid().lFree()),
            Key(0.45f, S.legs(0f, 2f).rLockout().lFree(), hold = true),
            Key(0.75f, S.legs(0f, 2f).rPressMid().lFree()),
            Key(1f, S.legs(0f, 2f).rRack().lFree(), hold = true),
        ),
    )

    val halfKneelingPress = Motion(
        id = "kb_half_kneeling_press", cycleMs = 3200, hold = KbHold.RIGHT, anchor = Anchor.PELVIS, camera = CameraPreset.THREE_QUARTER,
        unilateral = true, feetPlanted = false,
        keys = listOf(
            Key(0f, S.lLeg(93f, 93f, 5f).rLeg(-2f, 112f, 5f, 65f).rRack().lFree(), hold = true),
            Key(0.25f, S.lLeg(93f, 93f, 5f).rLeg(-2f, 112f, 5f, 65f).rPressMid().lFree()),
            Key(0.5f, S.lLeg(93f, 93f, 5f).rLeg(-2f, 112f, 5f, 65f).rLockout().lFree(), hold = true),
            Key(0.75f, S.lLeg(93f, 93f, 5f).rLeg(-2f, 112f, 5f, 65f).rPressMid().lFree()),
            Key(1f, S.lLeg(93f, 93f, 5f).rLeg(-2f, 112f, 5f, 65f).rRack().lFree(), hold = true),
        ),
    )

    val floorPress = Motion(
        id = "kb_floor_press", cycleMs = 3200, hold = KbHold.RIGHT, anchor = Anchor.PELVIS, groundAll = true,
        camera = CameraPreset.SIDE_HIGH, unilateral = true, feetPlanted = false,
        keys = listOf(
            Key(0f, S.copy(rootPitch = -90f).legs(45f, 95f, 8f, -0f).rArm(0f, 50f, 90f).rKb(-0.02f, 0.1f, -0.02f).lArm(0f, 35f, 10f), hold = true),
            Key(0.5f, S.copy(rootPitch = -90f).legs(45f, 95f, 8f, -0f).rArm(88f, 2f, 2f).rKb(-0.03f, 0.08f, 0f).lArm(0f, 35f, 10f), hold = true),
            Key(1f, S.copy(rootPitch = -90f).legs(45f, 95f, 8f, -0f).rArm(0f, 50f, 90f).rKb(-0.02f, 0.1f, -0.02f).lArm(0f, 35f, 10f), hold = true),
        ),
    )

    // ---------------- ROW ----------------
    val bentOverRow = Motion(
        id = "kb_bent_over_row", cycleMs = 3000, hold = KbHold.RIGHT, camera = CameraPreset.SIDE, unilateral = true,
        keys = listOf(
            Key(0f, S.copy(trunkPitch = 52f).legs(38f, 42f, abd = 10f).rArm(52f, 12f, 3f).lArm(42f, 18f, 40f), hold = true),
            Key(0.5f, S.copy(trunkPitch = 52f).legs(38f, 42f, abd = 10f).rArm(-6f, 16f, 92f).rKb(0.15f, 0f, 0f).lArm(42f, 18f, 40f), hold = true),
            Key(1f, S.copy(trunkPitch = 52f).legs(38f, 42f, abd = 10f).rArm(52f, 12f, 3f).lArm(42f, 18f, 40f), hold = true),
        ),
    )

    // ---------------- ARMS ----------------
    val curl = Motion(
        id = "kb_horn_curl", cycleMs = 2800, hold = KbHold.GOBLET, camera = CameraPreset.THREE_QUARTER,
        keys = listOf(
            Key(0f, S.arms(18f, -12f, 10f), hold = true),
            Key(0.5f, S.arms(14f, -12f, 135f), hold = true),
            Key(1f, S.arms(18f, -12f, 10f), hold = true),
        ),
    )

    // ---------------- CORE ----------------
    val russianTwist = Motion(
        id = "kb_russian_twist", cycleMs = 2400, hold = KbHold.GOBLET, anchor = Anchor.PELVIS, groundAll = true,
        camera = CameraPreset.HIGH_THREE_QUARTER, feetPlanted = false,
        keys = listOf(
            Key(0f, S.copy(trunkPitch = -38f).legs(62f, 100f, 6f).goblet(34f, 62f)),
            Key(0.25f, S.copy(trunkPitch = -38f, trunkTwist = -38f).legs(62f, 100f, 6f).goblet(34f, 62f), hold = true),
            Key(0.5f, S.copy(trunkPitch = -38f).legs(62f, 100f, 6f).goblet(34f, 62f)),
            Key(0.75f, S.copy(trunkPitch = -38f, trunkTwist = 38f).legs(62f, 100f, 6f).goblet(34f, 62f), hold = true),
            Key(1f, S.copy(trunkPitch = -38f).legs(62f, 100f, 6f).goblet(34f, 62f)),
        ),
    )

    val sitUp = Motion(
        id = "kb_sit_up", cycleMs = 3400, hold = KbHold.GOBLET, anchor = Anchor.PELVIS, groundAll = true,
        camera = CameraPreset.SIDE, feetPlanted = false,
        keys = listOf(
            Key(0f, S.copy(rootPitch = -90f, trunkPitch = 0f).legs(45f, 95f, 8f).goblet(80f, 120f), hold = true),
            Key(0.5f, S.copy(rootPitch = -90f, trunkPitch = 72f).legs(45f, 95f, 8f).goblet(70f, 125f), hold = true),
            Key(1f, S.copy(rootPitch = -90f, trunkPitch = 0f).legs(45f, 95f, 8f).goblet(80f, 120f), hold = true),
        ),
    )

    val sideBend = Motion(
        id = "kb_side_bend", cycleMs = 3000, hold = KbHold.RIGHT, camera = CameraPreset.FRONT, unilateral = true,
        keys = listOf(
            Key(0f, S.rArm(0f, 14f, 3f).lArm(0f, 10f, 100f), hold = true),
            Key(0.5f, S.copy(trunkSide = -24f).rArm(0f, 20f, 3f).lArm(0f, 10f, 100f), hold = true),
            Key(1f, S.rArm(0f, 14f, 3f).lArm(0f, 10f, 100f), hold = true),
        ),
    )

    // ---------------- CARRIES (demonstrated as marching on the spot) ----------------
    private fun march(id: String, hold: KbHold, lean: Float = 0f, arms: (Pose) -> Pose) = Motion(
        id = id, cycleMs = 1600, hold = hold, anchor = Anchor.PELVIS, camera = CameraPreset.THREE_QUARTER, feetPlanted = false,
        repsPerCycle = 2,
        keys = listOf(
            Key(0f, arms(S.copy(trunkSide = lean).rLeg(0f, 2f, 3f).lLeg(0f, 2f, 3f))),
            Key(0.25f, arms(S.copy(trunkSide = lean + 3f).rLeg(38f, 62f, 6f, 20f).lLeg(0f, 2f, -2f - lean))),
            Key(0.5f, arms(S.copy(trunkSide = lean).rLeg(0f, 2f, 3f).lLeg(0f, 2f, 3f))),
            Key(0.75f, arms(S.copy(trunkSide = lean - 3f).lLeg(38f, 62f, 6f, 20f).rLeg(0f, 2f, -2f + lean))),
            Key(1f, arms(S.copy(trunkSide = lean).rLeg(0f, 2f, 3f).lLeg(0f, 2f, 3f))),
        ),
    )

    val farmerMarch = march("kb_farmer_march", KbHold.BOTH) { it.rArm(0f, 12f, 3f).lArm(0f, 12f, 3f) }
    val suitcaseMarch = march("kb_suitcase_march", KbHold.RIGHT, lean = 5f) { it.rArm(0f, 12f, 3f).lArm(0f, 15f, 15f) }.copy(unilateral = true)
    val rackMarch = march("kb_rack_march", KbHold.RIGHT, lean = 4f) { it.rRack().lArm(0f, 20f, 15f) }.copy(unilateral = true)
    val overheadMarch = march("kb_overhead_march", KbHold.RIGHT, lean = 3f) { it.rLockout().lArm(0f, 20f, 15f) }.copy(unilateral = true)

    // ---------------- BODYWEIGHT WARM-UP / COOL-DOWN ----------------
    val bwSquat = Motion(
        id = "bw_squat", cycleMs = 3000, hold = KbHold.NONE, camera = CameraPreset.THREE_QUARTER, turnout = 15f,
        keys = listOf(
            Key(0f, S.legs(0f, 2f, abd = 11f).arms(0f, 10f, 5f), hold = true),
            Key(0.5f, S.copy(trunkPitch = 30f).legs(80f, 115f, abd = 11f).arms(95f, 5f, 5f), hold = true),
            Key(1f, S.legs(0f, 2f, abd = 11f).arms(0f, 10f, 5f), hold = true),
        ),
    )

    val bwHinge = Motion(
        id = "bw_hip_hinge", cycleMs = 3200, hold = KbHold.NONE, camera = CameraPreset.SIDE,
        keys = listOf(
            Key(0f, S.legs(0f, 4f, abd = 7f).arms(-15f, 25f, 110f), hold = true),
            Key(0.5f, S.copy(trunkPitch = 65f).legs(20f, 22f, abd = 7f).arms(-15f, 25f, 110f), hold = true),
            Key(1f, S.legs(0f, 4f, abd = 7f).arms(-15f, 25f, 110f), hold = true),
        ),
    )

    val armSweeps = Motion(
        id = "bw_arm_sweeps", cycleMs = 3000, hold = KbHold.NONE, camera = CameraPreset.THREE_QUARTER,
        keys = listOf(
            Key(0f, S.arms(0f, 8f, 5f)),
            Key(0.25f, S.arms(90f, 10f, 5f)),
            Key(0.5f, S.arms(175f, 15f, 5f), hold = true),
            Key(0.75f, S.arms(60f, 80f, 5f)),
            Key(1f, S.arms(0f, 8f, 5f)),
        ),
    )

    val march = march("bw_march", KbHold.NONE) { it.arms(0f, 10f, 80f) }

    val forwardFold = Motion(
        id = "bw_forward_fold", cycleMs = 6000, hold = KbHold.NONE, camera = CameraPreset.SIDE,
        keys = listOf(
            Key(0f, S.copy(trunkPitch = 5f).legs(0f, 8f, abd = 7f).arms(5f, 10f, 10f)),
            Key(0.5f, S.copy(trunkPitch = 85f).legs(12f, 12f, abd = 7f).arms(85f, 6f, 10f), hold = true),
            Key(1f, S.copy(trunkPitch = 5f).legs(0f, 8f, abd = 7f).arms(5f, 10f, 10f)),
        ),
    )

    val all: List<Motion> = listOf(
        deadlift, sumoDeadlift, romanianDeadlift, suitcaseDeadlift, singleLegDeadlift,
        swing2h, swing1h, clean, cleanAndPress, snatch, highPull,
        gobletSquat, sumoSquat, doubleFrontSquat, squatToPress, splitSquat, lateralLunge,
        strictPress, doublePress, pushPress, halfKneelingPress, floorPress,
        bentOverRow, curl, russianTwist, sitUp, sideBend,
        farmerMarch, suitcaseMarch, rackMarch, overheadMarch,
        bwSquat, bwHinge, armSweeps, march, forwardFold,
    )
    private val byId = all.associateBy { it.id }

    fun byId(id: String): Motion? = byId[id]
    fun forAsset(asset: String?): Motion? = asset?.removePrefix("motion:")?.let { byId[it] }
}
