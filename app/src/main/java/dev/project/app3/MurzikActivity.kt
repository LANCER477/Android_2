package dev.project.app3

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import dev.project.app3.ui.theme.GoogleBodyFontFamily
import dev.project.app3.ui.theme.ToyStoryFontFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * ДЗ на багатопоточність в Android: «Котик хоче жерти!»
 * Реалізовано:
 * - Варіант B (Kotlin Coroutines: Dispatchers.IO для готування 25 сек через Thread.sleep у циклі + Dispatchers.Main для UI)
 * - Варіант C («Бог багатопоточності»: Мурзик і Барсик ділять одну synchronized-миску, програвший стає веганом з принципу)
 * - Усі бонусні фічі: нявчання різними фразами кожні 5 сек окремим потоком, чорний екран смерті, конфетті Lottie при перемозі.
 */
class MurzikActivity : ComponentActivity() {

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Спільний синхронізований ресурс для Варіанту С (одна миска на двох котів)
    private val bowlLock = Any()
    @Volatile
    private var foodInBowlGrams: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                MurzikGameScreen(
                    scope = activityScope,
                    onRaceForSharedBowl = { logCallback -> runTwoCatsBowlRace(logCallback) },
                    onBack = { finish() }
                )
            }
        }
    }

    /**
     * Варіант C: Два потоки (Мурзик і Барсик) одночасно біжать до однієї synchronized-миски.
     * Хто перший встиг — з'їв увесь корм; другий ображається і стає веганом з принципу.
     */
    private fun runTwoCatsBowlRace(onLog: (String) -> Unit) {
        synchronized(bowlLock) {
            foodInBowlGrams = 100
        }

        val cats = listOf("Мурзик", "Барсик")
        cats.forEach { catName ->
            activityScope.launch(Dispatchers.IO) {
                // Випадкова затримка добігання до миски (50..350 мс)
                Thread.sleep(Random.nextLong(50L, 350L))
                val msg = synchronized(bowlLock) {
                    if (foodInBowlGrams > 0) {
                        val eaten = foodInBowlGrams
                        foodInBowlGrams = 0
                        "🏆 $catName першим дістався миски та зжер усі ${eaten}г тунця!"
                    } else {
                        "🥦 $catName став веганом з принципу (миска вже порожня!)"
                    }
                }
                Log.d("MurzikBowlRace", msg)
                withContext(Dispatchers.Main) {
                    onLog(msg)
                }
            }
        }
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }
}

private enum class CatGameState {
    HUNGRY,
    COOKING,
    FED_HAPPY,
    DEAD_VALHALLA
}

private val MEOW_PHRASES = listOf(
    "МЯЯЯЯУ!!! Я вмираю з голоду!",
    "МЯЯЯЯУ!!! Де мій тунець?!",
    "МЯЯЯЯУ!!! Я бачу дно миски!",
    "МЯЯЯЯУ!!! У мене лишились лічені секунди!",
    "МЯЯЯЯУ!!! Я зараз з'їм твій зарядник!",
    "МЯЯЯЯУ!!! Ти взагалі мене любиш?!"
)

private val COOKING_STATUS_LINES = listOf(
    "Мурзик дивиться голодними очима…",
    "Мурзик почав гризти тапок…",
    "Мурзик точить кігті об диван…",
    "Мурзик скинув кружку зі столу…",
    "Мурзик трагічно впав біля миски…",
    "Шеф-кухар нарізає супер-преміум тунець…",
    "Додаємо королівські креветки…",
    "Мурзик нюхає повітря і нервує…"
)

@Composable
fun MurzikGameScreen(
    scope: CoroutineScope,
    onRaceForSharedBowl: ((String) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var gameState by remember { mutableStateOf(CatGameState.HUNGRY) }
    var lives by remember { mutableIntStateOf(9) }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var cookProgressSec by remember { mutableIntStateOf(0) }
    var statusBanner by remember { mutableStateOf("Мурзик дивиться на порожню миску…") }
    val logs = remember { mutableStateListOf<String>() }

    var hungerJob by remember { mutableStateOf<Job?>(null) }
    var meowJob by remember { mutableStateOf<Job?>(null) }
    var cookJob by remember { mutableStateOf<Job?>(null) }

    fun addLog(text: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logs.add(0, "[$time] $text")
        if (logs.size > 30) logs.removeAt(logs.lastIndex)
    }

    fun stopAllJobs() {
        hungerJob?.cancel()
        meowJob?.cancel()
        cookJob?.cancel()
    }

    fun startNewGame() {
        stopAllJobs()
        lives = 9
        secondsLeft = 30
        cookProgressSec = 0
        gameState = CatGameState.HUNGRY
        statusBanner = "Мурзик страшенно голодний! Встигни нагодувати за 30 сек!"
        logs.clear()
        addLog("🐱 Мурзик прокинувся і хоче жерти (30 сек до голодної смерті)")

        // Потік 1 (Coroutines Main): 30-секундний таймер виживання
        hungerJob = scope.launch(Dispatchers.Main) {
            while (isActive && secondsLeft > 0 && (gameState == CatGameState.HUNGRY || gameState == CatGameState.COOKING)) {
                delay(1000L)
                secondsLeft -= 1
                if (secondsLeft <= 0 && gameState != CatGameState.FED_HAPPY) {
                    lives = 0
                    gameState = CatGameState.DEAD_VALHALLA
                    cookJob?.cancel()
                    meowJob?.cancel()
                    val deathMsg = "💀 Мурзик пішов у котячу Вальгаллу"
                    Log.e("MurzikCat", deathMsg)
                    addLog(deathMsg)
                }
            }
        }

        // Потік 2 (Окремий потік Dispatchers.Default): нявчання кожні 5 секунд + втрата 1 життя
        meowJob = scope.launch(Dispatchers.Default) {
            var idx = 0
            while (isActive) {
                delay(5000L)
                withContext(Dispatchers.Main) {
                    if (gameState == CatGameState.HUNGRY || gameState == CatGameState.COOKING) {
                        val phrase = MEOW_PHRASES[idx % MEOW_PHRASES.size]
                        idx++
                        lives = (lives - 1).coerceAtLeast(0)
                        Log.w("MurzikCat", "МЯЯЯЯУ!!! ($phrase) | Життів: $lives")
                        addLog("🔊 $phrase (Життів: $lives/9)")
                        if (lives == 0) {
                            gameState = CatGameState.DEAD_VALHALLA
                            cookJob?.cancel()
                            hungerJob?.cancel()
                            addLog("💀 Мурзик пішов у котячу Вальгаллу")
                        }
                    }
                }
            }
        }
    }

    fun startCookingSuperFood() {
        if (gameState != CatGameState.HUNGRY) return
        gameState = CatGameState.COOKING
        cookProgressSec = 0
        addLog("🍤 Почато готування супер-преміум корму з тунцем і креветками (25 сек)...")

        // Варіант B: Dispatchers.IO + Thread.sleep(1000) у циклі (25 секунд) без блокування UI!
        cookJob = scope.launch(Dispatchers.IO) {
            for (sec in 1..25) {
                if (!isActive) return@launch
                Thread.sleep(1000L)
                val funnyLine = COOKING_STATUS_LINES[(sec - 1) % COOKING_STATUS_LINES.size]
                withContext(Dispatchers.Main) {
                    if (gameState != CatGameState.COOKING) return@withContext
                    cookProgressSec = sec
                    statusBanner = "$funnyLine Життів: $lives"
                    if (sec % 5 == 0 || sec == 1) {
                        addLog("⏳ [$sec/25 с] $funnyLine")
                    }
                }
            }

            withContext(Dispatchers.Main) {
                if (gameState == CatGameState.COOKING) {
                    gameState = CatGameState.FED_HAPPY
                    hungerJob?.cancel()
                    meowJob?.cancel()
                    statusBanner = "Мурзик тепер тебе любить… поки знову не зголодніє"
                    addLog("🎉 Корм готовий! Мурзик врятований!")
                    // Варіант C: запускаємо гонку Мурзика і Барсика за одну synchronized-миску!
                    onRaceForSharedBowl { raceMsg -> addLog(raceMsg) }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        startNewGame()
    }

    DisposableEffect(Unit) {
        onDispose { stopAllJobs() }
    }

    // Бонусна фіча: чорний екран смерті
    if (gameState == CatGameState.DEAD_VALHALLA) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .safeDrawingPadding()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("💀🐱", fontSize = 68.sp)
                Text(
                    text = "Мурзик пішов у котячу Вальгаллу",
                    color = Color(0xFFFB7185),
                    fontFamily = ToyStoryFontFamily,
                    fontSize = 26.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Ти найгірший котовласник 2025 року",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { startNewGame() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF04101B))
                ) {
                    Text("Спробувати ще раз ↺", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onBack) {
                    Text("← Назад до Списку Бажань", color = Color(0xFF94A3B8))
                }
            }
        }
        return
    }

    val bg = Color(0xFF0A0D14)
    val cardBg = Color(0xFF131926)
    val border = Color(0xFF243047)
    val accent = Color(0xFF38BDF8)
    val success = Color(0xFF10B981)
    val animatedCookProgress by animateFloatAsState(
        targetValue = cookProgressSec / 25f,
        label = "cookProgress"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = bg,
            topBar = {
                Surface(color = cardBg, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Котик хоче жерти!",
                                color = Color.White,
                                fontFamily = ToyStoryFontFamily,
                                fontSize = 22.sp
                            )
                            Text(
                                text = "Coroutines (IO/Main) • Synchronized Bowl",
                                color = Color(0xFF94A3B8),
                                fontFamily = GoogleBodyFontFamily,
                                fontSize = 11.sp
                            )
                        }
                        TextButton(onClick = onBack) {
                            Text("← Назад", color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Картка стану Мурзика (життя + таймер)
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.5.dp,
                        when (gameState) {
                            CatGameState.FED_HAPPY -> success
                            CatGameState.COOKING -> Color(0xFFF59E0B)
                            else -> if (secondsLeft <= 10) Color(0xFFE11D48) else border
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when (gameState) {
                                CatGameState.FED_HAPPY -> "😻"
                                CatGameState.COOKING -> "😾"
                                else -> "🙀"
                            },
                            fontSize = 52.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xFFE11D48).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "❤️ Життів: $lives / 9",
                                    color = Color(0xFFFB7185),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "⏱ Таймер: ${secondsLeft}с",
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = statusBanner,
                            color = if (gameState == CatGameState.FED_HAPPY) Color(0xFF34D399) else Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        if (gameState == CatGameState.COOKING) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { animatedCookProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape),
                                    color = Color(0xFFF59E0B),
                                    trackColor = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Готування тунця з креветками: $cookProgressSec / 25 сек",
                                    color = Color(0xFFFBBF24),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }

                // Кнопки дій
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { startCookingSuperFood() },
                        enabled = gameState == CatGameState.HUNGRY,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF1C1917)
                        )
                    ) {
                        Text(
                            text = when (gameState) {
                                CatGameState.COOKING -> "Готується ($cookProgressSec/25с)…"
                                CatGameState.FED_HAPPY -> "Нагодовано! ✓"
                                else -> "🍤 Нагодувати Мурзика"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }

                    OutlinedButton(
                        onClick = { startNewGame() },
                        modifier = Modifier.height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, border)
                    ) {
                        Text("↺", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Кнопка Варіанту C: гонка Мурзика і Барсика за одну synchronized-миску
                OutlinedButton(
                    onClick = { onRaceForSharedBowl { msg -> addLog(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "🐱⚔️🐱 Варіант C: Мурзик vs Барсик (synchronized миска)",
                        color = Color(0xFFD8B4FE),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Живий лог потоків
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "ЛОГ ПОТОКІВ (LIVE)",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(logs) { entry ->
                                Text(
                                    text = entry,
                                    color = Color(0xFFE2E8F0),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Бонусна фіча: конфетті Lottie при успішному годуванні
        if (gameState == CatGameState.FED_HAPPY) {
            val confettiComp by rememberLottieComposition(
                LottieCompositionSpec.RawRes(R.raw.celebration_anim)
            )
            val confettiProgress by animateLottieCompositionAsState(
                composition = confettiComp,
                iterations = LottieConstants.IterateForever
            )
            LottieAnimation(
                composition = confettiComp,
                progress = { confettiProgress },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
