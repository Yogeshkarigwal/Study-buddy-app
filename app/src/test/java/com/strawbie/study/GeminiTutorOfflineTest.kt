package com.strawbie.study

import com.strawbie.study.service.GeminiTutorService
import com.strawbie.study.service.TutorToolAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTutorOfflineTest {

    @Test
    fun parsesStartTimerCommand() {
        val res = GeminiTutorService.runOfflineCommandEngine("Start a 45 minute focus timer", false, true)
        assertTrue(res.toolActions.any { it is TutorToolAction.StartTimer && it.focusMinutes == 45 })
    }

    @Test
    fun parsesAddTaskAndCompleteCommands() {
        val add = GeminiTutorService.runOfflineCommandEngine("Add Finish STM32 PWM notes to my list", false, true)
        val addAction = add.toolActions.filterIsInstance<TutorToolAction.AddTask>().firstOrNull()
        assertEquals("Finish STM32 PWM notes", addAction?.title)

        val done = GeminiTutorService.runOfflineCommandEngine("Check off math homework", false, true)
        val doneAction = done.toolActions.filterIsInstance<TutorToolAction.CompleteTask>().firstOrNull()
        assertEquals("math homework", doneAction?.titleQuery)
    }

    @Test
    fun parsesSceneSwitchAndMemory() {
        val scene = GeminiTutorService.runOfflineCommandEngine("Switch to Midnight Lab", false, true)
        assertTrue(scene.toolActions.any { it is TutorToolAction.SwitchScene && it.sceneId == "PROBING" })

        val mem = GeminiTutorService.runOfflineCommandEngine("Remember I have Physics exam on Friday", false, true)
        val save = mem.toolActions.filterIsInstance<TutorToolAction.SaveMemory>().firstOrNull()
        assertEquals("I have Physics exam on Friday", save?.note)
    }

    @Test
    fun skipsMemoryWhenDisabled() {
        val mem = GeminiTutorService.runOfflineCommandEngine("Remember secret note", false, memoryEnabled = false)
        assertTrue(mem.toolActions.isEmpty())
    }
}
