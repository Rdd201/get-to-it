package com.example.myapplication

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.ActionRepository
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.RepeatKind
import com.example.myapplication.ui.PdfReportExporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ActionRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: ActionRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = ActionRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun recurringActionBackfillsEveryMissedDate() = runBlocking {
        val start = LocalDate.of(2026, 12, 10)
        repository.createAction(
            title = "Daily review",
            estimatedMinutes = 5,
            repeatKind = RepeatKind.DAILY,
            weekdaysMask = 0,
            monthDay = null,
            today = start,
        )

        repository.syncRecurrences(LocalDate.of(2026, 12, 13))

        val queue = repository.queue.first()
        assertEquals(4, queue.size)
        assertEquals(4, queue.map { it.dueDate }.distinct().size)
    }

    @Test
    fun completionRequiresReviewAndCreatesHistorySnapshot() = runBlocking {
        repository.createAction(
            title = "Open the draft",
            estimatedMinutes = 5,
            repeatKind = RepeatKind.ONCE,
            weekdaysMask = 0,
            monthDay = null,
            today = LocalDate.of(2026, 12, 13),
        )
        val item = repository.queue.first().single()

        var blankFailed = false
        try {
            repository.completeAction(item.occurrenceId, "   ")
        } catch (_: IllegalArgumentException) {
            blankFailed = true
        }
        assertTrue(blankFailed)

        assertTrue(repository.completeAction(item.occurrenceId, "Started the edit."))
        assertTrue(repository.queue.first().isEmpty())
        val history = repository.history.first().single()
        assertEquals("Open the draft", history.titleSnapshot)
        assertEquals("Started the edit.", history.reviewText)

        repository.updateReview(history.id, "Edited reflection.")
        assertEquals("Edited reflection.", repository.history.first().single().reviewText)
        repository.deleteCompletion(history.id)
        assertTrue(repository.history.first().isEmpty())
    }

    @Test
    fun reorderPersistsDraggedQueueOrder() = runBlocking {
        repository.createAction(
            "First",
            null,
            RepeatKind.ONCE,
            0,
            null,
            LocalDate.of(2026, 12, 13),
        )
        repository.createAction(
            "Second",
            null,
            RepeatKind.ONCE,
            0,
            null,
            LocalDate.of(2026, 12, 13),
        )
        val ids = repository.queue.first().map { it.occurrenceId }

        repository.reorder(ids.reversed())

        assertEquals(listOf("Second", "First"), repository.queue.first().map { it.title })
    }

    @Test
    fun pdfExporterCreatesNonEmptyBilingualReport() = runBlocking {
        repository.createAction(
            "打开文档",
            2,
            RepeatKind.ONCE,
            0,
            null,
            LocalDate.of(2026, 12, 13),
        )
        val item = repository.queue.first().single()
        repository.completeAction(
            item.occurrenceId,
            "完成了第一步。",
            LocalDate.of(2026, 12, 13).atTime(12, 0)
                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
        val records = repository.history.first()

        val report = PdfReportExporter.export(
            context,
            records,
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 13),
        )

        assertNotNull(report)
        assertTrue(report!!.exists())
        assertTrue(report.length() > 1_000)
        assertFalse(report.path.contains(".."))
    }
}
