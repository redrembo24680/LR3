package strategy;

import droid.Droid;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinTarget implements TargetStrategy {
    private final AtomicInteger idx = new AtomicInteger(0);
    public Droid pickEnemy(Droid attacker, List<Droid> enemies) {
        var alive = enemies.stream().filter(Droid::isAlive).toList();
        if (alive.isEmpty()) return null;
        int i = Math.floorMod(idx.getAndIncrement(), alive.size());
        return alive.get(i);
    }
    public String name() { return "По черзі (round-robin)"; }
}
