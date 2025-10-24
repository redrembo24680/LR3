package arena;

/** Набір готових арен. Розширюй як хочеш. */
public final class Presets {
    private Presets(){}

    /** Нейтральна арена — без впливу. */
    public static Arena Training() {
        return new Arena() {
            public double damageMultiplier() { return 1.0; }
            public double healMultiplier()   { return 1.0; }
            public int energyRegenPerTurn()  { return 0; }
            public String name()             { return "Тренувальна арена"; }
        };
    }

    /** Піщана буря: трохи менше шкоди, більше хілу, повільні бої. */
    public static Arena Sandstorm() {
        return new Arena() {
            public double damageMultiplier() { return 0.85; }
            public double healMultiplier()   { return 1.15; }
            public int energyRegenPerTurn()  { return 2; }
            public String name()             { return "Піщана буря"; }
        };
    }

    /** Крио-купол: менше хілу, більше шкоди, енергія відновлюється краще. */
    public static Arena CryoDome() {
        return new Arena() {
            public double damageMultiplier() { return 1.15; }
            public double healMultiplier()   { return 0.9; }
            public int energyRegenPerTurn()  { return 4; }
            public String name()             { return "Кріо-купол"; }
        };
    }
}
