package joxvrenstudios.matricula_mvc;

import Vista_Principal.Menu_Principal;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import joxvrenstudios.matricula_mvc.controlador.ControladorMatricula;
import joxvrenstudios.matricula_mvc.modelo.Conexion;

public final class Matricula_MVC {
    private Matricula_MVC() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException error) {
                // Swing conserva su apariencia predeterminada.
            }

            try {
                ControladorMatricula controlador = new ControladorMatricula(new Conexion());
                new Menu_Principal(controlador).setVisible(true);
            } catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(null, error.getMessage(),
                        "Configuración de matrícula", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
