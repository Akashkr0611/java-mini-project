package util;

import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Pure Core Java utility for exporting {@link JTable} contents to RFC-4180 CSV files.
 */
public final class CsvExporter {

    private CsvExporter() {
        // Utility class; prevent instantiation.
    }

    /**
     * Writes the column headers and rows of a {@link JTable} to a UTF-8 CSV file.
     *
     * @param table      source table
     * @param outputPath destination CSV file path
     * @throws IOException if writing fails
     */
    public static void exportTableToCsv(JTable table, Path outputPath) throws IOException {
        if (table == null) {
            throw new IllegalArgumentException("Table must not be null.");
        }
        if (outputPath == null) {
            throw new IllegalArgumentException("Output file path must not be null.");
        }

        TableModel model = table.getModel();
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            int colCount = model.getColumnCount();
            for (int col = 0; col < colCount; col++) {
                if (col > 0) {
                    writer.write(',');
                }
                writer.write(escapeCsvValue(model.getColumnName(col)));
            }
            writer.newLine();

            int rowCount = model.getRowCount();
            for (int row = 0; row < rowCount; row++) {
                for (int col = 0; col < colCount; col++) {
                    if (col > 0) {
                        writer.write(',');
                    }
                    Object value = model.getValueAt(row, col);
                    writer.write(escapeCsvValue(value != null ? value.toString() : ""));
                }
                writer.newLine();
            }
        }
    }

    static String escapeCsvValue(String raw) {
        if (raw == null) {
            return "";
        }
        boolean needsQuoting = raw.contains(",") || raw.contains("\"") || raw.contains("\n") || raw.contains("\r");
        if (!needsQuoting) {
            return raw;
        }
        return "\"" + raw.replace("\"", "\"\"") + "\"";
    }
}
