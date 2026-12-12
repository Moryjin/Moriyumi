package com.moryjin.moriyumi.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MoriyumiMacrobenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = benchmarkRule.measureRepeated(
        packageName = BENCH_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.None(),
        iterations = 5,
        startupMode = StartupMode.COLD,
    ) {
        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.pkg(BENCH_PACKAGE)), 5_000)
    }

    @Test
    fun scrollNotesListAndOpenEditor() = benchmarkRule.measureRepeated(
        packageName = BENCH_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.None(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.textContains("ملاحظة اختبار")), 8_000)
        },
    ) {
        val w = device.displayWidth
        val h = device.displayHeight
        // Fling down 5 times and up 3 times across the notes list
        repeat(5) {
            device.swipe(w / 2, (h * 0.78f).toInt(), w / 2, (h * 0.22f).toInt(), 8)
            device.waitForIdle(250)
        }
        repeat(3) {
            device.swipe(w / 2, (h * 0.25f).toInt(), w / 2, (h * 0.78f).toInt(), 8)
            device.waitForIdle(250)
        }
        // Open a note into the editor and scroll
        val noteCard = device.findObject(By.textContains("ملاحظة اختبار"))
        if (noteCard != null) {
            noteCard.click()
            device.waitForIdle(600)
            device.swipe(w / 2, (h * 0.75f).toInt(), w / 2, (h * 0.25f).toInt(), 10)
            device.waitForIdle(250)
            device.pressBack()
            device.waitForIdle(400)
        }
    }

    companion object {
        const val BENCH_PACKAGE = "com.moryjin.moriyumi.bench"
    }
}
