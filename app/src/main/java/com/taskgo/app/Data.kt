package com.taskgo.app

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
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
    val created: Long = System.currentTimeMillis()
)

fun Task.show(h24: Boolean): String = LocalDateTime.parse(due, KEY)
    .format(DateTimeFormatter.ofPattern(if (h24) "d MMM yyyy, HH:mm" else "d MMM yyyy, h:mm a"))

@Dao
interface TaskDao {
    @Query("SELECT * FROM Task") fun all(): Flow<List<Task>>
    @Upsert suspend fun save(task: Task)
    @Delete suspend fun delete(task: Task)
}

@Database(entities = [Task::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun tasks(): TaskDao
    companion object {
        @Volatile private var db: Db? = null
        fun get(c: Context): Db = db ?: synchronized(this) {
            db ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "taskgo.db")
                .build().also { db = it }
        }
    }
}

val Context.store by preferencesDataStore("settings")
