package com.strawbie.study.service

import com.strawbie.study.data.db.TaskDao
import com.strawbie.study.data.db.TaskEntity
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class TodoistRemoteTask(
    val id: String,
    val content: String,
    val isCompleted: Boolean,
)

data class TodoistSyncResult(
    val success: Boolean,
    val message: String,
    val pulledCount: Int = 0,
    val pushedCount: Int = 0,
)

/**
 * Real two-way sync client for Todoist REST API v2.
 * Token is stored strictly inside the user's private local DataStore.
 */
object TodoistSyncService {
    private const val BASE_URL = "https://api.todoist.com/rest/v2/tasks"

    suspend fun fetchActiveTasks(token: String): List<TodoistRemoteTask> = withContext(Dispatchers.IO) {
        val conn = openConnection(BASE_URL, "GET", token)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Todoist HTTP $code")
            }
            val body = readBody(conn)
            val arr = JSONArray(body)
            val list = mutableListOf<TodoistRemoteTask>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    TodoistRemoteTask(
                        id = obj.getString("id"),
                        content = obj.optString("content", "").trim(),
                        isCompleted = obj.optBoolean("is_completed", false),
                    )
                )
            }
            list
        } finally {
            conn.disconnect()
        }
    }

    suspend fun createTask(token: String, content: String): String? = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext null
        val conn = openConnection(BASE_URL, "POST", token).apply {
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            val payload = JSONObject().put("content", content).toString()
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            if (conn.responseCode in 200..299) {
                val obj = JSONObject(readBody(conn))
                obj.optString("id", "").ifBlank { null }
            } else null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun setTaskCompleted(token: String, todoistId: String, completed: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            if (token.isBlank() || todoistId.isBlank()) return@withContext false
            val action = if (completed) "close" else "reopen"
            val conn = openConnection("$BASE_URL/$todoistId/$action", "POST", token)
            try {
                conn.responseCode in 200..299
            } finally {
                conn.disconnect()
            }
        }

    suspend fun deleteTask(token: String, todoistId: String): Boolean = withContext(Dispatchers.IO) {
        if (token.isBlank() || todoistId.isBlank()) return@withContext false
        val conn = openConnection("$BASE_URL/$todoistId", "DELETE", token)
        try {
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }

    suspend fun syncTwoWay(
        token: String,
        taskDao: TaskDao,
        ownerEmail: String,
    ): TodoistSyncResult {
        if (token.isBlank()) {
            return TodoistSyncResult(false, "Add your Todoist API token in Profile → Todoist Sync")
        }
        return try {
            val today = DayKeyHelper.currentDayKey()
            val remoteTasks = fetchActiveTasks(token)
            val remoteIds = remoteTasks.map { it.id }.toSet()
            var pulled = 0
            var pushed = 0

            val localTasks = taskDao.getAllTasks()
                .filter { it.ownerEmail == ownerEmail || it.ownerEmail == "guest" }

            // 1. Pull remote active tasks into local DB (insert or update title/reopen).
            for (remote in remoteTasks) {
                val existing = taskDao.findByTodoistId(remote.id)
                if (existing == null) {
                    taskDao.upsert(
                        TaskEntity(
                            title = remote.content,
                            emoji = "◈",
                            isCompleted = false,
                            dayKey = today,
                            todoistId = remote.id,
                            ownerEmail = ownerEmail,
                        )
                    )
                    pulled++
                } else {
                    if (existing.isCompleted) {
                        // Still open on Todoist — mirror reopen locally.
                        taskDao.update(existing.copy(isCompleted = false, title = remote.content))
                        pulled++
                    } else if (existing.title != remote.content) {
                        taskDao.update(existing.copy(title = remote.content))
                        pulled++
                    }
                }
            }

            // 2. Push unlinked local open tasks up to Todoist.
            for (local in localTasks) {
                if (local.todoistId == null && !local.isCompleted) {
                    val createdId = createTask(token, local.title)
                    if (createdId != null) {
                        taskDao.update(local.copy(todoistId = createdId))
                        pushed++
                    }
                } else if (local.todoistId != null && !local.isCompleted && local.todoistId !in remoteIds) {
                    // Task was completed or removed inside Todoist — reflect completion locally.
                    taskDao.update(local.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
                    pulled++
                }
            }

            TodoistSyncResult(
                success = true,
                message = "Todoist synced ($pulled pulled · $pushed pushed)",
                pulledCount = pulled,
                pushedCount = pushed,
            )
        } catch (e: Exception) {
            TodoistSyncResult(
                success = false,
                message = "Offline or Todoist error: ${e.message ?: "check token & connection"}",
            )
        }
    }

    private fun openConnection(url: String, method: String, token: String): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 9000
            readTimeout = 9000
            setRequestProperty("Authorization", "Bearer $token")
        }
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return BufferedReader(InputStreamReader(stream)).use { it.readText() }
    }
}
