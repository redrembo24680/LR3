package battle;

import droid.Droid;
import io.FightLog;
import util.Ansi;

public class DuelBattleEngine {

    private final BattleListener listener; // може бути null

    public DuelBattleEngine() { this(null); }
    public DuelBattleEngine(BattleListener listener) { this.listener = listener; }

    public FightLog fight(Droid a, Droid b) {
        FightLog log = new FightLog(FightLog.Mode.DUEL,
                "Дуель: " + a.getName() + " (" + a.getType() + ") vs " + b.getName() + " (" + b.getType() + ")");
        log.add(Ansi.color(Ansi.CYAN, "▶ Початок дуелі: " + a + "  VS  " + b));

        if (listener != null) listener.onStart();

        int round = 1;
        while (a.isAlive() && b.isAlive()) {
            log.add(Ansi.color(Ansi.MAGENTA, "-- Раунд " + (round++) + " --"));

            Droid.ActionResult ra = a.takeTurn(a, b);
            if (listener != null) listener.onAction(a, a, b, ra);
            log.add(format(ra));
            if (!b.isAlive()) break;

            Droid.ActionResult rb = b.takeTurn(b, a);
            if (listener != null) listener.onAction(b, b, a, rb);
            log.add(format(rb));
        }

        Droid winner = a.isAlive() ? a : b;
        Droid loser  = a.isAlive() ? b : a;
        log.add(Ansi.color(Ansi.GREEN, "✔ Переможець: " + winner.getName() + " (" + winner.getType() + ")"));
        log.add(Ansi.color(Ansi.RED, "✖ Переможений: " + loser.getName() + " (" + loser.getType() + ")"));
        if (listener != null) listener.onFinish(winner);
        return log;
    }

    private String format(Droid.ActionResult r) {
        return switch (r.kind) {
            case HIT  -> Ansi.color(Ansi.YELLOW, r.text);
            case HEAL -> Ansi.color(Ansi.GREEN, r.text);
            case INFO -> r.text;
        };
    }
}
