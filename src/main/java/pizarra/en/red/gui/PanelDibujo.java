package pizarra.en.red.gui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pizarra.en.red.objetos.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class PanelDibujo extends JPanel  {
    private static final Logger logger = LogManager.getRootLogger();
    private ListaFiguras local, remoto;
    private String figura = "CUADRADO";
    private VentanaDibujo ventana;

    int x1, y1;

    public PanelDibujo(ListaFiguras local, ListaFiguras remoto, VentanaDibujo ventana) {

        this.local = local;
        this.remoto = remoto;
        this.ventana = ventana;

        setBackground(Color.WHITE);

        addMouseListener(new MouseAdapter() {

            @Override
            public void mousePressed(MouseEvent e) {
                x1 = e.getX();
                y1 = e.getY();

            }

            @Override
            public void mouseReleased(MouseEvent e) {

                int x2 = e.getX();
                int y2 = e.getY();

                Figura nueva = null;

                if (figura.equals("CUADRADO"))
                    nueva = new Cuadrado(x1, y1, x2 - x1, y2 - y1);

                else if (figura.equals("CIRCULO"))
                    nueva = new Circulo(x1, y1, x2 - x1);

                else if (figura.equals("LINEA"))
                    nueva = new Linea(x1, y1, x2, y2);

                if (nueva != null) {

                    // guardar en lista local
                    local.agregar(nueva);
                    logger.info("FIGURA CREADA: " + nueva.serializar());

                    // enviar por red (si hay conexión)
                    PanelDibujo.this.ventana.enviarFigura(nueva);
                }
                setFocusable(true);
                requestFocus();
                repaint();
            }
        });
    }

    // cambiar herramienta de figura
    public void setFigura(String m) {
        figura = m;
    }

    public void limpiar() {
        local.limpiar();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // LOCAL
        g.setColor(Color.BLUE);
        for (Figura f : local.getFiguras()) {
            dibujar(g, f);
        }

        // REMOTO
        g.setColor(Color.RED);
        for (Figura f : remoto.getFiguras()) {
            dibujar(g, f);
        }
    }

    private void dibujar(Graphics g, Figura f) {

        if (f instanceof Cuadrado c)
            g.drawRect(c.getX(), c.getY(), c.getAncho(), c.getAlto());

        else if (f instanceof Circulo c)
            g.drawOval(c.getX(), c.getY(), c.getDiametro(), c.getDiametro());

        else if (f instanceof Linea l)
            g.drawLine(l.getX(), l.getY(), l.getX2(), l.getY2());

    }
}

