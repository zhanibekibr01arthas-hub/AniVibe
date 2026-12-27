package kz.anivibe

import android.app.Application
import androidx.lifecycle.*
import androidx.room.Room
import androidx.room.withTransaction
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

import retrofit2.HttpException

data class ResultPage(val items:List<Title>,val more:Boolean)
data class Feed(val result:ResultPage?=null,val busy:Boolean=true,val error:String?=null)
fun failure(e:Exception)=when(e) {
    is java.io.InterruptedIOException -> "Жауап күту уақыты аяқталды"
    is HttpException -> if(e.code()==429) "Сұраныс тым көп. Біраздан соң қайталаңыз" else "Сервер қатесі"
    is java.io.IOException -> "Желіге қосылу мүмкін болмады"
    else -> "Дерек жүктелмеді"
}
class Repository(
    private val dao: LibraryDao,
    private val offline: Offline? = null,
    private val fetchPage: suspend (Request) -> Page = { q ->
        Network.limited { Network.api.page(q.route(), q.params()) }
    }
) {
    private val gson=Gson()
    fun load(q:Request,force:Boolean)=flow {
        val key=q.toString()
        val stored=dao.cached(key)
        val old=stored?.let { runCatching {
            gson.fromJson(it.payload,ResultPage::class.java).also { page ->
                requireNotNull(page.items)
                page.items.forEach { t -> require(t.id > 0 && t.type == q.type && t.name.isNotBlank()) }
            }
        }.getOrNull() }
        if(stored!=null && old!=null && !force && System.currentTimeMillis()-stored.updated < 900000L) {
            emit(Feed(old,false))
            return@flow
        }
        emit(Feed(old))
        val next=try {
            val p=fetchPage(q)
            if (p.data == null) throw com.google.gson.JsonParseException("Missing data")
            val result=ResultPage(p.data.orEmpty().map { it.convert(q.type) },p.pagination?.has_next_page==true)
            dao.cache(Shelf(key,gson.toJson(result),System.currentTimeMillis()))
            dao.trim()
            Feed(result,false)
        } catch(e:CancellationException){ throw e }
          catch(e:Exception){
              val backup = if (old == null) runCatching { offline?.page(q) }.getOrNull() else null
              val hint = when {
                  old != null -> ". Сақталған бет көрсетілді"
                  backup == null -> ""
                  backup.items.isEmpty() -> ". Офлайн тізімде нәтиже жоқ"
                  else -> ". Офлайн тізім • 27.12.2026"
              }
              Feed(old ?: backup,false,failure(e) + hint)
          }
        emit(next)
    }.flowOn(Dispatchers.IO)
}
class CatalogVM(app:Application):AndroidViewModel(app) {
    private val db=LibraryStore.get(app)
    private val dao=db.dao()
    private val offline = Offline { name ->
        app.assets.open("catalog/$name.json").bufferedReader().use { it.readText() }
    }
    private val repo=Repository(dao,offline)
    val saved=dao.observe().stateIn(viewModelScope,SharingStarted.Eagerly,emptyList())
    // Жинақ өзгерсе, Room осы деректерді автоматты түрде жаңартады.
    val libraryStats = dao.statistics()
    val recentHistory = dao.history(limit = 50)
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
    private val genreCache = app.getSharedPreferences("catalog-genres",0)
    private val categoryJobs = mutableSetOf<String>()
    fun categories(type:String)=viewModelScope.launch {
        if (type in genres.value || !categoryJobs.add(type)) return@launch
        val key = BuildConfig.API_URL + type
        val gson = Gson()
        val cached = runCatching {
            gson.fromJson(genreCache.getString(key,null), Genres::class.java)
                ?.data.orEmpty().filter { it.mal_id > 0 && it.name in genreNames }
        }.getOrDefault(emptyList())
        val initial = cached.ifEmpty { withContext(Dispatchers.IO) { offline.genres(type) } }
        genres.update { it + (type to initial) }
        try {
            val all = Network.limited { Network.api.genres(type) }.data.orEmpty()
                .filter { it.mal_id > 0 && it.name in genreNames }
            if (all.isNotEmpty()) {
                genres.update { it + (type to all) }
                genreCache.edit().putString(key,gson.toJson(Genres(all))).apply()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Кэш сақталады. Бос болса, экранда қайталау батырмасы көрінеді.
        } finally {
            categoryJobs.remove(type)
        }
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


// Бір процесс ішінде барлық экран ортақ Room данасын қолданады.
private object LibraryStore {
    @Volatile private var instance: LibraryDb? = null
    fun get(app: Application): LibraryDb = instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(app, LibraryDb::class.java, "anivibe.db")
            .build().also { instance = it }
    }
}
