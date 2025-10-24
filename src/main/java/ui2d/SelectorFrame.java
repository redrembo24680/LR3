package ui2d;

import arena.Arena;
import arena.Presets;
import battle.AdvancedBattleEngine;
import droid.*;
import strategy.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Вибір складів, арени та стратегій; запуск вікна бою і рушія. */
public class SelectorFrame extends JFrame {

    private final DefaultListModel<Droid> poolModel  = new DefaultListModel<>();
    private final DefaultListModel<Droid> teamAModel = new DefaultListModel<>();
    private final DefaultListModel<Droid> teamBModel = new DefaultListModel<>();

    private final JList<Droid> poolList  = new JList<>(poolModel);
    private final JList<Droid> teamAList = new JList<>(teamAModel);
    private final JList<Droid> teamBList = new JList<>(teamBModel);

    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{"Warrior","Sniper","Healer"});
    private final JTextField nameField = new JTextField("Unit" + (int)(Math.random()*100), 12);

    private final JComboBox<String> arenaBox = new JComboBox<>(new String[]{
            "Training — (×1.0 dmg, ×1.0 heal, +0 EN)",
            "Sandstorm — (×0.85 dmg, ×1.15 heal, +2 EN)",
            "CryoDome — (×1.15 dmg, ×0.9 heal, +4 EN)"
    });
    private final JComboBox<String> stratABox = new JComboBox<>(new String[]{"Random target", "Focus lowest HP", "Round-robin"});
    private final JComboBox<String> stratBBox = new JComboBox<>(new String[]{"Random target", "Focus lowest HP", "Round-robin"});

    public SelectorFrame() {
        super("Droid Battle — Вибір команд");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout(10,10));

        getContentPane().add(buildTopBar(), BorderLayout.NORTH);
        getContentPane().add(buildCenter(), BorderLayout.CENTER);
        getContentPane().add(buildBottomBar(), BorderLayout.SOUTH);

        demo();
        decorateLists();
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        top.setBorder(BorderFactory.createTitledBorder("Створити дроїда"));
        top.add(new JLabel("Тип:"));     top.add(typeBox);
        top.add(new JLabel("Ім'я:"));    nameField.setColumns(12); top.add(nameField);
        JButton addBtn = new JButton("Додати в пул");
        addBtn.addActionListener(e -> {
            String type = (String) typeBox.getSelectedItem();
            String name = nameField.getText().trim();
            if (name.isEmpty()) { JOptionPane.showMessageDialog(this,"Введіть ім'я"); return; }
            poolModel.addElement(createDroid(type, name));
            nameField.setText("Unit" + (int)(Math.random()*100));
        });
        JButton clearBtn = new JButton("Очистити пул"); clearBtn.addActionListener(e -> poolModel.clear());
        top.add(addBtn); top.add(clearBtn);
        return top;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6,6,6,6); c.fill = GridBagConstraints.BOTH; c.weighty = 1;

        c.gridx=0; c.gridy=0; c.weightx=0.42; center.add(wrapList("Пул дроїдів", poolList), c);
        c.gridx=1; c.weightx=0.08;            center.add(moveButtons(), c);
        c.gridx=2; c.weightx=0.25;            center.add(wrapList("Команда A", teamAList), c);
        c.gridx=3; c.weightx=0.25;            center.add(wrapList("Команда B", teamBList), c);

        return center;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8); c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx=0; c.gridy=0; c.weightx=1.0;
        JPanel arenaPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        arenaPanel.setBorder(BorderFactory.createTitledBorder("Арена"));
        arenaPanel.add(new JLabel("Тип арени:"));
        arenaBox.setSelectedIndex(2);
        arenaPanel.add(arenaBox);
        bottom.add(arenaPanel, c);

        c.gridx=0; c.gridy=1;
        JPanel stratPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        stratPanel.setBorder(BorderFactory.createTitledBorder("Стратегії вибору цілі"));
        stratPanel.add(new JLabel("Команда A:")); stratPanel.add(stratABox);
        stratPanel.add(Box.createHorizontalStrut(16));
        stratPanel.add(new JLabel("Команда B:")); stratPanel.add(stratBBox);
        bottom.add(stratPanel, c);

        c.gridx=0; c.gridy=2;
        JPanel startPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton start = new JButton("Почати бій");
        start.setFont(start.getFont().deriveFont(Font.BOLD, 16f));
        start.addActionListener(e -> startBattle());
        startPanel.add(start);
        bottom.add(startPanel, c);

        return bottom;
    }

    private JPanel wrapList(String title, JList<Droid> list) {
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setCellRenderer(new DroidCell());
        JScrollPane sp = new JScrollPane(list);
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(sp, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        JButton up = new JButton("▲");    up.addActionListener(e -> moveIndex(list, -1));
        JButton down = new JButton("▼");  down.addActionListener(e -> moveIndex(list, +1));
        JButton remove = new JButton("✕"); remove.addActionListener(e -> removeSelected(list));
        controls.add(up); controls.add(down); controls.add(remove);
        p.add(controls, BorderLayout.SOUTH);
        return p;
    }

    private JPanel moveButtons() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JButton toA = new JButton("→ A");
        JButton toB = new JButton("→ B");
        JButton back = new JButton("← Пул");
        toA.addActionListener(e -> moveSelected(poolList, teamAModel));
        toB.addActionListener(e -> moveSelected(poolList, teamBModel));
        back.addActionListener(e -> { moveSelected(teamAList, poolModel); moveSelected(teamBList, poolModel); });
        p.add(Box.createVerticalStrut(12)); p.add(toA); p.add(Box.createVerticalStrut(8));
        p.add(toB); p.add(Box.createVerticalStrut(16)); p.add(back); p.add(Box.createVerticalGlue());
        return p;
    }

    private void moveSelected(JList<Droid> from, DefaultListModel<Droid> toModel) {
        List<Droid> sel = from.getSelectedValuesList();
        if (sel.isEmpty()) return;
        DefaultListModel<Droid> fromModel = (DefaultListModel<Droid>) from.getModel();
        for (Droid d : sel) { toModel.addElement(d); fromModel.removeElement(d); }
    }
    private void removeSelected(JList<Droid> list) {
        var sel = list.getSelectedValuesList(); if (sel == null || sel.isEmpty()) return;
        DefaultListModel<Droid> model = (DefaultListModel<Droid>) list.getModel();
        for (Droid d : sel) model.removeElement(d);
    }
    private void moveIndex(JList<Droid> list, int delta) {
        int i = list.getSelectedIndex(); if (i < 0) return;
        DefaultListModel<Droid> model = (DefaultListModel<Droid>) list.getModel();
        int j = i + delta; if (j < 0 || j >= model.size()) return;
        Droid di = model.get(i); model.remove(i); model.add(j, di); list.setSelectedIndex(j); list.ensureIndexIsVisible(j);
    }

    private Droid createDroid(String type, String name) {
        return switch (type) {
            case "Warrior" -> new WarriorDroid(name);
            case "Sniper"  -> new SniperDroid(name);
            default        -> new HealerDroid(name);
        };
    }

    private void startBattle() {
        if (teamAModel.isEmpty() || teamBModel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Обидві команди мають бути не порожніми.");
            return;
        }
        List<Droid> A = new ArrayList<>(); List<Droid> B = new ArrayList<>();
        for (int i=0;i<teamAModel.size();i++) A.add(clone(teamAModel.get(i)));
        for (int i=0;i<teamBModel.size();i++) B.add(clone(teamBModel.get(i)));

        // арена та ключ для скіна
        Arena arena = switch (arenaBox.getSelectedIndex()) {
            case 0 -> Presets.Training();
            case 1 -> Presets.Sandstorm();
            default -> Presets.CryoDome();
        };
        String arenaSkinKey = switch (arenaBox.getSelectedIndex()) {
            case 0 -> "training";
            case 1 -> "sandstorm";
            default -> "cryodome";
        };

        // вікно бою з вибраним фоном
        GameWindow gw = new GameWindow(A, B, arenaSkinKey);
        gw.setVisible(true);

        TargetStrategy stratA = strategyFromBox(stratABox.getSelectedIndex());
        TargetStrategy stratB = strategyFromBox(stratBBox.getSelectedIndex());

        new Thread(() -> {
            try {
                AdvancedBattleEngine engine = new AdvancedBattleEngine(A, B, stratA, stratB, arena, gw);
                engine.run();
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Помилка бою: " + ex.getMessage()));
            }
        }, "battle-thread").start();
    }

    private TargetStrategy strategyFromBox(int idx) {
        return switch (idx) {
            case 1 -> new FocusLowestHp();
            case 2 -> new RoundRobinTarget();
            default -> new RandomTarget();
        };
    }

    private Droid clone(Droid d) {
        return switch (d.getType()) {
            case "Warrior" -> new WarriorDroid(d.getName());
            case "Sniper"  -> new SniperDroid(d.getName());
            default        -> new HealerDroid(d.getName());
        };
    }

    private void demo() {
        poolModel.addElement(new WarriorDroid("Brutus"));
        poolModel.addElement(new SniperDroid("Hawkeye"));
        poolModel.addElement(new HealerDroid("Mercy"));
        poolModel.addElement(new WarriorDroid("Ares"));
        poolModel.addElement(new SniperDroid("Rook"));
        poolModel.addElement(new HealerDroid("Vita"));
    }

    private void decorateLists() {
        poolList.setFixedCellHeight(28);
        teamAList.setFixedCellHeight(28);
        teamBList.setFixedCellHeight(28);
    }

    static class DroidCell extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Droid d) {
                l.setText("[" + d.getType() + "] " + d.getName() + " — HP " + d.getHealth() + "/" + d.getMaxHealth());
                if (!isSelected) {
                    switch (d.getType()) {
                        case "Warrior" -> l.setForeground(new Color(210,90,60));
                        case "Sniper"  -> l.setForeground(new Color(80,160,220));
                        case "Healer"  -> l.setForeground(new Color(60,180,90));
                    }
                }
            }
            return l;
        }
    }
}
