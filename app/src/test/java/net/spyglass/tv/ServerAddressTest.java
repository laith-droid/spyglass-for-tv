package net.spyglass.tv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

public class ServerAddressTest {
    /** The rules both apps share. */
    @Test
    public void everyExampleInTheSharedFile() throws Exception {
        Path file = Paths.get("../testdata/server-addresses.tsv");
        if (!Files.exists(file)) file = Paths.get("testdata/server-addresses.tsv");
        int checked = 0;
        for (String line : Files.readAllLines(file)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] row = line.split("\t", -1);
            assertEquals("[" + row[0] + "]", row[1], answer(row[0]));
            checked++;
        }
        assertTrue(checked > 30);
    }

    private static String answer(String typed) {
        try {
            return String.join(" ", ServerAddress.candidates(typed));
        } catch (ServerAddress.Invalid e) {
            return e.problem.name().toLowerCase().replace('_', '-');
        }
    }

    @Test
    public void theLabelLeavesOutTheNormalScheme() {
        assertEquals("spyglass.example.com", ServerAddress.label("https://spyglass.example.com"));
        assertEquals("http://tower:8000", ServerAddress.label("http://tower:8000"));
    }

    @Test
    public void onlyWebAddressesHaveAnOrigin() {
        assertEquals("https://spyglass.example.com", ServerAddress.originOf("https://Spyglass.example.com/#/deck"));
        assertNull(ServerAddress.originOf("intent://x"));
        assertNull(ServerAddress.originOf("about:blank"));
    }
}
