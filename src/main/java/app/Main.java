package app;

import battle.DuelBattleEngine;
import battle.TeamBattleEngine;
import droid.Droid;
import droid.HealerDroid;
import droid.SniperDroid;
import droid.WarriorDroid;
import io.FightIO;
import io.FightLog;
import util.Ansi;
import util.Inputs;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    private final Scanner sc = new Scanner(System.in);
    private final List<Droid> pool = new ArrayList<>();
    private FightLog lastBattle = null;

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        printHeader();

        boolean exit = false;
        while (!exit) {
            showMenu();
            int cmd = Inputs.readInt(sc, "Оберіть команду:", 1, 8);
            switch (cmd) {
                case 1 -> createDroid();
                case 2 -> showDroids();
                case 3 -> startDuel();
                case 4 -> startTeamBattle();
                case 5 -> saveLastBattle();
                case 6 -> replayFromFile();
                case 7 -> demoAutoPopulate();
                case 8 -> exit = true;
            }
        }
        System.out.println("До зустрічі!");
    }

    private void printHeader() {
        System.out.println(Ansi.color(Ansi.BOLD, "=== Гра: Битва дроїдів ==="));
        System.out.println("Мінімальні можливості: створення дроїдів, бої 1v1 та команда-на-команду, запис і відтворення бою з файлу.");
        System.out.println();
    }

    private void showMenu() {
        System.out.println();
        System.out.println("1) Створити дроїда");
        System.out.println("2) Показати список створених дроїдів");
        System.out.println("3) Запустити бій 1 на 1");
        System.out.println("4) Запустити бій команда на команду");
        System.out.println("5) Записати проведений бій у файл");
        System.out.println("6) Відтворити проведений бій зі збереженого файлу");
        System.out.println("7) [Швидко] Додати кілька дроїдів для демо");
        System.out.println("8) Вийти");
    }

    private void createDroid() {
        System.out.println("Оберіть вид дроїда:");
        System.out.println("1) Warrior (танк із люттю)");
        System.out.println("2) Sniper (висока точність і крити)");
        System.out.println("3) Healer (уміє лікувати союзників)");
        int type = Inputs.readInt(sc, "Тип:", 1, 3);
        String name = Inputs.readNonEmpty(sc, "Ім'я дроїда:");

        Droid d = switch (type) {
            case 1 -> new WarriorDroid(name);
            case 2 -> new SniperDroid(name);
            default -> new HealerDroid(name);
        };
        pool.add(d);
        System.out.println(Ansi.color(Ansi.GREEN, "Створено: " + d));
    }

    private void showDroids() {
        if (pool.isEmpty()) {
            System.out.println("Список порожній.");
            return;
        }
        System.out.println(Ansi.color(Ansi.CYAN, "Доступні дроїди:"));
        for (int i = 0; i < pool.size(); i++) {
            System.out.println((i + 1) + ") " + pool.get(i));
        }
    }

    private void startDuel() {
        if (pool.size() < 2) {
            System.out.println("Потрібно мінімум 2 дроїди.");
            return;
        }
        showDroids();
        int a = Inputs.readInt(sc, "Оберіть номер першого дроїда:", 1, pool.size()) - 1;
        int b = Inputs.readInt(sc, "Оберіть номер другого дроїда:", 1, pool.size()) - 1;
        if (a == b) {
            System.out.println("Обрані однакові дроїди.");
            return;
        }

        // клонування на бій (щоб не псувати пул)
        Droid d1 = cloneForBattle(pool.get(a));
        Droid d2 = cloneForBattle(pool.get(b));

        DuelBattleEngine engine = new DuelBattleEngine();
        lastBattle = engine.fight(d1, d2);

        // вивід на екран
        lastBattle.getEvents().forEach(System.out::println);
    }

    private void startTeamBattle() {
        if (pool.size() < 2) {
            System.out.println("Потрібно мінімум 2 дроїди.");
            return;
        }
        showDroids();

        int teamSize = Inputs.readInt(sc, "Розмір команди (мін 1):", 1, Math.max(1, pool.size() / 2));

        System.out.println("Оберіть членів Команди 1:");
        List<Droid> t1 = pickTeam(teamSize);
        System.out.println("Оберіть членів Команди 2:");
        List<Droid> t2 = pickTeam(teamSize);

        TeamBattleEngine.TargetStrategy strat = chooseStrategy();
        TeamBattleEngine engine = new TeamBattleEngine(strat);

        // клонування
        List<Droid> t1b = t1.stream().map(this::cloneForBattle).toList();
        List<Droid> t2b = t2.stream().map(this::cloneForBattle).toList();

        lastBattle = engine.fight(t1b, t2b);
        lastBattle.getEvents().forEach(System.out::println);
    }

    private TeamBattleEngine.TargetStrategy chooseStrategy() {
        System.out.println("Стратегія вибору цілі:");
        System.out.println("1) Випадкова");
        System.out.println("2) З найменшим HP");
        int s = Inputs.readInt(sc, "Оберіть:", 1, 2);
        return s == 1 ? TeamBattleEngine.TargetStrategy.RANDOM : TeamBattleEngine.TargetStrategy.LOWEST_HP;
    }

    private List<Droid> pickTeam(int teamSize) {
        List<Droid> team = new ArrayList<>();
        for (int i = 0; i < teamSize; i++) {
            int idx = Inputs.readInt(sc, "Номер дроїда #" + (i + 1) + ":", 1, pool.size()) - 1;
            team.add(pool.get(idx));
        }
        return team;
    }

    private void saveLastBattle() {
        if (lastBattle == null) {
            System.out.println("Ще не було бою для збереження.");
            return;
        }
        String pathStr = Inputs.readNonEmpty(sc, "Вкажіть шлях до файлу (наприклад, logs/last_battle.txt):");
        try {
            FightIO.save(lastBattle, Path.of(pathStr));
            System.out.println(Ansi.color(Ansi.GREEN, "Збережено у файл: " + pathStr));
        } catch (Exception e) {
            System.out.println(Ansi.color(Ansi.RED, "Помилка збереження: " + e.getMessage()));
        }
    }

    private void replayFromFile() {
        String pathStr = Inputs.readNonEmpty(sc, "Вкажіть шлях до файлу журналу:");
        try {
            FightLog log = FightIO.load(Path.of(pathStr));
            FightIO.replay(log, 350);
        } catch (Exception e) {
            System.out.println(Ansi.color(Ansi.RED, "Помилка читання: " + e.getMessage()));
        }
    }

    private Droid cloneForBattle(Droid src) {
        return switch (src.getType()) {
            case "Warrior" -> new WarriorDroid(src.getName());
            case "Sniper"  -> new SniperDroid(src.getName());
            case "Healer"  -> new HealerDroid(src.getName());
            default -> throw new IllegalArgumentException("Невідомий тип: " + src.getType());
        };
    }

    /** Швидко додати стартових дроїдів для тесту меню */
    private void demoAutoPopulate() {
        pool.add(new WarriorDroid("Brutus"));
        pool.add(new SniperDroid("Hawkeye"));
        pool.add(new HealerDroid("Mercy"));
        pool.add(new WarriorDroid("Ares"));
        System.out.println(Ansi.color(Ansi.GREEN, "Додано 4 дроїди для демо."));
        showDroids();
    }
}
