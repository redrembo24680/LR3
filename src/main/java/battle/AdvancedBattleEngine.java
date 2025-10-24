package battle;

import arena.Arena;
import droid.Droid;
import strategy.TargetStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Розширений рушій: арени, стратегії, 1x1 або команда-на-команду.
 * НЕ змінює клас Droid: ми коректуємо результат дії зверху (через дельту).
 */
public class AdvancedBattleEngine {

    private final List<Droid> teamA;
    private final List<Droid> teamB;
    private final TargetStrategy stratA;
    private final TargetStrategy stratB;
    private final Arena arena;
    private final BattleListener listener;

    public AdvancedBattleEngine(
            List<Droid> teamA, List<Droid> teamB,
            TargetStrategy stratA, TargetStrategy stratB,
            Arena arena, BattleListener listener
    ) {
        this.teamA = new ArrayList<>(teamA);
        this.teamB = new ArrayList<>(teamB);
        this.stratA = Objects.requireNonNull(stratA);
        this.stratB = Objects.requireNonNull(stratB);
        this.arena = Objects.requireNonNull(arena);
        this.listener = listener;
    }

    public Droid run() {
        if (listener != null) listener.onStart();

        int ia = 0, ib = 0; // покажчики по команді
        boolean turnA = true;

        while (alive(teamA) && alive(teamB)) {
            // вибрати наступного живого атакера
            Droid attacker;
            List<Droid> allies, enemies;
            TargetStrategy strat;

            if (turnA) {
                attacker = nextAlive(teamA, ia); ia = indexOf(teamA, attacker) + 1;
                allies = teamA; enemies = teamB; strat = stratA;
            } else {
                attacker = nextAlive(teamB, ib); ib = indexOf(teamB, attacker) + 1;
                allies = teamB; enemies = teamA; strat = stratB;
            }
            if (attacker == null) { turnA = !turnA; continue; }

            Droid enemy = strat.pickEnemy(attacker, enemies);
            Droid ally  = strat.pickAlly(attacker, allies);

            // якщо всі вороги мертві — кінець
            if (enemy == null && !alive(enemies)) break;
            if (enemy == null) { turnA = !turnA; continue; }

            Droid.ActionResult res = attacker.takeTurn(ally, enemy);

            // ——— застосовуємо арені модифікатори поверх —
            Droid.ActionResult adj = adjustByArena(res, attacker, ally, enemy);

            if (listener != null) listener.onAction(attacker, ally, enemy, adj);

            // реген енергії за хід від арени
            attacker.regenEnergy(arena.energyRegenPerTurn());

            turnA = !turnA;
        }

        Droid winner = alive(teamA) ? firstAlive(teamA) : alive(teamB) ? firstAlive(teamB) : null;
        if (listener != null) listener.onFinish(winner);
        return winner;
    }

    // ——— helpers ———
    private static boolean alive(List<Droid> team) {
        return team.stream().anyMatch(Droid::isAlive);
    }
    private static Droid firstAlive(List<Droid> team) {
        return team.stream().filter(Droid::isAlive).findFirst().orElse(null);
    }
    private static int indexOf(List<Droid> t, Droid d) { return t.indexOf(d); }
    private static Droid nextAlive(List<Droid> t, int start) {
        int n=t.size();
        for (int k=0;k<n;k++) {
            Droid d=t.get((start+k)%n);
            if (d.isAlive()) return d;
        }
        return null;
    }

    /**
     * Корекція дії під арену: ми не змінюємо кидок, а “довносимо” або “відкочуємо” дельту.
     * Для HIT: додатково нанести/відкотити шкоду до бажаного множника.
     * Для HEAL: додатково долікувати за множником хілу.
     */
    private Droid.ActionResult adjustByArena(Droid.ActionResult res, Droid actor, Droid ally, Droid enemy) {
        if (res == null) return null;
        switch (res.kind) {
            case HIT -> {
                int want = (int)Math.round(res.value * arena.damageMultiplier());
                int delta = want - res.value;
                if (delta > 0) enemy.receiveDamage(delta);
                else if (delta < 0) enemy.healSelf(-delta); // “відкотити” надлишковий урон
                return Droid.ActionResult.hit(res.text + " × " + arena.damageMultiplier(), want);
            }
            case HEAL -> {
                if (ally == null) return res;
                int want = (int)Math.round(res.value * arena.healMultiplier());
                int delta = want - res.value;
                if (delta > 0) ally.healSelf(delta);
                else if (delta < 0) ally.receiveDamage(-delta);
                return Droid.ActionResult.heal(res.text + " × " + arena.healMultiplier(), want);
            }
            default -> { return res; }
        }
    }
}
