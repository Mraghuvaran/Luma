package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ConnectedSourceEntity
import com.example.data.model.DailyPatternEntity
import com.example.data.model.DecisionEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.data.model.LifeChapterEntity
import com.example.data.model.PatternInsightEntity
import com.example.data.model.ThoughtEntity
import com.example.data.model.TimeActivityEntity

@Database(
    entities = [
        ExpenseEntity::class,
        TimeActivityEntity::class,
        ThoughtEntity::class,
        GoalEntity::class,
        DecisionEntity::class,
        PatternInsightEntity::class,
        DailyPatternEntity::class,
        ConnectedSourceEntity::class,
        LifeChapterEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class LumaDatabase : RoomDatabase() {

    abstract fun lumaDao(): LumaDao

    companion object {
        @Volatile
        private var INSTANCE: LumaDatabase? = null

        /**
         * Version 2 → 3: adds the `externalId` dedupe/provenance column to
         * `expenses` and `time_activities`, back-fills it from the marker-style
         * `connectedSource` values written by the SMS/Calendar importers
         * (connectedSource itself is left untouched for a later cleanup batch),
         * removes race-condition duplicates that predate the unique index,
         * creates the unique `externalId` indexes, and adds the missing
         * `decisions(timestamp)` index.
         *
         * Every statement is guarded (`IF NOT EXISTS` / column check) so a
         * partially applied run can be retried safely.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!columnExists(db, "expenses", "externalId")) {
                    db.execSQL("ALTER TABLE expenses ADD COLUMN externalId TEXT")
                }
                if (!columnExists(db, "time_activities", "externalId")) {
                    db.execSQL("ALTER TABLE time_activities ADD COLUMN externalId TEXT")
                }

                // Back-fill provenance markers: "…sms:<address>:<ts>" / "Calendar:<id>".
                db.execSQL(
                    "UPDATE expenses SET externalId = connectedSource " +
                        "WHERE connectedSource LIKE '%sms:%' OR connectedSource LIKE 'Calendar:%'"
                )
                db.execSQL(
                    "UPDATE time_activities SET externalId = connectedSource " +
                        "WHERE connectedSource LIKE '%sms:%' OR connectedSource LIKE 'Calendar:%'"
                )

                // Existing installs may hold race duplicates for the same external
                // record; keep the earliest row (lowest id) per externalId.
                db.execSQL(
                    "DELETE FROM expenses WHERE externalId IS NOT NULL AND id NOT IN " +
                        "(SELECT MIN(id) FROM expenses WHERE externalId IS NOT NULL GROUP BY externalId)"
                )
                db.execSQL(
                    "DELETE FROM time_activities WHERE externalId IS NOT NULL AND id NOT IN " +
                        "(SELECT MIN(id) FROM time_activities WHERE externalId IS NOT NULL GROUP BY externalId)"
                )

                // Unique per external record; NULLs stay non-conflicting for manual rows.
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_expenses_externalId ON expenses(externalId)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_time_activities_externalId " +
                        "ON time_activities(externalId)"
                )
                // Decision feed scans by time; v2 shipped without this index.
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_decisions_timestamp ON decisions(timestamp)"
                )
            }

            private fun columnExists(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
                db.query("PRAGMA table_info($table)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (cursor.getString(nameIndex) == column) return true
                    }
                }
                return false
            }
        }

        fun getInstance(context: Context): LumaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LumaDatabase::class.java,
                    "luma_personal_os.db"
                )
                .addMigrations(MIGRATION_2_3)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
