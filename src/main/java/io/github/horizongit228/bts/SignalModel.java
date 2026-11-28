package io.github.horizongit228.bts;

/** Pure, deterministic prototype simulation; no network or external radio data. */
public final class SignalModel {
    private static final String[] FREQUENCIES = {
        "1418.0", "1418.5", "1419.0", "1419.5", "1420.0", "1420.4", "1420.8", "1421.2"
    };
    public static final int CHANNEL_COUNT = FREQUENCIES.length;

    public enum Reading { NO_SKY, NO_SOURCE, INTERFERENCE, NOISE, CANDIDATE, REPEATING_SIGNAL }

    private SignalModel() {}

    public static String frequency(int channel) {
        return FREQUENCIES[channel];
    }

    public static int nextChannel(int channel) {
        return (channel + 1) % CHANNEL_COUNT;
    }

    public static Reading scan(int channel, boolean overworld, boolean openSky, boolean thunder) {
        if (channel < 0 || channel >= CHANNEL_COUNT) throw new IllegalArgumentException("Invalid channel");
        if (!overworld) return Reading.NO_SOURCE;
        if (!openSky) return Reading.NO_SKY;
        if (thunder) return Reading.INTERFERENCE;
        if (channel == 5) return Reading.REPEATING_SIGNAL;
        if (channel == 4 || channel == 6) return Reading.CANDIDATE;
        return Reading.NOISE;
    }
}
