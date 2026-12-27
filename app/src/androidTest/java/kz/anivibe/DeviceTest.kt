package kz.anivibe

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class DeviceTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun profileAndCollection(){
        ui.onNodeWithText("Профиль").performClick()
        ui.onNodeWithText("Есімді өзгерту").assertIsDisplayed()
        ui.onNodeWithText("Жинағым").performClick()
        ui.onNodeWithText("Таңдаулылар").assertIsDisplayed()
    }
    @Test fun independentProgress() {
        val db=Room.inMemoryDatabaseBuilder(ui.activity,LibraryDb::class.java).build()
        try {
            runBlocking {
                val a=Title(7,"anime","A","","",0.0,"","",12,"","",0)
                val b=a.copy(type="manga")
                val dao=db.dao()
                dao.save(Saved(a.key,a,3))
                dao.save(Saved(b.key,b,9))
                dao.cache(Shelf("top","[]",0))
                assertEquals(3,dao.read(a.key)?.progress)
                dao.remove(dao.read(a.key)!!)
                assertNull(dao.read(a.key))
                assertEquals(9,dao.read(b.key)?.progress)
            }
        } finally { db.close() }
    }
}
