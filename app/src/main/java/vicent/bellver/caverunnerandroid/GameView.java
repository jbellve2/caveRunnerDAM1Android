package vicent.bellver.caverunnerandroid;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/**
 * Vista principal basada en SurfaceView amb bucle de joc a 60 FPS,
 * suport multitàctil per als controls direccionals i compatibilitat amb teclat físic.
 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    //<editor-fold desc="PROPIETATS">
    private final SoundManager soundManager;
    private final GameEngine engine;
    private final GameRenderer renderer;
    private final SurfaceHolder holder;

    private Thread gameThread;
    private volatile boolean running;

    private boolean touchLeft;
    private boolean touchRight;
    private boolean touchUp;
    private boolean touchDown;

    private boolean keyLeft;
    private boolean keyRight;
    private boolean keyUp;
    private boolean keyDown;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public GameView(Context context) {
        super(context);
        this.soundManager = new SoundManager(context);
        this.engine = new GameEngine(context, soundManager);
        this.renderer = new GameRenderer();
        this.holder = getHolder();
        this.holder.addCallback(this);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public GameEngine getEngine() {
        return engine;
    }

    public boolean isRunning() {
        return running;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        startLoop();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        synchronized (engine) {
            engine.onSizeChanged(width, height);
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stopLoop();
    }

    /**
     * Inicia el fil de renderitzat i actualització del joc.
     */
    public void resume() {
        if (holder.getSurface().isValid()) {
            startLoop();
        }
    }

    /**
     * Pausa el fil i deixa la partida en pausa si estava activa.
     */
    public void pause() {
        synchronized (engine) {
            if (engine.getState() == GameState.PLAYING) {
                engine.setState(GameState.PAUSED);
            }
        }
        clearInputs();
        stopLoop();
    }

    /**
     * Allibera recursos de so quan es destrueix l'activitat.
     */
    public void release() {
        stopLoop();
        soundManager.release();
    }

    /**
     * Gestiona el botó Enrere segons l'estat actual del joc.
     *
     * @return cert si el joc ha gestionat l'esdeveniment
     */
    public boolean handleBackPress() {
        synchronized (engine) {
            if (engine.getState() == GameState.PLAYING) {
                engine.setState(GameState.PAUSED);
                clearInputs();
                return true;
            } else if (engine.getState() == GameState.PAUSED || engine.getState() == GameState.GAME_OVER) {
                engine.returnToMenu();
                clearInputs();
                return true;
            }
        }
        return false;
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        final long targetFrameNs = 16_666_667L; // ~60 FPS

        while (running) {
            long frameStart = System.nanoTime();
            float dt = (frameStart - lastTime) / 1_000_000_000f;
            lastTime = frameStart;

            if (!holder.getSurface().isValid()) {
                continue;
            }

            Canvas canvas = null;
            try {
                synchronized (engine) {
                    applyCombinedControls();
                    engine.update(dt);
                    canvas = holder.lockCanvas();
                    if (canvas != null) {
                        renderer.render(canvas, engine);
                    }
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }

            long frameDuration = System.nanoTime() - frameStart;
            long sleepNs = targetFrameNs - frameDuration;
            if (sleepNs > 1_000_000L) {
                try {
                    Thread.sleep(sleepNs / 1_000_000L, (int) (sleepNs % 1_000_000L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        float x = event.getX(index);
        float y = event.getY(index);

        synchronized (engine) {
            GameState state = engine.getState();

            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                if (state == GameState.MENU) {
                    if (renderer.getBtnMenuPlay().contains(x, y)) {
                        engine.startGame();
                    } else if (renderer.getBtnMenuSound().contains(x, y)) {
                        soundManager.toggle();
                    }
                    return true;
                }

                if (state == GameState.PAUSED) {
                    if (renderer.getBtnOverlayPrimary().contains(x, y)) {
                        engine.togglePause();
                    } else if (renderer.getBtnOverlaySecondary().contains(x, y)) {
                        engine.startGame();
                    } else if (renderer.getBtnOverlayMenu().contains(x, y)) {
                        engine.returnToMenu();
                    }
                    return true;
                }

                if (state == GameState.GAME_OVER && engine.getGameOverDelay() <= 0f) {
                    if (renderer.getBtnOverlayPrimary().contains(x, y)) {
                        engine.startGame();
                    } else if (renderer.getBtnOverlayMenu().contains(x, y)) {
                        engine.returnToMenu();
                    }
                    return true;
                }

                if (state == GameState.PLAYING && renderer.getBtnPause().contains(x, y)) {
                    engine.togglePause();
                    clearInputs();
                    return true;
                }
            }

            if (state == GameState.PLAYING) {
                updateTouchControls(event);
            } else {
                touchLeft = false;
                touchRight = false;
                touchUp = false;
                touchDown = false;
            }
        }
        return true;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        synchronized (engine) {
            if (keyCode == KeyEvent.KEYCODE_P) {
                if (engine.getState() == GameState.PLAYING || engine.getState() == GameState.PAUSED) {
                    engine.togglePause();
                    clearInputs();
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_R && engine.getState() == GameState.PAUSED) {
                engine.togglePause();
                return true;
            }
            if ((keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_SPACE)
                    && (engine.getState() == GameState.MENU
                    || (engine.getState() == GameState.GAME_OVER && engine.getGameOverDelay() <= 0f))) {
                engine.startGame();
                return true;
            }
            switch (keyCode) {
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_W:
                    keyUp = true;
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                case KeyEvent.KEYCODE_S:
                    keyDown = true;
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_A:
                    keyLeft = true;
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_D:
                    keyRight = true;
                    return true;
                default:
                    return super.onKeyDown(keyCode, event);
            }
        }
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_W:
                keyUp = false;
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_S:
                keyDown = false;
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_A:
                keyLeft = false;
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_D:
                keyRight = false;
                return true;
            default:
                return super.onKeyUp(keyCode, event);
        }
    }

    /**
     * Reavalua tots els punters actius per permetre prémer diversos botons alhora.
     */
    private void updateTouchControls(MotionEvent event) {
        int action = event.getActionMasked();
        int ignoreIndex = (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
                || action == MotionEvent.ACTION_CANCEL) ? event.getActionIndex() : -1;

        boolean left = false;
        boolean right = false;
        boolean up = false;
        boolean down = false;

        if (action != MotionEvent.ACTION_CANCEL) {
            int count = event.getPointerCount();
            for (int i = 0; i < count; i++) {
                if (i == ignoreIndex) {
                    continue;
                }
                float px = event.getX(i);
                float py = event.getY(i);
                if (isNear(renderer.getBtnLeft(), px, py)) {
                    left = true;
                } else if (isNear(renderer.getBtnRight(), px, py)) {
                    right = true;
                } else if (isNear(renderer.getBtnUp(), px, py)) {
                    up = true;
                } else if (isNear(renderer.getBtnDown(), px, py)) {
                    down = true;
                }
            }
        }

        touchLeft = left;
        touchRight = right;
        touchUp = up;
        touchDown = down;
    }

    /**
     * Amplia lleugerament l'àrea tàctil dels botons direccionals per millorar la resposta.
     */
    private boolean isNear(RectF rect, float x, float y) {
        float slop = rect.width() * 0.22f;
        return x >= rect.left - slop && x <= rect.right + slop
                && y >= rect.top - slop && y <= rect.bottom + slop;
    }

    /**
     * Combina les entrades tàctils i de teclat i les envia al motor i al renderitzador.
     */
    private void applyCombinedControls() {
        boolean left = touchLeft || keyLeft;
        boolean right = touchRight || keyRight;
        boolean up = touchUp || keyUp;
        boolean down = touchDown || keyDown;
        engine.setControls(up, down, left, right);
        renderer.setPressedControls(left, right, up, down);
    }

    /**
     * Neteja totes les entrades actives.
     */
    private void clearInputs() {
        touchLeft = false;
        touchRight = false;
        touchUp = false;
        touchDown = false;
        keyLeft = false;
        keyRight = false;
        keyUp = false;
        keyDown = false;
        renderer.setPressedControls(false, false, false, false);
    }

    /**
     * Crea i arranca el fil del bucle de joc si encara no està en marxa.
     */
    private void startLoop() {
        if (running) {
            return;
        }
        running = true;
        gameThread = new Thread(this, "CaveRunnerLoop");
        gameThread.start();
    }

    /**
     * Atura de forma segura el fil del bucle de joc.
     */
    private void stopLoop() {
        if (!running) {
            return;
        }
        running = false;
        if (gameThread != null) {
            boolean retry = true;
            while (retry) {
                try {
                    gameThread.join();
                    retry = false;
                } catch (InterruptedException ignored) {
                }
            }
            gameThread = null;
        }
    }
    //</editor-fold>
}
