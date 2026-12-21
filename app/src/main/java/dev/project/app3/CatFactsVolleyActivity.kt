package dev.project.app3

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.ImageRequest
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import dev.project.app3.ui.theme.GoogleBodyFontFamily
import dev.project.app3.ui.theme.ToyStoryFontFamily

/**
 * Практика 1 (Volley):
 * Кнопка -> під кнопкою текстове поле з випадковим фактом про котів (catfact.ninja)
 * + випадкове зображення кота (api.thecatapi.com), завантажене через Volley.
 */
class CatFactsVolleyActivity : ComponentActivity() {

    private lateinit var requestQueue: RequestQueue

    companion object {
        private const val CAT_FACT_URL = "https://catfact.ninja/fact"
        private const val CAT_IMAGE_API_URL = "https://api.thecatapi.com/v1/images/search"
        private const val VOLLEY_TAG = "CatFactsVolley"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestQueue = Volley.newRequestQueue(applicationContext)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CatFactsVolleyScreen(
                    onLoadRandomCat = { onResult -> fetchFactAndPhotoWithVolley(onResult) },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun fetchFactAndPhotoWithVolley(
        onResult: (fact: String?, imageBitmap: Bitmap?, imageUrl: String?, error: String?) -> Unit
    ) {
        var loadedFact: String? = null
        var loadedBitmap: Bitmap? = null
        var loadedUrl: String? = null
        var errorMessage: String? = null
        var factDone = false
        var imageDone = false

        fun notifyIfReady() {
            if (factDone && imageDone) {
                onResult(loadedFact, loadedBitmap, loadedUrl, errorMessage)
            }
        }

        // 1. Volley JsonObjectRequest -> випадковий факт із https://catfact.ninja/fact
        val factRequest = JsonObjectRequest(
            Request.Method.GET,
            CAT_FACT_URL,
            null,
            { response ->
                loadedFact = response.optString("fact", "Котики сплять до 16 годин на добу!")
                factDone = true
                notifyIfReady()
            },
            { error ->
                errorMessage = "Помилка факту: ${error.localizedMessage ?: "немає мережі"}"
                factDone = true
                notifyIfReady()
            }
        ).apply { tag = VOLLEY_TAG }

        // 2. Volley JsonArrayRequest -> URL випадкового фото з https://api.thecatapi.com/v1/images/search
        val imageMetaRequest = JsonArrayRequest(
            Request.Method.GET,
            CAT_IMAGE_API_URL,
            null,
            { jsonArray ->
                val url = if (jsonArray.length() > 0) jsonArray.getJSONObject(0).optString("url") else ""
                if (url.isBlank()) {
                    errorMessage = "TheCatAPI повернув порожній URL"
                    imageDone = true
                    notifyIfReady()
                    return@JsonArrayRequest
                }
                loadedUrl = url

                // 3. Volley ImageRequest -> завантаження самого Bitmap зображення кота
                val bitmapRequest = ImageRequest(
                    url,
                    { bitmap ->
                        loadedBitmap = bitmap
                        imageDone = true
                        notifyIfReady()
                    },
                    1080,
                    1080,
                    ImageView.ScaleType.CENTER_CROP,
                    Bitmap.Config.RGB_565,
                    { imgError ->
                        errorMessage = "Помилка фото: ${imgError.localizedMessage ?: "не вдалося завантажити"}"
                        imageDone = true
                        notifyIfReady()
                    }
                ).apply { tag = VOLLEY_TAG }

                requestQueue.add(bitmapRequest)
            },
            { error ->
                errorMessage = "Помилка TheCatAPI: ${error.localizedMessage ?: "немає мережі"}"
                imageDone = true
                notifyIfReady()
            }
        ).apply { tag = VOLLEY_TAG }

        requestQueue.add(factRequest)
        requestQueue.add(imageMetaRequest)
    }

    override fun onStop() {
        super.onStop()
        requestQueue.cancelAll(VOLLEY_TAG)
    }
}

@Composable
fun CatFactsVolleyScreen(
    onLoadRandomCat: ((fact: String?, imageBitmap: Bitmap?, imageUrl: String?, error: String?) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var factText by remember { mutableStateOf("Натисни кнопку вище, щоб завантажити випадковий факт і фото кота через Volley!") }
    var catBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var catImageUrl by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var loadCount by remember { mutableIntStateOf(0) }

    val bg = Color(0xFF0A0D14)
    val cardBg = Color(0xFF131926)
    val border = Color(0xFF243047)
    val accent = Color(0xFF38BDF8)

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
                            text = "Cat Facts • Volley",
                            color = Color.White,
                            fontFamily = ToyStoryFontFamily,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "catfact.ninja + thecatapi.com • Запитів: $loadCount",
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
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Кнопка завантаження випадкового факту + фото кота через Volley
            Button(
                onClick = {
                    isLoading = true
                    errorText = null
                    onLoadRandomCat { fact, bitmap, url, err ->
                        isLoading = false
                        if (fact != null) factText = fact
                        if (bitmap != null) catBitmap = bitmap
                        if (url != null) catImageUrl = url
                        errorText = err
                        if (err == null) loadCount += 1
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF04101B)
                )
            ) {
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = Color(0xFF04101B)
                        )
                        Text("Завантаження через Volley…", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = "🐾 Новий факт і фото кота (Volley)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (errorText != null) {
                Surface(
                    color = Color(0xFFE11D48).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE11D48).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚠ $errorText",
                        color = Color(0xFFFB7185),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 2. Текстове поле під кнопкою (випадковий факт із catfact.ninja)
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ВИПАДКОВИЙ ФАКТ ПРО КОТІВ (catfact.ninja/fact)",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = factText,
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 3. Зображення кота під текстовим полем (thecatapi.com через Volley ImageRequest)
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ВИПАДКОВЕ ФОТО КОТА (api.thecatapi.com)",
                        color = Color(0xFF34D399),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    val bmp = catBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Random Cat",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0F1522)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🐱 Тут з'явиться фото котика",
                                color = Color(0xFF64748B),
                                fontSize = 14.sp
                            )
                        }
                    }

                    if (!catImageUrl.isNullOrBlank()) {
                        Text(
                            text = catImageUrl!!,
                            color = Color(0xFF64748B),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
