package com.autotestflow.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Tải HTML của trang đích và rút gọn thành danh sách phần tử tương tác (input, button, link...)
 * kèm locator gợi ý. Đưa danh sách này vào prompt giúp AI dùng locator CÓ THẬT thay vì đoán.
 * Giới hạn: chỉ thấy HTML tĩnh — phần tử do JavaScript render sau sẽ không có.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PageInspector {

    private static final String SELECTOR =
            "input:not([type=hidden]), textarea, select, button, a[href], [role=button], label, h1, h2, h3";

    private final AiProperties props;

    public record PageSnapshot(String url, String title, List<String> elements, String error) {
        public boolean ok() {
            return error == null;
        }
    }

    public PageSnapshot inspect(String url) {
        if (!isHttpUrl(url)) return new PageSnapshot(url, null, List.of(), "URL phải bắt đầu bằng http:// hoặc https://");
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (AutoTestFlow page inspector)")
                    .timeout(10_000)
                    .maxBodySize(2 * 1024 * 1024)
                    .followRedirects(true)
                    .get();
            return snapshot(doc, props.maxPageElements());
        } catch (Exception e) {
            log.info("Cannot inspect {}: {}", url, e.getMessage());
            return new PageSnapshot(url, null, List.of(), e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    static PageSnapshot snapshot(Document doc, int maxElements) {
        List<String> lines = new ArrayList<>();
        for (Element el : doc.select(SELECTOR)) {
            if (lines.size() >= maxElements) break;
            String line = describe(el);
            if (line != null && !lines.contains(line)) lines.add(line);
        }
        return new PageSnapshot(doc.location(), doc.title(), lines, null);
    }

    /** Ví dụ: {@code input[type=password] name="password" → locator ID=password} */
    static String describe(Element el) {
        String tag = el.tagName();
        StringBuilder sb = new StringBuilder(tag);
        String type = el.attr("type");
        if (!type.isBlank()) sb.append("[type=").append(type).append(']');

        appendAttr(sb, el, "name");
        appendAttr(sb, el, "placeholder");
        appendAttr(sb, el, "aria-label");
        appendAttr(sb, el, "value");
        if (tag.equals("a")) appendAttr(sb, el, "href");
        if (tag.equals("label")) appendAttr(sb, el, "for");

        String text = el.text().trim();
        if (!text.isEmpty()) sb.append(" text=\"").append(truncate(text, 60)).append('"');

        String locator = locator(el, text);
        if (locator == null && text.isEmpty()) return null; // không có cách nào trỏ tới → bỏ
        if (locator != null) sb.append(" → locator ").append(locator);
        return sb.toString();
    }

    private static String locator(Element el, String text) {
        String id = el.id();
        if (!id.isBlank() && id.matches("[A-Za-z][\\w-]*")) return "ID=" + id;
        String name = el.attr("name");
        if (!name.isBlank()) return "NAME=" + name;
        if (el.tagName().equals("a") && !text.isEmpty() && text.length() <= 60) return "LINK_TEXT=" + text;
        String type = el.attr("type");
        if (!type.isBlank()) return "CSS=" + el.tagName() + "[type=" + type + "]";
        String cls = el.className().trim();
        if (!cls.isEmpty()) return "CSS=" + el.tagName() + "." + cls.split("\\s+")[0];
        return null;
    }

    private static void appendAttr(StringBuilder sb, Element el, String attr) {
        String v = el.attr(attr);
        if (!v.isBlank()) sb.append(' ').append(attr).append("=\"").append(truncate(v, 60)).append('"');
    }

    private static String truncate(String s, int max) {
        String oneLine = s.replaceAll("\\s+", " ");
        return oneLine.length() <= max ? oneLine : oneLine.substring(0, max) + "…";
    }

    static boolean isHttpUrl(String url) {
        try {
            String scheme = URI.create(url.trim()).getScheme();
            return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
        } catch (Exception e) {
            return false;
        }
    }
}
