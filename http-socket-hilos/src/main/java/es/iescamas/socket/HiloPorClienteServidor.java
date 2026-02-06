package es.iescamas.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Servidor web concurrente que atiende cada petición en un hilo separado.
 * 
 * @author Germán
 * @version 1.0
 * @since 2026-01
 * @apiNote Ejemplo de uso:
 * 
 *          <pre>
 * http://localhost:9001/nombre/Ana
 *          </pre>
 */
public class HiloPorClienteServidor implements Runnable {

	/** Puerto donde escucha el servidor. */
	protected int serverPort = 9001;

	/** Socket servidor. */
	protected ServerSocket serversocket = null;

	/** Flag de parada. */
	protected boolean isStopped;

	/** Referencia al hilo que ejecuta run(). */
	protected Thread runningThread = null;

	/**
	 * Constructor del servidor.
	 * 
	 * @param serverPort Puerto en el que escuchará el servidor (ej: 9001)
	 */
	public HiloPorClienteServidor(int serverPort) {
		this.serverPort = serverPort;
	}

	@Override
	public void run() {
		synchronized (this) {
			this.runningThread = Thread.currentThread();
		}

		openServerSocket();

		while (!isStopped()) {
			try {
				Socket clientSocket = this.serversocket.accept();

				new Thread(() -> {
					try {
						processClientRequest(clientSocket);
					} catch (IOException e) {
						e.printStackTrace();
					}
				}, "client-" + clientSocket.getPort()).start();

			} catch (IOException e) {
				if (isStopped()) {
					System.out.println("Server stopped.");
					return;
				}
				throw new RuntimeException("Error accepting client connection", e);
			}
		}

		System.out.println("Server Stopped");
	}

	/**
	 * Procesa la petición de un cliente leyendo la primera línea HTTP.
	 * 
	 * @param clientSocket El socket conectado al cliente.
	 * @throws IOException Si hay error en la lectura/escritura del socket.
	 * @apiNote Soporta rutas como /nombre/Ana. Si la ruta es desconocida devuelve
	 *          404.
	 */
	private void processClientRequest(Socket clientSocket) throws IOException {
		try (clientSocket;
				InputStream in = clientSocket.getInputStream();
				BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.US_ASCII));
				OutputStream out = clientSocket.getOutputStream()) {

			// 1) Leer la primera línea: "GET /ruta HTTP/1.1"
			String requestLine = br.readLine();
			if (requestLine == null || requestLine.isBlank())
				return;

			String path = "/";

			if (requestLine.startsWith("GET ")) {
				int start = 4;
				int end = requestLine.indexOf(' ', start);
				if (end > start) {
					path = requestLine.substring(start, end);
				}
			}

			// Lógica para determinar el mensaje a mostrar
			String mensajeCentral = "";

			// Verificamos si la ruta empieza por "/nombre/"
			if (path.startsWith("/nombre/")) {
				// "/nombre/" tiene 8 caracteres, así que cortamos desde el índice 8 en adelante
				String nombreExtraido = path.substring(8);
				mensajeCentral = "<h1 style='color: darkgreen;'>Hola " + nombreExtraido + "</h1>";
			}
			// NUEVO: Si no es /nombre/ y tampoco es favicon, devolvemos 404 y salimos.
			else if (!"/favicon.ico".equals(path)) {
				String errorBody = "<html><body><h1>404 Not Found</h1><p>Ruta desconocida</p></body></html>";
				String errorHeaders = "HTTP/1.1 404 Not Found\r\n" + "Content-Type: text/html; charset=UTF-8\r\n"
						+ "Content-Length: " + errorBody.length() + "\r\n" + "Connection: close\r\n" + "\r\n";
				out.write(errorHeaders.getBytes(StandardCharsets.US_ASCII));
				out.write(errorBody.getBytes(StandardCharsets.UTF_8));
				out.flush();
				return; // Importante: Salimos aquí para no enviar el 200 OK de abajo
			}

			// 2) Favicon: servir el fichero real desde resources y salir
			if ("/favicon.ico".equals(path)) {
				serveFavicon(out);
				return;
			}

			// 3) Datos del cliente (Solo llega aquí si es una ruta válida 200 OK)
			String clientIp = clientSocket.getInetAddress().getHostAddress();
			int clientPort = clientSocket.getPort(); // puerto remoto del cliente
			String remote = clientSocket.getRemoteSocketAddress().toString(); // /IP:PUERTO

			long time = System.currentTimeMillis();
			String fecha = new SimpleDateFormat("dd/MM/yy HH:mm:ss").format(new Date(time));

			String body = "<html>" + "<head>" + "<link rel='icon' href='/favicon.ico'>"
					+ "<title>Programación de Servicios y Procesos</title>"

					+ "</head>" + "<body style='background-color: gray;'>" + "<h3 style='color:blue;'>Servidor OK</h3>"
					+ "<p>Path: " + path + "</p>" + "<p>Server: " + fecha + "</p>"
					+ "<h3 style='color:blue;'>Servidor OK</h3>"
					+ "<div style='border: 1px solid black; padding: 10px; margin: 10px;'>" + mensajeCentral + "</div>"
					+ "<p>Path: " + path + "</p>" + "<p>Hilo: " + Thread.currentThread().getName() + "</p>"
					+ "<p>Cliente IP: " + clientIp + "</p>" + "<p>Cliente puerto: " + clientPort + "</p>"
					+ "<p>Remote: " + remote + "</p>" + "</body></html>";

			byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);

			String headers = "HTTP/1.1 200 OK\r\n" + "Content-Type: text/html; charset=UTF-8\r\n" + "Content-Length: "
					+ bodyBytes.length + "\r\n" + "Connection: close\r\n" + "\r\n";

			out.write(headers.getBytes(StandardCharsets.US_ASCII));
			out.write(bodyBytes);
			out.flush();

			// Log: ignorar favicon (ya se devuelve arriba) y registrar petición normal
			System.out.println("[" + Thread.currentThread().getName() + "] " + requestLine);
			System.out.println("[" + Thread.currentThread().getName() + "] Cliente: " + remote);
			System.out.println("[" + Thread.currentThread().getName() + "] Petición procesada: " + fecha);
		}
	}

	/**
	 * Sirve el favicon real desde el classpath: src/main/resources/favicon.ico
	 */
	private void serveFavicon(OutputStream out) throws IOException {
		try (InputStream iconStream = HiloPorClienteServidor.class.getResourceAsStream("/favicon.ico")) {

			if (iconStream == null) {
				out.write(("HTTP/1.1 404 Not Found\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
				out.flush();
				return;
			}

			byte[] iconBytes = iconStream.readAllBytes();

			String headers = "HTTP/1.1 200 OK\r\n" + "Content-Type: image/x-icon\r\n" + "Content-Length: "
					+ iconBytes.length + "\r\n" + "Connection: close\r\n" + "\r\n";

			out.write(headers.getBytes(StandardCharsets.US_ASCII));
			out.write(iconBytes);
			out.flush();
		}
	}

	/**
	 * Comprueba si el servidor ha recibido orden de parar.
	 * 
	 * @return true si el servidor está detenido, false si sigue activo.
	 */
	private synchronized boolean isStopped() {
		return isStopped;
	}

	private void openServerSocket() {
		try {
			this.serversocket = new ServerSocket(this.serverPort);
		} catch (IOException ex) {
			throw new RuntimeException("Cannot open port " + serverPort, ex);
		}
	}

	public synchronized void stop() {
		this.isStopped = true;
		try {
			if (this.serversocket != null) {
				this.serversocket.close();
			}
		} catch (IOException e) {
			System.err.println(e);
		}
	}
}