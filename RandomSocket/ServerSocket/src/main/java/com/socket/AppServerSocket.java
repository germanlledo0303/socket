package com.socket;

import com.github.javafaker.Faker;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Locale;

public class AppServerSocket {

    private final static int PORT = 7777;

    public static void main(String[] args) {
        System.out.println("--- SERVIDOR INICIADO ---");
        
        Faker faker = new Faker(new Locale("es"));

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            
            while (true) {
                System.out.println("Esperando a un jugador...");
                Socket client = serverSocket.accept();
                System.out.println("Jugador conectado.");
               
                try {
                    PrintWriter salida = new PrintWriter(client.getOutputStream(), true);
                    BufferedReader entrada = new BufferedReader(new InputStreamReader(client.getInputStream()));
                    
                    int intentos = 0; // Contador de fallos

                    // 1. Generar Pokémon
                    String pokemon = faker.pokemon().name().toUpperCase();
                    System.out.println("El Pokémon secreto es: " + pokemon); 

                    // 2. Saludo inicial
                    salida.println("¡Bienvenido! Adivina el Pokémon.");
                    salida.println("Pista: Tiene " + pokemon.length() + " letras.");

                    boolean acertado = false;
                    while (!acertado) {
                        salida.println("ESCRIBE_AHORA"); 

                        String intento = entrada.readLine();
                        
                        if (intento == null) break; 

                        if (intento.trim().toUpperCase().equals(pokemon)) {
                            salida.println("GANASTE");
                            salida.println("¡Correcto! Era " + pokemon);
                            salida.println("Lo has conseguido en " + (intentos + 1) + " intentos.");
                            acertado = true;
                        } else {
                            intentos++;
                            
                            salida.println("FALLASTE");
                            
                            // Calculamos cuántas letras mostrar. 
                            //Math.min evita que intentemos mostrar más letras de las que tiene la palabra 
                            int letrasAMostrar = Math.min(intentos, pokemon.length());
                            
                            // Usamos substring para mostrar desde la letra 0 hasta el número de intentos
                            String pista = pokemon.substring(0, letrasAMostrar);
                            
                            salida.println("Incorrecto. Pista: Empieza por '" + pista + "...'");
                        }
                    }

                } catch (Exception e) {
                    System.err.println("Error durante el juego: " + e.getMessage());
                } finally {
                    client.close();
                    System.out.println("Jugador desconectado.\n");
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}