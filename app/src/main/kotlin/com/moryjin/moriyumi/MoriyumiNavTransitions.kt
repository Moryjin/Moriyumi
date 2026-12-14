package com.moryjin.moriyumi

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import com.moryjin.moriyumi.core.ui.components.MoriyumiMotion

internal object MoriyumiNavTransitions {
    fun AnimatedContentTransitionScope<NavBackStackEntry>.enterTransition(
        tabRoutes: Set<String>,
        isRtl: Boolean,
    ): EnterTransition {
        val from = initialState.destination.route
        val to = targetState.destination.route
        if (from in tabRoutes && to in tabRoutes) {
            return fadeIn(tween(190, easing = MoriyumiMotion.EaseOut)) +
                scaleIn(initialScale = 0.975f, animationSpec = tween(210, easing = MoriyumiMotion.EaseOut))
        }
        val sign = if (isRtl) -1 else 1
        return slideInHorizontally(
            animationSpec = tween(260, easing = MoriyumiMotion.NavCurve),
            initialOffsetX = { (it * 0.22f * sign).toInt() },
        ) + fadeIn(tween(180, easing = MoriyumiMotion.EaseOut)) +
            scaleIn(initialScale = 0.975f, animationSpec = tween(260, easing = MoriyumiMotion.NavCurve))
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.exitTransition(
        tabRoutes: Set<String>,
        isRtl: Boolean,
    ): ExitTransition {
        val from = initialState.destination.route
        val to = targetState.destination.route
        if (from in tabRoutes && to in tabRoutes) {
            return fadeOut(tween(140, easing = MoriyumiMotion.EaseOut)) +
                scaleOut(targetScale = 0.985f, animationSpec = tween(140, easing = MoriyumiMotion.EaseOut))
        }
        val sign = if (isRtl) 1 else -1
        return slideOutHorizontally(
            animationSpec = tween(220, easing = MoriyumiMotion.NavCurve),
            targetOffsetX = { (it * 0.12f * sign).toInt() },
        ) + scaleOut(targetScale = 0.965f, animationSpec = tween(220, easing = MoriyumiMotion.NavCurve)) +
            fadeOut(tween(160, easing = MoriyumiMotion.EaseOut))
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnterTransition(
        tabRoutes: Set<String>,
        isRtl: Boolean,
    ): EnterTransition {
        val from = initialState.destination.route
        val to = targetState.destination.route
        if (from in tabRoutes && to in tabRoutes) {
            return fadeIn(tween(160, easing = MoriyumiMotion.EaseOut))
        }
        val sign = if (isRtl) 1 else -1
        return slideInHorizontally(
            animationSpec = tween(200, easing = MoriyumiMotion.NavCurve),
            initialOffsetX = { (it * 0.10f * sign).toInt() },
        ) + scaleIn(initialScale = 0.975f, animationSpec = tween(200, easing = MoriyumiMotion.NavCurve)) +
            fadeIn(tween(150, easing = MoriyumiMotion.EaseOut))
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popExitTransition(
        tabRoutes: Set<String>,
        isRtl: Boolean,
    ): ExitTransition {
        val from = initialState.destination.route
        val to = targetState.destination.route
        if (from in tabRoutes && to in tabRoutes) {
            return fadeOut(tween(120, easing = MoriyumiMotion.EaseOut))
        }
        val sign = if (isRtl) -1 else 1
        return slideOutHorizontally(
            animationSpec = tween(190, easing = MoriyumiMotion.NavCurve),
            targetOffsetX = { (it * 0.20f * sign).toInt() },
        ) + fadeOut(tween(140, easing = MoriyumiMotion.EaseOut))
    }
}
