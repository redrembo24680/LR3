package util;

import java.util.Random;

public final class Rnd {
    private static final Random RNG = new Random();

    private Rnd(){}

    public static int nextInt(int fromInc, int toInc) {
        return fromInc + RNG.nextInt(toInc - fromInc + 1);
    }

    public static double nextDouble() {
        return RNG.nextDouble();
    }

    public static boolean chance(double probability0to1) {
        return RNG.nextDouble() < probability0to1;
    }
}
