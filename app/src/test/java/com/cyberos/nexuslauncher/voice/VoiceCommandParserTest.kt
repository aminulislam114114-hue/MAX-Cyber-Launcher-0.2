package com.cyberos.nexuslauncher.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

  @Test
  fun `parses open app command`() {
    val cmd = VoiceCommand.parse("open settings")
    assertTrue(cmd is VoiceCommand.OpenApp)
    assertEquals("settings", (cmd as VoiceCommand.OpenApp).appName)
  }

  @Test
  fun `parses launch app command`() {
    val cmd = VoiceCommand.parse("launch chrome")
    assertTrue(cmd is VoiceCommand.OpenApp)
    assertEquals("chrome", (cmd as VoiceCommand.OpenApp).appName)
  }

  @Test
  fun `parses call directive`() {
    val cmd = VoiceCommand.parse("call 911")
    assertTrue(cmd is VoiceCommand.CallTarget)
    assertEquals("911", (cmd as VoiceCommand.CallTarget).target)
  }

  @Test
  fun `parses ram purge command`() {
    val cmd = VoiceCommand.parse("boost ram")
    assertTrue(cmd is VoiceCommand.BoostRam)
  }

  @Test
  fun `parses weather check`() {
    val cmd = VoiceCommand.parse("what is the weather today")
    assertTrue(cmd is VoiceCommand.CheckWeather)
  }

  @Test
  fun `parses web search`() {
    val cmd = VoiceCommand.parse("search quantum computing")
    assertTrue(cmd is VoiceCommand.SearchWeb)
    assertEquals("quantum computing", (cmd as VoiceCommand.SearchWeb).query)
  }
}
