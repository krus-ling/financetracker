package ru.krusling.limito.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Генератор Baseline Profile для критических пользовательских путей Лимито:
 * холодный старт, отрисовка главного экрана, скролл ленты и переключение вкладок.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = PACKAGE_NAME,
            maxIterations = 6,
            stableIterations = 2,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()

            // Ждём завершения SplashScreen и появления нижней навигации
            device.wait(Until.hasObject(By.text("Главная")), WAIT_TIMEOUT_MS)
            device.waitForIdle()

            // Небольшой скролл главного экрана (карточка баланса, счета, история)
            val centerX = device.displayWidth / 2
            val startY = (device.displayHeight * 0.72f).toInt()
            val endY = (device.displayHeight * 0.28f).toInt()
            device.swipe(centerX, startY, centerX, endY, 18)
            device.waitForIdle()
            device.swipe(centerX, endY, centerX, startY, 18)
            device.waitForIdle()

            // Прогрев всех 4 вкладок HorizontalPager
            listOf("Лимиты", "Аналитика", "Профиль", "Главная").forEach { tabLabel ->
                val tab = device.wait(Until.findObject(By.text(tabLabel)), WAIT_TIMEOUT_MS)
                tab?.click()
                device.waitForIdle()
            }
        }
    }

    private companion object {
        const val PACKAGE_NAME = "ru.krusling.limito"
        const val WAIT_TIMEOUT_MS = 10_000L
    }
}
