# AniVibe · Android 1.0.1

Біз аниме көргенде соңғы серияны, манга оқығанда соңғы тарауды ұмытып қалмау үшін AniVibe каталогын жасадық. Қолданба қазақ тілінде жұмыс істейді. Атауды іздеп, жанрды таңдап, шығарманы жинаққа сақтауға болады. Профильде көру және оқу тарихы бөлек көрсетіледі. Қолданбада видео ойнату мен манга беттерін оқу қарастырылмаған.

[Репозиторий](https://github.com/zhanibekibr01arthas-hub/AniVibe) · [Сынақ нәтижелері](docs/Check.md) · [GitHub қадамдары](docs/GitHub.md) · [Қорғауға дайындық](docs/Team.md)

## Winter Update · 27.12.2026

Қысқы мұқаба, аватарды таңдау, есімді өзгерту, жанрлар мен прогресс статистикасы, барлық шығармалар, таңдаулылар және көру/оқу тарихы қосылды. Мерекелік безендіруді профиль баптауынан өшіруге болады.

| Тексеріс | Нәтиже |
|---|---|
| SQLite SQL | 12/12 өтті (жергілікті тексеріс) |
| JUnit | Gradle BUILD SUCCESSFUL (21 тест кодта бар; XML есеп жіберілмеді) |
| Android 15 API 35 | 12/12, BUILD SUCCESSFUL |
| Android 17 | 10/12; Espresso жүйелік әдісімен үйлесімсіздік |
| Heap Dump | Екі өлшеуде 0 Leaks, 0 Duplicates |
| Debug APK | BUILD SUCCESSFUL, 10 473 545 байт; жіберілген APK архиві тексерілді |

[Пайдаланушының сынақ нәтижелері](docs/tests/winter-user-tests-2026-12-27.txt) · [PDF есеп](docs/AniVibe-report.pdf) · [Скриншоттар](docs/screenshots/).

Бастапқы төрт PR integration тармағына біріктірілген. Winter жаңартуының [№6 UI](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/6), [№7 API және сынақтар](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/7), [№8 Room құжаттамасы](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/8) PR-лары review/final-android тармағына merge commit арқылы біріктірілді. [№5 PR](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/5) integration тармағына біріктірілді. [№9 қорытынды PR](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/9) арқылы main нұсқасының күйін көруге болады. PDF есеп №9 PR ашылғанға дейінгі тексеріс нәтижелерін тіркейді. APK Windows-та дәл сол Winter кодынан жиналды, соңғы main commit-тан әлі жиналмаған; GitHub Release жарияланбаған.

[API құжаттамасы](docs/API.md) · [Room тексерісі](docs/Bekzat-Database-Verification.md) · [APK деректері](docs/APK.md).


Ескі Room нұсқасында Shelf кестесі жоқ болса, EnsureLegacyShelf оны сақталған деректерді өшірмей қосады. Saved кестесі жоқ ерекше ескі схема әлі қамтылмаған. Пайдаланушы қолданбаның дұрыс ашылғанын растады. Жаңартқанда деректерді өшірмеуге тырысыңыз.

## Іске қосу

1. Сынақ үшін репозиторийді клондап, `review/final-android` тармағына өтіңіз немесе берілген ZIP архивін толық шығарыңыз. Android Studio → Open арқылы settings.gradle, gradlew.bat және app тұрған AniVibe бумасын таңдаңыз.
2. SDK Manager арқылы Android SDK Platform 35 пен Build Tools 34.0.0 орнатыңыз. Gradle JDK ретінде 17 немесе 21 таңдаңыз. Алғашқы Gradle Sync үшін интернет қажет.
3. Android 8.0 немесе жаңарақ телефонда әзірлеуші режимін және USB debugging қосыңыз. Компьютерге қосып, телефондағы рұқсатты растаңыз. Android Studio-дан app және құрылғыны таңдап, ▶ Run басыңыз.
4. Windows-та жоба түбіндегі Check-AniVibe.bat файлымен тест пен жинауды бастауға болады. Төмендегі командаларды Android Studio Terminal терезесінде де орындауға болады. Соңғы команда үшін эмулятор не тест телефоны қажет.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest
~~~

APK жолы — app/build/outputs/apk/debug/app-debug.apk. Жинақ сынаққа арналған. Басқа кілтпен қол қойылған бұрынғы APK жаңартылмауы мүмкін. Бұрынғы қолданбаны жойғанда телефондағы жинақ та өшеді. Бөлек тест құрылғысын қолданыңыз.

## Деректер қайдан келеді?

5-топтың тапсырмасында Jikan / MyAnimeList көрсетілген. [Jikan хабарламасынан](https://github.com/jikan-me/jikan-rest/issues/613) кейін сынақ үшін MyAnimeList деректерін беретін [Tenrai](https://api.tenrai.org/v1/) қолданылды. Оқытушының осы ауыстыруға келісімі расталмады. Жариялау алдында келісу қажет. Басқа үйлесімді сервер үшін Gradle параметрі ANIVIBE_API_URL мәнін HTTPS мекенжайына өзгертіңіз. Соңында / болуы керек. Басқа JSON пішімі үшін Catalog.kt және Network.kt өзгерту қажет.

- Басты бетте аниме мен манганың рейтингі, танымал және жалғасып жатқан шығармалар бар. Анимеде маусымдық тізімдер де бар.
- Іздеуде атау, жанр, шығу күйі және сұрыптау бірге қолданылады. Интерфейсте қазақша аударылған жанрлар көрсетіледі.
- Compose экраны CatalogVM күйін StateFlow арқылы бақылайды. Repository сұранысты Room мен Retrofit арқылы орындайды. Әр беттің кілтіне түрі, сүзгілері және бет нөмірі кіреді.
- Room соңғы 80 бетті сақтайды. 15 минуттан кейін бет қайта сұралады. Қате болса, бұрынғы бет қалады. Saved кестесіндегі прогресс пен таңдаулылар кэштен бөлек сақталады. [Дерекқор сипаттамасы](docs/Database.md) · [ER-диаграмма](docs/Database.md#er-диаграмма).
- Интернетсіз алғаш ашқанда сұраныс сәтсіз аяқталған соң «Офлайн тізім» шығады. Бұл 27.12.2026 күні Tenrai-дан алынған қысқартылған деректер. Жергілікті іздеу сол тізіммен шектеледі. Жаңа беттер мен жаңа рейтингтерге интернет керек. «Қайталау» серверге қайта сұраныс жібереді.
- Жанр атаулары SharedPreferences ішінде сақталады. Постерлерді Coil жүктейді. Сурет кэште болмаса, AV белгісі көрінеді.

## Код құрылымы

MVVM үлгісіндегі Kotlin коды app/src/main/java/kz/anivibe ішінде. MainActivity, LibraryProfile және WinterProfile экрандарды, Catalog және Network сұраныстарды, Database кестелерді, Logic пен Progress күйді, Offline жергілікті іздеуді басқарады. app/src/test ішінде JVM тесттері, app/src/androidTest ішінде Android сынақтары бар. Winter debug APK бұрын жеке тапсыру архивінде берілді; GitHub репозиторийіне APK немесе ZIP салынбады. GitHub Releases-те жарияланбаған.

## Командадағы міндеттер

| Қатысушы | PR және коммит | Модуль |
|---|---|---|
| Аружан | [PR #4](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/4) · [867d1bb](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/867d1bbb8ffe40c3702ff55d39c6be535567f25f) | Compose экрандары, навигация, карточкалар |
| Жасұлан | [PR #2](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/2) · [d96b124](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/d96b1247de3d8819b18bfe6efcf1fbb65152d2bc) | Retrofit, сұраныстар және JSON модельдері |
| Бекзат | [PR #3](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/3) · [e77b4a5](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/e77b4a59bd58255699fd508018f656115c5c10de) | Room, DAO, миграция, статистика мен тарих |
| Жәнібек | [PR #1](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/1) · [15b1934](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/15b1934b696490c2757813d6c33df916860079c6) | ViewModel, Repository және прогресс ережелері |

## ЖИ көмегі туралы

Біз жұмысты төрт модульге бөліп орындадық. ChatGPT пен Codex-ті Kotlin кодының бөліктерін жазуға, Gradle баптауға, қателерді талдауға және тест құруға қолдандық. Алдыңғы сынақ нұсқасында Codex төрт тармақтың файлдарын біріктіруге, профиль тарихын, API баптауын, кэш пен офлайн іздеуді жетілдіруге, тесттер мен APK дайындауға көмектесті. Жаңа тексерісте ChatGPT/Codex репозиторийдің нақты SHA мәндерін салыстырып, жергілікті біріктіру мен патчты тексерді, SQLite сынақтарын қайта өткізді және құжаттаманы жаңартты. Winter UI мен құжаттаманы ChatGPT/Codex көмегімен жаңарттық. Жасұлан Windows-та қосымшаны іске қосып, JUnit, Android сынақтарын, Profiler тексерістерін және APK жинағын орындап, нәтижелерін жіберді. Жәнібектің аккаунты атынан ChatGPT/Codex №6–8 PR-ларын біріктіріп, ортақ құжаттаманы дайындады. Жеке үлес GitHub-тағы нақты өзгерістер мен қорғаудағы түсіндірмеге сүйенеді.
