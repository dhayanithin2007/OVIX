package com.vexoriant.ovix

import android.content.Context
import androidx.room.*

@Entity(tableName = "conversation_memory")
data class MemoryEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val role: String, val content: String, val createdAt: Long = System.currentTimeMillis())

@Dao
interface MemoryDao {
    @Insert suspend fun add(entry: MemoryEntry)
    @Query("SELECT * FROM conversation_memory ORDER BY createdAt DESC LIMIT 80") suspend fun recent(): List<MemoryEntry>
    @Query("DELETE FROM conversation_memory") suspend fun clear()
}

@Database(entities = [MemoryEntry::class], version = 1, exportSchema = false)
abstract class OvixDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    companion object {
        @Volatile private var INSTANCE: OvixDatabase? = null
        fun get(context: Context): OvixDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, OvixDatabase::class.java, "ovix-memory.db").build().also { INSTANCE = it }
        }
    }
}
