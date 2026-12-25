package vicent.bellver.caverunnerandroid;

import android.graphics.RectF;

/**
 * Representa l'helicòpter controlat pel jugador amb física de gravetat,
 * impuls vertical, moviment horitzontal limitat i gestió del combustible.
 */
public class Helicopter {

    //<editor-fold desc="PROPIETATS">
    public static final float MAX_FUEL = 100f;

    private float x;
    private float y;
    private float vx;
    private float vy;
    private float width;
    private float height;
    private float pitchAngle;
    private float rotorPhase;
    private float fuel;
    private boolean climbing;
    private boolean descending;
    private boolean movingLeft;
    private boolean movingRight;
    private boolean destroyed;
    private final RectF hitbox = new RectF();
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public Helicopter(float startX, float startY, float width, float height) {
        this.x = startX;
        this.y = startY;
        this.width = width;
        this.height = height;
        this.fuel = MAX_FUEL;
        updateHitbox();
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public float getX() {
        return x;
    }

    public void setX(float x) {
        this.x = x;
        updateHitbox();
    }

    public float getY() {
        return y;
    }

    public void setY(float y) {
        this.y = y;
        updateHitbox();
    }

    public float getVx() {
        return vx;
    }

    public void setVx(float vx) {
        this.vx = vx;
    }

    public float getVy() {
        return vy;
    }

    public void setVy(float vy) {
        this.vy = vy;
    }

    public float getWidth() {
        return width;
    }

    public void setWidth(float width) {
        this.width = width;
        updateHitbox();
    }

    public float getHeight() {
        return height;
    }

    public void setHeight(float height) {
        this.height = height;
        updateHitbox();
    }

    public float getPitchAngle() {
        return pitchAngle;
    }

    public float getRotorPhase() {
        return rotorPhase;
    }

    public float getFuel() {
        return fuel;
    }

    public void setFuel(float fuel) {
        this.fuel = Math.max(0f, Math.min(MAX_FUEL, fuel));
    }

    public boolean isClimbing() {
        return climbing;
    }

    public void setClimbing(boolean climbing) {
        this.climbing = climbing;
    }

    public boolean isDescending() {
        return descending;
    }

    public void setDescending(boolean descending) {
        this.descending = descending;
    }

    public boolean isMovingLeft() {
        return movingLeft;
    }

    public void setMovingLeft(boolean movingLeft) {
        this.movingLeft = movingLeft;
    }

    public boolean isMovingRight() {
        return movingRight;
    }

    public void setMovingRight(boolean movingRight) {
        this.movingRight = movingRight;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    public void setDestroyed(boolean destroyed) {
        this.destroyed = destroyed;
    }

    public RectF getHitbox() {
        return hitbox;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Reinicia la posició, velocitat, combustible i estat de l'helicòpter.
     */
    public void reset(float startX, float startY, float width, float height) {
        this.x = startX;
        this.y = startY;
        this.vx = 0f;
        this.vy = 0f;
        this.width = width;
        this.height = height;
        this.pitchAngle = 0f;
        this.rotorPhase = 0f;
        this.fuel = MAX_FUEL;
        this.climbing = false;
        this.descending = false;
        this.movingLeft = false;
        this.movingRight = false;
        this.destroyed = false;
        updateHitbox();
    }

    /**
     * Actualitza la física de vol aplicant sempre una gravetat suau cap avall
     * i permetent desplaçament vertical i horitzontal limitat a mitja pantalla.
     */
    public void update(float dt, float minX, float maxX, float screenHeight) {
        rotorPhase += dt * (climbing ? 42f : 28f);

        float gravity = screenHeight * 0.48f;
        float climbAccel = screenHeight * 1.45f;
        float diveAccel = screenHeight * 0.85f;
        float maxFallSpeed = screenHeight * 0.38f;
        float maxClimbSpeed = screenHeight * 0.56f;
        float maxDiveSpeed = screenHeight * 0.65f;

        if (climbing) {
            vy -= climbAccel * dt;
            if (vy < -maxClimbSpeed) {
                vy = -maxClimbSpeed;
            }
        } else if (descending) {
            vy += (gravity + diveAccel) * dt;
            if (vy > maxDiveSpeed) {
                vy = maxDiveSpeed;
            }
        } else {
            // Gravetat constant: l'helicòpter sempre cau poc a poc
            vy += gravity * dt;
            if (vy > maxFallSpeed) {
                vy = maxFallSpeed;
            }
        }

        // Suavitzat vertical si es deixa de pujar
        if (!climbing && !descending && vy < 0f) {
            vy *= Math.max(0f, 1f - dt * 2.5f);
        }

        float moveSpeed = screenHeight * 0.62f;
        float targetVx = 0f;
        if (movingLeft && !movingRight) {
            targetVx = -moveSpeed;
        } else if (movingRight && !movingLeft) {
            targetVx = moveSpeed;
        }
        vx += (targetVx - vx) * Math.min(1f, dt * 12f);

        x += vx * dt;
        y += vy * dt;

        // Limitar el moviment horitzontal fins a mitja pantalla
        if (x < minX) {
            x = minX;
            if (vx < 0f) {
                vx = 0f;
            }
        } else if (x > maxX) {
            x = maxX;
            if (vx > 0f) {
                vx = 0f;
            }
        }

        // Inclinació visual proporcional al moviment
        float targetPitch = (vx / Math.max(1f, moveSpeed)) * 10f
                + (vy / Math.max(1f, maxClimbSpeed)) * 9f;
        targetPitch = Math.max(-18f, Math.min(18f, targetPitch));
        pitchAngle += (targetPitch - pitchAngle) * Math.min(1f, dt * 10f);

        updateHitbox();
    }

    /**
     * Animació suau de planeig al menú principal.
     */
    public void updateHover(float dt, float baseY, float time) {
        rotorPhase += dt * 30f;
        y = baseY + (float) Math.sin(time * 2.6f) * (height * 0.35f);
        pitchAngle = (float) Math.cos(time * 2.6f) * 3.5f;
        climbing = true;
        updateHitbox();
    }

    /**
     * Afegeix combustible fins al màxim permés.
     */
    public void addFuel(float amount) {
        fuel = Math.min(MAX_FUEL, fuel + amount);
    }

    /**
     * Consumeix combustible segons el temps transcorregut.
     */
    public void consumeFuel(float amount) {
        fuel = Math.max(0f, fuel - amount);
    }

    /**
     * Retorna la proporció de combustible restant entre 0 i 1.
     */
    public float getFuelRatio() {
        return fuel / MAX_FUEL;
    }

    /**
     * Calcula una caixa de col·lisió lleugerament més justa que el dibuix complet.
     */
    private void updateHitbox() {
        float halfW = width * 0.34f;
        float halfH = height * 0.32f;
        hitbox.set(x - halfW, y - halfH, x + halfW, y + halfH);
    }
    //</editor-fold>
}
