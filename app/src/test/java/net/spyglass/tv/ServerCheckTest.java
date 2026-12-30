package net.spyglass.tv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.After;
import org.junit.Test;

public class ServerCheckTest {
    private ServerSocket http;

    /** Answers every plain-http request the same way; anything else (a TLS greeting) just gets hung up on. */
    private int serve(int status, String body, String location) throws Exception {
        http = new ServerSocket(0, 10, InetAddress.getByName("localhost"));
        Thread answers = new Thread(() -> {
            while (!http.isClosed()) {
                try (Socket call = http.accept()) {
                    call.setSoTimeout(2000);
                    BufferedReader in = new BufferedReader(new InputStreamReader(call.getInputStream(), StandardCharsets.ISO_8859_1));
                    String line = in.readLine();
                    if (line == null || !line.startsWith("GET ")) continue;
                    while (line != null && !line.isEmpty()) line = in.readLine();
                    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                    String head = "HTTP/1.1 " + status + " X\r\nContent-Length: " + bytes.length + "\r\nConnection: close\r\n"
                        + (location == null ? "" : "Location: " + location + "\r\n") + "\r\n";
                    call.getOutputStream().write(head.getBytes(StandardCharsets.UTF_8));
                    call.getOutputStream().write(bytes);
                } catch (IOException e) {
                    // The caller hung up, or the test is over.
                }
            }
        });
        answers.setDaemon(true);
        answers.start();
        return http.getLocalPort();
    }

    @After
    public void stop() throws IOException {
        if (http != null) http.close();
    }

    @Test
    public void aSpyglassAtHomeIsFoundOverHttpWhenHttpsFails() throws Exception {
        int port = serve(200, "{\"ok\":true,\"app\":\"Spyglass: guest requests\",\"guest_drive_online\":null}", null);
        ServerCheck.Result result = ServerCheck.find("localhost:" + port);
        assertNull(result.error);
        assertEquals("http://localhost:" + port, result.server);
    }

    @Test
    public void anotherAppAtTheAddressIsNotASpyglass() throws Exception {
        int port = serve(200, "<html>Jellyfin</html>", null);
        assertEquals(ServerCheck.NOT_SPYGLASS, ServerCheck.find("localhost:" + port).error);
    }

    @Test
    public void aRedirectToAnotherServerIsNotFollowed() throws Exception {
        int port = serve(302, "", "https://example.com/api/health");
        assertEquals(ServerCheck.NOT_SPYGLASS, ServerCheck.find("http://localhost:" + port).error);
    }

    @Test
    public void nothingThere() {
        assertEquals(ServerCheck.UNREACHABLE, ServerCheck.find("http://localhost:1").error);
    }

    @Test
    public void aBadAddressIsExplainedWithoutAskingTheNetwork() {
        assertEquals(ServerAddress.Problem.NEEDS_HTTPS.message, ServerCheck.find("http://spyglass.example.com").error);
    }
}
