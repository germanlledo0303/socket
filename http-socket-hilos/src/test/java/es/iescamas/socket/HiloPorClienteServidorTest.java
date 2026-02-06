package es.iescamas.socket;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Parte C: Tests automáticos con JUnit 5.
 * Verifica: Saludo correcto (200), Error de ruta (404) y Concurrencia.
 */
class HiloPorClienteServidorTest {

    private HiloPorClienteServidor server;
    private Thread serverThread;
    private int port;

    @BeforeEach
    void startServer() throws Exception {
        // 1. Buscamos un puerto libre aleatorio (truco para evitar fallos en Linux)
        try (ServerSocket tmp = new ServerSocket(0)) {
            port = tmp.getLocalPort();
        }

        // 2. Arrancamos tu servidor en ese puerto
        server = new HiloPorClienteServidor(port);
        serverThread = new Thread(server, "test-server");
        serverThread.start();
        
        // 3. Esperamos un poco a que esté listo para aceptar conexiones
        waitUntilListening("127.0.0.1", port, 1000);
    }

    @AfterEach
    void stopServer() throws Exception {
        // Paramos el servidor limpiamente después de cada test
        server.stop();
        serverThread.join(500);
    }

    // --- TEST OBLIGATORIO 1: El saludo ---
    @Test
    @DisplayName("GET /nombre/Ana devuelve 200 OK y 'Hola Ana'")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @Tag("http")
    void shouldSayHelloFromNombreRoute() throws Exception {
        String response = httpGet("/nombre/Ana");
        
        // Verificaciones
        assertTrue(response.contains("200 OK"), "Debe devolver código 200");
        assertTrue(response.contains("Hola Ana"), "El cuerpo debe saludar a Ana");
    }

    // --- TEST OBLIGATORIO 2: Ruta desconocida (404) ---
    @Test
    @DisplayName("GET /noexiste devuelve 404 Not Found")
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @Tag("http")
    void shouldReturn404ForUnknownRoute() throws Exception {
        String response = httpGet("/noexiste");
        
        // Gracias al cambio que hicimos en el paso anterior, esto ahora funcionará
        assertTrue(response.contains("404 Not Found"), "Debe devolver código error 404");
        assertTrue(response.contains("<html"), "Debe devolver un HTML de error");
    }

    // --- TEST OBLIGATORIO 3: Concurrencia ---
    @Test
    @DisplayName("Dos clientes simultáneos reciben sus respuestas")
    @Timeout(value = 3, unit = TimeUnit.SECONDS)
    @Tag("concurrency")
    void shouldHandleConcurrentRequests() throws InterruptedException {
        // Hilo Cliente 1
        Thread t1 = new Thread(() -> {
            try {
                String res = httpGet("/nombre/Cliente1");
                assertTrue(res.contains("Hola Cliente1"));
            } catch (Exception e) { fail("Fallo cliente 1"); }
        });

        // Hilo Cliente 2
        Thread t2 = new Thread(() -> {
            try {
                String res = httpGet("/nombre/Cliente2");
                assertTrue(res.contains("Hola Cliente2"));
            } catch (Exception e) { fail("Fallo cliente 2"); }
        });

        // Lanzamos los dos a la vez
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }

    // --- MÉTODOS DE AYUDA (Para conectar sockets) ---

    private String httpGet(String path) throws Exception {
        try (Socket s = new Socket("127.0.0.1", port);
             OutputStream out = s.getOutputStream();
             InputStream in = s.getInputStream()) {

            String req = "GET " + path + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n";
            out.write(req.getBytes(StandardCharsets.US_ASCII));
            out.flush();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void waitUntilListening(String host, int port, long maxMs) throws Exception {
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < maxMs) {
            try (Socket ignored = new Socket(host, port)) { return; } 
            catch (IOException e) { Thread.sleep(50); }
        }
        fail("El servidor no abrió el puerto a tiempo");
    }
}