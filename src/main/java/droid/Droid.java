package droid;

import util.Rnd;

public abstract class Droid {
    protected final String name;
    protected final String type;

    protected final int maxHealth;
    protected int health;

    protected final int baseDamage;
    protected double accuracy;   // 0..1
    protected final int maxEnergy;
    protected int energy;

    /** Нове: броня (0..0.5), зменшує вхідний урон на відсоток */
    protected final double armor; // 0..0.5

    protected Droid(String type, String name, int maxHealth, int baseDamage, double accuracy, int maxEnergy, double armor) {
        this.type = type;
        this.name = name;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.baseDamage = baseDamage;
        this.accuracy = Math.max(0, Math.min(1, accuracy));
        this.maxEnergy = maxEnergy;
        this.energy = maxEnergy;
        this.armor = Math.max(0, Math.min(0.5, armor));
    }

    public String getName() { return name; }
    public String getType() { return type; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public boolean isAlive() { return health > 0; }
    public int getEnergy() { return energy; }
    public int getMaxEnergy() { return maxEnergy; } // ← ДОДАНО

    public void receiveDamage(int dmgRaw) {
        if (dmgRaw <= 0) return;
        // застосовуємо броню, мінімум 1 урон
        int dmg = Math.max(1, (int)Math.round(dmgRaw * (1.0 - armor)));
        health = Math.max(0, health - dmg);
    }

    public void healSelf(int amount) {
        if (amount <= 0) return;
        health = Math.min(maxHealth, health + amount);
    }

    public void regenEnergy(int amount) {
        if (amount <= 0) return;
        energy = Math.min(maxEnergy, energy + amount);
    }

    protected int rollDamage() {
        // менш агресивний розкид: ±15% від base
        int spread = Math.max(1, (int)Math.round(baseDamage * 0.15));
        int raw = baseDamage + Rnd.nextInt(-spread, spread);
        // верхня “стеля” на один хіт, щоб точно не було ваншотів
        return Math.max(1, Math.min(raw, 60));
    }

    /** Базова атака: 10 енергії, шанс попадання = accuracy */
    public ActionResult actOffensive(Droid target) {
        if (energy < 10) {
            regenEnergy(8);
            return ActionResult.info(name + " відновлює енергію (+8).");
        }
        energy -= 10;

        if (!target.isAlive()) {
            return ActionResult.info(name + " не атакує: ціль уже знищена.");
        }

        if (Rnd.chance(accuracy)) {
            int dmgRaw = rollDamage();
            target.receiveDamage(dmgRaw);
            int inflicted = Math.max(1, (int)Math.round(dmgRaw * (1.0 - target.armor)));
            return ActionResult.hit(name + " атакує " + target.name + " на " + inflicted +
                    ". HP " + target.name + " = " + target.health + "/" + target.maxHealth, inflicted);
        } else {
            return ActionResult.info(name + " промахнувся.");
        }
    }

    /** Дефолтна дія: атакує. Ally/Enemy для спеціальних класів. */
    public ActionResult takeTurn(Droid ally, Droid enemy) {
        return actOffensive(enemy);
    }

    @Override
    public String toString() {
        return "[" + type + "] " + name +
                " HP " + health + "/" + maxHealth +
                " DMG " + baseDamage +
                " ACC " + (int)(accuracy*100) + "%" +
                " EN " + energy + "/" + maxEnergy +
                " ARM " + (int)(armor*100) + "%";
    }

    // Результат дії
    public static class ActionResult {
        public enum Kind { INFO, HIT, HEAL }
        public final Kind kind;
        public final String text;
        public final int value; // dmg або heal

        private ActionResult(Kind kind, String text, int value) {
            this.kind = kind; this.text = text; this.value = value;
        }
        public static ActionResult info(String t) { return new ActionResult(Kind.INFO, t, 0); }
        public static ActionResult hit(String t, int dmg) { return new ActionResult(Kind.HIT, t, dmg); }
        public static ActionResult heal(String t, int hp) { return new ActionResult(Kind.HEAL, t, hp); }
    }
}
