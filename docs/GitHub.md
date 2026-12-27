# GitHub жұмыс барысы · Winter Update

## Соңғы біріктіру (27.12.2026)

- [PR №6](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/6) Аружан, UI: merge commit [1f74017](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/1f7401728ad2e281d9bb1600594c9aba92123db6).
- [PR №7](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/7) Жасұлан, API құжаттамасы және өз сынақ дәлелдері: merge commit [442ba00](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/442ba0043e597f5a78fdd8440a30f9c79529ceb5).
- [PR №8](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/8) Бекзат, Room құжаттамасы: merge commit [f2786db](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/f2786dbb65d5d9e5a909c4beb64833a7597fda24).

Үш PR review/final-android тармағына біріктірілді. №5 сол тармақты integration-ға merge commit [eee47f8](https://github.com/zhanibekibr01arthas-hub/AniVibe/commit/eee47f8acce331f313bab5768f72f4d8cb525a85) арқылы біріктірді. [№9 қорытынды PR](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/9) integration → main тармақтарына арналған; соңғы күйін осы PR-дан қараңыз. Main-ға тікелей push жасалмады. Жәнібектің қосылған аккаунты арқылы ChatGPT/Codex интеграцияны орындап, тексеріс материалдарын үйлестірді. Winter UI, API, Room сынақ дәлелдері нақты PR-ларға бөлінді.

GitHub Pre-release үшін мұғалімнің Tenrai келісімі, соңғы main commit-тан жаңа APK жинау, құрылғыдағы тексеріс және жариялау рұқсаты қажет. Төмендегі мәтін бұрынғы жұмыс барысының нұсқаулығы.

# GitHub · біріктіру және соңғы тексеріс

## 27.12.2026 · төрт жеке модуль біріктірілді

Бастапқы жеке авторлық және commit тарихы сақталды. Жеке модульдерді қайта қосуға немесе архивті үстінен көшіруге болмайды.

| Кезек | Қатысушы | PR | Бастапқы коммит | Merge commit |
|---|---|---|---|---|
| 1 | Жасұлан | [#2](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/2) | d96b124 | dfe86f1 |
| 2 | Бекзат | [#3](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/3) | e77b4a5 | 214c63d |
| 3 | Жәнібек | [#1](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/1) | 15b1934 | 56050fc |
| 4 | Аружан | [#4](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/4) | 867d1bb | 41061ca |

[Integration](https://github.com/zhanibekibr01arthas-hub/AniVibe/tree/integration): 41061ca. Main: 61e5b99. Жеке төрт PR қайта біріктірілмейді.

## Ортақ түзетулерді тексеру

Төрт жеке PR мен main өзгерістері жергілікті көшірмеде біріктірілді, жаңарту патчы бір рет қолданылды. `review/final-android` тармағындағы түзетілген кодты тесттеңіз. Осы тармаққа сыртқы AniVibe-update.patch немесе docs/profile-history.patch қайта қолданылмайды.

Windows PowerShell:

~~~powershell
git clone https://github.com/zhanibekibr01arthas-hub/AniVibe.git AniVibe-review
cd AniVibe-review
git switch --track origin/review/final-android
git status --short
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
python tools/check_library_sql.py
.\gradlew.bat :app:connectedDebugAndroidTest
~~~

Соңғы команда үшін таза эмулятор немесе тест телефоны қажет. Android Studio → Open арқылы settings.gradle орналасқан түбірді ашыңыз. SDK Manager арқылы Android SDK Platform 35 және Build Tools 34.0.0 орнатып, Gradle JDK 17 немесе 21 таңдаңыз. Алғашқы Sync үшін интернет керек.

Жаңа SQLite сынағы 11/11 өтті. Gradle 8.9 жүктелуіне желі шектеуі кедергі болды. Жаңа Android/JVM нәтижелері және API/Profiler тексерісі әлі қажет. [Сынақ хаттамасы](Check.md).

## Соңғы тапсыру

1. `review/final-android → integration` PR-ын команда тексерсін. Міндетті тексерістер өткеннен және рұқсат берілгеннен кейін ғана merge жасаңыз.
2. `integration → main` PR-ын ашыңыз. Main-ға тікелей push немесе force push жасамаңыз.
3. Соңғы бекітілген main commit-тан таза көшірмеде APK жинаңыз. Android телефон сынақтарын және оқытушының Tenrai API бойынша келісімін растаңыз.
4. Рұқсаттан кейін ғана жаңа бос version tag-пен GitHub Releases → Pre-release ретінде сынақ APK жариялаңыз. Нақты Release сілтемесін README мен PDF есебіне қосыңыз.

ZIP, сыртқы патч, APK, local.properties, .idea, .gradle, build, пароль мен токендерді commit-ке қоспаңыз. Бұрыннан бар docs/profile-history.patch тек тарихи материал; оны қайта қолдануға болмайды. Қорғауда нақты PR тарихы, сынақ нәтижелерінің шектеулері және ЖИ көмегі ашық көрсетілуі қажет.
