package app;

import ui.BattleGUI;

import javax.swing.*;

public class GuiMain {
    public static void main(String[] args) {
        // увімкнути нативний вигляд
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new BattleGUI().setVisible(true));
    }
}
