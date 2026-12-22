package com.finblack.calculator

import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Obsidian = Color(0xFF050507)
private val SurfaceDark = Color(0xFF0E1015)
private val BorderDark = Color(0xFF222633)
private val Emerald = Color(0xFF10B981)
private val Rose = Color(0xFFF43F5E)

private fun buildAuthHeader(rawKey: String): String {
    val trimmed = rawKey.trim()
    return if (trimmed.contains(":")) {
        "Basic " + Base64.encodeToString(trimmed.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    } else {
        "Basic $trimmed"
    }
}

private fun createDidTalk(apiKey: String, imageUrl: String, text: String, voiceId: String): Pair<String?, String?> {
    return try {
        val conn = URL("https://api.d-id.com/talks").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.setRequestProperty("Authorization", buildAuthHeader(apiKey))
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true

        val payload = JSONObject().apply {
            put("source_url", imageUrl.trim())
            put("script", JSONObject().apply {
                put("type", "text")
                put("input", text.trim())
                put("provider", JSONObject().apply {
                    put("type", "microsoft")
                    put("voice_id", voiceId)
                })
            })
            put("config", JSONObject().apply {
                put("result_format", "mp4")
                put("fluent", true)
            })
        }

        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        conn.disconnect()

        if (code in 200..299) {
            val id = JSONObject(body).optString("id")
            if (id.isNotBlank()) id to null else null to "Пустой ID ответа"
        } else {
            null to "Ошибка $code: $body"
        }
    } catch (e: Exception) {
        null to (e.message ?: "Ошибка сети")
    }
}

private fun pollDidTalk(apiKey: String, talkId: String): Pair<String, String?> {
    return try {
        val conn = URL("https://api.d-id.com/talks/$talkId").openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("Authorization", buildAuthHeader(apiKey))
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val json = JSONObject(body)
        val status = json.optString("status")
        val url = json.optString("result_url").takeIf { it.isNotBlank() }
        status to url
    } catch (e: Exception) {
        "error" to e.message
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Obsidian,
                    surface = SurfaceDark,
                    primary = Emerald,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                TalkingPhotoAiScreen()
            }
        }
    }
}

@Composable
fun TalkingPhotoAiScreen() {
    val scope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("https://d-id-public-bucket.s3.us-west-2.amazonaws.com/alice.jpg") }
    var scriptText by remember { mutableStateOf("Привет! Это настоящее говорящее фото, созданное нейросетью.") }
    var voiceId by remember { mutableStateOf("ru-RU-DmitryNeural") }
    var statusText by remember { mutableStateOf("Введите API-ключ D-ID и нажмите «Создать видео»") }
    var isLoading by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    var videoUrl by remember { mutableStateOf<String?>(null) }

    val voices = listOf(
        "ru-RU-DmitryNeural" to "RU Муж.",
        "ru-RU-SvetlanaNeural" to "RU Жен.",
        "uz-UZ-SardorNeural" to "UZ Муж.",
        "uz-UZ-MadinaNeural" to "UZ Жен."
    )

    Scaffold(containerColor = Obsidian) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Talking Photo AI", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Реальная генерация видео с движением губ (D-ID API)", color = Color(0xFF9CA3AF), fontSize = 12.sp)

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("D-ID API Key (из studio.d-id.com)", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceDark, unfocusedContainerColor = SurfaceDark,
                    focusedBorderColor = Emerald, unfocusedBorderColor = BorderDark,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )

            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("URL фото (прямая ссылка .jpg / .png)", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceDark, unfocusedContainerColor = SurfaceDark,
                    focusedBorderColor = Emerald, unfocusedBorderColor = BorderDark,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )

            OutlinedTextField(
                value = scriptText,
                onValueChange = { scriptText = it },
                label = { Text("Текст, который должно сказать фото", fontSize = 12.sp) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceDark, unfocusedContainerColor = SurfaceDark,
                    focusedBorderColor = Emerald, unfocusedBorderColor = BorderDark,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    voices.take(2).forEach { (id, label) ->
                        FilterChip(
                            selected = voiceId == id,
                            onClick = { voiceId = id },
                            modifier = Modifier.weight(1f),
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    voices.drop(2).forEach { (id, label) ->
                        FilterChip(
                            selected = voiceId == id,
                            onClick = { voiceId = id },
                            modifier = Modifier.weight(1f),
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (apiKey.isBlank()) {
                        isError = true
                        statusText = "Сначала вставьте ваш API-ключ из D-ID"
                        return@Button
                    }
                    if (imageUrl.isBlank() || scriptText.isBlank()) {
                        isError = true
                        statusText = "Укажите ссылку на фото и текст"
                        return@Button
                    }
                    isLoading = true
                    isError = false
                    videoUrl = null
                    statusText = "Отправляю фото и текст в нейросеть D-ID..."

                    scope.launch {
                        val (talkId, err) = withContext(Dispatchers.IO) {
                            createDidTalk(apiKey, imageUrl, scriptText, voiceId)
                        }
                        if (talkId == null) {
                            isLoading = false
                            isError = true
                            statusText = err ?: "Не удалось создать задачу"
                            return@launch
                        }
                        statusText = "Генерация видео ($talkId)... Обычно 15–30 сек."
                        var done = false
                        for (i in 1..25) {
                            delay(3000)
                            val (st, resUrl) = withContext(Dispatchers.IO) { pollDidTalk(apiKey, talkId) }
                            if (st == "done" && resUrl != null) {
                                videoUrl = resUrl
                                statusText = "Готово! Воспроизвожу говорящее видео."
                                isError = false
                                done = true
                                break
                            } else if (st == "error" || st == "rejected") {
                                statusText = "Ошибка генерации ($st): ${resUrl ?: ""}"
                                isError = true
                                done = true
                                break
                            }
                        }
                        if (!done) {
                            statusText = "Истекло время ожидания. Проверьте лимиты D-ID."
                            isError = true
                        }
                        isLoading = false
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald)
            ) {
                Text(if (isLoading) "Генерирую видео..." else "Создать говорящее видео", color = Color.Black, fontWeight = FontWeight.Bold)
            }

            Text(
                statusText,
                color = if (isError) Rose else Emerald,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(12.dp))
                    .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            )

            videoUrl?.let { url ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .background(Color.Black, RoundedCornerShape(16.dp))
                        .border(1.dp, Emerald.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val mc = MediaController(ctx)
                                mc.setAnchorView(this)
                                setMediaController(mc)
                                setVideoURI(Uri.parse(url))
                                setOnPreparedListener { start() }
                            }
                        }
                    )
                }
            }
        }
    }
}
