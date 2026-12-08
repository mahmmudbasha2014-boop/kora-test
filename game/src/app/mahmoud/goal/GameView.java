package app.mahmoud.goal;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Draws the pitch, the 22 players and the ball, and steps the match each frame. */
final class GameView extends GLSurfaceView {

    private final Match match;

    GameView(Context c, Match m) {
        super(c);
        match = m;
        setEGLContextClientVersion(2);
        setPreserveEGLContextOnPause(true);
        setRenderer(new R(m));
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    static final class R implements GLSurfaceView.Renderer {

        private final Match m;
        private final float[] proj = new float[16];
        private final float[] view = new float[16];
        private final float[] vp = new float[16];
        private final float[] model = new float[16];
        private final float[] mvp = new float[16];

        private Gl.Mesh box, cyl, ball, quad;

        private long lastNs;

        private static final float[] GREEN = {0.10f, 0.42f, 0.18f};
        private static final float[] GREEN2 = {0.07f, 0.32f, 0.14f};
        private static final float[] WHITE = {0.92f, 0.94f, 0.95f};
        private static final float[] HOME = {0.55f, 0.36f, 0.96f};
        private static final float[] AWAY = {0.93f, 0.24f, 0.33f};
        private static final float[] KEEPER = {0.96f, 0.78f, 0.29f};
        private static final float[] SKIN = {0.86f, 0.66f, 0.50f};
        private static final float[] DARK = {0.05f, 0.03f, 0.09f};
        private static final float[] GOLD = {0.96f, 0.78f, 0.29f};

        R(Match m) {
            this.m = m;
        }

        public void onSurfaceCreated(GL10 unused, EGLConfig config) {
            Gl.init();
            box = Gl.box(1f, 1f, 1f);
            cyl = Gl.cylinder(1f, 1f, 14);
            ball = Gl.sphere(1f, 14, 10);
            quad = Gl.quadXZ(1f, 1f);
            lastNs = System.nanoTime();
        }

        public void onSurfaceChanged(GL10 unused, int w, int h) {
            GLES20.glViewport(0, 0, w, h);
            float aspect = h == 0 ? 1f : (float) w / (float) h;
            Matrix.perspectiveM(proj, 0, 52f, aspect, 0.6f, 220f);
        }

        public void onDrawFrame(GL10 unused) {
            long now = System.nanoTime();
            float dt = (now - lastNs) / 1e9f;
            lastNs = now;
            if (dt > 0.1f) dt = 0.1f;
            m.step(dt);

            float camX = clamp(m.bx * 0.42f, -16f, 16f);
            float camZ = clamp(m.bz - 23f, -78f, 40f);
            float lookZ = clamp(m.bz + 9f, -60f, 60f);
            Matrix.setLookAtM(view, 0, camX, 15.5f, camZ, camX, 0f, lookZ, 0f, 1f, 0f);
            Matrix.multiplyMM(vp, 0, proj, 0, view, 0);

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

            // ground and surround
            draw(quad, Match.HALF_W * 2f + 16f, 1f, Match.HALF_L * 2f + 16f, 0f, -0.02f, 0f, GREEN2, 1f);
            draw(quad, Match.HALF_W * 2f, 1f, Match.HALF_L * 2f, 0f, 0f, 0f, GREEN, 1f);
            // stripes for depth
            for (int i = 0; i < 10; i += 2) {
                float z = -Match.HALF_L + (Match.HALF_L * 2f / 10f) * i;
                draw(quad, Match.HALF_W * 2f, 1f, Match.HALF_L * 2f / 10f, 0f, 0.005f, z + Match.HALF_L / 10f, GREEN2, 1f);
            }

            // markings
            float lw = 0.14f;
            draw(box, Match.HALF_W * 2f, 0.02f, lw, 0f, 0.01f, -Match.HALF_L, WHITE, 1f);
            draw(box, Match.HALF_W * 2f, 0.02f, lw, 0f, 0.01f, Match.HALF_L, WHITE, 1f);
            draw(box, lw, 0.02f, Match.HALF_L * 2f, -Match.HALF_W, 0.01f, 0f, WHITE, 1f);
            draw(box, lw, 0.02f, Match.HALF_L * 2f, Match.HALF_W, 0.01f, 0f, WHITE, 1f);
            draw(box, Match.HALF_W * 2f, 0.02f, lw, 0f, 0.01f, 0f, WHITE, 1f);
            draw(box, 0.5f, 0.02f, 0.5f, 0f, 0.01f, 0f, WHITE, 1f);
            // penalty areas
            for (int s = -1; s <= 1; s += 2) {
                float zEdge = s * Match.HALF_L;
                float zBox = s * (Match.HALF_L - 16.5f);
                draw(box, 40.3f, 0.02f, lw, 0f, 0.01f, zBox, WHITE, 1f);
                draw(box, lw, 0.02f, 16.5f, -20.15f, 0.01f, zBox + s * 8.25f, WHITE, 1f);
                draw(box, lw, 0.02f, 16.5f, 20.15f, 0.01f, zBox + s * 8.25f, WHITE, 1f);
                // goal frame
                draw(box, 0.14f, Match.GOAL_H, 0.14f, -Match.GOAL_HALF, Match.GOAL_H / 2f, zEdge, WHITE, 1f);
                draw(box, 0.14f, Match.GOAL_H, 0.14f, Match.GOAL_HALF, Match.GOAL_H / 2f, zEdge, WHITE, 1f);
                draw(box, Match.GOAL_HALF * 2f, 0.14f, 0.14f, 0f, Match.GOAL_H, zEdge, WHITE, 1f);
            }

            // shadows and players
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
            for (Match.P p : m.ps) {
                draw(quad, 1.5f, 1f, 1.5f, p.x, 0.02f, p.z, DARK, 0.30f);
            }
            draw(quad, 0.6f, 1f, 0.6f, m.bx, 0.02f, m.bz, DARK, 0.35f);
            if (m.ctrl >= 0) {
                Match.P c = m.ps[m.ctrl];
                draw(quad, 1.9f, 1f, 1.9f, c.x, 0.03f, c.z, GOLD, 0.55f);
            }
            GLES20.glDisable(GLES20.GL_BLEND);

            for (Match.P p : m.ps) {
                float[] col = p.role == 0 ? KEEPER : (p.team == Match.A ? HOME : AWAY);
                draw(cyl, 0.42f, 1.15f, 0.42f, p.x, 0f, p.z, col, 1f);
                draw(ball, 0.26f, 0.26f, 0.26f, p.x, 1.34f, p.z, SKIN, 1f);
            }
            draw(ball, Match.BALL_R, Match.BALL_R, Match.BALL_R, m.bx, m.by, m.bz, WHITE, 1f);
        }

        private void draw(Gl.Mesh mesh, float sx, float sy, float sz, float px, float py, float pz,
                          float[] color, float alpha) {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, px, py, pz);
            Matrix.scaleM(model, 0, sx, sy, sz);
            Matrix.multiplyMM(mvp, 0, vp, 0, model, 0);
            Gl.draw(mesh, mvp, model, color[0], color[1], color[2], alpha);
        }

        private static float clamp(float v, float lo, float hi) {
            return v < lo ? lo : (v > hi ? hi : v);
        }
    }
}
