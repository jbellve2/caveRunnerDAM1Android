package vicent.bellver.caverunnerandroid;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Generador lleuger d'efectes sonors sintetitzats sense fitxers d'àudio externs,
 * ajudant a mantindre una APK molt reduïda.
 */
public class SoundManager {

    //<editor-fold desc="PROPIETATS">
    private static final String PREFS_NAME = "cave_runner_prefs";
    private static final String KEY_SOUND_ENABLED = "sound_enabled";
    private static final int SAMPLE_RATE = 22050;

    private final SharedPreferences prefs;
    private final ExecutorService executor;
    private final Random random;
    private volatile boolean enabled;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    public SoundManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.executor = Executors.newSingleThreadExecutor();
        this.random = new Random();
        this.enabled = prefs.getBoolean(KEY_SOUND_ENABLED, true);
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Alterna entre so activat i silenciat.
     */
    public void toggle() {
        setEnabled(!enabled);
        if (enabled) {
            playClick();
        }
    }

    /**
     * So curt per a botons de la interfície.
     */
    public void playClick() {
        if (!enabled) {
            return;
        }
        executor.execute(() -> playTone(560f, 760f, 0.055f, 0.28f));
    }

    /**
     * So ascendent alegre en recollir un bidó de combustible.
     */
    public void playFuelPickup() {
        if (!enabled) {
            return;
        }
        executor.execute(() -> {
            playTone(520f, 880f, 0.09f, 0.35f);
            playTone(780f, 1180f, 0.11f, 0.30f);
        });
    }

    /**
     * Alerta curta quan queda poc combustible.
     */
    public void playLowFuelWarning() {
        if (!enabled) {
            return;
        }
        executor.execute(() -> playTone(440f, 360f, 0.09f, 0.22f));
    }

    /**
     * Efecte d'explosió amb soroll filtrat en xocar contra la cova.
     */
    public void playExplosion() {
        if (!enabled) {
            return;
        }
        executor.execute(() -> {
            int count = (int) (SAMPLE_RATE * 0.42f);
            short[] buffer = new short[count];
            float last = 0f;
            for (int i = 0; i < count; i++) {
                float progress = i / (float) count;
                float envelope = (1f - progress) * (1f - progress);
                float noise = (random.nextFloat() * 2f - 1f);
                last = last * 0.72f + noise * 0.28f;
                float rumble = (float) Math.sin(2.0 * Math.PI * (110f - 70f * progress) * i / SAMPLE_RATE);
                float sample = (last * 0.85f + rumble * 0.45f) * envelope * 0.65f;
                buffer[i] = (short) (Math.max(-1f, Math.min(1f, sample)) * Short.MAX_VALUE);
            }
            playPcm(buffer);
        });
    }

    /**
     * Genera un to senzilla amb barrido de freqüència.
     */
    private void playTone(float startFreq, float endFreq, float durationSec, float volume) {
        int count = Math.max(1, (int) (SAMPLE_RATE * durationSec));
        short[] buffer = new short[count];
        double phase = 0.0;
        for (int i = 0; i < count; i++) {
            float t = i / (float) count;
            float freq = startFreq + (endFreq - startFreq) * t;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            float attack = Math.min(1f, i / (SAMPLE_RATE * 0.01f));
            float release = Math.min(1f, (count - i) / (SAMPLE_RATE * 0.025f));
            float sample = (float) Math.sin(phase) * volume * attack * release;
            buffer[i] = (short) (Math.max(-1f, Math.min(1f, sample)) * Short.MAX_VALUE);
        }
        playPcm(buffer);
    }

    /**
     * Reprodueix el búfer PCM mono de 16 bits mitjançant AudioTrack.
     */
    private void playPcm(short[] samples) {
        int bufferSize = samples.length * 2;
        AudioTrack track = null;
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            track.write(samples, 0, samples.length);
            track.play();
            Thread.sleep((long) (samples.length * 1000L / SAMPLE_RATE) + 25L);
        } catch (Exception ignored) {
            // S'ignora qualsevol error d'àudio en dispositius sense sortida sonora
        } finally {
            if (track != null) {
                try {
                    track.stop();
                } catch (Exception ignored) {
                }
                track.release();
            }
        }
    }

    /**
     * Allibera l'executor en destruir l'activitat.
     */
    public void release() {
        executor.shutdownNow();
    }
    //</editor-fold>
}
