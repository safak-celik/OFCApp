package com.example.ofcapp.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.onboarding_1_0
import ofcapp.composeapp.generated.resources.onboarding_1_1
import ofcapp.composeapp.generated.resources.onboarding_2_0
import ofcapp.composeapp.generated.resources.onboarding_2_1
import ofcapp.composeapp.generated.resources.onboarding_3_0
import ofcapp.composeapp.generated.resources.onboarding_3_1
import ofcapp.composeapp.generated.resources.onboarding_3_2
import ofcapp.composeapp.generated.resources.onboarding_4_0
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

// ---------------------------------------------------------------------------
// Datenmodell für eine Tour-Seite
// ---------------------------------------------------------------------------

private data class TourPageData(
    val title: String,
    val description: String,
    val images: List<DrawableResource>,
    val buttonText: String,
)

private val tourPages = listOf(
    TourPageData(
        title = "Club-Team-Rating App",
        description = "Nimm an der Bewertungsrunde deines Teams teil. Sobald das Rating aktiv ist, könnt ihr gemeinsam die Leistungen jedes einzelnen Spielers bewerten.",
        images = listOf(
            Res.drawable.onboarding_1_0,
            Res.drawable.onboarding_1_1,
        ),
        buttonText = "Weiter",
    ),
    TourPageData(
        title = "Analysiere jede Leistung",
        description = "Behalte den Überblick über den Team-Schnitt, checke deine erhaltenen Einzelstimmen und verfolge die Entwicklung in der detaillierten Formkurve.",
        images = listOf(
            Res.drawable.onboarding_2_0,
            Res.drawable.onboarding_2_1,
        ),
        buttonText = "Weiter",
    ),
    TourPageData(
        title = "Verfügbarkeit & Planung",
        description = "Plane eure nächsten Sessions ohne langes Hin und Her im Chat. Starte einfach eine Umfrage, um abzuchecken, wer wann verfügbar ist, und koordiniere den nächsten Spieltag perfekt mit deinem Squad.",
        images = listOf(
            Res.drawable.onboarding_3_0,
            Res.drawable.onboarding_3_1,
            Res.drawable.onboarding_3_2,
        ),
        buttonText = "Weiter",
    ),
    TourPageData(
        title = " Euer Team",
        description = "Behaltet eure Club Statistiken immer im Blick",
        images = listOf(Res.drawable.onboarding_4_0),
        buttonText = "Zum Login",
    ),
)

// ---------------------------------------------------------------------------
// Haupt-Screen
// ---------------------------------------------------------------------------

@Composable
fun AppTourScreen(onFinishTour: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { tourPages.size })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pageIndex ->
                TourPageContent(
                    page = tourPages[pageIndex],
                    onButtonClick = {
                        if (pageIndex < tourPages.lastIndex) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pageIndex + 1)
                            }
                        } else {
                            onFinishTour()
                        }
                    },
                )
            }

            // Seiten-Indikator-Punkte
            PagerDotIndicator(
                pagerState = pagerState,
                pageCount = tourPages.size,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Inhalt einer einzelnen Tour-Seite
// ---------------------------------------------------------------------------

@Composable
private fun TourPageContent(
    page: TourPageData,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        // Titel
        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

        // Beschreibung
        Text(
            text = page.description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        // Screenshot-Bereich – nimmt den meisten verfügbaren Platz ein
        TourPageImages(
            images = page.images,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        // Action-Button
        PrimaryButton(
            text = page.buttonText,
            onClick = onButtonClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---------------------------------------------------------------------------
// Screenshot-Layout (1 / 2 / 3 Bilder)
// ---------------------------------------------------------------------------

@Composable
private fun TourPageImages(
    images: List<DrawableResource>,
    modifier: Modifier = Modifier,
) {
    when (images.size) {
        1 -> {
            // Einzelnes Bild – zentriert, volle Breite
            Image(
                painter = painterResource(images[0]),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier.padding(horizontal = 8.dp)
            )
        }

        2 -> {
            // Zwei Bilder nebeneinander
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                images.forEach { imageRes ->
                    Image(
                        painter = painterResource(imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(4.dp),
                    )
                }
            }
        }

        3 -> {
            // Erstes Bild oben (volle Breite), zwei weitere unten nebeneinander
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    images.take(2).forEach { imageRes ->
                        Image(
                            painter = painterResource(imageRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                Image(
                    painter = painterResource(images[2]),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                )
            }
        }

        else -> {
            // Fallback: alle Bilder nebeneinander
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                images.forEach { imageRes ->
                    Image(
                        painter = painterResource(imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(4.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pager-Punkt-Indikator
// ---------------------------------------------------------------------------

@Composable
 fun PagerDotIndicator(
    pagerState: PagerState,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isSelected = pagerState.currentPage == index
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(if (isSelected) 10.dp else 7.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        },
                    ),
            )
            if (index < pageCount - 1) Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

