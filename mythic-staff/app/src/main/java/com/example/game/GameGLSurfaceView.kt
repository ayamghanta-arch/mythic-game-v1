package com.example.game

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView

class GameGLSurfaceView(
    context: Context,
    simulation: GameSimulation,
) : GLSurfaceView(context) {
    init {
        setEGLContextClientVersion(2)
        // Opaque RGB888 + 16-bit depth avoids alpha compositing stalls in SurfaceSyncGroup
        setEGLConfigChooser(8, 8, 8, 0, 16, 0)
        holder.setFormat(PixelFormat.OPAQUE)
        preserveEGLContextOnPause = true
        setRenderer(GameRenderer(simulation))
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
