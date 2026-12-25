package vicent.bellver.caverunnerandroid;

import android.graphics.RectF;

/**
 * Representa un bidó de combustible col·leccionable dins de la gruta.
 */
public class FuelCan {

    //<editor-fold desc="PROPIETATS">
    private float x;
    private float baseY;
    private float y;
    private final float radius;
    private float phase;
    private boolean collected;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public FuelCan(float x, float y, float radius, float initialPhase) {
        this.x = x;
        this.baseY = y;
        this.y = y;
        this.radius = radius;
        this.phase = initialPhase;
        this.collected = false;
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getRadius() {
        return radius;
    }

    public float getPhase() {
        return phase;
    }

    public boolean isCollected() {
        return collected;
    }

    public void setCollected(boolean collected) {
        this.collected = collected;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Desplaça el bidó amb l'escenari i aplica una lleugera flotació vertical.
     */
    public void update(float dt, float scrollSpeed) {
        x -= scrollSpeed * dt;
        phase += dt * 4.2f;
        y = baseY + (float) Math.sin(phase) * (radius * 0.25f);
    }

    /**
     * Indica si el bidó ja ha sortit de la pantalla o ha estat recollit.
     */
    public boolean isRemovable() {
        return collected || x + radius < -40f;
    }

    /**
     * Comprova si la caixa de l'helicòpter toca el bidó de combustible.
     */
    public boolean collidesWith(RectF rect) {
        if (collected) {
            return false;
        }
        float pickRadius = radius * 1.25f;
        float closestX = Math.max(rect.left, Math.min(x, rect.right));
        float closestY = Math.max(rect.top, Math.min(y, rect.bottom));
        float dx = x - closestX;
        float dy = y - closestY;
        return (dx * dx + dy * dy) <= (pickRadius * pickRadius);
    }
    //</editor-fold>
}
