package com.alexis.course.claude.springboot.springapi.app.converters;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfWriter;
import org.openpdf.text.pdf.draw.LineSeparator;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/**
 * Clientes en PDF con un estilo minimalista común: cabecera, tabla con líneas finas y pie con la fecha
 * y el número de página. Detalle: ficha A4 vertical. Lista: A4 horizontal con la cabecera de la tabla
 * repetida en cada página. Se envía como "attachment" (descarga), igual que CSV y Excel: Swagger UI solo
 * trata una respuesta como archivo binario si viene como attachment; con "inline" la lee como texto y
 * el PDF descargado queda dañado.
 */
@Component
public class CustomerPdfConverter extends CustomerExportConverter {

    private static final Color INK = new Color(0x1F, 0x29, 0x37);
    private static final Color MUTED = new Color(0x6B, 0x72, 0x80);
    private static final Color ACCENT = new Color(0x25, 0x63, 0xEB);
    private static final Color RULE = new Color(0xE5, 0xE7, 0xEB);
    private static final Color ZEBRA = new Color(0xF9, 0xFA, 0xFB);

    private static final Font EYEBROW = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, MUTED);
    private static final Font NAME = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, INK);
    private static final Font SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA, 11, ACCENT);
    private static final Font LABEL = FontFactory.getFont(FontFactory.HELVETICA, 9, MUTED);
    private static final Font VALUE = FontFactory.getFont(FontFactory.HELVETICA, 11, INK);
    private static final Font TABLE_HEAD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, MUTED);
    private static final Font TABLE_CELL = FontFactory.getFont(FontFactory.HELVETICA, 9, INK);
    private static final Font FOOTER = FontFactory.getFont(FontFactory.HELVETICA, 8, MUTED);

    /** Ancho relativo de cada columna de la lista, en el orden de LABELS. */
    private static final float[] LIST_WIDTHS = {0.5f, 1.2f, 1.3f, 2.4f, 1.4f, 3f};

    private static final DateTimeFormatter GENERATED_AT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public CustomerPdfConverter() {
        super(MediaType.APPLICATION_PDF, "pdf", false);
    }

    @Override
    protected void writeOne(CustomerDto customer, OutputStream out) throws IOException {
        Document document = new Document(PageSize.A4, 56, 56, 64, 64);
        try {
            open(document, out, "Cliente #" + customer.id());
            heading(document, "FICHA DE CLIENTE", customer.name() + " " + customer.lastName(), "Cliente #" + customer.id());

            PdfPTable table = new PdfPTable(new float[] {1, 3});
            table.setWidthPercentage(100);
            table.setSpacingBefore(18);
            for (Map.Entry<String, String> field : fields(customer).entrySet()) {
                table.addCell(cell(field.getKey().toUpperCase(), LABEL, null, 10, 0));
                table.addCell(cell(orDash(field.getValue()), VALUE, null, 10, 0));
            }
            document.add(table);
        } catch (DocumentException ex) {
            throw new IOException("No se pudo generar el PDF del cliente " + customer.id(), ex);
        } finally {
            close(document);
        }
    }

    @Override
    protected void writeList(List<CustomerDto> customers, OutputStream out) throws IOException {
        Document document = new Document(PageSize.A4.rotate(), 48, 48, 56, 56);
        try {
            open(document, out, "Listado de clientes");
            String count = customers.size() == 1 ? "1 cliente" : customers.size() + " clientes";
            heading(document, "LISTADO DE CLIENTES", "Clientes", count);

            if (customers.isEmpty()) {
                Paragraph empty = new Paragraph("No hay clientes registrados.", VALUE);
                empty.setSpacingBefore(18);
                document.add(empty);
                return;
            }

            PdfPTable table = new PdfPTable(LIST_WIDTHS);
            table.setWidthPercentage(100);
            table.setSpacingBefore(18);
            table.setHeaderRows(1);
            for (String label : LABELS) {
                PdfPCell head = cell(label.toUpperCase(), TABLE_HEAD, null, 7, 6);
                head.setBorderColor(MUTED);
                table.addCell(head);
            }
            int index = 0;
            for (CustomerDto customer : customers) {
                Color background = index++ % 2 == 1 ? ZEBRA : null;
                for (String value : values(customer)) {
                    table.addCell(cell(orDash(value), TABLE_CELL, background, 7, 6));
                }
            }
            document.add(table);
        } catch (DocumentException ex) {
            throw new IOException("No se pudo generar el PDF del listado de clientes", ex);
        } finally {
            close(document);
        }
    }

    private static void open(Document document, OutputStream out, String title) {
        PdfWriter writer = PdfWriter.getInstance(document, out);
        writer.setPageEvent(new Footer("Generado el " + LocalDateTime.now().format(GENERATED_AT)));
        document.addTitle(title);
        document.open();
    }

    private static void close(Document document) {
        if (document.isOpen()) {
            document.close();
        }
    }

    /** Cabecera común: antetítulo gris, título grande, subtítulo en color de acento y línea fina. */
    private static void heading(Document document, String eyebrow, String title, String subtitle) {
        Paragraph eyebrowParagraph = new Paragraph(eyebrow, EYEBROW);
        eyebrowParagraph.setSpacingAfter(6);
        document.add(eyebrowParagraph);

        document.add(new Paragraph(title, NAME));

        Paragraph subtitleParagraph = new Paragraph(subtitle, SUBTITLE);
        subtitleParagraph.setSpacingBefore(4);
        subtitleParagraph.setSpacingAfter(16);
        document.add(subtitleParagraph);

        document.add(new LineSeparator(0.75f, 100, RULE, Element.ALIGN_CENTER, 0));
    }

    private static PdfPCell cell(String text, Font font, Color background, float padding, float paddingLeft) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(RULE);
        cell.setBorderWidth(0.5f);
        cell.setPaddingTop(padding);
        cell.setPaddingBottom(padding);
        cell.setPaddingLeft(paddingLeft);
        cell.setPaddingRight(6);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        if (background != null) {
            cell.setBackgroundColor(background);
        }
        return cell;
    }

    private static String orDash(String value) {
        return value.isBlank() ? "—" : value;
    }

    /** Pie de página con una línea fina, la fecha de generación y el número de página. */
    private static final class Footer extends PdfPageEventHelper {

        private final String text;

        private Footer(String text) {
            this.text = text;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            float y = document.bottom() - 24;
            var canvas = writer.getDirectContent();
            canvas.setColorStroke(RULE);
            canvas.setLineWidth(0.5f);
            canvas.moveTo(document.left(), y + 12);
            canvas.lineTo(document.right(), y + 12);
            canvas.stroke();
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT, new Phrase(text, FOOTER), document.left(), y, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), FOOTER), document.right(), y, 0);
        }
    }
}
