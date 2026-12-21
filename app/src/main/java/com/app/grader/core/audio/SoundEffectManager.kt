package com.app.grader.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.app.grader.R
import com.app.grader.domain.repository.AppConfigRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SoundEffectManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appConfigRepository: AppConfigRepository,
) {
    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var soundPool: SoundPool? = null
    private var approvedSoundId: Int = 0
    private var finishedSoundId: Int = 0
    private var isApprovedLoaded: Boolean = false
    private var isFinishedLoaded: Boolean = false
    private var pendingPlayApproved: Boolean = false
    private var pendingPlayFinished: Boolean = false

    @Synchronized
    private fun ensureSoundPool(): SoundPool {
        soundPool?.let { return it }
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attributes)
            .build()
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status != 0) return@setOnLoadCompleteListener
            when (sampleId) {
                approvedSoundId -> {
                    isApprovedLoaded = true
                    if (pendingPlayApproved) {
                        pendingPlayApproved = false
                        playLoadedSound(pool, approvedSoundId)
                    }
                }
                finishedSoundId -> {
                    isFinishedLoaded = true
                    if (pendingPlayFinished) {
                        pendingPlayFinished = false
                        playLoadedSound(pool, finishedSoundId, 0.65f)
                    }
                }
            }
        }
        approvedSoundId = pool.load(context, R.raw.course_approved, 1)
        finishedSoundId = pool.load(context, R.raw.course_finished, 1)
        soundPool = pool
        return pool
    }

    fun preload() {
        if (!appConfigRepository.isSoundEffectsEnabled()) return
        ensureSoundPool()
    }

    fun playCourseApproved() {
        if (!appConfigRepository.isSoundEffectsEnabled()) return
        if (!isDeviceAudible()) return

        val pool = ensureSoundPool()
        if (isApprovedLoaded) {
            playLoadedSound(pool, approvedSoundId, 0.85f)
        } else {
            pendingPlayApproved = true
        }
    }

    fun playCourseFinished() {
        if (!appConfigRepository.isSoundEffectsEnabled()) return
        if (!isDeviceAudible()) return

        val pool = ensureSoundPool()
        if (isFinishedLoaded) {
            playLoadedSound(pool, finishedSoundId, 0.65f)
        } else {
            pendingPlayFinished = true
        }
    }

    private fun playLoadedSound(pool: SoundPool, soundId: Int, volume: Float = 0.85f) {
        if (!appConfigRepository.isSoundEffectsEnabled()) return
        if (!isDeviceAudible()) return
        pool.play(soundId, volume, volume, 1, 0, 1.0f)
    }

    private fun isDeviceAudible(): Boolean {
        val manager = audioManager ?: return true
        return manager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    @Synchronized
    fun release() {
        soundPool?.release()
        soundPool = null
        approvedSoundId = 0
        finishedSoundId = 0
        isApprovedLoaded = false
        isFinishedLoaded = false
        pendingPlayApproved = false
        pendingPlayFinished = false
    }
}
