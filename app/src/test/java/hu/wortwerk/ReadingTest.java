package hu.wortwerk;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class ReadingTest {
    @Test public void everyWordInEveryReadingHasAClickableTranslation() throws Exception {
        List<Reading> readings=Reading.read(Files.newInputStream(Paths.get(
            System.getProperty("readings.path","src/main/assets/readings.txt"))));
        assertEquals(24,readings.size());
        Set<String> titles=new HashSet<>();
        Set<String> levels=new HashSet<>();
        Pattern wordPattern=Pattern.compile("[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*");
        for(Reading reading:readings) {
            assertTrue(titles.add(reading.title));
            levels.add(reading.level);
            assertTrue(reading.title,reading.words.size()>=40);
            assertTrue(reading.text.contains("\n\n"));
            Matcher matcher=wordPattern.matcher(reading.text);
            for(Reading.Word word:reading.words) {
                assertTrue(reading.title,matcher.find());
                assertEquals(matcher.start(),word.start);
                assertEquals(matcher.end(),word.end);
                assertEquals(matcher.group(),word.german);
                assertFalse(word.hungarian.trim().isEmpty());
            }
            assertFalse(matcher.find());
        }
        assertEquals(new HashSet<>(Arrays.asList("A2","B1")),levels);
    }

    @Test(expected=IOException.class) public void missingTranslationIsRejected() throws Exception {
        Reading.read(new ByteArrayInputStream("#Teszt|A2\nIch~én gehe.".getBytes(StandardCharsets.UTF_8)));
    }
}
