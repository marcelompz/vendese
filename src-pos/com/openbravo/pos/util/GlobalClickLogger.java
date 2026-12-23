package com.openbravo.pos.util;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Registra globalmente, a nivel FINEST, todos los eventos de ratón de la
 * aplicacion Swing (panel, botones, etc.) para poder identificar acciones
 * que no producen ninguna respuesta visible.
 *
 * Uso: llamar {@link #install()} una vez al arranque (ver StartPOS.main).
 * Salida: {@code vendese-clicks.log} en el directorio del usuario + log
 * de la aplicacion en nivel FINE.
 */
public final class GlobalClickLogger {

    private static final Logger CLICKS = Logger.getLogger("com.openbravo.pos.clicks");
    private static final String FILE_NAME = "vendese-clicks.log";
    private static boolean installed = false;

    private GlobalClickLogger() {
    }

    public static synchronized void install() {
        if (installed) {
            return;
        }
        try {
            configureFileHandler();
            Toolkit.getDefaultToolkit().addAWTEventListener(new AWTEventListener() {
                @Override
                public void eventDispatched(AWTEvent event) {
                    if (!(event instanceof MouseEvent)) {
                        return;
                    }
                    try {
                        logClick((MouseEvent) event);
                    } catch (RuntimeException e) {
                        // Nunca interrumpir la aplicacion por el logger.
                    }
                }
            }, AWTEvent.MOUSE_EVENT_MASK);
            installed = true;
            CLICKS.log(Level.INFO, "GlobalClickLogger instalado (mask=MOUSE_EVENT_MASK)");
        } catch (Throwable t) {
            System.err.println("GlobalClickLogger no pudo instalarse: " + t);
        }
    }

    private static void configureFileHandler() {
        CLICKS.setLevel(Level.FINEST);
        CLICKS.setUseParentHandlers(false);
        for (java.util.logging.Handler h : CLICKS.getHandlers()) {
            h.close();
        }
        try {
            File dir = new File(System.getProperty("user.home"));
            FileHandler handler = new FileHandler(new File(dir, FILE_NAME).getAbsolutePath(),
                    2000000, 1, true);
            handler.setLevel(Level.FINEST);
            handler.setFormatter(new SimpleFormatter());
            CLICKS.addHandler(handler);
        } catch (IOException e) {
            System.err.println("No se pudo abrir " + FILE_NAME + ": " + e);
        }
    }

    public static synchronized void logAction(String message) {
        CLICKS.log(Level.FINEST, message);
        try {
            File dir = new File(System.getProperty("user.home"));
            java.io.FileWriter fw = new java.io.FileWriter(new File(dir, FILE_NAME), true);
            try {
                fw.write(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())
                        + " ACTION " + message + "\n");
            } finally {
                fw.close();
            }
        } catch (IOException e) {
            System.err.println("No se pudo escribir accion: " + e);
        }
    }

    private static void logClick(MouseEvent e) {
        Component c = e.getComponent();
        if (c == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("MOUSE ").append(eventName(e.getID()));
        sb.append(" component=").append(c.getClass().getName());
        sb.append(" name=").append(quote(btnName(c)));
        sb.append(" text=").append(quote(componentText(c)));
        sb.append(" tooltip=").append(quote(componentTooltip(c)));
        sb.append(" icon=").append(iconDescription(c));
        sb.append(" point=").append(e.getPoint())
          .append(" componentLoc=").append(e.getLocationOnScreen())
          .append(" visible=").append(c.isVisible())
          .append(" enabled=").append(c.isEnabled())
          .append(" parent=").append(parentOf(c));
        CLICKS.log(Level.FINEST, sb.toString());
    }

    private static String eventName(int id) {
        switch (id) {
            case MouseEvent.MOUSE_PRESSED:
                return "PRESSED";
            case MouseEvent.MOUSE_RELEASED:
                return "RELEASED";
            case MouseEvent.MOUSE_CLICKED:
                return "CLICKED";
            case MouseEvent.MOUSE_ENTERED:
                return "ENTERED";
            case MouseEvent.MOUSE_EXITED:
                return "EXITED";
            default:
                return "ID" + id;
        }
    }

    private static String componentText(Component c) {
        if (c instanceof javax.swing.AbstractButton) {
            javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
            Object txt = b.getText();
            if (txt != null) {
                return txt.toString();
            }
            Object icon = b.getIcon();
            return icon != null ? "icon:" + icon.getClass().getName() : "<no-text-no-icon>";
        }
        if (c instanceof javax.swing.JCheckBox) {
            return String.valueOf(((javax.swing.JCheckBox) c).isSelected());
        }
        if (c instanceof javax.swing.JMenuItem) {
            return String.valueOf(((javax.swing.JMenuItem) c).getText());
        }
        if (c instanceof Container) {
            return "container";
        }
        return c.toString();
    }

    private static String hasIcon(Component c) {
        if (c instanceof javax.swing.AbstractButton) {
            return ((javax.swing.AbstractButton) c).getIcon() != null ? "true" : "false";
        }
        return "false";
    }

    private static String btnName(Component c) {
        if (c instanceof javax.swing.AbstractButton) {
            return String.valueOf(((javax.swing.AbstractButton) c).getName());
        }
        return "";
    }

    private static String componentTooltip(Component c) {
        if (c instanceof javax.swing.AbstractButton) {
            return String.valueOf(((javax.swing.AbstractButton) c).getToolTipText());
        }
        return "";
    }

    private static String iconDescription(Component c) {
        if (!(c instanceof javax.swing.AbstractButton)) {
            return "false";
        }
        javax.swing.AbstractButton b = (javax.swing.AbstractButton) c;
        if (b.getIcon() == null) {
            return "false";
        }
        javax.swing.Icon icon = b.getIcon();
        if (icon instanceof javax.swing.ImageIcon) {
            String desc = ((javax.swing.ImageIcon) icon).getDescription();
            return desc != null ? "true:" + desc : "true:" + icon.getClass().getSimpleName();
        }
        return "true:" + icon.getClass().getSimpleName();
    }

    private static String quote(String s) {
        if (s == null) {
            return "null";
        }
        String t = s.replace("\n", "\\n").replace("\r", "\\r");
        return t.length() > 120 ? t.substring(0, 120) + "..." : t;
    }

    private static String parentOf(Component c) {
        Component p = (c instanceof Container) ? ((Container) c).getParent() : null;
        return p == null ? "null" : p.getClass().getName();
    }
}