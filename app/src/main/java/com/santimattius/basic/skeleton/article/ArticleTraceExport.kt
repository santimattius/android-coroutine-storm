package com.santimattius.basic.skeleton.article

import java.io.File
import java.io.IOException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal const val ARTICLE_TRACE_FILE = "article-coroutines.perfetto-trace"

internal suspend fun writeArticleTrace(directory: File, record: suspend (File) -> Unit): File {
    if (!directory.isDirectory && !directory.mkdirs()) {
        throw IOException("Could not create article trace directory")
    }
    val partial = File.createTempFile("article-", ".partial", directory)
    val destination = File(directory, ARTICLE_TRACE_FILE)
    try {
        record(partial)
        currentCoroutineContext().ensureActive()
        // Rename in the same directory so a reader never sees a partially written trace.
        if (partial.length() == 0L || !partial.renameTo(destination)) {
            throw IOException("Could not publish article trace")
        }
        return destination
    } finally {
        partial.delete()
    }
}
