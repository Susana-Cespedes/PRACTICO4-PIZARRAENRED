package pizarra.en.red.gui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pizarra.en.red.objetos.*;
import pizarra.en.red.ServidorDibujo;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;

public class VentanaDibujo extends JFrame  {
    private static final Logger logger = LogManager.getRootLogger();
    private ListaFiguras ListaFigurasLocal = new ListaFiguras();
    private ListaFiguras ListaFigurasRemoto = new ListaFiguras();

    private PanelDibujo panel;
    private JDialog dialogoEspera;

    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;

    public VentanaDibujo() {

        setTitle("Pizarra en Red");
        setSize(800, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        panel = new PanelDibujo(ListaFigurasLocal, ListaFigurasRemoto,this);

        setJMenuBar(menu());
        add(toolbar(), BorderLayout.NORTH);
        add(panel, BorderLayout.CENTER);

        setVisible(true);
    }

    private JMenuBar menu() {

        JMenuBar menuBar = new JMenuBar();
        JMenu archivo = new JMenu("Archivo");

        JMenuItem servidor = new JMenuItem("Comenzar Servidor");
        JMenuItem conectar = new JMenuItem("Conectar");
        JMenuItem limpiar = new JMenuItem("Limpiar");
        JMenuItem salir = new JMenuItem("Salir");

        servidor.addActionListener(e -> iniciarServidor());
        conectar.addActionListener(e -> conectar());
        limpiar.addActionListener(e -> panel.limpiar());
        salir.addActionListener(e -> System.exit(0));

        archivo.add(servidor);
        archivo.add(conectar);
        archivo.add(limpiar);
        archivo.addSeparator();
        archivo.add(salir);

        menuBar.add(archivo);

        return menuBar;
    }

    private JToolBar toolbar() {

        JToolBar toolBar = new JToolBar();

        JButton cuadrado = new JButton("Cuadrado");
        JButton circulo = new JButton("Círculo");
        JButton linea = new JButton("Línea");

        cuadrado.addActionListener(e -> panel.setFigura("CUADRADO"));
        circulo.addActionListener(e -> panel.setFigura("CIRCULO"));
        linea.addActionListener(e -> panel.setFigura("LINEA"));

        toolBar.add(cuadrado);
        toolBar.add(circulo);
        toolBar.add(linea);

        return toolBar;
    }
    private void iniciarServidor() {

        mostrarVentanaEspera();

        new Thread(() -> {
            try {
                new ServidorDibujo(5000, this, ListaFigurasLocal).iniciar();
                logger.info("INICIAR SERVIDOR ");
            } catch (Exception e) {
                e.printStackTrace();
                logger.warn("ERROR AL INICIAR SERVIDOR ");
            }
        }).start();
    }

    private void conectar() {

        JTextField puertoField = new JTextField("5000");

        JPanel panelInput = new JPanel(new GridLayout(2, 1));
        panelInput.add(new JLabel("Puerto:"));
        panelInput.add(puertoField);

        int opcion = JOptionPane.showConfirmDialog(
                this,
                panelInput,
                "Conectar a servidor",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (opcion == JOptionPane.OK_OPTION) {

            try {
                int puerto = Integer.parseInt(puertoField.getText());

                conectarServidor("localhost", puerto);

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Puerto inválido");
                logger.warn("PUERTO INVALIDO ");
            }
        }
    }
    private void conectarServidor(String host, int puerto) {
        try {
            socket = new Socket(host, puerto);

            entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            salida = new PrintWriter(socket.getOutputStream(), true);

            // PROTOCOLO
            salida.println("HOLA");
            entrada.readLine();

            salida.println("LISTA");
            int n = Integer.parseInt(entrada.readLine());

            ListaFigurasRemoto.limpiar();

            for (int i = 0; i < n; i++) {
                String linea = entrada.readLine();
                procesarFigura(linea, ListaFigurasRemoto); // LISTA
            }


            panel.repaint();

            JOptionPane.showMessageDialog(this, "Conectado correctamente ✅");
            logger.info("ENVIANDO LISTA LOCAL AL SERVIDOR ");
            new Thread(() -> escucharServidor()).start();
            for (Figura f : ListaFigurasLocal.getFiguras()) {
                logger.info("MANDANDO: " + f.serializar());
                enviarFigura(f);
            }

        } catch (Exception e) {
            e.printStackTrace();
            logger.warn("ERROR AL CONECTAR SERVIDOR ");
        }
    }

    private void escucharServidor() {

        try {
            String linea;

            logger.info("ESCUCHANDO SERVIDOR...");

            while ((linea = entrada.readLine()) != null) {

                logger.info("RECIBIDO: " + linea);

                if (!linea.equals("FIGURA")) {
                    continue;
                }

                // SI ES FIGURA → LA SIGUIENTE LÍNEA ES LA FIGURA REAL
                String figura = entrada.readLine();

                if (figura == null) continue;

                logger.info("FIGURA: " + figura);

                procesarFigura(figura, ListaFigurasRemoto);

                SwingUtilities.invokeLater(() -> panel.repaint());
            }

        } catch (Exception e) {
            e.printStackTrace();
            logger.warn("ERROR AL ESCUCHAR SERVIDOR ");
        }
    }



    private void procesarFigura(String l, ListaFiguras destino) {

        String[] p = l.split(" ");

        Figura nueva = null;

        if (p[0].equals("CUADRADO")) {
            nueva = new Cuadrado(
                    Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]),
                    Integer.parseInt(p[3]),
                    Integer.parseInt(p[4])
            );
        }

        else if (p[0].equals("CIRCULO")) {
            nueva = new Circulo(
                    Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]),
                    Integer.parseInt(p[3])
            );
        }

        else if (p[0].equals("LINEA")) {
            nueva = new Linea(
                    Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]),
                    Integer.parseInt(p[3]),
                    Integer.parseInt(p[4])
            );
        }

        //CONTROL DE DUPLICADOS
        if (nueva != null) {

            // SI YA ESTÁ EN LOCAL → IGNORAR
            if (ListaFigurasLocal.contiene(nueva)) {
                return;
            }

            // EVITA DUPLICADOS
            if (!destino.contiene(nueva)) {
                destino.agregar(nueva);
            }
        }
    }


    private void mostrarVentanaEspera() {

        dialogoEspera = new JDialog(this, "Servidor", false);

        JLabel label = new JLabel("Esperando conexión...");
        label.setHorizontalAlignment(SwingConstants.CENTER);

        dialogoEspera.add(label);
        dialogoEspera.setSize(250, 100);
        dialogoEspera.setLocationRelativeTo(this);

        dialogoEspera.setVisible(true);
    }
    public void clienteConectado() {

        SwingUtilities.invokeLater(() -> {
            if (dialogoEspera != null) {
                dialogoEspera.dispose(); //  CIERRA LA VENTANA
            }
        });
    }
    public void enviarFigura(Figura f) {

        try {

            if (salida == null) {
                logger.info("NO HAY CONEXIÓN, NO SE ENVÍA ");
                return;
            }
            logger.info("ENVIANDO FIGURA: " + f.serializar());

            // SOLO ENVÍA
            salida.println("FIGURA");
            salida.println(f.serializar());

        } catch (Exception e) {
            e.printStackTrace();
            logger.warn("ERROR AL ENVIAR FIGURA ");
        }
    }
}

