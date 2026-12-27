package kz.anivibe

import android.os.Bundle
import androidx.compose.ui.res.stringResource
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import coil.compose.AsyncImage
import coil.request.ImageRequest

private val accent=Color(0xFFBEA5FF)
private val bg=Color(0xFF0C0B11)
private val panel=Color(0xFF201D2B)
private val muted=Color(0xFFBEB8CE)
private val curve=RoundedCornerShape(17.dp)
private val tabs=listOf("home","search","collection","profile")
private val names=listOf(R.string.home,R.string.search,R.string.collection,R.string.profile)
private val sections=listOf("Рейтингі жоғары","Танымал","Қазір шығып жатыр","Маусым жаңалықтары","Жақында шығады")
class MainActivity:ComponentActivity(){
    private val vm by viewModels<CatalogVM>()
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=darkColorScheme(primary=accent,background=bg,surface=bg,
                surfaceVariant=panel,secondaryContainer=Color(0xFF493776))) { Vibe(vm) }
        }
    }
}
@Composable private fun Heading(s:String) {
    Text(s,fontSize=21.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=9.dp))
}
@Composable private fun Choice(labels:List<String>,index:Int,pick:(Int)->Unit){
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        labels.forEachIndexed { i,label -> FilterChip(index==i,{pick(i)},{Text(label)}) }
    }
}
@Composable private fun Poster(t:Title,m:Modifier){
    Box(m.clip(curve).background(Brush.linearGradient(listOf(Color(0xFF423466),panel))),contentAlignment=Alignment.Center){
        Text("AV",color=accent,fontSize=25.sp,fontWeight=FontWeight.Black)
        AsyncImage(ImageRequest.Builder(LocalContext.current).data(t.poster).crossfade(true).build(),
            t.name,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    }
}
@Composable private fun Tile(t:Title,open:(Title)->Unit,progress:Int?=null){
    Column(Modifier.width(if(progress==null)132.dp else 195.dp).clickable { open(t) }){
        Box {
            Poster(t,Modifier.fillMaxWidth().aspectRatio(if(progress==null) .69f else 1.55f))
            if(t.score>0) Text("★ "+t.score,Modifier.padding(7.dp).background(Color.Black.copy(.8f),curve).padding(6.dp,3.dp),
                color=Color(0xFFFFDA88),fontSize=12.sp)
        }
        Text(t.name,Modifier.padding(top=6.dp),maxLines=2,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold)
        if(progress!=null){
            Text("$progress / "+(t.total.takeIf { it>0 }?:"?")+" "+t.unit,color=muted,fontSize=13.sp)
            if(t.total>0) LinearProgressIndicator(progress={progress.toFloat()/t.total},modifier=Modifier.fillMaxWidth())
        } else Text(t.year,color=muted,fontSize=12.sp)
    }
}
@Composable private fun Notice(f:Feed?,retry:()->Unit){
    if(f==null || f.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(f?.error!=null){
        Text(f.error,color=Color(0xFFFFB8AA))
        TextButton(retry){ Text(stringResource(R.string.retry)) }
    } else if(f?.result?.items?.isEmpty()==true) Text(stringResource(R.string.empty),color=muted)
}
@Composable private fun Vibe(vm:CatalogVM){
    val nav=rememberNavController()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val feeds by vm.feeds.collectAsStateWithLifecycle()
    val route=nav.currentBackStackEntryAsState().value?.destination?.route
    var type by rememberSaveable { mutableStateOf("anime") }
    var section by rememberSaveable { mutableIntStateOf(0) }
    var genre by rememberSaveable { mutableIntStateOf(0) }
    val open:(Title)->Unit={vm.selected=it;nav.navigate("detail")}
    val icons=listOf(Icons.Default.Home,Icons.Default.Search,Icons.Default.Favorite,Icons.Default.Person)
    Scaffold(bottomBar={
        if(route in tabs) NavigationBar(containerColor=bg) {
            tabs.forEachIndexed { i,s-> NavigationBarItem(route==s,{
                if(route!=s) nav.navigate(s){popUpTo(tabs.first()){saveState=true};launchSingleTop=true;restoreState=true}
            },{Icon(icons[i],null)},label={ Text(stringResource(names[i]),maxLines=1,fontSize=11.sp) }) }
        }
    }){pad->
        NavHost(nav,tabs.first(),Modifier.padding(pad).padding(horizontal=16.dp)){
            composable(tabs[0]){
                LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){
                    item {
                        Text("AniVibe",fontSize=31.sp,color=accent,fontWeight=FontWeight.Black)
                        Choice(listOf("Аниме","Манга"),if(type=="anime")0 else 1){type=if(it==0)"anime" else "manga";genre=0}
                        feeds[Request(type)]?.result?.items?.firstOrNull()?.let { t->
                            Box(Modifier.fillMaxWidth().height(278.dp).clip(curve).clickable { open(t) }){
                                Poster(t,Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,bg))))
                                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)){
                                    Text("★ ${t.score}    ${t.year}",color=accent)
                                    Heading(t.name)
                                    Button({open(t)}){Text(stringResource(R.string.more))}
                                }
                            }
                        }
                    }
                    val active=saved.filter { it.item.type==type && it.state==0 }
                    if(active.isNotEmpty()) item {
                        Heading(if(type=="anime")"Көруді жалғастыру" else "Оқуды жалғастыру")
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            items(active){ Tile(it.item,open,it.progress) }
                        }
                    }
                    val rows=if(type=="anime")listOf(0,1,2,3,4) else listOf(0,1,2)
                    items(rows){i->
                        val q=Request(type,i)
                        LaunchedEffect(q){vm.fetch(q)}
                        val f=feeds[q]
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Box(Modifier.weight(1f)){Heading(sections[i])}
                            TextButton({section=i;nav.navigate("list")}){Text("Барлығы")}
                        }
                        Notice(f){vm.fetch(q,true)}
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            items(f?.result?.items.orEmpty()){Tile(it,open)}
                        }
                    }
                    if(genre>0) item {
                        Heading("Сізге ұсынамыз")
                        val q=Request(type,5,genre=genre)
                        LaunchedEffect(q){vm.fetch(q)}
                        Notice(feeds[q]){vm.fetch(q,true)}
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            items(feeds[q]?.result?.items.orEmpty()){Tile(it,open)}
                        }
                    }
                }
            }
            composable(tabs[1]){
                Browse(vm,type,5,feeds,open,{type=it;genre=0},{genre=it})
            }
            composable("list"){
                Column {
                    TextButton({nav.popBackStack()}){Text("‹  Артқа")}
                    Browse(vm,type,section,feeds,open,{},{})
                }
            }
            composable(tabs[2]){
                var filter by rememberSaveable { mutableIntStateOf(0) }
                val labels=listOf("Барлығы","Таңдаулылар")+animeStates+mangaStates
                val filtered=saved.filter { filter==0 || (filter==1 && it.favorite) || labels[filter]==states(it.item.type)[it.state] }
                Column {
                    Heading("Жинағым")
                    Choice(labels,filter){filter=it}
                    if(filtered.isEmpty()) Text("Бұл тізім әзірге бос. Каталогтан шығарма қосыңыз.",color=muted)
                    LazyVerticalGrid(GridCells.Adaptive(146.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                        items(filtered){Tile(it.item,open,it.progress)}
                    }
                }
            }
            composable(tabs[3]){ Profile(vm,saved,open) }
            composable("detail"){
                val t=vm.selected
                if(t==null) LaunchedEffect(Unit){nav.popBackStack()}
                else Detail(vm,t,saved.find { it.key==t.key }){nav.popBackStack()}
            }
        }
    }
}

@Composable private fun Browse(vm:CatalogVM,type:String,section:Int,feeds:Map<Request,Feed>,
    open:(Title)->Unit,switch:(String)->Unit,recommend:(Int)->Unit){
    var text by rememberSaveable { mutableStateOf("") }
    var genre by rememberSaveable(type) { mutableIntStateOf(0) }
    var status by rememberSaveable(type) { mutableIntStateOf(0) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val genres by vm.genres.collectAsStateWithLifecycle()
    val all=genres[type].orEmpty()
    var page by rememberSaveable(type,text,genre,status,sort){mutableIntStateOf(1)}
    val q=Request(type,section,text,genre,status,sort==1,page)
    LaunchedEffect(q){
        if(section==5) {vm.categories(type);kotlinx.coroutines.delay(420)}
        vm.fetch(q)
    }
    val f=feeds[q]
    val grid=rememberLazyGridState()
    LaunchedEffect(q){grid.scrollToItem(0)}
    LazyVerticalGrid(GridCells.Adaptive(132.dp),state=grid,horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item(span={GridItemSpan(maxLineSpan)}){
            Column {
                if(section==5){
                    Heading("Іздеу")
                    Choice(listOf("Аниме","Манга"),if(type=="anime")0 else 1){switch(if(it==0)"anime" else "manga")}
                    OutlinedTextField(text,{text=it},Modifier.fillMaxWidth(),singleLine=true,shape=curve,
                        placeholder={Text("Атауын енгізіңіз")},leadingIcon={Icon(Icons.Default.Search,null)})
                    Choice(listOf("Барлық жанр")+all.map { genreNames.getValue(it.name) },
                        all.indexOfFirst { it.mal_id==genre }+1){
                        genre=all.getOrNull(it-1)?.mal_id?:0
                        recommend(genre)
                    }
                    if(all.isEmpty()) TextButton({vm.categories(type)}){Text("Жанрларды жүктеу")}
                    Choice(listOf("Барлығы","Жалғасуда","Аяқталған","Күтілуде"),status){status=it}
                    Choice(listOf("Рейтинг","Танымалдық"),sort){sort=it}
                    TextButton({text="";genre=0;status=0;sort=0;page=1;recommend(0)}){Text("Сүзгілерді тазарту")}
                } else Heading(sections[section])
                Notice(f){vm.fetch(q,true)}
            }
        }
        items(f?.result?.items.orEmpty()){Tile(it,open)}
        item(span={GridItemSpan(maxLineSpan)}){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                if(page>1)TextButton({page--}){Text("‹ Алдыңғы бет")}
                if(f?.result?.more==true)TextButton({page++}){Text("Келесі бет ›")}
            }
        }
    }
}

@Composable private fun Detail(vm:CatalogVM,t:Title,s:Saved?,back:()->Unit){
    var confirm by remember {mutableStateOf(false)}
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        TextButton(back){Text("‹ Артқа")}
        Poster(t,Modifier.width(204.dp).height(287.dp).align(Alignment.CenterHorizontally))
        Heading(t.name)
        if(t.original.isNotBlank() && LocalContext.current.getSharedPreferences("profile",0).getBoolean("original",true)) Text(t.original,color=muted)
        Text(listOf(if(t.score>0)"★ "+t.score else "",t.year,t.status).filter { it.isNotBlank() }.joinToString("   •   "),color=accent)
        Text(t.genres.ifBlank {"Жанр көрсетілмеген"})
        if(t.maker.isNotBlank())Text((if(t.type=="anime")"Студия" else "Автор")+" — "+t.maker)
        if(t.volumes>0)Text("${t.volumes} том")
        Text(description(t),color=muted)
        Row(verticalAlignment=Alignment.CenterVertically){
            Button({vm.change(t)},enabled=s==null,modifier=Modifier.weight(1f)){
                Text(if(s==null)"Жинаққа қосу" else "Жинақта")
            }
            IconButton({vm.change(t,heart=true)}){
                Icon(Icons.Default.Favorite,"Таңдаулылар",tint=if(s?.favorite==true)Color(0xFFFF859F) else muted)
            }
        }
        val n=s?.progress?:0
        Row(Modifier.fillMaxWidth().background(panel,curve).padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            OutlinedButton({vm.change(t,-1)},enabled=n>0){Text("−")}
            Text("$n / "+(t.total.takeIf{it>0}?:"?")+" "+t.unit)
            Button({vm.change(t,1)},enabled=t.total==0 || n<t.total){Text("+")}
        }
        Choice(states(t.type),s?.state?:-1){vm.change(t,status=it)}
        if(s!=null)TextButton({confirm=true}){Text("Жинақтан алып тастау",color=Color(0xFFFF9999))}
    }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text("Жинақтан өшірейік пе?")},
        text={Text("Осы шығармаға қатысты сақталған мәліметтер мен өзгерістер тарихы да өшеді.")},
        confirmButton={TextButton({confirm=false;vm.change(t,delete=true)}){Text("Өшіру")}},
        dismissButton={TextButton({confirm=false}){Text("Бас тарту")}})
}
@Composable private fun Profile(vm:CatalogVM,saved:List<Saved>,open:(Title)->Unit){
    var expanded by rememberSaveable { mutableStateOf(false) }
    // Профиль ашық тұрғанда статистика мен тарихтың өзгерістерін бақылап отырамыз.
    val stats by vm.libraryStats.collectAsStateWithLifecycle(initialValue = emptyList())
    val history by vm.recentHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val prefs=LocalContext.current.getSharedPreferences("profile",0)
    var name by rememberSaveable {mutableStateOf(prefs.getString("name","Көрермен").orEmpty())}
    var edit by remember {mutableStateOf(false)}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)){
        item {
            Heading("Профиль")
            Column(Modifier.fillMaxWidth().clip(curve).background(Brush.linearGradient(listOf(Color(0xFF553975),panel))).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text(name.take(1).uppercase(),Modifier.background(accent,RoundedCornerShape(50)).padding(24.dp,14.dp),fontSize=32.sp,color=bg)
                Heading(name)
                TextButton({edit=true}){Text("Есімді өзгерту")}
            }
        }
        librarySections(stats, history, expanded, { expanded = !expanded }) { key ->
            saved.firstOrNull { it.key == key }?.let { open(it.item) }
        }
        item {
            Heading("Таңдаулылар")
            if(saved.none{it.favorite})Text("Ұнаған шығармаға жүрек белгісін қойыңыз.",color=muted)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                items(saved.filter { it.favorite }){Tile(it.item,open)}
            }
            Heading(stringResource(R.string.settings))
            var original by remember { mutableStateOf(prefs.getBoolean("original",true)) }
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(stringResource(R.string.original),Modifier.weight(1f))
                Switch(original,{original=it;prefs.edit().putBoolean("original",it).apply()})
            }
            Heading("Қосымша туралы")
            Text("AniVibe ${BuildConfig.VERSION_NAME} • Аниме және манга каталогы\nДерек көзі — MyAnimeList • ${java.net.URI(BuildConfig.API_URL).host}",color=muted)
        }
    }
    if(edit){
        var draft by remember {mutableStateOf(name)}
        AlertDialog(onDismissRequest={edit=false},title={Text("Есіміңіз")},
            text={OutlinedTextField(draft,{draft=it.take(28)},singleLine=true)},
            confirmButton={TextButton({name=draft.trim();prefs.edit().putString("name",name).apply();edit=false},enabled=draft.isNotBlank()){Text(stringResource(R.string.save))}},
            dismissButton={TextButton({edit=false}){Text("Бас тарту")}})
    }
}
