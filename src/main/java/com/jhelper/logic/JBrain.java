package com.jhelper.logic;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/** Мозг J: голод, стресс, разбор команд, выбор реплик. Без привязки к Minecraft. */
public class JBrain {

    public record Reaction(String action, String animation, String emotion, String line) {}

    private static final Pattern NAME_J = Pattern.compile("(?<![\\p{L}\\p{N}])j(?![\\p{L}\\p{N}])");

    private final Random random = new Random();
    private final Map<String, String> lastLine = new HashMap<>();

    public int hunger = 0;   // 0..100
    public int stress = 0;   // 0..100
    public int quiet = 0;    // минут без просьб
    public int hungerAcc = 0;

    /** Игрок написал сообщение. null — J не реагирует (к нему не обращались). */
    public Reaction hear(String msg) {
        String t = msg.toLowerCase(Locale.ROOT);
        boolean addressed = t.contains("помощник") || NAME_J.matcher(t).find();
        if (!addressed) return null;
        quiet = 0;
        return respond(find(t));
    }

    /** Игрок нажал кнопку в меню J. */
    public Reaction byKey(String key) {
        quiet = 0;
        for (JData.Command c : JData.COMMANDS) {
            if (c.key().equals(key)) return respond(c);
        }
        return null;
    }

    private Reaction respond(JData.Command c) {
        if (c != null && c.key().equals("eat")) {              // еду J принимает всегда
            return new Reaction("eat", c.animation(), "neutral", "");
        }
        if (hunger >= 100) return say("starving", "lie", "starve");
        if (stress >= 100) return say("tantrum", "tantrum", "tantrum");

        stress = Math.min(100, stress + 10);                   // любая просьба нагружает
        if (c == null) return say("confused", "none", "idle");
        if (hunger >= 75) return say("refuse", "none", "idle");

        String situation = "ok";
        if (c.work() && hunger >= 50) situation = "ok_weak";
        else if (c.work() && hunger >= 25) situation = "ok_slow";
        if (c.work()) hunger = Math.min(100, hunger + 5);
        return say(situation, c.key(), c.animation());
    }

    /** Команда из меню (кнопка): те же правила голода и стресса, что и для чата. */
    public Reaction act(String key) {
        quiet = 0;
        boolean work = !(key.equals("stay") || key.equals("sit"));
        String anim = switch (key) {
            case "guard", "kill" -> "run";
            case "sit" -> "afk";
            case "stay" -> "idle";
            default -> "walk";
        };
        if (hunger >= 100) return say("starving", "lie", "starve");
        if (stress >= 100) return say("tantrum", "tantrum", "tantrum");
        stress = Math.min(100, stress + 10);
        if (hunger >= 75) return say("refuse", "none", "idle");
        String situation = "ok";
        if (work && hunger >= 50) situation = "ok_weak";
        else if (work && hunger >= 25) situation = "ok_slow";
        if (work) hunger = Math.min(100, hunger + 5);
        return say(situation, key, anim);
    }

    /** Прошла реальная минута. */
    public void minutePassed() {
        quiet++;
        hungerAcc++;
        if (hungerAcc >= 4) {
            hungerAcc = 0;
            hunger = Math.min(100, hunger + 1);
        }
        if (quiet >= 12) {
            stress = Math.max(0, stress - 47);
            quiet = 0;
        }
    }

    public void feed(int percent) {
        hunger = Math.max(0, hunger - percent);
    }

    /** Множитель скорости: голод замедляет работу. */
    public double speedFactor() {
        if (hunger >= 50) return 0.65;
        if (hunger >= 25) return 0.85;
        return 1.0;
    }

    public Reaction say(String situation, String action, String animation) {
        List<String[]> pool = JData.LINES.get(situation);
        if (pool == null || pool.isEmpty()) return new Reaction(action, animation, "neutral", "...");
        String[] pick = pool.get(random.nextInt(pool.size()));
        for (int i = 0; i < 5 && pool.size() > 1 && pick[1].equals(lastLine.get(situation)); i++) {
            pick = pool.get(random.nextInt(pool.size()));
        }
        lastLine.put(situation, pick[1]);
        return new Reaction(action, animation, pick[0], pick[1]);
    }

    private JData.Command find(String t) {
        for (JData.Command c : JData.COMMANDS) {
            for (String p : c.phrases()) {
                if (t.contains(p)) return c;
            }
        }
        return null;
    }
}
