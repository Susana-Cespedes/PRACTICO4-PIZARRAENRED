package pizarra.en.red;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pizarra.en.red.gui.VentanaDibujo;
import pizarra.en.red.listas.Lista;
import pizarra.en.red.objetos.ListaFiguras;


import java.io.PrintWriter;
import java.net.*;

public class ServidorDibujo {
    private static final Logger logger = LogManager.getRootLogger();
    private ServerSocket server;

    private Lista<Socket> clientes = new Lista<>(); // lista de clientes
    private VentanaDibujo ventana;

    private ListaFiguras lista;

    public ServidorDibujo(int puerto, VentanaDibujo ventana, ListaFiguras lista) throws Exception {
        server = new ServerSocket(puerto);
        this.ventana = ventana;
        this.lista = lista; // MISMA LISTA
    }

    public void iniciar() throws Exception {

        while (true) {
            Socket cliente = server.accept();
            logger.info("Cliente conectado");

            if (ventana != null) {
                ventana.clienteConectado();
            }

            // GUARDAR SOCKET
            clientes.insertar(cliente);

            new Thread(new ProtocoloDibujo(cliente, lista, this)).start();
        }
    }

    public void enviarATodos(String msg, Socket emisor) {
        logger.info("REENVIANDO A CLIENTES...");

        for (Socket c : clientes) {

            try {
                if (c != emisor) {

                    PrintWriter out = new PrintWriter(
                            c.getOutputStream(), true
                    );

                    out.println(msg);
                }

            } catch (Exception e) {
                e.printStackTrace();
                logger.warn("ERROR AL ENVIAR ");
            }
        }
    }
}
