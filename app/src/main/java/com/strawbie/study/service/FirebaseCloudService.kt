package com.strawbie.study.service

import com.strawbie.study.data.db.FocusSessionEntity
import com.strawbie.study.data.db.TaskDao
import com.strawbie.study.data.db.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

object FirebaseConfig {
    const val PROJECT_ID = "brilliant-deployment-v3zd3"
    const val DATABASE_ID = "focus-lab-db"
    const val REGION = "asia-south1"
    const val WEB_API_KEY = "AIzaSyDA1hCIPAC1nYdQyqxxdkfZN65t5qy5Hic"
    const val OAUTH_WEB_CLIENT_ID = "869529447045-gohf5h7pbhn6951iboku4qg6kchp33ca.apps.googleusercontent.com"
    const val AUTH_DOMAIN = "brilliant-deployment-v3zd3.firebaseapp.com"

    fun firestoreDocsBase(): String =
        "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/$DATABASE_ID/documents"
}

data class FirebaseAuthSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val idToken: String,
    val refreshToken: String,
)

data class CloudSyncResult(
    val success: Boolean,
    val message: String,
    val pulledTasks: Int = 0,
    val pushedTasks: Int = 0,
    val errorInfoJson: String? = null,
)

/**
 * Lightweight Firebase Auth + Firestore Enterprise REST client targeting
 * the named database `focus-lab-db` in `asia-south1`.
 * Strictly adheres to firestore.rules (omits absent optional fields; never writes null).
 */
object FirebaseCloudService {

    suspend fun signUpEmail(name: String, email: String, password: String): Result<FirebaseAuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=${FirebaseConfig.WEB_API_KEY}"
                val payload = JSONObject()
                    .put("email", email.trim().lowercase())
                    .put("password", password)
                    .put("returnSecureToken", true)
                val obj = postJson(url, payload, null)
                val uid = obj.getString("localId")
                val idToken = obj.getString("idToken")
                val refreshToken = obj.getString("refreshToken")
                val display = name.trim().ifBlank { email.substringBefore("@") }
                // Best-effort profile name update
                runCatching {
                    val updUrl = "https://identitytoolkit.googleapis.com/v1/accounts:update?key=${FirebaseConfig.WEB_API_KEY}"
                    postJson(
                        updUrl,
                        JSONObject().put("idToken", idToken).put("displayName", display),
                        null,
                    )
                }
                FirebaseAuthSession(uid, email.trim().lowercase(), display, idToken, refreshToken)
            }
        }

    suspend fun signInEmail(email: String, password: String): Result<FirebaseAuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${FirebaseConfig.WEB_API_KEY}"
                val payload = JSONObject()
                    .put("email", email.trim().lowercase())
                    .put("password", password)
                    .put("returnSecureToken", true)
                val obj = postJson(url, payload, null)
                FirebaseAuthSession(
                    uid = obj.getString("localId"),
                    email = obj.optString("email", email.trim().lowercase()),
                    displayName = obj.optString("displayName", email.substringBefore("@")),
                    idToken = obj.getString("idToken"),
                    refreshToken = obj.getString("refreshToken"),
                )
            }
        }

    suspend fun refreshIdToken(refreshToken: String): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://securetoken.googleapis.com/v1/token?key=${FirebaseConfig.WEB_API_KEY}"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 9000
                    readTimeout = 9000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                try {
                    val body = "grant_type=refresh_token&refresh_token=$refreshToken"
                    OutputStreamWriter(conn.outputStream).use { it.write(body) }
                    val respText = readBody(conn)
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("Token refresh HTTP ${conn.responseCode}")
                    }
                    val obj = JSONObject(respText)
                    obj.getString("id_token") to obj.getString("refresh_token")
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun syncUserWorkspace(
        uid: String,
        idToken: String,
        displayName: String,
        email: String,
        selectedSceneId: String,
        sparksBalance: Int,
        bestStreak: Int,
        ownerEmail: String,
        taskDao: TaskDao,
        recentSessions: List<FocusSessionEntity>,
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val profilePath = "users/$uid"
        try {
            // 1. Upsert owner-only profile doc (strictly matches isValidUserProfile in firestore.rules)
            val nowIso = Instant.now().toString().take(30)
            val profileFields = JSONObject()
                .put("uid", strVal(uid))
                .put("displayName", strVal(displayName.trim().ifBlank { "Builder" }.take(80)))
                .put("selectedSceneId", strVal(selectedSceneId.take(40)))
                .put("sparksBalance", intVal(sparksBalance.coerceIn(0, 1_000_000)))
                .put("bestStreak", intVal(bestStreak.coerceIn(0, 100_000)))
                .put("updatedAt", strVal(nowIso))
            if (email.contains("@") && email.contains(".") && email.length <= 254) {
                profileFields.put("email", strVal(email.trim().lowercase()))
            }
            patchJson(
                "${FirebaseConfig.firestoreDocsBase()}/$profilePath",
                JSONObject().put("fields", profileFields),
                idToken,
            )

            // 2. Pull tasks from Firestore
            val remoteResp = getJson(
                "${FirebaseConfig.firestoreDocsBase()}/users/$uid/tasks",
                idToken,
            )
            var pulled = 0
            val docsArr = remoteResp.optJSONArray("documents")
            val localTasks = taskDao.getAllTasks().filter { it.ownerEmail == ownerEmail || it.ownerEmail == "guest" }
            val localByTitleDay = localTasks.associateBy { "${it.dayKey}|${it.title.lowercase()}" }

            if (docsArr != null) {
                for (i in 0 until docsArr.length()) {
                    val doc = docsArr.getJSONObject(i)
                    val f = doc.optJSONObject("fields") ?: continue
                    val rTitle = f.optJSONObject("title")?.optString("stringValue", "").orEmpty().trim()
                    val rDayKey = f.optJSONObject("dayKey")?.optString("stringValue", "").orEmpty()
                    val rDone = f.optJSONObject("isCompleted")?.optBoolean("booleanValue", false) ?: false
                    val rEmoji = f.optJSONObject("emoji")?.optString("stringValue", "◈") ?: "◈"
                    val rTodoistId = f.optJSONObject("todoistId")?.optString("stringValue", "")?.ifBlank { null }
                    if (rTitle.isEmpty() || rDayKey.isEmpty()) continue

                    val match = localByTitleDay["$rDayKey|${rTitle.lowercase()}"]
                    if (match == null) {
                        taskDao.upsert(
                            TaskEntity(
                                title = rTitle.take(200),
                                emoji = rEmoji.take(16),
                                isCompleted = rDone,
                                dayKey = rDayKey.take(20),
                                todoistId = rTodoistId?.take(64),
                                ownerEmail = ownerEmail,
                            )
                        )
                        pulled++
                    } else if (match.isCompleted != rDone) {
                        taskDao.update(match.copy(isCompleted = rDone))
                        pulled++
                    }
                }
            }

            // 3. Push local tasks up to Firestore (omitting absent optional fields!)
            var pushed = 0
            val refreshedLocal = taskDao.getAllTasks().filter { it.ownerEmail == ownerEmail || it.ownerEmail == "guest" }
            for (task in refreshedLocal.take(40)) {
                val safeTitle = task.title.trim().take(200)
                if (safeTitle.isEmpty()) continue
                val fields = JSONObject()
                    .put("uid", strVal(uid))
                    .put("localId", intVal(task.id.toInt().coerceAtLeast(0)))
                    .put("title", strVal(safeTitle))
                    .put("emoji", strVal(task.emoji.ifBlank { "◈" }.take(16)))
                    .put("isCompleted", boolVal(task.isCompleted))
                    .put("dayKey", strVal(task.dayKey.take(20)))
                    .put("updatedAt", strVal(nowIso))
                if (!task.todoistId.isNullOrBlank()) {
                    fields.put("todoistId", strVal(task.todoistId.take(64)))
                }
                patchJson(
                    "${FirebaseConfig.firestoreDocsBase()}/users/$uid/tasks/task_${task.id}",
                    JSONObject().put("fields", fields),
                    idToken,
                )
                pushed++
            }

            // 4. Push up to 10 recent focus session logs (create/patch safe)
            for (s in recentSessions.take(10)) {
                val modeStr = if (s.mode == "OPEN") "OPEN" else "POMODORO"
                val fields = JSONObject()
                    .put("uid", strVal(uid))
                    .put("mode", strVal(modeStr))
                    .put("targetMinutes", intVal(s.targetMinutes.coerceIn(0, 600)))
                    .put("completedSeconds", intVal(s.completedSeconds.toInt().coerceIn(0, 86400)))
                    .put("dayKey", strVal(s.dayKey.take(20)))
                    .put("endedAt", strVal(Instant.ofEpochMilli(s.endedAt).toString().take(30)))
                runCatching {
                    patchJson(
                        "${FirebaseConfig.firestoreDocsBase()}/users/$uid/sessions/session_${s.id}",
                        JSONObject().put("fields", fields),
                        idToken,
                    )
                }
            }

            CloudSyncResult(
                success = true,
                message = "Firestore synced ($pulled pulled · $pushed pushed)",
                pulledTasks = pulled,
                pushedTasks = pushed,
            )
        } catch (e: Exception) {
            val errorJson = JSONObject()
                .put("error", e.message ?: "Firestore sync failed")
                .put("operationType", "sync")
                .put("path", profilePath)
                .put("database", FirebaseConfig.DATABASE_ID)
                .toString()
            CloudSyncResult(
                success = false,
                message = e.message ?: "Offline or Firestore sync error",
                errorInfoJson = errorJson,
            )
        }
    }

    private fun strVal(v: String) = JSONObject().put("stringValue", v)
    private fun intVal(v: Int) = JSONObject().put("integerValue", v.toString())
    private fun boolVal(v: Boolean) = JSONObject().put("booleanValue", v)

    private fun getJson(url: String, bearer: String?): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
        }
        return execute(conn)
    }

    private fun postJson(url: String, payload: JSONObject, bearer: String?): JSONObject {
        return sendJson("POST", url, payload, bearer)
    }

    private fun patchJson(url: String, payload: JSONObject, bearer: String?): JSONObject {
        return sendJson("PATCH", url, payload, bearer)
    }

    private fun sendJson(method: String, url: String, payload: JSONObject, bearer: String?): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 9000
            readTimeout = 9000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
        }
        OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
        return execute(conn)
    }

    private fun execute(conn: HttpURLConnection): JSONObject {
        try {
            val text = readBody(conn)
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}: ${text.take(200)}")
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream)).use { it.readText() }
    }
}
