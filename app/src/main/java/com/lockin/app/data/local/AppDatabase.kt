package com.lockin.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScholarshipEntity::class,
        ScholarshipDocumentEntity::class,
        AchievementEntity::class,
        MasteryNodeEntity::class,
        PortfolioProjectEntity::class,
        StudyScheduleBlockEntity::class,
        FocusSessionEntity::class,
        OralDrillRecordingEntity::class,
        PracticeAttemptEntity::class,
        BlockedAppRuleEntity::class,
        BlockedAttemptLogEntity::class,
        MockExamSessionEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scholarshipDao(): ScholarshipDao
    abstract fun documentDao(): DocumentDao
    abstract fun achievementDao(): AchievementDao
    abstract fun masteryDao(): MasteryDao
    abstract fun portfolioDao(): PortfolioDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun oralRecordingDao(): OralRecordingDao
    abstract fun practiceAttemptDao(): PracticeAttemptDao
    abstract fun blockerDao(): BlockerDao
    abstract fun mockExamDao(): MockExamDao

    companion object {
        const val SCHEMA_VERSION = 5

        private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
            db.query("PRAGMA table_info($table)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx).equals(column, ignoreCase = true)) {
                        return true
                    }
                }
            }
            return false
        }

        private fun addColumnIfMissing(db: SupportSQLiteDatabase, table: String, column: String, definition: String) {
            if (!hasColumn(db, table, column)) {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "practice_attempts", "scratchpadStrokes", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "practice_attempts", "scratchpadErases", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "practice_attempts", "detectedStepsCount", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "practice_attempts", "recognizedWorkflowNote", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "practice_attempts", "coachingTip", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "oral_recordings", "longestPauseSec", "REAL NOT NULL DEFAULT 0.0")
                addColumnIfMissing(db, "oral_recordings", "avgRmsDb", "REAL NOT NULL DEFAULT -60.0")
                addColumnIfMissing(db, "oral_recordings", "voicedRatio", "REAL NOT NULL DEFAULT 0.0")
                addColumnIfMissing(db, "oral_recordings", "speechRateSps", "REAL NOT NULL DEFAULT 0.0")
                addColumnIfMissing(db, "oral_recordings", "pitchVarianceHz", "REAL NOT NULL DEFAULT 0.0")
                addColumnIfMissing(db, "oral_recordings", "structureScore", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "oral_recordings", "weaknessTags", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "oral_recordings", "coachingAdvice", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "oral_recordings", "overallScore", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "oral_recordings", "estimatedBand", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "oral_recordings", "fillerStretchCount", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "oral_recordings", "stumbleCount", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "oral_recordings", "transcript", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "oral_recordings", "primaryWeaknessTag", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mock_exam_sessions` (
                        `id` TEXT NOT NULL,
                        `blueprintId` TEXT NOT NULL,
                        `scholarshipId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `scorePercent` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `verdict` TEXT NOT NULL,
                        `fatalErrorsSummary` TEXT NOT NULL DEFAULT '',
                        `topicBreakdownJson` TEXT NOT NULL DEFAULT '',
                        `createdAtEpoch` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        // Explicit non-destructive Room migrations preserving all BKT/recording/schedule/mock data across updates
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
    }
}
