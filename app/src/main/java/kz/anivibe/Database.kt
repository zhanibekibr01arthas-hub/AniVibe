package kz.anivibe

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Shelf(@PrimaryKey val key:String, val payload:String, val updated:Long)
@Entity
data class Saved(@PrimaryKey val key:String, @Embedded val item:Title,
                 val progress:Int=0, val state:Int=2, val favorite:Boolean=false,
                 val updated:Long=System.currentTimeMillis())

@Dao
interface LibraryDao {
    @Query("SELECT * FROM Saved ORDER BY updated DESC")
    fun observe():Flow<List<Saved>>
    @Query("SELECT * FROM Saved WHERE `key`=:id")
    suspend fun read(id:String):Saved?
    @Insert(onConflict=OnConflictStrategy.REPLACE)
    suspend fun save(value:Saved)
    @Delete suspend fun remove(value:Saved)
    @Query("SELECT * FROM Shelf WHERE `key`=:id")
    suspend fun cached(id:String):Shelf?
    @Insert(onConflict=OnConflictStrategy.REPLACE)
    suspend fun cache(value:Shelf)
    @Query("DELETE FROM Shelf WHERE `key` NOT IN (SELECT `key` FROM Shelf ORDER BY updated DESC LIMIT 80)")
    suspend fun trim()
}
@Database(entities=[Shelf::class,Saved::class],version=1,exportSchema=false)
abstract class LibraryDb:RoomDatabase() { abstract fun dao():LibraryDao }
