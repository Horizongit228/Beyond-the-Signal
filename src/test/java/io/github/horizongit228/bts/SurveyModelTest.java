package io.github.horizongit228.bts;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SurveyModelTest {
    @Test void powerRequiredForArtificial(){
        assertEquals(SignalModel.Reading.CANDIDATE,SurveyModel.observe(5,true,true,false,false,true,false,false,false,0,100));
        assertEquals(SignalModel.Reading.REPEATING_SIGNAL,SurveyModel.observe(5,true,true,false,false,true,true,false,false,0,100));
    }
    @Test void naturalSources(){
        assertEquals(SignalModel.Reading.NATURAL_PULSAR,SurveyModel.observe(0,true,true,false,false,false,false,false,false,0,0));
        assertEquals(SignalModel.Reading.SOLAR_BURST,SurveyModel.observe(1,true,true,false,false,false,false,false,false,2,1000));
        assertEquals(SignalModel.Reading.HYDROGEN_LINE,SurveyModel.observe(3,true,true,false,false,false,true,false,false,0,1000));
    }
    @Test void filterAndAmplifier(){
        assertEquals(SignalModel.Reading.INTERFERENCE,SurveyModel.observe(0,true,true,false,true,false,true,false,false,0,0));
        assertEquals(SignalModel.Reading.NATURAL_PULSAR,SurveyModel.observe(0,true,true,false,true,false,true,true,false,0,0));
        assertTrue(SurveyModel.strength(SignalModel.Reading.REPEATING_SIGNAL,5,0,true)<=100);
        assertTrue(SurveyModel.strength(SignalModel.Reading.NOISE,0,0,true)>SurveyModel.strength(SignalModel.Reading.NOISE,0,0,false));
    }
    @Test void checksumAndRecords(){
        assertEquals("CBF43926",SurveyModel.checksum("123456789"));
        assertTrue(SurveyModel.recordable(SignalModel.Reading.NATURAL_PULSAR));
        assertFalse(SurveyModel.recordable(SignalModel.Reading.NOISE));
    }
}
