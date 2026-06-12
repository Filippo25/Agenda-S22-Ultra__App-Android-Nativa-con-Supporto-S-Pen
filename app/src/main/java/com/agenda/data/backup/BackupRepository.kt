package com.agenda.data.backup

interface BackupRepository {
    suspend fun exportAll(): String
    suspend fun importAll(jsonString: String): ImportResult
    suspend fun wipeEverything()
}
