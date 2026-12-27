package kz.anivibe

import com.google.gson.Gson

// Network cache always wins. Never write bundled pages to Shelf.
class Offline(private val read: (String) -> String) {
    private val gson = Gson()
    fun genres(type: String) = gson.fromJson(read("genres_$type"), Genres::class.java)
        .data.orEmpty().filter { it.name in genreNames }

    fun page(q: Request): ResultPage? {
        if (q.page != 1) return null
        val type = q.type
        val keys = listOf("top_$type", "${type}_bypopularity",
            if (type == "anime") "anime_airing" else "manga_publishing") +
            if (type == "anime") listOf("seasons_now","seasons_upcoming") else emptyList()
        fun entries(key: String) = gson.fromJson(read(key),Page::class.java).data.orEmpty()
        val rows = if (q.section == 5) {
            val matches = (keys + type).flatMap(::entries).distinctBy { it.mal_id }.filter { e ->
                (q.genre == 0 || e.genres.orEmpty().any { it.mal_id == q.genre }) &&
                (q.text.isBlank() || listOfNotNull(e.title,e.title_japanese).any { it.contains(q.text.trim(),true) }) &&
                when(q.state) {
                    1 -> e.status in listOf("Currently Airing","Publishing")
                    2 -> e.status in listOf("Finished Airing","Finished")
                    3 -> e.status in listOf("Not yet aired","Not yet published")
                    else -> true
                }
            }
            if (q.popular) matches.sortedByDescending { it.members } else matches.sortedByDescending { it.score }
        } else entries(keys.getOrNull(q.section) ?: return null)
        return ResultPage(rows.map { it.convert(type) },false)
    }
}
