package com.starto.android.app

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi", application = StartoApplication::class)
class StartoAppEndToEndUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun saveScreenshot(name: String) {
        val outDir = File("/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/646cf4bf-e1cd-417c-a5f1-43399b75df2e/preview")
        outDir.mkdirs()
        composeRule.waitForIdle()
        val decorView = composeRule.activity.window.decorView
        val width = decorView.width.coerceAtLeast(780)
        val height = decorView.height.coerceAtLeast(1688)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        composeRule.runOnUiThread {
            decorView.draw(canvas)
        }
        FileOutputStream(File(outDir, "$name.png")).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
    }

    @Test
    fun fullEndToEndWalkthroughAndRenderScreenshots() {
        // 1. Today (Market stage) -> 1:1 prototype morning letter with Noto Serif SC
        composeRule.onNodeWithText("市场冲刺期").assertIsDisplayed()
        composeRule.onNodeWithText("早上好，小林").assertIsDisplayed()
        saveScreenshot("android_01_today_market")

        // 2. Today (School stage) -> switch stage pill
        composeRule.onNodeWithText("市场冲刺期").performClick()
        composeRule.onNodeWithText("校内破冰期").assertIsDisplayed()
        composeRule.onNodeWithText("大创与课程设计合并路线").assertIsDisplayed()
        saveScreenshot("android_02_today_school")

        // 3. Chat tab -> verify Anthropic cover_blog card + 2-option radio Clarify card
        composeRule.onNodeWithText("对话").performClick()
        composeRule.onNodeWithText("阿星").assertIsDisplayed()
        composeRule.onNodeWithText("Anthropic · 精选博客").assertIsDisplayed()
        composeRule.onNodeWithText("全部还成立").assertIsDisplayed()
        saveScreenshot("android_03_chat")

        // 4. Tap Agent avatar -> verify 1:1 #agentScr (动态 / 定时 / 日记)
        composeRule.onNodeWithText("阿星").performClick()
        composeRule.onNodeWithText("动态").assertIsDisplayed()
        composeRule.onNodeWithText("定时").assertIsDisplayed()
        composeRule.onNodeWithText("日记").assertIsDisplayed()
        saveScreenshot("android_07_agent_profile")
        composeRule.onNodeWithContentDescription("返回").performClick()

        // 5. Archive tab -> verify crown card + 2-col grid
        composeRule.onNodeWithText("档案").performClick()
        composeRule.onNodeWithText("我对小林的了解").assertIsDisplayed()
        composeRule.onNodeWithText("全部").assertIsDisplayed()
        saveScreenshot("android_04_archive")

        // 6. Settings -> verify real mentor_banner featured listing -> toggle Dark mode -> capture Dark Today
        composeRule.onNodeWithText("今日").performClick()
        composeRule.onNodeWithContentDescription("设置").performClick()
        composeRule.onNodeWithText("设置").assertIsDisplayed()
        composeRule.onNodeWithText("邀请好友").assertIsDisplayed()
        saveScreenshot("android_05_settings")

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("浅色暖纸", substring = true))
        composeRule.onNodeWithText("浅色暖纸", substring = true).performClick()
        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.onNodeWithText("早上好，小林").assertIsDisplayed()
        saveScreenshot("android_08_today_dark")

        // 7. Switch back to Light -> Logout -> capture Login
        composeRule.onNodeWithContentDescription("设置").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("深空暗夜", substring = true))
        composeRule.onNodeWithText("深空暗夜", substring = true).performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("退出登录", substring = true))
        composeRule.onNodeWithText("退出登录", substring = true).performClick()
        composeRule.onNodeWithText("获取验证码").assertIsDisplayed()
        saveScreenshot("android_06_login")
    }
}
