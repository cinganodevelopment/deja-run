package dev.cingano.dejarun.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class ProxyChannelTest {

    @Test
    void proxyReadsTheActionAndThenTheServer() throws IOException {
        var message = new DataInputStream(new ByteArrayInputStream(ProxyChannel.connectMessage("hub-1")));

        assertEquals("Connect", message.readUTF());
        assertEquals("hub-1", message.readUTF());
        assertEquals(0, message.available());
    }
}
