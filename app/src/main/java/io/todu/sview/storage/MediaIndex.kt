package io.todu.sview.storage

import android.content.Context
import android.media.MediaScannerConnection
import android.util.Log
import java.io.File

/** 仅提交最终路径，系统异步维护媒体索引。 */
internal class MediaIndex(context: Context) {
    private val app = context.applicationContext

    fun scan(file: File) {
        MediaScannerConnection.scanFile(app, arrayOf(file.absolutePath), null, null)
    }

    /** 文件已提交，扫描失败不能让脚本误以为需要重新写入。 */
    fun changed(file: File, directory: Boolean = false) {
        try {
            // 整个目录复制或删除时只通知一次，避免逐个文件建立连接。
            if (directory || DeviceResourceMime.type(file).substringBefore('/') in MEDIA_TYPES) scan(file)
        } catch (error: Exception) {
            Log.w("MediaIndex", "无法提交媒体扫描", error)
        }
    }

    private companion object {
        val MEDIA_TYPES = setOf("image", "video", "audio")
    }
}
