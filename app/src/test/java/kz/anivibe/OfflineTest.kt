package kz.anivibe

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class OfflineTest {
    private val offline = Offline { File("src/main/assets/catalog/$it.json").readText() }
    @Test fun bundledListsHaveTitles() {
        for(type in listOf("anime","manga")) {
            for(i in 0..(if(type=="anime") 4 else 2)) {
                val rows=offline.page(Request(type,i))!!.items
                assertEquals(20,rows.size)
                assertTrue(rows.all { it.id>0 && it.name.isNotBlank() })
            }
            assertNull(offline.page(Request(type,page=2)))
        }
    }
    @Test fun offlineFilters() {
        for(type in listOf("anime","manga")) {
            assertTrue(offline.genres(type).any { it.mal_id==1 })
            val rows=offline.page(Request(type,5,genre=1))!!.items
            assertTrue(rows.isNotEmpty())
            assertTrue(rows.all { it.genres.contains(genreNames.getValue("Action")) })
            assertTrue(offline.page(Request(type,5,text=rows.first().name))!!.items.contains(rows.first()))
        }
    }
}
