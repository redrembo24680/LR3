package arena;

/** Правила арени. Модифікує результат дій і дає бонуси за хід. */
public interface Arena {
    /** множник на шкоду (1.0 = без змін) */
    double damageMultiplier();

    /** множник на лікування (1.0 = без змін) */
    double healMultiplier();

    /** бонус до відновлення енергії наприкінці ходу (може бути 0) */
    int energyRegenPerTurn();

    /** Люба довільна назва арени (для логів/UI). */
    String name();
}
