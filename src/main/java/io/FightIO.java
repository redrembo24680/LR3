package io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FightIO {
    private FightIO(){}

    public static void save(FightLog log, Path path) throws IOException {
        Files.createDirectories(path.getParent() == null ? Path.of(".") : path.getParent());
        Files.writeString(path, log.toFileText());
    }

    public static FightLog load(Path path) throws IOException {
        String text = Files.readString(path);
        return FightLog.fromFileText(text);
    }

    public static void replay(FightLog log, long delayMs) {
        System.out.println("=== ВІДТВОРЕННЯ: " + log.getTitle() + " (" + log.getMode() + ") ===");
        for (String e : log.getEvents()) {
            System.out.println(e);
            try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
        }
        System.out.println("=== КІНЕЦЬ ВІДТВОРЕННЯ ===");
    }
}
