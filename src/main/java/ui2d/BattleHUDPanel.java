package ui2d;

import droid.Droid;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Бокова панель HUD для відображення складу команди.
 * Показує картки бійців: іконка класу, ім'я, тип, HP та EN.
 * Активний боєць підсвічується пульсацією.
 */
public class BattleHUDPanel extends JPanel {

    private final boolean leftSide;       // true: команда зліва, false: справа
    private List<Droid> team;             // поточний склад
    private String activeName = null;     // ім'я активного бійця
    private float pulse = 0f;             // для анімації підсвітки
    private final Timer pulseTimer;

    public BattleHUDPanel(boolean leftSide) {
        this.leftSide = leftSide;
        setOpaque(false);
        setPreferredSize(new Dimension(230, 10));

        // Легка пульсація обводки активного бійця
        pulseTimer = new Timer(30, e -> {
            pulse += 0.06f;
            if (pulse > Math.PI * 2) pulse -= Math.PI * 2;
            if (activeName != null) repaint();
        });
        pulseTimer.start();
    }

    /** Встановити команду для панелі */
    public void setTeam(List<Droid> team) {
        this.team = team;
        repaint();
    }

    /** Підсвітити активного бійця за ім'ям (null — прибрати підсвітку) */
    public void setActive(String name) {
        this.activeName = name;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (team == null || team.isEmpty()) {
            drawEmptyState((Graphics2D) g);
            return;
        }

        Graphics2D gg = (Graphics2D) g.create();
        gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int pad = 12;
        int y = pad;
        int cardH = 78;
        int w = getWidth();
        int cardW = w - pad * 2;

        for (Droid d : team) {
            drawCard(gg, pad, y, cardW, cardH, d, d.getName().equals(activeName));
            y += cardH + 10;
        }

        gg.dispose();
    }

    private void drawEmptyState(Graphics2D g) {
        g.setFont(getFont().deriveFont(Font.BOLD, 14f));
        g.setColor(new Color(255, 255, 255, 180));
        String txt = leftSide ? "Команда A порожня" : "Команда B порожня";
        int w = g.getFontMetrics().stringWidth(txt);
        g.drawString(txt, (getWidth() - w) / 2, 28);
    }

    private void drawCard(Graphics2D g, int x, int y, int w, int h, Droid d, boolean active) {
        // Плитка-картка
        Color base = UiKit.SURFACE;
        g.setPaint(UiKit.verticalGlass(x, y, w, h, base));
        g.fillRoundRect(x, y, w, h, 16, 16);

        // Обводка + пульсація для активного
        if (active) {
            float glow = 0.35f + 0.25f * (float) Math.sin(pulse);
            g.setColor(new Color(120, 160, 255, (int) (255 * glow)));
            g.setStroke(new BasicStroke(3.0f));
        } else {
            g.setColor(new Color(0, 0, 0, 130));
            g.setStroke(new BasicStroke(1.2f));
        }
        g.drawRoundRect(x, y, w, h, 16, 16);

        // Іконка класу
        int ico = 46;
        int ix = x + 12;
        int iy = y + (h - ico) / 2;
        g.setColor(classColor(d.getType()));
        g.fillRoundRect(ix, iy, ico, ico, 12, 12);
        g.setColor(new Color(0, 0, 0, 120));
        g.drawRoundRect(ix, iy, ico, ico, 12, 12);

        // Текст: ім'я + тип
        int tx = ix + ico + 10;
        g.setColor(Color.WHITE);
        g.setFont(getFont().deriveFont(Font.BOLD, 14f));
        g.drawString(d.getName(), tx, y + 22);

        g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        g.setColor(UiKit.TEXT_MUT);
        g.drawString("[" + d.getType() + "] ARM " + armorPercent(d) + "%", tx, y + 38);

        // Бари: HP і EN
        int barW = w - (tx - x) - 14;
        drawHpBar(g, tx, y + h - 28, barW, 10, d);
        drawEnBar(g, tx, y + h - 14, barW, 7, d);
    }

    private void drawHpBar(Graphics2D g, int x, int y, int w, int h, Droid d) {
        double k = clamp(d.getHealth() / (double) d.getMaxHealth());
        // тінь/фон
        g.setColor(new Color(0, 0, 0, 140));
        g.fillRoundRect(x - 1, y - 1, w + 2, h + 2, 8, 8);
        g.setColor(new Color(55, 60, 68));
        g.fillRoundRect(x, y, w, h, 8, 8);
        // наповнення
        g.setColor(new Color((int) ((1 - k) * 220), (int) (k * 190), 0));
        g.fillRoundRect(x, y, (int) (w * k), h, 8, 8);

        // цифри праворуч
        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g.setColor(Color.WHITE);
        String hp = d.getHealth() + "/" + d.getMaxHealth();
        g.drawString(hp, x + w - g.getFontMetrics().stringWidth(hp), y - 2);
    }

    private void drawEnBar(Graphics2D g, int x, int y, int w, int h, Droid d) {
        int maxEn = safeMaxEnergy(d);
        double k = maxEn == 0 ? 0 : clamp(d.getEnergy() / (double) maxEn);

        g.setColor(new Color(0, 0, 0, 140));
        g.fillRoundRect(x - 1, y - 1, w + 2, h + 2, 8, 8);
        g.setColor(new Color(55, 60, 68));
        g.fillRoundRect(x, y, w, h, 8, 8);

        g.setColor(new Color(110, 170, 255));
        g.fillRoundRect(x, y, (int) (w * k), h, 8, 8);
    }

    // ——— helpers ———

    private Color classColor(String type) {
        return switch (type) {
            case "Warrior" -> new Color(210, 90, 60);
            case "Sniper"  -> new Color(90, 160, 230);
            case "Healer"  -> new Color(70, 190, 110);
            default        -> new Color(150, 150, 170);
        };
    }

    private int armorPercent(Droid d) {
        // armor приватний у базі — показуємо приблизну візуалізацію за типом
        return switch (d.getType()) {
            case "Warrior" -> 20;
            case "Sniper"  -> 10;
            case "Healer"  -> 8;
            default        -> 0;
        };
    }

    private int safeMaxEnergy(Droid d) {
        try {
            return d.getMaxEnergy(); // потребує геттера у Droid
        } catch (Throwable t) {
            // якщо геттера нема — показати лише фон
            return 100;
        }
    }

    private double clamp(double v) { return Math.max(0, Math.min(1, v)); }
}
