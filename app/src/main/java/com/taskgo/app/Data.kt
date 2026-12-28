package com.taskgo.app

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

val KEY: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@Entity
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String,
    val due: String,
    val priority: Int,
    val category: String,
    val done: Boolean = false,
    val created: Long = System.currentTimeMillis(),
    val repeat: Int = 0, // 0 none, -1 monthly, otherwise every N days
    val snooze: String = "",
    val notified: String = ""
)

val Task.next: String get() = snooze.ifEmpty { due }

fun Task.show(h24: Boolean): String = LocalDateTime.parse(due, KEY)
    .format(DateTimeFormatter.ofPattern(if (h24) "d MMM yyyy, HH:mm" else "d MMM yyyy, h:mm a"))

@Dao
interface TaskDao {
    @Query("SELECT * FROM Task") fun all(): Flow<List<Task>>
    @Query("SELECT * FROM Task") suspend fun list(): List<Task>
    @Query("SELECT * FROM Task WHERE id = :id") suspend fun get(id: Long): Task?
    @Upsert suspend fun save(task: Task): Long
    @Delete suspend fun delete(task: Task)
}

private val upgrade = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Task ADD COLUMN repeat INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE Task ADD COLUMN snooze TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE Task ADD COLUMN notified TEXT NOT NULL DEFAULT ''")
    }
}

@Database(entities = [Task::class], version = 2, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun tasks(): TaskDao
    companion object {
        @Volatile private var db: Db? = null
        fun get(c: Context): Db = db ?: synchronized(this) {
            db ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "taskgo.db")
                .addMigrations(upgrade).build().also { db = it }
        }
    }
}

val Context.store by preferencesDataStore("settings")
