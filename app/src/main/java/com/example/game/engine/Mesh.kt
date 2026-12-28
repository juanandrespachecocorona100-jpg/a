package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

/**
 * Interleaved 3D mesh (px, py, pz, nx, ny, nz, r, g, b) rendered with indexed triangles.
 */
class Mesh(
    vertices: FloatArray,
    indices: ShortArray
) {
    private val vertexBuffer: FloatBuffer
    private val indexBuffer: ShortBuffer
    val indexCount: Int = indices.size

    init {
        vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vertexBuffer.position(0)

        indexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
        indexBuffer.position(0)
    }

    fun draw(aPosition: Int, aNormal: Int, aColor: Int) {
        val stride = FLOATS_PER_VERTEX * 4

        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        if (aNormal >= 0) {
            vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        }

        if (aColor >= 0) {
            vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        }

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)

        GLES20.glDisableVertexAttribArray(aPosition)
        if (aNormal >= 0) GLES20.glDisableVertexAttribArray(aNormal)
        if (aColor >= 0) GLES20.glDisableVertexAttribArray(aColor)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 9
    }
}
