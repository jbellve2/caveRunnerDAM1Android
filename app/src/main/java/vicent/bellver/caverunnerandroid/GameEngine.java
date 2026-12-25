package vicent.bellver.caverunnerandroid;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.RectF;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Motor lògic de Cave Runner. Gestiona la física de vol, generació procedural
 * de la gruta, estalactites, estalagmites, grups de combustible, col·lisions,
 * partícules, puntuació i rècord persistent.
 */
public class GameEngine {

    //<editor-fold desc="PROPIETATS">
    private static final String PREFS_NAME = "cave_runner_prefs";
    private static final String KEY_HIGH_SCORE = "high_score";

    private static final int TERRAIN_POINTS = 28;
    private static final int DUST_COUNT = 26;

    private final SharedPreferences prefs;
    private final SoundManager soundManager;
    private final Random random;

    private int width;
    private int height;
    private boolean initialized;

    private GameState state;
    private Helicopter helicopter;

    private final List<Obstacle> obstacles;
    private final List<FuelCan> fuelCans;
    private final List<Particle> particles;
    private final List<FloatingText> floatingTexts;

    private final float[] ceilingProfile;
    private final float[] floorProfile;
    private float terrainOffset;
    private float parallaxFarOffset;
    private float parallaxMidOffset;

    private final float[] dustX;
    private final float[] dustY;
    private final float[] dustSpeed;
    private final float[] dustSize;

    private float baseScrollSpeed;
    private float scrollSpeed;
    private float speedMultiplier;

    private float obstacleSpawnTimer;
    private float fuelSpawnTimer;
    private float exhaustTimer;
    private float lowFuelTimer;
    private float scoreAccumulator;
    private float elapsedTime;
    private float gameOverDelay;
    private float shakeIntensity;

    private int score;
    private int highScore;
    private int fuelCollected;
    private boolean newRecord;
    private String gameOverReason;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public GameEngine(Context context, SoundManager soundManager) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.soundManager = soundManager;
        this.random = new Random();
        this.state = GameState.MENU;
        this.obstacles = new ArrayList<>();
        this.fuelCans = new ArrayList<>();
        this.particles = new ArrayList<>();
        this.floatingTexts = new ArrayList<>();
        this.ceilingProfile = new float[TERRAIN_POINTS];
        this.floorProfile = new float[TERRAIN_POINTS];
        this.dustX = new float[DUST_COUNT];
        this.dustY = new float[DUST_COUNT];
        this.dustSpeed = new float[DUST_COUNT];
        this.dustSize = new float[DUST_COUNT];
        this.highScore = prefs.getInt(KEY_HIGH_SCORE, 0);
        this.gameOverReason = "";
        this.speedMultiplier = 1f;
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public GameState getState() {
        return state;
    }

    public void setState(GameState state) {
        this.state = state;
    }

    public Helicopter getHelicopter() {
        return helicopter;
    }

    public List<Obstacle> getObstacles() {
        return obstacles;
    }

    public List<FuelCan> getFuelCans() {
        return fuelCans;
    }

    public List<Particle> getParticles() {
        return particles;
    }

    public List<FloatingText> getFloatingTexts() {
        return floatingTexts;
    }

    public float[] getCeilingProfile() {
        return ceilingProfile;
    }

    public float[] getFloorProfile() {
        return floorProfile;
    }

    public float getTerrainOffset() {
        return terrainOffset;
    }

    public float getParallaxFarOffset() {
        return parallaxFarOffset;
    }

    public float getParallaxMidOffset() {
        return parallaxMidOffset;
    }

    public float[] getDustX() {
        return dustX;
    }

    public float[] getDustY() {
        return dustY;
    }

    public float[] getDustSize() {
        return dustSize;
    }

    public float getScrollSpeed() {
        return scrollSpeed;
    }

    public float getSpeedMultiplier() {
        return speedMultiplier;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public float getShakeIntensity() {
        return shakeIntensity;
    }

    public float getGameOverDelay() {
        return gameOverDelay;
    }

    public int getScore() {
        return score;
    }

    public int getHighScore() {
        return highScore;
    }

    public int getFuelCollected() {
        return fuelCollected;
    }

    public boolean isNewRecord() {
        return newRecord;
    }

    public String getGameOverReason() {
        return gameOverReason;
    }

    public SoundManager getSoundManager() {
        return soundManager;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Inicialitza o reajusta les dimensions del món de joc quan canvia la superfície.
     */
    public void onSizeChanged(int newWidth, int newHeight) {
        if (newWidth <= 0 || newHeight <= 0) {
            return;
        }
        this.width = newWidth;
        this.height = newHeight;
        this.baseScrollSpeed = width * 0.24f;
        this.scrollSpeed = baseScrollSpeed * speedMultiplier;

        float heliHeight = height * 0.088f;
        float heliWidth = heliHeight * 2.15f;

        if (!initialized) {
            this.helicopter = new Helicopter(width * 0.22f, height * 0.48f, heliWidth, heliHeight);
            initTerrain();
            initDust();
            seedMenuObstacles();
            initialized = true;
        } else {
            helicopter.setWidth(heliWidth);
            helicopter.setHeight(heliHeight);
            float minX = heliWidth * 0.65f;
            float maxX = width * 0.50f;
            helicopter.setX(Math.max(minX, Math.min(maxX, helicopter.getX())));
            helicopter.setY(Math.max(getCeilingHeightAt(helicopter.getX()) + heliHeight * 0.6f,
                    Math.min(getFloorHeightAt(helicopter.getX()) - heliHeight * 0.6f, helicopter.getY())));
        }
    }

    /**
     * Inicia una nova partida des de zero.
     */
    public void startGame() {
        if (!initialized) {
            return;
        }
        obstacles.clear();
        fuelCans.clear();
        particles.clear();
        floatingTexts.clear();

        float heliHeight = height * 0.088f;
        float heliWidth = heliHeight * 2.15f;
        helicopter.reset(width * 0.18f, height * 0.46f, heliWidth, heliHeight);

        speedMultiplier = 1.0f;
        scrollSpeed = baseScrollSpeed;
        obstacleSpawnTimer = 0.85f;
        fuelSpawnTimer = 2.0f;
        exhaustTimer = 0f;
        lowFuelTimer = 0f;
        scoreAccumulator = 0f;
        elapsedTime = 0f;
        gameOverDelay = 0f;
        shakeIntensity = 0f;

        score = 0;
        fuelCollected = 0;
        newRecord = false;
        gameOverReason = "";
        state = GameState.PLAYING;
        soundManager.playClick();
    }

    /**
     * Alterna entre estat de joc i pausa.
     */
    public void togglePause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
            soundManager.playClick();
        } else if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
            soundManager.playClick();
        }
    }

    /**
     * Torna al menú principal amb la cova animada de fons.
     */
    public void returnToMenu() {
        obstacles.clear();
        fuelCans.clear();
        particles.clear();
        floatingTexts.clear();
        helicopter.setDestroyed(false);
        helicopter.setFuel(Helicopter.MAX_FUEL);
        helicopter.setX(width * 0.22f);
        helicopter.setY(height * 0.48f);
        helicopter.setVx(0f);
        helicopter.setVy(0f);
        speedMultiplier = 1.0f;
        scrollSpeed = baseScrollSpeed * 0.72f;
        shakeIntensity = 0f;
        seedMenuObstacles();
        state = GameState.MENU;
        soundManager.playClick();
    }

    /**
     * Estableix les entrades de control de l'helicòpter.
     */
    public void setControls(boolean up, boolean down, boolean left, boolean right) {
        if (helicopter == null) {
            return;
        }
        helicopter.setClimbing(up);
        helicopter.setDescending(down);
        helicopter.setMovingLeft(left);
        helicopter.setMovingRight(right);
    }

    /**
     * Pas principal d'actualització del joc.
     */
    public void update(float rawDt) {
        if (!initialized) {
            return;
        }
        float dt = Math.min(rawDt, 0.05f);

        if (state == GameState.PAUSED) {
            return;
        }

        elapsedTime += dt;
        updateDust(dt);

        if (shakeIntensity > 0f) {
            shakeIntensity = Math.max(0f, shakeIntensity - dt * height * 0.14f);
        }

        if (state == GameState.MENU) {
            float menuSpeed = baseScrollSpeed * 0.58f;
            advanceTerrain(dt, menuSpeed);
            helicopter.updateHover(dt, height * 0.46f, elapsedTime);
            updateMenuBackground(dt, menuSpeed);
            updateParticles(dt);
            return;
        }

        if (state == GameState.GAME_OVER) {
            if (gameOverDelay > 0f) {
                gameOverDelay = Math.max(0f, gameOverDelay - dt);
            }
            updateParticles(dt);
            updateFloatingTexts(dt);
            return;
        }

        // Estat PLAYING
        speedMultiplier = Math.min(2.35f, 1.0f + elapsedTime * 0.022f);
        scrollSpeed = baseScrollSpeed * speedMultiplier;
        advanceTerrain(dt, scrollSpeed);

        float minX = helicopter.getWidth() * 0.60f;
        float maxX = width * 0.50f;
        helicopter.update(dt, minX, maxX, height);

        // Consum progressiu de combustible
        float fuelBurnPerSec = 6.2f + (speedMultiplier - 1f) * 1.8f;
        helicopter.consumeFuel(fuelBurnPerSec * dt);

        if (helicopter.getFuelRatio() <= 0.25f && helicopter.getFuel() > 0f) {
            lowFuelTimer -= dt;
            if (lowFuelTimer <= 0f) {
                soundManager.playLowFuelWarning();
                lowFuelTimer = 0.72f;
            }
        } else {
            lowFuelTimer = 0.2f;
        }

        // Partícules de fum / impuls de l'helicòpter
        exhaustTimer -= dt;
        if (exhaustTimer <= 0f) {
            spawnExhaustParticle();
            exhaustTimer = helicopter.isClimbing() ? 0.025f : 0.06f;
        }

        // Generació d'obstacles i combustible
        obstacleSpawnTimer -= dt;
        if (obstacleSpawnTimer <= 0f) {
            spawnObstacleFormation();
            float minInterval = Math.max(0.72f, 1.55f / speedMultiplier);
            float variance = 0.35f / speedMultiplier;
            obstacleSpawnTimer = minInterval + random.nextFloat() * variance;
        }

        fuelSpawnTimer -= dt;
        if (fuelSpawnTimer <= 0f) {
            spawnFuelGroup();
            fuelSpawnTimer = Math.max(2.1f, 3.1f - (speedMultiplier - 1f) * 0.5f)
                    + random.nextFloat() * 1.2f;
        }

        // Actualització d'obstacles i comprovació de col·lisions
        RectF heliBox = helicopter.getHitbox();
        float ceilingY = getCeilingHeightAt(helicopter.getX());
        float floorY = getFloorHeightAt(helicopter.getX());
        if (heliBox.top <= ceilingY || heliBox.bottom >= floorY) {
            triggerGameOver("Has xocat contra la cova!");
            return;
        }

        Iterator<Obstacle> obsIt = obstacles.iterator();
        while (obsIt.hasNext()) {
            Obstacle obs = obsIt.next();
            obs.update(dt, scrollSpeed);
            if (!obs.isPassed() && obs.getX() + obs.getWidth() < helicopter.getX()) {
                obs.setPassed(true);
                score += 10;
            }
            if (obs.collidesWith(heliBox)) {
                String motiu = obs.isStalactite()
                        ? "Has xocat contra una estalactita!"
                        : "Has xocat contra una estalagmita!";
                triggerGameOver(motiu);
                return;
            }
            if (obs.isOffScreen()) {
                obsIt.remove();
            }
        }

        // Actualització de bidons de combustible i recollida
        Iterator<FuelCan> fuelIt = fuelCans.iterator();
        while (fuelIt.hasNext()) {
            FuelCan can = fuelIt.next();
            can.update(dt, scrollSpeed);
            if (can.collidesWith(heliBox)) {
                can.setCollected(true);
                helicopter.addFuel(24f);
                score += 50;
                fuelCollected++;
                soundManager.playFuelPickup();
                spawnFuelPickupBurst(can.getX(), can.getY());
                floatingTexts.add(new FloatingText(
                        can.getX(),
                        can.getY() - can.getRadius(),
                        -height * 0.14f,
                        0.85f,
                        "+50  FUEL",
                        Color.rgb(255, 224, 92)
                ));
            }
            if (can.isRemovable()) {
                fuelIt.remove();
            }
        }

        // Punts per distància recorreguda
        scoreAccumulator += dt * 12f * speedMultiplier;
        if (scoreAccumulator >= 1f) {
            int add = (int) scoreAccumulator;
            score += add;
            scoreAccumulator -= add;
        }

        // Comprovació de combustible esgotat
        if (helicopter.getFuel() <= 0f) {
            triggerGameOver("T'has quedat sense combustible!");
            return;
        }

        updateParticles(dt);
        updateFloatingTexts(dt);
    }

    /**
     * Calcula l'alçada del sostre rocós en una coordenada X determinada.
     */
    public float getCeilingHeightAt(float worldX) {
        return sampleProfile(ceilingProfile, worldX, true);
    }

    /**
     * Calcula l'alçada del terra rocós en una coordenada X determinada.
     */
    public float getFloorHeightAt(float worldX) {
        return sampleProfile(floorProfile, worldX, false);
    }

    /**
     * Inicialitza els perfils irregulars del sostre i del terra de la gruta.
     */
    private void initTerrain() {
        for (int i = 0; i < TERRAIN_POINTS; i++) {
            ceilingProfile[i] = height * (0.07f + random.nextFloat() * 0.045f);
            floorProfile[i] = height * (0.07f + random.nextFloat() * 0.045f);
        }
        terrainOffset = 0f;
        parallaxFarOffset = 0f;
        parallaxMidOffset = 0f;
    }

    /**
     * Inicialitza les partícules ambientals de pols en suspensió.
     */
    private void initDust() {
        for (int i = 0; i < DUST_COUNT; i++) {
            dustX[i] = random.nextFloat() * width;
            dustY[i] = random.nextFloat() * height;
            dustSpeed[i] = 0.04f + random.nextFloat() * 0.08f;
            dustSize[i] = 1.5f + random.nextFloat() * 3.0f;
        }
    }

    /**
     * Afegeix algunes formacions decoratives per a la pantalla d'inici animada.
     */
    private void seedMenuObstacles() {
        obstacles.clear();
        float obsW = Math.max(height * 0.14f, 64f);
        obstacles.add(new Obstacle(true, width * 0.52f, height * 0.08f, obsW, height * 0.24f, random));
        obstacles.add(new Obstacle(false, width * 0.78f, height * 0.92f, obsW * 1.05f, height * 0.28f, random));
        obstacles.add(new Obstacle(true, width * 1.06f, height * 0.08f, obsW * 0.95f, height * 0.26f, random));
    }

    /**
     * Desplaça les capes del terreny i genera nous vèrtexs al final.
     */
    private void advanceTerrain(float dt, float speed) {
        float segW = width / (float) (TERRAIN_POINTS - 3);
        terrainOffset += speed * dt;
        parallaxFarOffset += speed * dt * 0.16f;
        parallaxMidOffset += speed * dt * 0.36f;

        while (terrainOffset >= segW) {
            terrainOffset -= segW;
            System.arraycopy(ceilingProfile, 1, ceilingProfile, 0, TERRAIN_POINTS - 1);
            System.arraycopy(floorProfile, 1, floorProfile, 0, TERRAIN_POINTS - 1);
            ceilingProfile[TERRAIN_POINTS - 1] = height * (0.065f + random.nextFloat() * 0.055f);
            floorProfile[TERRAIN_POINTS - 1] = height * (0.065f + random.nextFloat() * 0.055f);
        }
    }

    /**
     * Interpola linealment l'alçada del perfil rocós.
     */
    private float sampleProfile(float[] profile, float worldX, boolean fromTop) {
        float segW = width / (float) (TERRAIN_POINTS - 3);
        float idxF = (worldX + terrainOffset) / Math.max(1f, segW);
        int idx0 = Math.max(0, Math.min(TERRAIN_POINTS - 2, (int) Math.floor(idxF)));
        float frac = Math.max(0f, Math.min(1f, idxF - idx0));
        float thickness = profile[idx0] * (1f - frac) + profile[idx0 + 1] * frac;
        return fromTop ? thickness : height - thickness;
    }

    /**
     * Manté l'ambientació de la gruta en moviment durant la pantalla de menú.
     */
    private void updateMenuBackground(float dt, float menuSpeed) {
        Iterator<Obstacle> it = obstacles.iterator();
        while (it.hasNext()) {
            Obstacle obs = it.next();
            obs.update(dt, menuSpeed);
            if (obs.isOffScreen()) {
                it.remove();
            }
        }
        if (obstacles.size() < 4) {
            float lastX = width;
            for (Obstacle obs : obstacles) {
                if (obs.getX() > lastX) {
                    lastX = obs.getX();
                }
            }
            boolean isTop = random.nextBoolean();
            float obsW = height * (0.12f + random.nextFloat() * 0.06f);
            float obsH = height * (0.18f + random.nextFloat() * 0.14f);
            float baseY = isTop ? height * 0.08f : height * 0.92f;
            obstacles.add(new Obstacle(isTop, lastX + width * (0.28f + random.nextFloat() * 0.12f),
                    baseY, obsW, obsH, random));
        }
    }

    /**
     * Genera una nova estalactita, estalagmita o parella deixant sempre un passatge segur.
     */
    private void spawnObstacleFormation() {
        float spawnX = width + height * 0.16f;
        float ceilingBase = height * 0.075f;
        float floorBase = height * 0.925f;
        float playableH = floorBase - ceilingBase;
        float minGap = helicopter.getHeight() * 3.7f;

        boolean spawnPair = elapsedTime > 12f && random.nextFloat() < 0.30f;
        float obsW = height * (0.115f + random.nextFloat() * 0.065f);

        if (spawnPair) {
            float maxTotal = Math.max(height * 0.18f, playableH - minGap);
            float topH = maxTotal * (0.30f + random.nextFloat() * 0.40f);
            float botH = maxTotal - topH;
            obstacles.add(new Obstacle(true, spawnX, ceilingBase, obsW, topH, random));
            obstacles.add(new Obstacle(false, spawnX + obsW * 0.12f, floorBase, obsW * 0.95f, botH, random));
        } else {
            boolean isStalactite = random.nextBoolean();
            float maxSingleH = Math.max(height * 0.22f, playableH - minGap);
            float obsH = height * 0.20f + random.nextFloat() * Math.max(height * 0.08f, maxSingleH - height * 0.20f);
            if (isStalactite) {
                obstacles.add(new Obstacle(true, spawnX, ceilingBase, obsW, obsH, random));
            } else {
                obstacles.add(new Obstacle(false, spawnX, floorBase, obsW, obsH, random));
            }
        }
    }

    /**
     * Genera un grup de 2 o 3 bidons de combustible en una franja segura d'aire.
     */
    private void spawnFuelGroup() {
        int groupSize = 2 + random.nextInt(2); // 2 o 3 seguits com al joc original
        float radius = height * 0.036f;
        float spacing = radius * 3.2f;
        float startX = width + radius * 3f;

        float safeTop = height * 0.26f;
        float safeBottom = height * 0.74f;
        float candidateY = safeTop + random.nextFloat() * (safeBottom - safeTop);

        // Evitem col·locar bidons dins d'una estalactita o estalagmita propera
        for (int attempt = 0; attempt < 5; attempt++) {
            boolean blocked = false;
            for (int i = 0; i < groupSize; i++) {
                float cx = startX + i * spacing;
                RectF testRect = new RectF(cx - radius * 1.6f, candidateY - radius * 1.6f,
                        cx + radius * 1.6f, candidateY + radius * 1.6f);
                for (Obstacle obs : obstacles) {
                    if (obs.collidesWith(testRect)) {
                        blocked = true;
                        break;
                    }
                }
                if (blocked) {
                    break;
                }
            }
            if (!blocked) {
                break;
            }
            candidateY = safeTop + random.nextFloat() * (safeBottom - safeTop);
        }

        for (int i = 0; i < groupSize; i++) {
            fuelCans.add(new FuelCan(startX + i * spacing, candidateY, radius, i * 0.8f));
        }
    }

    /**
     * Finalitza la partida, registra el rècord i genera l'explosió visual.
     */
    private void triggerGameOver(String reason) {
        if (state == GameState.GAME_OVER) {
            return;
        }
        state = GameState.GAME_OVER;
        gameOverReason = reason;
        gameOverDelay = 0.75f;
        helicopter.setDestroyed(true);
        shakeIntensity = height * 0.038f;
        soundManager.playExplosion();
        spawnExplosion(helicopter.getX(), helicopter.getY());

        if (score > highScore) {
            highScore = score;
            newRecord = true;
            prefs.edit().putInt(KEY_HIGH_SCORE, highScore).apply();
        }
    }

    /**
     * Crea fum subtil o flama del motor segons si l'helicòpter puja.
     */
    private void spawnExhaustParticle() {
        float px = helicopter.getX() - helicopter.getWidth() * 0.36f;
        float py = helicopter.getY() + helicopter.getHeight() * 0.05f;
        float vx = -scrollSpeed * 0.35f - random.nextFloat() * height * 0.10f;
        float vy = (random.nextFloat() - 0.5f) * height * 0.10f;
        if (helicopter.isClimbing()) {
            int col = random.nextBoolean() ? Color.rgb(255, 196, 61) : Color.rgb(255, 112, 67);
            particles.add(new Particle(px, py, vx, vy, height * 0.015f, 0.28f, col));
        } else {
            particles.add(new Particle(px, py, vx, vy, height * 0.013f, 0.42f, Color.rgb(180, 195, 210)));
        }
    }

    /**
     * Crea una explosió de guspires daurades en agafar combustible.
     */
    private void spawnFuelPickupBurst(float x, float y) {
        for (int i = 0; i < 14; i++) {
            float angle = (float) (random.nextFloat() * Math.PI * 2.0);
            float spd = height * (0.14f + random.nextFloat() * 0.26f);
            int col = (i % 2 == 0) ? Color.rgb(255, 214, 0) : Color.rgb(74, 222, 128);
            particles.add(new Particle(
                    x, y,
                    (float) Math.cos(angle) * spd,
                    (float) Math.sin(angle) * spd,
                    height * (0.008f + random.nextFloat() * 0.009f),
                    0.35f + random.nextFloat() * 0.25f,
                    col
            ));
        }
    }

    /**
     * Crea l'explosió principal en xocar l'helicòpter.
     */
    private void spawnExplosion(float x, float y) {
        int[] palette = {
                Color.rgb(255, 238, 88),
                Color.rgb(255, 152, 0),
                Color.rgb(244, 67, 54),
                Color.rgb(96, 108, 124)
        };
        for (int i = 0; i < 40; i++) {
            float angle = (float) (random.nextFloat() * Math.PI * 2.0);
            float spd = height * (0.12f + random.nextFloat() * 0.52f);
            int col = palette[random.nextInt(palette.length)];
            particles.add(new Particle(
                    x, y,
                    (float) Math.cos(angle) * spd,
                    (float) Math.sin(angle) * spd,
                    height * (0.012f + random.nextFloat() * 0.028f),
                    0.45f + random.nextFloat() * 0.65f,
                    col
            ));
        }
    }

    /**
     * Actualitza la pols ambiental en suspensió.
     */
    private void updateDust(float dt) {
        float baseSpeed = (state == GameState.PLAYING) ? scrollSpeed : this.baseScrollSpeed * 0.45f;
        for (int i = 0; i < DUST_COUNT; i++) {
            dustX[i] -= baseSpeed * dustSpeed[i] * dt * 2.2f;
            dustY[i] += (float) Math.sin(elapsedTime * 1.4f + i) * height * 0.012f * dt;
            if (dustX[i] < -10f) {
                dustX[i] = width + 10f;
                dustY[i] = random.nextFloat() * height;
            }
        }
    }

    /**
     * Actualitza les partícules actives i elimina les expirades.
     */
    private void updateParticles(float dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.update(dt);
            if (p.isDead()) {
                it.remove();
            }
        }
    }

    /**
     * Actualitza els textos flotants actius i elimina els expirats.
     */
    private void updateFloatingTexts(float dt) {
        Iterator<FloatingText> it = floatingTexts.iterator();
        while (it.hasNext()) {
            FloatingText ft = it.next();
            ft.update(dt);
            if (ft.isDead()) {
                it.remove();
            }
        }
    }
    //</editor-fold>
}
