package kz.anivibe

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryDaoTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    // Сынаққа бөлек файл ашамыз. Пайдаланушының anivibe.db файлындағы деректер өзгермейді.
    private val name = "dao-test-${UUID.randomUUID()}.db"
    private lateinit var db: LibraryDb
    private val dao get() = db.dao()

    private fun open() = Room.databaseBuilder(context, LibraryDb::class.java, name).build()

    @Before
    fun setUp() {
        db = open()
    }

    @After
    fun tearDown() {
        if (::db.isInitialized) db.close()
        context.deleteDatabase(name)
    }

    private fun title(type: String) = Title(
        id = 7, type = type, name = "Сынақ", original = "", poster = "", score = 0.0,
        year = "", genres = "", total = 12, maker = "", status = "", volumes = 0
    )

    // Екі беттің уақыты бірдей болса, кейін жазылған бет қалуы керек.
    @Test
    fun trimRetainsTheLastWriteWhenTimestampsTie() = runBlocking {
        dao.cache(Shelf("first", "[]", 10L))
        dao.cache(Shelf("second", "[]", 10L))
        for (i in 1..79) dao.cache(Shelf("newer-$i", "[]", 10L + i))
        dao.trim()

        assertNull(dao.cached("first"))
        assertEquals(Shelf("second", "[]", 10L), dao.cached("second"))
        for (i in 1..79) {
            assertEquals(Shelf("newer-$i", "[]", 10L + i), dao.cached("newer-$i"))
        }
    }

    // Бетті жаңартқанда, оның соңғы мазмұны сақталуы керек.
    @Test
    fun refreshingAnExistingPageKeepsItsNewPayload() = runBlocking {
        for (i in 1..80) dao.cache(Shelf("page-$i", "[]", i.toLong()))
        dao.cache(Shelf("page-1", "[1]", 100L))
        dao.trim()
        assertEquals(Shelf("page-2", "[]", 2L), dao.cached("page-2"))

        dao.cache(Shelf("page-81", "[]", 81L))
        dao.trim()
        assertEquals(Shelf("page-1", "[1]", 100L), dao.cached("page-1"))
        assertNull(dao.cached("page-2"))
        assertEquals(Shelf("page-81", "[]", 81L), dao.cached("page-81"))
    }

    // Дерекқорды қайта ашқанда, серия саны мен таңдаулы белгісі сақталуы керек.
    @Test
    fun updatedProgressAndFavoriteSurviveReopeningTheDatabase() = runBlocking {
        val item = title("anime")
        val initial = Saved(item.key, item, progress = 2, updated = 1L)
        val changed = initial.copy(progress = 5, state = 0, favorite = true, updated = 2L)
        dao.save(initial)
        dao.save(changed)
        db.close()
        db = open()

        assertEquals(changed, dao.read(item.key))
        assertEquals(listOf(changed), dao.observe().first())
    }

    // Анимені өшіргенде, нөмірі бірдей манганың деректері сақталуы керек.
    @Test
    fun trimmingAndRemovingAnAnimePreserveMangaWithTheSameId() = runBlocking {
        val anime = title("anime").let { Saved(it.key, it, progress = 3) }
        val manga = title("manga").let { Saved(it.key, it, progress = 9) }
        dao.save(anime)
        dao.save(manga)
        dao.cache(Shelf(anime.key, "[]", 0L))
        for (i in 1..80) dao.cache(Shelf("page-$i", "[]", i.toLong()))
        dao.trim()

        assertNull(dao.cached(anime.key))
        assertEquals(anime, dao.read(anime.key))
        dao.remove(anime)
        assertNull(dao.read(anime.key))
        assertEquals(manga, dao.read(manga.key))
        assertEquals(listOf(manga.key), dao.history(50).first().map { it.titleKey })
    }
    // Тарихқа тек серия немесе тарау санының өзгерісі жазылады.
    @Test
    fun historySkipsFavoriteAndStatusButRecordsCorrections() = runBlocking {
        val anime = title("anime")
        val saved = Saved(anime.key, anime, updated = 10L)
        dao.save(saved)
        dao.save(saved.copy(favorite = true, state = 0))
        assertEquals(emptyList<HistoryRow>(), dao.history(50).first())

        // Уақыты бірдей болса да, өзгерістердің реті сақталуы керек.
        dao.save(saved.copy(progress = 3))
        dao.save(saved.copy(progress = 4))
        dao.save(saved.copy(progress = 4, favorite = true))
        dao.save(saved.copy(progress = 3))
        db.close()
        db = open()
        val changes = dao.history(50).first()
        assertEquals(listOf(4 to 3, 3 to 4, 0 to 3), changes.map { it.fromProgress to it.toProgress })
        assertEquals(changes.take(1), dao.history(1).first())
        assertEquals(anime.name, changes.first().name)
    }

    // Әр шығарманы бір рет санаймыз. Сериялар мен тарауларды бөлек есептейміз.
    @Test
    fun statisticsCountEachTitleOnceAndSeparateEpisodesFromChapters() = runBlocking {
        assertEquals(emptyList<LibraryStats>(), dao.statistics().first())
        val a = title("anime")
        val b = a.copy(id = 8)
        val m = title("manga")
        dao.save(Saved(a.key, a, progress = 3, state = 0))
        dao.save(Saved(a.key, a, progress = 4, state = 0, favorite = true))
        dao.save(Saved(b.key, b))
        dao.save(Saved(m.key, m, progress = 12, state = 1))
        assertEquals(listOf(
            LibraryStats("anime", 2, 1, 0, 1, 1, 4),
            LibraryStats("manga", 1, 0, 1, 0, 0, 12)
        ), dao.statistics().first())
    }

    // Қате болса, жаңа сан да, тарихтағы жаңа жазба да сақталмауы керек.
    @Test
    fun cancelledChangeRollsBackProgressAndItsHistory() = runBlocking {
        val a = title("anime")
        val initial = Saved(a.key, a)
        dao.save(initial)
        // Тексеру үшін ViewModel ашқан транзакцияда әдейі қате туғызамыз.
        val failure = runCatching {
            db.withTransaction {
                dao.save(initial.copy(progress = 1))
                error("Транзакцияны кері қайтару сынағы")
            }
        }.exceptionOrNull()
        assertEquals("Транзакцияны кері қайтару сынағы", failure?.message)
        assertEquals(initial, dao.read(a.key))
        assertEquals(emptyList<HistoryRow>(), dao.history(50).first())
    }

    // Ерте 1-нұсқада Shelf кестесі болмауы мүмкін.
    private fun createLegacyV1(withShelf: Boolean) {
        db.close()
        context.deleteDatabase(name)
        // Бұрынғы құрылыммен файл жасап, оны дерекқордың жаңа нұсқасында ашамыз.
        val old = context.openOrCreateDatabase(name, android.content.Context.MODE_PRIVATE, null)
        try {
            if (withShelf) {
                old.execSQL("CREATE TABLE Shelf (`key` TEXT NOT NULL PRIMARY KEY, payload TEXT NOT NULL, updated INTEGER NOT NULL)")
                old.execSQL("INSERT INTO Shelf VALUES ('top', '[]', 11)")
            }
            old.execSQL("""CREATE TABLE Saved (
                `key` TEXT NOT NULL PRIMARY KEY, progress INTEGER NOT NULL, state INTEGER NOT NULL,
                favorite INTEGER NOT NULL, updated INTEGER NOT NULL, id INTEGER NOT NULL,
                type TEXT NOT NULL, name TEXT NOT NULL, original TEXT NOT NULL,
                poster TEXT NOT NULL, score REAL NOT NULL, year TEXT NOT NULL, genres TEXT NOT NULL,
                total INTEGER NOT NULL, maker TEXT NOT NULL, status TEXT NOT NULL, volumes INTEGER NOT NULL
            )""")
            old.execSQL("INSERT INTO Saved VALUES ('anime-7',3,0,1,10,7,'anime','Сынақ','','',0.0,'','',12,'','',0)")
            old.version = 1
        } finally {
            old.close()
        }
        db = open()
    }

    // Нұсқаны жаңартқанда, жинақ пен кэш сақталып, тарих бос болуы керек.
    @Test
    fun migrationFromV1KeepsSavedAndShelfWithoutInventingHistory() = runBlocking {
        createLegacyV1(withShelf = true)
        val a = title("anime")
        val saved = Saved(a.key, a, 3, 0, true, 10L)
        assertEquals(saved, dao.read(a.key))
        assertEquals(Shelf("top", "[]", 11L), dao.cached("top"))
        assertEquals(emptyList<HistoryRow>(), dao.history(50).first())
        dao.save(saved.copy(progress = 4))
        assertEquals(3, dao.history(1).first().single().fromProgress)
    }

    @Test
    fun migrationFromLegacyV1WithoutShelfCreatesItAndKeepsProgress() = runBlocking {
        createLegacyV1(withShelf = false)
        val a = title("anime")
        val saved = Saved(a.key, a, 3, 0, true, 10L)
        assertEquals(saved, dao.read(a.key))
        assertNull(dao.cached("top"))
        assertEquals(emptyList<HistoryRow>(), dao.history(50).first())
        dao.cache(Shelf("top", "[]", 11L))
        assertEquals(Shelf("top", "[]", 11L), dao.cached("top"))
        dao.save(saved.copy(progress = 4))
        assertEquals(4, dao.read(a.key)?.progress)
        assertEquals(3, dao.history(1).first().single().fromProgress)
        db.close()
        db = open()
        assertEquals(4, dao.read(a.key)?.progress)
        assertEquals(true, dao.read(a.key)?.favorite)
        assertEquals(Shelf("top", "[]", 11L), dao.cached("top"))
    }

    @Test fun cachedRatingsAndProgressAfterReopen() = runBlocking {
        val requests = listOf(Request("anime"),Request("manga"),Request("anime",5,genre=1))
        val source = Repository(dao) { q ->
            val file = if (q.section == 5) q.type else "top_" + q.type
            context.assets.open("catalog/$file.json").bufferedReader().use {
                com.google.gson.Gson().fromJson(it,Page::class.java)
            }
        }
        val pages = requests.map { source.load(it,true).last().result!! }
        val t = pages.first().items.first()
        dao.save(Saved(t.key,t,1))
        db.close()
        db = open()
        val disconnected = Repository(dao) { throw java.io.IOException() }
        requests.forEachIndexed { i,q ->
            val result = disconnected.load(q,true).last()
            assertEquals(pages[i],result.result)
            assertEquals(true,result.error != null)
        }
        assertEquals(1,dao.read(t.key)?.progress)
    }
}
