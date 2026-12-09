package com.santimattius.basic.skeleton.article

import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArticleTraceExportTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun publishesOnlyTheFinalizedRecordingAtTheDocumentedPath() = runTest {
        val directory = folder.newFolder()
        val exported = File(directory, ARTICLE_TRACE_FILE)
        exported.writeText("previous")

        val result = writeArticleTrace(directory) { scratch ->
            scratch.writeText("new recording")
            assertEquals("previous", exported.readText())
        }

        assertEquals(exported, result)
        assertEquals("new recording", result.readText())
        assertEquals(listOf(ARTICLE_TRACE_FILE), directory.list()?.toList())
    }

    @Test
    fun failedRecordingLeavesTheLastExportUntouchedAndRemovesThePartialFile() = runTest {
        val directory = folder.newFolder()
        val exported = File(directory, ARTICLE_TRACE_FILE)
        exported.writeText("last good trace")

        val failure = runCatching {
            writeArticleTrace(directory) { scratch ->
                scratch.writeText("partial")
                throw IOException("test sink failure")
            }
        }.exceptionOrNull()

        assertTrue(failure is IOException)
        assertEquals("test sink failure", failure?.message)
        assertEquals("last good trace", exported.readText())
        assertEquals(listOf(ARTICLE_TRACE_FILE), directory.list()?.toList())
    }
}
