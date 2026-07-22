package dev.lsy.vinylscrobbler.data.log

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class LogEntry(
    val id: Long,
    val timeMillis: Long,
    val level: Level,
    val tag: String,
    val message: String,
) {
    enum class Level { INFO, ERROR }
}

object ActivityLog {

    private const val MAX_ENTRIES = 300
    private const val FILE_NAME = "activity.log"

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    private val sequence = AtomicLong(0L)
    private var file: File? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ioMutex = Mutex()

    fun initialize(context: Context) {
        file = File(context.applicationContext.filesDir, FILE_NAME)
        _entries.update { loadTail() }
    }

    fun info(tag: String, message: String) = add(LogEntry.Level.INFO, tag, message)

    fun error(tag: String, message: String) = add(LogEntry.Level.ERROR, tag, message)

    fun clear() {
        _entries.update { emptyList() }
        ioScope.launch { ioMutex.withLock { writeAll(emptyList()) } }
    }

    /** Lines currently on disk; only touched under [ioMutex]. */
    private var linesOnDisk = 0

    fun snapshotText(): String =
        _entries.value.joinToString("\n") { entry ->
            "${timestamp(entry.timeMillis)} [${entry.level.name}] ${entry.tag}: ${entry.message}"
        }

    private fun add(level: LogEntry.Level, tag: String, message: String) {
        // Built outside update(): that lambda re-runs on CAS contention, so allocating the id
        // inside it would hand out duplicate ids (they are used as list keys).
        val entry = LogEntry(sequence.getAndIncrement(), System.currentTimeMillis(), level, tag, sanitize(message))
        _entries.update { list -> (list + entry).takeLast(MAX_ENTRIES) }
        ioScope.launch { ioMutex.withLock { append(entry) } }
    }

    private fun loadTail(): List<LogEntry> {
        val source = file ?: return emptyList()
        return runCatching {
            if (!source.exists()) return@runCatching emptyList()
            val lines = source.readLines()
            linesOnDisk = lines.size
            lines
                .mapNotNull { line -> parse(line) }
                .takeLast(MAX_ENTRIES)
                .map { entry -> entry.copy(id = sequence.getAndIncrement()) }
        }.getOrDefault(emptyList())
    }

    /** Appends a single line; compacts to the in-memory window once the file grows too far. */
    private fun append(entry: LogEntry) {
        val target = file ?: return
        runCatching {
            target.appendText(serialize(entry) + "\n")
            linesOnDisk += 1
            if (linesOnDisk > MAX_ENTRIES * 2) writeAll(_entries.value)
        }
    }

    private fun writeAll(list: List<LogEntry>) {
        val target = file ?: return
        runCatching {
            target.bufferedWriter().use { writer ->
                for (entry in list) {
                    writer.write(serialize(entry))
                    writer.newLine()
                }
            }
            linesOnDisk = list.size
        }
    }

    private fun serialize(entry: LogEntry): String =
        "${entry.timeMillis}\t${entry.level.name}\t${entry.tag}\t${entry.message}"

    private fun parse(line: String): LogEntry? {
        if (line.isBlank()) return null
        val parts = line.split('\t', limit = 4)
        if (parts.size < 4) return null
        val millis = parts[0].toLongOrNull() ?: return null
        val level = runCatching { LogEntry.Level.valueOf(parts[1]) }.getOrNull() ?: return null
        return LogEntry(id = 0L, timeMillis = millis, level = level, tag = parts[2], message = parts[3])
    }

    private fun sanitize(message: String): String =
        message.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ')

    private fun timestamp(millis: Long): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(millis))
}
