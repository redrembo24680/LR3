package strategy;

import droid.Droid;
import java.util.List;

/** Стратегія вибору цілі серед ворогів (і, за потреби, союзника). */
public interface TargetStrategy {
    Droid pickEnemy(Droid attacker, List<Droid> enemies);
    default Droid pickAlly(Droid attacker, List<Droid> allies) { // для хілерів
        return allies.stream().filter(Droid::isAlive)
                .min((a,b) -> Integer.compare(a.getHealth(), b.getHealth()))
                .orElse(null);
    }
    String name();
}
