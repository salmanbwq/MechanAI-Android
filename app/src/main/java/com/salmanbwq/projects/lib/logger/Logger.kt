package com.salmanbwq.projects.lib.logger

class Logger internal constructor(private val tag: String) {

    fun debug(message: String, throwable: Throwable? = null) =
        AppLogger.log(LogLevel.DEBUG, tag, message, throwable)

    fun info(message: String, throwable: Throwable? = null) =
        AppLogger.log(LogLevel.INFO, tag, message, throwable)

    fun warn(message: String, throwable: Throwable? = null) =
        AppLogger.log(LogLevel.WARN, tag, message, throwable)

    fun error(message: String, throwable: Throwable? = null) =
        AppLogger.log(LogLevel.ERROR, tag, message, throwable)
}

