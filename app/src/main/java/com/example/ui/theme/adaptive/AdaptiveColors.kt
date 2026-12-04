package com.example.ui.theme.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalTroveColors

val PorcelainBeige: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.canvas

val PorcelainSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.surface

val PorcelainCard: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.card

val SandBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.border

val DeepPlum: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.inkPrimary

val MutedPlum: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.inkMuted

val RoyalAmethyst: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.accentPrimary

val HeatherSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.accentSoft

val ElectricLemon: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.lemon

val ElectricLemonSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.lemonSoft

val SageSuccess: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.success

val SageSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.successSoft

val AmberEstimate: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.warning

val AmberSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.warningSoft

val TerracottaAlert: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.alert

val TerracottaSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalTroveColors.current.alertSoft
