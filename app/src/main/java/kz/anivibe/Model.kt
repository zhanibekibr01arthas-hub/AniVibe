package kz.anivibe

data class Title(
    val id:Int, val type:String, val name:String, val original:String,
    val poster:String, val score:Double, val year:String, val genres:String,
    val total:Int, val maker:String, val status:String, val volumes:Int
)
val Title.key get() = "$type-$id"
val Title.unit get() = if(type=="anime") "серия" else "тарау"
val animeStates = listOf("Көріп жүрмін","Көріп болдым","Кейін көремін")
val mangaStates = listOf("Оқып жүрмін","Оқып болдым","Кейін оқимын")
fun states(type:String) = if(type=="anime") animeStates else mangaStates
fun bounded(n:Int,total:Int) = n.coerceIn(0, if(total>0) total else Int.MAX_VALUE)
