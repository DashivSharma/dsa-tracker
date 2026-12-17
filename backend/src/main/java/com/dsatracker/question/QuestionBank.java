package com.dsatracker.question;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** The 312 questions, loaded once from the classpath. Never stored in the database. */
@Component
public class QuestionBank {

    public static final String DEFAULT_RESOURCE = "questions.csv";

    private final List<Question> questions;

    public QuestionBank() {
        this(DEFAULT_RESOURCE);
    }

    public QuestionBank(String resource) {
        this.questions = List.copyOf(load(resource));
    }

    /** For tests that build a bank from known rows. */
    public QuestionBank(List<Question> questions) {
        this.questions = List.copyOf(questions);
    }

    public List<Question> all() {
        return questions;
    }

    public int size() {
        return questions.size();
    }

    /** @param order 1-based question number */
    public Question get(int order) {
        return questions.get(order - 1);
    }

    private static List<Question> load(String resource) {
        try (InputStream in = QuestionBank.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException(resource + " not found on the classpath");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String header = reader.readLine();
            if (header == null || !header.trim().equals("order,title,slug,difficulty,topic,phase,url")) {
                throw new IllegalStateException(resource + ": expected header order,title,slug,difficulty,topic,phase,url");
            }
            Map<String, Integer> phaseNumbers = new LinkedHashMap<>();
            List<Question> out = new ArrayList<>();
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                List<String> f = parseLine(line);
                if (f.size() != 7) {
                    throw new IllegalStateException(resource + " line " + lineNo + ": expected 7 columns, got " + f.size());
                }
                int order = Integer.parseInt(f.get(0).trim());
                if (order != out.size() + 1) {
                    throw new IllegalStateException(resource + " line " + lineNo + ": order must run 1,2,3… but got " + order);
                }
                String phase = f.get(5).trim();
                int phaseNumber = phaseNumbers.computeIfAbsent(phase, p -> phaseNumbers.size() + 1);
                out.add(new Question(order, f.get(1).trim(), f.get(2).trim(), f.get(3).trim(), f.get(4).trim(), phase, phaseNumber, f.get(6).trim()));
            }
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + resource, e);
        }
    }

    /** Minimal RFC 4180 line parser: commas inside double quotes are kept, "" is an escaped quote. */
    static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        fields.add(cur.toString());
        return fields;
    }
}
