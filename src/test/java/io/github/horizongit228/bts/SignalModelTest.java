package io.github.horizongit228.bts;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SignalModelTest {
    @Test void tuningWraps() {
        assertEquals(0, SignalModel.nextChannel(7));
        assertEquals(1, SignalModel.nextChannel(0));
    }
    @Test void onlyOneChannelHasRepeatingSignal() {
        for (int i = 0; i < SignalModel.CHANNEL_COUNT; i++) {
            assertEquals(i == 5, SignalModel.scan(i, true, true, false) == SignalModel.Reading.REPEATING_SIGNAL);
        }
    }
    @Test void environmentalConditionsMatter() {
        assertEquals(SignalModel.Reading.NO_SKY, SignalModel.scan(5, true, false, false));
        assertEquals(SignalModel.Reading.NO_SOURCE, SignalModel.scan(5, false, true, false));
        assertEquals(SignalModel.Reading.INTERFERENCE, SignalModel.scan(5, true, true, true));
    }
    @Test void adjacentChannelsGiveHints() {
        assertEquals(SignalModel.Reading.CANDIDATE, SignalModel.scan(4, true, true, false));
        assertEquals(SignalModel.Reading.CANDIDATE, SignalModel.scan(6, true, true, false));
    }
    @Test void invalidChannelRejected() {
        assertThrows(IllegalArgumentException.class, () -> SignalModel.scan(-1, true, true, false));
        assertThrows(IllegalArgumentException.class, () -> SignalModel.scan(8, true, true, false));
    }
}
