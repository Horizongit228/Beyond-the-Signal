package io.github.horizongit228.bts;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SignalModelTest {
    @Test void spectrumPowerMatchesEnvironment() {
        for(int i=0;i<8;i++) {
            int clear=SignalModel.power(i,true,true,false,42);
            assertTrue(clear>=0 && clear<=100);
            assertTrue(SignalModel.power(i,true,false,false,42)<10);
            assertEquals(clear,SignalModel.power(i,true,true,false,42));
        }
        assertTrue(SignalModel.power(5,true,true,false,42)>SignalModel.power(4,true,true,false,42));
    }
    @Test void rareSignalsRequireAlignmentAndWindow(){
        assertEquals(SignalModel.Reading.RARE_SIGNAL,SignalModel.observe(2,true,true,false,true,1,14000));
        assertEquals(SignalModel.Reading.NOISE,SignalModel.observe(2,true,true,false,false,1,14000));
        assertEquals(SignalModel.Reading.NOISE,SignalModel.observe(2,true,true,false,true,1,1000));
        assertEquals(SignalModel.Reading.CANDIDATE,SignalModel.observe(5,true,true,false,false,1,14000));
    }
    @Test void binaryRoundTrip(){
        assertEquals("WE HEAR YOU",SignalArchive.decode(SignalArchive.encode("WE HEAR YOU")));
        assertThrows(IllegalArgumentException.class,()->SignalArchive.decode("123"));
    }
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
