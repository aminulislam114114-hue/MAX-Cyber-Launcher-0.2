package com.cyberos.nexuslauncher.max

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class TaskStatus { QUEUED, RUNNING, WAITING_CONFIRM, PAUSED, DONE, FAILED, STOPPED }

data class AgentTask(
    val id: String, val agent: AgentType, val input: String, val status: TaskStatus,
    val result: String?, val error: String?, val createdAt: Long, val updatedAt: Long
)

/** সব এজেন্টের কমন কন্ট্রোল: অবস্থা, Pause/Stop, Retry, ফল সেভ */
object TaskManager {
    private val _tasks = MutableStateFlow<List<AgentTask>>(emptyList())
    val tasks: StateFlow<List<AgentTask>> = _tasks.asStateFlow()
    private val jobs = HashMap<String, Job>()

    /** Retry/Resume-এর জন্য MaxController বসায় */
    var onRerun: ((AgentTask) -> Unit)? = null

    @Synchronized fun update(id: String, f: (AgentTask) -> AgentTask) {
        _tasks.value = _tasks.value.map { if (it.id == id) f(it).copy(updatedAt = System.currentTimeMillis()) else it }
    }

    fun setStatus(id: String, s: TaskStatus, result: String? = null, error: String? = null) =
        update(id) { it.copy(status = s, result = result ?: it.result, error = error) }

    fun get(id: String) = _tasks.value.firstOrNull { it.id == id }

    fun submit(scope: CoroutineScope, agent: AgentType, input: String, block: suspend (AgentTask) -> Unit): AgentTask {
        val now = System.currentTimeMillis()
        val t = AgentTask(UUID.randomUUID().toString(), agent, input, TaskStatus.QUEUED, null, null, now, now)
        synchronized(this) { _tasks.value = (listOf(t) + _tasks.value).take(50) }
        val job = scope.launch {
            setStatus(t.id, TaskStatus.RUNNING)
            try {
                block(t)
                if (get(t.id)?.status == TaskStatus.RUNNING) setStatus(t.id, TaskStatus.DONE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setStatus(t.id, TaskStatus.FAILED, error = e.message ?: "error")
            } finally {
                synchronized(this@TaskManager) { jobs.remove(t.id) }
            }
        }
        synchronized(this) { jobs[t.id] = job }
        return t
    }

    @Synchronized private fun cancelJob(id: String) { jobs.remove(id)?.cancel() }

    fun stop(id: String) { cancelJob(id); setStatus(id, TaskStatus.STOPPED) }

    /** কাজ থামিয়ে রাখে; Resume = শুরু থেকে আবার চালানো */
    fun pause(id: String) { cancelJob(id); setStatus(id, TaskStatus.PAUSED) }

    fun retry(id: String) { get(id)?.let { onRerun?.invoke(it) } }

    @Synchronized fun stopAll() {
        jobs.values.toList().forEach { it.cancel() }
        jobs.clear()
        _tasks.value = _tasks.value.map {
            if (it.status in listOf(TaskStatus.QUEUED, TaskStatus.RUNNING, TaskStatus.WAITING_CONFIRM, TaskStatus.PAUSED))
                it.copy(status = TaskStatus.STOPPED, updatedAt = System.currentTimeMillis()) else it
        }
    }

    fun clearFinished() {
        _tasks.value = _tasks.value.filter { it.status in listOf(TaskStatus.RUNNING, TaskStatus.QUEUED, TaskStatus.WAITING_CONFIRM, TaskStatus.PAUSED) }
    }

    /** ফল সেভ: "সেভ করা" তালিকায় একটি ছোট কথোপকথন হিসেবে রাখে */
    fun saveResult(c: Context, id: String): Boolean {
        val t = get(id) ?: return false
        val body = t.result ?: return false
        val cv = ChatStore.create(c)
        ChatStore.append(c, cv.id, ChatMsg("user", t.input, t.createdAt, t.agent.id))
        ChatStore.append(c, cv.id, ChatMsg("assistant", body, System.currentTimeMillis(), t.agent.id))
        ChatStore.rename(c, cv.id, "[${t.agent.label}] " + t.input.take(30))
        ChatStore.setSaved(c, cv.id, true)
        return true
    }
}
