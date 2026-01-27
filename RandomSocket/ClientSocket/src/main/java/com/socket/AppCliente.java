package com.socket;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class AppCliente {

    // CAMBIA ESTO POR LA IP DE TU LINUX
    private static final String HOST = "192.168.1.103"; 
    private static final int PORT = 7777;

    public static void main(String[] args) {
        System.out.println("--- CLIENTE POKÉMON ---");

        try (Socket socket = new Socket(HOST, PORT);
             PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("Conectado. Esperando instrucciones...");

            String mensajeServer;
            // Leemos constantemente lo que nos manda el servidor
            while ((mensajeServer = entrada.readLine()) != null) {

                // Si el servidor nos dice "ESCRIBE_AHORA", activamos el teclado
                if (mensajeServer.equals("ESCRIBE_AHORA")) {
                    System.out.print("Tu respuesta >> ");
                    String respuesta = scanner.nextLine();
                    salida.println(respuesta);
                } 
                // Si el servidor nos dice "GANASTE", terminamos
                else if (mensajeServer.equals("GANASTE")) {
                    System.out.println(entrada.readLine()); // Imprime el mensaje de victoria que viene después
                    break;
                }
                // Cualquier otro mensaje (Pistas, Saludos, etc.), solo lo mostramos
                else {
                    System.out.println("[Juego]: " + mensajeServer);
                }
            }
            
            System.out.println("Fin del juego.");

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}