package com.github.livingwithhippos.nullseek.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** True when the user asked the app to skip its own animations (Settings, Accessibility). */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** [default], or no animation when motion is reduced. Defaults match AnimatedVisibility's own. */
@Composable
@ReadOnlyComposable
fun reducedEnter(default: EnterTransition = fadeIn() + expandVertically()): EnterTransition =
    if (LocalReduceMotion.current) EnterTransition.None else default

/** [default], or no animation when motion is reduced. Defaults match AnimatedVisibility's own. */
@Composable
@ReadOnlyComposable
fun reducedExit(default: ExitTransition = fadeOut() + shrinkVertically()): ExitTransition =
    if (LocalReduceMotion.current) ExitTransition.None else default
