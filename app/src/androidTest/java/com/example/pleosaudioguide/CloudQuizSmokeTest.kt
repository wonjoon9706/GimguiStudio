package com.example.pleosaudioguide

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Opt-in only: performs one paid provider request, never writes user Room data or logs credentials. */
@RunWith(AndroidJUnit4::class)
class CloudQuizSmokeTest {
    @Test fun realHttpsQuizReturnsGroundedKoreanQuestion() {
        assumeTrue("Enable only for explicit cloud smoke verification",
            InstrumentationRegistry.getArguments().getString("cloudSmoke") == "true")
        assertEquals("https://api.potquest.app/quiz", BuildConfig.QUIZ_API_URL)
        assertTrue("Public APK must not contain a shared credential", BuildConfig.QUIZ_ACCESS_TOKEN.isBlank())
        val source = QuizSource("cloud-smoke", "배포 확인용 대본",
            "한글은 세종대왕이 창제한 문자입니다. 훈민정음은 백성을 가르치는 바른 소리라는 뜻입니다.")
        val questions = runBlocking {
            QuizApi().generate("cloud-smoke-" + System.currentTimeMillis(), 1, listOf(source))
        }
        assertEquals(1, questions.size)
        QuizRules.validate(questions, 1, listOf(source))
        assertTrue(questions.single().prompt.any { it in '가'..'힣' })
        assertEquals(source.id, questions.single().sourceId)
    }
}
