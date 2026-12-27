package kz.anivibe

data class Genre(val mal_id:Int,val name:String)
data class Image(val large_image_url:String?,val image_url:String?)
data class Images(val jpg:Image?)
data class DateInfo(val from:String?)
data class Named(val name:String?)
data class Entry(val mal_id:Int,val title:String?,val title_japanese:String?,
    val images:Images?,val score:Double?,val year:Int?,val aired:DateInfo?,val published:DateInfo?,
    val genres:List<Genre>?,val episodes:Int?,val chapters:Int?,val volumes:Int?,
    val studios:List<Named>?,val authors:List<Named>?,val status:String?,val members:Int?=null) {
    fun convert(type:String):Title {
        val picture=images?.jpg
        val origin=(studios?:authors).orEmpty().mapNotNull { it.name }.joinToString()
        val phase=when(status) {
            "Finished Airing","Finished" -> "Аяқталған"
            "Currently Airing","Publishing" -> "Жалғасып жатыр"
            "Not yet aired","Not yet published" -> "Жақында шығады"
            "On Hiatus" -> "Үзілісте"
            else -> "Мәлімет жоқ"
        }
        return Title(mal_id,type,title?:"Атауы жоқ",title_japanese.orEmpty(),
            picture?.large_image_url?:picture?.image_url.orEmpty(),score?:0.0,
            year?.toString()?:(aired?:published)?.from?.take(4).orEmpty(),
            genres.orEmpty().mapNotNull { genreNames[it.name] }.joinToString(),
            episodes?:chapters?:0,origin,phase,volumes?:0)
    }
}
val genreNames = mapOf(
    "Action" to "Қимыл-оқиға","Adventure" to "Шытырман оқиға","Comedy" to "Комедия",
    "Drama" to "Драма","Fantasy" to "Фэнтези","Horror" to "Қорқыныш",
    "Mystery" to "Жұмбақ","Romance" to "Романтика","Sci-Fi" to "Ғылыми фантастика",
    "Slice of Life" to "Күнделікті өмір","Sports" to "Спорт","Supernatural" to "Тылсым күштер",
    "Suspense" to "Шиеленіс","Award Winning" to "Жүлдегерлер","Avant Garde" to "Авангард",
    "Gourmet" to "Аспаздық","Psychological" to "Психология","Detective" to "Детектив",
    "Boys Love" to "Жігіттер махаббаты","Girls Love" to "Қыздар махаббаты",
    "Workplace" to "Жұмыс орны","School" to "Мектеп","Music" to "Музыка",
    "Historical" to "Тарихи","Military" to "Әскери","Space" to "Ғарыш","Time Travel" to "Уақытқа саяхат"
)
data class Page(val data:List<Entry>?,val pagination:Pagination?)
data class Pagination(val has_next_page:Boolean)
data class Genres(val data:List<Genre>?)
data class Request(val type:String,val section:Int=0,val text:String="",val genre:Int=0,
                   val state:Int=0,val popular:Boolean=false,val page:Int=1) {
    fun params()=buildMap<String,String> {
        put("sfw","true")
        put("page",page.toString())
        put("limit","20")
        when(section) {
            1 -> put("filter","bypopularity")
            2 -> put("filter",if(type=="anime") "airing" else "publishing")
            5 -> {
                if(text.isNotBlank()) put("q",text.trim())
                if(genre>0) put("genres",genre.toString())
                if(state>0) put("status",when(state){
                    1 -> if(type=="anime") "airing" else "publishing"
                    2 -> "complete"
                    else -> "upcoming"
                })
                put("order_by",if(popular) "members" else "score")
                put("sort","desc")
            }
        }
    }
    fun route()=when(section){3->"seasons/now";4->"seasons/upcoming";5->type;else->"top/$type"}
}
