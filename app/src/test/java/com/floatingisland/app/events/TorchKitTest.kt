package com.floatingisland.app.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TorchKitTest {

    @Test
    fun `maps brightness fractions to device strength levels`() {
        assertEquals(1, TorchKit.strengthLevel(0f, 5))
        assertEquals(1, TorchKit.strengthLevel(0.05f, 5))
        assertEquals(3, TorchKit.strengthLevel(0.5f, 5))
        assertEquals(4, TorchKit.strengthLevel(0.75f, 5))
        assertEquals(5, TorchKit.strengthLevel(0.95f, 5))
        assertEquals(5, TorchKit.strengthLevel(1f, 5))
        assertEquals(1, TorchKit.strengthLevel(0.8f, 1))
        assertEquals(1, TorchKit.strengthLevel(0.8f, 0))
    }

    @Test
    fun `maps strength levels back to brightness fractions`() {
        assertEquals(0.6f, TorchKit.brightnessFor(3, 5), 0.0001f)
        assertEquals(1f, TorchKit.brightnessFor(5, 5), 0.0001f)
        assertEquals(0.2f, TorchKit.brightnessFor(0, 5), 0.0001f)
        assertEquals(1f, TorchKit.brightnessFor(99, 5), 0.0001f)
        assertEquals(1f, TorchKit.brightnessFor(3, 1), 0.0001f)
    }

    @Test
    fun `best flashlight camera prefers the highest strength range and rear camera on ties`() {
        val weakAux = TorchKit.CameraCandidate(id = "0", maxStrength = 1, rear = true)
        val strongMain = TorchKit.CameraCandidate(id = "1", maxStrength = 10, rear = true)
        val weakFront = TorchKit.CameraCandidate(id = "2", maxStrength = 1, rear = false)
        assertEquals(strongMain, TorchKit.bestCamera(listOf(weakAux, strongMain, weakFront)))
        assertEquals(weakAux, TorchKit.bestCamera(listOf(weakFront, weakAux)))
        assertEquals(weakAux, TorchKit.bestCamera(listOf(weakAux, weakAux.copy(id = "3"))))
        assertNull(TorchKit.bestCamera(emptyList()))
    }
}
