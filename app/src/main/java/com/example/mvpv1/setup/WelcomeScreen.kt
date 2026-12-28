package com.example.mvpv1.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.BubbleInkSub
import com.example.mvpv1.ui.theme.BubbleInkTitle
import com.example.mvpv1.ui.theme.ProtectionGreen
import com.example.mvpv1.ui.theme.PureWhite

private val SkyFadeTop = Color(0xFFDCEAF0)
private val SkyFadeMid = Color(0xFFEBF3F5)
private val BtnShape = RoundedCornerShape(16.dp)

/** Finalized S0 Upper Classic welcome: uniform 32dp gaps, full-width Home v5 Fuji art, 76dp bottom air. */
@Composable
internal fun Flow.WelcomeScreen() {
    val scroll = rememberScrollState()
    var scrollDown by remember { mutableStateOf(false) }
    val isScrollable by remember { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val showCue by remember { derivedStateOf { isScrollable && scroll.value < scroll.maxValue - 24 } }
    LaunchedEffect(scrollDown) {
        if (scrollDown) {
            try {
                scroll.animateScrollTo(scroll.maxValue, tween(380))
            } finally {
                scrollDown = false
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minH = maxHeight
        val bottomPad = when {
            isScrollable -> 76.dp
            minH < 660.dp -> 28.dp
            else -> 76.dp
        }
        val gap = if (minH < 660.dp) 20.dp else 32.dp
        Column(
            Modifier.fillMaxWidth().heightIn(min = minH).verticalScroll(scroll, enabled = isScrollable)
                .padding(top = 28.dp, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.Bottom)
        ) {
            BrandLockup()
            FujiWelcomeBand()
            GreetingBlock()
            QuestionCard()
            WelcomeButtons(
                onFine = { tryNavigate(Page.Welcome) { choseSize = false; page = Page.Role } },
                onBigger = { tryNavigate(Page.Welcome) { page = Page.Size } }
            )
        }
        AnimatedVisibility(
            visible = showCue,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            ScrollCueOverlay { scrollDown = true }
        }
    }
}

@Composable
private fun BrandLockup() {
    Row(
        Modifier.padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(30.dp).background(ProtectionGreen.copy(alpha = 0.11f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(18.dp)) {
                val w = size.width; val h = size.height
                val shield = Path().apply {
                    moveTo(w * 0.5f, h * 0.06f); lineTo(w * 0.9f, h * 0.2f); lineTo(w * 0.9f, h * 0.55f)
                    quadraticTo(w * 0.88f, h * 0.82f, w * 0.5f, h * 0.96f)
                    quadraticTo(w * 0.12f, h * 0.82f, w * 0.1f, h * 0.55f); lineTo(w * 0.1f, h * 0.2f); close()
                }
                drawPath(shield, ProtectionGreen)
                val check = Path().apply { moveTo(w * 0.31f, h * 0.5f); lineTo(w * 0.45f, h * 0.65f); lineTo(w * 0.71f, h * 0.35f) }
                drawPath(check, BubbleCream, style = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Text(
            stringResource(R.string.app_name),
            color = ProtectionGreen,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp
        )
    }
}

@Composable
private fun FujiWelcomeBand() {
    Box(
        Modifier.fillMaxWidth().background(
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.26f to SkyFadeTop.copy(alpha = 0.72f),
                0.82f to SkyFadeMid.copy(alpha = 0.92f),
                1f to Color.Transparent
            )
        ).padding(top = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.bg_fuji_welcome),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.widthIn(max = 472.dp).fillMaxWidth().heightIn(max = 180.dp).aspectRatio(396f / 151f)
        )
    }
}

@Composable
private fun GreetingBlock() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.setup_welcome),
            Modifier.semantics { heading() },
            color = BubbleInkTitle,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.setup_greet),
            color = BubbleInkSub,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuestionCard() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        shape = BtnShape,
        color = BubbleCream,
        border = BorderStroke(1.5.dp, ProtectionGreen.copy(alpha = 0.24f)),
        shadowElevation = 1.dp
    ) {
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(stringResource(R.string.setup_question), color = BubbleInkTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(stringResource(R.string.setup_readable), color = BubbleInkSub, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WelcomeButtons(onFine: () -> Unit, onBigger: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(onClick = onFine, shape = BtnShape, color = ProtectionGreen, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button }) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.setup_fine), color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
        Surface(onClick = onBigger, shape = BtnShape, color = PureWhite, border = BorderStroke(1.5.dp, ProtectionGreen), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button }) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.setup_bigger), color = BubbleInkTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
