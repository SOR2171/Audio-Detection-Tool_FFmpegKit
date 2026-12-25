package com.github.sor2171.audiodetectiontool.core.service

import com.github.sor2171.audiodetectiontool.core.entity.ManagedTempFile

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object TempFileManager {
    fun listTempFiles(): List<ManagedTempFile>
    fun deleteTempFile(path: String): Boolean
    fun clearAllTempFiles(): Int
}
