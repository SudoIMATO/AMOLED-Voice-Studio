package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "studio_messages")
data class StudioMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderIndex: Int,
    val type: String,
    val speaker: String,
    val text: String,
    val reaction: String?,
    val audioPath: String?,
    val durationMs: Long,
    val peaksSerialized: String,
)

@Entity(tableName = "speaker_profiles")
data class SpeakerProfileEntity(
    @PrimaryKey val side: String,
    val displayName: String,
    val username: String,
    val avatarPreset: String,
    val avatarImagePath: String?,
    val showStoryRing: Boolean,
    val showAvatarBesideBubbles: Boolean,
)

@Dao
interface StudioDao {
    @Query("SELECT * FROM studio_messages ORDER BY orderIndex ASC, id ASC")
    fun observeMessages(): Flow<List<StudioMessageEntity>>

    @Query("SELECT * FROM studio_messages ORDER BY orderIndex ASC, id ASC")
    suspend fun getMessagesSnapshot(): List<StudioMessageEntity>

    @Query("SELECT COUNT(*) FROM studio_messages")
    suspend fun getMessageCount(): Int

    @Query("SELECT MAX(orderIndex) FROM studio_messages")
    suspend fun getMaxOrderIndex(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: StudioMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(entities: List<StudioMessageEntity>)

    @Query("UPDATE studio_messages SET text = :text WHERE id = :id")
    suspend fun updateMessageText(id: Long, text: String)

    @Query("UPDATE studio_messages SET reaction = :reaction WHERE id = :id")
    suspend fun updateMessageReaction(id: Long, reaction: String?)

    @Query("UPDATE studio_messages SET orderIndex = :orderIndex WHERE id = :id")
    suspend fun updateMessageOrder(id: Long, orderIndex: Int)

    @Query("DELETE FROM studio_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Transaction
    suspend fun swapMessageOrders(firstId: Long, firstNewOrder: Int, secondId: Long, secondNewOrder: Int) {
        updateMessageOrder(firstId, firstNewOrder)
        updateMessageOrder(secondId, secondNewOrder)
    }

    @Query("SELECT * FROM speaker_profiles")
    fun observeProfiles(): Flow<List<SpeakerProfileEntity>>

    @Query("SELECT COUNT(*) FROM speaker_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: SpeakerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfiles(profiles: List<SpeakerProfileEntity>)
}

@Database(
    entities = [StudioMessageEntity::class, SpeakerProfileEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        @Volatile
        private var instance: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "amoled_voice_studio.db",
                ).build().also { instance = it }
            }
        }
    }
}
