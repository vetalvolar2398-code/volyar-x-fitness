package com.volyarx.fitness.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val programId: String?,
    val protocol: String,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long,
    val activeDurationMs: Long,
    val completed: Boolean,
    /** Session RPE 1..10 entered by the user, null when not given. */
    val rpe: Int?,
    val setsDone: Int,
    val confirmedReps: Int,
    /** Sum of weight × confirmed reps, kg. Only counts sets with confirmed reps. */
    val volumeKg: Int,
    val note: String? = null,
)

@Entity(
    tableName = "set_logs",
    foreignKeys = [ForeignKey(entity = WorkoutSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: String,
    val round: Int,
    val setIndex: Int,
    val side: String,
    val weightKg: Int?,
    val targetReps: Int?,
    val confirmedReps: Int?,
    val workMs: Long,
    val skipped: Boolean,
)

@Entity(tableName = "custom_workouts")
data class CustomWorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** WorkoutPlan serialized as JSON. */
    val planJson: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val exerciseId: String, val addedAtEpochMs: Long)

data class ExerciseVolumeRow(val exerciseId: String, val sets: Int, val reps: Int)

@Dao
interface WorkoutDao {
    @Insert suspend fun insertSession(s: WorkoutSessionEntity): Long
    @Insert suspend fun insertSets(sets: List<SetLogEntity>)

    @Transaction
    suspend fun insertSessionWithSets(s: WorkoutSessionEntity, sets: List<SetLogEntity>): Long {
        val id = insertSession(s)
        insertSets(sets.map { it.copy(sessionId = id) })
        return id
    }

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtEpochMs DESC")
    fun sessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtEpochMs DESC LIMIT :limit")
    suspend fun recentSessions(limit: Int): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun session(id: Long): WorkoutSessionEntity?

    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId ORDER BY id")
    suspend fun setsFor(sessionId: Long): List<SetLogEntity>

    @Query("SELECT DISTINCT exerciseId FROM set_logs WHERE sessionId IN (SELECT id FROM workout_sessions ORDER BY startedAtEpochMs DESC LIMIT :sessions)")
    suspend fun recentExerciseIds(sessions: Int): List<String>

    @Query("SELECT exerciseId, COUNT(*) AS sets, COALESCE(SUM(confirmedReps), 0) AS reps FROM set_logs WHERE skipped = 0 GROUP BY exerciseId ORDER BY sets DESC")
    fun exerciseVolume(): Flow<List<ExerciseVolumeRow>>

    @Query("UPDATE workout_sessions SET rpe = :rpe WHERE id = :id")
    suspend fun setRpe(id: Long, rpe: Int?)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()
}

@Dao
interface CustomWorkoutDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(w: CustomWorkoutEntity): Long
    @Query("SELECT * FROM custom_workouts ORDER BY updatedAtEpochMs DESC") fun all(): Flow<List<CustomWorkoutEntity>>
    @Query("SELECT * FROM custom_workouts WHERE id = :id") suspend fun get(id: Long): CustomWorkoutEntity?
    @Query("DELETE FROM custom_workouts WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface FavoriteDao {
    @Query("SELECT exerciseId FROM favorites") fun ids(): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun add(f: FavoriteEntity)
    @Query("DELETE FROM favorites WHERE exerciseId = :id") suspend fun remove(id: String)
}

@Database(
    entities = [WorkoutSessionEntity::class, SetLogEntity::class, CustomWorkoutEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class VolyarDatabase : RoomDatabase() {
    abstract fun workouts(): WorkoutDao
    abstract fun customWorkouts(): CustomWorkoutDao
    abstract fun favorites(): FavoriteDao

    companion object {
        const val NAME = "volyar.db"
        fun create(context: Context): VolyarDatabase =
            Room.databaseBuilder(context.applicationContext, VolyarDatabase::class.java, NAME).build()
    }
}
