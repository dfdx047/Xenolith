package xendroid.compose.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** The activity behind this context, unwrapping [ContextWrapper]s (themes, locales); null when none. */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
