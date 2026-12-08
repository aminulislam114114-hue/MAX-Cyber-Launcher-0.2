package com.cyberos.nexuslauncher.max

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color as AColor
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.R
import kotlin.math.abs
import kotlin.math.hypot

private class OverlayOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val ssc = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = ssc.savedStateRegistry
    fun create() { ssc.performAttach(); ssc.performRestore(null); reg.currentState = Lifecycle.State.RESUMED }
    fun destroy() { reg.currentState = Lifecycle.State.DESTROYED; store.clear() }
}

/**
 * ভাসমান AI বাবল: যেকোনো অ্যাপের উপরে, টেনে সরানো যায়, কিনারায় লেগে যায়,
 * টেনে নিচের ✕ এ ফেললে লুকায়; ট্যাপে ছোট চ্যাট উইন্ডো।
 * ⚠️ "Display over other apps" অনুমতি লাগে।
 */
class BubbleService : Service() {

    companion object {
        const val CH = "max_bubble_channel"; const val ID = 6602
        const val ACTION_HIDE = "com.cyberos.nexuslauncher.max.BUBBLE_HIDE"
        @Volatile var running = false

        fun show(c: Context) {
            MaxPrefs.setBubbleOn(c, true)
            if (!Settings.canDrawOverlays(c) || running) return
            runCatching { ContextCompat.startForegroundService(c, Intent(c, BubbleService::class.java)) }
        }
        fun hide(c: Context) {
            MaxPrefs.setBubbleOn(c, false)
            runCatching { c.stopService(Intent(c, BubbleService::class.java)) }
        }
    }

    private lateinit var wm: WindowManager
    private var root: ComposeView? = null
    private var dismiss: TextView? = null
    private val owner = OverlayOwner()
    private lateinit var params: WindowManager.LayoutParams
    private var expanded by mutableStateOf(false)
    private var downX = 0f; private var downY = 0f; private var startX = 0; private var startY = 0; private var moved = false
    private val bubblePx get() = (56 * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

    override fun onCreate() {
        super.onCreate()
        running = true
        MaxController.init(application)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startFg()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        owner.create()
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = MaxPrefs.bubbleX(this@BubbleService); y = MaxPrefs.bubbleY(this@BubbleService)
            @Suppress("DEPRECATION")
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                MaxTheme {
                    if (expanded) ChatPanel(onCollapse = { updateExpanded(false) }, onHide = { hide(applicationContext) })
                    else MaxOrb(size = 56.dp, showLabel = false)
                }
            }
            setOnTouchListener(dragListener())
        }
        root = v
        wm.addView(v, params)
        SessionRegistry.start("bubble", "ভাসমান বাবল") { hide(applicationContext) }
    }

    private fun startFg() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CH, "Max বাবল", NotificationManager.IMPORTANCE_LOW))
        }
        val hide = PendingIntent.getService(this, 2, Intent(this, BubbleService::class.java).setAction(ACTION_HIDE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val emg = PendingIntent.getBroadcast(this, 3, Intent(this, EmergencyReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n: Notification = NotificationCompat.Builder(this, CH).setContentTitle("Max বাবল চালু")
            .setContentText("লুকাতে বা ইমার্জেন্সি লকে নিচের বাটন").setSmallIcon(R.drawable.ic_face_guard_shield)
            .setOngoing(true).addAction(0, "লুকাও", hide).addAction(0, "🛑 ইমার্জেন্সি", emg).build()
        val fgsType = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        runCatching {
            ServiceCompat.startForeground(this, ID, n, fgsType)
        }.onFailure {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) { MaxPrefs.setBubbleOn(this, false); stopSelf(); return START_NOT_STICKY }
        return START_STICKY
    }

    private fun dragListener() = View.OnTouchListener { _, e ->
        when (e.action) {
            MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; downX = e.rawX; downY = e.rawY; moved = false; true }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - downX; val dy = e.rawY - downY
                if (abs(dx) > 12 || abs(dy) > 12) {
                    moved = true; showDismiss()
                    params.x = (startX + dx).toInt(); params.y = (startY + dy).toInt()
                    root?.let { runCatching { wm.updateViewLayout(it, params) } }
                }
                true
            }
            MotionEvent.ACTION_UP -> { if (!moved) updateExpanded(true) else finishDrag(); true }
            else -> false
        }
    }

    private fun overDismiss(): Boolean {
        val dm = resources.displayMetrics
        val cx = params.x + bubblePx / 2f; val cy = params.y + bubblePx / 2f
        return hypot(cx - dm.widthPixels / 2f, cy - (dm.heightPixels - 140 * dm.density)) < 90 * dm.density
    }

    private fun finishDrag() {
        val over = overDismiss()
        hideDismiss()
        if (over) { hide(applicationContext); return }
        val w = resources.displayMetrics.widthPixels
        params.x = if (params.x + bubblePx / 2 > w / 2) w - bubblePx else 0
        root?.let { runCatching { wm.updateViewLayout(it, params) } }
        MaxPrefs.setBubblePos(this, params.x, params.y)
    }

    private fun showDismiss() {
        if (dismiss != null) return
        val dm = resources.displayMetrics
        val tv = TextView(this).apply {
            text = "✕"; textSize = 22f; setTextColor(AColor.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xCCFF3D71.toInt()) }
        }
        val size = (64 * dm.density).toInt()
        val p = WindowManager.LayoutParams(size, size, overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT)
            .apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = (108 * dm.density).toInt() }
        runCatching { wm.addView(tv, p); dismiss = tv }
    }

    private fun hideDismiss() { dismiss?.let { runCatching { wm.removeView(it) } }; dismiss = null }

    /** চ্যাট উইন্ডো খুললে ফোকাসযোগ্য (কিবোর্ডের জন্য); বন্ধ করলে আবার না-ফোকাসযোগ্য */
    private fun updateExpanded(v: Boolean) {
        expanded = v
        root?.setOnTouchListener(if (v) null else dragListener())
        params.flags = if (v) params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        else params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (!v) (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(root?.windowToken, 0)
        root?.let { runCatching { wm.updateViewLayout(it, params) } }
    }

    override fun onDestroy() {
        running = false
        hideDismiss()
        root?.let { runCatching { wm.removeView(it) } }
        root = null
        owner.destroy()
        SessionRegistry.end("bubble")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}

/** ছোট চ্যাট উইন্ডো + এজেন্ট/টাস্ক নিয়ন্ত্রণ */
@Composable
private fun ChatPanel(onCollapse: () -> Unit, onHide: () -> Unit) {
    val ctx = LocalContext.current
    val msgs by MaxController.messages.collectAsState()
    val agent by MaxController.agent.collectAsState()
    val state by MaxController.state.collectAsState()
    val caption by MaxController.caption.collectAsState()
    val notice by MaxController.notice.collectAsState()
    val tasks by TaskManager.tasks.collectAsState()
    var input by remember { mutableStateOf("") }
    @Suppress("DEPRECATION")
    val clip = LocalClipboardManager.current
    val list = rememberLazyListState()
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.lastIndex) }
    val task = tasks.firstOrNull()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaxBg,
        contentColor = Color.White,
        modifier = Modifier.width(320.dp).height(440.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("MAX • ${agent.label}", color = stateColor(state), fontSize = 14.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { MaxController.newConversation() }) { Text("নতুন", fontSize = 11.sp) }
                TextButton(onClick = onCollapse) { Text("▼", fontSize = 14.sp) }
                TextButton(onClick = onHide) { Text("🙈", fontSize = 14.sp) }
                TextButton(onClick = { EmergencyLock.activate(ctx, "বাবল বাটন") }) { Text("🛑", fontSize = 14.sp) }
            }
            if (notice.isNotBlank()) Text(notice, color = MaxAmber, fontSize = 11.sp)
            if (task != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${task.agent.label}: ${task.status.name}", fontSize = 11.sp, color = MaxCyan, modifier = Modifier.weight(1f))
                    if (task.status == TaskStatus.RUNNING) {
                        TextButton(onClick = { TaskManager.pause(task.id) }) { Text("⏸", fontSize = 13.sp) }
                        TextButton(onClick = { TaskManager.stop(task.id) }) { Text("⏹", fontSize = 13.sp) }
                    }
                    if (task.status in listOf(TaskStatus.FAILED, TaskStatus.STOPPED, TaskStatus.PAUSED))
                        TextButton(onClick = { TaskManager.retry(task.id) }) { Text("🔁", fontSize = 13.sp) }
                    if (task.status == TaskStatus.DONE && !task.result.isNullOrBlank())
                        TextButton(onClick = { TaskManager.saveResult(ctx, task.id) }) { Text("💾", fontSize = 13.sp) }
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                items(msgs) { m ->
                    val mine = m.role == "user"
                    Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                        Text(m.text, fontSize = 13.sp, color = Color.White,
                            modifier = Modifier.background(if (mine) Color0 else Color1, RoundedCornerShape(12.dp)).padding(8.dp).widthIn(max = 240.dp))
                    }
                }
            }
            if (state == MaxState.LISTENING && caption.isNotBlank()) Text("🎤 $caption", fontSize = 12.sp, color = MaxGreen)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { MaxController.toggleVoice() }) { Text("🎤", fontSize = 18.sp) }
                TextButton(onClick = { clip.getText()?.text?.let { input = it } }) { Text("📋", fontSize = 16.sp) }
                OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = Color.White), maxLines = 3,
                    placeholder = { Text("লিখুন…", fontSize = 12.sp) })
                TextButton(onClick = { MaxController.submitText(input); input = "" }) { Text("➤", fontSize = 18.sp) }
            }
        }
    }
}

private val Color0 = Color(0xFF0E3A48)
private val Color1 = Color(0xFF152030)
