package moteur;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URL;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;

final class AudioJeu {
    private static final Logger LOGGER = Logger.getLogger(AudioJeu.class.getName());
    private static final AudioFormat FORMAT = new AudioFormat(11025, 16, 1, true, false);
    private static final ExecutorService EXECUTEUR = Executors.newSingleThreadExecutor(
            runnable -> {
                Thread thread = new Thread(runnable, "audio-labyrinthe");
                thread.setDaemon(true);
                return thread;
            });
    private static boolean avertissementAudioEmis;
    private static boolean avertissementMp3Emis;

    private AudioJeu() {
    }

    static void jouerMelodie(int[] frequences) {
        jouerAsynchrone(frequences, 190, false);
    }

    static void jouerNote(int frequence) {
        jouerAsynchrone(new int[] { frequence }, 220, false);
    }

    static void jouerImpactMp3() {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        EXECUTEUR.execute(new Runnable() {
            @Override
            public void run() {
                jouerImpactMp3Maintenant();
            }
        });
    }

    private static void jouerAsynchrone(final int[] frequences, final int dureeMs,
            final boolean glissando) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        EXECUTEUR.execute(new Runnable() {
            @Override
            public void run() {
                jouer(frequences, dureeMs, glissando);
            }
        });
    }

    private static void jouer(int[] frequences, int dureeMs, boolean glissando) {
        SourceDataLine ligne;
        try {
            ligne = AudioSystem.getSourceDataLine(FORMAT);
            ligne.open(FORMAT);
        } catch (LineUnavailableException exception) {
            if (!avertissementAudioEmis) {
                avertissementAudioEmis = true;
                LOGGER.log(Level.WARNING, "La sortie audio est indisponible.", exception);
            }
            return;
        } catch (IllegalArgumentException exception) {
            if (!avertissementAudioEmis) {
                avertissementAudioEmis = true;
                LOGGER.log(Level.WARNING, "Le format audio n'est pas pris en charge.", exception);
            }
            return;
        }

        try {
            ligne.start();
            for (int frequence : frequences) {
                int echantillons = (int) FORMAT.getSampleRate() * dureeMs / 1000;
                byte[] audio = new byte[echantillons * 2];
                for (int i = 0; i < echantillons; i++) {
                    double progression = (double) i / Math.max(1, echantillons - 1);
                    double frequenceCourante = glissando
                            ? frequence * (1.0 - 0.34 * progression) : frequence;
                    double amplitude = Math.sin(progression * Math.PI)
                            * Math.sin(2.0 * Math.PI * frequenceCourante * i
                                    / FORMAT.getSampleRate());
                    short valeur = (short) (amplitude * 12000);
                    audio[i * 2] = (byte) (valeur & 0xff);
                    audio[i * 2 + 1] = (byte) ((valeur >>> 8) & 0xff);
                }
                ligne.write(audio, 0, audio.length);
            }
            ligne.drain();
        } finally {
            ligne.stop();
            ligne.close();
        }
    }

    private static void jouerImpactMp3Maintenant() {
        URL aie = AudioJeu.class.getResource("/moteur/sons/Aie.mp3");
        URL ouille = AudioJeu.class.getResource("/moteur/sons/Ouille.mp3");
        URL outch = AudioJeu.class.getResource("/moteur/sons/Outch.mp3");
        if (aie == null) {
            signalerProblemeMp3(new IOException("La ressource MP3 de collision est absente."));
            return;
        }

        try (AudioInputStream compresse = AudioSystem.getAudioInputStream(
                new Random().nextInt(3) == 0 ? aie : new Random().nextInt(2) == 0 ? ouille : outch)) {
            AudioFormat formatCompresse = compresse.getFormat();
            int canaux = formatCompresse.getChannels();
            float frequence = formatCompresse.getSampleRate();
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                    frequence, 16, canaux, canaux * 2, frequence, false);
            try (AudioInputStream decode = AudioSystem.getAudioInputStream(pcm, compresse)) {
                SourceDataLine ligne = AudioSystem.getSourceDataLine(pcm);
                try {
                    ligne.open(pcm);
                    ligne.start();
                    byte[] tampon = new byte[4096];
                    int lus;
                    while ((lus = decode.read(tampon, 0, tampon.length)) != -1) {
                        ligne.write(tampon, 0, lus);
                    }
                    ligne.drain();
                } finally {
                    ligne.close();
                }
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                | IllegalArgumentException exception) {
            signalerProblemeMp3(exception);
        }
    }

    private static void signalerProblemeMp3(Exception exception) {
        if (!avertissementMp3Emis) {
            avertissementMp3Emis = true;
            LOGGER.log(Level.WARNING, "Le son MP3 de collision n'a pas pu etre lu.", exception);
        }
    }
}
