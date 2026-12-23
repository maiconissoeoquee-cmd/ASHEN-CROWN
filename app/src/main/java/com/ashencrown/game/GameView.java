package com.ashencrown.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Locale;

public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;
    private static final int WORLD_SIZE = 24;
    private static final float TILE_W = 64f;
    private static final float TILE_H = 32f;
    private static final float JOY_X = 130f;
    private static final float JOY_Y = 575f;
    private static final float JOY_RADIUS = 105f;

    private final Paint paint = new Paint();
    private final Path diamond = new Path();
    private final SharedPreferences prefs;
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final CombatEffects effects = new CombatEffects();
    private float shakeTimer;
    private float shakeStrength;

    private Thread gameThread;
    private volatile boolean running;
    private boolean classSelect = true;
    private int selectedClassIndex;
    private GameClass selectedClass = GameClass.KNIGHT;

    private float playerX = 9f;
    private float playerY = 10f;
    private float checkpointX = 7f;
    private float checkpointY = 10f;
    private float hp = 100f;
    private float stamina = 100f;
    private int level = 1;
    private int xp;
    private int coins = 35;
    private int droppedCoins;
    private float droppedX;
    private float droppedY;
    private boolean shrineUsed;
    private float moveX;
    private float moveY;
    private float dodgeX;
    private float dodgeY;
    private float dodgeTimer;
    private float attackTimer;
    private float invulnerableTimer;
    private float skillCooldown;
    private float messageTimer;
    private String message = "ENCONTRE UM CAMINHO ENTRE AS RUINAS";
    private boolean blocking;
    private int joystickPointer = -1;
    private int blockPointer = -1;
    private long lastFrameNanos;
    private float viewportScale = 1f;
    private float viewportOffsetX;
    private float viewportOffsetY;

    public GameView(Context context) {
        super(context);
        prefs = context.getSharedPreferences("ashen_crown_save", Context.MODE_PRIVATE);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setLayerType(SurfaceView.LAYER_TYPE_SOFTWARE, null);
        getHolder().addCallback(this);
        loadProgress();
        configurePaint();
        buildEnemies();
    }

    private void configurePaint() {
        paint.setAntiAlias(false);
        paint.setFilterBitmap(false);
        paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        paint.setStrokeWidth(2f);
    }

    private void loadProgress() {
        selectedClassIndex = prefs.getInt("class", 0);
        selectedClass = GameClass.safeValue(selectedClassIndex);
        if (prefs.getBoolean("started", false)) {
            classSelect = false;
            level = Math.max(1, prefs.getInt("level", 1));
            xp = Math.max(0, prefs.getInt("xp", 0));
            coins = Math.max(0, prefs.getInt("coins", 35));
            shrineUsed = prefs.getBoolean("shrine_used", false);
            playerX = prefs.getFloat("player_x", 9f);
            playerY = prefs.getFloat("player_y", 10f);
            checkpointX = prefs.getFloat("checkpoint_x", 7f);
            checkpointY = prefs.getFloat("checkpoint_y", 10f);
            hp = prefs.getFloat("hp", 100f);
            stamina = selectedClass.maxStamina;
            droppedCoins = Math.max(0, prefs.getInt("dropped_coins", 0));
            droppedX = prefs.getFloat("dropped_x", 0f);
            droppedY = prefs.getFloat("dropped_y", 0f);
        }
    }

    public void saveProgress() {
        prefs.edit()
                .putBoolean("started", !classSelect)
                .putInt("class", selectedClass.ordinal())
                .putInt("level", level)
                .putInt("xp", xp)
                .putInt("coins", coins)
                .putBoolean("shrine_used", shrineUsed)
                .putFloat("player_x", playerX)
                .putFloat("player_y", playerY)
                .putFloat("checkpoint_x", checkpointX)
                .putFloat("checkpoint_y", checkpointY)
                .putFloat("hp", hp)
                .putInt("dropped_coins", droppedCoins)
                .putFloat("dropped_x", droppedX)
                .putFloat("dropped_y", droppedY)
                .apply();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        gameThread = new Thread(this, "AshenCrownLoop");
        gameThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        updateViewport(width, height);
    }

    private void updateViewport(int width, int height) {
        viewportScale = Math.min(width / (float) WIDTH, height / (float) HEIGHT);
        viewportOffsetX = (width - WIDTH * viewportScale) * 0.5f;
        viewportOffsetY = (height - HEIGHT * viewportScale) * 0.5f;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (gameThread != null) {
            try {
                gameThread.join(700);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        saveProgress();
    }

    @Override
    public void run() {
        lastFrameNanos = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float dt = Math.min(0.05f, (now - lastFrameNanos) / 1_000_000_000f);
            lastFrameNanos = now;
            if (!classSelect) update(dt);

            Canvas canvas = null;
            try {
                canvas = getHolder().lockCanvas();
                if (canvas != null) {
                    canvas.save();
                    updateViewport(getWidth(), getHeight());
                    canvas.translate(viewportOffsetX, viewportOffsetY);
                    canvas.scale(viewportScale, viewportScale);
                    if (classSelect) drawClassSelect(canvas); else drawGame(canvas);
                    canvas.restore();
                }
            } catch (RuntimeException ignored) {
                // Surface can be recreated while Android changes focus or orientation.
            } finally {
                if (canvas != null) {
                    try {
                        getHolder().unlockCanvasAndPost(canvas);
                    } catch (RuntimeException ignored) {
                        // The surface was already released.
                    }
                }
            }

            try {
                Thread.sleep(16);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                running = false;
            }
        }
    }

    private void update(float dt) {
        effects.update(dt);
        shakeTimer = Math.max(0f, shakeTimer - dt);
        attackTimer = Math.max(0f, attackTimer - dt);
        invulnerableTimer = Math.max(0f, invulnerableTimer - dt);
        skillCooldown = Math.max(0f, skillCooldown - dt);
        messageTimer = Math.max(0f, messageTimer - dt);

        if (blocking && stamina > 0f) {
            stamina = Math.max(0f, stamina - 20f * dt);
        } else if (!blocking) {
            stamina = Math.min(selectedClass.maxStamina, stamina + 17f * dt);
        }
        if (stamina <= 0f) blocking = false;

        if (dodgeTimer > 0f) {
            dodgeTimer -= dt;
            movePlayer(dodgeX * selectedClass.speed * 2.0f * dt,
                    dodgeY * selectedClass.speed * 2.0f * dt);
        } else {
            float screenLength = (float) Math.sqrt(moveX * moveX + moveY * moveY);
            if (screenLength > 0.12f) {
                // Convert screen-space joystick direction into the map's isometric axes.
                float worldX = moveX + 2f * moveY;
                float worldY = 2f * moveY - moveX;
                float worldLength = (float) Math.sqrt(worldX * worldX + worldY * worldY);
                worldX /= Math.max(0.001f, worldLength);
                worldY /= Math.max(0.001f, worldLength);
                float intensity = Math.min(1f, screenLength);
                movePlayer(worldX * selectedClass.speed * 0.72f * intensity * dt,
                        worldY * selectedClass.speed * 0.72f * intensity * dt);
            }
        }
        for (Enemy enemy : enemies) {
            enemy.attackCooldown = Math.max(0f, enemy.attackCooldown - dt);
            float dx = playerX - enemy.x;
            float dy = playerY - enemy.y;
            float dist = distance(playerX, playerY, enemy.x, enemy.y);
            if (dist < 7.5f && dist > 1.05f) {
                float step = 1.15f * dt;
                enemy.x += dx / Math.max(0.01f, dist) * step;
                enemy.y += dy / Math.max(0.01f, dist) * step;
            } else if (dist <= 1.05f && enemy.attackCooldown <= 0f) {
                if (invulnerableTimer <= 0f) {
                    int incoming = Math.max(1, enemy.damage - selectedClass.defence / 2);
                    if (blocking && stamina >= 8f) {
                        stamina = Math.max(0f, stamina - 8f);
                        incoming = Math.max(1, incoming / 4);
                        setMessage("BLOQUEIO");
                    }
                    hp -= incoming;
                    effects.impact(playerX, playerY, 0xFFFF634F);
                    shakeTimer = 0.18f; shakeStrength = 6f;
                    invulnerableTimer = 0.55f;
                    if (hp <= 0f) handleDeath();
                }
                enemy.attackCooldown = 1.35f;
            }
        }
    }

    private void movePlayer(float dx, float dy) {
        float nextX = playerX + dx;
        float nextY = playerY + dy;
        if (!isBlocked(nextX, playerY)) playerX = nextX;
        if (!isBlocked(playerX, nextY)) playerY = nextY;
    }

    private boolean isBlocked(float x, float y) {
        if (x < 1.2f || y < 1.2f || x > WORLD_SIZE - 1.2f || y > WORLD_SIZE - 1.2f) {
            return true;
        }
        int minX = Math.max(0, (int) Math.floor(x - 1f));
        int maxX = Math.min(WORLD_SIZE - 1, (int) Math.ceil(x + 1f));
        int minY = Math.max(0, (int) Math.floor(y - 1f));
        int maxY = Math.min(WORLD_SIZE - 1, (int) Math.ceil(y + 1f));
        for (int tx = minX; tx <= maxX; tx++) {
            for (int ty = minY; ty <= maxY; ty++) {
                if (isTreeTile(tx, ty) && distance(x, y, tx, ty) < 0.82f) return true;
            }
        }
        return false;
    }

    private void drawClassSelect(Canvas c) {
        fill(c, 0xFF111316, 0, 0, WIDTH, HEIGHT);
        fill(c, 0xFF20252B, 0, 0, WIDTH, 112);
        text(c, "ASHEN CROWN", 70, 78, 54, 0xFFE5C18B);
        text(c, "ESCOLHA SUA CLASSE", 74, 143, 22, 0xFFB9B5AC);
        text(c, "Um continente em guerra. A magia e rara. A morte cobra seu preco.", 74, 174, 15, 0xFF777F87);

        GameClass[] all = GameClass.values();
        for (int i = 0; i < all.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float x = 75 + col * 570;
            float y = 195 + row * 93;
            float w = 535;
            float h = 78;
            int border = i == selectedClassIndex ? 0xFFE2B16E : 0xFF4B5158;
            fill(c, i == selectedClassIndex ? 0xFF39332A : 0xFF20252A, x, y, w, h);
            strokeRect(c, border, x, y, w, h, 3);
            fill(c, all[i].color, x + 14, y + 14, 48, 48);
            text(c, (i + 1) + ". " + all[i].title, x + 78, y + 33, 22,
                    i == selectedClassIndex ? 0xFFFFD69A : 0xFFE0E0D9);
            text(c, all[i].subtitle, x + 78, y + 58, 14, 0xFF9FA5A9);
        }

        fill(c, 0xFF9C6738, 430, 590, 420, 75);
        text(c, "ENTRAR NO CONTINENTE", 480, 636, 24, 0xFFFFF1D8);
        text(c, "TOQUE EM UMA CLASSE PARA VER SUA SELECAO", 74, 680, 13, 0xFF858B8E);
    }

    private void drawGame(Canvas c) {
        fill(c, 0xFF11171A, 0, 0, WIDTH, HEIGHT);
        c.save();
        if (shakeTimer > 0f) {
            float strength = shakeStrength * (shakeTimer / 0.22f);
            c.translate(((float)Math.random() - 0.5f) * strength, ((float)Math.random() - 0.5f) * strength);
        }
        drawWorld(c);
        c.restore();
        drawHud(c);
        drawControls(c);
        if (messageTimer > 0f) {
            fill(c, 0xCC17191C, 360, 96, 560, 48);
            text(c, message, 390, 128, 18, 0xFFFFD99B);
        }
    }

    private void drawWorld(Canvas c) {
        for (int sum = 0; sum <= (WORLD_SIZE - 1) * 2; sum++) {
            for (int x = 0; x < WORLD_SIZE; x++) {
                int y = sum - x;
                if (y < 0 || y >= WORLD_SIZE) continue;
                drawTile(c, x, y);
                if (isTreeTile(x, y)) drawTree(c, x, y);
            }
        }

        drawBonfire(c, 7f, 10f);
        drawShrine(c, 18f, 15f);

        if (droppedCoins > 0) {
            float[] pos = iso(droppedX, droppedY);
            fill(c, 0xFFFFD86D, pos[0] - 10, pos[1] - 7, 20, 12);
            fill(c, 0xFF8D5B25, pos[0] - 6, pos[1] - 3, 12, 4);
        }

        for (Enemy enemy : enemies) drawEnemy(c, enemy);
        drawPlayer(c);
        effects.draw(c, playerX, playerY, TILE_W, TILE_H, WIDTH, HEIGHT);
    }

    private void drawTile(Canvas c, int x, int y) {
        float[] pos = iso(x, y);
        int tile = tileType(x, y);
        int top;
        if (tile == 1) top = ((x + y) & 1) == 0 ? 0xFF78664D : 0xFF6E5E48;
        else if (tile == 2) top = ((x * 3 + y) & 1) == 0 ? 0xFF343B35 : 0xFF303730;
        else top = ((x * 13 + y * 7) % 5 == 0) ? 0xFF465B43 : 0xFF40523E;

        diamond.reset();
        diamond.moveTo(pos[0], pos[1] - TILE_H / 2f);
        diamond.lineTo(pos[0] + TILE_W / 2f, pos[1]);
        diamond.lineTo(pos[0], pos[1] + TILE_H / 2f);
        diamond.lineTo(pos[0] - TILE_W / 2f, pos[1]);
        diamond.close();
        paint.setColor(top);
        paint.setStyle(Paint.Style.FILL);
        c.drawPath(diamond, paint);
        paint.setColor(0x22202020);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        c.drawPath(diamond, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private int tileType(int x, int y) {
        if (Math.abs(x - y) <= 1 || (x > 5 && x < 9 && y > 7 && y < 13)) return 1;
        if ((x * 17 + y * 11) % 13 == 0) return 2;
        return 0;
    }

    private boolean isTreeTile(int x, int y) {
        if (Math.abs(x - y) <= 2 || distance(x, y, 7, 10) < 3.2f) return false;
        return (x * 19 + y * 31) % 17 == 0;
    }

    private void drawTree(Canvas c, int x, int y) {
        float[] pnt = iso(x, y);
        float px = pnt[0];
        float py = pnt[1] - 8f;
        fill(c, 0x66303025, px - 15, py + 18, 30, 9);
        fill(c, 0xFF493A2C, px - 5, py - 2, 10, 28);
        fill(c, 0xFF263B31, px - 18, py - 30, 36, 34);
        fill(c, 0xFF34503A, px - 13, py - 37, 26, 10);
        fill(c, 0xFF536047, px - 4, py - 28, 8, 7);
    }

    private void drawBonfire(Canvas c, float x, float y) {
        float[] pnt = iso(x, y);
        fill(c, 0x66505030, pnt[0] - 26, pnt[1] + 3, 52, 13);
        fill(c, 0xFF5B4B3B, pnt[0] - 20, pnt[1] - 3, 40, 8);
        fill(c, 0xFFAA6B32, pnt[0] - 7, pnt[1] - 29, 14, 25);
        fill(c, 0xFFFFC15D, pnt[0] - 4, pnt[1] - 22, 8, 16);
        fill(c, 0xFFFFE5A2, pnt[0] - 2, pnt[1] - 15, 4, 8);
        text(c, "FOGUEIRA", pnt[0] - 40, pnt[1] + 34, 11, 0xFFFFD395);
    }

    private void drawShrine(Canvas c, float x, float y) {
        float[] pnt = iso(x, y);
        fill(c, 0x66404040, pnt[0] - 27, pnt[1] + 7, 54, 12);
        fill(c, 0xFF696D70, pnt[0] - 15, pnt[1] - 34, 30, 39);
        fill(c, 0xFF92989A, pnt[0] - 10, pnt[1] - 39, 20, 7);
        fill(c, 0xFF242B30, pnt[0] - 5, pnt[1] - 27, 10, 22);
        fill(c, 0xFF8EA2A5, pnt[0] - 2, pnt[1] - 23, 4, 14);
        text(c, "SANTUARIO", pnt[0] - 43, pnt[1] + 34, 11, 0xFFC8D5D2);
    }

    private void drawEnemy(Canvas c, Enemy enemy) {
        float[] pos = iso(enemy.x, enemy.y);
        float x = pos[0];
        float y = pos[1];
        fill(c, 0x66303030, x - 17, y + 13, 34, 8);
        fill(c, 0xFF252729, x - 11, y - 14, 22, 28);
        fill(c, enemy.color, x - 10, y - 30, 20, 21);
        fill(c, 0xFF17191B, x - 9, y - 38, 18, 11);
        fill(c, 0xFFB7A08A, x - 5, y - 25, 3, 3);
        fill(c, 0xFFB7A08A, x + 3, y - 25, 3, 3);
        fill(c, 0xFF77706A, x - 15, y - 8, 5, 20);
        fill(c, 0xFF77706A, x + 10, y - 8, 5, 20);
        fill(c, 0xFF9E302A, x - 17, y - 47, 34 * enemy.hp / (float) enemy.maxHp, 4);
    }

    private void drawPlayer(Canvas c) {
        float[] pos = iso(playerX, playerY);
        float x = pos[0];
        float y = pos[1];
        fill(c, 0x77404038, x - 18, y + 14, 36, 9);
        fill(c, 0xFF24272B, x - 12, y - 13, 24, 27);
        fill(c, selectedClass.color, x - 11, y - 32, 22, 21);
        fill(c, 0xFFB9A58B, x - 8, y - 43, 16, 14);
        fill(c, 0xFF272323, x - 10, y - 45, 20, 7);
        fill(c, 0xFF3C3028, x - 10, y + 8, 8, 10);
        fill(c, 0xFF3C3028, x + 2, y + 8, 8, 10);
        fill(c, 0xFFB7B4A8, x + 12, y - 20, 5, 22);
        if (attackTimer > 0f) {
            fill(c, 0x99FFE3A1, x + 15, y - 34, 32, 8);
        }
        if (invulnerableTimer > 0f && ((int) (invulnerableTimer * 18) & 1) == 0) {
            strokeRect(c, 0xFFFFD78C, x - 19, y - 51, 38, 72, 2);
        }
    }

    private void drawHud(Canvas c) {
        fill(c, 0xE916191D, 0, 0, WIDTH, 88);
        text(c, "ASHEN CROWN", 28, 30, 17, 0xFFE3BC84);
        text(c, selectedClass.title + "  |  NIVEL " + level, 28, 58, 18, 0xFFE9E7DC);
        bar(c, 350, 22, 280, 15, hp / maxHp(), 0xFF9F3F39);
        text(c, "VIDA", 350, 56, 12, 0xFFD4D0C6);
        bar(c, 650, 22, 220, 15, stamina / selectedClass.maxStamina, 0xFF4D9A76);
        text(c, "STAMINA", 650, 56, 12, 0xFFD4D0C6);
        bar(c, 890, 22, 170, 15, xp / (float) RpgRules.xpToNextLevel(level), 0xFFB28A4D);
        text(c, "XP " + xp + "/" + RpgRules.xpToNextLevel(level), 890, 56, 12, 0xFFD4D0C6);
        text(c, "MOEDAS " + coins, 1090, 28, 17, 0xFFF1D28E);
        if (droppedCoins > 0) text(c, "PERDIDAS " + droppedCoins, 1090, 55, 13, 0xFFE18B64);
    }

    private void drawControls(Canvas c) {
        circle(c, 0x663A4245, JOY_X, JOY_Y, JOY_RADIUS);
        circleStroke(c, 0xFF89908D, JOY_X, JOY_Y, JOY_RADIUS);
        float knobX = JOY_X + moveX * 58f;
        float knobY = JOY_Y + moveY * 58f;
        circle(c, 0xCCB8B0A0, knobX, knobY, 37f);

        control(c, 1090, 555, 66, "ATACAR", 0xFF9B553D);
        control(c, 900, 635, 58, "ESQUIVA", 0xFF586F83);
        control(c, 1110, 390, 58, blocking ? "BLOQ." : "SEGURAR", 0xFF59634F);
        control(c, 640, 645, 54, "USAR", 0xFF8B704A);
        control(c, 1060, 660, 50, "SKILL", 0xFF62527E);
    }

    private void control(Canvas c, float x, float y, float r, String label, int color) {
        circle(c, 0xAA171A1D, x, y, r + 5);
        circle(c, color, x, y, r);
        circleStroke(c, 0xFFCFBFA0, x, y, r);
        centeredText(c, label, x, y + 5, 14, 0xFFFFF0D3);
    }

    private void bar(Canvas c, float x, float y, float w, float h, float value, int color) {
        fill(c, 0xFF292D30, x, y, w, h);
        fill(c, color, x + 2, y + 2, (w - 4) * RpgRules.clamp(value, 0f, 1f), h - 4);
        strokeRect(c, 0xFF888077, x, y, w, h, 1);
    }

    private void fill(Canvas c, int color, float x, float y, float w, float h) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        c.drawRect(x, y, x + w, y + h, paint);
    }

    private void strokeRect(Canvas c, int color, float x, float y, float w, float h, float stroke) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        c.drawRect(x, y, x + w, y + h, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void circle(Canvas c, int color, float x, float y, float radius) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, radius, paint);
    }

    private void circleStroke(Canvas c, int color, float x, float y, float radius) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        c.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void text(Canvas c, String value, float x, float y, float size, int color) {
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setStyle(Paint.Style.FILL);
        c.drawText(value, x, y, paint);
    }

    private void centeredText(Canvas c, String value, float x, float y, float size, int color) {
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        c.drawText(value, x - paint.measureText(value) / 2f, y, paint);
    }

    private float[] iso(float x, float y) {
        float screenX = (x - y) * TILE_W / 2f - (playerX - playerY) * TILE_W / 2f + WIDTH / 2f;
        float screenY = (x + y) * TILE_H / 2f - (playerX + playerY) * TILE_H / 2f + HEIGHT / 2f - 24f;
        return new float[]{screenX, screenY};
    }

    private void attack() {
        if (stamina < 8f || attackTimer > 0f) {
            setMessage("SEM FOLEGO");
            return;
        }
        stamina -= 8f;
        attackTimer = 0.22f;
        Enemy target = nearestEnemy(2.0f);
        if (target == null) {
            setMessage("GOLPE NO VAZIO");
            return;
        }
        effects.slash(playerX, playerY, selectedClass.color);
        target.hp -= RpgRules.damage(selectedClass.attack + level - 1, 1, false);
        effects.impact(target.x, target.y, 0xFFFFC16A);
        shakeTimer = 0.12f; shakeStrength = 4f;
        if (target.hp <= 0) defeatEnemy(target);
        else setMessage("ACERTOU: " + target.name);
    }

    private void useSkill() {
        if (skillCooldown > 0f || stamina < 28f) {
            setMessage("HABILIDADE INDISPONIVEL");
            return;
        }
        stamina -= 28f;
        effects.nova(playerX, playerY, selectedClass.color);
        shakeTimer = 0.22f; shakeStrength = 8f;
        skillCooldown = 8f;
        attackTimer = 0.35f;
        int hits = 0;
        ArrayList<Enemy> defeated = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (distance(playerX, playerY, enemy.x, enemy.y) <= 2.8f) {
                enemy.hp -= selectedClass.attack + 12 + level;
                hits++;
                if (enemy.hp <= 0) defeated.add(enemy);
            }
        }
        for (Enemy enemy : defeated) defeatEnemy(enemy);
        setMessage(hits > 0 ? selectedClass.skill + "!" : "A HABILIDADE NAO ALCANCOU NINGUEM");
    }

    private Enemy nearestEnemy(float range) {
        Enemy nearest = null;
        float best = range;
        for (Enemy enemy : enemies) {
            float d = distance(playerX, playerY, enemy.x, enemy.y);
            if (d < best) {
                best = d;
                nearest = enemy;
            }
        }
        return nearest;
    }

    private void defeatEnemy(Enemy enemy) {
        effects.burst(enemy.x, enemy.y, enemy.color, 24, 145f);
        effects.impact(enemy.x, enemy.y, 0xFFFFD68A);
        enemies.remove(enemy);
        xp += enemy.rewardXp;
        coins += enemy.rewardCoins;
        while (xp >= RpgRules.xpToNextLevel(level)) {
            xp -= RpgRules.xpToNextLevel(level);
            level++;
            hp = maxHp();
            stamina = selectedClass.maxStamina;
            setMessage("NIVEL " + level + " ALCANCADO");
        }
        if (messageTimer <= 0f) setMessage(enemy.name + " DERROTADO");
    }

    private void dodge() {
        if (stamina < 24f || dodgeTimer > 0f) {
            setMessage("SEM FOLEGO PARA ESQUIVAR");
            return;
        }
        float dx = moveX + 2f * moveY;
        float dy = 2f * moveY - moveX;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.1f) {
            dx = 1f;
            dy = -1f;
            length = (float) Math.sqrt(dx * dx + dy * dy);
        }
        dodgeX = dx / length;
        dodgeY = dy / length;
        dodgeTimer = 0.25f;
        effects.dash(playerX, playerY, selectedClass.color);
        stamina -= 24f;
        invulnerableTimer = Math.max(invulnerableTimer, 0.28f);
    }

    private void interact() {
        if (droppedCoins > 0 && distance(playerX, playerY, droppedX, droppedY) < 2.4f) {
            coins += droppedCoins;
            setMessage("MOEDAS RECUPERADAS: " + droppedCoins);
            droppedCoins = 0;
            saveProgress();
            return;
        }
        if (distance(playerX, playerY, 7f, 10f) < 2.6f) {
            checkpointX = 7f;
            checkpointY = 10f;
            hp = maxHp();
            stamina = selectedClass.maxStamina;
            buildEnemies();
            setMessage("FOGUEIRA: VIDA RESTAURADA");
            saveProgress();
            return;
        }
        if (distance(playerX, playerY, 18f, 15f) < 2.6f) {
            hp = maxHp();
            stamina = selectedClass.maxStamina;
            if (!shrineUsed) {
                shrineUsed = true;
                xp += 50;
                while (xp >= RpgRules.xpToNextLevel(level)) {
                    xp -= RpgRules.xpToNextLevel(level);
                    level++;
                }
                setMessage("SANTUARIO: BÊNCAO RECEBIDA");
            } else {
                setMessage("SANTUARIO: VOCE JA RECEBEU A BENCAO");
            }
            saveProgress();
            return;
        }
        setMessage("NAO HA NADA PARA USAR AQUI");
    }

    private void handleDeath() {
        droppedCoins = coins / 2;
        coins -= droppedCoins;
        droppedX = playerX;
        droppedY = playerY;
        playerX = checkpointX;
        playerY = checkpointY;
        hp = Math.max(35f, maxHp() * 0.65f);
        stamina = selectedClass.maxStamina;
        invulnerableTimer = 2f;
        buildEnemies();
        setMessage("VOCE CAIU. RECUPERE " + droppedCoins + " MOEDAS");
        saveProgress();
    }

    private void buildEnemies() {
        enemies.clear();
        enemies.add(new Enemy("SAQUEADOR", 12.4f, 9.4f, 34 + level * 3, 12, 35, 14, 0xFF805449));
        enemies.add(new Enemy("CAVALEIRO CORROMPIDO", 15.8f, 14.3f, 58 + level * 4, 17, 65, 25, 0xFF626B70));
        enemies.add(new Enemy("CAO FAMINTO", 4.7f, 16.0f, 27 + level * 2, 9, 24, 9, 0xFF8A7654));
    }

    private void setMessage(String value) {
        message = value;
        messageTimer = 2.2f;
    }

    private float maxHp() {
        return 100f + Math.max(0, level - 1) * 7f;
    }

    private static float distance(float ax, float ay, float bx, float by) {
        float dx = ax - bx;
        float dy = ay - by;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private void startGame() {
        selectedClass = GameClass.safeValue(selectedClassIndex);
        stamina = selectedClass.maxStamina;
        hp = maxHp();
        classSelect = false;
        playerX = 9f;
        playerY = 10f;
        checkpointX = 7f;
        checkpointY = 10f;
        buildEnemies();
        setMessage("SOBREVIVA AS RUINAS DE VELMOR");
        saveProgress();
    }

    private void updateJoystick(float x, float y) {
        float dx = x - JOY_X;
        float dy = y - JOY_Y;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length > JOY_RADIUS) {
            dx = dx / length * JOY_RADIUS;
            dy = dy / length * JOY_RADIUS;
        }
        moveX = dx / JOY_RADIUS;
        moveY = dy / JOY_RADIUS;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (viewportScale <= 0f) updateViewport(getWidth(), getHeight());
        float sx = (event.getX() - viewportOffsetX) / viewportScale;
        float sy = (event.getY() - viewportOffsetY) / viewportScale;

        if (classSelect) {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_UP) {
                if (event.getAction() == MotionEvent.ACTION_UP) return true;
                for (int i = 0; i < GameClass.values().length; i++) {
                    int col = i % 2;
                    int row = i / 2;
                    float x = 75 + col * 570;
                    float y = 195 + row * 93;
                    if (sx >= x && sx <= x + 535 && sy >= y && sy <= y + 78) {
                        selectedClassIndex = i;
                        return true;
                    }
                }
                if (sx >= 430 && sx <= 850 && sy >= 590 && sy <= 675) startGame();
                return true;
            }
            return true;
        }

        int action = event.getActionMasked();
        int index = event.getActionIndex();
        int pointerId = event.getPointerId(index);

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (inside(sx, sy, JOY_X, JOY_Y, JOY_RADIUS + 34f) && joystickPointer == -1) {
                joystickPointer = pointerId;
                updateJoystick(sx, sy);
            } else if (inside(sx, sy, 1110, 390, 62)) {
                blocking = true;
                blockPointer = pointerId;
            } else if (inside(sx, sy, 1090, 555, 70)) {
                attack();
            } else if (inside(sx, sy, 900, 635, 63)) {
                dodge();
            } else if (inside(sx, sy, 640, 645, 58)) {
                interact();
            } else if (inside(sx, sy, 1060, 660, 55)) {
                useSkill();
            }
            return true;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            if (joystickPointer != -1) {
                for (int i = 0; i < event.getPointerCount(); i++) {
                    if (event.getPointerId(i) == joystickPointer) {
                        float px = (event.getX(i) - viewportOffsetX) / viewportScale;
                        float py = (event.getY(i) - viewportOffsetY) / viewportScale;
                        updateJoystick(px, py);
                        break;
                    }
                }
            }
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
                || action == MotionEvent.ACTION_CANCEL) {
            if (pointerId == joystickPointer || action == MotionEvent.ACTION_CANCEL) {
                joystickPointer = -1;
                moveX = 0f;
                moveY = 0f;
            }
            if (pointerId == blockPointer || action == MotionEvent.ACTION_CANCEL) {
                blockPointer = -1;
                blocking = false;
            }
            return true;
        }
        return true;
    }

    private boolean inside(float x, float y, float cx, float cy, float radius) {
        return distance(x, y, cx, cy) <= radius;
    }
}
