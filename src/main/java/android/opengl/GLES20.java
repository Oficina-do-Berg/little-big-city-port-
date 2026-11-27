package android.opengl;

import lbc.pc.RenderViewport;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryUtil;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class GLES20 {
    // HD Upscale modes controlled live from StartupScreen / PC Settings / F4 hotkey:
    // 2 = HD Remaster (xBR 2x2 diagonal/curve reconstruction + screen-space AA + premultiplied alpha) [DEFAULT]
    // 1 = HD Crisp (1-screen-pixel bandlimited AA + premultiplied alpha)
    // 0 = Original 2012 (exact stock mobile filtering)
    public static final int HD_SHADER_ORIGINAL = 0;
    public static final int HD_SHADER_CRISP_AA = 1;
    public static final int HD_SHADER_REMASTER_XBR = 2;

    private static volatile int hdShaderMode = HD_SHADER_REMASTER_XBR;

    private static final ByteBuffer[] pinnedVertexAttribs = new ByteBuffer[32];
    private static ByteBuffer scratchUploadBuffer = BufferUtils.createByteBuffer(4 * 1024 * 1024);
    private static ByteBuffer scratchIndexBuffer = BufferUtils.createByteBuffer(256 * 1024);

    // State tracking for non-invasive HD shader upscaling
    private static int activeTexUnit = GL13.GL_TEXTURE0;
    private static int boundTexUnit0 = 0;
    private static int boundTexCurrentUnit = 0;
    private static int currentProgram = 0;

    private static final class TexMeta {
        int width;
        int height;
        int origMinFilter = GL11.GL_NEAREST;
        int origMagFilter = GL11.GL_NEAREST;
        int appliedFilter = -1;
        boolean is2DSprite = false;
    }

    private static final class ProgramMeta {
        int locTexSize = -1;
        int locHdMode = -1;
        float lastW = -1f;
        float lastH = -1f;
        int lastMode = -99;
    }

    private static final Map<Integer, TexMeta> texMetaMap = new HashMap<>(512);
    private static final Map<Integer, ProgramMeta> programMetaMap = new HashMap<>(16);
    private static final Map<Integer, String> originalShaderSource = new HashMap<>(32);

    private GLES20() {
    }

    public static void setHdShaderMode(int mode) {
        hdShaderMode = Math.max(HD_SHADER_ORIGINAL, Math.min(HD_SHADER_REMASTER_XBR, mode));
    }

    public static int getHdShaderMode() {
        return hdShaderMode;
    }

    private static ByteBuffer ensureScratch(ByteBuffer current, int bytes, boolean isIndex) {
        if (current.capacity() < bytes) {
            int newCap = Math.max(bytes, current.capacity() * 2);
            current = BufferUtils.createByteBuffer(newCap);
            if (isIndex) {
                scratchIndexBuffer = current;
            } else {
                scratchUploadBuffer = current;
            }
        }
        current.clear();
        return current;
    }

    private static ByteBuffer toDirectByteBuffer(Buffer buf, ByteBuffer reusable, boolean isIndex) {
        if (buf == null) {
            return null;
        }
        if (buf instanceof ByteBuffer bb) {
            if (bb.isDirect()) {
                return bb.slice().order(ByteOrder.nativeOrder());
            }
            int rem = bb.remaining();
            ByteBuffer out = reusable != null ? ensureScratch(reusable, rem, isIndex) : BufferUtils.createByteBuffer(rem);
            int pos = bb.position();
            if (bb.hasArray()) {
                out.put(bb.array(), bb.arrayOffset() + pos, rem);
            } else {
                ByteBuffer dup = bb.duplicate();
                out.put(dup);
            }
            out.flip();
            return out;
        }
        if (buf instanceof ShortBuffer sb) {
            int remBytes = sb.remaining() * 2;
            ByteBuffer out = reusable != null ? ensureScratch(reusable, remBytes, isIndex) : BufferUtils.createByteBuffer(remBytes);
            ShortBuffer dst = out.asShortBuffer();
            dst.put(sb.duplicate());
            out.limit(remBytes);
            return out;
        }
        if (buf instanceof IntBuffer ib) {
            int remBytes = ib.remaining() * 4;
            ByteBuffer out = reusable != null ? ensureScratch(reusable, remBytes, isIndex) : BufferUtils.createByteBuffer(remBytes);
            IntBuffer dst = out.asIntBuffer();
            dst.put(ib.duplicate());
            out.limit(remBytes);
            return out;
        }
        if (buf instanceof FloatBuffer fb) {
            int remBytes = fb.remaining() * 4;
            ByteBuffer out = reusable != null ? ensureScratch(reusable, remBytes, isIndex) : BufferUtils.createByteBuffer(remBytes);
            FloatBuffer dst = out.asFloatBuffer();
            dst.put(fb.duplicate());
            out.limit(remBytes);
            return out;
        }
        throw new IllegalArgumentException("Unsupported buffer type: " + buf.getClass());
    }

    public static void glActiveTexture(int texture) {
        activeTexUnit = texture;
        GL13.glActiveTexture(texture);
    }

    public static void glAttachShader(int program, int shader) {
        GL20.glAttachShader(program, shader);
    }

    public static void glBindBuffer(int target, int buffer) {
        GL15.glBindBuffer(target, buffer);
    }

    public static void glBindTexture(int target, int texture) {
        if (target == GL11.GL_TEXTURE_2D) {
            boundTexCurrentUnit = texture;
            if (activeTexUnit == GL13.GL_TEXTURE0) {
                boundTexUnit0 = texture;
            }
        }
        GL11.glBindTexture(target, texture);
    }

    public static void glBlendFunc(int sfactor, int dfactor) {
        GL11.glBlendFunc(sfactor, dfactor);
    }

    public static void glClearColor(float red, float green, float blue, float alpha) {
        GL11.glClearColor(red, green, blue, alpha);
    }

    public static void glCompileShader(int shader) {
        GL20.glCompileShader(shader);
        int status = GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS);
        if (status == GL11.GL_FALSE) {
            System.err.println("[GLES20] HD Shader compile fallback:\n" + GL20.glGetShaderInfoLog(shader));
            String fallback = originalShaderSource.get(shader);
            if (fallback != null) {
                GL20.glShaderSource(shader, fallback);
                GL20.glCompileShader(shader);
            }
        }
    }

    public static int glCreateProgram() {
        return GL20.glCreateProgram();
    }

    public static int glCreateShader(int type) {
        return GL20.glCreateShader(type);
    }

    public static void glDeleteBuffers(int n, int[] buffers, int offset) {
        for (int i = 0; i < n; i++) {
            GL15.glDeleteBuffers(buffers[offset + i]);
        }
    }

    public static void glDeleteTextures(int n, int[] textures, int offset) {
        for (int i = 0; i < n; i++) {
            int texId = textures[offset + i];
            texMetaMap.remove(texId);
            if (boundTexUnit0 == texId) boundTexUnit0 = 0;
            if (boundTexCurrentUnit == texId) boundTexCurrentUnit = 0;
            GL11.glDeleteTextures(texId);
        }
    }

    public static void glDisableVertexAttribArray(int index) {
        GL20.glDisableVertexAttribArray(index);
    }

    public static void glDrawElements(int mode, int count, int type, int offset) {
        syncHdShaderUniforms();
        GL11.glDrawElements(mode, count, type, (long) offset);
    }

    public static void glDrawElements(int mode, int count, int type, Buffer indices) {
        syncHdShaderUniforms();
        ByteBuffer directIndices = toDirectByteBuffer(indices, scratchIndexBuffer, true);
        if (directIndices != null) {
            GL11.nglDrawElements(mode, count, type, MemoryUtil.memAddress(directIndices));
        }
    }

    public static void glEnable(int cap) {
        GL11.glEnable(cap);
    }

    public static void glEnableVertexAttribArray(int index) {
        GL20.glEnableVertexAttribArray(index);
    }

    public static void glGenTextures(int n, int[] textures, int offset) {
        for (int i = 0; i < n; i++) {
            textures[offset + i] = GL11.glGenTextures();
        }
    }

    public static int glGetAttribLocation(int program, String name) {
        return GL20.glGetAttribLocation(program, name);
    }

    public static int glGetError() {
        return GL11.glGetError();
    }

    public static String glGetString(int name) {
        String s = GL11.glGetString(name);
        return s != null ? s : "";
    }

    public static int glGetUniformLocation(int program, String name) {
        return GL20.glGetUniformLocation(program, name);
    }

    public static void glLinkProgram(int program) {
        GL20.glLinkProgram(program);
        int status = GL20.glGetProgrami(program, GL20.GL_LINK_STATUS);
        if (status == GL11.GL_FALSE) {
            System.err.println("[GLES20] Program link error:\n" + GL20.glGetProgramInfoLog(program));
            return;
        }
        int locSize = GL20.glGetUniformLocation(program, "u_texSize");
        int locMode = GL20.glGetUniformLocation(program, "u_hdMode");
        if (locSize >= 0 || locMode >= 0) {
            ProgramMeta pm = new ProgramMeta();
            pm.locTexSize = locSize;
            pm.locHdMode = locMode;
            programMetaMap.put(program, pm);
        }
    }

    public static void glScissor(int x, int y, int width, int height) {
        GL11.glScissor(
                x + RenderViewport.getViewX(),
                y + RenderViewport.getViewY(),
                Math.max(0, width),
                Math.max(0, height)
        );
    }

    public static void glShaderSource(int shader, String string) {
        if (string == null) {
            GL20.glShaderSource(shader, "");
            return;
        }
        String base = string;
        if (!base.contains("#version")) {
            base = base.replaceAll("precision\\s+(lowp|mediump|highp)\\s+(float|int)\\s*;", "");
            base = "#version 120\n#define lowp\n#define mediump\n#define highp\n" + base;
        }
        originalShaderSource.put(shader, base);

        String upgraded = injectHdSpriteUpscalerIfApplicable(string, base);
        GL20.glShaderSource(shader, upgraded);
    }

    /**
     * Upgrades GLLib's fragment shaders (both RGBA and 256-color Paletted LUT sprites) with:
     * - Mode 0: Bit-for-bit Original 2012 sampling
     * - Mode 1: HD Crisp (1-screen-pixel bandlimited AA + premultiplied alpha anti-bleed)
     * - Mode 2: HD Remaster (2x2 continuous xBR diagonal/curve vector reconstruction + screen-space AA)
     */
    private static String injectHdSpriteUpscalerIfApplicable(String rawSource, String fallbackVersioned) {
        if (!rawSource.contains("gl_FragColor") || !rawSource.contains("textureSampler")) {
            return fallbackVersioned;
        }
        boolean isPaletted = rawSource.contains("paletteSampler");
        boolean isGrayscale = rawSource.contains("float lum = dot(");
        boolean isTinted = !isGrayscale && rawSource.contains("vec4(fxColor.rgb,");
        boolean hasIndexShiftMacro = rawSource.contains("#define INDEX_SHIFT");

        StringBuilder sb = new StringBuilder(2800);
        sb.append("#version 120\n");
        if (hasIndexShiftMacro) {
            sb.append("#define INDEX_SHIFT\n");
        }
        sb.append("varying vec2 uv;\n");
        sb.append("uniform vec4 fxColor;\n");
        sb.append("uniform sampler2D textureSampler;\n");
        if (isPaletted) {
            sb.append("uniform sampler2D paletteSampler;\n");
        }
        sb.append("uniform vec2 u_texSize;\n");
        sb.append("uniform int u_hdMode;\n");
        sb.append("const vec3 coef = vec3(0.2125, 0.7154, 0.0721);\n\n");

        sb.append("vec4 fetchRawTexel(vec2 tc) {\n");
        if (isPaletted) {
            sb.append("    float r = texture2D(textureSampler, tc).r;\n");
            sb.append("    vec2 idx = vec2((floor(r * 255.0 + 0.5) + 0.5) / 256.0, 0.0);\n");
            sb.append("    return texture2D(paletteSampler, idx);\n");
        } else {
            sb.append("    return texture2D(textureSampler, tc);\n");
        }
        sb.append("}\n\n");

        sb.append("""
                float hdColorDist(vec4 a, vec4 b) {
                    vec3 d = a.rgb - b.rgb;
                    float luma = abs(dot(d, vec3(0.299, 0.587, 0.114)));
                    return dot(d * d, vec3(0.30, 0.59, 0.11)) + luma * 0.35 + abs(a.a - b.a) * 1.35;
                }

                vec4 sampleHdSprite(vec2 uvCoord) {
                    if (u_hdMode <= 0 || u_texSize.x <= 1.5 || u_texSize.y <= 1.5) {
                        return fetchRawTexel(uvCoord);
                    }
                    vec2 texPx = uvCoord * u_texSize;
                    vec2 fw = clamp(fwidth(texPx), vec2(0.05), vec2(2.5));

                    vec2 p = texPx - 0.5;
                    vec2 i0 = floor(p);
                    vec2 f = p - i0;

                    vec2 invSize = 1.0 / u_texSize;
                    vec2 minTc = invSize * 0.5;
                    vec2 maxTc = vec2(1.0) - minTc;

                    vec4 c00 = fetchRawTexel(clamp((i0 + vec2(0.5, 0.5)) * invSize, minTc, maxTc));
                    vec4 c10 = fetchRawTexel(clamp((i0 + vec2(1.5, 0.5)) * invSize, minTc, maxTc));
                    vec4 c01 = fetchRawTexel(clamp((i0 + vec2(0.5, 1.5)) * invSize, minTc, maxTc));
                    vec4 c11 = fetchRawTexel(clamp((i0 + vec2(1.5, 1.5)) * invSize, minTc, maxTc));

                    // Premultiplied alpha eliminates dark/gray color bleeding around transparent edges
                    vec4 pm00 = vec4(c00.rgb * c00.a, c00.a);
                    vec4 pm10 = vec4(c10.rgb * c10.a, c10.a);
                    vec4 pm01 = vec4(c01.rgb * c01.a, c01.a);
                    vec4 pm11 = vec4(c11.rgb * c11.a, c11.a);

                    // 1-physical-screen-pixel bandlimited AA (and smooth supersampling when zoomed out)
                    vec2 halfW = clamp(fw * 0.56, vec2(0.06), vec2(0.50));
                    vec2 sf = smoothstep(vec2(0.5) - halfW, vec2(0.5) + halfW, f);
                    vec4 pmOut = mix(mix(pm00, pm10, sf.x), mix(pm01, pm11, sf.x), sf.y);

                    if (u_hdMode >= 2) {
                        float maxFw = max(fw.x, fw.y);
                        float magFade = 1.0 - smoothstep(0.68, 1.05, maxFw);
                        if (magFade > 0.01) {
                            float dSlash = hdColorDist(c10, c01);
                            float dBack  = hdColorDist(c00, c11);
                            float diagW  = clamp(maxFw * 0.68, 0.08, 0.45);

                            // Tie-break thin 1px outlines crossing background (opaque / dark outline wins)
                            if (dSlash < 0.025 && dBack < 0.025 && hdColorDist(c00, c10) > 0.07) {
                                float pSlash = (c10.a + c01.a) - 0.35 * dot(c10.rgb + c01.rgb, vec3(0.299, 0.587, 0.114));
                                float pBack  = (c00.a + c11.a) - 0.35 * dot(c00.rgb + c11.rgb, vec3(0.299, 0.587, 0.114));
                                if (pSlash >= pBack) dBack += 0.25;
                                else dSlash += 0.25;
                            }

                            if (dSlash + 0.004 < dBack) {
                                float strength = clamp((dBack - dSlash) / max(dBack + dSlash, 0.01) - 0.12, 0.0, 1.0);
                                strength *= (1.0 - smoothstep(0.035, 0.11, dSlash)) * magFade;
                                if (strength > 0.01) {
                                    float s = f.x + f.y;
                                    vec4 pmSlash = 0.5 * (pm10 + pm01);
                                    float t0 = 1.0 - smoothstep(0.5 - diagW, 0.5 + diagW, s);
                                    float t1 = smoothstep(1.5 - diagW, 1.5 + diagW, s);
                                    vec4 pmDiag = mix(pmSlash, pm00, t0);
                                    pmDiag = mix(pmDiag, pm11, t1);
                                    pmOut = mix(pmOut, pmDiag, strength);
                                }
                            } else if (dBack + 0.004 < dSlash) {
                                float strength = clamp((dSlash - dBack) / max(dSlash + dBack, 0.01) - 0.12, 0.0, 1.0);
                                strength *= (1.0 - smoothstep(0.035, 0.11, dBack)) * magFade;
                                if (strength > 0.01) {
                                    float b = f.x - f.y + 1.0;
                                    vec4 pmBack = 0.5 * (pm00 + pm11);
                                    float t0 = 1.0 - smoothstep(0.5 - diagW, 0.5 + diagW, b);
                                    float t1 = smoothstep(1.5 - diagW, 1.5 + diagW, b);
                                    vec4 pmDiag = mix(pmBack, pm01, t0);
                                    pmDiag = mix(pmDiag, pm10, t1);
                                    pmOut = mix(pmOut, pmDiag, strength);
                                }
                            }
                        }
                    }

                    if (pmOut.a <= 0.0005) {
                        return vec4(0.0);
                    }
                    return vec4(clamp(pmOut.rgb / pmOut.a, 0.0, 1.0), pmOut.a);
                }

                void main() {
                    vec4 color = sampleHdSprite(uv);
                """);

        if (isGrayscale) {
            sb.append("    float lum = dot(color.rgb, coef);\n");
            sb.append("    gl_FragColor = vec4(vec3(lum), color.a * fxColor.a);\n");
        } else if (isTinted) {
            sb.append("    gl_FragColor = vec4(fxColor.rgb, color.a * fxColor.a);\n");
        } else {
            sb.append("    gl_FragColor = vec4(color.rgb, color.a * fxColor.a);\n");
        }
        sb.append("}\n");
        return sb.toString();
    }

    private static void syncHdShaderUniforms() {
        if (currentProgram <= 0 || boundTexUnit0 <= 0) {
            return;
        }
        ProgramMeta pm = programMetaMap.get(currentProgram);
        if (pm == null || pm.locHdMode < 0) {
            return;
        }
        TexMeta tm = texMetaMap.get(boundTexUnit0);
        int effectiveMode = (tm != null && tm.is2DSprite) ? hdShaderMode : HD_SHADER_ORIGINAL;

        if (tm != null && tm.is2DSprite) {
            int desiredFilter = (effectiveMode > 0) ? GL11.GL_NEAREST : tm.origMagFilter;
            if (tm.appliedFilter != desiredFilter) {
                tm.appliedFilter = desiredFilter;
                int restoreUnit = activeTexUnit;
                if (restoreUnit != GL13.GL_TEXTURE0) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0);
                }
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, boundTexUnit0);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER,
                        (effectiveMode > 0) ? GL11.GL_NEAREST : tm.origMinFilter);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, desiredFilter);
                if (restoreUnit != GL13.GL_TEXTURE0) {
                    GL13.glActiveTexture(restoreUnit);
                }
            }
        }

        if (pm.lastMode != effectiveMode) {
            pm.lastMode = effectiveMode;
            GL20.glUniform1i(pm.locHdMode, effectiveMode);
        }
        if (tm != null && pm.locTexSize >= 0 && (pm.lastW != tm.width || pm.lastH != tm.height)) {
            pm.lastW = tm.width;
            pm.lastH = tm.height;
            GL20.glUniform2f(pm.locTexSize, (float) tm.width, (float) tm.height);
        }
    }

    public static void glTexImage2D(
            int target, int level, int internalformat,
            int width, int height, int border,
            int format, int type, Buffer pixels
    ) {
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        ByteBuffer directPixels = toDirectByteBuffer(pixels, scratchUploadBuffer, false);

        if (target == GL11.GL_TEXTURE_2D && level == 0 && boundTexCurrentUnit > 0) {
            TexMeta tm = texMetaMap.computeIfAbsent(boundTexCurrentUnit, k -> new TexMeta());
            tm.width = width;
            tm.height = height;
            tm.is2DSprite = (width > 1 && height > 1);
            tm.appliedFilter = -1;

            // Lossless Alpha-Edge RGB Dilation on 2D RGBA sprites: eliminates dark fringes around UI & icons!
            if (format == GL11.GL_RGBA && type == GL11.GL_UNSIGNED_BYTE && width > 1 && height > 1 && directPixels != null) {
                dilateTransparentEdgesRgba(directPixels, width, height);
            }
        }

        GL11.glTexImage2D(target, level, internalformat, width, height, border, format, type, directPixels);
    }

    /**
     * Copies neighboring opaque RGB colors into fully-transparent (alpha == 0) border texels
     * without changing alpha == 0. Completely eliminates dark bilinear fringes around UI text/icons.
     */
    private static void dilateTransparentEdgesRgba(ByteBuffer rgba, int w, int h) {
        int totalBytes = w * h * 4;
        if (rgba.remaining() < totalBytes || w * h > 4096 * 4096) {
            return;
        }
        int basePos = rgba.position();
        final int[] dx = {-1, 1, 0, 0, -1, 1, -1, 1};
        final int[] dy = {0, 0, -1, 1, -1, -1, 1, 1};

        // Two fast passes propagate clean edge RGB 2 pixels into transparent padding
        for (int pass = 0; pass < 2; pass++) {
            for (int y = 0; y < h; y++) {
                int rowOff = basePos + y * w * 4;
                for (int x = 0; x < w; x++) {
                    int idx = rowOff + (x << 2);
                    int a = rgba.get(idx + 3) & 0xFF;
                    if (a != 0) continue;

                    int sumR = 0, sumG = 0, sumB = 0, count = 0;
                    for (int k = 0; k < 8; k++) {
                        int nx = x + dx[k];
                        int ny = y + dy[k];
                        if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue;
                        int nIdx = basePos + (ny * w + nx) * 4;
                        int na = rgba.get(nIdx + 3) & 0xFF;
                        if (na > 12) {
                            sumR += (rgba.get(nIdx) & 0xFF);
                            sumG += (rgba.get(nIdx + 1) & 0xFF);
                            sumB += (rgba.get(nIdx + 2) & 0xFF);
                            count++;
                        }
                    }
                    if (count > 0) {
                        rgba.put(idx, (byte) (sumR / count));
                        rgba.put(idx + 1, (byte) (sumG / count));
                        rgba.put(idx + 2, (byte) (sumB / count));
                        // Keep alpha == 0 untouched!
                    }
                }
            }
        }
    }

    public static void glTexParameterf(int target, int pname, float param) {
        recordTexFilterParam(target, pname, Math.round(param));
        GL11.glTexParameterf(target, pname, param);
    }

    public static void glTexParameteri(int target, int pname, int param) {
        recordTexFilterParam(target, pname, param);
        GL11.glTexParameteri(target, pname, param);
    }

    private static void recordTexFilterParam(int target, int pname, int param) {
        if (target == GL11.GL_TEXTURE_2D && boundTexCurrentUnit > 0) {
            TexMeta tm = texMetaMap.computeIfAbsent(boundTexCurrentUnit, k -> new TexMeta());
            if (pname == GL11.GL_TEXTURE_MIN_FILTER) {
                tm.origMinFilter = param;
                tm.appliedFilter = param;
            } else if (pname == GL11.GL_TEXTURE_MAG_FILTER) {
                tm.origMagFilter = param;
                tm.appliedFilter = param;
            }
        }
    }

    public static void glUniform1i(int location, int x) {
        GL20.glUniform1i(location, x);
    }

    public static void glUniform4f(int location, float x, float y, float z, float w) {
        GL20.glUniform4f(location, x, y, z, w);
    }

    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        float[] slice = (offset == 0 && value.length == count * 16)
                ? value
                : Arrays.copyOfRange(value, offset, offset + count * 16);
        GL20.glUniformMatrix4fv(location, transpose, slice);
    }

    public static void glUseProgram(int program) {
        currentProgram = program;
        GL20.glUseProgram(program);
    }

    public static void glVertexAttribPointer(int indx, int size, int type, boolean normalized, int stride, int offset) {
        if (indx >= 0 && indx < pinnedVertexAttribs.length) {
            pinnedVertexAttribs[indx] = null;
        }
        GL20.glVertexAttribPointer(indx, size, type, normalized, stride, (long) offset);
    }

    public static void glVertexAttribPointer(int indx, int size, int type, boolean normalized, int stride, Buffer ptr) {
        if (ptr == null) {
            GL20.glVertexAttribPointer(indx, size, type, normalized, stride, 0L);
            return;
        }
        ByteBuffer direct;
        if (ptr instanceof ByteBuffer bb && bb.isDirect()) {
            direct = bb.slice().order(ByteOrder.nativeOrder());
        } else {
            ByteBuffer prev = (indx >= 0 && indx < pinnedVertexAttribs.length) ? pinnedVertexAttribs[indx] : null;
            int remBytes = ptr.remaining() * switch (ptr) {
                case ShortBuffer ignored -> 2;
                case IntBuffer ignored -> 4;
                case FloatBuffer ignored -> 4;
                default -> 1;
            };
            if (prev == null || prev.capacity() < remBytes) {
                prev = BufferUtils.createByteBuffer(Math.max(remBytes, 65536));
            }
            prev.clear();
            direct = toDirectByteBuffer(ptr, prev, false);
        }
        if (indx >= 0 && indx < pinnedVertexAttribs.length) {
            pinnedVertexAttribs[indx] = direct;
        }
        GL20.glVertexAttribPointer(indx, size, type, normalized, stride, direct);
    }

    public static void glViewport(int x, int y, int width, int height) {
        GL11.glViewport(
                x + RenderViewport.getViewX(),
                y + RenderViewport.getViewY(),
                Math.max(1, width),
                Math.max(1, height)
        );
    }
}
