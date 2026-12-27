# API / Network - Winter нұсқасының тексерісі

Жасұлан (zhasik6767), 5-топ. Бастапқы API модулі PR [#2](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/2) арқылы integration тармағына біріктірілген. Бұл құжатта Winter нұсқасының ағымдағы API конфигурациясы мен Жасұлан өз компьютерінде өткізген сынақтары көрсетілген. Құжат ChatGPT/Codex көмегімен дайындалды.

## Қандай сервер қолданылады?

Тапсырмада Jikan / MyAnimeList API көрсетілген. Jikan жария API қызметі 2026 жылғы 1 қазанда тоқтатылған. Jikan әзірлеушісі Tenrai және Jikan-Edge баламаларын атаған ([ресми хабарлама #613](https://github.com/jikan-me/jikan-rest/issues/613)). AniVibe-да Jikan пішімімен үйлесімді Tenrai пайдаланылады.

Әдепкі URL: https://api.tenrai.org/v1/
Бұл MyAnimeList деректерін ұсынатын балама сервер; ресми MyAnimeList API-ға тікелей қосылым емес. Мұғалімнің ауыстыруға келісімі расталмаған.

app/build.gradle ішіндегі ANIVIBE_API_URL параметрі арқылы HTTPS серверін конфигурациялауға болады. Соңында / болуы қажет. Жұмыс істейтін серверді ауыстыру осы PR-да жасалмайды.

## Retrofit сұраныстары

| Мүмкіндік | HTTP route / параметр |
| --- | --- |
| Топ рейтингі | top/anime, top/manga |
| Танымал | top/anime немесе top/manga, filter=bypopularity |
| Жалғасып жатқан | filter=airing (anime), filter=publishing (manga) |
| Маусым және алдағы аниме | seasons/now, seasons/upcoming |
| Атау бойынша іздеу | anime немесе manga, q |
| Жанр | genres/anime, genres/manga; іздеуде genres |
| Сұрыптау | order_by=score немесе members, sort=desc |
| Беттеу | page және limit=20 |

Network.kt Retrofit, Gson және OkHttp қолданады. 12 секундтық callTimeout бар. Mutex сұраныстарды кезекпен өткізіп, бастау аралығын кемінде 650 мс етеді. Catalog.kt DTO моделінен Title моделіне өтеді, жанрлар қазақша беріледі. Logic.kt желі қатесі, HTTP 429, бос жауап және timeout жағдайларын өңдейді. Repository Room кэшін және жергілікті офлайн каталогты қолданады. Coil постер суреттерін жүктеп, қолжетімді кэшті пайдаланады.

## Нақты тесттер

- JUnit тапсырмасы: BUILD SUCCESSFUL, JDK 21, Gradle 8.9.
- Android 15 API 35, Pixel 8: 12/12, BUILD SUCCESSFUL.
- Android 17: 10/12. Екі UI сынағында Espresso InputManager.getInstance әдісі табылмаған. Android 15-те қайта жүргізілді.
- Memory Profiler: екі Heap Dump-та анықталған Leaks саны 0. Бұл барлық ықтимал ұзақ мерзімді жады мәселесін жоққа шығармайды.
- APK: build сәтті. SHA-256 [сынақ хаттамасында](tests/winter-user-tests-2026-12-27.txt).

[Басты бет](screenshots/winter-home.webp) · [Іздеу](screenshots/winter-search.webp) · [Profiler 1](screenshots/winter-before.webp) · [Profiler 2](screenshots/winter-after.webp)

Скриншоттар Жасұланның эмуляторынан. Олар рейтинг пен постердің көрсетілімін дәлелдейді; жаңа онлайн API сұранысының жеке желілік журналын алмастырмайды. Жеке JUnit XML есебі жіберілмеген. Құрылғы сынағы Winter UI өзгерістері қосылған жергілікті архивте орындалған.

## Қорғау кезінде

1. Retrofit және DTO: HTTP сұранысынан алынған JSON деректі Kotlin модельдеріне түрлендіруге көмектеседі.
2. HTTP 429: сервер сұраныстар жиілігін шектегенде береді. Қайталау үшін уақыт күту, сұранысты азайту және кэш қолдану маңызды.
3. Офлайн режим: бұрын алынған беттер Room-да сақталады, жаңа дерекке интернет қажет.
