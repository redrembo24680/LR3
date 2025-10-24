package battle;

import droid.Droid;
import io.FightLog;
import util.Ansi;

import java.util.*;
import java.util.stream.Collectors;

public class TeamBattleEngine {

    public enum TargetStrategy { RANDOM, LOWEST_HP }

    private final TargetStrategy strategy;
    private final BattleListener listener; // може бути null

    public TeamBattleEngine(TargetStrategy strategy) { this(strategy, null); }
    public TeamBattleEngine(TargetStrategy strategy, BattleListener listener) {
        this.strategy = strategy;
        this.listener = listener;
    }

    public FightLog fight(List<Droid> team1, List<Droid> team2) {
        String t1 = team1.stream().map(Droid::getName).collect(Collectors.joining(", "));
        String t2 = team2.stream().map(Droid::getName).collect(Collectors.joining(", "));
        FightLog log = new FightLog(FightLog.Mode.TEAM, "Команди: [" + t1 + "] vs [" + t2 + "]");

        log.add(Ansi.color(Ansi.CYAN, "▶ Початок бою команд"));
        log.add("Команда 1: " + describe(team1));
        log.add("Команда 2: " + describe(team2));
        if (listener != null) listener.onStart();

        int round = 1;
        while (alive(team1) && alive(team2)) {
            log.add(Ansi.color(Ansi.MAGENTA, "-- Раунд " + (round++) + " --"));

            Droid attacker1 = firstAlive(team1);
            Droid ally1 = allyToCare(team1);
            Droid target2 = pickTarget(team2);
            if (attacker1 != null && target2 != null) {
                Droid.ActionResult r1 = attacker1.takeTurn(ally1, target2);
                if (listener != null) listener.onAction(attacker1, ally1, target2, r1);
                log.add(format(r1));
            }
            if (!alive(team2)) break;

            Droid attacker2 = firstAlive(team2);
            Droid ally2 = allyToCare(team2);
            Droid target1 = pickTarget(team1);
            if (attacker2 != null && target1 != null) {
                Droid.ActionResult r2 = attacker2.takeTurn(ally2, target1);
                if (listener != null) listener.onAction(attacker2, ally2, target1, r2);
                log.add(format(r2));
            }

            team1.forEach(d -> d.regenEnergy(3));
            team2.forEach(d -> d.regenEnergy(3));
        }

        boolean t1Alive = alive(team1);
        log.add(Ansi.color(t1Alive ? Ansi.GREEN : Ansi.RED, t1Alive ? "✔ Перемога команди 1" : "✖ Поразка команди 1"));
        log.add(Ansi.color(!t1Alive ? Ansi.GREEN : Ansi.RED, !t1Alive ? "✔ Перемога команди 2" : "✖ Поразка команди 2"));
        if (listener != null) listener.onFinish(t1Alive ? firstAlive(team1) : firstAlive(team2));
        return log;
    }

    // ... решта допоміжних методів без змін ...
    private Droid pickTarget(List<Droid> team) {
        List<Droid> alive = new ArrayList<>();
        for (Droid d : team) if (d.isAlive()) alive.add(d);
        if (alive.isEmpty()) return null;
        return switch (strategy) {
            case RANDOM -> alive.get((int) (Math.random() * alive.size()));
            case LOWEST_HP -> alive.stream().min(Comparator.comparingInt(Droid::getHealth)).orElse(alive.get(0));
        };
    }
    private boolean alive(List<Droid> team) { for (Droid d : team) if (d.isAlive()) return true; return false; }
    private Droid firstAlive(List<Droid> team) { for (Droid d : team) if (d.isAlive()) return d; return null; }
    private Droid allyToCare(List<Droid> team) {
        return team.stream().filter(Droid::isAlive).min(Comparator.comparingInt(Droid::getHealth)).orElse(null);
    }
    private String describe(List<Droid> team) {
        return team.stream().map(Droid::toString).collect(Collectors.joining(" | "));
    }
    private String format(Droid.ActionResult r) {
        return switch (r.kind) {
            case HIT  -> Ansi.color(Ansi.YELLOW, r.text);
            case HEAL -> Ansi.color(Ansi.GREEN, r.text);
            case INFO -> r.text;
        };
    }
}
