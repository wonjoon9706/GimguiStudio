package com.example.pleosaudioguide

import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject

/**
 * 한국관광공사_관광지 오디오 가이드정보_GW (data.go.kr 15101971) 연동.
 * 포털에 응답 필드 명세가 없으므로 필드명은 실제 응답으로 확인 전까지 미검증이다.
 * 확인 전까지 처음 받은 항목의 필드 목록을 로그로 남긴다(인증키는 남기지 않는다).
 */
object OdiiApi {
    const val CREDIT = "한국관광공사 오디(Odii)"
    private const val TAG = "AudioGuideOdii"

    class OdiiException(message: String) : Exception(message)

    fun storiesNear(latitude: Double, longitude: Double, radiusMeters: Int = 5000) =
        request("storyLocationBasedList", mapOf(
            "mapX" to longitude.toString(), "mapY" to latitude.toString(),
            "radius" to radiusMeters.coerceIn(1, 20000).toString()))

    fun storiesByKeyword(keyword: String) =
        request("storySearchList", mapOf("keyword" to keyword))

    private fun request(operation: String, params: Map<String, String>): OdiiParser.Result {
        val query = params.entries.joinToString("&") { "${it.key}=${encode(it.value)}" }
        val url = URL("${BuildConfig.ODII_API_URL}/$operation?$query")
        if (url.protocol != "https") throw OdiiException("보안 연결이 필요합니다")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 8000
            connection.readTimeout = 15000
            val code = connection.responseCode
            if (code !in 200..299) throw OdiiException(
                if (code == 429) "조회 요청이 많습니다. 잠시 후 다시 시도하세요" else "오디 서버 연결 실패 ($code)")
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val size = input.read(buffer)
                    if (size < 0) break
                    if (output.size() + size > 2 * 1024 * 1024) throw OdiiException("오디 응답이 너무 큽니다")
                    output.write(buffer, 0, size)
                }
                output.toByteArray()
            }
            return OdiiParser.parse(String(bytes, Charsets.UTF_8)).also { result ->
                result.firstItemFields?.let { Log.i(TAG, "$operation item fields: $it") }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")
}

/** Android 의존성이 없는 순수 변환 규칙. 단위 테스트 대상. */
object OdiiParser {
    data class Result(val contents: List<AudioContent>, val skippedNoAudio: Int, val firstItemFields: String?)

    fun parse(body: String): Result {
        val trimmed = body.trim()
        // 인증키 오류 등 게이트웨이 오류는 _type=json이어도 XML로 올 수 있다.
        if (!trimmed.startsWith("{")) throw OdiiApi.OdiiException(gatewayError(trimmed) ?: "JSON이 아닌 응답")
        val response = JSONObject(trimmed).optJSONObject("response")
            ?: throw OdiiApi.OdiiException("response 없음")
        val header = response.optJSONObject("header")
        val resultCode = header?.optString("resultCode").orEmpty()
        if (resultCode.isNotEmpty() && resultCode != "0000" && resultCode != "00") {
            throw OdiiApi.OdiiException("결과 코드 $resultCode ${header?.optString("resultMsg").orEmpty()}".trim())
        }
        // 결과 0건이면 items가 빈 문자열, 1건이면 item이 객체로 올 수 있다.
        val itemValue = response.optJSONObject("body")?.optJSONObject("items")?.opt("item")
        val items = when (itemValue) {
            is JSONArray -> (0 until itemValue.length()).mapNotNull { itemValue.optJSONObject(it) }
            is JSONObject -> listOf(itemValue)
            else -> emptyList()
        }
        val contents = items.mapNotNull(::toContent).distinctBy { it.id }
        return Result(contents, items.size - contents.size, items.firstOrNull()?.keys()?.asSequence()?.sorted()?.joinToString())
    }

    fun gatewayError(body: String): String? =
        Regex("<returnAuthMsg>(.*?)</returnAuthMsg>").find(body)?.groupValues?.get(1)
            ?: Regex("<resultMsg>(.*?)</resultMsg>").find(body)?.groupValues?.get(1)

    private fun toContent(item: JSONObject): AudioContent? {
        // 외부 임의 URI 재생을 막기 위해 https 음원만 등록한다.
        val audioUrl = item.text("audioUrl")?.takeIf { it.startsWith("https://") } ?: return null
        val storyId = item.text("stid") ?: return null
        val title = item.text("audioTitle") ?: item.text("title") ?: return null
        return AudioContent(
            id = "odii:$storyId:${item.text("stlid") ?: item.text("langCode") ?: "ko"}",
            title = title,
            category = "관광·역사",
            placeTags = listOfNotNull(item.text("title")),
            script = item.text("script").orEmpty(),
            // playTime 단위(초)는 실제 응답과 음원 길이로 확인해야 한다.
            estimatedSeconds = item.text("playTime")?.toIntOrNull() ?: 0,
            audioUri = audioUrl,
            credit = OdiiApi.CREDIT,
            imageUri = item.text("imageUrl")?.takeIf { it.startsWith("https://") }
        )
    }

    private fun JSONObject.text(name: String) = optString(name).trim().takeIf { it.isNotEmpty() && it != "null" }
}

/** 조회한 오디 콘텐츠를 앱 화면과 MediaLibraryService가 같은 ID로 찾도록 프로세스 메모리에 보관한다. */
object OdiiStore {
    private val byId = ConcurrentHashMap<String, AudioContent>()
    val all: List<AudioContent> get() = byId.values.sortedBy { it.title }
    fun remember(contents: List<AudioContent>) = contents.forEach { byId[it.id] = it }
    fun find(id: String?): AudioContent? = id?.let { byId[it] }
}
