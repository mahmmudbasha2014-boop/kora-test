package app.mahmoud.goal;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Tiny GLES2 helper: one program, a few meshes, a draw call. */
final class Gl {

    private static final String VS =
            "uniform mat4 uMVP;\n" +
            "uniform mat4 uModel;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "varying vec3 vN;\n" +
            "void main(){ vN = (uModel * vec4(aNormal, 0.0)).xyz; gl_Position = uMVP * vec4(aPos, 1.0); }\n";

    private static final String FS =
            "precision mediump float;\n" +
            "uniform vec3 uColor;\n" +
            "uniform float uAlpha;\n" +
            "varying vec3 vN;\n" +
            "void main(){\n" +
            "  vec3 L = normalize(vec3(0.35, 0.9, 0.25));\n" +
            "  float d = max(dot(normalize(vN), L), 0.0);\n" +
            "  gl_FragColor = vec4(uColor * (0.55 + 0.5 * d), uAlpha);\n" +
            "}\n";

    private static int prog;
    private static int uMVP, uModel, uColor, uAlpha, aPos, aNormal;

    static void init() {
        int vs = compile(GLES20.GL_VERTEX_SHADER, VS);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, FS);
        prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, vs);
        GLES20.glAttachShader(prog, fs);
        GLES20.glLinkProgram(prog);
        uMVP = GLES20.glGetUniformLocation(prog, "uMVP");
        uModel = GLES20.glGetUniformLocation(prog, "uModel");
        uColor = GLES20.glGetUniformLocation(prog, "uColor");
        uAlpha = GLES20.glGetUniformLocation(prog, "uAlpha");
        aPos = GLES20.glGetAttribLocation(prog, "aPos");
        aNormal = GLES20.glGetAttribLocation(prog, "aNormal");
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glClearColor(0.07f, 0.04f, 0.12f, 1f);
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("shader: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }

    /** Interleaved position(3) + normal(3) triangle list. */
    static final class Mesh {
        final FloatBuffer buf;
        final int count;

        Mesh(float[] data) {
            count = data.length / 6;
            buf = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            buf.put(data);
            buf.position(0);
        }
    }

    static void draw(Mesh m, float[] mvp, float[] model, float r, float g, float b, float alpha) {
        GLES20.glUseProgram(prog);
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniform3f(uColor, r, g, b);
        GLES20.glUniform1f(uAlpha, alpha);
        m.buf.position(0);
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, m.buf);
        GLES20.glEnableVertexAttribArray(aPos);
        m.buf.position(3);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, m.buf);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.count);
    }

    // ---------- mesh builders ----------

    static Mesh box(float w, float h, float d) {
        float x = w / 2f, y = h / 2f, z = d / 2f;
        float[] v = new float[36 * 6];
        int i = 0;
        // +X
        i = face(v, i, x, -y, z, x, -y, -z, x, y, -z, x, y, z, 1, 0, 0);
        // -X
        i = face(v, i, -x, -y, -z, -x, -y, z, -x, y, z, -x, y, -z, -1, 0, 0);
        // +Y
        i = face(v, i, -x, y, z, x, y, z, x, y, -z, -x, y, -z, 0, 1, 0);
        // -Y
        i = face(v, i, -x, -y, -z, x, -y, -z, x, -y, z, -x, -y, z, 0, -1, 0);
        // +Z
        i = face(v, i, -x, -y, z, x, -y, z, x, y, z, -x, y, z, 0, 0, 1);
        // -Z
        i = face(v, i, x, -y, -z, -x, -y, -z, -x, y, -z, x, y, -z, 0, 0, -1);
        return new Mesh(v);
    }

    private static int face(float[] v, int i, float ax, float ay, float az, float bx, float by, float bz,
                            float cx, float cy, float cz, float dx, float dy, float dz,
                            float nx, float ny, float nz) {
        float[] pts = {ax, ay, az, bx, by, bz, cx, cy, cz, ax, ay, az, cx, cy, cz, dx, dy, dz};
        for (int k = 0; k < 6; k++) {
            v[i++] = pts[k * 3];
            v[i++] = pts[k * 3 + 1];
            v[i++] = pts[k * 3 + 2];
            v[i++] = nx;
            v[i++] = ny;
            v[i++] = nz;
        }
        return i;
    }

    /** Cylinder standing on y=0, radius r, height h. */
    static Mesh cylinder(float r, float h, int seg) {
        float[] v = new float[seg * 6 * 6 + seg * 6 * 3];
        int i = 0;
        for (int s = 0; s < seg; s++) {
            double a0 = Math.PI * 2 * s / seg, a1 = Math.PI * 2 * (s + 1) / seg;
            float x0 = (float) Math.cos(a0) * r, z0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
            float nx0 = (float) Math.cos(a0), nz0 = (float) Math.sin(a0);
            float nx1 = (float) Math.cos(a1), nz1 = (float) Math.sin(a1);
            // side quad (two triangles)
            v[i++] = x0; v[i++] = 0; v[i++] = z0; v[i++] = nx0; v[i++] = 0; v[i++] = nz0;
            v[i++] = x1; v[i++] = 0; v[i++] = z1; v[i++] = nx1; v[i++] = 0; v[i++] = nz1;
            v[i++] = x1; v[i++] = h; v[i++] = z1; v[i++] = nx1; v[i++] = 0; v[i++] = nz1;

            v[i++] = x0; v[i++] = 0; v[i++] = z0; v[i++] = nx0; v[i++] = 0; v[i++] = nz0;
            v[i++] = x1; v[i++] = h; v[i++] = z1; v[i++] = nx1; v[i++] = 0; v[i++] = nz1;
            v[i++] = x0; v[i++] = h; v[i++] = z0; v[i++] = nx0; v[i++] = 0; v[i++] = nz0;
            // cap
            v[i++] = 0; v[i++] = h; v[i++] = 0; v[i++] = 0; v[i++] = 1; v[i++] = 0;
            v[i++] = x0; v[i++] = h; v[i++] = z0; v[i++] = 0; v[i++] = 1; v[i++] = 0;
            v[i++] = x1; v[i++] = h; v[i++] = z1; v[i++] = 0; v[i++] = 1; v[i++] = 0;
        }
        return new Mesh(v);
    }

    /** Sphere at the origin. */
    static Mesh sphere(float r, int seg, int rings) {
        float[] v = new float[seg * rings * 6 * 6];
        int i = 0;
        for (int y = 0; y < rings; y++) {
            double t0 = Math.PI * y / rings, t1 = Math.PI * (y + 1) / rings;
            for (int s = 0; s < seg; s++) {
                double p0 = Math.PI * 2 * s / seg, p1 = Math.PI * 2 * (s + 1) / seg;
                float[] a = sph(t0, p0, r), b = sph(t0, p1, r), c = sph(t1, p1, r), d = sph(t1, p0, r);
                i = tri(v, i, a, b, c);
                i = tri(v, i, a, c, d);
            }
        }
        return new Mesh(v);
    }

    private static float[] sph(double t, double p, float r) {
        return new float[]{(float) (Math.sin(t) * Math.cos(p) * r), (float) (Math.cos(t) * r),
                (float) (Math.sin(t) * Math.sin(p) * r)};
    }

    private static int tri(float[] v, int i, float[] a, float[] b, float[] c) {
        float[] n = norm(a, b, c);
        float[] pts = {a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2]};
        for (int k = 0; k < 3; k++) {
            v[i++] = pts[k * 3];
            v[i++] = pts[k * 3 + 1];
            v[i++] = pts[k * 3 + 2];
            v[i++] = n[0];
            v[i++] = n[1];
            v[i++] = n[2];
        }
        return i;
    }

    private static float[] norm(float[] a, float[] b, float[] c) {
        float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
        float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-5f) return new float[]{0, 1, 0};
        return new float[]{nx / l, ny / l, nz / l};
    }

    /** Flat quad in the XZ plane, normal +Y. */
    static Mesh quadXZ(float w, float d) {
        float x = w / 2f, z = d / 2f;
        float[] v = new float[6 * 6];
        int i = face(v, 0, -x, 0, z, x, 0, z, x, 0, -z, -x, 0, -z, 0, 1, 0);
        if (i != v.length) throw new IllegalStateException("quad");
        return new Mesh(v);
    }
}
