package xendroid.compose

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes

/** Shows [text] in a short toast, or a long one when [long]. */
fun Context.toast(text: CharSequence, long: Boolean = false) =
    Toast.makeText(this, text, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()

/** Shows the string [res] in a short toast, or a long one when [long]. */
fun Context.toast(@StringRes res: Int, long: Boolean = false) = toast(getString(res), long)
