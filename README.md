# 🐾 Практика 1 (Volley): Cat Facts & Random Cat Photos

Реалізовано активність [CatFactsVolleyActivity.kt](app/src/main/java/dev/project/app3/CatFactsVolleyActivity.kt) із використанням бібліотеки **Volley (`com.android.volley:volley:1.2.1`)**:
- **Кнопка** → під нею **текстове поле** з випадковим фактом про котів (`JsonObjectRequest` → `https://catfact.ninja/fact`) + **зображення кота** (`JsonArrayRequest` → `https://api.thecatapi.com/v1/images/search` + `ImageRequest` для завантаження `Bitmap`).

| Запит #1 (випадковий факт + фото) | Запит #2 (інший факт + інше фото) |
|:---:|:---:|
| <img src="screenshots/screen_volley_cats.png" width="240" alt="Cat Facts Volley 1" /> | <img src="screenshots/screen_volley_cats_3.png" width="240" alt="Cat Facts Volley 2" /> |

---

# 🐱 ДЗ на багатопоточність в Android — «Котик хоче жерти!»

Android-додаток на **Kotlin + Jetpack Compose + Material 3**, у якому потрібно врятувати голодного котика Мурзика від голодної смерті за 30 секунд за допомогою багатопоточності (Coroutines + `synchronized`).

---

## 📱 Скріншоти роботи

| 1. Готування корму (`Dispatchers.IO`, 25 с) + логи потоків | 2. Перемога + Lottie-конфетті + Варіант C (`synchronized`) | 3. Голодна смерть (чорний екран Вальгалли) |
|:---:|:---:|:---:|
| <img src="screenshots/screen_murzik_cooking.png" width="230" alt="Murzik Cooking" /> | <img src="screenshots/screen_murzik_victory.png" width="230" alt="Murzik Victory" /> | <img src="screenshots/screen_murzik_death.png" width="230" alt="Murzik Valhalla" /> |

---

## 🧵 Реалізовані варіанти та функціонал

Уся логіка багатопоточності зосереджена у файлі [MurzikActivity.kt](app/src/main/java/dev/project/app3/MurzikActivity.kt) (відкривається по кнопці **🐱** у верхній панелі додатку):

### 1. Варіант B — «Сучасний котовласник» (`Kotlin Coroutines`)
- **`Dispatchers.IO` (готування корму 25 секунд):**
  - При натисканні **«🍤 Нагодувати Мурзика»** у фоновому потоці запускається цикл на 25 секунд із `Thread.sleep(1000L)` (імітація приготування супер-преміум корму з тунцем і креветками) без жодного блокування UI.
  - Щосекунди інтерфейс оновлюється через `withContext(Dispatchers.Main)` зі смішними статусами:
    - *«Мурзик дивиться голодними очима…»*
    - *«Мурзик почав гризти тапок…»*
    - *«Мурзик точить кігті об диван… Життів: 6»*
- **`Dispatchers.Main` (30-секундний таймер виживання):**
  - Відраховує 30 секунд до голодної смерті, оновлює прогрес-бар та кількість життів (`9 → 0`).
- **Окремий потік (`Dispatchers.Default` — нявчання кожні 5 секунд):**
  - Кожні 5 секунд кричить у Logcat (`Log.w("MurzikCat", ...)`) та живий лог на екрані різними фразами **«МЯЯЯЯУ!!!»** і забирає 1 життя з 9.

### 2. Варіант C — «Бог багатопоточності» (Мурзик vs Барсик)
- Два паралельні потоки (`Мурзик` і `Барсик`) одночасно біжать до **однієї спільної миски** (`synchronized(bowlLock)`).
- Хто перший захопив монітор — з'їв усі 100 г тунця.
- Другий котик ображається й пише в Logcat та на екран:  
  **«🥦 Барсик став веганом з принципу (миска вже порожня!)»**

### 3. Додаткові бонусні фічі
- **Окремий потік нявчання** різними фразами кожні 5 секунд.
- **Чорний екран смерті** при закінченні 30 секунд або 0 життів:  
  **«Мурзик пішов у котячу Вальгаллу»** + **«Ти найгірший котовласник 2025 року»**.
- **Святкове конфетті Lottie** (`res/raw/celebration_anim.json`) при успішному годуванні + напис:  
  **«Мурзик тепер тебе любить… поки знову не зголодніє»**.

---

## 🛠️ Стек технологій
- **Kotlin**, **Jetpack Compose**, **Material 3**
- **Kotlin Coroutines** (`CoroutineScope`, `Dispatchers.IO`, `Dispatchers.Default`, `Dispatchers.Main`, `SupervisorJob`)
- **Java Synchronization** (`synchronized(bowlLock)` + `@Volatile`)
- **Lottie Compose** (`com.airbnb.android:lottie-compose:6.6.6`)
