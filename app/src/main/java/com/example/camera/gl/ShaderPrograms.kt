package com.example.camera.gl

import android.opengl.GLES20
import com.example.camera.filters.RenderConfig

/**
 * Single high-performance GLSL ES 2.0 uber-shader supporting ALL 112+ real-time filters,
 * live GPU skin-smoothing beauty, portrait optical bokeh, auto-color correction,
 * HDR/Night tone recovery, chromatic aberration, bloom, grain, scanlines, mirror & letterbox.
 *
 * Switching filters costs zero shader recompilation — only uniform updates (<0.1ms).
 */
object ShaderPrograms {

    const val VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec2 aTexCoord;
        uniform mat4 uTexMatrix;
        varying vec2 vTexCoord;
        varying vec2 vScreenCoord;
        void main() {
            gl_Position = aPosition;
            vScreenCoord = aPosition.xy * 0.5 + 0.5;
            vec4 transformed = uTexMatrix * vec4(aTexCoord, 0.0, 1.0);
            vTexCoord = transformed.xy;
        }
    """

    private fun buildFragmentShader(isExternalOes: Boolean): String {
        val extension = if (isExternalOes) {
            "#extension GL_OES_EGL_image_external : require\n"
        } else {
            ""
        }
        val samplerType = if (isExternalOes) "samplerExternalOES" else "sampler2D"

        return """
            $extension
            precision mediump float;

            uniform $samplerType uTexture;
            varying vec2 vTexCoord;
            varying vec2 vScreenCoord;

            uniform vec2 uTexelSize;
            uniform float uTime;
            uniform float uIntensity;

            // Core color grading
            uniform float uExposure;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uVibrance;
            uniform float uTemperature;
            uniform float uTint;
            uniform float uShadows;
            uniform float uHighlights;
            uniform float uFade;
            uniform float uSepia;
            uniform float uInvert;

            // Grayscale mix (w < 0.5 means disabled)
            uniform float uUseGrayscale;
            uniform vec3 uGrayMix;

            // Split toning & 3x3 matrix
            uniform vec3 uSplitShadow;
            uniform vec3 uSplitHighlight;
            uniform mat3 uColorMatrix;

            // Optical effects
            uniform float uVignette;
            uniform float uGrain;
            uniform float uSharpen;
            uniform float uBloom;
            uniform float uChromatic;
            uniform float uScanlines;
            uniform float uLetterbox;
            uniform float uMirrorEffect;

            // Live beauty
            uniform float uBeautySmooth;
            uniform float uBeautyBrighten;
            uniform float uBeautyRosy;

            // Portrait depth-of-field bokeh
            uniform float uBokehStrength;
            uniform vec2 uFocusCenter;
            uniform float uFocusRadius;
            uniform float uRimLight;

            // Auto color balance
            uniform vec3 uAutoGain;
            uniform float uAutoExposure;

            float randHash(vec2 p) {
                return fract(sin(dot(p, vec2(12.9898, 78.233)) + uTime * 3.17) * 43758.5453);
            }

            float getLuma(vec3 c) {
                return dot(c, vec3(0.299, 0.587, 0.114));
            }

            vec3 sampleColor(vec2 uv) {
                return texture2D(uTexture, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
            }

            void main() {
                // Mirror kaleidoscope toggle for fun real-time video effect
                vec2 uv = vTexCoord;
                if (uMirrorEffect > 0.5) {
                    vec2 sc = vScreenCoord;
                    if (sc.x > 0.5) {
                        uv.x = 1.0 - uv.x;
                    }
                }

                // Anamorphic 2.39:1 letterbox cinema bars
                if (uLetterbox > 0.5) {
                    if (vScreenCoord.y < 0.11 || vScreenCoord.y > 0.89) {
                        gl_FragColor = vec4(0.0, 0.0, 0.0, 1.0);
                        return;
                    }
                }

                // Chromatic aberration edge dispersion
                vec3 orig;
                if (uChromatic > 0.0005) {
                    vec2 dir = (vScreenCoord - 0.5) * uChromatic;
                    float r = sampleColor(uv + dir).r;
                    float g = sampleColor(uv).g;
                    float b = sampleColor(uv - dir).b;
                    orig = vec3(r, g, b);
                } else {
                    orig = sampleColor(uv);
                }

                vec3 color = orig;

                // 1) Portrait Mode elliptical optical bokeh blur
                if (uBokehStrength > 0.02) {
                    vec2 delta = vScreenCoord - uFocusCenter;
                    delta.y *= 0.82; // Gentle vertical oval around head & shoulders
                    float dist = length(delta);
                    float blurMask = smoothstep(uFocusRadius * 0.72, uFocusRadius * 1.95, dist) * uBokehStrength;
                    if (blurMask > 0.02) {
                        vec2 step = uTexelSize * (3.5 + blurMask * 11.0);
                        vec3 blurAcc = color * 0.14;
                        blurAcc += sampleColor(uv + vec2(step.x, 0.0)) * 0.10;
                        blurAcc += sampleColor(uv - vec2(step.x, 0.0)) * 0.10;
                        blurAcc += sampleColor(uv + vec2(0.0, step.y)) * 0.10;
                        blurAcc += sampleColor(uv - vec2(0.0, step.y)) * 0.10;
                        blurAcc += sampleColor(uv + vec2(step.x * 0.72, step.y * 0.72)) * 0.09;
                        blurAcc += sampleColor(uv + vec2(-step.x * 0.72, step.y * 0.72)) * 0.09;
                        blurAcc += sampleColor(uv + vec2(step.x * 0.72, -step.y * 0.72)) * 0.09;
                        blurAcc += sampleColor(uv + vec2(-step.x * 0.72, -step.y * 0.72)) * 0.09;
                        blurAcc += sampleColor(uv + vec2(step.x * 1.45, step.y * 0.45)) * 0.05;
                        blurAcc += sampleColor(uv + vec2(-step.x * 1.45, -step.y * 0.45)) * 0.05;
                        // Subtle creamy highlight boost for bokeh balls
                        float bLuma = getLuma(blurAcc);
                        blurAcc += max(0.0, bLuma - 0.72) * 0.18;
                        color = mix(color, blurAcc, blurMask);
                    }
                    // Optional subtle studio rim lighting
                    if (uRimLight > 0.01) {
                        float rim = smoothstep(uFocusRadius * 1.4, uFocusRadius * 0.4, dist);
                        color *= mix(1.0 - uRimLight * 0.25, 1.0 + uRimLight * 0.10, rim);
                    }
                }

                // 2) Live GPU Beauty (edge-preserving bilateral approximation)
                if (uBeautySmooth > 0.01 || uBeautyBrighten > 0.01 || uBeautyRosy > 0.01) {
                    vec3 smoothed = color;
                    if (uBeautySmooth > 0.01) {
                        vec2 bs = uTexelSize * 3.2;
                        vec3 sum = color;
                        float wSum = 1.0;
                        float cLuma = getLuma(color);
                        vec2 offsets[8];
                        offsets[0] = vec2(bs.x, 0.0);
                        offsets[1] = vec2(-bs.x, 0.0);
                        offsets[2] = vec2(0.0, bs.y);
                        offsets[3] = vec2(0.0, -bs.y);
                        offsets[4] = vec2(bs.x * 0.7, bs.y * 0.7);
                        offsets[5] = vec2(-bs.x * 0.7, bs.y * 0.7);
                        offsets[6] = vec2(bs.x * 0.7, -bs.y * 0.7);
                        offsets[7] = vec2(-bs.x * 0.7, -bs.y * 0.7);
                        for (int i = 0; i < 8; i++) {
                            vec3 s = sampleColor(uv + offsets[i]);
                            float diff = abs(getLuma(s) - cLuma);
                            // Preserve sharp edges (eyes, hair, lips) while smoothing skin
                            float w = exp(-diff * 16.0);
                            sum += s * w;
                            wSum += w;
                        }
                        smoothed = sum / wSum;
                        // Gentle skin-tone weighting (warm R >= G >= B)
                        float skinMask = clamp((color.r - color.b) * 3.2, 0.25, 1.0);
                        color = mix(color, smoothed, uBeautySmooth * 0.85 * skinMask);
                    }
                    if (uBeautyBrighten > 0.01) {
                        float b = uBeautyBrighten * 0.22;
                        color = clamp(pow(max(color, vec3(0.0)), vec3(1.0 - b)) + vec3(b * 0.14), 0.0, 1.0);
                    }
                    if (uBeautyRosy > 0.01) {
                        color.r += uBeautyRosy * 0.065;
                        color.g -= uBeautyRosy * 0.010;
                        color.b += uBeautyRosy * 0.018;
                    }
                }

                // 3) Sharpen / clarity detail pass
                if (uSharpen > 0.02) {
                    vec2 ss = uTexelSize * 1.4;
                    vec3 blur = (
                        sampleColor(uv + vec2(ss.x, 0.0)) +
                        sampleColor(uv - vec2(ss.x, 0.0)) +
                        sampleColor(uv + vec2(0.0, ss.y)) +
                        sampleColor(uv - vec2(0.0, ss.y))
                    ) * 0.25;
                    color = clamp(color + (color - blur) * uSharpen * 1.35, 0.0, 1.0);
                }

                // 4) Auto color correction (white balance + exposure)
                color = clamp(color * uAutoGain, 0.0, 1.0);
                vec3 preGrade = color;

                // 5) Exposure & White Balance (Temp / Tint)
                float expTotal = uExposure + uAutoExposure;
                color *= exp2(expTotal * 1.15);
                color.r += uTemperature * 0.12 + uTint * 0.05;
                color.g -= uTint * 0.08;
                color.b -= uTemperature * 0.12 - uTint * 0.04;
                color = clamp(color, 0.0, 1.0);

                // 6) HDR Shadows & Highlights recovery
                float luma = getLuma(color);
                if (abs(uShadows) > 0.005) {
                    float sMask = pow(1.0 - clamp(luma, 0.0, 1.0), 2.1);
                    color += sMask * uShadows * 0.45;
                }
                if (abs(uHighlights) > 0.005) {
                    float hMask = pow(clamp(luma, 0.0, 1.0), 2.1);
                    color += hMask * uHighlights * 0.42;
                }
                color = clamp(color, 0.0, 1.0);

                // 7) Contrast S-curve
                color = clamp((color - 0.5) * uContrast + 0.5, 0.0, 1.0);

                // 8) 3x3 Color grading matrix
                color = clamp(uColorMatrix * color, 0.0, 1.0);

                // 9) Vibrance & Saturation
                luma = getLuma(color);
                float maxC = max(color.r, max(color.g, color.b));
                float minC = min(color.r, min(color.g, color.b));
                float satCur = maxC - minC;
                float vibFactor = 1.0 + uVibrance * (1.0 - satCur);
                color = mix(vec3(luma), color, uSaturation * vibFactor);
                color = clamp(color, 0.0, 1.0);

                // 10) Custom B&W channel mix
                if (uUseGrayscale > 0.5) {
                    float gVal = clamp(dot(color, uGrayMix), 0.0, 1.0);
                    color = vec3(gVal);
                }

                // 11) Sepia toning
                if (uSepia > 0.01) {
                    vec3 sep = vec3(
                        dot(color, vec3(0.393, 0.769, 0.189)),
                        dot(color, vec3(0.349, 0.686, 0.168)),
                        dot(color, vec3(0.272, 0.534, 0.131))
                    );
                    color = mix(color, clamp(sep, 0.0, 1.0), uSepia);
                }

                // 12) Split toning (cinema shadow / highlight tinting)
                luma = getLuma(color);
                float shadowW = pow(1.0 - luma, 1.8);
                float highW = pow(luma, 1.8);
                color = clamp(color + uSplitShadow * shadowW + uSplitHighlight * highW, 0.0, 1.0);

                // 13) Film matte fade (lifted blacks)
                if (uFade > 0.005) {
                    color = color * (1.0 - uFade * 0.45) + vec3(uFade * 0.28);
                }

                // 14) Invert (X-Ray / artistic negative)
                if (uInvert > 0.5) {
                    color = 1.0 - color;
                }

                // 15) Soft Bloom / Halation glow
                if (uBloom > 0.01) {
                    vec2 bStep = uTexelSize * 6.0;
                    vec3 glow = (
                        sampleColor(uv + vec2(bStep.x, bStep.y)) +
                        sampleColor(uv + vec2(-bStep.x, bStep.y)) +
                        sampleColor(uv + vec2(bStep.x, -bStep.y)) +
                        sampleColor(uv + vec2(-bStep.x, -bStep.y))
                    ) * 0.25;
                    float gMask = smoothstep(0.45, 0.95, getLuma(glow));
                    color = clamp(color + glow * gMask * uBloom * 0.65, 0.0, 1.0);
                }

                // 16) Filter intensity blend (allows smooth 0%..100% dial!)
                color = mix(preGrade, color, uIntensity);

                // 17) Animated film grain
                if (uGrain > 0.005) {
                    float noise = (randHash(vScreenCoord * vec2(640.0, 480.0)) - 0.5) * uGrain * 0.42;
                    color = clamp(color + vec3(noise), 0.0, 1.0);
                }

                // 18) VHS / Retro scanlines
                if (uScanlines > 0.01) {
                    float scan = sin(vScreenCoord.y * 520.0 + uTime * 8.0) * 0.5 + 0.5;
                    color *= 1.0 - (1.0 - scan) * uScanlines * 0.28;
                }

                // 19) Optical lens vignette
                if (uVignette > 0.01) {
                    float d = distance(vScreenCoord, vec2(0.5));
                    float vig = smoothstep(0.86, 0.26, d * (1.0 + uVignette * 0.35));
                    color *= mix(1.0, vig, uVignette * 0.85);
                }

                gl_FragColor = vec4(color, 1.0);
            }
        """.trimIndent()
    }

    val FRAGMENT_SHADER_OES: String = buildFragmentShader(isExternalOes = true)
    val FRAGMENT_SHADER_2D: String = buildFragmentShader(isExternalOes = false)
}

/**
 * Holds cached GLSL uniform locations for zero-allocation 60 FPS uniform updates.
 */
class UberShaderHandles(val program: Int) {
    val aPosition = GLES20.glGetAttribLocation(program, "aPosition")
    val aTexCoord = GLES20.glGetAttribLocation(program, "aTexCoord")
    val uTexMatrix = GLES20.glGetUniformLocation(program, "uTexMatrix")
    val uTexture = GLES20.glGetUniformLocation(program, "uTexture")
    val uTexelSize = GLES20.glGetUniformLocation(program, "uTexelSize")
    val uTime = GLES20.glGetUniformLocation(program, "uTime")
    val uIntensity = GLES20.glGetUniformLocation(program, "uIntensity")

    val uExposure = GLES20.glGetUniformLocation(program, "uExposure")
    val uContrast = GLES20.glGetUniformLocation(program, "uContrast")
    val uSaturation = GLES20.glGetUniformLocation(program, "uSaturation")
    val uVibrance = GLES20.glGetUniformLocation(program, "uVibrance")
    val uTemperature = GLES20.glGetUniformLocation(program, "uTemperature")
    val uTint = GLES20.glGetUniformLocation(program, "uTint")
    val uShadows = GLES20.glGetUniformLocation(program, "uShadows")
    val uHighlights = GLES20.glGetUniformLocation(program, "uHighlights")
    val uFade = GLES20.glGetUniformLocation(program, "uFade")
    val uSepia = GLES20.glGetUniformLocation(program, "uSepia")
    val uInvert = GLES20.glGetUniformLocation(program, "uInvert")

    val uUseGrayscale = GLES20.glGetUniformLocation(program, "uUseGrayscale")
    val uGrayMix = GLES20.glGetUniformLocation(program, "uGrayMix")
    val uSplitShadow = GLES20.glGetUniformLocation(program, "uSplitShadow")
    val uSplitHighlight = GLES20.glGetUniformLocation(program, "uSplitHighlight")
    val uColorMatrix = GLES20.glGetUniformLocation(program, "uColorMatrix")

    val uVignette = GLES20.glGetUniformLocation(program, "uVignette")
    val uGrain = GLES20.glGetUniformLocation(program, "uGrain")
    val uSharpen = GLES20.glGetUniformLocation(program, "uSharpen")
    val uBloom = GLES20.glGetUniformLocation(program, "uBloom")
    val uChromatic = GLES20.glGetUniformLocation(program, "uChromatic")
    val uScanlines = GLES20.glGetUniformLocation(program, "uScanlines")
    val uLetterbox = GLES20.glGetUniformLocation(program, "uLetterbox")
    val uMirrorEffect = GLES20.glGetUniformLocation(program, "uMirrorEffect")

    val uBeautySmooth = GLES20.glGetUniformLocation(program, "uBeautySmooth")
    val uBeautyBrighten = GLES20.glGetUniformLocation(program, "uBeautyBrighten")
    val uBeautyRosy = GLES20.glGetUniformLocation(program, "uBeautyRosy")

    val uBokehStrength = GLES20.glGetUniformLocation(program, "uBokehStrength")
    val uFocusCenter = GLES20.glGetUniformLocation(program, "uFocusCenter")
    val uFocusRadius = GLES20.glGetUniformLocation(program, "uFocusRadius")
    val uRimLight = GLES20.glGetUniformLocation(program, "uRimLight")

    val uAutoGain = GLES20.glGetUniformLocation(program, "uAutoGain")
    val uAutoExposure = GLES20.glGetUniformLocation(program, "uAutoExposure")

    fun applyConfig(config: RenderConfig, texWidth: Int, texHeight: Int) {
        val f = config.filter
        val adj = config.colorAdjust
        val b = config.beauty
        val p = config.portrait
        val fx = config.effects
        val auto = config.autoColor
        val hdr = config.hdrModeBoost
        val night = config.nightModeBoost

        GLES20.glUniform2f(
            uTexelSize,
            if (texWidth > 0) 1f / texWidth.toFloat() else 1f / 1080f,
            if (texHeight > 0) 1f / texHeight.toFloat() else 1f / 1920f
        )
        GLES20.glUniform1f(uTime, config.timeSec)
        GLES20.glUniform1f(uIntensity, config.filterIntensity.coerceIn(0f, 1f))

        // Combined grading uniforms (filter + manual color adjustments + HDR/Night boosts)
        GLES20.glUniform1f(uExposure, f.exposure + adj.exposure + night * 0.28f)
        GLES20.glUniform1f(
            uContrast,
            (f.contrast + adj.contrast + hdr * 0.14f + (if (auto.enabled) auto.contrastBoost else 0f))
                .coerceIn(0.4f, 2.0f)
        )
        GLES20.glUniform1f(
            uSaturation,
            (f.saturation + adj.saturation + hdr * 0.12f).coerceIn(0f, 2.4f)
        )
        GLES20.glUniform1f(uVibrance, f.vibrance + adj.vibrance + hdr * 0.18f)
        GLES20.glUniform1f(uTemperature, f.temperature + adj.temperature)
        GLES20.glUniform1f(uTint, f.tint + adj.tint)
        GLES20.glUniform1f(
            uShadows,
            f.shadows + adj.shadows + hdr * 0.34f + night * 0.38f + (if (auto.enabled) auto.shadowLift else 0f)
        )
        GLES20.glUniform1f(uHighlights, f.highlights + adj.highlights - hdr * 0.32f - night * 0.16f)
        GLES20.glUniform1f(uFade, (f.fade + adj.fade).coerceIn(0f, 0.6f))
        GLES20.glUniform1f(uSepia, f.sepia)
        GLES20.glUniform1f(uInvert, f.invert)

        if (f.grayscaleMix != null) {
            GLES20.glUniform1f(uUseGrayscale, 1f)
            GLES20.glUniform3fv(uGrayMix, 1, f.grayscaleMix, 0)
        } else {
            GLES20.glUniform1f(uUseGrayscale, 0f)
            GLES20.glUniform3f(uGrayMix, 0.299f, 0.587f, 0.114f)
        }

        GLES20.glUniform3fv(uSplitShadow, 1, f.splitShadow, 0)
        GLES20.glUniform3fv(uSplitHighlight, 1, f.splitHighlight, 0)
        GLES20.glUniformMatrix3fv(uColorMatrix, 1, false, f.rgbMatrix, 0)

        GLES20.glUniform1f(uVignette, (f.vignette + fx.vignette).coerceIn(0f, 1f))
        GLES20.glUniform1f(uGrain, (f.grain + fx.grain).coerceIn(0f, 0.5f))
        GLES20.glUniform1f(uSharpen, (f.sharpen + b.clarity * 0.5f + hdr * 0.22f).coerceIn(0f, 1f))
        GLES20.glUniform1f(uBloom, (f.bloom + fx.bloom).coerceIn(0f, 0.7f))
        GLES20.glUniform1f(uChromatic, (f.chromaticAberration + fx.chromaticAberration).coerceIn(0f, 0.02f))
        GLES20.glUniform1f(uScanlines, (f.scanlines + fx.scanlines).coerceIn(0f, 1f))
        GLES20.glUniform1f(uLetterbox, if (f.letterbox > 0.5f || fx.letterbox) 1f else 0f)
        GLES20.glUniform1f(uMirrorEffect, if (fx.mirrorEffect) 1f else 0f)

        val filterBeauty = f.beautyBoost * config.filterIntensity
        GLES20.glUniform1f(uBeautySmooth, (b.smoothness + filterBeauty * 0.55f).coerceIn(0f, 1f))
        GLES20.glUniform1f(uBeautyBrighten, (b.brighten + filterBeauty * 0.35f).coerceIn(0f, 1f))
        GLES20.glUniform1f(uBeautyRosy, (b.rosyWarmth + filterBeauty * 0.2f).coerceIn(0f, 1f))

        GLES20.glUniform1f(uBokehStrength, p.bokehStrength)
        GLES20.glUniform2f(uFocusCenter, p.focusX, p.focusY)
        GLES20.glUniform1f(uFocusRadius, p.focusRadius)
        GLES20.glUniform1f(uRimLight, if (p.enabled) p.rimLight else 0f)

        if (auto.enabled) {
            GLES20.glUniform3f(uAutoGain, auto.gainR, auto.gainG, auto.gainB)
            GLES20.glUniform1f(uAutoExposure, auto.exposureOffset)
        } else {
            GLES20.glUniform3f(uAutoGain, 1f, 1f, 1f)
            GLES20.glUniform1f(uAutoExposure, 0f)
        }
    }
}
