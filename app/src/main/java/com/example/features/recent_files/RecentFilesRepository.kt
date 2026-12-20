package com.example.features.recent_files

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

@Entity(tableName = "recent_pdfs")
data class RecentPdfEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val pageSizeLabel: String,
    val qualityLabel: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface RecentPdfDao {
    @Query("SELECT * FROM recent_pdfs ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<RecentPdfEntity>>

    @Query("SELECT * FROM recent_pdfs ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<RecentPdfEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecentPdfEntity): Long

    @Query("DELETE FROM recent_pdfs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recent_pdfs WHERE filePath = :filePath")
    suspend fun deleteByPath(filePath: String)
}

@Database(entities = [RecentPdfEntity::class], version = 1, exportSchema = false)
abstract class MyPdfDatabase : RoomDatabase() {
    abstract fun recentPdfDao(): RecentPdfDao

    companion object {
        @Volatile
        private var INSTANCE: MyPdfDatabase? = null

        fun getInstance(context: Context): MyPdfDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyPdfDatabase::class.java,
                    "mypdf_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}

class RecentFilesRepository(private val dao: RecentPdfDao) {

    /**
     * Reactive stream of recent conversions filtered so that only files that
     * physically exist on disk with non-zero size are displayed.
     */
    val recentFilesFlow: Flow<List<RecentPdfEntity>> = dao.observeAll().map { list ->
        list.filter { item ->
            val file = File(item.filePath)
            file.exists() && file.isFile && file.length() > 0L
        }
    }

    suspend fun recordSavedPdf(
        file: File,
        pageCount: Int,
        pageSizeLabel: String,
        qualityLabel: String
    ): RecentPdfEntity = withContext(Dispatchers.IO) {
        dao.deleteByPath(file.absolutePath)
        val entity = RecentPdfEntity(
            fileName = file.name,
            filePath = file.absolutePath,
            fileSizeBytes = file.length(),
            pageCount = pageCount,
            pageSizeLabel = pageSizeLabel,
            qualityLabel = qualityLabel,
            createdAtMillis = System.currentTimeMillis()
        )
        val id = dao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun deleteRecentPdf(item: RecentPdfEntity) = withContext(Dispatchers.IO) {
        val file = File(item.filePath)
        if (file.exists()) {
            file.delete()
        }
        dao.deleteById(item.id)
    }

    suspend fun pruneMissingFiles() = withContext(Dispatchers.IO) {
        val all = dao.getAllOnce()
        for (item in all) {
            val file = File(item.filePath)
            if (!file.exists() || file.length() <= 0L) {
                dao.deleteById(item.id)
            }
        }
    }
}
