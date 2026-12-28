package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.AudioEngine
import com.example.game.GameSimulation
import com.example.game.GraphicsQuality
import com.example.game.HapticManager
import com.example.game.HudSnapshot
import com.example.game.Stance
import com.example.game.StoryProgressStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(application: Application) : AndroidViewModel(application) {
    val audio = AudioEngine()
    val haptics = HapticManager(application.applicationContext)
    val storyStore = StoryProgressStore(application.applicationContext)
    val simulation = GameSimulation(audio, haptics)

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    init {
        simulation.onSnapshot = { snap ->
            _hudState.value = snap
        }
        simulation.attachStoryStore(storyStore)
    }

    fun startGame() = simulation.startGame()
    fun restartGame() = simulation.startChapter(simulation.chapterIndex, showIntro = false)
    fun startChapter(index: Int) = simulation.startChapter(index, showIntro = true)
    fun startNextChapter() = simulation.startNextChapter()
    fun replayPrologue() = simulation.replayPrologue()
    fun advanceCutscene() = simulation.advanceCutscene()
    fun skipCutscene() = simulation.skipCutscene()
    fun openChapterSelect(open: Boolean) = simulation.openChapterSelect(open)
    fun togglePause() = simulation.togglePause()
    fun setQuality(quality: GraphicsQuality) = simulation.setGraphicsQuality(quality)
    fun toggleMute() = simulation.toggleMute()
    fun switchStance(stance: Stance) { simulation.requestedStance = stance }
    fun pressLight() { simulation.btnLightPressed = true }
    fun pressHeavy() { simulation.btnHeavyPressed = true }
    fun pressDodge() { simulation.btnDodgePressed = true }
    fun pressImmobilize() { simulation.btnImmobilizePressed = true }
    fun pressCloudStep() { simulation.btnCloudStepPressed = true }
    fun pressGourd() { simulation.btnGourdPressed = true }
    fun pressLockOn() { simulation.btnLockPressed = true }
    fun pressShrineRest() { simulation.btnShrinePressed = true }

    fun setMoveInput(x: Float, y: Float) {
        simulation.moveInputX = x
        simulation.moveInputY = y
    }

    fun addCameraDrag(dx: Float, dy: Float) {
        simulation.pendingCamDeltaX += dx
        simulation.pendingCamDeltaY += dy
    }

    override fun onCleared() {
        super.onCleared()
        simulation.onSnapshot = null
        audio.release()
    }
}
