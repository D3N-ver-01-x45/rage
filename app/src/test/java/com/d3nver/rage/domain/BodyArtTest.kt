package com.d3nver.rage.domain

import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyArtTest {
    @Test fun everyMuscleCanBeSeenOnItsSide() {
        val drawn = BodyArt.Side.entries.associateWith { side ->
            val img = ImageIO.read(File("src/main/assets/muscles/body_${side.file}_parts.png")).raster
            IntArray(256).also { n -> for (y in 0 until img.height) for (x in 0 until img.width) n[img.getSample(x, y, 0)]++ }
        }
        for (m in Muscle.entries) {
            val pixels = BodyArt.numbers(listOf(m)).sumOf { drawn.getValue(BodyArt.side(m))[it] }
            assertTrue("${m.label} has $pixels pixels", pixels > 1500)
        }
    }

    @Test fun aBigMuscleLightsUpWithItsParts() {
        assertEquals(setOf(Muscle.UpperChest, Muscle.LowerChest), BodyArt.parts(Muscle.Chest))
        assertEquals(setOf(Muscle.UpperChest), BodyArt.parts(Muscle.UpperChest))
        assertEquals(setOf(Muscle.Abs), BodyArt.parts(Muscle.Abs))
    }
}
