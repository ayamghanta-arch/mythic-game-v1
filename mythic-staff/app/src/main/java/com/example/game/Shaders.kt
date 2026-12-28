package com.example.game

import android.opengl.GLES20
import android.util.Log

object Shaders {

    private const val PBR_VERTEX = """
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;

        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform float uUvScale;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;

        void main() {
            vec4 worldPos = uModel * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            // Approximate normal transform (works smoothly for uniform & mild non-uniform scaling)
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aTexCoord * uUvScale;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    private const val PBR_FRAGMENT = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;

        uniform sampler2D uTexture;
        uniform vec3 uColorTint;
        uniform float uAlpha;
        uniform float uAlphaCutoff;
        uniform float uRoughness;
        uniform float uMetalness;
        uniform vec3 uEmissive;
        uniform float uRimStrength;
        uniform vec3 uRimColor;

        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;

        uniform vec3 uPointPos0;
        uniform vec3 uPointCol0;
        uniform vec3 uPointPos1;
        uniform vec3 uPointCol1;
        uniform vec3 uPointPos2;
        uniform vec3 uPointCol2;
        uniform vec3 uPointPos3;
        uniform vec3 uPointCol3;

        // ACES Filmic Tone Mapping approximation (Stephen Hill / Narkowicz)
        vec3 acesFilm(vec3 x) {
            const float a = 2.51;
            const float b = 0.03;
            const float c = 2.43;
            const float d = 0.59;
            const float e = 0.14;
            return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
        }

        vec3 calcPointLight(vec3 pPos, vec3 pCol, vec3 N, vec3 V, vec3 albedo, float rough, float metal) {
            vec3 L = pPos - vWorldPos;
            float d = length(L);
            L /= max(d, 0.001);
            float atten = 1.0 / (1.0 + 0.09 * d + 0.045 * d * d);
            float ndl = max(dot(N, L), 0.0);
            vec3 H = normalize(L + V);
            float specPow = mix(96.0, 8.0, rough * rough);
            float spec = pow(max(dot(N, H), 0.0), specPow) * mix(0.25, 1.1, metal);
            vec3 diff = albedo * (1.0 - metal * 0.72);
            return (diff + vec3(spec)) * pCol * ndl * atten;
        }

        void main() {
            vec4 tex = texture2D(uTexture, vUv);
            if (uAlphaCutoff > 0.0 && tex.a < uAlphaCutoff) {
                discard;
            }
            vec3 albedo = tex.rgb * uColorTint;
            // Convert sRGB-ish albedo to linear space
            albedo = pow(albedo, vec3(2.2));

            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);

            // Hemisphere sky/ground bounce
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi) * albedo * (1.0 - uMetalness * 0.45);

            // Directional Sun PBR (GGX-inspired Blinn highlight + Fresnel)
            float ndl = max(dot(N, L), 0.0);
            float rough = clamp(uRoughness, 0.08, 1.0);
            float specPow = mix(128.0, 10.0, rough * rough);
            float ndh = max(dot(N, H), 0.0);
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 4.0);
            vec3 F0 = mix(vec3(0.04), albedo, uMetalness);
            vec3 F = F0 + (1.0 - F0) * fresnel;
            float specNorm = (specPow + 8.0) * 0.125;
            vec3 spec = F * pow(ndh, specPow) * specNorm * 0.22 * ndl * uSunColor;
            vec3 diff = albedo * (1.0 - uMetalness * 0.78) * ndl * uSunColor;

            // Dynamic brazier / combat / spell point lights
            vec3 pts = vec3(0.0);
            pts += calcPointLight(uPointPos0, uPointCol0, N, V, albedo, rough, uMetalness);
            pts += calcPointLight(uPointPos1, uPointCol1, N, V, albedo, rough, uMetalness);
            pts += calcPointLight(uPointPos2, uPointCol2, N, V, albedo, rough, uMetalness);
            pts += calcPointLight(uPointPos3, uPointCol3, N, V, albedo, rough, uMetalness);

            // Cinematic silhouette rim light
            vec3 rim = uRimColor * fresnel * uRimStrength;

            vec3 color = ambient + diff + spec + pts + rim + uEmissive;

            // Height-weighted mountain mist fog
            float dist = length(uCameraPos - vWorldPos);
            float heightFactor = clamp(1.0 - vWorldPos.y * 0.04, 0.35, 1.15);
            float fogAmt = 1.0 - exp(-pow(dist * uFogDensity * heightFactor, 1.75));
            color = mix(color, uFogColor, clamp(fogAmt, 0.0, 0.92));

            // Subtle distance vignette softening
            color = acesFilm(color * 1.18);
            // Gamma correct back to sRGB
            color = pow(color, vec3(1.0 / 2.2));

            gl_FragColor = vec4(color, tex.a * uAlpha);
        }
    """

    private const val UNLIT_VERTEX = """
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;

        uniform mat4 uMVP;
        varying vec2 vUv;

        void main() {
            vUv = aTexCoord;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    private const val UNLIT_FRAGMENT = """
        precision mediump float;
        varying vec2 vUv;
        uniform sampler2D uTexture;
        uniform vec4 uColor;
        uniform float uFogMix;
        uniform vec3 uFogColor;

        void main() {
            vec4 tex = texture2D(uTexture, vUv);
            vec3 col = mix(tex.rgb * uColor.rgb, uFogColor, uFogMix);
            float alpha = tex.a * uColor.a;
            if (alpha < 0.01) discard;
            gl_FragColor = vec4(col, alpha);
        }
    """

    fun compileProgram(vertSrc: String, fragSrc: String, tag: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc, "$tag-VS")
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc, "$tag-FS")
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("MythicShaders", "Link failed for $tag: ${GLES20.glGetProgramInfoLog(prog)}")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String, tag: String): Int {
        val sh = GLES20.glCreateShader(type)
        GLES20.glShaderSource(sh, src)
        GLES20.glCompileShader(sh)
        val status = IntArray(1)
        GLES20.glGetShaderiv(sh, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("MythicShaders", "Compile failed for $tag: ${GLES20.glGetShaderInfoLog(sh)}")
        }
        return sh
    }

    class PbrProgram {
        val id = compileProgram(PBR_VERTEX, PBR_FRAGMENT, "PBR")
        val aPosition = GLES20.glGetAttribLocation(id, "aPosition")
        val aNormal = GLES20.glGetAttribLocation(id, "aNormal")
        val aTexCoord = GLES20.glGetAttribLocation(id, "aTexCoord")

        val uMVP = GLES20.glGetUniformLocation(id, "uMVP")
        val uModel = GLES20.glGetUniformLocation(id, "uModel")
        val uUvScale = GLES20.glGetUniformLocation(id, "uUvScale")
        val uTexture = GLES20.glGetUniformLocation(id, "uTexture")
        val uColorTint = GLES20.glGetUniformLocation(id, "uColorTint")
        val uAlpha = GLES20.glGetUniformLocation(id, "uAlpha")
        val uAlphaCutoff = GLES20.glGetUniformLocation(id, "uAlphaCutoff")
        val uRoughness = GLES20.glGetUniformLocation(id, "uRoughness")
        val uMetalness = GLES20.glGetUniformLocation(id, "uMetalness")
        val uEmissive = GLES20.glGetUniformLocation(id, "uEmissive")
        val uRimStrength = GLES20.glGetUniformLocation(id, "uRimStrength")
        val uRimColor = GLES20.glGetUniformLocation(id, "uRimColor")

        val uCameraPos = GLES20.glGetUniformLocation(id, "uCameraPos")
        val uSunDir = GLES20.glGetUniformLocation(id, "uSunDir")
        val uSunColor = GLES20.glGetUniformLocation(id, "uSunColor")
        val uFogColor = GLES20.glGetUniformLocation(id, "uFogColor")
        val uFogDensity = GLES20.glGetUniformLocation(id, "uFogDensity")
        val uAmbientSky = GLES20.glGetUniformLocation(id, "uAmbientSky")
        val uAmbientGround = GLES20.glGetUniformLocation(id, "uAmbientGround")

        val uPointPos0 = GLES20.glGetUniformLocation(id, "uPointPos0")
        val uPointCol0 = GLES20.glGetUniformLocation(id, "uPointCol0")
        val uPointPos1 = GLES20.glGetUniformLocation(id, "uPointPos1")
        val uPointCol1 = GLES20.glGetUniformLocation(id, "uPointCol1")
        val uPointPos2 = GLES20.glGetUniformLocation(id, "uPointPos2")
        val uPointCol2 = GLES20.glGetUniformLocation(id, "uPointCol2")
        val uPointPos3 = GLES20.glGetUniformLocation(id, "uPointPos3")
        val uPointCol3 = GLES20.glGetUniformLocation(id, "uPointCol3")
    }

    class UnlitProgram {
        val id = compileProgram(UNLIT_VERTEX, UNLIT_FRAGMENT, "UNLIT")
        val aPosition = GLES20.glGetAttribLocation(id, "aPosition")
        val aTexCoord = GLES20.glGetAttribLocation(id, "aTexCoord")
        val uMVP = GLES20.glGetUniformLocation(id, "uMVP")
        val uTexture = GLES20.glGetUniformLocation(id, "uTexture")
        val uColor = GLES20.glGetUniformLocation(id, "uColor")
        val uFogMix = GLES20.glGetUniformLocation(id, "uFogMix")
        val uFogColor = GLES20.glGetUniformLocation(id, "uFogColor")
    }
}
