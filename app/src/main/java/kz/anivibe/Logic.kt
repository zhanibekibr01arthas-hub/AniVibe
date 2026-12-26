package kz.anivibe

import android.app.Application
import androidx.lifecycle.*
import androidx.room.Room
import androidx.room.withTransaction
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.net.SocketTimeoutException
import retrofit2.HttpException

data class ResultPage(val items:List<Title>,val more:Boolean)
data class Feed(val result:ResultPage?=null,val busy:Boolean=true,val error:String?=null)
fun failure(e:Exception)=when(e) {
    is SocketTimeoutException -> "Жауап күту уақыты аяқталды"
    is HttpException -> if(e.code()==429) "Сұраныс тым көп. Біраздан соң қайталаңыз" else "Сервер қатесі"
    is java.io.IOException -> "Желіге қосылу мүмкін болмады"
    else -> "Дерек жүктелмеді"
}
class Repository(private val dao:LibraryDao) {
    private val gson=Gson()
    fun load(q:Request,force:Boolean)=flow {
        val key=q.toString()
        val stored=dao.cached(key)
        val old=stored?.let { runCatching { gson.fromJson(it.payload,ResultPage::class.java) }.getOrNull() }
        if(stored!=null && old!=null && !force && System.currentTimeMillis()-stored.updated < 900000L) {
            emit(Feed(old,false))
            return@flow
        }
        emit(Feed(old))
        val next=try {
            val p=Network.limited { Network.api.page(q.route(),q.params()) }
            val result=ResultPage(p.data.orEmpty().map { it.convert(q.type) },p.pagination?.has_next_page==true)
            dao.cache(Shelf(key,gson.toJson(result),System.currentTimeMillis()))
            dao.trim()
            Feed(result,false)
        } catch(e:CancellationException){ throw e }
          catch(e:Exception){ Feed(old,false,failure(e)) }
        emit(next)
    }.flowOn(Dispatchers.IO)
}
class CatalogVM(app:Application):AndroidViewModel(app) {
    private val db=Room.databaseBuilder(app,LibraryDb::class.java,"anivibe.db").build()
    private val dao=db.dao()
    private val repo=Repository(dao)
    val saved=dao.observe().stateIn(viewModelScope,SharingStarted.Eagerly,emptyList())
    private val _feeds=MutableStateFlow<Map<Request,Feed>>(emptyMap())
    val feeds=_feeds.asStateFlow()
    val genres=MutableStateFlow<Map<String,List<Genre>>>(emptyMap())
    private val jobs=mutableMapOf<Request,Job>()
    private var search:Job?=null
    var selected:Title?=null
    fun fetch(q:Request,force:Boolean=false) {
        if(jobs[q]?.isActive==true) return
        if(!force && feeds.value[q]?.result!=null && feeds.value[q]?.error==null) return
        if(q.section==5) search?.cancel()
        jobs[q]=viewModelScope.launch {
            repo.load(q,force).collect { f ->
                _feeds.update { it+ (q to f) }
            }
        }
        if(q.section==5) search=jobs[q]
    }
    fun categories(type:String)=viewModelScope.launch {
        if(type in genres.value) return@launch
        try {
            val all=Network.limited { Network.api.genres(type) }.data.orEmpty()
            genres.update { it+(type to all.filter { g->g.name in genreNames }) }
        } catch(e:CancellationException){throw e}
          catch(_:Exception){ /* Желі қалпына келгенде қайта сұралады */ }
    }
    fun change(t:Title,delta:Int=0,status:Int?=null,heart:Boolean=false,delete:Boolean=false) {
        viewModelScope.launch {
            db.withTransaction {
                val old=dao.read(t.key)?:Saved(t.key,t)
                if(delete) dao.remove(old) else {
                    val next=advance(old.progress,old.state,t.total,delta,status)
                    dao.save(old.copy(item=t,state=next.state,progress=next.count,
                        favorite=if(heart)!old.favorite else old.favorite,
                        updated=System.currentTimeMillis()))
                }
            }
        }
    }
}
