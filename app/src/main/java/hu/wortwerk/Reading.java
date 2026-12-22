package hu.wortwerk;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A short German text with a contextual Hungarian gloss for every word. */
public final class Reading {
    public static final class Word {
        public final String german, hungarian;
        public final int start, end;

        Word(String german, String hungarian, int start, int end) {
            this.german = german;
            this.hungarian = hungarian;
            this.start = start;
            this.end = end;
        }
    }

    public final String title, level, text;
    public final List<Word> words;

    private Reading(String title, String level, String text, List<Word> words) {
        this.title = title;
        this.level = level;
        this.text = text;
        this.words = Collections.unmodifiableList(new ArrayList<>(words));
    }

    // Header: #Hungarian title|A2 or B1. Text: German~Hungarian_gloss per word.
    // A blank line separates paragraphs. Each line contains a complete sentence.
    public static List<Reading> read(InputStream stream) throws IOException {
        List<Reading> readings = new ArrayList<>();
        String title = null, level = null;
        StringBuilder text = new StringBuilder();
        List<Word> words = new ArrayList<>();
        boolean paragraph = false;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty()) {
                    paragraph = true;
                    continue;
                }
                if (line.startsWith("#")) {
                    if (title != null) readings.add(finish(title, level, text, words));
                    String[] header = line.substring(1).split("\\|", -1);
                    if (header.length != 2 || header[0].isEmpty() ||
                        !(header[1].equals("A2") || header[1].equals("B1")))
                        throw new IOException("Invalid reading header at line " + lineNumber);
                    title = header[0];
                    level = header[1];
                    text.setLength(0);
                    words.clear();
                    paragraph = false;
                    continue;
                }
                if (title == null) throw new IOException("Reading header missing");
                if (text.length() > 0) text.append(paragraph ? "\n\n" : " ");
                paragraph = false;
                for (String token : line.split("\\s+")) {
                    String[] fields = token.split("~", -1);
                    if (fields.length != 2 || fields[0].isEmpty() || fields[1].isEmpty())
                        throw new IOException("Missing word or translation at line " + lineNumber + ": " + token);
                    String german = fields[0];
                    int start = text.length();
                    text.append(german);
                    String spelling = german.replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$", "");
                    if (spelling.isEmpty()) throw new IOException("Missing German word at line " + lineNumber);
                    int wordStart = start + german.indexOf(spelling);
                    words.add(new Word(spelling, fields[1].replace('_', ' '), wordStart, wordStart + spelling.length()));
                    text.append(' ');
                }
                text.setLength(text.length() - 1);
            }
        }
        if (title != null) readings.add(finish(title, level, text, words));
        if (readings.isEmpty()) throw new IOException("No readings");
        return Collections.unmodifiableList(readings);
    }

    private static Reading finish(String title, String level, StringBuilder text, List<Word> words) throws IOException {
        if (words.isEmpty()) throw new IOException("Empty reading: " + title);
        return new Reading(title, level, text.toString(), words);
    }
}
