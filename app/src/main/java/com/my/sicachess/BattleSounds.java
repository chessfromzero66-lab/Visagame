package com.my.sicachess;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;

/** Short sounds made in code, so no sound files are needed. */
final class BattleSounds {
    private static final int RATE = 22050;
    private final AudioTrack[] tracks = {
            make(0.07f, 0, 0.5f), make(0.05f, 1400, 0), make(0.25f, 220, 0.2f), make(0.5f, 60, 0.7f)};

    private static AudioTrack make(float seconds, int tone, float noise) {
        short[] wave = new short[(int) (RATE * seconds)];
        Random random = new Random(1);
        for (int i = 0; i < wave.length; i++) {
            float fade = 1 - (float) i / wave.length;
            double value = tone == 0 ? 0 : Math.sin(2 * Math.PI * tone * i / RATE) * (1 - noise);
            value += (random.nextFloat() * 2 - 1) * noise;
            wave[i] = (short) (value * fade * fade * 14000);
        }
        try {
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(wave.length * 2)
                    .build();
            track.write(wave, 0, wave.length);
            return track;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Plays the sounds named by the bits that BattleRules collected. */
    void play(int bits) {
        for (int i = 0; i < tracks.length; i++) {
            if ((bits & 1 << i) == 0 || tracks[i] == null) continue;
            try {
                tracks[i].stop();
                tracks[i].reloadStaticData();
                tracks[i].play();
            } catch (IllegalStateException ignored) {
                // A sound that cannot play is not worth stopping the game.
            }
        }
    }

    void release() {
        for (AudioTrack track : tracks) if (track != null) track.release();
    }
}
