package com.autotestflow.ai;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PageInspectorTest {

    private static final String HTML = """
            <html><head><title>Login Page</title></head><body>
              <h2>Login Page</h2>
              <form>
                <label for="username">Username</label>
                <input type="text" id="username" name="username">
                <input type="password" name="password" placeholder="Mật khẩu">
                <input type="hidden" name="csrf" value="secret-token">
                <button class="radius btn" type="submit"><i></i> Login</button>
              </form>
              <a href="/forgot">Forgot password?</a>
              <div>plain text is ignored</div>
            </body></html>""";

    @Test
    void extractsInteractiveElementsWithSuggestedLocators() {
        var snap = PageInspector.snapshot(Jsoup.parse(HTML, "https://example.test/login"), 80);

        assertThat(snap.title()).isEqualTo("Login Page");
        assertThat(snap.elements())
                .anySatisfy(l -> assertThat(l).startsWith("input[type=text]").endsWith("→ locator ID=username"))
                .anySatisfy(l -> assertThat(l).contains("placeholder=\"Mật khẩu\"").endsWith("→ locator NAME=password"))
                .anySatisfy(l -> assertThat(l).startsWith("button[type=submit]").contains("text=\"Login\""))
                .anySatisfy(l -> assertThat(l).endsWith("→ locator LINK_TEXT=Forgot password?"))
                .noneSatisfy(l -> assertThat(l).contains("csrf"))      // input hidden bị loại (không lộ token)
                .noneSatisfy(l -> assertThat(l).contains("plain text"));
    }

    @Test
    void respectsMaxElements() {
        assertThat(PageInspector.snapshot(Jsoup.parse(HTML), 2).elements()).hasSize(2);
    }

    @Test
    void rejectsNonHttpUrls() {
        assertThat(PageInspector.isHttpUrl("https://a.b")).isTrue();
        assertThat(PageInspector.isHttpUrl("file:///etc/passwd")).isFalse();
        assertThat(PageInspector.isHttpUrl("javascript:alert(1)")).isFalse();
    }
}
