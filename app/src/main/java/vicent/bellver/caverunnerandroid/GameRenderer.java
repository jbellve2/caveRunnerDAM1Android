package vicent.bellver.caverunnerandroid;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Locale;
import java.util.Random;

/**
 * Renderitzador gràfic 2D per a Cave Runner. Dibuixa la gruta amb profunditat
 * parallax, estalactites i estalagmites facetades, bidons de combustible brillants,
 * l'helicòpter animat amb focus de llum, el HUD i els controls tàctils.
 */
public class GameRenderer {

    //<editor-fold desc="PROPIETATS">
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tempPath = new Path();
    private final Path shadowPath = new Path();
    private final RectF tempRect = new RectF();
    private final Random shakeRandom = new Random();

    private LinearGradient bgGradient;
    private LinearGradient rockTopGradient;
    private LinearGradient rockBottomGradient;
    private int cachedW;
    private int cachedH;

    // Àrees interactives compartides amb GameView
    private final RectF btnLeft = new RectF();
    private final RectF btnRight = new RectF();
    private final RectF btnUp = new RectF();
    private final RectF btnDown = new RectF();
    private final RectF btnPause = new RectF();

    private final RectF btnMenuPlay = new RectF();
    private final RectF btnMenuSound = new RectF();

    private final RectF btnOverlayPrimary = new RectF();
    private final RectF btnOverlaySecondary = new RectF();
    private final RectF btnOverlayMenu = new RectF();

    private boolean pressLeft;
    private boolean pressRight;
    private boolean pressUp;
    private boolean pressDown;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public GameRenderer() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public RectF getBtnLeft() {
        return btnLeft;
    }

    public RectF getBtnRight() {
        return btnRight;
    }

    public RectF getBtnUp() {
        return btnUp;
    }

    public RectF getBtnDown() {
        return btnDown;
    }

    public RectF getBtnPause() {
        return btnPause;
    }

    public RectF getBtnMenuPlay() {
        return btnMenuPlay;
    }

    public RectF getBtnMenuSound() {
        return btnMenuSound;
    }

    public RectF getBtnOverlayPrimary() {
        return btnOverlayPrimary;
    }

    public RectF getBtnOverlaySecondary() {
        return btnOverlaySecondary;
    }

    public RectF getBtnOverlayMenu() {
        return btnOverlayMenu;
    }

    public void setPressedControls(boolean left, boolean right, boolean up, boolean down) {
        this.pressLeft = left;
        this.pressRight = right;
        this.pressUp = up;
        this.pressDown = down;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Dibuixa un fotograma complet segons l'estat actual del motor de joc.
     */
    public void render(Canvas canvas, GameEngine engine) {
        int w = engine.getWidth();
        int h = engine.getHeight();
        if (w <= 0 || h <= 0 || !engine.isInitialized()) {
            return;
        }

        ensureResources(w, h);

        canvas.save();
        float shake = engine.getShakeIntensity();
        if (shake > 0.5f) {
            float sx = (shakeRandom.nextFloat() * 2f - 1f) * shake;
            float sy = (shakeRandom.nextFloat() * 2f - 1f) * shake;
            canvas.translate(sx, sy);
        }

        drawBackground(canvas, w, h, engine);
        drawParallaxLayer(canvas, w, h, engine.getParallaxFarOffset(), 0.24f, 0.26f,
                Color.rgb(19, 31, 49), 1.0f);
        drawParallaxLayer(canvas, w, h, engine.getParallaxMidOffset(), 0.16f, 0.18f,
                Color.rgb(26, 40, 62), 0.72f);
        drawDust(canvas, engine);

        for (Obstacle obs : engine.getObstacles()) {
            drawObstacle(canvas, obs);
        }

        drawCaveWalls(canvas, w, h, engine);

        for (FuelCan can : engine.getFuelCans()) {
            drawFuelCan(canvas, can);
        }

        Helicopter heli = engine.getHelicopter();
        if (heli != null && !heli.isDestroyed()) {
            drawHelicopter(canvas, heli, engine.getElapsedTime());
        }

        drawParticles(canvas, engine);
        drawFloatingTexts(canvas, engine, h);
        canvas.restore();

        GameState state = engine.getState();
        if (state == GameState.PLAYING || state == GameState.PAUSED) {
            drawLowFuelEdgePulse(canvas, w, h, heli, engine.getElapsedTime());
            drawHud(canvas, w, h, engine);
            if (state == GameState.PLAYING) {
                drawTouchControls(canvas, w, h);
            }
        }

        if (state == GameState.MENU) {
            drawMenuOverlay(canvas, w, h, engine);
        } else if (state == GameState.PAUSED) {
            drawPauseOverlay(canvas, w, h);
        } else if (state == GameState.GAME_OVER && engine.getGameOverDelay() <= 0f) {
            drawGameOverOverlay(canvas, w, h, engine);
        }
    }

    /**
     * Inicialitza gradients i rectangles de botons quan canvien les dimensions.
     */
    private void ensureResources(int w, int h) {
        if (w == cachedW && h == cachedH && bgGradient != null) {
            return;
        }
        cachedW = w;
        cachedH = h;

        bgGradient = new LinearGradient(0f, 0f, 0f, h,
                new int[]{Color.rgb(10, 18, 32), Color.rgb(22, 40, 64), Color.rgb(12, 21, 35)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);

        rockTopGradient = new LinearGradient(0f, 0f, 0f, h * 0.16f,
                Color.rgb(22, 29, 41), Color.rgb(54, 68, 88), Shader.TileMode.CLAMP);

        rockBottomGradient = new LinearGradient(0f, h * 0.84f, 0f, h,
                Color.rgb(54, 68, 88), Color.rgb(20, 27, 38), Shader.TileMode.CLAMP);

        // Posicionament dels botons tàctils
        float btnSize = Math.min(w, h) * 0.155f;
        float marginX = Math.max(btnSize * 0.32f, 28f);
        float marginY = Math.max(btnSize * 0.28f, 24f);
        float gap = btnSize * 0.22f;

        btnLeft.set(marginX, h - marginY - btnSize, marginX + btnSize, h - marginY);
        btnRight.set(btnLeft.right + gap, h - marginY - btnSize, btnLeft.right + gap + btnSize, h - marginY);

        btnDown.set(w - marginX - btnSize, h - marginY - btnSize, w - marginX, h - marginY);
        btnUp.set(btnDown.left, btnDown.top - gap - btnSize, btnDown.right, btnDown.top - gap);

        float pauseSize = h * 0.088f;
        btnPause.set(w - pauseSize - h * 0.03f, h * 0.025f, w - h * 0.03f, h * 0.025f + pauseSize);
    }

    /**
     * Dibuixa el fons profund de la gruta.
     */
    private void drawBackground(Canvas canvas, int w, int h, GameEngine engine) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(bgGradient);
        canvas.drawRect(0f, 0f, w, h, paint);
        paint.setShader(null);

        // Ressalt ambiental central càlid-fred
        float glowX = w * 0.62f;
        float glowY = h * 0.50f + (float) Math.sin(engine.getElapsedTime() * 0.4f) * h * 0.04f;
        paint.setColor(Color.argb(26, 56, 189, 248));
        canvas.drawCircle(glowX, glowY, h * 0.55f, paint);
    }

    /**
     * Dibuixa una capa de siluetes de roca en profunditat parallax.
     */
    private void drawParallaxLayer(Canvas canvas, int w, int h, float offset,
                                   float topRatio, float bottomRatio, int color, float freqScale) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        float period = w * 0.22f / freqScale;
        float start = -(offset % period);

        // Sostre llunyà
        tempPath.reset();
        tempPath.moveTo(-period, 0f);
        for (float x = start - period; x <= w + period * 2f; x += period * 0.5f) {
            int idx = Math.round((x + offset) / (period * 0.5f));
            float wave = (float) Math.abs(Math.sin(idx * 1.7f)) * h * 0.14f;
            tempPath.lineTo(x, h * topRatio * 0.42f + wave);
        }
        tempPath.lineTo(w + period * 2f, 0f);
        tempPath.close();
        canvas.drawPath(tempPath, paint);

        // Terra llunyà
        tempPath.reset();
        tempPath.moveTo(-period, h);
        for (float x = start - period; x <= w + period * 2f; x += period * 0.5f) {
            int idx = Math.round((x + offset) / (period * 0.5f));
            float wave = (float) Math.abs(Math.cos(idx * 1.35f + 0.7f)) * h * 0.14f;
            tempPath.lineTo(x, h - h * bottomRatio * 0.42f - wave);
        }
        tempPath.lineTo(w + period * 2f, h);
        tempPath.close();
        canvas.drawPath(tempPath, paint);
    }

    /**
     * Dibuixa partícules de pols mineral flotant a l'aire de la cova.
     */
    private void drawDust(Canvas canvas, GameEngine engine) {
        paint.setStyle(Paint.Style.FILL);
        float[] dx = engine.getDustX();
        float[] dy = engine.getDustY();
        float[] ds = engine.getDustSize();
        for (int i = 0; i < dx.length; i++) {
            int alpha = (i % 3 == 0) ? 95 : 55;
            paint.setColor(Color.argb(alpha, 186, 230, 253));
            canvas.drawCircle(dx[i], dy[i], ds[i], paint);
        }
    }

    /**
     * Dibuixa el sostre i el terra rocosos continus amb relleu il·luminat.
     */
    private void drawCaveWalls(Canvas canvas, int w, int h, GameEngine engine) {
        float[] ceil = engine.getCeilingProfile();
        float[] floor = engine.getFloorProfile();
        float segW = w / (float) (ceil.length - 3);
        float offset = engine.getTerrainOffset();

        // Sostre
        tempPath.reset();
        tempPath.moveTo(-segW, 0f);
        for (int i = 0; i < ceil.length; i++) {
            tempPath.lineTo(i * segW - offset, ceil[i]);
        }
        tempPath.lineTo(w + segW * 2f, 0f);
        tempPath.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(rockTopGradient);
        canvas.drawPath(tempPath, paint);
        paint.setShader(null);

        // Vora destacada del sostre
        strokePaint.setColor(Color.rgb(94, 117, 146));
        strokePaint.setStrokeWidth(Math.max(3f, h * 0.005f));
        tempPath.reset();
        for (int i = 0; i < ceil.length; i++) {
            float px = i * segW - offset;
            if (i == 0) {
                tempPath.moveTo(px, ceil[i]);
            } else {
                tempPath.lineTo(px, ceil[i]);
            }
        }
        canvas.drawPath(tempPath, strokePaint);

        // Terra
        tempPath.reset();
        tempPath.moveTo(-segW, h);
        for (int i = 0; i < floor.length; i++) {
            tempPath.lineTo(i * segW - offset, h - floor[i]);
        }
        tempPath.lineTo(w + segW * 2f, h);
        tempPath.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(rockBottomGradient);
        canvas.drawPath(tempPath, paint);
        paint.setShader(null);

        // Vora destacada del terra
        tempPath.reset();
        for (int i = 0; i < floor.length; i++) {
            float px = i * segW - offset;
            if (i == 0) {
                tempPath.moveTo(px, h - floor[i]);
            } else {
                tempPath.lineTo(px, h - floor[i]);
            }
        }
        canvas.drawPath(tempPath, strokePaint);
    }

    /**
     * Dibuixa una estalactita o estalagmita amb facetes, ombres i gotes d'aigua.
     */
    private void drawObstacle(Canvas canvas, Obstacle obs) {
        float x = obs.getX();
        float w = obs.getWidth();
        float h = obs.getHeight();
        float baseY = obs.getBaseY();
        float dir = obs.isStalactite() ? 1f : -1f;
        float anchorY = baseY - dir * h * 0.12f; // lleugerament incrustat a la paret
        float tipX = x + w * 0.5f + obs.getTipOffset();
        float tipY = baseY + dir * h;
        float[] lj = obs.getLeftJitter();
        float[] rj = obs.getRightJitter();

        // Contorn complet de la roca
        tempPath.reset();
        tempPath.moveTo(x - w * 0.06f, anchorY);
        for (int i = 1; i <= 4; i++) {
            float t = i / 5f;
            float halfW = (w * 0.50f) * (1f - t * 0.85f) * lj[i - 1];
            float py = baseY + dir * h * t;
            tempPath.lineTo(x + w * 0.5f + obs.getTipOffset() * t - halfW, py);
        }
        tempPath.lineTo(tipX, tipY);
        for (int i = 4; i >= 1; i--) {
            float t = i / 5f;
            float halfW = (w * 0.50f) * (1f - t * 0.85f) * rj[i - 1];
            float py = baseY + dir * h * t;
            tempPath.lineTo(x + w * 0.5f + obs.getTipOffset() * t + halfW, py);
        }
        tempPath.lineTo(x + w * 1.06f, anchorY);
        tempPath.close();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(66, 78, 99));
        canvas.drawPath(tempPath, paint);

        // Faceta dreta enfosquida per donar volum 3D
        shadowPath.reset();
        shadowPath.moveTo(x + w * 0.52f, anchorY);
        shadowPath.lineTo(tipX, tipY);
        for (int i = 4; i >= 1; i--) {
            float t = i / 5f;
            float halfW = (w * 0.50f) * (1f - t * 0.85f) * rj[i - 1];
            float py = baseY + dir * h * t;
            shadowPath.lineTo(x + w * 0.5f + obs.getTipOffset() * t + halfW, py);
        }
        shadowPath.lineTo(x + w * 1.06f, anchorY);
        shadowPath.close();
        paint.setColor(Color.rgb(37, 46, 61));
        canvas.drawPath(shadowPath, paint);

        // Reflex clar en la faceta esquerra
        shadowPath.reset();
        shadowPath.moveTo(x + w * 0.16f, baseY);
        shadowPath.lineTo(tipX, tipY);
        shadowPath.lineTo(x + w * 0.42f, baseY);
        shadowPath.close();
        paint.setColor(Color.argb(60, 148, 178, 214));
        canvas.drawPath(shadowPath, paint);

        // Vora fina de definició
        strokePaint.setColor(Color.rgb(102, 122, 150));
        strokePaint.setStrokeWidth(2.2f);
        canvas.drawPath(tempPath, strokePaint);

        // Gota d'aigua que cau des de la punta de l'estalactita
        if (obs.hasDrip()) {
            float p = obs.getDripProgress();
            float dropY = tipY + p * p * h * 0.9f;
            int alpha = (int) ((1f - p) * 200f);
            paint.setColor(Color.argb(alpha, 125, 211, 252));
            canvas.drawCircle(tipX, dropY, Math.max(2.5f, w * 0.045f), paint);
        }
    }

    /**
     * Dibuixa un bidó de combustible brillant amb halo polsant i símbol de gota.
     */
    private void drawFuelCan(Canvas canvas, FuelCan can) {
        float x = can.getX();
        float y = can.getY();
        float r = can.getRadius();
        float pulse = 0.5f + 0.5f * (float) Math.sin(can.getPhase() * 1.8f);

        // Halo lluminós
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb((int) (45 + pulse * 45), 255, 193, 7));
        canvas.drawCircle(x, y, r * (1.35f + pulse * 0.25f), paint);

        strokePaint.setColor(Color.argb((int) (90 + pulse * 80), 255, 235, 110));
        strokePaint.setStrokeWidth(2.5f);
        canvas.drawCircle(x, y, r * (1.12f + pulse * 0.14f), strokePaint);

        // Cos del bidó
        float bw = r * 1.25f;
        float bh = r * 1.50f;
        tempRect.set(x - bw * 0.5f, y - bh * 0.45f, x + bw * 0.5f, y + bh * 0.55f);
        paint.setColor(Color.rgb(220, 38, 38));
        canvas.drawRoundRect(tempRect, r * 0.24f, r * 0.24f, paint);

        // Tap i nansa superiors
        paint.setColor(Color.rgb(255, 214, 0));
        tempRect.set(x - bw * 0.36f, y - bh * 0.65f, x - bw * 0.05f, y - bh * 0.42f);
        canvas.drawRoundRect(tempRect, r * 0.1f, r * 0.1f, paint);

        strokePaint.setColor(Color.rgb(185, 28, 28));
        strokePaint.setStrokeWidth(r * 0.18f);
        canvas.drawLine(x + bw * 0.08f, y - bh * 0.56f, x + bw * 0.35f, y - bh * 0.56f, strokePaint);

        // Contorn metàl·lic brillant
        tempRect.set(x - bw * 0.5f, y - bh * 0.45f, x + bw * 0.5f, y + bh * 0.55f);
        strokePaint.setColor(Color.rgb(254, 240, 138));
        strokePaint.setStrokeWidth(Math.max(2f, r * 0.08f));
        canvas.drawRoundRect(tempRect, r * 0.24f, r * 0.24f, strokePaint);

        // Icona de gota de combustible al centre
        paint.setColor(Color.rgb(255, 238, 88));
        tempPath.reset();
        tempPath.moveTo(x, y - r * 0.28f);
        tempPath.cubicTo(x + r * 0.34f, y + r * 0.05f, x + r * 0.28f, y + r * 0.40f, x, y + r * 0.40f);
        tempPath.cubicTo(x - r * 0.28f, y + r * 0.40f, x - r * 0.34f, y + r * 0.05f, x, y - r * 0.28f);
        tempPath.close();
        canvas.drawPath(tempPath, paint);
    }

    /**
     * Dibuixa l'helicòpter detallat amb focus de llum, cabina brillant,
     * hèlixs giratòries i alerta visual si queda poc combustible.
     */
    private void drawHelicopter(Canvas canvas, Helicopter heli, float time) {
        float w = heli.getWidth();
        float h = heli.getHeight();
        boolean lowFuel = heli.getFuelRatio() <= 0.25f;
        boolean blinkOn = ((int) (time * 8f) % 2) == 0;

        canvas.save();
        canvas.translate(heli.getX(), heli.getY());
        canvas.rotate(heli.getPitchAngle());

        // Feix de llum davanter per il·luminar la gruta
        tempPath.reset();
        tempPath.moveTo(w * 0.34f, h * 0.02f);
        tempPath.lineTo(w * 2.15f, -h * 0.62f);
        tempPath.lineTo(w * 2.15f, h * 0.85f);
        tempPath.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(38, 255, 238, 150));
        canvas.drawPath(tempPath, paint);

        // Patins d'aterratge
        strokePaint.setColor(Color.rgb(203, 213, 225));
        strokePaint.setStrokeWidth(Math.max(2.5f, h * 0.09f));
        canvas.drawLine(-w * 0.14f, h * 0.30f, -w * 0.14f, h * 0.49f, strokePaint);
        canvas.drawLine(w * 0.14f, h * 0.30f, w * 0.14f, h * 0.49f, strokePaint);
        canvas.drawLine(-w * 0.28f, h * 0.49f, w * 0.32f, h * 0.49f, strokePaint);

        // Cua de l'helicòpter
        paint.setColor(Color.rgb(217, 119, 6));
        tempPath.reset();
        tempPath.moveTo(-w * 0.14f, -h * 0.08f);
        tempPath.lineTo(-w * 0.54f, -h * 0.14f);
        tempPath.lineTo(-w * 0.54f, h * 0.08f);
        tempPath.lineTo(-w * 0.14f, h * 0.16f);
        tempPath.close();
        canvas.drawPath(tempPath, paint);

        // Aleta vertical de cua
        paint.setColor(Color.rgb(245, 158, 11));
        tempPath.reset();
        tempPath.moveTo(-w * 0.49f, -h * 0.14f);
        tempPath.lineTo(-w * 0.59f, -h * 0.36f);
        tempPath.lineTo(-w * 0.43f, -h * 0.32f);
        tempPath.lineTo(-w * 0.40f, -h * 0.08f);
        tempPath.close();
        canvas.drawPath(tempPath, paint);

        // Rotor de cua giratori
        float tailLen = h * 0.28f * (float) Math.cos(heli.getRotorPhase() * 1.4f);
        strokePaint.setColor(Color.rgb(226, 232, 240));
        strokePaint.setStrokeWidth(Math.max(2f, h * 0.06f));
        canvas.drawLine(-w * 0.54f, -h * 0.04f - tailLen, -w * 0.54f, -h * 0.04f + tailLen, strokePaint);

        // Fusellatge principal
        tempRect.set(-w * 0.23f, -h * 0.30f, w * 0.39f, h * 0.34f);
        paint.setColor(lowFuel && blinkOn ? Color.rgb(239, 68, 68) : Color.rgb(255, 179, 0));
        canvas.drawRoundRect(tempRect, h * 0.32f, h * 0.32f, paint);

        // Franja vermella lateral
        paint.setColor(Color.rgb(220, 38, 38));
        tempRect.set(-w * 0.22f, h * 0.06f, w * 0.37f, h * 0.18f);
        canvas.drawRect(tempRect, paint);

        // Cabina de vidre blau
        paint.setColor(Color.rgb(56, 189, 248));
        tempPath.reset();
        tempPath.moveTo(w * 0.05f, -h * 0.25f);
        tempPath.quadTo(w * 0.34f, -h * 0.24f, w * 0.36f, h * 0.05f);
        tempPath.lineTo(w * 0.05f, h * 0.05f);
        tempPath.close();
        canvas.drawPath(tempPath, paint);

        // Reflex brillant de la cabina
        paint.setColor(Color.argb(185, 224, 242, 254));
        tempPath.reset();
        tempPath.moveTo(w * 0.10f, -h * 0.19f);
        tempPath.quadTo(w * 0.25f, -h * 0.18f, w * 0.27f, -h * 0.04f);
        tempPath.lineTo(w * 0.10f, -h * 0.04f);
        tempPath.close();
        canvas.drawPath(tempPath, paint);

        // Llum indicadora superior
        paint.setColor(lowFuel && blinkOn ? Color.rgb(255, 60, 60) : Color.rgb(74, 222, 128));
        canvas.drawCircle(-w * 0.05f, -h * 0.30f, h * 0.06f, paint);

        // Eix del rotor principal
        paint.setColor(Color.rgb(148, 163, 184));
        tempRect.set(-w * 0.025f, -h * 0.50f, w * 0.045f, -h * 0.28f);
        canvas.drawRect(tempRect, paint);

        // Disc difuminat del rotor principal en gir
        paint.setColor(Color.argb(70, 241, 245, 249));
        tempRect.set(-w * 0.56f, -h * 0.55f, w * 0.58f, -h * 0.45f);
        canvas.drawOval(tempRect, paint);

        // Pales del rotor principal
        float bladeSpan = w * 0.56f * (0.35f + 0.65f * Math.abs((float) Math.sin(heli.getRotorPhase())));
        strokePaint.setColor(Color.rgb(248, 250, 252));
        strokePaint.setStrokeWidth(Math.max(2.5f, h * 0.08f));
        canvas.drawLine(w * 0.01f - bladeSpan, -h * 0.50f, w * 0.01f + bladeSpan, -h * 0.50f, strokePaint);

        canvas.restore();
    }

    /**
     * Dibuixa les partícules actives (fum, flama, guspires i explosió).
     */
    private void drawParticles(Canvas canvas, GameEngine engine) {
        paint.setStyle(Paint.Style.FILL);
        for (Particle p : engine.getParticles()) {
            int alpha = (int) (p.getAlphaRatio() * 255f);
            int c = p.getColor();
            paint.setColor(Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c)));
            canvas.drawCircle(p.getX(), p.getY(), p.getRadius() * (0.4f + 0.6f * p.getAlphaRatio()), paint);
        }
    }

    /**
     * Dibuixa els textos flotants temporals de puntuació i combustible.
     */
    private void drawFloatingTexts(Canvas canvas, GameEngine engine, int h) {
        textPaint.setTextSize(h * 0.042f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        for (FloatingText ft : engine.getFloatingTexts()) {
            int alpha = (int) (ft.getAlphaRatio() * 255f);
            int c = ft.getColor();
            textPaint.setColor(Color.argb(alpha, 0, 0, 0));
            canvas.drawText(ft.getText(), ft.getX() + 2f, ft.getY() + 2f, textPaint);
            textPaint.setColor(Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c)));
            canvas.drawText(ft.getText(), ft.getX(), ft.getY(), textPaint);
        }
    }

    /**
     * Efecte visual vermell suau a les vores quan queda poc combustible.
     */
    private void drawLowFuelEdgePulse(Canvas canvas, int w, int h, Helicopter heli, float time) {
        if (heli == null || heli.getFuelRatio() > 0.25f) {
            return;
        }
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 9f);
        strokePaint.setColor(Color.argb((int) (45 + pulse * 100), 239, 68, 68));
        strokePaint.setStrokeWidth(Math.max(10f, h * 0.03f));
        canvas.drawRect(0f, 0f, w, h, strokePaint);
    }

    /**
     * Dibuixa el marcador superior: barra de combustible, puntuació, velocitat, rècord i pausa.
     */
    private void drawHud(Canvas canvas, int w, int h, GameEngine engine) {
        float barH = h * 0.056f;
        float topY = h * 0.035f;
        float barX = h * 0.04f;
        float barW = w * 0.25f;

        // Etiqueta de combustible + fons de la barra
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(175, 10, 18, 30));
        tempRect.set(barX, topY, barX + barW, topY + barH);
        canvas.drawRoundRect(tempRect, barH * 0.45f, barH * 0.45f, paint);

        float ratio = engine.getHelicopter().getFuelRatio();
        int fuelColor;
        if (ratio > 0.5f) {
            fuelColor = Color.rgb(34, 197, 94);
        } else if (ratio > 0.25f) {
            fuelColor = Color.rgb(250, 204, 21);
        } else {
            fuelColor = Color.rgb(239, 68, 68);
        }

        if (ratio > 0.01f) {
            float pad = barH * 0.14f;
            float fillW = (barW - pad * 2f) * ratio;
            tempRect.set(barX + pad, topY + pad, barX + pad + fillW, topY + barH - pad);
            paint.setColor(fuelColor);
            canvas.drawRoundRect(tempRect, barH * 0.35f, barH * 0.35f, paint);
        }

        strokePaint.setColor(Color.argb(180, 148, 163, 184));
        strokePaint.setStrokeWidth(2.2f);
        tempRect.set(barX, topY, barX + barW, topY + barH);
        canvas.drawRoundRect(tempRect, barH * 0.45f, barH * 0.45f, strokePaint);

        int pct = Math.round(ratio * 100f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(barH * 0.56f);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("FUEL " + pct + "%", barX + barW * 0.5f, topY + barH * 0.70f, textPaint);

        // Puntuació i multiplicador de velocitat al centre
        textPaint.setTextSize(h * 0.056f);
        textPaint.setColor(Color.rgb(255, 224, 92));
        String scoreText = String.valueOf(engine.getScore());
        canvas.drawText(scoreText, w * 0.5f, topY + barH * 0.85f, textPaint);

        textPaint.setTextSize(h * 0.028f);
        textPaint.setColor(Color.rgb(186, 230, 253));
        String speedLabel = String.format(Locale.US, "VEL x%.1f", engine.getSpeedMultiplier());
        canvas.drawText(speedLabel, w * 0.5f, topY + barH + h * 0.032f, textPaint);

        // Rècord a la dreta (abans del botó de pausa)
        textPaint.setTextAlign(Paint.Align.RIGHT);
        textPaint.setTextSize(h * 0.034f);
        textPaint.setColor(Color.rgb(203, 213, 225));
        canvas.drawText("RÈCORD: " + engine.getHighScore(), btnPause.left - h * 0.03f, topY + barH * 0.72f, textPaint);

        // Botó de pausa
        paint.setColor(Color.argb(170, 15, 23, 42));
        canvas.drawCircle(btnPause.centerX(), btnPause.centerY(), btnPause.width() * 0.5f, paint);
        strokePaint.setColor(Color.argb(180, 226, 232, 240));
        strokePaint.setStrokeWidth(2.4f);
        canvas.drawCircle(btnPause.centerX(), btnPause.centerY(), btnPause.width() * 0.5f, strokePaint);

        float pw = btnPause.width() * 0.14f;
        float ph = btnPause.height() * 0.44f;
        paint.setColor(Color.WHITE);
        canvas.drawRoundRect(btnPause.centerX() - pw * 1.4f, btnPause.centerY() - ph * 0.5f,
                btnPause.centerX() - pw * 0.4f, btnPause.centerY() + ph * 0.5f, 4f, 4f, paint);
        canvas.drawRoundRect(btnPause.centerX() + pw * 0.4f, btnPause.centerY() - ph * 0.5f,
                btnPause.centerX() + pw * 1.4f, btnPause.centerY() + ph * 0.5f, 4f, 4f, paint);
    }

    /**
     * Dibuixa els botons tàctils semitransparents (esquerra/dreta i amunt/avall).
     */
    private void drawTouchControls(Canvas canvas, int w, int h) {
        drawDirectionButton(canvas, btnLeft, 180f, pressLeft, Color.rgb(56, 189, 248));
        drawDirectionButton(canvas, btnRight, 0f, pressRight, Color.rgb(56, 189, 248));
        drawDirectionButton(canvas, btnUp, -90f, pressUp, Color.rgb(255, 193, 7));
        drawDirectionButton(canvas, btnDown, 90f, pressDown, Color.rgb(248, 113, 113));
    }

    /**
     * Dibuixa un botó circular amb fletxa vectorial orientada.
     */
    private void drawDirectionButton(Canvas canvas, RectF rect, float angleDeg, boolean pressed, int accent) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        float r = rect.width() * 0.5f;

        paint.setStyle(Paint.Style.FILL);
        if (pressed) {
            paint.setColor(Color.argb(145, Color.red(accent), Color.green(accent), Color.blue(accent)));
        } else {
            paint.setColor(Color.argb(72, 15, 23, 42));
        }
        canvas.drawCircle(cx, cy, r, paint);

        strokePaint.setColor(pressed ? Color.WHITE : Color.argb(145, 226, 232, 240));
        strokePaint.setStrokeWidth(pressed ? 4.2f : 2.8f);
        canvas.drawCircle(cx, cy, r, strokePaint);

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(angleDeg);
        float a = r * 0.36f;
        tempPath.reset();
        tempPath.moveTo(a, 0f);
        tempPath.lineTo(-a * 0.65f, -a * 0.72f);
        tempPath.lineTo(-a * 0.65f, a * 0.72f);
        tempPath.close();
        paint.setColor(pressed ? Color.WHITE : Color.argb(215, 241, 245, 249));
        canvas.drawPath(tempPath, paint);
        canvas.restore();
    }

    /**
     * Dibuixa la pantalla principal d'inici sobre el fons animat de la cova.
     */
    private void drawMenuOverlay(Canvas canvas, int w, int h, GameEngine engine) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(95, 6, 11, 20));
        canvas.drawRect(0f, 0f, w, h, paint);

        // Títol principal
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(h * 0.145f);
        textPaint.setColor(Color.argb(160, 0, 0, 0));
        canvas.drawText("CAVE RUNNER", w * 0.5f + 5f, h * 0.29f + 5f, textPaint);
        textPaint.setColor(Color.rgb(255, 196, 0));
        canvas.drawText("CAVE RUNNER", w * 0.5f, h * 0.29f, textPaint);

        // Subtítol
        textPaint.setTextSize(h * 0.042f);
        textPaint.setColor(Color.rgb(186, 230, 253));
        canvas.drawText("Esquiva la gruta i recull combustible", w * 0.5f, h * 0.37f, textPaint);

        // Rècord actual
        textPaint.setTextSize(h * 0.040f);
        textPaint.setColor(Color.rgb(254, 240, 138));
        canvas.drawText("RÈCORD ACTUAL: " + engine.getHighScore(), w * 0.5f, h * 0.45f, textPaint);

        // Botó JUGAR
        float bw = Math.min(w * 0.32f, h * 0.62f);
        float bh = h * 0.125f;
        btnMenuPlay.set(w * 0.5f - bw * 0.5f, h * 0.53f, w * 0.5f + bw * 0.5f, h * 0.53f + bh);
        drawActionButton(canvas, btnMenuPlay, "JUGAR", Color.rgb(245, 158, 11), Color.rgb(20, 20, 20));

        // Botó SO
        float sw = bw * 0.72f;
        float sh = h * 0.088f;
        btnMenuSound.set(w * 0.5f - sw * 0.5f, btnMenuPlay.bottom + h * 0.04f,
                w * 0.5f + sw * 0.5f, btnMenuPlay.bottom + h * 0.04f + sh);
        String soundLabel = engine.getSoundManager().isEnabled() ? "SO: ACTIVAT" : "SO: DESACTIVAT";
        int soundBg = engine.getSoundManager().isEnabled()
                ? Color.rgb(30, 64, 96) : Color.rgb(51, 65, 85);
        drawActionButton(canvas, btnMenuSound, soundLabel, soundBg, Color.WHITE);

        // Peu amb guia de controls
        textPaint.setTextSize(h * 0.032f);
        textPaint.setColor(Color.argb(215, 226, 232, 240));
        canvas.drawText("Esquerra: avançar / retrocedir  |  Dreta: pujar / baixar",
                w * 0.5f, h * 0.91f, textPaint);
    }

    /**
     * Dibuixa el panell superposat de pausa.
     */
    private void drawPauseOverlay(Canvas canvas, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(155, 6, 11, 20));
        canvas.drawRect(0f, 0f, w, h, paint);

        float cardW = Math.min(w * 0.46f, h * 0.85f);
        float cardH = h * 0.66f;
        tempRect.set(w * 0.5f - cardW * 0.5f, h * 0.5f - cardH * 0.5f,
                w * 0.5f + cardW * 0.5f, h * 0.5f + cardH * 0.5f);
        drawCard(canvas, tempRect);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(h * 0.088f);
        textPaint.setColor(Color.rgb(255, 214, 0));
        canvas.drawText("PAUSA", w * 0.5f, tempRect.top + cardH * 0.24f, textPaint);

        float bw = cardW * 0.72f;
        float bh = cardH * 0.165f;
        float gap = cardH * 0.06f;
        float startY = tempRect.top + cardH * 0.34f;

        btnOverlayPrimary.set(w * 0.5f - bw * 0.5f, startY, w * 0.5f + bw * 0.5f, startY + bh);
        btnOverlaySecondary.set(w * 0.5f - bw * 0.5f, btnOverlayPrimary.bottom + gap,
                w * 0.5f + bw * 0.5f, btnOverlayPrimary.bottom + gap + bh);
        btnOverlayMenu.set(w * 0.5f - bw * 0.5f, btnOverlaySecondary.bottom + gap,
                w * 0.5f + bw * 0.5f, btnOverlaySecondary.bottom + gap + bh);

        drawActionButton(canvas, btnOverlayPrimary, "CONTINUAR", Color.rgb(34, 197, 94), Color.rgb(15, 23, 42));
        drawActionButton(canvas, btnOverlaySecondary, "REINICIAR", Color.rgb(245, 158, 11), Color.rgb(15, 23, 42));
        drawActionButton(canvas, btnOverlayMenu, "MENÚ", Color.rgb(51, 65, 85), Color.WHITE);
    }

    /**
     * Dibuixa el panell final de Game Over amb motiu, puntuació i rècord.
     */
    private void drawGameOverOverlay(Canvas canvas, int w, int h, GameEngine engine) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(170, 8, 12, 22));
        canvas.drawRect(0f, 0f, w, h, paint);

        float cardW = Math.min(w * 0.56f, h * 1.05f);
        float cardH = h * 0.74f;
        tempRect.set(w * 0.5f - cardW * 0.5f, h * 0.5f - cardH * 0.5f,
                w * 0.5f + cardW * 0.5f, h * 0.5f + cardH * 0.5f);
        drawCard(canvas, tempRect);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(h * 0.088f);
        textPaint.setColor(Color.rgb(248, 113, 113));
        canvas.drawText("GAME OVER", w * 0.5f, tempRect.top + cardH * 0.21f, textPaint);

        textPaint.setTextSize(h * 0.039f);
        textPaint.setColor(Color.rgb(226, 232, 240));
        canvas.drawText(engine.getGameOverReason(), w * 0.5f, tempRect.top + cardH * 0.31f, textPaint);

        textPaint.setTextSize(h * 0.056f);
        textPaint.setColor(Color.rgb(255, 224, 92));
        canvas.drawText("PUNTUACIÓ: " + engine.getScore(), w * 0.5f, tempRect.top + cardH * 0.44f, textPaint);

        textPaint.setTextSize(h * 0.038f);
        textPaint.setColor(engine.isNewRecord() ? Color.rgb(74, 222, 128) : Color.rgb(186, 230, 253));
        String recText = engine.isNewRecord()
                ? "NOU RÈCORD! " + engine.getHighScore() + "  |  BIDONS: " + engine.getFuelCollected()
                : "RÈCORD: " + engine.getHighScore() + "  |  BIDONS: " + engine.getFuelCollected();
        canvas.drawText(recText, w * 0.5f, tempRect.top + cardH * 0.54f, textPaint);

        float bw = cardW * 0.38f;
        float bh = cardH * 0.16f;
        float gap = cardW * 0.06f;
        float btnY = tempRect.bottom - bh - cardH * 0.11f;

        btnOverlayPrimary.set(w * 0.5f - bw - gap * 0.5f, btnY, w * 0.5f - gap * 0.5f, btnY + bh);
        btnOverlayMenu.set(w * 0.5f + gap * 0.5f, btnY, w * 0.5f + bw + gap * 0.5f, btnY + bh);
        btnOverlaySecondary.setEmpty();

        drawActionButton(canvas, btnOverlayPrimary, "REINICIAR", Color.rgb(245, 158, 11), Color.rgb(15, 23, 42));
        drawActionButton(canvas, btnOverlayMenu, "MENÚ", Color.rgb(51, 65, 85), Color.WHITE);
    }

    /**
     * Dibuixa una targeta arrodonida per als panells de pausa i final.
     */
    private void drawCard(Canvas canvas, RectF rect) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(235, 15, 23, 42));
        canvas.drawRoundRect(rect, 32f, 32f, paint);

        strokePaint.setColor(Color.rgb(71, 85, 105));
        strokePaint.setStrokeWidth(4f);
        canvas.drawRoundRect(rect, 32f, 32f, strokePaint);
    }

    /**
     * Dibuixa un botó d'acció arrodonit amb text centrat.
     */
    private void drawActionButton(Canvas canvas, RectF rect, String label, int bgColor, int fgColor) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRoundRect(rect, rect.height() * 0.38f, rect.height() * 0.38f, paint);

        strokePaint.setColor(Color.argb(140, 255, 255, 255));
        strokePaint.setStrokeWidth(2.6f);
        canvas.drawRoundRect(rect, rect.height() * 0.38f, rect.height() * 0.38f, strokePaint);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(rect.height() * 0.44f);
        textPaint.setColor(fgColor);
        float textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f;
        canvas.drawText(label, rect.centerX(), textY, textPaint);
    }
    //</editor-fold>
}
