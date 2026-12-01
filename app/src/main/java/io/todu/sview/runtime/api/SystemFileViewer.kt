package io.todu.sview.runtime.api

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** 交给系统按文件类型选择应用，仅向接收方临时授权读取当前文件。 */
internal object SystemFileViewer {
    fun open(context: Context, file: File, type: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.device-files", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.clipData = android.content.ClipData.newRawUri("", uri)
        try { context.startActivity(intent) }
        catch (_: android.content.ActivityNotFoundException) { error("设备上没有可打开此文件的应用") }
    }
}
