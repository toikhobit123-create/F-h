package com.example.util

import android.util.Log

object AppLogger {
    fun d(tag: String, message: String) {
        try {
            Log.d(tag, message)
        } catch (_: RuntimeException) {
            println("D/$tag: $message")
        }
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        try {
            if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
        } catch (_: RuntimeException) {
            System.err.println("W/$tag: $message${throwable?.let { " (${it.message})" }.orEmpty()}")
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        try {
            if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
        } catch (_: RuntimeException) {
            System.err.println("E/$tag: $message${throwable?.let { "\n${it.stackTraceToString()}" }.orEmpty()}")
        }
    }
}
