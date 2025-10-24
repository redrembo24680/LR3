package io;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Простий журнал бою: заголовок + покрокові події */
public class FightLog {
    public enum Mode { DUEL, TEAM }
    private final Mode mode;
    private final String title;
    private final LocalDateTime startedAt;
    private final List<String> events = new ArrayList<>();

    public FightLog(Mode mode, String title) {
        this.mode = mode;
        this.title = title;
        this.startedAt = LocalDateTime.now();
    }

    public void add(String line) {
        events.add(line);
    }

    public Mode getMode() { return mode; }
    public String getTitle() { return title; }
    public List<String> getEvents() { return events; }
    public String metaLine() {
        return mode + "|" + startedAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "|" + title;
    }

    /** Серіалізація у простий текст */
    public String toFileText() {
        StringBuilder sb = new StringBuilder();
        sb.append("#META ").append(metaLine()).append("\n");
        for (String e : events) {
            sb.append(e).append("\n");
        }
        return sb.toString();
    }

    public static FightLog fromFileText(String text) {
        String[] lines = text.split("\\R");
        if (lines.length == 0 || !lines[0].startsWith("#META ")) {
            throw new IllegalArgumentException("Невірний формат журналу.");
        }
        String meta = lines[0].substring(6);
        String[] parts = meta.split("\\|", 3);
        Mode m = Mode.valueOf(parts[0]);
        String title = parts.length >= 3 ? parts[2] : "Replay";
        FightLog log = new FightLog(m, title);
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) log.add(lines[i]);
        }
        return log;
    }
}
