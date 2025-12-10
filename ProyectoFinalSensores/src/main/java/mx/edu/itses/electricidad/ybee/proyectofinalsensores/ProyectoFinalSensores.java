package mx.edu.itses.electricidad.ybee.ProyectoFinalSensores;

import com.fazecast.jSerialComm.SerialPort;
import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.util.Scanner;

public class ProyectoFinalSensores extends JFrame {

    private SerialPort PuertoArduino;
    private JLabel PanelGIF;
    
    private static final String GIF_NORMAL = "/normal.gif"; 
    private static final String GIF_MOVER = "/moving.gif";
    private static final String GIF_LUZ_ALTA = "/luz_alta.gif";
    private static final String GIF_LUZ_BAJA = "/luz_baja.gif";

    long UltimaPosicion = 0; 
    
    public ProyectoFinalSensores() {
        super("Micrometro Digital");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 500); 
        
        PanelGIF = new JLabel(cargarGIF(GIF_NORMAL), SwingConstants.CENTER);
        add(PanelGIF, BorderLayout.CENTER);

        conectar();
        setVisible(true);
    }

    private ImageIcon cargarGIF(String ruta) {
        java.net.URL urlImagen = Thread.currentThread().getContextClassLoader().getResource(ruta.substring(1));
        
        if (urlImagen == null) {
            System.err.println("ERROR: No se pudo cargar el recurso: " + ruta);
            return null;
        }
        return new ImageIcon(urlImagen);
    }

    private void conectar() {
        PuertoArduino = SerialPort.getCommPort("COM5"); 
        PuertoArduino.setBaudRate(9600);

        if (!PuertoArduino.openPort()) {
            System.err.println("ERROR: No se pudo abrir el puerto.");
            return;
        }

        PuertoArduino.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);
        new Thread(this::leerDatosSeriales).start();
    }
    
    private void leerDatosSeriales() {
        try (InputStream Entrada = PuertoArduino.getInputStream();
             Scanner Lector = new Scanner(Entrada)) {
            
            while (Lector.hasNextLine()) {
                String Linea = Lector.nextLine().trim();
                if (Linea.startsWith("POS:")) {
                    SwingUtilities.invokeLater(() -> procesarDatos(Linea));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void procesarDatos(String Datos) {
        try {
            long Pos = 0;
            int LDR = 0;
            boolean PosCambio = false; 

            String[] Partes = Datos.split(",");
            for (String Parte : Partes) {
                if (Parte.startsWith("POS:")) {
                    Pos = Long.parseLong(Parte.substring(4));
                } else if (Parte.startsWith("LDR:")) {
                    LDR = Integer.parseInt(Parte.substring(4));
                }
            }
            
            if (Pos != UltimaPosicion) {
                PosCambio = true;
            }

            String GIFActual = ((ImageIcon) PanelGIF.getIcon()).getDescription();

            if (LDR < 300) { 
                actualizarGIF(GIF_LUZ_BAJA);
            } else if (LDR > 700) { 
                actualizarGIF(GIF_LUZ_ALTA);
            } 
            
            else if (PosCambio) { 
                actualizarGIF(GIF_MOVER);
            }
            
            else {
                actualizarGIF(GIF_NORMAL);
            }
            
            UltimaPosicion = Pos; 

        } catch (Exception e) {
            System.err.println("Error de Parseo en línea: " + Datos);
        }
    }
    
    private void actualizarGIF(String rutaGIF) {
        if (!rutaGIF.equals(((ImageIcon) PanelGIF.getIcon()).getDescription())) {
            PanelGIF.setIcon(cargarGIF(rutaGIF));
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ProyectoFinalSensores::new);
    }
}