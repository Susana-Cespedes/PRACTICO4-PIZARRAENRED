package pizarra.en.red;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pizarra.en.red.objetos.*;

import java.io.*;
import java.net.Socket;

public class ProtocoloDibujo implements Runnable {
    private static final Logger logger = LogManager.getRootLogger();
    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter salida;
    private ListaFiguras lista;
    private ServidorDibujo servidor;

    public ProtocoloDibujo(Socket socket, ListaFiguras lista, ServidorDibujo srv) throws Exception {
        this.socket = socket;
        this.lista = lista;
        this.servidor = srv;

        entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        salida = new PrintWriter(socket.getOutputStream(), true);
    }

    public void run() {
        try {
            boolean fin = false;

            while (!fin) {

                String cmd = entrada.readLine();
                logger.info("CMD RECIBIDO: " + cmd);
                if (cmd.equals("HOLA")) {
                    salida.println("OK");
                }

                else if (cmd.equals("LISTA")) {
                    salida.println(lista.size());

                    for (Figura f : lista.getFiguras()) {
                        salida.println(f.serializar());
                    }
                }

                // AQUÍ VA FIGURA
                else if (cmd.equals("FIGURA")) {

                    salida.println("OK");

                    String figura = entrada.readLine();
                    procesar(figura);
                    logger.info("REENVIANDO: " + figura);

                    servidor.enviarATodos("FIGURA", socket);
                    servidor.enviarATodos(figura, socket);

                    salida.println("OK");
                }



                else if (cmd.equals("CHAU")) {
                    salida.println("OK");
                    fin = true;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            logger.warn("ERROR ");
        }
    }
    private void procesar(String l) {

        String[] p = l.split(" ");

        if (p[0].equals("CUADRADO")) {
            lista.agregar(new Cuadrado(
                    Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]),
                    Integer.parseInt(p[3]),
                    Integer.parseInt(p[4])
            ));
        }

        else if (p[0].equals("CIRCULO")) {
            lista.agregar(new Circulo(
                    Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]),
                    Integer.parseInt(p[3])
            ));
        }

        else if (p[0].equals("LINEA")) {
            lista.agregar(new Linea(
                    Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]),
                    Integer.parseInt(p[3]),
                    Integer.parseInt(p[4])
            ));
        }
    }
}