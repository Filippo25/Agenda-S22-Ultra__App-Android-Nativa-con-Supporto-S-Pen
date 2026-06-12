package com.agenda.data.backup

sealed class ImportResult {
    object Success : ImportResult()
    data class Error(val message: String) : ImportResult()
    data class IncompatibleSchema(val backupSchema: Int, val currentSchema: Int) : ImportResult()
}
