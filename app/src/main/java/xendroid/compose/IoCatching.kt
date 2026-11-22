package xendroid.compose

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [block] on the IO dispatcher, its outcome (any exception, as [runCatching] keeps it) in the result. */
suspend fun <T> ioCatching(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching { block() } }
