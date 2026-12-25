package vicent.bellver.caverunnerandroid;

/**
 * Partícula visual per a fum de rotor, guspires de combustible i explosions.
 */
public class Particle {

    //<editor-fold desc="PROPIETATS">
    private float x;
    private float y;
    private float vx;
    private float vy;
    private float radius;
    private float life;
    private float maxLife;
    private int color;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public Particle(float x, float y, float vx, float vy, float radius, float maxLife, int color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.radius = radius;
        this.life = maxLife;
        this.maxLife = maxLife;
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

    public float getRadius() {
        return radius;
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
     * Actualitza la posició i el temps de vida de la partícula.
     */
    public void update(float dt) {
        x += vx * dt;
        y += vy * dt;
        life -= dt;
        vx *= Math.max(0f, 1f - dt * 1.4f);
        vy *= Math.max(0f, 1f - dt * 1.4f);
    }

    /**
     * Indica si la partícula ha acabat el seu cicle de vida.
     */
    public boolean isDead() {
        return life <= 0f;
    }
    //</editor-fold>
}
