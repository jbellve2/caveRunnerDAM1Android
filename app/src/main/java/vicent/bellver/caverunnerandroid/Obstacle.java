package vicent.bellver.caverunnerandroid;

import android.graphics.RectF;

import java.util.Random;

/**
 * Representa una estalactita (sostre) o estalagmita (terra) de la gruta.
 * Manté un perfil poligonal irregular i una detecció de col·lisions ajustada
 * a la forma cònica de la roca.
 */
public class Obstacle {

    //<editor-fold desc="PROPIETATS">
    private final boolean stalactite;
    private float x;
    private final float baseY;
    private final float width;
    private final float height;
    private final float[] leftJitter;
    private final float[] rightJitter;
    private final float tipOffset;
    private boolean passed;
    private float dripProgress;
    private float dripSpeed;
    private final boolean hasDrip;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public Obstacle(boolean stalactite, float x, float baseY, float width, float height, Random random) {
        this.stalactite = stalactite;
        this.x = x;
        this.baseY = baseY;
        this.width = width;
        this.height = height;
        this.leftJitter = new float[4];
        this.rightJitter = new float[4];
        for (int i = 0; i < 4; i++) {
            this.leftJitter[i] = 0.80f + random.nextFloat() * 0.35f;
            this.rightJitter[i] = 0.80f + random.nextFloat() * 0.35f;
        }
        this.tipOffset = (random.nextFloat() - 0.5f) * width * 0.16f;
        this.hasDrip = stalactite && random.nextFloat() < 0.45f;
        this.dripProgress = random.nextFloat();
        this.dripSpeed = 0.55f + random.nextFloat() * 0.45f;
        this.passed = false;
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public boolean isStalactite() {
        return stalactite;
    }

    public float getX() {
        return x;
    }

    public void setX(float x) {
        this.x = x;
    }

    public float getBaseY() {
        return baseY;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public float[] getLeftJitter() {
        return leftJitter;
    }

    public float[] getRightJitter() {
        return rightJitter;
    }

    public float getTipOffset() {
        return tipOffset;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public boolean hasDrip() {
        return hasDrip;
    }

    public float getDripProgress() {
        return dripProgress;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Desplaça la formació cap a l'esquerra i anima les gotes d'aigua.
     */
    public void update(float dt, float scrollSpeed) {
        x -= scrollSpeed * dt;
        if (hasDrip) {
            dripProgress += dt * dripSpeed;
            if (dripProgress >= 1f) {
                dripProgress -= 1f;
            }
        }
    }

    /**
     * Indica si l'obstacle ja ha sortit completament per l'esquerra.
     */
    public boolean isOffScreen() {
        return x + width < -60f;
    }

    /**
     * Comprova si la caixa de l'helicòpter xoca amb la silueta cònica de la roca.
     */
    public boolean collidesWith(RectF rect) {
        float centerX = x + width * 0.5f;
        if (rect.right < x || rect.left > x + width) {
            return false;
        }

        if (stalactite) {
            float tipY = baseY + height;
            if (rect.top >= tipY) {
                return false;
            }
            float sampleY = Math.max(baseY, Math.min(tipY, rect.top + rect.height() * 0.25f));
            float t = (sampleY - baseY) / Math.max(1f, height); // 0 base, 1 punta
            float halfW = (width * 0.48f) * (1f - t * 0.86f);
            float localCenter = centerX + tipOffset * t;
            return rect.right > localCenter - halfW && rect.left < localCenter + halfW;
        } else {
            float tipY = baseY - height;
            if (rect.bottom <= tipY) {
                return false;
            }
            float sampleY = Math.max(tipY, Math.min(baseY, rect.bottom - rect.height() * 0.25f));
            float t = (baseY - sampleY) / Math.max(1f, height); // 0 base, 1 punta
            float halfW = (width * 0.48f) * (1f - t * 0.86f);
            float localCenter = centerX + tipOffset * t;
            return rect.right > localCenter - halfW && rect.left < localCenter + halfW;
        }
    }
    //</editor-fold>
}
