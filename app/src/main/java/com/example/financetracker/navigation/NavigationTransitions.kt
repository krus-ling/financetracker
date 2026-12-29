package com.example.financetracker.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.unveilIn
import androidx.compose.animation.veilOut
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset

/**
 * Централизованные анимации переходов между экранами для [androidx.navigation3.ui.NavDisplay].
 *
 * Обеспечивают единое направление движения при открытии экранов (справа налево с параллаксом и затемнением)
 * и при возврате как по кнопке в интерфейсе, так и через системный жест или кнопку «Назад» (слева направо).
 */
@OptIn(ExperimentalAnimationApi::class)
internal object NavigationTransitions {

    internal val OneUiEasing: Easing = CubicBezierEasing(0.33f, 0f, 0.20f, 1f)

    private const val PUSH_DURATION_MS = 400
    private const val POP_DURATION_MS = 360
    private const val PREDICTIVE_POP_DURATION_MS = 220
    private const val PARALLAX_OFFSET_FRACTION = 0.30f

    /**
     * Анимация перехода вперёд.
     *
     * Новый экран выезжает на 100%, а нижний отступает с параллаксом 30% под тёмной вуалью.
     */
    fun <S> horizontalPush(
        scrimColor: Color,
    ): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        val slideSpec = tween<IntOffset>(durationMillis = PUSH_DURATION_MS, easing = OneUiEasing)
        val veilSpec = tween<Color>(durationMillis = PUSH_DURATION_MS, easing = OneUiEasing)

        val enter = slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = slideSpec
        )
        val exit = slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = slideSpec,
            targetOffset = { (it * PARALLAX_OFFSET_FRACTION).toInt() }
        ) + veilOut(
            animationSpec = veilSpec,
            targetColor = scrimColor
        )

        enter togetherWith exit
    }

    /**
     * Анимация возврата назад по стрелке в TopAppBar или нажатию системной кнопки «Назад».
     */
    fun <S> horizontalPop(
        scrimColor: Color,
    ): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        horizontalPopTransform(
            durationMillis = POP_DURATION_MS,
            easing = OneUiEasing,
            scrimColor = scrimColor
        )
    }

    /**
     * Анимация возврата назад при жесте Predictive Back от края экрана.
     *
     * Использует [LinearEasing], чтобы экран двигался синхронно с прогрессом жеста Back.
     */
    fun <S> horizontalPredictivePop(
        scrimColor: Color,
    ): AnimatedContentTransitionScope<S>.(Int) -> ContentTransform = {
        horizontalPopTransform(
            durationMillis = PREDICTIVE_POP_DURATION_MS,
            easing = LinearEasing,
            scrimColor = scrimColor
        )
    }

    private fun <S> AnimatedContentTransitionScope<S>.horizontalPopTransform(
        durationMillis: Int,
        easing: Easing,
        scrimColor: Color
    ): ContentTransform {
        val slideSpec = tween<IntOffset>(durationMillis = durationMillis, easing = easing)
        val veilSpec = tween<Color>(durationMillis = durationMillis, easing = easing)

        val enter = slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = slideSpec,
            initialOffset = { (it * PARALLAX_OFFSET_FRACTION).toInt() }
        ) + unveilIn(
            animationSpec = veilSpec,
            initialColor = scrimColor
        )
        val exit = slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = slideSpec
        )

        return enter togetherWith exit
    }
}