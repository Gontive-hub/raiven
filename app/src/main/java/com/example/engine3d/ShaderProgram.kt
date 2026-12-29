package com.example.engine3d

import android.opengl.GLES20

class ShaderProgram(vertexSource: String, fragmentSource: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val id = GLES20.glCreateProgram()
        GLES20.glAttachShader(id, vs)
        GLES20.glAttachShader(id, fs)
        GLES20.glLinkProgram(id)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(id)
            GLES20.glDeleteProgram(id)
            throw RuntimeException("Shader link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        programId = id
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun attrib(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    fun delete() {
        GLES20.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }

    companion object {
        // High-clarity anime cel-shaded MMORPG shader inspired by Arafesta / Fiesta Online:
        // crisp stepped light bands, procedural surface grain/detail, Fresnel rim glow, specular shine & distance haze.
        const val WORLD_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec4 aColor;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec4 vColor;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        const val WORLD_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform vec4 uTint;
            uniform float uEmissive;
            uniform float uAlpha;
            uniform float uDetailMode;
            uniform float uTime;
            uniform vec3 uCutawayFocus;
            uniform float uCutawayRadius;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec4 vColor;

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            void main() {
                if (uCutawayRadius > 0.0) {
                    vec3 ray = uCutawayFocus - uCameraPos;
                    float rayLen = length(ray);
                    if (rayLen > 0.5) {
                        vec3 rayDir = ray / rayLen;
                        vec3 toFrag = vWorldPos - uCameraPos;
                        float proj = dot(toFrag, rayDir);
                        if (proj > 0.25 && proj < rayLen - 0.55 && vWorldPos.y > uCutawayFocus.y - 1.05) {
                            float perpDist = length(vWorldPos - (uCameraPos + rayDir * proj));
                            if (perpDist < uCutawayRadius) {
                                float fade = clamp(perpDist / uCutawayRadius, 0.0, 1.0);
                                float bx = mod(floor(gl_FragCoord.x), 2.0);
                                float by = mod(floor(gl_FragCoord.y), 2.0);
                                float bx2 = mod(floor(gl_FragCoord.x * 0.5), 2.0);
                                float by2 = mod(floor(gl_FragCoord.y * 0.5), 2.0);
                                float thresh = abs(bx - by) * 0.5 + by * 0.25 + abs(bx2 - by2) * 0.125 + by2 * 0.0625;
                                float density = mix(0.18, 1.0, fade * fade);
                                if (thresh > density) discard;
                            }
                        }
                    }
                }
                vec3 n = normalize(vWorldNormal);
                vec3 lDir = normalize(uSunDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 baseColor = vColor.rgb * uTint.rgb;

                // Subtle procedural surface micro-detail (grass blade texture / stone grain / armor sheen)
                if (uDetailMode > 0.5 && uDetailMode < 1.5) {
                    // Terrain grass/stone high-freq micro-variation + subtle sun dappled canopy shadows
                    float n1 = sin(vWorldPos.x * 2.1 + sin(vWorldPos.z * 1.4)) * cos(vWorldPos.z * 2.1);
                    float n2 = hash21(floor(vWorldPos.xz * 4.5));
                    float dapple = sin(vWorldPos.x * 0.28 + uTime * 0.15) * cos(vWorldPos.z * 0.31 - uTime * 0.12);
                    baseColor *= (0.94 + n1 * 0.045 + n2 * 0.055 + dapple * 0.04);
                } else if (uDetailMode > 1.5 && uDetailMode < 2.5) {
                    // Polished metallic/crystal shimmer on weapons and heroes
                    float band = sin(vWorldPos.y * 8.0 - uTime * 2.8) * 0.5 + 0.5;
                    baseColor += uSunColor * pow(band, 6.0) * 0.10 * max(uEmissive, 0.25);
                }

                // Hemisphere sky/ground bounce ambient
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);

                // Stylized anime cel-shading bands (soft anti-aliased transitions like Arafesta)
                float ndl = max(dot(n, lDir), 0.0);
                float celBand1 = smoothstep(0.14, 0.24, ndl) * 0.55;
                float celBand2 = smoothstep(0.58, 0.70, ndl) * 0.45;
                float celDiff = 0.18 + celBand1 + celBand2;

                // Cool shadow tint & warm sunlight highlight
                vec3 shadowTint = mix(vec3(0.76, 0.80, 0.96), vec3(1.0), smoothstep(0.12, 0.35, ndl));
                vec3 halfVec = normalize(lDir + viewDir);
                float specPower = uDetailMode > 1.5 ? 36.0 : 20.0;
                float specAmt = uDetailMode > 1.5 ? 0.58 : (uDetailMode > 0.5 ? 0.08 : 0.26);
                float spec = smoothstep(0.35, 0.65, pow(max(dot(n, halfVec), 0.0), specPower)) * specAmt;

                // Crisp anime Fresnel rim light around characters & monsters
                float rim = pow(1.0 - max(dot(n, viewDir), 0.0), 2.8);
                float rimAmt = uDetailMode > 1.5 ? 0.42 : 0.22;
                vec3 rimLight = uSunColor * smoothstep(0.35, 0.75, rim) * rimAmt * (0.45 + 0.55 * hemi);

                vec3 lit = baseColor * shadowTint * (ambient + uSunColor * celDiff * 0.82) + uSunColor * spec + rimLight;
                vec3 finalRgb = mix(lit, baseColor * 1.24, clamp(uEmissive, 0.0, 1.0));

                // Subtle saturation lift for vibrant sunny anime fantasy palette
                float luma = dot(finalRgb, vec3(0.299, 0.587, 0.114));
                finalRgb = mix(vec3(luma), finalRgb, 1.12);

                // Smooth exponential horizon haze
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.55)), 0.0, 1.0);
                finalRgb = mix(finalRgb, uFogColor, fogFactor * (1.0 - uEmissive * 0.68));
                gl_FragColor = vec4(finalRgb, vColor.a * uTint.a * uAlpha);
            }
        """

        // Inverted-hull anime ink outline shader (gives authentic Fiesta Online / Arafesta character crispness!)
        const val OUTLINE_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform float uOutlineThickness;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            void main() {
                vec3 extruded = aPosition + normalize(aNormal) * uOutlineThickness;
                gl_Position = uMvpMatrix * vec4(extruded, 1.0);
            }
        """

        const val OUTLINE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uOutlineColor;
            void main() {
                gl_FragColor = vec4(uOutlineColor, 1.0);
            }
        """

        // Gradient sky dome shader with atmospheric sun halo & subtle zenith richness
        const val SKY_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            varying vec3 vLocalDir;
            void main() {
                vLocalDir = normalize(aPosition);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uBottomColor;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uTime;
            varying vec3 vLocalDir;
            void main() {
                vec3 dir = normalize(vLocalDir);
                float h = dir.y;
                vec3 col = h >= 0.0
                    ? mix(uHorizonColor, uTopColor, pow(clamp(h, 0.0, 1.0), 0.50))
                    : mix(uHorizonColor, uBottomColor, clamp(-h * 2.5, 0.0, 1.0));
                // Soft wispy anime sky clouds
                if (h > 0.06) {
                    vec2 uv = dir.xz / (h + 0.16);
                    float c = sin(uv.x * 2.2 + uTime * 0.06) * cos(uv.y * 1.9 - uTime * 0.04);
                    float c2 = sin((uv.x + uv.y) * 3.8 + uTime * 0.09) * 0.5;
                    float cloudMask = smoothstep(0.32, 0.78, c + c2) * smoothstep(0.06, 0.25, h) * (1.0 - smoothstep(0.75, 0.98, h));
                    col = mix(col, mix(uHorizonColor, vec3(1.0, 0.99, 0.96), 0.8), cloudMask * 0.58);
                }
                float sunAmt = max(dot(dir, normalize(uSunDir)), 0.0);
                col += uSunColor * (pow(sunAmt, 16.0) * 0.36 + pow(sunAmt, 180.0) * 1.5);
                gl_FragColor = vec4(col, 1.0);
            }
        """

        // Alpha-cutout breeze-swaying shader for uploaded PNG textures (palm fronds, foliage, props)
        const val TEXTURED_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform float uTime;
            uniform float uWindStrength;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            void main() {
                float tipFactor = clamp(length(aPosition.xz) * 0.36 + max(aPosition.y, 0.0) * 0.28, 0.0, 1.0);
                vec3 pos = aPosition;
                pos.y += sin(uTime * 1.85 + aPosition.x * 1.2 + aPosition.z * 0.9) * uWindStrength * 0.55 * tipFactor;
                pos.x += cos(uTime * 1.35 + aPosition.z * 0.8 + aPosition.y * 0.5) * uWindStrength * tipFactor;
                pos.z += sin(uTime * 1.15 + aPosition.x * 0.9) * uWindStrength * 0.45 * tipFactor;
                vec4 worldPos = uModelMatrix * vec4(pos, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
                vUv = aUv;
                gl_Position = uMvpMatrix * vec4(pos, 1.0);
            }
        """

        const val TEXTURED_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform float uAlpha;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            void main() {
                vec4 tex = texture2D(uTexture, vUv);
                if (tex.a < 0.35) discard;
                vec3 n = normalize(vWorldNormal);
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
                float ndl = abs(dot(n, normalize(uSunDir)));
                float celDiff = 0.38 + smoothstep(0.18, 0.58, ndl) * 0.62;
                vec3 lit = tex.rgb * (ambient + uSunColor * celDiff * 0.82);
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uAlpha);
            }
        """

        // Anime cel-shaded shader for imported glTF 2.0 (.glb) 3D models
        // with full 13-bone GPU Linear Blend Skinning (hero uses 0..10; wolf uses all 13 incl. head, arms, forearms, legs & 2-segment tail).
        const val GLB_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat4 uBones[13];
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            // x=boneA, y=weightA, z=boneB, w=weightB (weightA + weightB = 1.0)
            attribute vec4 aSkinWeights;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;

            mat4 getBone(float idx) {
                if (idx < 0.5) return uBones[0];
                if (idx < 1.5) return uBones[1];
                if (idx < 2.5) return uBones[2];
                if (idx < 3.5) return uBones[3];
                if (idx < 4.5) return uBones[4];
                if (idx < 5.5) return uBones[5];
                if (idx < 6.5) return uBones[6];
                if (idx < 7.5) return uBones[7];
                if (idx < 8.5) return uBones[8];
                if (idx < 9.5) return uBones[9];
                if (idx < 10.5) return uBones[10];
                if (idx < 11.5) return uBones[11];
                return uBones[12];
            }

            void main() {
                mat4 bA = getBone(aSkinWeights.x);
                float wA = aSkinWeights.y;
                float wB = aSkinWeights.w;
                vec4 skinnedPos = (bA * vec4(aPosition, 1.0)) * wA;
                vec3 skinnedNrm = (mat3(bA) * aNormal) * wA;
                if (wB > 0.001) {
                    mat4 bB = getBone(aSkinWeights.z);
                    skinnedPos += (bB * vec4(aPosition, 1.0)) * wB;
                    skinnedNrm += (mat3(bB) * aNormal) * wB;
                }
                vec4 worldPos = uModelMatrix * skinnedPos;
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModelMatrix) * skinnedNrm);
                vUv = aUv;
                gl_Position = uMvpMatrix * skinnedPos;
            }
        """

        const val GLB_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform float uHasTexture;
            uniform vec3 uBaseColor;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform float uHitFlash;
            uniform vec3 uClassTint;
            uniform vec3 uCutawayFocus;
            uniform float uCutawayRadius;
            uniform float uAlpha;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            void main() {
                if (uCutawayRadius > 0.0) {
                    vec3 ray = uCutawayFocus - uCameraPos;
                    float rayLen = length(ray);
                    if (rayLen > 0.5) {
                        vec3 rayDir = ray / rayLen;
                        vec3 toFrag = vWorldPos - uCameraPos;
                        float proj = dot(toFrag, rayDir);
                        if (proj > 0.25 && proj < rayLen - 0.55 && vWorldPos.y > uCutawayFocus.y - 1.05) {
                            float perpDist = length(vWorldPos - (uCameraPos + rayDir * proj));
                            if (perpDist < uCutawayRadius) {
                                float fade = clamp(perpDist / uCutawayRadius, 0.0, 1.0);
                                float bx = mod(floor(gl_FragCoord.x), 2.0);
                                float by = mod(floor(gl_FragCoord.y), 2.0);
                                float bx2 = mod(floor(gl_FragCoord.x * 0.5), 2.0);
                                float by2 = mod(floor(gl_FragCoord.y * 0.5), 2.0);
                                float thresh = abs(bx - by) * 0.5 + by * 0.25 + abs(bx2 - by2) * 0.125 + by2 * 0.0625;
                                float density = mix(0.18, 1.0, fade * fade);
                                if (thresh > density) discard;
                            }
                        }
                    }
                }
                vec3 baseRgb = uBaseColor;
                if (uHasTexture > 0.5) {
                    vec4 texSample = texture2D(uTexture, vUv);
                    if (texSample.a < 0.35) discard;
                    baseRgb = texSample.rgb * uBaseColor;
                }
                // Gentle class harmony tint without washing out the character's original colors
                baseRgb = mix(baseRgb, baseRgb * uClassTint, 0.14);

                vec3 n = normalize(vWorldNormal);
                // Keep double-sided faces lit cleanly from whichever side faces the camera
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                if (dot(n, viewDir) < 0.0) n = -n;

                vec3 lDir = normalize(uSunDir);
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
                float ndl = max(dot(n, lDir), 0.0);
                float celBand = 0.28 + smoothstep(0.14, 0.28, ndl) * 0.42 + smoothstep(0.58, 0.72, ndl) * 0.30;

                float rim = pow(1.0 - max(dot(n, viewDir), 0.0), 2.6);
                vec3 rimLight = uSunColor * smoothstep(0.32, 0.75, rim) * 0.36;

                vec3 lit = baseRgb * (ambient + uSunColor * celBand * 0.85) + rimLight;
                // Bright crisp hit flash when taking damage
                lit = mix(lit, vec3(1.0, 0.48, 0.42), clamp(uHitFlash, 0.0, 0.85));

                float luma = dot(lit, vec3(0.299, 0.587, 0.114));
                lit = mix(vec3(luma), lit, 1.12);

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uAlpha);
            }
        """

        // Translucent glowing tinted vortex shader for the ornate teleportation portal arch
        const val PORTAL_SWIRL_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        const val PORTAL_SWIRL_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform vec3 uColor;
            uniform float uAlpha;
            uniform float uPulse;
            varying vec2 vUv;
            void main() {
                vec2 c = vUv - vec2(0.5);
                float r = length(c) * 2.0;
                if (r > 1.0) discard;
                vec4 tex = texture2D(uTexture, vUv);
                float core = pow(max(0.0, 1.0 - r), 1.8) * 0.62;
                float rim = smoothstep(0.58, 0.92, r) * (1.0 - smoothstep(0.92, 1.0, r)) * 0.72;
                float lum = dot(tex.rgb, vec3(0.333));
                float energy = clamp(lum * 1.15 + core + rim, 0.0, 1.45);
                vec3 rgb = mix(uColor * (0.85 + 0.35 * uPulse), vec3(1.0), clamp(core * 0.75 + lum * 0.35 - 0.15, 0.0, 0.85)) * energy;
                float alpha = clamp((tex.a * 0.92 + core * 0.55 + rim * 0.60) * uAlpha, 0.0, 0.96);
                gl_FragColor = vec4(rgb, alpha);
            }
        """
    }
}
