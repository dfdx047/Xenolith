package xendroid.compose.updater

/**
 * Release identity read from a tag. CI tags releases `XenDroid-v<versionCode>-<sha>`;
 * older tags were `XenDroid-<sha>` and carry no ordering information.
 */
data class ReleaseTag(val versionCode: Int?, val commit: String)

fun parseReleaseTag(tag: String): ReleaseTag? {
    val trimmed = tag.trim()
    val body = trimmed.removePrefix("Xenolith-").removePrefix("XenDroid-")
    Regex("v([0-9]{1,9})-([0-9a-fA-F]{7,40})").matchEntire(body)?.let {
        return ReleaseTag(it.groupValues[1].toInt(), it.groupValues[2].lowercase())
    }
    // SemVer tags (e.g. v0.1-beta, v0.2.0, v1.0.0) map to major*10000 + minor*100 + patch
    // so v0.1-beta -> 100, v0.2-beta -> 200, v0.2.1 -> 201, v1.0.0 -> 10000.
    Regex("v?([0-9]{1,2})\\.([0-9]{1,2})(?:\\.([0-9]{1,2}))?(?:-[0-9A-Za-z._-]+)?").matchEntire(body)?.let {
        val major = it.groupValues[1].toInt()
        val minor = it.groupValues[2].toInt()
        val patch = it.groupValues[3].takeIf { s -> s.isNotEmpty() }?.toInt() ?: 0
        return ReleaseTag(major * 10000 + minor * 100 + patch, trimmed.lowercase())
    }
    Regex("([0-9a-fA-F]{7,40})").matchEntire(body)?.let { return ReleaseTag(null, it.groupValues[1].lowercase()) }
    return null
}

/**
 * Only an older build of the SAME channel is offered an update: the published feed
 * holds the regular `.fork` package, which cannot replace a debug or `.fork.opt`
 * test install anyway. Without a version code on both sides nothing is offered —
 * a different commit is not necessarily a newer one.
 */
fun isUpdateFor(release: ReleaseTag, installedVersionCode: Int, installedCommit: String): Boolean {
    val remote = release.versionCode ?: return false
    if (installedVersionCode <= 1) return false   // local build without CI numbering
    return remote > installedVersionCode && !installedCommit.startsWith(release.commit)
}
