package vicent.bellver.caverunnerandroid;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Proves unitàries bàsiques de la física de vol i gestió de combustible de l'helicòpter.
 */
public class HelicopterTest {

    //<editor-fold desc="PROPIETATS">
    private static final float SCREEN_H = 1000f;
    private static final float MIN_X = 60f;
    private static final float MAX_X = 500f;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public HelicopterTest() {
        super();
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    @Test
    public void gravityAlwaysPullsDown() {
        Helicopter heli = new Helicopter(200f, 400f, 120f, 56f);
        float initialY = heli.getY();
        heli.update(0.2f, MIN_X, MAX_X, SCREEN_H);
        assertTrue("La gravetat ha de fer caure l'helicòpter", heli.getY() > initialY);
    }

    @Test
    public void horizontalPositionIsClampedToHalfScreen() {
        Helicopter heli = new Helicopter(480f, 400f, 120f, 56f);
        heli.setMovingRight(true);
        for (int i = 0; i < 20; i++) {
            heli.update(0.05f, MIN_X, MAX_X, SCREEN_H);
        }
        assertTrue("No pot superar la meitat de la pantalla", heli.getX() <= MAX_X);

        heli.setMovingRight(false);
        heli.setMovingLeft(true);
        for (int i = 0; i < 40; i++) {
            heli.update(0.05f, MIN_X, MAX_X, SCREEN_H);
        }
        assertTrue("No pot eixir pel marge esquerre", heli.getX() >= MIN_X);
    }

    @Test
    public void fuelClampsBetweenZeroAndMax() {
        Helicopter heli = new Helicopter(200f, 400f, 120f, 56f);
        heli.consumeFuel(200f);
        assertEquals(0f, heli.getFuel(), 0.001f);
        heli.addFuel(500f);
        assertEquals(Helicopter.MAX_FUEL, heli.getFuel(), 0.001f);
    }
    //</editor-fold>
}
