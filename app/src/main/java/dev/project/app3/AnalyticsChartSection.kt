package dev.project.app3

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.BarLineChartBase
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IAxisValueFormatter
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import dev.project.app3.ui.theme.GoogleBodyFontFamily
import dev.project.app3.ui.theme.ToyStoryFontFamily

// ============================================================================
// ДАНІ ТА ВІЗУАЛІЗАЦІЯ ДІАГРАМ (MPAndroidChart v4.0.1)
// ============================================================================

enum class ChartDatasetType(
    val chipLabel: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val points: List<Pair<String, Float>>
) {
    BITCOIN_2013(
        chipLabel = "₿ Біткоїн з 2013",
        title = "Курс Bitcoin (BTC/USD)",
        subtitle = "Історична динаміка з 2013 по 2026 рік",
        accentColor = Color(0xFFF59E0B),
        points = listOf(
            "2013" to 135f,
            "2014" to 320f,
            "2015" to 430f,
            "2016" to 960f,
            "2017" to 13850f,
            "2018" to 3740f,
            "2019" to 7190f,
            "2020" to 28990f,
            "2021" to 47680f,
            "2022" to 16540f,
            "2023" to 42260f,
            "2024" to 98628.8f,
            "2025" to 104500f,
            "2026" to 112400f
        )
    ),
    USD_UAH_1996(
        chipLabel = "$ Долар з 1996",
        title = "Курс Долара (USD/UAH)",
        subtitle = "Офіційна динаміка курсу з 1996 по 2026 рік",
        accentColor = Color(0xFF10B981),
        points = listOf(
            "1996" to 1.76f,
            "1998" to 3.43f,
            "2000" to 5.43f,
            "2004" to 5.31f,
            "2008" to 7.70f,
            "2012" to 7.99f,
            "2014" to 15.77f,
            "2016" to 27.19f,
            "2018" to 27.69f,
            "2020" to 28.27f,
            "2022" to 36.57f,
            "2024" to 41.50f,
            "2025" to 42.10f,
            "2026" to 42.85f
        )
    )
}

enum class ChartVisualMode(val label: String) {
    LINE("📈 Лінійна"),
    BAR("📊 Стовпчаста")
}

private fun formatChartValue(dataset: ChartDatasetType, value: Float): String {
    return when (dataset) {
        ChartDatasetType.BITCOIN_2013 -> {
            if (value >= 1000f) "$%,.0f".format(value) else "$%.0f".format(value)
        }
        ChartDatasetType.USD_UAH_1996 -> "%.2f ₴".format(value)
    }
}

private fun formatAxisValue(dataset: ChartDatasetType, value: Float): String {
    return when (dataset) {
        ChartDatasetType.BITCOIN_2013 -> {
            if (value >= 1000f) "$${(value / 1000f).toInt()}k" else "$${value.toInt()}"
        }
        ChartDatasetType.USD_UAH_1996 -> "${value.toInt()}₴"
    }
}

@Composable
fun AnalyticsChartCard(
    palette: WishPalette,
    isDarkTheme: Boolean
) {
    var selectedDataset by remember { mutableStateOf(ChartDatasetType.BITCOIN_2013) }
    var chartMode by remember { mutableStateOf(ChartVisualMode.LINE) }
    var selectedPointInfo by remember { mutableStateOf<String?>(null) }
    var showFullscreen by remember { mutableStateOf(false) }

    val latestPoint = selectedDataset.points.last()
    val peakPoint = selectedDataset.points.maxByOrNull { it.second } ?: latestPoint

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Заголовок і кнопка розгортання
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MPANDROIDCHART V4.0.1 • АНАЛІТИКА",
                        color = selectedDataset.accentColor,
                        fontFamily = GoogleBodyFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = selectedDataset.title,
                        color = palette.textPrimary,
                        fontFamily = ToyStoryFontFamily,
                        fontSize = 19.sp
                    )
                    Text(
                        text = selectedDataset.subtitle,
                        color = palette.textSecondary,
                        fontFamily = GoogleBodyFontFamily,
                        fontSize = 11.sp
                    )
                }

                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showFullscreen = true }
                ) {
                    Text(
                        text = "⛶",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }

            // Перемикачі набору даних (BTC / USD)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChartDatasetType.entries.forEach { ds ->
                    val active = ds == selectedDataset
                    val bg by animateColorAsState(
                        if (active) ds.accentColor else palette.surfaceVariant,
                        label = "dsChip"
                    )
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                selectedDataset = ds
                                selectedPointInfo = null
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = ds.chipLabel,
                                color = if (active) Color.White else palette.textPrimary,
                                fontFamily = GoogleBodyFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Перемикачі типу діаграми (Лінійна / Стовпчаста)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChartVisualMode.entries.forEach { mode ->
                    val active = mode == chartMode
                    Surface(
                        color = if (active) palette.primaryAccent else palette.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) palette.primaryAccent else palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                chartMode = mode
                                selectedPointInfo = null
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        ) {
                            Text(
                                text = mode.label,
                                color = if (active) palette.surface else palette.textSecondary,
                                fontFamily = GoogleBodyFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Інфо-бейдж вибраної точки або пікового значення
            Surface(
                color = palette.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPointInfo ?: "Пік (${peakPoint.first}): ${formatChartValue(selectedDataset, peakPoint.second)}",
                        color = palette.textPrimary,
                        fontFamily = GoogleBodyFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "2026: ${formatChartValue(selectedDataset, latestPoint.second)}",
                        color = selectedDataset.accentColor,
                        fontFamily = GoogleBodyFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Діаграма MPAndroidChart
            MpAndroidChartBox(
                dataset = selectedDataset,
                mode = chartMode,
                palette = palette,
                isDarkTheme = isDarkTheme,
                onPointSelected = { year, value ->
                    selectedPointInfo = "$year рік • ${formatChartValue(selectedDataset, value)}"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            )
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = palette.background,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedDataset.title,
                                color = palette.textPrimary,
                                fontFamily = ToyStoryFontFamily,
                                fontSize = 22.sp
                            )
                            Text(
                                text = selectedPointInfo ?: selectedDataset.subtitle,
                                color = palette.textSecondary,
                                fontFamily = GoogleBodyFontFamily,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = { showFullscreen = false },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = palette.surface
                            )
                        ) {
                            Text("Закрити", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChartDatasetType.entries.forEach { ds ->
                            val active = ds == selectedDataset
                            Surface(
                                color = if (active) ds.accentColor else palette.surface,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (active) ds.accentColor else palette.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        selectedDataset = ds
                                        selectedPointInfo = null
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                                    Text(
                                        text = ds.chipLabel,
                                        color = if (active) Color.White else palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChartVisualMode.entries.forEach { mode ->
                            val active = mode == chartMode
                            Surface(
                                color = if (active) palette.primaryAccent else palette.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) palette.primaryAccent else palette.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        chartMode = mode
                                        selectedPointInfo = null
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = mode.label,
                                        color = if (active) palette.surface else palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        MpAndroidChartBox(
                            dataset = selectedDataset,
                            mode = chartMode,
                            palette = palette,
                            isDarkTheme = isDarkTheme,
                            onPointSelected = { year, value ->
                                selectedPointInfo = "$year рік • ${formatChartValue(selectedDataset, value)}"
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MpAndroidChartBox(
    dataset: ChartDatasetType,
    mode: ChartVisualMode,
    palette: WishPalette,
    isDarkTheme: Boolean,
    onPointSelected: (String, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textColorInt = palette.textSecondary.toArgb()
    val gridColorInt = palette.border.copy(alpha = if (isDarkTheme) 0.55f else 0.8f).toArgb()
    val accentInt = dataset.accentColor.toArgb()
    val surfaceInt = palette.surface.toArgb()
    val labels = remember(dataset) { dataset.points.map { it.first } }

    when (mode) {
        ChartVisualMode.LINE -> {
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    LineChart(ctx).apply {
                        configureCommonChartAxes(this, textColorInt, gridColorInt)
                    }
                },
                update = { chart ->
                    configureCommonChartAxes(chart, textColorInt, gridColorInt)
                    chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                    chart.axisLeft.valueFormatter = IAxisValueFormatter { value, _ ->
                        formatAxisValue(dataset, value)
                    }

                    // Лінія максимуму (як на зразку)
                    chart.axisLeft.removeAllLimitLines()
                    val peakVal = dataset.points.maxOf { it.second }
                    val limitLine = LimitLine(peakVal, formatChartValue(dataset, peakVal)).apply {
                        lineWidth = 1.2f
                        enableDashedLine(10f, 8f, 0f)
                        lineColor = AndroidColor.parseColor("#3B82F6")
                        textColor = AndroidColor.parseColor("#3B82F6")
                        textSize = 10f
                        labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                    }
                    chart.axisLeft.addLimitLine(limitLine)

                    val entries = dataset.points.mapIndexed { idx, (_, value) ->
                        Entry<String>(idx.toFloat(), value, null, labels[idx])
                    }

                    val dataSet = LineDataSet<String>(entries, dataset.title).apply {
                        color = accentInt
                        lineWidth = 2.6f
                        isDrawCirclesEnabled = true
                        circleColors = listOf(accentInt)
                        circleRadius = 4.2f
                        isDrawCircleHoleEnabled = true
                        circleHoleRadius = 2.1f
                        circleHoleColor = surfaceInt
                        isDrawValuesEnabled = false
                        this.mode = LineDataSet.Mode.CUBIC_BEZIER
                        cubicIntensity = 0.18f
                        highlightColor = AndroidColor.parseColor("#38BDF8")
                        isDrawFilledEnabled = true
                        fillDrawable = GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            intArrayOf(
                                (accentInt and 0x00FFFFFF) or 0x55000000,
                                (accentInt and 0x00FFFFFF) or 0x05000000
                            )
                        )
                    }

                    chart.data = LineData(dataSet)
                    chart.onChartValueSelectedListener = object : OnChartValueSelectedListener {
                        override fun onValueSelected(e: Entry<*>, h: Highlight) {
                            val idx = e.x.toInt().coerceIn(labels.indices)
                            val year = labels[idx]
                            onPointSelected(year, e.y)
                            Toast.makeText(
                                context,
                                "$year: ${formatChartValue(dataset, e.y)}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        override fun onNothingSelected() = Unit
                    }
                    chart.animateXY(700, 700)
                    chart.invalidate()
                }
            )
        }

        ChartVisualMode.BAR -> {
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    BarChart(ctx).apply {
                        configureCommonChartAxes(this, textColorInt, gridColorInt)
                        isFitBarsEnabled = true
                    }
                },
                update = { chart ->
                    configureCommonChartAxes(chart, textColorInt, gridColorInt)
                    chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                    chart.axisLeft.valueFormatter = IAxisValueFormatter { value, _ ->
                        formatAxisValue(dataset, value)
                    }
                    chart.axisLeft.removeAllLimitLines()

                    val entries = dataset.points.mapIndexed { idx, (_, value) ->
                        BarEntry<String>(idx.toFloat(), value, null, labels[idx])
                    }

                    val dataSet = BarDataSet<String>(entries, dataset.title).apply {
                        colors = listOf(accentInt)
                        isDrawValuesEnabled = false
                        barCornerRadius = 8f
                        highlightAlpha = 90
                    }

                    chart.data = BarData(dataSet).apply {
                        barWidth = 0.62f
                    }
                    chart.isFitBarsEnabled = true
                    chart.onChartValueSelectedListener = object : OnChartValueSelectedListener {
                        override fun onValueSelected(e: Entry<*>, h: Highlight) {
                            val idx = e.x.toInt().coerceIn(labels.indices)
                            val year = labels[idx]
                            onPointSelected(year, e.y)
                            Toast.makeText(
                                context,
                                "$year: ${formatChartValue(dataset, e.y)}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        override fun onNothingSelected() = Unit
                    }
                    chart.animateY(750)
                    chart.invalidate()
                }
            )
        }
    }
}

private fun configureCommonChartAxes(
    chart: BarLineChartBase<*>,
    textColorInt: Int,
    gridColorInt: Int
) {
    chart.setBackgroundColor(AndroidColor.TRANSPARENT)
    chart.description.isEnabled = false
    chart.legend.apply {
        isEnabled = true
        textColor = textColorInt
        textSize = 11f
    }
    chart.isTouchEnabled = true
    chart.isDragXEnabled = true
    chart.isDragYEnabled = true
    chart.isScaleXEnabled = true
    chart.isScaleYEnabled = true
    chart.isPinchZoomEnabled = true
    chart.setExtraOffsets(4f, 8f, 8f, 4f)

    chart.xAxis.apply {
        position = XAxis.XAxisPosition.BOTTOM
        isDrawGridLinesEnabled = false
        isDrawAxisLineEnabled = true
        axisLineColor = gridColorInt
        textColor = textColorInt
        textSize = 10f
        granularity = 1f
        labelRotationAngle = -25f
        labelCount = 7
    }

    chart.axisLeft.apply {
        isDrawGridLinesEnabled = true
        gridColor = gridColorInt
        enableGridDashedLine(8f, 8f, 0f)
        isDrawAxisLineEnabled = false
        textColor = textColorInt
        textSize = 10f
        axisMinimum = 0f
    }

    chart.axisRight.isEnabled = false
}
