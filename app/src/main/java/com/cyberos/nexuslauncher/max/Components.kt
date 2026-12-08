package com.cyberos.nexuslauncher.max

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.cyberos.nexuslauncher.faceguard.FaceGuardSettingsScreen
import kotlinx.coroutines.launch

/** Face Guard সেটিংস — MaxSettings/FaceGuardBridge থেকে খোলার জন্য */
class FaceGuardSettingsActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaxTheme {
                Surface(color = MaxBg, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
                    FaceGuardSettingsScreen()
                }
            }
        }
    }
}

/** লেখা সিলেক্ট করলে মেনুতে "Max" ও Share টার্গেট: Translate/Summarize/Rewrite/Explain/Grammar */
class ClipboardActionsActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MaxController.init(application)

        val isProcessText = intent?.action == Intent.ACTION_PROCESS_TEXT
        val readOnly = intent?.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true) ?: true
        val rawText = if (isProcessText) {
            intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        } else {
            intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        }

        if (rawText.isBlank()) {
            Toast.makeText(this, "কোনো লেখা পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            MaxTheme {
                ClipboardToolDialog(
                    sourceText = rawText,
                    canReplace = isProcessText && !readOnly,
                    onReplace = { updated ->
                        setResult(RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, updated))
                        finish()
                    },
                    onClose = { finish() }
                )
            }
        }
    }
}

@Composable
internal fun ClipboardToolDialog(
    sourceText: String,
    canReplace: Boolean,
    onReplace: (String) -> Unit,
    onClose: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("translate") }
    var option by remember { mutableStateOf("Bengali") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val optionsByKind = remember {
        mapOf(
            "translate" to listOf("Bengali", "English", "Hindi"),
            "summarize" to listOf("short", "medium", "bullets"),
            "rewrite" to listOf("formal", "casual", "concise"),
            "explain" to listOf("simple"),
            "grammar" to listOf("fix")
        )
    }

    fun runTool(k: String, opt: String) {
        kind = k
        option = opt
        busy = true
        error = ""
        scope.launch {
            try {
                result = MaxController.textTool(k, sourceText, opt)
            } catch (e: LlmError.NoKeys) {
                error = S.t(ctx, "no_keys")
            } catch (e: LlmError.Exhausted) {
                error = S.t(ctx, "all_exhausted")
            } catch (e: IllegalStateException) {
                error = when (e.message) {
                    "locked" -> S.t(ctx, "locked")
                    "leak" -> S.t(ctx, "leak_blocked")
                    else -> S.t(ctx, "tool_failed")
                }
            } catch (_: Exception) {
                error = S.t(ctx, "net_err")
            } finally {
                busy = false
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaxBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .testTag("clipboard_tool_dialog")
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("MAX Clipboard Tool", color = MaxCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Note(sourceText.take(180) + if (sourceText.length > 180) "…" else "")

            ChipRow {
                listOf(
                    "translate" to "অনুবাদ",
                    "summarize" to "সারসংক্ষেপ",
                    "rewrite" to "পুনর্লিখন",
                    "explain" to "ব্যাখ্যা",
                    "grammar" to "ব্যাকরণ"
                ).forEach { (k, label) ->
                    Chip(label, kind == k) {
                        val firstOpt = optionsByKind[k]?.firstOrNull().orEmpty()
                        runTool(k, firstOpt)
                    }
                }
            }

            val subOpts = optionsByKind[kind].orEmpty()
            if (subOpts.size > 1) {
                ChipRow {
                    subOpts.forEach { o ->
                        Chip(o, option == o) { runTool(kind, o) }
                    }
                }
            }

            if (result.isBlank() && error.isBlank() && !busy) {
                Btn("চালান") { runTool(kind, option) }
            }

            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaxCyan)
                    Text("প্রক্রিয়াকরণ চলছে…", fontSize = 13.sp)
                }
            }
            if (error.isNotBlank()) Text(error, color = MaxRed, fontSize = 13.sp)
            if (result.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(result, modifier = Modifier.padding(12.dp).fillMaxWidth(), fontSize = 13.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("কপি") {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("MAX", result))
                        Toast.makeText(ctx, "কপি হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                    if (canReplace) {
                        Btn("প্রতিস্থাপন") { onReplace(result) }
                    }
                }
            }
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("বন্ধ") }
        }
    }
}

/** বাবলের নোটিফিকেশন থেকে ইমার্জেন্সি লক */
class EmergencyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        EmergencyLock.activate(context, "নোটিফিকেশন বাটন")
    }
}

/** Quick Settings টাইল: একবার ট্যাপে MAX ইমার্জেন্সি লক / আনলক */
class EmergencyTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        if (EmergencyLock.isLocked(this)) {
            AuthActivity.request(this, "ইমার্জেন্সি লক খুলুন") { ok ->
                if (ok) {
                    EmergencyLock.unlock(this)
                    syncTile()
                }
            }
        } else {
            EmergencyLock.activate(this, "কুইক সেটিংস টাইল")
            syncTile()
        }
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val locked = EmergencyLock.isLocked(this)
        tile.state = if (locked) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (locked) "MAX লকড" else "MAX ইমার্জেন্সি"
        tile.updateTile()
    }
}
