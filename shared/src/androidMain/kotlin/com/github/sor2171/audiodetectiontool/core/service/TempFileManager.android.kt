package com.github.sor2171.audiodetectiontool.core.service

import com.github.sor2171.audiodetectiontool.core.entity.ManagedTempFile
import java.io.File
import java.util.concurrent.atomic.AtomicLong

private const val MANAGED_TEMP_DIR_NAME = "adt_managed_audio_temp"
private const val TEMP_FILE_PREFIX = "adt_tmp_"
private val tempSequence = AtomicLong(0L)

private fun managedTempDir(): File =
    File(System.getProperty("java.io.tmpdir"), MANAGED_TEMP_DIR_NAME).apply {
        if (!exists()) {
            mkdirs()
        }
    }

/**
 * 内部命名规则：为转码生成的受管临时音频文件构建唯一且可识别的文件名。
 *
 * 格式：`adt_tmp_<sanitizedStem>_<timestampMillis>_<seq>.<ext>`
 * - 统一前缀 `adt_tmp_` 便于识别由 ADT 创建的临时文件；
 * - 保留清洗后的源文件名主干（仅字母、数字、`_`、`-`，最长 32 字符）以便排查与用户辨认；
 * - 追加毫秒时间戳与递增序号避免同名或并发导入时发生文件覆盖冲突。
 */
internal fun buildTempFileName(sourceFileName: String, targetExtension: String): String {
    val rawStem = sourceFileName.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.', sourceFileName)
    val sanitizedStem = rawStem
        .replace(Regex("[^A-Za-z0-9_-]"), "_")
        .trim('_')
        .take(32)
        .ifEmpty { "audio" }
    val sanitizedExt = targetExtension
        .removePrefix(".")
        .filter { it.isLetterOrDigit() }
        .lowercase()
        .ifEmpty { "tmp" }
    val timestamp = System.currentTimeMillis()
    val seq = tempSequence.incrementAndGet()
    return "${TEMP_FILE_PREFIX}${sanitizedStem}_${timestamp}_${seq}.$sanitizedExt"
}

internal fun createManagedTempFile(sourceFileName: String, targetExtension: String): File =
    File(managedTempDir(), buildTempFileName(sourceFileName, targetExtension))

actual object TempFileManager {
    actual fun listTempFiles(): List<ManagedTempFile> {
        val dir = managedTempDir()
        val files = dir.listFiles()?.filter { it.isFile } ?: return emptyList()
        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                ManagedTempFile(
                    name = file.name,
                    path = file.absolutePath,
                    sizeBytes = file.length()
                )
            }
    }

    actual fun deleteTempFile(path: String): Boolean {
        val dir = managedTempDir().canonicalFile
        val target = File(path).canonicalFile
        if (target.parentFile != dir || !target.isFile) return false
        return target.delete()
    }

    actual fun clearAllTempFiles(): Int {
        val dir = managedTempDir()
        val files = dir.listFiles()?.filter { it.isFile } ?: return 0
        var deletedCount = 0
        for (file in files) {
            if (file.delete()) {
                deletedCount++
            }
        }
        return deletedCount
    }
}
