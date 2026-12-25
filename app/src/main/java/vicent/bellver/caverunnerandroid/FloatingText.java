package vicent.bellver.caverunnerandroid;

/**
 * Text flotant temporal per mostrar bonificacions (+50, +FUEL, etc.).
 */
public class FloatingText {

    //<editor-fold desc="PROPIETATS">
    private float x;
    private float y;
    private final float vy;
    private float life;
    private final float maxLife;
    private final String text;
    private final int color;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public FloatingText(float x, float y, float vy, float maxLife, String text, int color) {
        this.x = x;
        this.y = y;
        this.vy = vy;
        this.life = maxLife;
        this.maxLife = maxLife;
        this.text = text;
        this.color = color;
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public String getText() {
        return text;
    }

    public int getColor() {
        return color;
    }

    public float getAlphaRatio() {
        return Math.max(0f, Math.min(1f, life / Math.max(0.001f, maxLife)));
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Fa pujar el text i redueix el seu temps de vida restant.
     */
    public void update(float dt) {
        y += vy * dt;
        life -= dt;
    }

    /**
     * Indica si el text flotant ja ha de desaparéixer.
     */
    public boolean isDead() {
        return life <= 0f;
    }
    //</editor-fold>
}
