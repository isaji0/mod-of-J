package com.jhelper.logic;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Команды и реплики J. Читаются один раз из jhelper_data/commands.txt и lines.txt внутри мода. */
public final class JData {

    public record Command(String key, boolean work, String animation, List<String> phrases) {}

    public static final List<Command> COMMANDS = new ArrayList<>();
    public static final Map<String, List<String[]>> LINES = new HashMap<>();

    private JData() {}

    public static void load() throws IOException {
        COMMANDS.clear();
        LINES.clear();
        for (String l : read("/jhelper_data/commands.txt")) {
            String[] p = l.split("\\|");
            List<String> phrases = new ArrayList<>();
            for (String s : p[3].split(";")) phrases.add(s.trim().toLowerCase());
            COMMANDS.add(new Command(p[0].trim(), p[1].trim().equals("yes"), p[2].trim(), phrases));
        }
        for (String l : read("/jhelper_data/lines.txt")) {
            String[] p = l.split("\\|", 3);
            LINES.computeIfAbsent(p[0].trim(), k -> new ArrayList<>())
                 .add(new String[]{p[1].trim(), p[2].trim()});
        }
    }

    private static List<String> read(String path) throws IOException {
        List<String> out = new ArrayList<>();
        try (InputStream in = JData.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException("Нет файла в моде: " + path);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.replace("\uFEFF", "").trim();
                if (!line.isEmpty() && !line.startsWith("#")) out.add(line);
            }
        }
        return out;
    }
}
