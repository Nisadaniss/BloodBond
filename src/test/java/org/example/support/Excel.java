package org.example.support;

import org.apache.poi.ss.usermodel.*;
import org.junit.jupiter.params.provider.Arguments;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** src/test/resources/test-data altındaki Excel dosyasının satırlarını okur (ilk satır başlıktır). */
public final class Excel {
    private Excel() {
    }

    public static Stream<Arguments> satirlar(String dosya) {
        try (InputStream in = Excel.class.getResourceAsStream("/test-data/" + dosya)) {
            if (in == null) {
                throw new IllegalStateException("Excel dosyası bulunamadı: " + dosya);
            }
            try (Workbook book = WorkbookFactory.create(in)) {
                Sheet sheet = book.getSheetAt(0);
                DataFormatter formatter = new DataFormatter();
                int columns = sheet.getRow(0).getLastCellNum();
                List<Arguments> rows = new ArrayList<>();
                for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                    Row row = sheet.getRow(i);
                    Object[] values = new Object[columns];
                    for (int c = 0; c < columns; c++) {
                        String text = formatter.formatCellValue(row.getCell(c)).trim();
                        values[c] = text.isEmpty() ? null : text;
                    }
                    rows.add(Arguments.of(values));
                }
                return rows.stream();
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Excel okunamadı: " + dosya, e);
        }
    }
}
