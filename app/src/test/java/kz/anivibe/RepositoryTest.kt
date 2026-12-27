package kz.anivibe

import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class RepositoryTest {
    private class MemoryDao : LibraryDao {
        val rows = mutableMapOf<String, Shelf>()
        override suspend fun cached(id: String) = rows[id]
        override suspend fun cache(value: Shelf) { rows[value.key] = value }
        override suspend fun trim() {}
        override fun observe() = flowOf(emptyList<Saved>())
        override suspend fun read(id: String): Saved? = null
        override suspend fun save(value: Saved) {}
        override suspend fun remove(value: Saved) {}
    }

    private val dao = MemoryDao()
    private val q = Request("anime")
    private val page = Page(listOf(Entry(7,"Сынақ",null,null,8.0,2020,null,null,
        listOf(Genre(1,"Action")),12,null,null,null,null,"Finished Airing")),Pagination(true))
    private suspend fun seed() = Repository(dao) { page }.load(q,false).last()

    @Test fun loadsAndCaches() = runBlocking {
        val f=seed()
        assertEquals("anime-7",f.result!!.items.single().key)
        assertTrue(f.result.more)
        assertNotNull(dao.cached(q.toString()))
    }
    @Test fun freshCacheAvoidsNetwork() = runBlocking {
        seed()
        val f=Repository(dao) { error("Unexpected network request") }.load(q,false).single()
        assertNull(f.error)
        assertEquals("Сынақ",f.result!!.items.single().name)
    }
    @Test fun expiredCacheSurvivesFailure() = runBlocking {
        seed()
        dao.cache(dao.cached(q.toString())!!.copy(updated=1))
        val states=Repository(dao){throw IOException()}.load(q,false).toList()
        assertTrue(states.first().busy)
        assertEquals(states.first().result,states.last().result)
        assertNotNull(states.last().result)
        assertFalse(states.last().busy)
        assertNotNull(states.last().error)
    }
    @Test fun timeoutWithoutCache() = runBlocking {
        val f=Repository(dao){throw SocketTimeoutException()}.load(q,false).last()
        assertNull(f.result)
        assertEquals("Жауап күту уақыты аяқталды",f.error)
    }
    @Test fun emptySearchIsNotAnError() = runBlocking {
        val f=Repository(dao){Page(emptyList(),null)}.load(q,false).last()
        assertNull(f.error)
        assertTrue(f.result!!.items.isEmpty())
    }
    @Test fun malformedResponsePreservesCache() = runBlocking {
        val original=seed()
        val f=Repository(dao){Page(null,null)}.load(q,true).last()
        assertNotNull(f.error)
        assertEquals(original.result,f.result)
    }
    @Test fun badCacheCanBeReplaced() = runBlocking {
        dao.cache(Shelf(q.toString(),"{}",System.currentTimeMillis()))
        assertEquals(7,seed().result!!.items.single().id)
    }
    @Test fun offlineSearchDoesNotShowDifferentPage() = runBlocking {
        seed()
        val f=Repository(dao){throw IOException()}.load(q.copy(page=2),false).last()
        assertNull(f.result)
        assertNotNull(f.error)
    }
}
