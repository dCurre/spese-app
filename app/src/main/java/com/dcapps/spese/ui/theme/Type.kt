package com.dcapps.spese.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

private val base = Typography()

/** Cifre tabellari ovunque: gli importi in colonna restano allineati. */
private fun TextStyle.tabular(weight: FontWeight? = fontWeight) =
    copy(fontFeatureSettings = "tnum", fontWeight = weight)

val Typography = base.copy(
    headlineLarge = base.headlineLarge.tabular(FontWeight.Bold),
    headlineMedium = base.headlineMedium.tabular(FontWeight.Bold),
    headlineSmall = base.headlineSmall.tabular(FontWeight.SemiBold),
    titleLarge = base.titleLarge.tabular(FontWeight.SemiBold),
    titleMedium = base.titleMedium.tabular(FontWeight.SemiBold),
    titleSmall = base.titleSmall.tabular(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.tabular(),
    bodyMedium = base.bodyMedium.tabular(),
    bodySmall = base.bodySmall.tabular(),
)
