package com.delta.bank.store;

import java.util.ArrayList;
import java.util.List;

/**
 * A minimal RFC 4180 encoder/decoder.
 *
 * <p>Hand-rolled on purpose: this project has no third-party dependencies, so it builds with
 * nothing but a JDK. Newlines are stripped on write rather than quoted, which keeps every
 * record on exactly one line and makes the data files safe to inspect with a text editor or
 * {@code Get-Content}.</p>
 */
public final class Csv {

    private Csv() {
    }

    public static String encodeRow(Object... fields) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append(encodeField(fields[i]));
        }
        return row.toString();
    }

    public static String encodeField(Object value) {
        String text = value == null ? "" : value.toString();
        text = text.replace("\r", " ").replace("\n", " ");
        boolean needsQuotes = text.indexOf(',') >= 0
                || text.indexOf('"') >= 0
                || !text.equals(text.trim());
        if (!needsQuotes) {
            return text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }

    /** Splits one CSV line into its fields, honouring quoted sections. */
    public static List<String> decodeRow(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    boolean escapedQuote = i + 1 < line.length() && line.charAt(i + 1) == '"';
                    if (escapedQuote) {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
