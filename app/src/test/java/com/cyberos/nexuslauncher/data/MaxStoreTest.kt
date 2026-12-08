package com.cyberos.nexuslauncher.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MaxStoreTest {

  private lateinit var context: Context
  private lateinit var store: MaxStore

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences(MaxStore.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    store = MaxStore.get(context)
    store.hidden.toList().forEach { store.unhide(it) }
    store.lockedApps.toList().forEach { store.unlockApp(it) }
    store.notes.toList().forEach { store.deleteNote(it.id) }
    store.customNames.keys.toList().forEach { store.setName(it, null) }
    store.nameBook.clear()
    store.clearRing()
    store.setFont("system_mono")
    store.setDoubleTapLock(true)
    store.setFingerprintLock(false)
  }

  @Test
  fun `PBKDF2 pin verifies correct pin and rejects wrong pin`() {
    store.setPin("2580")
    assertTrue(store.hasPin)
    assertTrue(store.checkPin("2580"))
    assertFalse(store.checkPin("0000"))

    store.setPin("9137")
    assertTrue(store.checkPin("9137"))
    assertFalse(store.checkPin("2580"))
  }

  @Test
  fun `lock hide custom name and font preferences update store state`() {
    store.lockApp("com.whatsapp")
    assertTrue(store.isLocked("com.whatsapp"))
    store.unlockApp("com.whatsapp")
    assertFalse(store.isLocked("com.whatsapp"))

    store.hide("com.tencent.ig")
    assertTrue("com.tencent.ig" in store.hidden)
    store.unhide("com.tencent.ig")
    assertFalse("com.tencent.ig" in store.hidden)

    store.setName("com.android.chrome", "Browser X")
    assertEquals("Browser X", store.label("com.android.chrome", "Chrome"))
    store.setName("com.android.chrome", null)
    assertEquals("Chrome", store.label("com.android.chrome", "Chrome"))

    store.setFont("orbitron")
    assertEquals("orbitron", store.fontId)
  }

  @Test
  fun `ring slot management creates folders and restores removed folder apps`() {
    store.seedRingIfEmpty(listOf("com.a", "com.b"))
    assertEquals(2, store.ring.size)

    store.addApps(listOf("com.b", "com.c"))
    assertEquals(3, store.ring.size)

    store.createFolder("Games", listOf("com.a", "com.b"))
    val folder = store.ring.filterIsInstance<RingSlot.Folder>().first()
    assertEquals("Games", folder.name)
    assertEquals(listOf("com.a", "com.b"), folder.pkgs)
    assertTrue(store.ring.none { it is RingSlot.App && (it.pkg == "com.a" || it.pkg == "com.b") })

    store.removeFromFolder(folder.id, "com.a")
    assertTrue(store.ring.any { it is RingSlot.App && it.pkg == "com.a" })
    assertEquals(listOf("com.b"), (store.ring.filterIsInstance<RingSlot.Folder>().first()).pkgs)

    store.removeApp("com.c")
    assertTrue(store.ring.none { it is RingSlot.App && it.pkg == "com.c" })
  }

  @Test
  fun `notes CRUD and normalized caller name book work offline`() {
    store.saveNote(null, "Secret API access token")
    assertEquals(1, store.notes.size)
    val noteId = store.notes.first().id
    assertEquals("Secret API access token", store.notes.first().text)

    store.saveNote(noteId, "Updated private note")
    assertEquals(1, store.notes.size)
    assertEquals("Updated private note", store.notes.first().text)

    store.deleteNote(noteId)
    assertTrue(store.notes.isEmpty())

    store.saveName("+8801712345678", "Alex")
    assertEquals("Alex", store.lookupName("01712345678"))
    assertNull(store.lookupName("99"))
  }
}
