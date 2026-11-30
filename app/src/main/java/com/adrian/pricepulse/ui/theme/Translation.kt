package com.adrian.pricepulse.ui.theme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
@Composable fun tr(en: String, ro: String): String = localized(LocalContext.current, en, ro)
fun localized(context: android.content.Context, en: String, ro: String): String = if (context.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).getString("language", "ro") == "ro") ro else en
