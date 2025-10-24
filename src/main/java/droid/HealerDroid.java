package droid;

public class HealerDroid extends Droid {
    public HealerDroid(String name) {
        // помірні HP, слабкий дамаг, висока енергія, небагато броні
        super("Healer", name, 230, 18, 0.72, 110, 0.08);
    }

    @Override
    public ActionResult takeTurn(Droid ally, Droid enemy) {
        // лікуємо, якщо ally < 55% і є енергія
        if (ally != null && ally.isAlive() && ally.health < ally.maxHealth * 0.55 && energy >= 22) {
            int heal = 26; // менший хіл, щоб не ламати темп
            energy -= 22;
            int before = ally.getHealth();
            ally.healSelf(heal);
            int restored = ally.getHealth() - before;
            return ActionResult.heal(name + " зцілює " + ally.getName() + " на " + restored +
                    ". HP " + ally.getName() + " = " + ally.getHealth() + "/" + ally.getMaxHealth(), restored);
        }
        regenEnergy(6);
        return actOffensive(enemy);
    }
}
