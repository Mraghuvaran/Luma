package com.example.data.local

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.example.data.model.DailyPatternEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.TimeActivityEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Covers the 2 -> 3 migration against a hand-built version-2 schema
 * (v2 shipped with exportSchema=false, so the v2 DDL is reproduced from the
 * v2 entities) plus the v3 DAO guarantees: unique externalId dedupe,
 * @Upsert daily patterns, LIKE-wildcard escaping, and clearAllSources.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LumaDatabaseMigrationTest {

    private lateinit var context: Context
    private var db: LumaDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        db?.close()
        db = null
    }

    private fun openRoom(): LumaDatabase {
        val database = Room.inMemoryDatabaseBuilder(context, LumaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db = database
        return database
    }

    // ------------------------------------------------------------------
    // Migration 2 -> 3 on a raw version-2 database
    // ------------------------------------------------------------------

    @Test
    fun `migration 2 to 3 adds backfills dedupes and creates indexes`() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null) // in-memory
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val raw = helper.writableDatabase
        try {
            createVersion2Schema(raw)
            insertVersion2Rows(raw)

            LumaDatabase.MIGRATION_2_3.migrate(raw)
            // All statements are guarded, so a retry after a partial run is safe.
            LumaDatabase.MIGRATION_2_3.migrate(raw)

            // Columns added on both tables.
            assertTrue(columnExists(raw, "expenses", "externalId"))
            assertTrue(columnExists(raw, "time_activities", "externalId"))

            // Back-fill copied marker-style connectedSource values only;
            // connectedSource itself was not cleared.
            raw.query("SELECT connectedSource, externalId FROM expenses WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("sms:+911234567890:1700000000000", c.getString(0))
                assertEquals("sms:+911234567890:1700000000000", c.getString(1))
            }

            // Race duplicate collapsed to the lowest id; manual row untouched.
            raw.query(
                "SELECT COUNT(*) FROM expenses WHERE externalId = 'sms:+911234567890:1700000000000'"
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            raw.query("SELECT id FROM expenses WHERE externalId = 'sms:+911234567890:1700000000000'")
                .use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(1L, c.getLong(0))
                }
            raw.query("SELECT externalId FROM expenses WHERE id = 3").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(0))
            }

            // Calendar markers back-filled and deduped; non-marker source untouched.
            raw.query("SELECT COUNT(*), MIN(id) FROM time_activities WHERE externalId = 'Calendar:evt-1'")
                .use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(1, c.getInt(0))
                    assertEquals(1L, c.getLong(1))
                }
            raw.query("SELECT externalId FROM time_activities WHERE id = 3").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(0))
            }

            // Unique externalId indexes on both tables, timestamp index on decisions.
            assertTrue(hasUniqueIndex(raw, "expenses", "index_expenses_externalId"))
            assertTrue(hasUniqueIndex(raw, "time_activities", "index_time_activities_externalId"))
            assertTrue(hasIndex(raw, "decisions", "index_decisions_timestamp"))

            // The unique index rejects a second row with the same externalId...
            var rejected = false
            try {
                raw.execSQL(
                    "INSERT INTO expenses (id, amount, category, contextNote, timestamp, isIncome, " +
                        "connectedSource, location, externalId) VALUES " +
                        "(10, 5.0, 'Food', 'late', 1700000000001, 0, 'Manual', '', " +
                        "'sms:+911234567890:1700000000000')"
                )
            } catch (e: SQLiteException) {
                rejected = true
            }
            assertTrue(rejected)

            // ...while manual rows (NULL externalId) remain free to insert.
            raw.execSQL(
                "INSERT INTO expenses (id, amount, category, contextNote, timestamp, isIncome, " +
                    "connectedSource, location, externalId) VALUES " +
                    "(11, 5.0, 'Food', 'one', 1700000000002, 0, 'Manual', '', NULL), " +
                    "(12, 6.0, 'Food', 'two', 1700000000003, 0, 'Manual', '', NULL)"
            )
            raw.query("SELECT COUNT(*) FROM decisions").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(2, c.getInt(0))
            }
        } finally {
            helper.close()
        }
    }

    private fun createVersion2Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE `expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`amount` REAL NOT NULL, `category` TEXT NOT NULL, `contextNote` TEXT NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, `isIncome` INTEGER NOT NULL, " +
                "`connectedSource` TEXT NOT NULL, `location` TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX `index_expenses_timestamp` ON `expenses` (`timestamp`)")
        db.execSQL("CREATE INDEX `index_expenses_category` ON `expenses` (`category`)")
        db.execSQL(
            "CREATE TABLE `time_activities` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `activityType` TEXT NOT NULL, " +
                "`durationMinutes` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, " +
                "`connectedSource` TEXT NOT NULL, `energyLevel` TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX `index_time_activities_timestamp` ON `time_activities` (`timestamp`)")
        db.execSQL(
            "CREATE INDEX `index_time_activities_activityType` ON `time_activities` (`activityType`)"
        )
        db.execSQL(
            "CREATE TABLE `decisions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`decisionText` TEXT NOT NULL, `contextText` TEXT NOT NULL, " +
                "`whatIKnow` TEXT NOT NULL, `whatIDontKnow` TEXT NOT NULL, " +
                "`expectedOutcome` TEXT NOT NULL, `confidencePercent` INTEGER NOT NULL, " +
                "`actualOutcome` TEXT NOT NULL, `reflectionText` TEXT NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, `isResolved` INTEGER NOT NULL)"
        )
    }

    private fun insertVersion2Rows(db: SupportSQLiteDatabase) {
        // Two race duplicates of the same SMS-imported transaction + one manual row.
        db.execSQL(
            "INSERT INTO expenses (id, amount, category, contextNote, timestamp, isIncome, " +
                "connectedSource, location) VALUES " +
                "(1, 250.0, 'Food', 'lunch', 1700000000000, 0, " +
                "'sms:+911234567890:1700000000000', ''), " +
                "(2, 250.0, 'Food', 'lunch dup', 1700000000500, 0, " +
                "'sms:+911234567890:1700000000000', ''), " +
                "(3, 90.0, 'Travel', 'cab', 1700000001000, 0, 'Manual', '')"
        )
        // Two duplicates of one calendar event + one ordinary (non-marker) row.
        db.execSQL(
            "INSERT INTO time_activities (id, title, activityType, durationMinutes, timestamp, " +
                "connectedSource, energyLevel) VALUES " +
                "(1, 'Standup', 'Meeting', 15, 1700000000000, 'Calendar:evt-1', 'Neutral'), " +
                "(2, 'Standup', 'Meeting', 15, 1700000000100, 'Calendar:evt-1', 'Neutral'), " +
                "(3, 'Deep work', 'Deep Work', 60, 1700000000200, 'Google Calendar', 'High')"
        )
        db.execSQL(
            "INSERT INTO decisions (id, decisionText, contextText, whatIKnow, whatIDontKnow, " +
                "expectedOutcome, confidencePercent, actualOutcome, reflectionText, timestamp, isResolved) VALUES " +
                "(1, 'Ship it', 'ctx', 'know', 'dont', 'outcome', 80, '', '', 1700000000000, 0), " +
                "(2, 'Wait', 'ctx', 'know', 'dont', 'outcome', 50, '', '', 1700000001000, 0)"
        )
    }

    private fun columnExists(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
        db.query("PRAGMA table_info(`$table`)").use { c ->
            val nameIndex = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (c.getString(nameIndex) == column) return true
            }
        }
        return false
    }

    private fun hasIndex(db: SupportSQLiteDatabase, table: String, indexName: String): Boolean =
        indexUniqueFlag(db, table, indexName) != null

    private fun hasUniqueIndex(db: SupportSQLiteDatabase, table: String, indexName: String): Boolean =
        indexUniqueFlag(db, table, indexName) == true

    private fun indexUniqueFlag(db: SupportSQLiteDatabase, table: String, indexName: String): Boolean? {
        db.query("PRAGMA index_list(`$table`)").use { c ->
            val nameIndex = c.getColumnIndex("name")
            val uniqueIndex = c.getColumnIndex("unique")
            while (c.moveToNext()) {
                if (c.getString(nameIndex) == indexName) return c.getInt(uniqueIndex) == 1
            }
        }
        return null
    }

    // ------------------------------------------------------------------
    // v3 DAO guarantees on a fresh in-memory Room database
    // ------------------------------------------------------------------

    @Test
    fun `insertExpenseIfNew returns minus one for duplicate externalId`() = runBlocking {
        val dao = openRoom().lumaDao()

        val first = dao.insertExpenseIfNew(
            ExpenseEntity(amount = 10.0, category = "Food", externalId = "sms:a:1")
        )
        val duplicate = dao.insertExpenseIfNew(
            ExpenseEntity(amount = 99.0, category = "Food", externalId = "sms:a:1")
        )
        assertTrue(first >= 0L)
        assertEquals(-1L, duplicate)
        assertEquals(1, dao.getAllExpenses().first().size)
        assertTrue(dao.existsExpenseByExternalId("sms:a:1"))
        assertFalse(dao.existsExpenseByExternalId("sms:b:2"))

        // Manual rows (externalId NULL) never conflict.
        dao.insertExpenseIfNew(ExpenseEntity(amount = 1.0, category = "Food"))
        dao.insertExpenseIfNew(ExpenseEntity(amount = 2.0, category = "Food"))
        assertEquals(3, dao.getAllExpenses().first().size)
    }

    @Test
    fun `insertActivityIfNew returns minus one for duplicate externalId`() = runBlocking {
        val dao = openRoom().lumaDao()

        val first = dao.insertActivityIfNew(
            TimeActivityEntity(title = "Standup", activityType = "Meeting", durationMinutes = 15, externalId = "Calendar:evt-1")
        )
        val duplicate = dao.insertActivityIfNew(
            TimeActivityEntity(title = "Standup", activityType = "Meeting", durationMinutes = 15, externalId = "Calendar:evt-1")
        )
        assertTrue(first >= 0L)
        assertEquals(-1L, duplicate)
        assertEquals(1, dao.getAllActivities().first().size)
        assertTrue(dao.existsActivityByExternalId("Calendar:evt-1"))
        assertFalse(dao.existsActivityByExternalId("Calendar:evt-2"))
    }

    @Test
    fun `daily pattern upsert keeps one row per dateKey`() = runBlocking {
        val dao = openRoom().lumaDao()

        dao.insertDailyPattern(DailyPatternEntity(dateKey = "2026-09-18", narrativeSynthesis = "first"))
        // Re-deriving the same day must not duplicate or churn the unique row.
        dao.insertDailyPattern(DailyPatternEntity(dateKey = "2026-09-18", narrativeSynthesis = "second"))
        assertEquals(1, dao.getRecentDailyPatterns(100).first().size)

        // Updating a loaded row (real primary key) writes through in place.
        val existing = dao.getDailyPatternByDate("2026-09-18")
        assertNotNull(existing)
        dao.insertDailyPattern(existing!!.copy(narrativeSynthesis = "revised"))
        assertEquals(1, dao.getRecentDailyPatterns(100).first().size)
        assertEquals("revised", dao.getDailyPatternByDate("2026-09-18")!!.narrativeSynthesis)

        // A different day inserts normally.
        dao.insertAllDailyPatterns(
            listOf(DailyPatternEntity(dateKey = "2026-09-19"), DailyPatternEntity(dateKey = "2026-09-20"))
        )
        assertEquals(3, dao.getRecentDailyPatterns(100).first().size)
    }

    @Test
    fun `search escapes LIKE wildcards in expenses and thoughts`() = runBlocking {
        val dao = openRoom().lumaDao()

        dao.insertExpense(ExpenseEntity(amount = 50.0, category = "Food", contextNote = "50% off dinner"))
        dao.insertExpense(ExpenseEntity(amount = 500.0, category = "Travel", contextNote = "500 rupees cab"))
        // "50%" must match the literal percent only, not act as a wildcard.
        assertEquals(1, dao.searchExpenses("50%").first().size)
        assertEquals("50% off dinner", dao.searchExpenses("50%").first().single().contextNote)
        // "_" must match a literal underscore only.
        dao.insertExpense(ExpenseEntity(amount = 1.0, category = "Learning", contextNote = "a_b pattern"))
        dao.insertExpense(ExpenseEntity(amount = 2.0, category = "Learning", contextNote = "axb pattern"))
        assertEquals(1, dao.searchExpenses("a_b").first().size)

        dao.insertThought(com.example.data.model.ThoughtEntity(content = "keep 100% focus"))
        dao.insertThought(com.example.data.model.ThoughtEntity(content = "read 100 books"))
        assertEquals(1, dao.searchThoughts("100%").first().size)
        assertEquals(2, dao.searchThoughts("100").first().size)
    }

    @Test
    fun `clearAllSources empties connected sources`() = runBlocking {
        val dao = openRoom().lumaDao()
        dao.insertAllSources(
            listOf(
                com.example.data.model.ConnectedSourceEntity(
                    sourceId = "calendar", displayName = "Calendar", description = "", isConnected = true
                )
            )
        )
        assertEquals(1, dao.getAllSources().first().size)
        dao.clearAllSources()
        assertEquals(0, dao.getAllSources().first().size)
    }
}
