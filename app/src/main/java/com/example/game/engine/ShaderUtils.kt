package com.example.game.engine

import android.opengl.GLES20
import android.util.Log

/**
 * Compiles and manages OpenGL ES 2.0 shaders for the 3D world and animated ocean water.
 */
object ShaderUtils {
    private const val TAG = "IslaCeroShader"

    const val WORLD_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            mat3 modelRot = mat3(
                uModelMatrix[0].xyz,
                uModelMatrix[1].xyz,
                uModelMatrix[2].xyz
            );
            vNormal = normalize(modelRot * aNormal);
            vColor = aColor;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val WORLD_FRAGMENT_SHADER = """
        precision mediump float;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;

        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uSkyAmbient;
        uniform vec3 uGroundAmbient;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCameraPos;
        uniform vec4 uTint;
        uniform vec3 uEmissive;
        uniform vec3 uPointLightPos;
        uniform vec3 uPointLightColor;
        uniform float uPointLightIntensity;
        uniform float uAlpha;

        void main() {
            vec3 n = normalize(vNormal);
            vec3 l = normalize(uLightDir);
            vec3 v = normalize(uCameraPos - vWorldPos);

            // Hemisphere ambient for rich shadow fill (no muddy black shadows)
            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);

            // Sun diffuse + subtle wrap lighting
            float diff = max(dot(n, l), 0.0);
            float wrap = max((dot(n, l) + 0.3) / 1.3, 0.0);
            vec3 diffuse = uLightColor * mix(diff, wrap, 0.28);

            // Specular highlight
            vec3 h = normalize(l + v);
            float spec = pow(max(dot(n, h), 0.0001), 28.0) * 0.22;

            // Dynamic point light (campfire / engine fire / emergency strobe)
            vec3 toPoint = uPointLightPos - vWorldPos;
            float dist = length(toPoint);
            vec3 pLight = vec3(0.0);
            if (uPointLightIntensity > 0.001) {
                float atten = uPointLightIntensity / (1.0 + 0.045 * dist + 0.018 * dist * dist);
                float pDiff = max(dot(n, normalize(toPoint)), 0.0) * 0.85 + 0.15;
                pLight = uPointLightColor * pDiff * atten;
            }

            vec3 baseColor = vColor * uTint.rgb;
            vec3 lit = baseColor * (ambient + diffuse + pLight) + uLightColor * spec + uEmissive;

            // Exponential atmospheric fog
            float camDist = length(vWorldPos - uCameraPos);
            float fogFactor = clamp(1.0 - exp(-uFogDensity * camDist * uFogDensity * camDist), 0.0, 1.0);
            vec3 finalColor = mix(lit, uFogColor, fogFactor);

            gl_FragColor = vec4(finalColor, uAlpha * uTint.a);
        }
    """

    const val WATER_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        uniform float uTime;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        varying vec3 vWorldPos;
        varying vec3 vWaveNormal;
        varying float vWaveHeight;
        void main() {
            vec3 pos = aPosition;
            float w1 = sin(pos.x * 0.34 + uTime * 1.9) * 0.09;
            float w2 = cos(pos.z * 0.41 + uTime * 1.45) * 0.07;
            float w3 = sin((pos.x * 0.55 - pos.z * 0.45) + uTime * 2.5) * 0.04;
            pos.y += w1 + w2 + w3;

            float dx = cos(pos.x * 0.34 + uTime * 1.9) * 0.09 * 0.34
                     + cos((pos.x * 0.55 - pos.z * 0.45) + uTime * 2.5) * 0.04 * 0.55;
            float dz = -sin(pos.z * 0.41 + uTime * 1.45) * 0.07 * 0.41
                     - cos((pos.x * 0.55 - pos.z * 0.45) + uTime * 2.5) * 0.04 * 0.45;
            vWaveNormal = normalize(vec3(-dx, 1.0, -dz));
            vWaveHeight = w1 + w2 + w3;

            vec4 worldPos = uModelMatrix * vec4(pos, 1.0);
            vWorldPos = worldPos.xyz;
            gl_Position = uMVPMatrix * vec4(pos, 1.0);
        }
    """

    const val WATER_FRAGMENT_SHADER = """
        precision mediump float;
        varying vec3 vWorldPos;
        varying vec3 vWaveNormal;
        varying float vWaveHeight;

        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCameraPos;
        uniform float uDayFactor;

        void main() {
            vec3 n = normalize(vWaveNormal);
            vec3 l = normalize(uLightDir);
            vec3 v = normalize(uCameraPos - vWorldPos);

            float radial = length(vWorldPos.xz);
            float shallowMix = clamp(1.0 - (radial - 16.0) / 34.0, 0.0, 1.0);
            vec3 shallowDay = vec3(0.08, 0.72, 0.74);
            vec3 deepDay = vec3(0.03, 0.28, 0.50);
            vec3 waterColor = mix(deepDay, shallowDay, shallowMix) * mix(0.28, 1.0, uDayFactor);

            // Fresnel reflection
            float fresnel = pow(clamp(1.0 - max(dot(n, v), 0.0), 0.0001, 1.0), 3.0);
            vec3 skyRefl = mix(vec3(0.08, 0.14, 0.24), vec3(0.55, 0.82, 0.96), uDayFactor);
            waterColor = mix(waterColor, skyRefl, fresnel * 0.45);

            // Crisp wave crest foam glints
            float crest = smoothstep(0.11, 0.19, vWaveHeight);
            waterColor = mix(waterColor, vec3(0.92, 0.97, 1.0) * mix(0.4, 1.0, uDayFactor), crest * 0.42);

            // Sun specular shimmer
            vec3 h = normalize(l + v);
            float spec = pow(max(dot(n, h), 0.0001), 96.0) * 1.1;
            waterColor += uLightColor * spec;

            // Fog into horizon
            float camDist = length(vWorldPos - uCameraPos);
            float fogFactor = clamp(1.0 - exp(-uFogDensity * camDist * uFogDensity * camDist), 0.0, 1.0);
            vec3 finalColor = mix(waterColor, uFogColor, fogFactor);

            float alpha = mix(0.90, 0.62, shallowMix);
            gl_FragColor = vec4(finalColor, alpha);
        }
    """

    fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link failed: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e(TAG, "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}
