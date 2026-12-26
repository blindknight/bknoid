package com.bknoid.app.ui.game

import org.junit.Assert.assertEquals
import org.junit.Test

class PaddleTest {

    private val classic = PaddleVariant.Classic

    @Test
    fun classicPaddleMatchesBaseDimensions() {
        assertEquals(1f / 5f, classic.widthFraction, 0.0001f)
        assertEquals(1f / 30f, classic.heightFraction, 0.0001f)
        assertEquals(0.28f, classic.cornerRadiusRatio, 0.0001f)
    }

    @Test
    fun geometryPlacesPaddleAtBottomCentreWithRoundedCorners() {
        val geometry = classic.geometry(
            fieldWidth = 1000f,
            fieldHeight = 1000f,
            centerFraction = 0.5f,
            bottomInset = 12f,
        )

        assertEquals(400f, geometry.left, 0.001f)
        assertEquals(600f, geometry.right, 0.001f)
        assertEquals(500f, geometry.centerX, 0.001f)
        assertEquals(200f, geometry.width, 0.001f)
        assertEquals(1000f / 30f, geometry.height, 0.001f)
        assertEquals(1000f - 1000f / 30f - 12f, geometry.top, 0.001f)
        assertEquals(988f, geometry.bottom, 0.001f)
        assertEquals(geometry.height * 0.28f, geometry.cornerRadius, 0.001f)
    }

    @Test
    fun geometryClampsPaddleCentreToWalls() {
        val left = classic.geometry(
            fieldWidth = 1000f,
            fieldHeight = 1000f,
            centerFraction = -1f,
            bottomInset = 12f,
        )
        val right = classic.geometry(
            fieldWidth = 1000f,
            fieldHeight = 1000f,
            centerFraction = 2f,
            bottomInset = 12f,
        )

        assertEquals(0f, left.left, 0.001f)
        assertEquals(200f, left.right, 0.001f)
        assertEquals(800f, right.left, 0.001f)
        assertEquals(1000f, right.right, 0.001f)
    }

    @Test
    fun clampCenterKeepsWholePaddleInsideField() {
        assertEquals(0.1f, classic.clampCenter(-1f), 0.0001f)
        assertEquals(0.9f, classic.clampCenter(2f), 0.0001f)
        assertEquals(0.5f, classic.clampCenter(0.5f), 0.0001f)
    }

    @Test
    fun moveCenterFollowsHorizontalDrag() {
        assertEquals(
            0.6f,
            classic.moveCenter(
                currentCenterFraction = 0.5f,
                dragDeltaPx = 100f,
                fieldWidthPx = 1000f,
            ),
            0.0001f,
        )
        assertEquals(
            0.4f,
            classic.moveCenter(
                currentCenterFraction = 0.5f,
                dragDeltaPx = -100f,
                fieldWidthPx = 1000f,
            ),
            0.0001f,
        )
    }

    @Test
    fun moveCenterClampsAtBothWalls() {
        assertEquals(
            0.9f,
            classic.moveCenter(
                currentCenterFraction = 0.5f,
                dragDeltaPx = 10_000f,
                fieldWidthPx = 1000f,
            ),
            0.0001f,
        )
        assertEquals(
            0.1f,
            classic.moveCenter(
                currentCenterFraction = 0.5f,
                dragDeltaPx = -10_000f,
                fieldWidthPx = 1000f,
            ),
            0.0001f,
        )
    }
}
