package androidx.lifecycle

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

@Suppress("FunctionName")
fun dynamicDarkColorScheme(@Suppress("UNUSED_PARAMETER") context: android.content.Context): ColorScheme =
    darkColorScheme()

@Suppress("FunctionName")
fun dynamicLightColorScheme(@Suppress("UNUSED_PARAMETER") context: android.content.Context): ColorScheme =
    lightColorScheme()

