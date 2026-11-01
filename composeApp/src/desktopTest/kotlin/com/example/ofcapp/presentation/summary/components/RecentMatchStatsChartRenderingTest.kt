package com.example.ofcapp.presentation.summary.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class RecentMatchStatsChartRenderingTest {
    @Test
    fun areaFillStopsAtZeroAndLeavesTheNegativeRangeUntinted() {
        listOf(false, true).forEach { dark ->
            val scene = ImageComposeScene(width = 720, height = 440, density = Density(2f)) {
                AppTheme(ProfileThemeColorMode.GREEN, dark) {
                    PollAverageLineChart(
                        titleAndSelectorsAreVisible = false,
                        values = listOf(4.0, 4.0),
                        axisMinimum = -0.1,
                        axisMaximum = 4.1,
                        yAxisLabels = listOf("4", "3", "2", "1", "0"),
                        yAxisValues = listOf(4.0, 3.0, 2.0, 1.0, 0.0),
                        showXAxisLabels = false,
                        showPointMarkers = true,
                        emphasizeZeroLine = true,
                        fillToZeroLine = true,
                    )
                }
            }
            try {
                scene.render(0).close()
                scene.render(1_000_000_000L).close()
                scene.render(2_000_000_000L).use { image ->
                    image.encodeToData(EncodedImageFormat.PNG)!!.use { data ->
                        val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                        for (y in 372..378) {
                            assertTrue(
                                bitmap.getRGB(360, y) == bitmap.getRGB(705, y),
                                "The range below zero must match the unfilled background (dark=$dark, y=$y)",
                            )
                        }
                        assertTrue(bitmap.getRGB(360, 250) != bitmap.getRGB(705, 250), "The area above zero must retain its fill")
                    }
                }
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun zeroLineIsThreeDpThickWithoutChangingOtherGridLines() {
        listOf(-0.1 to 4.1, 0.0 to 100.0).forEach { (minimum, maximum) ->
            fun render(emphasize: Boolean): java.awt.image.BufferedImage {
                val scene = ImageComposeScene(width = 720, height = 440, density = Density(2f)) {
                    AppTheme(ProfileThemeColorMode.GREEN, true) {
                        PollAverageLineChart(
                            titleAndSelectorsAreVisible = false,
                            values = listOf(maximum),
                            axisMinimum = minimum,
                            axisMaximum = maximum,
                            showXAxisLabels = false,
                            showPointMarkers = true,
                            emphasizeZeroLine = emphasize,
                        )
                    }
                }
                try {
                    scene.render(0).use { image ->
                        image.encodeToData(EncodedImageFormat.PNG)!!.use { data ->
                            return ImageIO.read(ByteArrayInputStream(data.bytes))
                        }
                    }
                } finally {
                    scene.close()
                }
            }

            val normal = render(false)
            val emphasized = render(true)
            val zeroY = 32 + (1.0 - (0.0 - minimum) / (maximum - minimum)) * (440 - 32 - 64)
            val changedRows = (0 until normal.height).filter { y -> normal.getRGB(360, y) != emphasized.getRGB(360, y) }
            assertTrue(changedRows.size in 6..8, "Expected a 3 dp zero line at density 2, changed rows: $changedRows")
            assertTrue(changedRows.all { kotlin.math.abs(it - zeroY) <= 4 }, "Only the zero line should change")
        }
    }

    @Test
    fun emptyChartWithNoEmptyMessageRendersNothing() {
        val scene = ImageComposeScene(width = 360, height = 220, density = Density(1f)) {
            AppTheme(ProfileThemeColorMode.GREEN, true) {
                PollAverageLineChart(
                    titleAndSelectorsAreVisible = false,
                    values = emptyList(),
                    showXAxisLabels = false,
                    showPointMarkers = true,
                    emptyMessage = null,
                )
            }
        }
        try {
            scene.render().use { image ->
                image.encodeToData(EncodedImageFormat.PNG)!!.use { data ->
                    val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                    val hasVisiblePixel = (0 until bitmap.height).any { y ->
                        (0 until bitmap.width).any { x -> bitmap.getRGB(x, y) ushr 24 != 0 }
                    }
                    assertFalse(hasVisiblePixel)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun emptyMatchStatsHideTheHeadingAndFiltersAsWell() {
        val scene = ImageComposeScene(width = 360, height = 440, density = Density(1f)) {
            AppTheme(ProfileThemeColorMode.GREEN, true) {
                RecentMatchStatsChart(
                    state = RecentMatchStatsChartState(),
                    onMetricSelected = {},
                )
            }
        }
        try {
            scene.render().use { image ->
                image.encodeToData(EncodedImageFormat.PNG)!!.use { data ->
                    val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                    val hasVisiblePixel = (0 until bitmap.height).any { y ->
                        (0 until bitmap.width).any { x -> bitmap.getRGB(x, y) ushr 24 != 0 }
                    }
                    assertFalse(hasVisiblePixel)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun everyMatchHasAVisibleTwelveDpMarkerIncludingZeroAndMaximumAcrossThemes() {
        verifyMarkers(
            values = listOf(0.0, 2.0, 1.0, 0.0, 4.0),
            minimum = -0.1,
            maximum = 4.1,
            labels = listOf("4", "3", "2", "1", "0"),
            name = "counts",
        )
    }

    @Test
    fun passRateMarkersStayVisibleAtBothEndsOfTheZeroToHundredScale() {
        verifyMarkers(
            values = listOf(0.0, 80.0, 60.0, 100.0),
            minimum = 0.0,
            maximum = 100.0,
            labels = listOf("100%", "80%", "60%", "40%", "20%", "0%"),
            name = "passes",
        )
    }

    @Test
    fun aSingleZeroValueIsStillShownAsATwelveDpCircle() {
        verifyMarkers(
            values = listOf(0.0),
            minimum = -0.1,
            maximum = 0.1,
            labels = listOf("0"),
            name = "single",
        )
    }

    private fun verifyMarkers(
        values: List<Double>,
        minimum: Double,
        maximum: Double,
        labels: List<String>,
        name: String,
    ) {
        ProfileThemeColorMode.entries.forEach { mode ->
            listOf(false, true).forEach { dark ->
                var pointColor = 0
                val scene = ImageComposeScene(width = 720, height = 440, density = Density(2f)) {
                    AppTheme(mode, dark) {
                        pointColor = MaterialTheme.colorScheme.primary.toArgb()
                        PollAverageLineChart(
                            titleAndSelectorsAreVisible = false,
                            values = values,
                            axisMinimum = minimum,
                            axisMaximum = maximum,
                            yAxisLabels = labels,
                            yAxisValues = labels.map { if (it.isEmpty()) minimum else it.removeSuffix("%").toDouble() },
                            showXAxisLabels = false,
                            showPointMarkers = true,
                        )
                    }
                }
                try {
                    scene.render(0).close()
                    scene.render(1_000_000_000L).close()
                    scene.render(2_000_000_000L).use { image ->
                        System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                            val output = File(directory).apply { mkdirs() }
                            image.encodeToData(EncodedImageFormat.PNG)?.use { data ->
                                File(output, "match-chart-$name-${mode.name}-${if (dark) "dark" else "light"}.png").writeBytes(data.bytes)
                            }
                        }
                        image.encodeToData(EncodedImageFormat.PNG)!!.use { data ->
                            val bitmap = ImageIO.read(ByteArrayInputStream(data.bytes))
                            values.forEachIndexed { index, value ->
                                val fraction = if (values.size == 1) 0.5 else index.toDouble() / values.lastIndex
                                val x = (88 + (720 - 88 - 32) * fraction).toInt()
                                val y = (32 + (1.0 - (value - minimum) / (maximum - minimum)) * (440 - 32 - 64)).toInt()
                                var matchingPixels = 0
                                for (px in x - 11..x + 11) {
                                    for (py in y - 11..y + 11) {
                                        if (bitmap.getRGB(px, py) == pointColor) matchingPixels++
                                    }
                                }
                                assertTrue(
                                    matchingPixels >= 150,
                                    "$mode / dark=$dark: marker $index must contain a 12 dp disc, found $matchingPixels",
                                )
                            }
                        }
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }
}
