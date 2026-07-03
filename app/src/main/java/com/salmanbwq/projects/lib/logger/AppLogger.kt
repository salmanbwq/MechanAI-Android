import android.util.Log
import com.salmanbwq.projects.lib.logger.LogLevel
import com.salmanbwq.projects.lib.logger.Logger
import kotlin.reflect.KClass

object AppLogger {

    var minLevel: LogLevel = LogLevel.DEBUG

    private val loggers = mutableMapOf<String, Logger>()

    fun getLogger(klass: KClass<*>): Logger {
        val tag = klass.simpleName ?: "Unknown"
        return loggers.getOrPut(tag) { Logger(tag) }
    }

    internal fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) {
        if (level.priority < minLevel.priority) return
        when (level) {
            LogLevel.DEBUG -> Log.d(tag, message, throwable)
            LogLevel.INFO -> Log.i(tag, message, throwable)
            LogLevel.WARN -> Log.w(tag, message, throwable)
            LogLevel.ERROR -> Log.e(tag, message, throwable)
        }
    }
}

