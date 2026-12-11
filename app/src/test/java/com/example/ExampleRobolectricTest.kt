package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.ViewOnceVaultEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("WA Toolkit", appName)
  }

  @Test
  fun bridgeErrorParser_extractsCategoryCodeAndCooldown() {
    val rawJson = """
        {
          "ok": false,
          "errorCode": "PAIRING_COOLDOWN",
          "category": "RATE_LIMIT",
          "severity": "WARN",
          "userMessage": "Too many pairing attempts. Wait before retrying.",
          "retryable": true,
          "retryAfterMs": 12500,
          "count": 3,
          "timestamp": "2026-12-11T08:00:00Z"
        }
    """.trimIndent()
    val parsed = ViewOnceVaultEngine.parseBridgeErrorJson(rawJson, 429)
    assertEquals("PAIRING_COOLDOWN", parsed.code)
    assertEquals("RATE_LIMIT", parsed.category)
    assertEquals("WARN", parsed.severity)
    assertEquals("Too many pairing attempts. Wait before retrying.", parsed.userMessage)
    assertTrue(parsed.retryable)
    assertEquals(12500L, parsed.retryAfterMs)
    assertEquals(3, parsed.count)
  }

  @Test
  fun bridgeHealthParser_extractsDbStatusUptimeAndRecentErrors() {
    val rawHealth = """
        {
          "ok": true,
          "connected": true,
          "status": "open",
          "linkedPhone": "94771234567",
          "uptimeSec": 342,
          "activeSessions": 1,
          "dbStatus": "connected",
          "pluginsLoaded": 2,
          "dailySendCount": 4,
          "dailySendCap": 40,
          "cachedMessages": 18,
          "recentErrors": [
            {
              "errorCode": "SOCKET_PING_TIMEOUT",
              "category": "NETWORK",
              "severity": "INFO",
              "userMessage": "Temporary ping hiccup recovered.",
              "retryable": true,
              "count": 2
            }
          ]
        }
    """.trimIndent()
    val status = ViewOnceVaultEngine.parseHealthStatusJson(rawHealth)
    assertTrue(status.isOnline)
    assertTrue(status.waConnected)
    assertEquals("open", status.status)
    assertEquals("94771234567", status.linkedPhone)
    assertEquals(342L, status.uptimeSec)
    assertEquals(1, status.activeSessions)
    assertEquals("connected", status.dbStatus)
    assertEquals(2, status.pluginsLoaded)
    assertEquals(1, status.recentErrors.size)
    assertEquals("SOCKET_PING_TIMEOUT", status.lastError?.code)
    assertEquals(2, status.lastError?.count)
  }
}
