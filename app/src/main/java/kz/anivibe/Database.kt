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
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

// Shelf каталогтан келген жауаптарды сақтайды. Әр беттің өз кілті бар.
@Entity
data class Shelf(@PrimaryKey val key: String, val payload: String, val updated: Long)

// Saved кестесінде жинақтағы әр шығарманың қазіргі күйі сақталады.
@Entity
data class Saved(
    @PrimaryKey val key: String, // Мысалы, anime-7 мен manga-7 екі бөлек жазба болады.
    @Embedded val item: Title, // Room осы кестеге Title өрістерін де қосады.
    val progress: Int = 0,
    val state: Int = 2, // 0 — көріп не оқып жүрмін, 1 — аяқтадым, 2 — жоспарымда бар.
    val favorite: Boolean = false,
    val updated: Long = System.currentTimeMillis()
)

// Серия не тарау саны өзгерген сайын жаңа жол қосылады. Мысалы, 3 → 4.
@Entity(
    foreignKeys = [ForeignKey(
        entity = Saved::class,
        parentColumns = ["key"],
        childColumns = ["titleKey"],
        onDelete = ForeignKey.CASCADE // Шығарманы өшіргенде тек соның тарихы өшеді.
    )],
    indices = [Index(value = ["titleKey"])] // Индекс өзгерістерді кілт арқылы тез табуға көмектеседі.
)
data class ProgressHistory(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val titleKey: String,
    val fromProgress: Int,
    val toProgress: Int,
    val recordedAt: Long
)

// Төмендегі екі класс сұраныс нәтижесін экранға шығаруға арналған. Оларға бөлек кесте қажет емес.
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

// Команда қолданып жүрген әдістердің атауы мен параметрлерін сақтадық.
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
    // Жинақ өзгергенде Flow жаңарған тізімді экранға жібереді.
    @Query("SELECT * FROM Saved ORDER BY updated DESC, `key` ASC")
    abstract override fun observe(): Flow<List<Saved>>

    @Query("SELECT * FROM Saved WHERE `key` = :id")
    abstract override suspend fun read(id: String): Saved?

    @Query("SELECT progress FROM Saved WHERE `key` = :id")
    protected abstract suspend fun previousProgress(id: String): Int?

    // Upsert жаңа жазба қосады немесе бұрынғы жазбаны тарихын сақтай отырып жаңартады.
    @Upsert
    protected abstract suspend fun putSaved(value: Saved)

    @Insert
    protected abstract suspend fun logChange(event: ProgressHistory)

    // Сан мен оның өзгеру тарихын бірге сақтаймыз. Қате болса, екі өзгеріс те кері қайтарылады.
    @Transaction
    override suspend fun save(value: Saved) {
        val before = previousProgress(value.key) ?: 0 // Жаңа шығарма үшін бастапқы сан нөлге тең.
        putSaved(value)
        // Тек жүрекшені бассақ, серия не тарау саны өзгермейді, сондықтан тарихқа жазба қосылмайды.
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

    // JOIN арқылы шығарма атауын Saved кестесінен аламыз. Соңғы өзгеріс бірінші көрсетіледі.
    @Query("""
        SELECT h.eventId, h.titleKey, s.name, s.type,
               h.fromProgress, h.toProgress, h.recordedAt
        FROM ProgressHistory AS h JOIN Saved AS s ON s.`key` = h.titleKey
        ORDER BY h.eventId DESC LIMIT :limit
    """)
    abstract fun history(limit: Int): Flow<List<HistoryRow>>

    // Аниме мен манганы бөлек есептейміз. Серия саны 3-тен 4-ке өссе, қорытындыда 4 болады.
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

    // Соңғы 80 бетті қалдырамыз. Уақыты бірдей болса, кейін жазылған бетке басымдық береміз.
    @Query("""
        DELETE FROM Shelf WHERE `key` NOT IN (
            SELECT `key` FROM Shelf ORDER BY updated DESC, rowid DESC LIMIT 80
        )
    """)
    abstract override suspend fun trim()
}

// Кейбір ерте 1-нұсқа дерекқорларында Shelf әлі болмаған.
// Бар кэшті немесе Saved жазбаларын өшірмей, жетіспейтін кестені қосамыз.
class EnsureLegacyShelf : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `Shelf` (
                `key` TEXT NOT NULL,
                `payload` TEXT NOT NULL,
                `updated` INTEGER NOT NULL,
                PRIMARY KEY(`key`)
            )
        """.trimIndent())
    }
}

// 1-нұсқадан 2-нұсқаға өткенде Room жаңа кесте қосады. Бұрынғы өзгерістердің тарихы бос болады.
@Database(
    entities = [Shelf::class, Saved::class, ProgressHistory::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = EnsureLegacyShelf::class)]
)
abstract class LibraryDb : RoomDatabase() {
    abstract fun dao(): RoomLibraryDao
}
