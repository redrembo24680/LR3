package battle;

import droid.Droid;

public interface BattleListener {
    /** Викликається на початку бою, перед першим раундом */
    default void onStart() {}

    /** Крок дії (атака/хіл/інфо) із знімком стану */
    default void onAction(Droid actor, Droid ally, Droid enemy, Droid.ActionResult result) {}

    /** Кінець бою із переможцем (або null у нічиїх) */
    default void onFinish(Droid winner) {}
}
