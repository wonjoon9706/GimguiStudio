package com.example.pleosaudioguide

import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

/** Run with -PandroidTestBuildType=release, against the optimized signed production APK. */
class PotionArtworkReleaseTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun <T> java.util.concurrent.CompletableFuture<T>.done() = get(10, TimeUnit.SECONDS)

    @Test fun allNineteenCollectiblesExistAndDecodeInTheInstalledApk() {
        assertEquals(19, PotionArtwork.names.size)
        PotionArtwork.names.forEach { name ->
            val id = PotionArtwork.resource(name)
            assertNotEquals(R.drawable.pot_placeholder, id)
            assertEquals(name, context.resources.getResourceEntryName(id))
            val bitmap = BitmapFactory.decodeResource(context.resources, id)
            assertNotNull("Drawable must decode in this installed APK: $name", bitmap)
            assertTrue(bitmap.width > 0 && bitmap.height > 0)
            bitmap.recycle()
        }
    }

    @Test fun placeholderRepairPreservesCompletedQuizListeningAndArtworkAfterReopen() {
        val file = java.io.File(context.cacheDir, "artwork-repair-${System.nanoTime()}.db")
        fun database() = Room.databaseBuilder(context, ListeningDatabase::class.java, file.absolutePath).build()
        var db = database()
        var store = ListeningHistoryStore(db)
        try {
            val audio = ContentCatalog.all.first().copy(audioUri = "https://example.org/fixture.mp3")
            store.updateVehicle(VehicleReading(8, 5f), 0)
            store.record(audio, HeardRange(0, 80_000), 100_000)
            store.updateVehicle(VehicleReading(4, 0f, true), 1000)
            store.updateVehicle(VehicleReading(4, 0f, true), 6000)
            val first = store.refreshLibrary().done().single()
            assertEquals("pot_placeholder", first.potionName)
            val sources = QuizRules.sources(first.records)
            val question = QuizQuestion(sources.single().id, "검증 문제", listOf("불국사", "서울", "부산"),
                0, "대본 근거", audio.script.take(400))
            store.saveQuiz(QuizAttempt(first.id, 1, sources, listOf(question)).select(0).check()).done()
            val completed = store.refreshLibrary().done().single()
            assertTrue(completed.quizCompleted)
            val listeningBefore = db.history().allRecords()
            val quizzesBefore = db.history().allQuizzes()
            val entriesBefore = db.history().libraryEntries()
            store.close().done()

            db = database()
            store = ListeningHistoryStore(db, potionNames = PotionArtwork.names)
            val repaired = store.refreshLibrary().done().single()
            assertTrue(repaired.potionName in PotionArtwork.names)
            assertEquals(completed.copy(potionName = repaired.potionName), repaired)
            assertEquals(listeningBefore, db.history().allRecords())
            assertEquals(quizzesBefore, db.history().allQuizzes())
            assertEquals(entriesBefore.map { it.copy(potionName = repaired.potionName) }, db.history().libraryEntries())
            store.close().done()

            db = database()
            store = ListeningHistoryStore(db, potionNames = PotionArtwork.names)
            assertEquals(repaired, store.refreshLibrary().done().single())
        } finally {
            store.close().done()
            context.deleteDatabase(file.absolutePath)
        }
    }
}
