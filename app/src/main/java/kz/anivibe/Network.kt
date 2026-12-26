package kz.anivibe

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay

interface Jikan {
    @GET("{route}") suspend fun page(@Path(value="route",encoded=true) route:String,
        @QueryMap filters:Map<String,String>):Page
    @GET("genres/{type}") suspend fun genres(@Path("type") type:String):Genres
}
object Network {
    val api=Retrofit.Builder().baseUrl("https://api.jikan.moe/v4/")
        .client(OkHttpClient.Builder().callTimeout(12,TimeUnit.SECONDS).build())
        .addConverterFactory(GsonConverterFactory.create()).build().create(Jikan::class.java)
    private val lock=Mutex()
    private var last=0L
    suspend fun <T> limited(block:suspend ()->T):T=lock.withLock {
        delay((last+550-System.currentTimeMillis()).coerceIn(0,550))
        last=System.currentTimeMillis()
        block()
    }
}
