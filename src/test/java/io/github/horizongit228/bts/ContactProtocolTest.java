package io.github.horizongit228.bts;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ContactProtocolTest {
    @Test void stagesAndDelay(){
        assertEquals(1,ContactProtocol.nextStage(0));assertEquals(0,ContactProtocol.nextStage(5));
        assertFalse(ContactProtocol.ready(699,100,1));assertTrue(ContactProtocol.ready(700,100,1));
        assertFalse(ContactProtocol.ready(700,100,2));assertFalse(ContactProtocol.ready(0,100,1));
    }
    @Test void messagesAreEncodable(){
        for(int i=1;i<=ContactProtocol.STAGES;i++){
            String text=ContactProtocol.reply(i);
            assertEquals(text,SignalArchive.decode(SignalArchive.encode(text)));
        }
        assertThrows(IllegalArgumentException.class,()->ContactProtocol.reply(0));
    }
}
