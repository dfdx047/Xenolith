// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [block] on the IO dispatcher, its outcome (any exception, as [runCatching] keeps it) in the result. */
suspend fun <T> ioCatching(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching { block() } }
