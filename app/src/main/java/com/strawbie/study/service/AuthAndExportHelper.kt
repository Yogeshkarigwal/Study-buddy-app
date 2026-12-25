package com.strawbie.study.service

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.FocusSessionEntity
import com.strawbie.study.data.db.TaskEntity
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object AuthSecurityHelper {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        return clean.contains("@") && clean.contains(".") && clean.length >= 5
    }
}

object SpreadsheetExportHelper {
    /**
     * Generates a CSV spreadsheet (opens cleanly in Google Sheets & Excel) containing
     * the user's tasks, focus sessions, and daily streak/economy log.
     */
    fun exportStudyLogCsv(
        context: Context,
        ownerEmail: String,
        tasks: List<TaskEntity>,
        sessions: List<FocusSessionEntity>,
        economyDays: List<DailyEconomyEntity>,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "FocusLab_Study_Log.csv")

        val sb = StringBuilder()
        sb.appendLine("Focus Lab Study Log Export")
        sb.appendLine("Account,${csv(ownerEmail)}")
        sb.appendLine()

        sb.appendLine("=== TASKS ===")
        sb.appendLine("DayKey,Title,Completed,TodoistId,CreatedAt")
        tasks.forEach { t ->
            sb.appendLine("${t.dayKey},${csv(t.title)},${t.isCompleted},${csv(t.todoistId ?: "")},${t.createdAt}")
        }
        sb.appendLine()

        sb.appendLine("=== FOCUS SESSIONS ===")
        sb.appendLine("DayKey,Mode,TargetMinutes,CompletedSeconds,FinishedCleanly")
        sessions.forEach { s ->
            sb.appendLine("${s.dayKey},${s.mode},${s.targetMinutes},${s.completedSeconds},${s.finishedCleanly}")
        }
        sb.appendLine()

        sb.appendLine("=== DAILY SUMMARY ===")
        sb.appendLine("DayKey,TasksCompleted,FocusSessions,FocusMinutes,SparksEarned")
        economyDays.forEach { d ->
            sb.appendLine("${d.dayKey},${d.tasksCompleted},${d.focusSessionsCompleted},${d.focusMinutes},${d.strawberriesEarned}")
        }

        file.writeText(sb.toString())
        return file
    }

    fun shareCsv(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Focus Lab Study Log Spreadsheet")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Spreadsheet to Sheets / Drive"))
    }

    private fun csv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
