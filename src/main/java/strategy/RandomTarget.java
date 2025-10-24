package strategy;

import droid.Droid;
import java.util.*;

public class RandomTarget implements TargetStrategy {
    private final Random rnd = new Random();
    public Droid pickEnemy(Droid attacker, List<Droid> enemies) {
        List<Droid> alive = enemies.stream().filter(Droid::isAlive).toList();
        if (alive.isEmpty()) return null;
        return alive.get(rnd.nextInt(alive.size()));
    }
    public String name() { return "Випадкова ціль"; }
}
