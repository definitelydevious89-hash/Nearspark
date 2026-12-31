package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.UserProgress
import com.example.data.model.currentDailyKey
import com.example.data.model.currentWeeklyKey
import com.example.data.model.distanceKmBetween
import com.example.data.model.evaluateChallenges
import com.example.data.model.levelFromXp
import com.example.data.model.matchCompatibilityPercent
import com.example.data.model.sharedInterestsBetween
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("NearSpark", appName)
  }

  @Test
  fun `main activity launches auth screen and enters guest mode cleanly`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("auth_submit_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("explore_as_guest_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Guest Preview Pass").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_chats").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("chats_tab_global_rooms").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_chat_room_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("global_rooms_list")
      .performScrollToNode(hasTestTag("global_room_card_guest_room_world"))
    composeTestRule.onNodeWithTag("global_room_card_guest_room_world").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Welcome to Global Welcome Lounge! Chat with anyone around the world in PG-13 safety.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("room_message_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("room_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tab_live").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_stream_card_stream_guest_demo_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_room_fullscreen_stage").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_hud_visibility_toggle").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_chat_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_room_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tab_profile").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("guest_admin_info_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("guest_admin_photo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("guest_contact_admin_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("contact_admin_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("contact_admin_photo").assertIsDisplayed()
  }

  @Test
  fun `matching and distance calculations work as expected`() {
    val shared = sharedInterestsBetween(listOf("Coffee", "Hiking"), listOf("hiking", "Live Music"))
    assertEquals(listOf("hiking"), shared)
    val compat = matchCompatibilityPercent(listOf("Coffee", "Hiking"), listOf("Coffee", "Hiking"))
    assertEquals(99, compat)
    val km = distanceKmBetween(47.61, -122.33, 47.61, -122.33)
    assertEquals(1, km)
  }

  @Test
  fun `levels and challenges compute completion accurately`() {
    assertEquals(1, levelFromXp(0L))
    assertEquals(3, levelFromXp(240L))

    val progress = UserProgress(
      userId = "u1",
      viewerXp = 150L,
      streamerXp = 210L,
      sparkCoins = 300L,
      swipesToday = 3L,
      liveEngagementsToday = 2L,
      hostedSessionsToday = 1L,
      chatsAndCallsWeek = 5L,
      battleAndGiftScoreWeek = 50L,
      dailyKey = currentDailyKey(),
      weeklyKey = currentWeeklyKey(),
    )
    val challenges = evaluateChallenges(progress)
    assertEquals(5, challenges.size)
    assertTrue(challenges.all { it.completed && !it.claimed })
  }

  @Test
  fun `online presence freshness respects onlineNow flag and 3 minute window`() {
    val nowMs = 1_700_000_000_000L
    val freshTs = com.google.firebase.Timestamp(java.util.Date(nowMs - 60_000L))
    val staleTs = com.google.firebase.Timestamp(java.util.Date(nowMs - 240_000L))

    val freshOnlineUser = com.example.data.model.UserProfile(
      userId = "u_online",
      displayName = "Online User",
      onlineNow = true,
      lastActiveAt = freshTs,
    )
    val staleUser = com.example.data.model.UserProfile(
      userId = "u_stale",
      displayName = "Stale User",
      onlineNow = true,
      lastActiveAt = staleTs,
    )
    val offlineUser = com.example.data.model.UserProfile(
      userId = "u_offline",
      displayName = "Offline User",
      onlineNow = false,
      lastActiveAt = freshTs,
    )

    assertTrue(freshOnlineUser.isEffectivelyOnline(nowMs))
    assertTrue(!staleUser.isEffectivelyOnline(nowMs))
    assertTrue(!offlineUser.isEffectivelyOnline(nowMs))
  }
}
