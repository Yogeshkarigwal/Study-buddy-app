package com.strawbie.study.service

import com.strawbie.study.data.db.ChatMessageEntity
import com.strawbie.study.data.db.MemoryNoteEntity
import com.strawbie.study.data.db.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class TutorAttachment(
    val label: String,
    val mimeType: String,
    val base64Data: String,
)

sealed interface TutorToolAction {
    data class StartTimer(val focusMinutes: Int, val breakMinutes: Int) : TutorToolAction
    data class ControlTimer(val action: String) : TutorToolAction // pause, resume, stop
    data class ControlRadio(val action: String) : TutorToolAction // play, pause, next
    data class AddTask(val title: String) : TutorToolAction
    data class CompleteTask(val titleQuery: String) : TutorToolAction
    data class SwitchScene(val sceneId: String) : TutorToolAction
    data class SaveMemory(val note: String, val category: String) : TutorToolAction
}

data class TutorResponse(
    val replyText: String,
    val toolActions: List<TutorToolAction> = emptyList(),
    val usedCloudGemini: Boolean = false,
)

/**
 * Gemini multimodal AI study tutor (text, camera/gallery images, PDFs) with live
 * function-calling tools (timer, radio, tasks, scenes, memory) + instant offline command fallback.
 */
object GeminiTutorService {
    private const val MODEL_ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    suspend fun askTutor(
        apiKey: String,
        userText: String,
        attachment: TutorAttachment?,
        userName: String,
        language: String,
        tasks: List<TaskEntity>,
        timerSummary: String,
        radioSummary: String,
        memories: List<MemoryNoteEntity>,
        memoryEnabled: Boolean,
        recentMessages: List<ChatMessageEntity>,
    ): TutorResponse = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext runOfflineCommandEngine(userText, attachment != null, memoryEnabled)
        }

        try {
            val systemPrompt = buildSystemPrompt(
                userName = userName,
                language = language,
                tasks = tasks,
                timerSummary = timerSummary,
                radioSummary = radioSummary,
                memories = if (memoryEnabled) memories else emptyList(),
                memoryEnabled = memoryEnabled,
            )

            val contents = JSONArray()
            // Include brief conversation history (oldest -> newest)
            recentMessages.reversed().takeLast(8).forEach { msg ->
                val role = if (msg.role == "USER") "user" else "model"
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                )
            }

            // Current user turn (+ optional multimodal image/PDF attachment)
            val currentParts = JSONArray()
            if (attachment != null) {
                currentParts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", attachment.mimeType)
                            .put("data", attachment.base64Data),
                    )
                )
            }
            val promptText = userText.ifBlank { "Help me understand this attachment step by step." }
            currentParts.put(JSONObject().put("text", promptText))
            contents.put(JSONObject().put("role", "user").put("parts", currentParts))

            val body = JSONObject()
                .put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
                )
                .put("contents", contents)
                .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", buildToolDeclarations(memoryEnabled))))
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.6)
                        .put("maxOutputTokens", 700),
                )

            val conn = (URL("$MODEL_ENDPOINT?key=$apiKey").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 25000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            try {
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val raw = BufferedReader(InputStreamReader(stream)).use { it.readText() }
                if (conn.responseCode !in 200..299) {
                    val fallback = runOfflineCommandEngine(userText, attachment != null, memoryEnabled)
                    return@withContext fallback.copy(
                        replyText = if (fallback.toolActions.isNotEmpty()) {
                            "${fallback.replyText}\n(Gemini HTTP ${conn.responseCode} — used offline command.)"
                        } else {
                            "Couldn't reach Gemini (HTTP ${conn.responseCode}). Check your API key in Profile → AI Tutor & Memory, or try an offline command like \"Start a 25 minute timer\"."
                        },
                    )
                }

                parseGeminiResponse(raw, memoryEnabled)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            val fallback = runOfflineCommandEngine(userText, attachment != null, memoryEnabled)
            if (fallback.toolActions.isNotEmpty()) {
                fallback
            } else {
                TutorResponse(
                    replyText = "Offline right now (${e.message ?: "no signal"}). I can still run local commands like:\n" +
                        "• \"Start a 25-minute timer\"\n" +
                        "• \"Add Finish Chapter 4 to my list\"\n" +
                        "• \"Put on Focus Radio\" / \"Next song\"\n" +
                        "• \"Remember I have Physics exam Friday\"",
                    usedCloudGemini = false,
                )
            }
        }
    }

    private fun parseGeminiResponse(rawJson: String, memoryEnabled: Boolean): TutorResponse {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates")
        val first = candidates?.optJSONObject(0)
        val parts = first?.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()

        val textParts = mutableListOf<String>()
        val actions = mutableListOf<TutorToolAction>()

        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            val txt = part.optString("text", "")
            if (txt.isNotBlank()) textParts.add(txt.trim())

            val fn = part.optJSONObject("functionCall")
            if (fn != null) {
                val name = fn.optString("name", "")
                val args = fn.optJSONObject("args") ?: JSONObject()
                when (name) {
                    "start_focus_timer" -> {
                        val mins = args.optInt("minutes", 25).coerceIn(1, 180)
                        val brk = args.optInt("break_minutes", 5).coerceIn(1, 60)
                        actions.add(TutorToolAction.StartTimer(mins, brk))
                    }
                    "control_timer" -> {
                        actions.add(TutorToolAction.ControlTimer(args.optString("action", "pause")))
                    }
                    "control_radio" -> {
                        actions.add(TutorToolAction.ControlRadio(args.optString("action", "play")))
                    }
                    "add_task" -> {
                        val t = args.optString("title", "").trim()
                        if (t.isNotEmpty()) actions.add(TutorToolAction.AddTask(t))
                    }
                    "complete_task" -> {
                        val q = args.optString("title_query", "").trim()
                        if (q.isNotEmpty()) actions.add(TutorToolAction.CompleteTask(q))
                    }
                    "switch_scene" -> {
                        val sid = args.optString("scene_id", "BRICK_DAWN").trim()
                        actions.add(TutorToolAction.SwitchScene(sid))
                    }
                    "save_memory" -> if (memoryEnabled) {
                        val note = args.optString("note", "").trim()
                        val cat = args.optString("category", "Study").trim()
                        if (note.isNotEmpty()) actions.add(TutorToolAction.SaveMemory(note, cat))
                    }
                }
            }
        }

        val reply = textParts.joinToString("\n\n").ifBlank {
            if (actions.isNotEmpty()) "Done! I ran that action for you right inside Focus Lab."
            else "I'm here and ready to help—what are we working on?"
        }
        return TutorResponse(replyText = reply, toolActions = actions, usedCloudGemini = true)
    }

    private fun buildSystemPrompt(
        userName: String,
        language: String,
        tasks: List<TaskEntity>,
        timerSummary: String,
        radioSummary: String,
        memories: List<MemoryNoteEntity>,
        memoryEnabled: Boolean,
    ): String {
        val pending = tasks.filter { !it.isCompleted }.joinToString("; ") { it.title }.ifBlank { "none" }
        val memBlock = if (memoryEnabled && memories.isNotEmpty()) {
            memories.take(12).joinToString("\n") { "- [${it.category}] ${it.content}" }
        } else "none"

        return """
            You are Focus Lab AI Tutor — a calm, practical, encouraging study & hardware engineering companion.
            You are clearly an AI assistant (never claim to be human). Keep all topics safe-for-school/work (13+ audience).
            User name: ${userName.ifBlank { "Builder" }}. Preferred language: $language (reply naturally in it).
            Live app context:
            - Timer: $timerSummary
            - Audio: $radioSummary
            - Pending tasks: $pending
            - Memory enabled: $memoryEnabled
            Saved memory notes:
            $memBlock

            Guidelines:
            - Give clear step-by-step tutoring for math, science, coding, STM32/embedded systems, or uploaded homework/PDFs.
            - Keep answers concise and mobile-friendly unless the user asks for deep detail.
            - Call the provided tools whenever the user asks to start/pause/stop the timer, play/skip music, add/check off tasks, switch studio scene, or remember a lasting fact.
        """.trimIndent()
    }

    private fun buildToolDeclarations(memoryEnabled: Boolean): JSONArray {
        val arr = JSONArray()

        arr.put(
            JSONObject()
                .put("name", "start_focus_timer")
                .put("description", "Start a Pomodoro focus timer block.")
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject()
                                .put("minutes", JSONObject().put("type", "INTEGER").put("description", "Focus length in minutes"))
                                .put("break_minutes", JSONObject().put("type", "INTEGER").put("description", "Break length in minutes")),
                        )
                        .put("required", JSONArray().put("minutes")),
                )
        )

        arr.put(
            JSONObject()
                .put("name", "control_timer")
                .put("description", "Pause, resume, or stop the active timer.")
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put("action", JSONObject().put("type", "STRING").put("description", "pause, resume, or stop")),
                        )
                        .put("required", JSONArray().put("action")),
                )
        )

        arr.put(
            JSONObject()
                .put("name", "control_radio")
                .put("description", "Play, pause, or skip to next track in Focus Audio.")
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put("action", JSONObject().put("type", "STRING").put("description", "play, pause, or next")),
                        )
                        .put("required", JSONArray().put("action")),
                )
        )

        arr.put(
            JSONObject()
                .put("name", "add_task")
                .put("description", "Add a task to today's My List.")
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put("title", JSONObject().put("type", "STRING").put("description", "Short task title")),
                        )
                        .put("required", JSONArray().put("title")),
                )
        )

        arr.put(
            JSONObject()
                .put("name", "complete_task")
                .put("description", "Check off a pending task matching the query.")
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put("title_query", JSONObject().put("type", "STRING").put("description", "Substring of task title")),
                        )
                        .put("required", JSONArray().put("title_query")),
                )
        )

        arr.put(
            JSONObject()
                .put("name", "switch_scene")
                .put("description", "Switch studio background scene and theme.")
                .put(
                    "parameters",
                    JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put(
                                "scene_id",
                                JSONObject()
                                    .put("type", "STRING")
                                    .put("description", "BRICK_DAWN, WHITEBOARD, PROBING, COFFEE_CITY, SKETCH_LEFT, or SKETCH_RIGHT"),
                            ),
                        )
                        .put("required", JSONArray().put("scene_id")),
                )
        )

        if (memoryEnabled) {
            arr.put(
                JSONObject()
                    .put("name", "save_memory")
                    .put("description", "Save a short helpful memory note about the user's exams, projects, or preferences.")
                    .put(
                        "parameters",
                        JSONObject()
                            .put("type", "OBJECT")
                            .put(
                                "properties",
                                JSONObject()
                                    .put("note", JSONObject().put("type", "STRING").put("description", "Short note to remember"))
                                    .put("category", JSONObject().put("type", "STRING").put("description", "Exam, Project, Study, or Preference")),
                            )
                            .put("required", JSONArray().put("note")),
                    )
            )
        }
        return arr
    }

    /**
     * Built-in offline tool-calling engine so voice/text commands work immediately
     * even before pasting a Gemini API key or while traveling offline.
     */
    fun runOfflineCommandEngine(
        input: String,
        hasAttachment: Boolean,
        memoryEnabled: Boolean,
    ): TutorResponse {
        val text = input.trim()
        val lower = text.lowercase()
        val actions = mutableListOf<TutorToolAction>()
        val notes = mutableListOf<String>()

        // Timer start
        val timerMatch = Regex("""(\d{1,3})\s*(min|minute|minutes|m)\b""").find(lower)
        if ((lower.contains("timer") || lower.contains("focus") || lower.contains("pomodoro")) &&
            (lower.contains("start") || lower.contains("begin") || lower.contains("set") || timerMatch != null)
        ) {
            val mins = timerMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 180) ?: 25
            actions.add(TutorToolAction.StartTimer(mins, 5))
            notes.add("Started a ${mins}-minute focus timer.")
        } else if (lower.contains("pause timer") || (lower == "pause")) {
            actions.add(TutorToolAction.ControlTimer("pause"))
            notes.add("Paused the timer.")
        } else if (lower.contains("resume timer") || lower.contains("continue timer")) {
            actions.add(TutorToolAction.ControlTimer("resume"))
            notes.add("Resumed the timer.")
        } else if (lower.contains("stop timer") || lower.contains("reset timer")) {
            actions.add(TutorToolAction.ControlTimer("stop"))
            notes.add("Stopped the timer.")
        }

        // Radio control
        if (lower.contains("next song") || lower.contains("skip song") || lower.contains("next track")) {
            actions.add(TutorToolAction.ControlRadio("next"))
            notes.add("Skipped to the next track.")
        } else if (lower.contains("play music") || lower.contains("put on") && lower.contains("radio") || lower.contains("play radio")) {
            actions.add(TutorToolAction.ControlRadio("play"))
            notes.add("Playing Focus Audio.")
        } else if (lower.contains("pause music") || lower.contains("stop music") || lower.contains("mute")) {
            actions.add(TutorToolAction.ControlRadio("pause"))
            notes.add("Paused Focus Audio.")
        }

        // Add task
        val addMatch = Regex("""add\s+['"]?(.+?)['"]?(?:\s+to\s+(?:my\s+)?list)?$""", RegexOption.IGNORE_CASE).find(text)
        if (addMatch != null && !lower.contains("song")) {
            val taskTitle = addMatch.groupValues[1].trim().trimEnd('.')
            if (taskTitle.isNotEmpty()) {
                actions.add(TutorToolAction.AddTask(taskTitle))
                notes.add("Added \"$taskTitle\" to My List.")
            }
        }

        // Complete task
        val doneMatch = Regex("""(?:check off|complete|finish|mark done)\s+['"]?(.+?)['"]?$""", RegexOption.IGNORE_CASE).find(text)
        if (doneMatch != null) {
            val q = doneMatch.groupValues[1].trim()
            if (q.isNotEmpty()) {
                actions.add(TutorToolAction.CompleteTask(q))
                notes.add("Checked off \"$q\" if found in your list.")
            }
        }

        // Scene switching
        val sceneMap = mapOf(
            "brick" to "BRICK_DAWN",
            "dawn" to "BRICK_DAWN",
            "whiteboard" to "WHITEBOARD",
            "midnight" to "PROBING",
            "probing" to "PROBING",
            "city" to "COFFEE_CITY",
            "coffee" to "COFFEE_CITY",
            "blueprint" to "SKETCH_LEFT",
            "dusk" to "SKETCH_LEFT",
            "firmware" to "SKETCH_RIGHT",
        )
        if (lower.contains("switch") || lower.contains("change scene") || lower.contains("theme")) {
            sceneMap.entries.firstOrNull { lower.contains(it.key) }?.let { (_, sceneId) ->
                actions.add(TutorToolAction.SwitchScene(sceneId))
                notes.add("Switched studio scene to $sceneId.")
            }
        }

        // Save memory
        val memMatch = Regex("""(?:remember|note that)\s+(?:that\s+)?(.+)$""", RegexOption.IGNORE_CASE).find(text)
        if (memMatch != null && memoryEnabled) {
            val note = memMatch.groupValues[1].trim()
            if (note.length >= 3) {
                actions.add(TutorToolAction.SaveMemory(note, "Study"))
                notes.add("Saved to memory: \"$note\".")
            }
        }

        val reply = when {
            notes.isNotEmpty() -> notes.joinToString(" ")
            hasAttachment ->
                "Attachment received! To get step-by-step homework or circuit analysis from photos and PDFs, add your free Gemini API key in Profile → AI Tutor & Memory."
            else ->
                "I'm running in offline command mode right now. Add your free Gemini API key in Profile → AI Tutor & Memory for full Q&A, photo/PDF tutoring, and smart voice conversations!\n\nTry saying:\n• \"Start a 25-minute timer\"\n• \"Add Finish STM32 notes to my list\"\n• \"Play music\" / \"Next song\"\n• \"Switch to Midnight Lab\"\n• \"Remember I have Physics exam Friday\""
        }
        return TutorResponse(replyText = reply, toolActions = actions, usedCloudGemini = false)
    }
}
