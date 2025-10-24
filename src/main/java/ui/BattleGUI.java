package ui;

import battle.DuelBattleEngine;
import battle.TeamBattleEngine;
import droid.Droid;
import droid.HealerDroid;
import droid.SniperDroid;
import droid.WarriorDroid;
import io.FightIO;
import io.FightLog;
import util.Ansi;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Проста графічна оболонка для "Битви дроїдів" на Swing */
public class BattleGUI extends JFrame {

    // дані
    private final List<Droid> pool = new ArrayList<>();
    private FightLog lastBattle;

    // UI
    private final DefaultListModel<String> droidsModel = new DefaultListModel<>();
    private final JList<String> droidsList = new JList<>(droidsModel);
    private final JComboBox<String> typeCombo = new JComboBox<>(new String[]{"Warrior", "Sniper", "Healer"});
    private final JTextField nameField = new JTextField("Unit" + (int)(Math.random()*100), 12);

    private final JComboBox<String> stratCombo = new JComboBox<>(new String[]{"RANDOM", "LOWEST_HP"});
    private final JTextPane logPane = new JTextPane();
    private Timer replayTimer;

    public BattleGUI() {
        super("Битва дроїдів — GUI");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(950, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buildLeftPanel(), BorderLayout.WEST);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildTopBar(), BorderLayout.NORTH);

        // дефолтні демо-дроїди
        addDemo();
        refreshDroidsList();
    }

    private JComponent buildTopBar() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        top.add(new JLabel("Стратегія (команда-на-команду):"));
        top.add(stratCombo);

        top.add(btn("Демонстраційні дроїди", e -> { addDemo(); refreshDroidsList(); }));
        top.add(btn("Зберегти бій", e -> saveLast()));
        top.add(btn("Відтворити з файлу", e -> loadAndReplay()));
        return top;
    }

    private JComponent buildLeftPanel() {
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setPreferredSize(new Dimension(300, 600));

        JPanel createPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        createPanel.setBorder(BorderFactory.createTitledBorder("Створити дроїда"));
        createPanel.add(new JLabel("Тип:"));
        createPanel.add(typeCombo);
        createPanel.add(new JLabel("Ім'я:"));
        createPanel.add(nameField);
        createPanel.add(btn("Додати", e -> {
            createDroid((String) typeCombo.getSelectedItem(), nameField.getText().trim());
            nameField.setText("Unit" + (int)(Math.random()*100));
            refreshDroidsList();
        }));

        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBorder(BorderFactory.createTitledBorder("Пул дроїдів"));
        droidsList.setVisibleRowCount(14);
        listPanel.add(new JScrollPane(droidsList), BorderLayout.CENTER);

        JPanel fightPanel = new JPanel(new GridLayout(0, 1, 6, 6));
        fightPanel.setBorder(BorderFactory.createTitledBorder("Бої"));
        fightPanel.add(btn("Дуель 1 на 1 (по вибору в списку)", e -> startDuelBySelection()));
        fightPanel.add(btn("Команда на команду (половини списку)", e -> startTeamAutoSplit()));
        fightPanel.add(btn("Очистити лог", e -> clearLog()));

        left.add(createPanel);
        left.add(Box.createVerticalStrut(6));
        left.add(listPanel);
        left.add(Box.createVerticalStrut(6));
        left.add(fightPanel);
        return left;
    }

    private JComponent buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createTitledBorder("Лог бою"));

        logPane.setEditable(false);
        logPane.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        center.add(new JScrollPane(logPane), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        controls.add(btn("Пауза відтворення", e -> { if (replayTimer != null) replayTimer.stop(); }));
        controls.add(btn("Продовжити відтворення", e -> { if (replayTimer != null) replayTimer.start(); }));
        center.add(controls, BorderLayout.SOUTH);

        return center;
    }

    // ==== дії ====

    private void createDroid(String type, String name) {
        if (name.isBlank()) {
            toast("Введіть ім’я.");
            return;
        }
        switch (type) {
            case "Warrior" -> pool.add(new WarriorDroid(name));
            case "Sniper" -> pool.add(new SniperDroid(name));
            case "Healer" -> pool.add(new HealerDroid(name));
            default -> toast("Невідомий тип.");
        }
    }

    private void addDemo() {
        pool.clear();
        pool.add(new WarriorDroid("Brutus"));
        pool.add(new SniperDroid("Hawkeye"));
        pool.add(new HealerDroid("Mercy"));
        pool.add(new WarriorDroid("Ares"));
        pool.add(new SniperDroid("Rook"));
        pool.add(new HealerDroid("Vita"));
    }

    private void refreshDroidsList() {
        droidsModel.clear();
        for (int i = 0; i < pool.size(); i++) {
            droidsModel.addElement((i + 1) + ") " + pool.get(i).toString());
        }
    }

    private void startDuelBySelection() {
        int[] sel = droidsList.getSelectedIndices();
        if (sel.length != 2) {
            toast("Виберіть рівно 2 дроїди в списку (Ctrl/Shift для множинного вибору).");
            return;
        }
        Droid d1 = cloneForBattle(pool.get(sel[0]));
        Droid d2 = cloneForBattle(pool.get(sel[1]));

        DuelBattleEngine engine = new DuelBattleEngine();
        lastBattle = engine.fight(d1, d2);
        replayToPane(lastBattle);
    }

    private void startTeamAutoSplit() {
        if (pool.size() < 2) {
            toast("Потрібно мінімум 2 дроїди.");
            return;
        }
        // розбиваємо пул на 2 приблизно рівні частини
        List<Droid> t1 = new ArrayList<>();
        List<Droid> t2 = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) {
            (i % 2 == 0 ? t1 : t2).add(pool.get(i));
        }
        if (t1.isEmpty() || t2.isEmpty()) {
            toast("Не вдалось сформувати команди.");
            return;
        }

        // клонування, щоб не псувати пул
        List<Droid> tt1 = t1.stream().map(this::cloneForBattle).toList();
        List<Droid> tt2 = t2.stream().map(this::cloneForBattle).toList();

        TeamBattleEngine.TargetStrategy strategy =
                "LOWEST_HP".equals(stratCombo.getSelectedItem())
                        ? TeamBattleEngine.TargetStrategy.LOWEST_HP
                        : TeamBattleEngine.TargetStrategy.RANDOM;

        TeamBattleEngine engine = new TeamBattleEngine(strategy);
        lastBattle = engine.fight(tt1, tt2);
        replayToPane(lastBattle);
    }

    private void saveLast() {
        if (lastBattle == null) {
            toast("Ще немає бою для збереження.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Зберегти журнал бою");
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                FightIO.save(lastBattle, fc.getSelectedFile().toPath());
                toast("Збережено: " + fc.getSelectedFile());
            } catch (Exception ex) {
                toast("Помилка: " + ex.getMessage());
            }
        }
    }

    private void loadAndReplay() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Відкрити журнал бою");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                FightLog log = FightIO.load(Path.of(fc.getSelectedFile().getAbsolutePath()));
                replayToPane(log);
            } catch (Exception ex) {
                toast("Помилка: " + ex.getMessage());
            }
        }
    }

    private void replayToPane(FightLog log) {
        clearLog();
        appendStyled("=== " + log.getTitle() + " (" + log.getMode() + ") ===\n", Color.CYAN, true);
        if (replayTimer != null) replayTimer.stop();

        final var events = log.getEvents();
        final int[] idx = {0};

        replayTimer = new Timer(350, (ActionEvent e) -> {
            if (idx[0] >= events.size()) {
                ((Timer) e.getSource()).stop();
                appendStyled("=== КІНЕЦЬ ===\n", Color.GRAY, true);
                return;
            }
            String line = events.get(idx[0]++);
            appendBySemantic(line);
        });
        replayTimer.start();
    }

    private void appendBySemantic(String line) {
        // легке “розфарбування” на основі ключових слів (наш лог їх містить)
        Color c = null;
        boolean bold = false;
        if (line.contains("Переможець") || line.contains("Перемога")) { c = new Color(0,130,0); bold = true; }
        else if (line.contains("Переможений") || line.contains("Поразка")) { c = new Color(180,0,0); bold = true; }
        else if (line.contains("Раунд")) { c = new Color(150,0,150); bold = true; }
        else if (line.contains("атакує") || line.contains("постріл")) { c = new Color(180,120,0); }
        else if (line.contains("зцілює")) { c = new Color(0,120,0); }
        else if (line.contains("Початок")) { c = new Color(0,180,180); bold = true; }

        appendStyled(line + "\n", c, bold);
    }

    private void appendStyled(String text, Color color, boolean bold) {
        StyledDocument doc = logPane.getStyledDocument();
        Style style = logPane.addStyle("s", null);
        if (color != null) StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        try {
            doc.insertString(doc.getLength(), text, style);
            logPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException ignored) {}
    }

    private void clearLog() {
        logPane.setText("");
    }

    private void toast(String msg) {
        JOptionPane.showMessageDialog(this, msg);
    }

    private Droid cloneForBattle(Droid src) {
        return switch (src.getType()) {
            case "Warrior" -> new WarriorDroid(src.getName());
            case "Sniper" -> new SniperDroid(src.getName());
            case "Healer" -> new HealerDroid(src.getName());
            default -> throw new IllegalArgumentException("Невідомий тип: " + src.getType());
        };
    }

    private JButton btn(String text, AbstractAction action) {
        JButton b = new JButton(action);
        b.setText(text);
        return b;
    }

    // перевантаження для лямбда-екшенів
    private JButton btn(String text, java.awt.event.ActionListener l) {
        JButton b = new JButton(text);
        b.addActionListener(l);
        return b;
    }
}
