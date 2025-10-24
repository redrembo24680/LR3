package ui2d;

import battle.BattleListener;
import droid.Droid;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Вікно бою: сцена, HUD, керування швидкістю, покроковий програвач + фінальна сцена. */
public class GameWindow extends JFrame implements BattleListener {

    private final PlayfieldPanel panel;
    private final Map<String, ActorView> actors = new HashMap<>();
    private final Queue<Runnable> fxQueue = new ConcurrentLinkedQueue<>();

    private final BattleHUDPanel hudLeft  = new BattleHUDPanel(true);
    private final BattleHUDPanel hudRight = new BattleHUDPanel(false);

    private final Queue<Step> stepQueue = new ConcurrentLinkedQueue<>();
    private Step currentStep = null;
    private long stepEndAt = 0;
    private double timeScale = 1.0;

    private boolean finished = false;
    private boolean wantFinish = false;
    private String pendingWinner = null;

    public GameWindow(List<Droid> team1, List<Droid> team2) {
        super("Droid Battle — 2D");

        UiKit.installLAF();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 740);
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout(10,10));

        JPanel top = buildTopBar();
        getContentPane().add(top, BorderLayout.NORTH);

        panel = new PlayfieldPanel(actors, fxQueue);
        getContentPane().add(panel, BorderLayout.CENTER);

        hudLeft.setTeam(team1);
        hudRight.setTeam(team2);
        getContentPane().add(hudLeft, BorderLayout.WEST);
        getContentPane().add(hudRight, BorderLayout.EAST);

        placeTeam(team1, true);
        placeTeam(team2, false);

        new javax.swing.Timer(16, e -> panel.tickAndRepaint(timeScale)).start();
        new javax.swing.Timer(20, e -> driveSteps()).start();
    }

    /** Зручний оверлоад: створити вікно і одразу виставити шкурку арени. */
    public GameWindow(List<Droid> team1, List<Droid> team2, String arenaSkin) {
        this(team1, team2);
        panel.setArenaSkin(arenaSkin);
    }

    private JPanel buildTopBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10,10));
        p.setOpaque(true);
        p.setBackground(UiKit.SURFACE);

        JLabel title = new JLabel("DROID BATTLE");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(Color.WHITE);
        p.add(title);

        p.add(Box.createHorizontalStrut(20));

        JButton pause = new JButton("⏸ Пауза");
        JButton play1 = new JButton("▶ 1×");
        JButton play15= new JButton("▶ 1.5×");
        JButton play2 = new JButton("▶ 2×");

        pause.addActionListener(e -> timeScale = 0.0);
        play1.addActionListener(e -> timeScale = 1.0);
        play15.addActionListener(e -> timeScale = 1.5);
        play2.addActionListener(e -> timeScale = 2.0);

        p.add(pause); p.add(play1); p.add(play15); p.add(play2);

        JLabel hint = new JLabel("   • Клацай швидкість, щоб пришвидшити/зупинити анімації");
        hint.setForeground(UiKit.TEXT_MUT);
        p.add(hint);
        return p;
    }

    private void placeTeam(List<Droid> team, boolean left) {
        int n = team.size();
        int paddingY = 95;
        int baseY = 150;
        int x = left ? 250 : 1030;
        int dir = left ? 1 : -1;
        for (int i = 0; i < n; i++) {
            int y = baseY + i * paddingY;
            Droid d = team.get(i);
            actors.put(d.getName(), new ActorView(d, x, y, dir));
        }
    }

    // ===== BattleListener =====
    @Override public void onStart() { enqueue(600, () -> panel.banner("ПОЧАТОК БОЮ")); }

    @Override
    public void onAction(Droid actor, Droid ally, Droid enemy, Droid.ActionResult res) {
        ActorView a = actors.get(actor.getName());
        ActorView e = (enemy != null) ? actors.get(enemy.getName()) : null;

        if (a != null) { hudLeft.setActive(a.name()); hudRight.setActive(a.name()); }

        final int snapEnemyHp = (enemy != null) ? enemy.getHealth() : 0;
        final int snapAllyHp  = (ally  != null) ? ally.getHealth()  : 0;
        final int value = res.value;

        switch (res.kind) {
            case HIT -> {
                if (a == null || e == null) return;
                long travel = panel.computeTravelMs(a.x, a.y - 10, e.x, e.y - 10);
                enqueue(travel, () -> panel.spawnProjectile(a.x, a.y-10, e.x, e.y-10,
                        () -> { panel.explosion(e.x, e.y-20); panel.shake(10, 420); }));
                enqueue(220, () -> {
                    e.hp = snapEnemyHp;
                    panel.floatText("-" + value, e.x, e.y - 40, new Color(255,190,80));
                    if (snapEnemyHp <= 0) panel.deathAt(e.x, e.y - 20);
                });
                enqueue(350, () -> {});
            }
            case HEAL -> {
                ActorView t = (ally != null) ? actors.get(ally.getName()) : null;
                if (a == null || t == null) return;
                enqueue(600, () -> panel.spawnHealBeam(a.x, a.y-10, t.x, t.y-10));
                enqueue(250, () -> {
                    t.hp = snapAllyHp;
                    panel.floatText("+" + value, t.x, t.y - 40, new Color(90,220,140));
                });
                enqueue(300, () -> {});
            }
            case INFO -> {
                if (a == null) return;
                enqueue(300, () -> panel.floatText("...", a.x, a.y - 50, new Color(180,180,190)));
                enqueue(250, () -> {});
            }
        }
    }

    @Override public void onFinish(Droid winner) {
        pendingWinner = (winner != null ? winner.getName() : "—");
        wantFinish = true;
    }

    private void finishCinematic(String winnerName) {
        if (finished) return;
        finished = true;
        panel.startFinish(winnerName);
        new javax.swing.Timer(120, e -> {
            timeScale = Math.max(0.0, timeScale - 0.2);
            if (timeScale <= 0.0) ((javax.swing.Timer) e.getSource()).stop();
        }).start();
    }

    private void enqueue(long durationMs, Runnable r) { stepQueue.add(new Step(durationMs, r)); }

    private void driveSteps() {
        long now = System.currentTimeMillis();
        if (currentStep == null) {
            if (wantFinish && stepQueue.isEmpty()) {
                wantFinish = false;
                finishCinematic(pendingWinner != null ? pendingWinner : "—");
                return;
            }
            Step s = stepQueue.poll();
            if (s == null || timeScale == 0.0) return;
            currentStep = s;
            long dur = Math.max(1, (long) (s.durationMs / Math.max(0.1, timeScale)));
            stepEndAt = now + dur;
            try { s.action.run(); } catch (Exception ignored) {}
        } else if (now >= stepEndAt) {
            currentStep = null;
        }
    }

    private record Step(long durationMs, Runnable action) {}

    // ===== helpers =====
    public static class ActorView {
        public final Droid droid;
        public final int dir;
        public int x, y;
        public int hp;
        public ActorView(Droid d, int x, int y, int dir){ this.droid=d; this.x=x; this.y=y; this.dir=dir; this.hp=d.getHealth(); }
        public int maxHp() { return droid.getMaxHealth(); }
        public String type() { return droid.getType(); }
        public String name() { return droid.getName(); }
    }
}
