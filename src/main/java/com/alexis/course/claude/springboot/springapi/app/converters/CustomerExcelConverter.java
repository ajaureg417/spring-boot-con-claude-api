package com.alexis.course.claude.springboot.springapi.app.converters;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/**
 * Clientes en Excel (.xlsx). Detalle: título y tabla Campo / Valor.
 * Lista: título, una columna por campo, fila de cabecera fija y autofiltro.
 */
@Component
public class CustomerExcelConverter extends CustomerExportConverter {

    /** Ancho de cada columna de la lista, en caracteres, en el orden de LABELS. */
    private static final int[] LIST_WIDTHS = {8, 16, 18, 34, 18, 42};

    public CustomerExcelConverter() {
        super(ExportMediaTypes.XLSX, "xlsx", false);
    }

    @Override
    protected void writeOne(CustomerDto customer, OutputStream out) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Styles styles = new Styles(workbook);
            Sheet sheet = workbook.createSheet("Cliente");
            sheet.setColumnWidth(0, 18 * 256);
            sheet.setColumnWidth(1, 50 * 256);

            title(sheet, styles, "Ficha de cliente #" + customer.id(), 2);

            Row header = sheet.createRow(2);
            cell(header, 0, "Campo", styles.header);
            cell(header, 1, "Valor", styles.header);

            int rowIndex = 3;
            for (Map.Entry<String, String> field : fields(customer).entrySet()) {
                Row row = sheet.createRow(rowIndex++);
                cell(row, 0, field.getKey(), styles.label);
                cell(row, 1, field.getValue(), styles.value);
            }
            workbook.write(out);
        }
    }

    @Override
    protected void writeList(List<CustomerDto> customers, OutputStream out) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Styles styles = new Styles(workbook);
            Sheet sheet = workbook.createSheet("Clientes");
            for (int i = 0; i < LIST_WIDTHS.length; i++) {
                sheet.setColumnWidth(i, LIST_WIDTHS[i] * 256);
            }

            title(sheet, styles, "Listado de clientes (" + customers.size() + ")", LABELS.size());

            Row header = sheet.createRow(2);
            for (int i = 0; i < LABELS.size(); i++) {
                cell(header, i, LABELS.get(i), styles.header);
            }

            int rowIndex = 3;
            for (CustomerDto customer : customers) {
                Row row = sheet.createRow(rowIndex++);
                List<String> values = values(customer);
                for (int i = 0; i < values.size(); i++) {
                    cell(row, i, values.get(i), styles.value);
                }
            }

            int lastRow = Math.max(2, rowIndex - 1);
            sheet.setAutoFilter(new CellRangeAddress(2, lastRow, 0, LABELS.size() - 1));
            sheet.createFreezePane(0, 3);
            workbook.write(out);
        }
    }

    private static void title(Sheet sheet, Styles styles, String text, int columns) {
        Row title = sheet.createRow(0);
        title.setHeightInPoints(24);
        cell(title, 0, text, styles.title);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columns - 1));
    }

    private static void cell(Row row, int column, String value, CellStyle style) {
        var cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    /** Estilos compartidos por las hojas del libro. */
    private static final class Styles {

        private final CellStyle title;
        private final CellStyle header;
        private final CellStyle label;
        private final CellStyle value;

        private Styles(Workbook workbook) {
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            title = workbook.createCellStyle();
            title.setFont(titleFont);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            header = bordered(workbook);
            header.setFont(headerFont);
            header.setFillForegroundColor(IndexedColors.GREY_80_PERCENT.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Font labelFont = workbook.createFont();
            labelFont.setBold(true);
            label = bordered(workbook);
            label.setFont(labelFont);
            label.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            label.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            value = bordered(workbook);
        }

        private static CellStyle bordered(Workbook workbook) {
            CellStyle style = workbook.createCellStyle();
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
            short grey = IndexedColors.GREY_40_PERCENT.getIndex();
            style.setBottomBorderColor(grey);
            style.setTopBorderColor(grey);
            style.setLeftBorderColor(grey);
            style.setRightBorderColor(grey);
            return style;
        }
    }
}
