# Winter Debug APK

Пакет kz.anivibe, versionName 1.0.1, versionCode 2, minSdk 26, targetSdk 35.
Файл AniVibe-1.0.1-winter-debug.apk (бұрын берілген жеке тапсыру архивінде). GitHub-қа APK commit жасалған жоқ. [№9 қорытынды PR](https://github.com/zhanibekibr01arthas-hub/AniVibe/pull/9) арқылы main күйін тексеріңіз. Соңғы main commit-тан жаңа жинақ, API келісімі, құрылғыдағы сынақ және жариялау рұқсаты расталғаннан кейін ғана Pre-release дайындау жоспарланған.
SHA-256 e120f3b2f55ced6ccfe3d869b91a40bb94f7cdd9176c751cbd4b308f763bca18.
Debug нұсқа, Play Store / production release емес. GitHub Release әлі жарияланбады.
Windows-та жаңа APK алу: .\gradlew.bat :app:assembleDebug
Телефонға орнату үшін APK-ны Android 8 немесе жаңарақ тест құрылғысына көшіріңіз, жүйелік орнату сұрауын растаңыз. USB debugging арқылы adb install -r app/build/outputs/apk/debug/app-debug.apk қолдануға болады. Басқа қолтаңбалы нұсқамен үйлеспесе, жеке тест құрылғысын пайдаланыңыз; бұрынғы қолданбаны жою Room деректерін өшіруі мүмкін.
APK-дағы ZIP элементтері және manifest тексерілді. APK қолтаңбасы толық криптографиялық тексеруден өткен жоқ.
