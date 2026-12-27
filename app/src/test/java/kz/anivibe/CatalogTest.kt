package kz.anivibe
import org.junit.Assert.*
import org.junit.Test
class CatalogTest {
    @Test fun manga(){assertEquals("publishing",Request("manga",2).params()["filter"])}
    @Test fun upcoming(){assertEquals("seasons/upcoming",Request("anime",4).route())}
    @Test fun search(){
        val p=Request("anime",5,"  Sky ",4,2,true,3).params()
        assertEquals("Sky",p["q"])
        assertEquals("4",p["genres"])
        assertEquals("members",p["order_by"])
        assertEquals("3",p["page"])
    }
    @Test fun identity(){
        val a=Title(1,"anime","a","","",0.0,"","",0,"","",0)
        assertNotEquals(a.key,a.copy(type="manga").key)
    }
}
