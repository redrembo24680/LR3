package droid;

import util.Rnd;

public class SniperDroid extends Droid {
    public SniperDroid(String name) {
        // менше HP, висока точність, трохи броні, вищий базовий дамаг
        super("Sniper", name, 220, 28, 0.88, 80, 0.10);
    }

    @Override
    public ActionResult actOffensive(Droid target) {
        if (energy < 12) {
            regenEnergy(10);
            return ActionResult.info(name + " відновлює енергію (+10).");
        }
        boolean crit = Rnd.chance(0.22) && energy >= 18;
        int cost = crit ? 18 : 12;
        energy -= cost;

        if (!Rnd.chance(accuracy)) return ActionResult.info(name + " промахнувся.");

        int dmg = rollDamage();
        if (crit) dmg = (int)Math.round(dmg * 1.5); // був x2 — занадто жорстко

        int before = target.getHealth();
        target.receiveDamage(dmg);
        int inflicted = Math.max(1, before - target.getHealth());

        String t = name + (crit ? " робить крит у " : " стріляє у ") + target.getName() +
                " на " + inflicted + ". HP " + target.getName() + " = " +
                target.getHealth() + "/" + target.getMaxHealth();
        return ActionResult.hit(t, inflicted);
    }
}
