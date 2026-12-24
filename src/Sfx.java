import javax.sound.sampled.*;
import java.io.File;

/**
 * Sound effects. If data/sounds/<name>.wav exists it is played (so you can drop in your own audio);
 * otherwise an original synthesised sound is used. Silent if no audio device exists.
 * Names: blip, chime, buzz, fanfare, hello, hop, cheer, oops, twirl, giggle.
 */
public final class Sfx {
    private Sfx() { }
    public static volatile boolean enabled = true;
    private static final float RATE = 44100f;
    private static final java.util.Set<String> VOICES = java.util.Set.of("hello", "hop", "cheer", "oops", "twirl", "giggle", "wake");
    private static final java.util.Random RND = new java.util.Random();
    private static Clip voiceClip;

    /** Finds data/sounds/<name>.wav and numbered variants <name>_1.wav ...; returns one at random, or null. */
    private static File pickFile(String name) {
        File[] all = new File("data/sounds").listFiles();
        if (all == null) return null;
        java.util.List<File> found = new java.util.ArrayList<>();
        for (File x : all) {
            String n = x.getName().toLowerCase();
            if (n.equals(name + ".wav") || n.matches(java.util.regex.Pattern.quote(name) + "_\\d+\\.wav")) found.add(x);
        }
        return found.isEmpty() ? null : found.get(RND.nextInt(found.size()));
    }

    private static void playFile(File f, boolean voice) throws Exception {
        Clip clip;
        try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
            clip = AudioSystem.getClip();
            clip.open(in);
        }
        clip.addLineListener(ev -> { if (ev.getType() == LineEvent.Type.STOP) clip.close(); });
        if (voice) { // Phoebe only speaks one line at a time
            synchronized (Sfx.class) {
                if (voiceClip != null && voiceClip.isOpen()) voiceClip.stop();
                voiceClip = clip;
            }
        }
        clip.start();
    }

    public static void blip()    { play("blip",    new double[][]{{720, 720, 55}}, 0); }
    public static void chime()   { play("chime",   new double[][]{{660, 660, 90}, {880, 880, 110}}, 0); }
    public static void buzz()    { play("buzz",    new double[][]{{180, 170, 110}, {150, 140, 130}}, 1); }
    public static void fanfare() { play("fanfare", new double[][]{{523, 523, 120}, {659, 659, 120}, {784, 784, 120}, {1046, 1046, 260}}, 0); }

    // Phoebe's synthesised "voice": short pitch glides {startHz, endHz, ms}, with a little vibrato and harmonics.
    public static void hello()  { play("hello",  new double[][]{{700, 950, 110}, {0, 0, 40}, {800, 1000, 150}}, 2); }
    public static void hop()    { play("hop",    new double[][]{{600, 900, 80}}, 2); }
    public static void cheer()  { play("cheer",  new double[][]{{700, 850, 90}, {850, 1000, 90}, {1000, 1250, 200}}, 2); }
    public static void oops()   { play("oops",   new double[][]{{520, 300, 200}, {0, 0, 40}, {300, 230, 180}}, 3); }
    public static void twirl()  { play("twirl",  new double[][]{{600, 1250, 220}, {1250, 700, 220}}, 2); }
    public static void wake()   { play("wake",   new double[][]{{500, 900, 90}, {900, 1100, 80}}, 2); }
    public static void giggle() { play("giggle", new double[][]{{900, 1150, 70}, {0, 0, 40}, {900, 1150, 70}, {0, 0, 40}, {950, 1250, 90}}, 2); }

    /** style: 0 pure tone, 1 buzzy, 2 chibi voice (vibrato + harmonics), 3 low sulky voice */
    private static void play(String name, double[][] notes, int style) {
        if (!enabled) return;
        Thread t = new Thread(() -> {
            try {
                File f = pickFile(name);
                if (f != null) { // your own audio: data/sounds/<name>.wav, or <name>_1.wav, <name>_2.wav ... (one is chosen at random)
                    playFile(f, VOICES.contains(name));
                    return;
                }
                AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
                try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
                    line.open(fmt);
                    line.start();
                    double phase = 0;
                    for (double[] n : notes) {
                        int len = (int) (RATE * n[2] / 1000);
                        byte[] b = new byte[len * 2];
                        for (int i = 0; i < len; i++) {
                            double u = i / (double) len;
                            double hz = n[0] + (n[1] - n[0]) * u;
                            if (style >= 2 && hz > 0) hz *= 1 + 0.018 * Math.sin(i / RATE * 2 * Math.PI * 28); // vibrato
                            phase += 2 * Math.PI * hz / RATE;
                            double s;
                            if (hz <= 0) s = 0;
                            else if (style == 1) s = Math.signum(Math.sin(phase)) * 0.5 + Math.sin(phase * 0.5) * 0.3;
                            else if (style == 2) s = Math.sin(phase) + 0.35 * Math.sin(2 * phase) + 0.12 * Math.sin(3 * phase);
                            else if (style == 3) s = Math.sin(phase) + 0.6 * Math.sin(2 * phase) + 0.3 * Math.sin(3 * phase);
                            else s = Math.sin(phase);
                            double env = Math.min(1.0, Math.min(i / 400.0, (len - i) / 900.0)) * (style >= 2 ? Math.pow(1 - u, 0.25) : 1);
                            short v = (short) (s * 9000 * env);
                            b[2 * i] = (byte) v;
                            b[2 * i + 1] = (byte) (v >> 8);
                        }
                        line.write(b, 0, b.length);
                    }
                    line.drain();
                }
            } catch (Exception ignored) { /* no audio device: carry on silently */ }
        });
        t.setDaemon(true);
        t.start();
    }
}
