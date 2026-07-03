package com.salmanbwq.projects.lib.utils

sealed class RecordingState {
    object Idle : RecordingState()
    object Recording : RecordingState()
    object Saving : RecordingState()
    object Saved : RecordingState()
}