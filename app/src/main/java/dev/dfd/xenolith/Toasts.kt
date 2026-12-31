// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes

/** Shows [text] in a short toast, or a long one when [long]. */
fun Context.toast(text: CharSequence, long: Boolean = false) =
    Toast.makeText(this, text, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()

/** Shows the string [res] in a short toast, or a long one when [long]. */
fun Context.toast(@StringRes res: Int, long: Boolean = false) = toast(getString(res), long)
