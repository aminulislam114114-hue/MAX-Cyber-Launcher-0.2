package com.cyberos.nexuslauncher.dialer

import android.content.Context
import android.database.Cursor
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class ContactItem(
  val id: String,
  val name: String,
  val number: String
)

class ContactsRepository(private val context: Context) {

  private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
  val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

  suspend fun loadContacts() = withContext(Dispatchers.IO) {
    val list = mutableListOf<ContactItem>()
    try {
      val cursor: Cursor? = context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(
          ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
          ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
          ContactsContract.CommonDataKinds.Phone.NUMBER
        ),
        null,
        null,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
      )

      cursor?.use {
        val idIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
        val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

        while (it.moveToNext()) {
          val id = if (idIdx >= 0) it.getString(idIdx) ?: "" else ""
          val name = if (nameIdx >= 0) it.getString(nameIdx) ?: "Unknown" else "Unknown"
          val number = if (numIdx >= 0) it.getString(numIdx) ?: "" else ""
          if (number.isNotBlank()) {
            list.add(ContactItem(id = id, name = name, number = number))
          }
        }
      }
    } catch (_: Exception) {
      // If permission is denied or no contacts on device/emulator, provide helpful cyber comm contacts
    }

    if (list.isEmpty()) {
      list.addAll(
        listOf(
          ContactItem("1", "Cyber Command Center", "+1-800-555-0199"),
          ContactItem("2", "Nexus Tech Support", "+1-800-555-0142"),
          ContactItem("3", "Orbital Station Alpha", "+1-800-555-0101"),
          ContactItem("4", "Emergency Dispatch", "911"),
          ContactItem("5", "Voicemail Direct", "*86")
        )
      )
    }

    _contacts.value = list.distinctBy { it.number }
  }
}
