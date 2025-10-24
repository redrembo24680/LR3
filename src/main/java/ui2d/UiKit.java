package ui2d;

import javax.swing.*;
import java.awt.*;

public final class UiKit {
    private UiKit(){}

    // Кольори теми
    public static final Color BG_DARK   = new Color(18,18,22);
    public static final Color SURFACE   = new Color(28,30,36);
    public static final Color ACCENT    = new Color(120,160,255);
    public static final Color OK        = new Color(60,200,120);
    public static final Color WARN      = new Color(255,170,70);
    public static final Color DANGER    = new Color(235,90,90);
    public static final Color TEXT_DIM  = new Color(210,210,220);
    public static final Color TEXT_MUT  = new Color(160,165,175);

    public static void installLAF() {
        UIManager.put("Panel.background", BG_DARK);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("List.background", SURFACE);
        UIManager.put("List.foreground", TEXT_DIM);
        UIManager.put("List.selectionBackground", new Color(60,70,90));
        UIManager.put("List.selectionForeground", Color.WHITE);
        UIManager.put("ScrollPane.background", BG_DARK);
        UIManager.put("Label.foreground", TEXT_DIM);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", TEXT_DIM);
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.foreground", TEXT_DIM);
    }

    public static GradientPaint verticalGlass(int x, int y, int w, int h, Color base) {
        return new GradientPaint(0, y, brighten(base, 0.15f), 0, y+h, darken(base, 0.15f));
    }

    public static Color darken(Color c, float k)  { return new Color(
            Math.max(0,(int)(c.getRed()*(1-k))),
            Math.max(0,(int)(c.getGreen()*(1-k))),
            Math.max(0,(int)(c.getBlue()*(1-k)))); }
    public static Color brighten(Color c, float k){ return new Color(
            Math.min(255,(int)(c.getRed()*(1+k))),
            Math.min(255,(int)(c.getGreen()*(1+k))),
            Math.min(255,(int)(c.getBlue()*(1+k)))); }
}
