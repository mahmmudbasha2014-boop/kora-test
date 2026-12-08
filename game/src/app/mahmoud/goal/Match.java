package app.mahmoud.goal;

/** Match state and the whole simulation: 11 v 11, touch-controlled home side, simple AI. */
final class Match {

    static final float HALF_L = 52.5f;   // pitch half length (z)
    static final float HALF_W = 34f;     // pitch half width (x)
    static final float GOAL_HALF = 3.66f;
    static final float GOAL_H = 2.44f;
    static final float BALL_R = 0.12f;

    static final int A = 0, B = 1;       // A defends -z and attacks +z

    static final class P {
        float x, z, px, pz, hx, hz;
        int team, role;
        float speed;
        int num;
    }

    final P[] ps = new P[22];

    float bx, bz, by = BALL_R, bvx, bvz, bvy;
    volatile int scoreA, scoreB;
    float clock;              // seconds inside the current half
    int half = 1;
    boolean finished;
    float wait;               // pause before the next kickoff
    volatile String banner = "";
    float bannerT;
    float now;
    int lastTouchTeam = -1;
    float lastTouchTime = -100f;
    int ctrl = -1;            // controlled home player index
    int kickoffTeam = A;

    // HUD input
    volatile float inX, inZ;
    volatile boolean passPressed, shootPressed;

    private static final float[][] FORM = {
            {0.00f, 0.95f},
            {-0.72f, 0.66f}, {-0.26f, 0.70f}, {0.26f, 0.70f}, {0.72f, 0.66f},
            {-0.80f, 0.32f}, {-0.28f, 0.34f}, {0.28f, 0.34f}, {0.80f, 0.32f},
            {-0.28f, 0.12f}, {0.28f, 0.12f}
    };

    Match() {
        for (int t = 0; t < 2; t++) {
            for (int i = 0; i < 11; i++) {
                P p = new P();
                p.team = t;
                p.role = i == 0 ? 0 : (i <= 4 ? 1 : (i <= 8 ? 2 : 3));
                p.num = i + 1;
                p.speed = i == 0 ? 6.4f : (p.role == 3 ? 7.6f : 7.2f);
                p.hx = FORM[i][0] * HALF_W;
                p.hz = (t == A ? -1 : 1) * FORM[i][1] * HALF_L;
                ps[t * 11 + i] = p;
            }
        }
        resetPositions(A);
    }

    // ---------- setup ----------

    void resetPositions(int kickoff) {
        kickoffTeam = kickoff;
        for (P p : ps) {
            p.x = p.hx;
            p.z = p.hz;
            p.px = p.x;
            p.pz = p.z;
        }
        // kicking team's striker stands next to the ball
        P st = ps[kickoff * 11 + 9];
        st.x = -1.2f;
        st.z = kickoff == A ? -1.4f : 1.4f;
        bx = 0;
        bz = 0;
        by = BALL_R;
        bvx = bvz = bvy = 0;
        wait = 1.2f;
        lastTouchTeam = -1;
        lastTouchTime = -100f;
    }

    void newMatch() {
        scoreA = scoreB = 0;
        clock = 0;
        half = 1;
        finished = false;
        banner = "";
        bannerT = 0;
        resetPositions(A);
    }

    // ---------- helpers ----------

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float dist(float ax, float az, float bx2, float bz2) {
        float dx = ax - bx2, dz = az - bz2;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    private int nearestToBall(int team) {
        int best = -1;
        float bd = 1e9f;
        for (int i = 0; i < 11; i++) {
            P p = ps[team * 11 + i];
            float d = dist(p.x, p.z, bx, bz);
            if (d < bd) {
                bd = d;
                best = team * 11 + i;
            }
        }
        return best;
    }

    private int nearestOutfield(int team) {
        int best = -1;
        float bd = 1e9f;
        for (int i = 1; i < 11; i++) {
            P p = ps[team * 11 + i];
            float d = dist(p.x, p.z, bx, bz);
            if (d < bd) {
                bd = d;
                best = team * 11 + i;
            }
        }
        return best;
    }

    private float goalZ(int team) {
        return team == A ? HALF_L : -HALF_L;
    }

    private void setBanner(String s) {
        banner = s;
        bannerT = 2.4f;
    }

    // ---------- ball actions ----------

    private void shoot(int idx) {
        P p = ps[idx];
        float gz = goalZ(p.team);
        float aimX = clamp(bx * 0.2f + (float) (Math.random() - 0.5) * 4f, -GOAL_HALF + 0.5f, GOAL_HALF - 0.5f);
        float dx = aimX - bx, dz = gz - bz;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d < 0.5f) return;
        float sp = 24f;
        bvx = dx / d * sp;
        bvz = dz / d * sp;
        bvy = 2.6f;
        by = Math.max(by, 0.4f);
        lastTouchTeam = p.team;
        lastTouchTime = now + 0.35f;
    }

    private void pass(int idx) {
        P p = ps[idx];
        int best = -1;
        float bs = -1e9f;
        for (int i = 0; i < 11; i++) {
            int j = p.team * 11 + i;
            if (j == idx) continue;
            P q = ps[j];
            float d = dist(p.x, p.z, q.x, q.z);
            if (d < 4f || d > 42f) continue;
            float forward = (q.z - p.z) * (p.team == A ? 1 : -1);
            float open = 0f;
            for (int k = 1; k < 11; k++) {
                P o = ps[(1 - p.team) * 11 + k];
                open += dist(o.x, o.z, q.x, q.z);
            }
            float score = forward * 0.9f + open * 0.05f - Math.abs(d - 18f) * 0.25f;
            if (score > bs) {
                bs = score;
                best = j;
            }
        }
        if (best < 0) {
            shoot(idx);
            return;
        }
        P q = ps[best];
        float dx = q.x - bx, dz = q.z - bz;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        float sp = clamp(d * 1.15f, 11f, 21f);
        bvx = dx / d * sp;
        bvz = dz / d * sp;
        bvy = 1.2f;
        lastTouchTeam = p.team;
        lastTouchTime = now + 0.3f;
    }

    // ---------- simulation ----------

    void step(float dt) {
        if (finished) return;
        if (dt > 0.06f) dt = 0.06f;
        if (dt <= 0f) return;
        now += dt;
        if (bannerT > 0) {
            bannerT -= dt;
            if (bannerT <= 0) banner = "";
        }
        if (wait > 0) {
            wait -= dt;
            return;
        }

        int nearA = nearestToBall(A), nearB = nearestToBall(B);
        ctrl = nearestOutfield(A);
        int carrier = -1;
        {
            int n = nearestToBall(A);
            int m = nearestToBall(B);
            float dn = dist(ps[n].x, ps[n].z, bx, bz);
            float dm = dist(ps[m].x, ps[m].z, bx, bz);
            if (dn <= dm && dn < 1.1f) carrier = n;
            else if (dm < 1.1f) carrier = m;
        }

        // ---- movement ----
        for (int i = 0; i < ps.length; i++) {
            P p = ps[i];
            p.px = p.x;
            p.pz = p.z;
            float tx, tz;
            if (p.role == 0) {
                tx = clamp(bx * 0.22f, -5.5f, 5.5f);
                tz = p.team == A ? -HALF_L + 1.2f : HALF_L - 1.2f;
                if (dist(p.x, p.z, bx, bz) < 9f && (lastTouchTeam == 1 - p.team || carrier == i)) {
                    tx = bx;
                    tz = bz;
                }
            } else if (i == ctrl) {
                tx = p.x + inX * 4.5f;
                tz = p.z + inZ * 4.5f;
            } else if (i == carrier && p.team != A) {
                // AI carrier drives at the goal
                tx = clamp(bx * 0.35f, -GOAL_HALF * 1.6f, GOAL_HALF * 1.6f);
                tz = goalZ(p.team);
            } else if (i == (p.team == A ? nearA : nearB) && dist(p.x, p.z, bx, bz) < 42f) {
                tx = bx + bvx * 0.22f;
                tz = bz + bvz * 0.22f;
            } else {
                float shiftX = clamp(bx * 0.26f, -9f, 9f);
                float shiftZ = clamp(bz * 0.34f, -15f, 15f);
                tx = p.hx + shiftX;
                tz = p.hz + shiftZ;
            }
            tx = clamp(tx, -HALF_W + 0.8f, HALF_W - 0.8f);
            tz = clamp(tz, -HALF_L + 0.8f, HALF_L - 0.8f);
            float dx = tx - p.x, dz = tz - p.z;
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > 0.12f) {
                float sp = Math.min(p.speed, d / dt);
                p.x += dx / d * sp * dt;
                p.z += dz / d * sp * dt;
            }
        }

        // ---- human input ----
        if (ctrl >= 0) {
            P c = ps[ctrl];
            if (shootPressed) {
                shootPressed = false;
                if (dist(c.x, c.z, bx, bz) < 2.6f) shoot(ctrl);
            }
            if (passPressed) {
                passPressed = false;
                if (dist(c.x, c.z, bx, bz) < 2.6f) pass(ctrl);
            }
        }

        // ---- AI on the ball ----
        if (carrier >= 0 && ps[carrier].team != A) {
            P p = ps[carrier];
            float toGoal = Math.abs(goalZ(p.team) - p.z);
            float press = 99f;
            for (int k = 1; k < 11; k++) {
                P o = ps[A * 11 + k];
                press = Math.min(press, dist(o.x, o.z, p.x, p.z));
            }
            if (toGoal < 27f && now - lastTouchTime > 0.9f) shoot(carrier);
            else if (press < 3.2f && now - lastTouchTime > 0.7f) pass(carrier);
        }

        // ---- ball sticks to the nearest player ----
        int stick = -1;
        float sd = 1e9f;
        for (int i = 0; i < ps.length; i++) {
            P p = ps[i];
            float d = dist(p.x, p.z, bx, bz);
            if (d < 0.95f && d < sd) {
                sd = d;
                stick = i;
            }
        }
        float ballSpeed = (float) Math.sqrt(bvx * bvx + bvz * bvz);
        if (stick >= 0 && ballSpeed < 15f && now >= lastTouchTime) {
            P p = ps[stick];
            float vx = (p.x - p.px) / dt, vz = (p.z - p.pz) / dt;
            float vl = (float) Math.sqrt(vx * vx + vz * vz);
            if (vl > 0.6f) {
                bx = p.x + vx / vl * 0.55f;
                bz = p.z + vz / vl * 0.55f;
                bvx = vx * 0.96f;
                bvz = vz * 0.96f;
            } else {
                float fz = p.team == A ? 1 : -1;
                bx = p.x;
                bz = p.z + fz * 0.5f;
                bvx = 0;
                bvz = 0;
            }
            by = BALL_R;
            bvy = 0;
            lastTouchTeam = p.team;
            lastTouchTime = now;
        }

        // ---- ball physics ----
        bx += bvx * dt;
        bz += bvz * dt;
        by += bvy * dt;
        bvy -= 17f * dt;
        if (by < BALL_R) {
            by = BALL_R;
            bvy = Math.abs(bvy) > 1.2f ? -bvy * 0.42f : 0f;
        }
        float fr = (float) Math.exp(-1.05f * dt);
        bvx *= fr;
        bvz *= fr;
        if (Math.abs(bvx) < 0.06f) bvx = 0;
        if (Math.abs(bvz) < 0.06f) bvz = 0;

        // ---- goals and restarts ----
        if (bz > HALF_L - BALL_R) {
            if (Math.abs(bx) < GOAL_HALF && by < GOAL_H) {
                scoreA++;
                setBanner("هدف!");
                wait = 2.2f;
                resetPositions(B);
            } else {
                bx = clamp(bx, -8f, 8f);
                bz = HALF_L - 6f;
                bvx = bvz = bvy = 0;
                lastTouchTeam = B;
                lastTouchTime = now;
            }
        } else if (bz < -HALF_L + BALL_R) {
            if (Math.abs(bx) < GOAL_HALF && by < GOAL_H) {
                scoreB++;
                setBanner("هدف!");
                wait = 2.2f;
                resetPositions(A);
            } else {
                bx = clamp(bx, -8f, 8f);
                bz = -HALF_L + 6f;
                bvx = bvz = bvy = 0;
                lastTouchTeam = A;
                lastTouchTime = now;
            }
        } else if (Math.abs(bx) > HALF_W - BALL_R) {
            bx = clamp(bx, -HALF_W + 1.2f, HALF_W - 1.2f);
            bvx = 0;
            bvz = 0;
            lastTouchTime = now;
            lastTouchTeam = lastTouchTeam == A ? B : A;
        }

        // ---- clock ----
        clock += dt;
        if (clock >= 90f) {
            if (half == 1) {
                half = 2;
                clock = 0;
                setBanner("الشوط التاني");
                resetPositions(B);
            } else {
                finished = true;
                setBanner("نهاية الماتش");
            }
        }
    }
}
