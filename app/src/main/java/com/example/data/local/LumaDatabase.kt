package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
    version = 2,
    exportSchema = false
)
abstract class LumaDatabase : RoomDatabase() {

    abstract fun lumaDao(): LumaDao

    companion object {
        @Volatile
        private var INSTANCE: LumaDatabase? = null

        fun getInstance(context: Context): LumaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LumaDatabase::class.java,
                    "luma_personal_os.db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed initial authentic dataset
                        CoroutineScope(Dispatchers.IO).launch {
                            getInstance(context).let { lumaDb ->
                                InitialDataSeeder.seedInitialData(lumaDb.lumaDao())
                            }
                        }
                    }
                }).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
