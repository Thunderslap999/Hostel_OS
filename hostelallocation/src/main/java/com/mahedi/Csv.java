package com.mahedi;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Writes RFC 4180 CSV files that open correctly in Excel, including names with commas or quotes. */
public final class Csv {
    private Csv() {}

    public static String escape(String value) {
        if (value == null) return "";
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        // A leading = + - @ makes Excel run the cell as a formula; prefix a quote to keep it plain text
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 && !value.matches("^-?\\d+(\\.\\d+)?$")) value = "'" + value;
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }

    public static String row(String... cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(cells[i]));
        }
        return sb.toString();
    }

    /** Writes header + rows. The UTF-8 BOM lets Excel show non-English names correctly. */
    public static void write(File file, String[] header, List<String[]> rows) throws IOException {
        // BufferedWriter reports a failed write (PrintWriter would hide a full disk)
        try (BufferedWriter out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            out.write('\uFEFF');
            out.write(row(header) + "\r\n");
            for (String[] r : rows) out.write(row(r) + "\r\n");
        }
    }
}
