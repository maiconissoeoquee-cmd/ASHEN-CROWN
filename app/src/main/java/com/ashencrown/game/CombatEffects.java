package com.ashencrown.game;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import java.util.ArrayList;
import java.util.Iterator;

/** Lightweight, allocation-bounded combat VFX for the native Canvas renderer. */
final class CombatEffects {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Particle> particles = new ArrayList<>();
    private final ArrayList<Ring> rings = new ArrayList<>();
    private final ArrayList<Slash> slashes = new ArrayList<>();
    private static final int MAX_PARTICLES = 180;

    void update(float dt) {
        for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
            Particle p = it.next(); p.life -= dt; p.x += p.vx * dt; p.y += p.vy * dt; p.vy += p.gravity * dt;
            if (p.life <= 0f) it.remove();
        }
        for (Iterator<Ring> it = rings.iterator(); it.hasNext();) { Ring r = it.next(); r.life -= dt; if (r.life <= 0f) it.remove(); }
        for (Iterator<Slash> it = slashes.iterator(); it.hasNext();) { Slash s = it.next(); s.life -= dt; if (s.life <= 0f) it.remove(); }
    }

    void burst(float x, float y, int color, int count, float power) {
        for (int i = 0; i < count && particles.size() < MAX_PARTICLES; i++) {
            double a = Math.random() * Math.PI * 2.0; float speed = power * (0.35f + (float)Math.random() * 0.85f);
            float life = 0.22f + (float)Math.random() * 0.38f;
            particles.add(new Particle(x, y, (float)Math.cos(a) * speed, (float)Math.sin(a) * speed - power * 0.18f, 95f, life, 2.0f + (float)Math.random() * 3.2f, color));
        }
    }

    void impact(float x, float y, int color) {
        burst(x, y, color, 16, 115f); rings.add(new Ring(x, y, 8f, 52f, 0.28f, color, 4f));
    }

    void slash(float x, float y, int color) {
        slashes.add(new Slash(x, y, 0.22f, color));
        burst(x, y, color, 7, 72f);
    }

    void nova(float x, float y, int color) {
        rings.add(new Ring(x, y, 12f, 145f, 0.48f, color, 8f));
        rings.add(new Ring(x, y, 5f, 95f, 0.34f, 0xFFFFE5A0, 3f));
        burst(x, y, color, 42, 190f);
    }

    void dash(float x, float y, int color) {
        rings.add(new Ring(x, y, 18f, 68f, 0.22f, color, 5f));
        burst(x, y, color, 12, 65f);
    }

    void draw(Canvas c, float cameraX, float cameraY, float tileW, float tileH, float width, float height) {
        for (Ring r : rings) {
            float[] p = project(r.x, r.y, cameraX, cameraY, tileW, tileH, width, height);
            float t = 1f - r.life / r.maxLife; int alpha = (int)(220f * (1f - t));
            paint.setColor(r.color); paint.setAlpha(alpha); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(r.stroke * (1f - t * 0.45f));
            float radius = r.startRadius + (r.endRadius - r.startRadius) * t; c.drawCircle(p[0], p[1] - 12f, radius, paint);
        }
        for (Slash s : slashes) {
            float[] p = project(s.x, s.y, cameraX, cameraY, tileW, tileH, width, height);
            float t = 1f - s.life / s.maxLife; paint.setColor(s.color); paint.setAlpha((int)(235f * (1f - t)));
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(8f * (1f - t * 0.55f));
            RectF rect = new RectF(p[0] - 54f, p[1] - 67f, p[0] + 54f, p[1] + 41f);
            c.drawArc(rect, -68f + t * 35f, 132f, false, paint);
        }
        for (Particle p : particles) {
            float[] origin = project(p.worldX, p.worldY, cameraX, cameraY, tileW, tileH, width, height);
            float alpha = Math.max(0f, p.life / p.maxLife); paint.setColor(p.color); paint.setAlpha((int)(255f * alpha)); paint.setStyle(Paint.Style.FILL);
            c.drawCircle(origin[0] + p.x, origin[1] - 16f + p.y, Math.max(0.7f, p.radius * alpha), paint);
        }
        paint.setStyle(Paint.Style.FILL); paint.setAlpha(255);
    }

    private float[] project(float x, float y, float cameraX, float cameraY, float tileW, float tileH, float width, float height) {
        return new float[]{(x-y)*tileW/2f-(cameraX-cameraY)*tileW/2f+width/2f, (x+y)*tileH/2f-(cameraX+cameraY)*tileH/2f+height/2f-24f};
    }

    private static final class Particle {
        final float worldX, worldY, vx, gravity, maxLife, radius; final int color; float x, y, vy, life;
        Particle(float wx,float wy,float vx,float vy,float gravity,float life,float radius,int color) { this.worldX=wx;this.worldY=wy;this.vx=vx;this.vy=vy;this.gravity=gravity;this.life=life;this.maxLife=life;this.radius=radius;this.color=color; }
    }
    private static final class Ring {
        final float x,y,startRadius,endRadius,maxLife,stroke; final int color; float life;
        Ring(float x,float y,float a,float b,float life,int color,float stroke) {this.x=x;this.y=y;startRadius=a;endRadius=b;this.life=life;maxLife=life;this.color=color;this.stroke=stroke;}
    }
    private static final class Slash {
        final float x,y,maxLife; final int color; float life;
        Slash(float x,float y,float life,int color) {this.x=x;this.y=y;this.life=life;maxLife=life;this.color=color;}
    }
}
