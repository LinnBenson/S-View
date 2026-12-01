package io.todu.sview.runtime.api

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import io.todu.sview.runtime.storage.StoragePaths
import org.json.JSONObject
import java.io.FileInputStream
import java.util.UUID

/** 每个窗口保留一个播放器。媒体准备在接口工作线程进行，关闭窗口无需等待解码。 */
internal class FileAudioBridge(context: Context, private val paths: StoragePaths) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private var current: MediaPlayer? = null
    private var handle = ""
    private var focus: AudioFocusRequest? = null
    private var generation = 0L
    private var closed = false

    fun invoke(request: JSONObject): JSONObject = try {
        val args = request.getJSONObject("args")
        val method = request.getString("method")
        val value = if (method == "storage.play") play(args) else synchronized(this) {
            val player = current
            if (args.getString("id") == handle && player != null) {
                when (method) {
                    "storage.play.pause" -> pause(player)
                    "storage.play.resume" -> if (!player.isPlaying) start(player)
                    "storage.play.stop" -> release()
                    else -> throw IllegalArgumentException("未知播放操作")
                }
            } else check(method == "storage.play.stop") { "播放已结束" }
            JSONObject.NULL
        }
        JSONObject().put("ok", true).put("value", value)
    } catch (error: Exception) {
        ApiErrors.failure(error)
    }

    private fun play(args: JSONObject): String {
        val volume = (args.get("volume") as? Number)?.toDouble()
        require(volume != null && volume in 0.0..1.0) { "音量应在 0 到 1 之间" }
        val loop = args.get("loop") as? Boolean ?: throw IllegalArgumentException("loop 应为布尔值")
        val file = paths.resolve(args.getString("path")).file
        require(file.isFile) { "请选择已有的音频文件" }
        val version = synchronized(this) { check(!closed) { "窗口已关闭" }; ++generation }
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(attributes)
            FileInputStream(file).use { player.setDataSource(it.fd) }
            player.isLooping = loop
            player.setVolume(volume.toFloat(), volume.toFloat())
            player.setOnCompletionListener { finished(it) }
            player.setOnErrorListener { failed, _, _ -> finished(failed); true }
            player.prepare()
            synchronized(this) {
                check(!closed && version == generation) { "播放请求已取消" }
                release()
                current = player
                handle = UUID.randomUUID().toString()
                start(player)
                return handle
            }
        } catch (error: Exception) {
            synchronized(this) {
                if (current === player) release() else player.release()
            }
            throw error
        }
    }

    /** 每次恢复都重新申请焦点，忽略上一次焦点请求延迟送达的回调。 */
    private fun start(player: MediaPlayer) {
        lateinit var request: AudioFocusRequest
        request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener { change ->
                synchronized(this) {
                    if (change < 0 && current === player && focus === request) pause(player)
                }
            }.build()
        check(manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) { "未获得音频焦点" }
        focus = request
        try { player.start() } catch (error: Exception) { abandonFocus(); throw error }
    }

    private fun pause(player: MediaPlayer) {
        if (player.isPlaying) player.pause()
        abandonFocus()
    }

    private fun abandonFocus() {
        val previous = focus
        focus = null
        if (previous != null) manager.abandonAudioFocusRequest(previous)
    }

    @Synchronized private fun finished(player: MediaPlayer) {
        if (current === player) release()
    }

    private fun release() {
        val previous = current
        current = null
        abandonFocus()
        previous?.release()
    }

    @Synchronized fun close() {
        closed = true
        release()
    }
}
