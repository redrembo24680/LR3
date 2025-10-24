package droid;

public class WarriorDroid extends Droid {
    public WarriorDroid(String name) {
        // більше HP, трохи броні, середній урон
        super("Warrior", name, 260, 24, 0.75, 70, 0.20);
    }

    @Override
    protected int rollDamage() {
        // “Лють”: до +20% при низькому HP
        double missing = 1.0 - ((double)health / maxHealth);
        double rageMult = 1.0 + Math.min(0.2, missing * 0.5);
        int base = super.rollDamage();
        return (int)Math.round(base * rageMult);
    }
}
