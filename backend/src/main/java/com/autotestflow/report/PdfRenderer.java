package com.autotestflow.report;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Chuyển HTML (XHTML hợp lệ) sang PDF bằng openhtmltopdf.
 * Font mặc định của PDF không có dấu tiếng Việt → nạp DejaVu Sans từ classpath (jasperreports-fonts).
 */
@Component
public class PdfRenderer {

    private static final String FONT_DIR = "/net/sf/jasperreports/fonts/dejavu/";

    public byte[] render(String html) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useFont(() -> font("DejaVuSans.ttf"), "DejaVu Sans", 400, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> font("DejaVuSans-Bold.ttf"), "DejaVu Sans", 700, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> font("DejaVuSansMono.ttf"), "DejaVu Sans Mono", 400, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot render PDF report: " + e.getMessage(), e);
        }
    }

    private static InputStream font(String file) {
        InputStream in = PdfRenderer.class.getResourceAsStream(FONT_DIR + file);
        if (in == null) throw new IllegalStateException("Font not found on classpath: " + file);
        return in;
    }
}
