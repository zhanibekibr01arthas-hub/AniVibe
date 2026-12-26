package kz.anivibe

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// Shelf хранит ответы каталога. Одной странице запроса соответствует один ключ.
@Entity
data class Shelf(@PrimaryKey val key: String, val payload: String, val updated: Long)

// Saved хранит текущее состояние каждой работы в личной коллекции.
@Entity
data class Saved(
    @PrimaryKey val key: String, // Например, anime-7 и manga-7 — разные записи.
    @Embedded val item: Title, // Room положит поля Title в эту же таблицу.
    val progress: Int = 0,
    val state: Int = 2, // 0 — в процессе, 1 — завершено, 2 — в планах.
    val favorite: Boolean = false,
    val updated: Long = System.currentTimeMillis()
)

// Каждое изменение прогресса — отдельная строка. Например, с 3 серий до 4.
@Entity(
    foreignKeys = [ForeignKey(
        entity = Saved::class,
        parentColumns = ["key"],
        childColumns = ["titleKey"],
        onDelete = ForeignKey.CASCADE // При удалении тайтла удаляется только его история.
    )],
    indices = [Index(value = ["titleKey"])] // Помогает быстро найти события по ключу.
)
data class ProgressHistory(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val titleKey: String,
    val fromProgress: Int,
    val toProgress: Int,
    val recordedAt: Long
)

// Две модели для экрана ниже — результаты запросов. Отдельных таблиц для них нет.
data class HistoryRow(
    val eventId: Long,
    val titleKey: String,
    val name: String,
    val type: String,
    val fromProgress: Int,
    val toProgress: Int,
    val recordedAt: Long
)

data class LibraryStats(
    val type: String,
    val titles: Long,
    val favorites: Long,
    val completed: Long,
    val inProgress: Long,
    val planned: Long,
    val units: Long
)

// Сохраняем методы, которые уже вызывает код команды.
interface LibraryDao {
    fun observe(): Flow<List<Saved>>
    suspend fun read(id: String): Saved?
    suspend fun save(value: Saved)
    suspend fun remove(value: Saved)
    suspend fun cached(id: String): Shelf?
    suspend fun cache(value: Shelf)
    suspend fun trim()
}

@Dao
abstract class RoomLibraryDao : LibraryDao {
    // Flow сообщает экрану об изменениях в коллекции.
    @Query("SELECT * FROM Saved ORDER BY updated DESC, `key` ASC")
    abstract override fun observe(): Flow<List<Saved>>

    @Query("SELECT * FROM Saved WHERE `key` = :id")
    abstract override suspend fun read(id: String): Saved?

    @Query("SELECT progress FROM Saved WHERE `key` = :id")
    protected abstract suspend fun previousProgress(id: String): Int?

    // Upsert добавляет новую запись или обновляет старую без потери истории.
    @Upsert
    protected abstract suspend fun putSaved(value: Saved)

    @Insert
    protected abstract suspend fun logChange(event: ProgressHistory)

    // Запись прогресса и события проходит целиком. При ошибке обе правки отменяются.
    @Transaction
    override suspend fun save(value: Saved) {
        val before = previousProgress(value.key) ?: 0 // У нового тайтла прогресс начинается с нуля.
        putSaved(value)
        // Нажатие на сердечко без изменения счётчика в историю не попадёт.
        if (before != value.progress) {
            logChange(ProgressHistory(
                titleKey = value.key,
                fromProgress = before,
                toProgress = value.progress,
                recordedAt = value.updated
            ))
        }
    }

    @Delete
    abstract override suspend fun remove(value: Saved)

    // JOIN берёт название из Saved. Сначала показываем самые новые события.
    @Query("""
        SELECT h.eventId, h.titleKey, s.name, s.type,
               h.fromProgress, h.toProgress, h.recordedAt
        FROM ProgressHistory AS h JOIN Saved AS s ON s.`key` = h.titleKey
        ORDER BY h.eventId DESC LIMIT :limit
    """)
    abstract fun history(limit: Int): Flow<List<HistoryRow>>

    // Считаем по Saved отдельно для аниме и манги. После 3 → 4 итог равен 4.
    @Query("""
        SELECT type, COUNT(*) AS titles,
               SUM(CASE WHEN favorite = 1 THEN 1 ELSE 0 END) AS favorites,
               SUM(CASE WHEN state = 1 THEN 1 ELSE 0 END) AS completed,
               SUM(CASE WHEN state = 0 THEN 1 ELSE 0 END) AS inProgress,
               SUM(CASE WHEN state = 2 THEN 1 ELSE 0 END) AS planned,
               SUM(progress) AS units
        FROM Saved GROUP BY type ORDER BY type
    """)
    abstract fun statistics(): Flow<List<LibraryStats>>

    @Query("SELECT * FROM Shelf WHERE `key` = :id")
    abstract override suspend fun cached(id: String): Shelf?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract override suspend fun cache(value: Shelf)

    // Оставляем 80 страниц. При равном времени выше стоит последняя вставленная строка.
    @Query("""
        DELETE FROM Shelf WHERE `key` NOT IN (
            SELECT `key` FROM Shelf ORDER BY updated DESC, rowid DESC LIMIT 80
        )
    """)
    abstract override suspend fun trim()
}

// Room добавит новую таблицу при обновлении с версии 1. Старые события не восстанавливаем.
@Database(
    entities = [Shelf::class, Saved::class, ProgressHistory::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)]
)
abstract class LibraryDb : RoomDatabase() {
    abstract fun dao(): RoomLibraryDao
}
