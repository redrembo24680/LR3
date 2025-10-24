package strategy;

import droid.Droid;
import java.util.List;

public class FocusLowestHp implements TargetStrategy {
    public Droid pickEnemy(Droid attacker, List<Droid> enemies) {
        return enemies.stream().filter(Droid::isAlive)
                .min((a,b)->Integer.compare(a.getHealth(), b.getHealth()))
                .orElse(null);
    }
    public String name() { return "Б'ємо найслабшого"; }
}
