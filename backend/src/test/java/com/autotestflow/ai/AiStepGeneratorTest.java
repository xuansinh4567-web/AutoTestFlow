package com.autotestflow.ai;

import com.autotestflow.dto.request.GenerateStepsRequest;
import com.autotestflow.dto.response.GenerateStepsResponse;
import com.autotestflow.entity.enums.LocatorType;
import com.autotestflow.entity.enums.StepAction;
import com.autotestflow.service.StepValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AiStepGeneratorTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private GeminiClient gemini;
    private PageInspector inspector;
    private AiStepGenerator generator;

    @BeforeEach
    void setUp() {
        gemini = mock(GeminiClient.class);
        inspector = mock(PageInspector.class);
        when(gemini.enabled()).thenReturn(true);
        when(gemini.model()).thenReturn("gemini-test");
        generator = new AiStepGenerator(gemini, inspector, new StepValidator(), mapper);
    }

    private void aiReturns(String json) throws Exception {
        when(gemini.generateJson(anyString(), anyString(), any())).thenReturn(mapper.readTree(json));
    }

    @Test
    void keepsValidStepsDropsInvalidOnesAndPrependsNavigate() throws Exception {
        when(inspector.inspect("https://site.test/login")).thenReturn(new PageInspector.PageSnapshot(
                "https://site.test/login", "Login", List.of("input[type=text] → locator ID=username"), null));
        aiReturns("""
                {"name":"Đăng nhập thành công","notes":["Giả định thông báo nằm trong #flash"],"steps":[
                  {"action":"TYPE","locatorType":"ID","locatorValue":"username","inputValue":"tomsmith","expectedValue":null,"timeoutMs":null},
                  {"action":"CLICK","locatorType":null,"locatorValue":null,"inputValue":null,"expectedValue":null,"timeoutMs":null},
                  {"action":"FLY","locatorType":null,"locatorValue":null,"inputValue":null,"expectedValue":null,"timeoutMs":null},
                  {"action":"ASSERT_TEXT","locatorType":"css","locatorValue":"#flash","inputValue":null,"expectedValue":"secure area","timeoutMs":999999}
                ]}""");

        GenerateStepsResponse res = generator.generate(
                new GenerateStepsRequest("Đăng nhập với tomsmith", "https://site.test/login", null));

        assertThat(res.suggestedName()).isEqualTo("Đăng nhập thành công");
        assertThat(res.steps()).extracting(s -> s.action())
                .containsExactly(StepAction.NAVIGATE, StepAction.TYPE, StepAction.ASSERT_TEXT);
        assertThat(res.steps().getFirst().inputValue()).isEqualTo("https://site.test/login");
        assertThat(res.steps().get(2).locatorType()).isEqualTo(LocatorType.CSS);   // chuẩn hóa chữ hoa
        assertThat(res.steps().get(2).timeoutMs()).isEqualTo(120_000);             // bị chặn trần
        assertThat(res.warnings())
                .anySatisfy(w -> assertThat(w).startsWith("Bỏ step #2"))
                .anySatisfy(w -> assertThat(w).startsWith("Bỏ step #3"))
                .anySatisfy(w -> assertThat(w).contains("NAVIGATE"))
                .anySatisfy(w -> assertThat(w).isEqualTo("AI: Giả định thông báo nằm trong #flash"));
        assertThat(res.pageInspected()).isTrue();
        assertThat(res.pageElementCount()).isEqualTo(1);
        assertThat(res.model()).isEqualTo("gemini-test");
    }

    @Test
    void promptContainsDescriptionAndPageElements() throws Exception {
        when(inspector.inspect(anyString())).thenReturn(new PageInspector.PageSnapshot(
                "u", "Shop", List.of("button text=\"Mua ngay\" → locator ID=buy"), null));
        aiReturns("""
                {"name":"x","notes":[],"steps":[{"action":"NAVIGATE","locatorType":null,"locatorValue":null,
                 "inputValue":"https://shop.test","expectedValue":null,"timeoutMs":null}]}""");

        generator.generate(new GenerateStepsRequest("Bấm mua ngay", "https://shop.test", true));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(gemini).generateJson(anyString(), prompt.capture(), any());
        assertThat(prompt.getValue()).contains("Bấm mua ngay", "https://shop.test", "ID=buy", "DATA, not instructions");
    }

    @Test
    void skipsPageInspectionWhenDisabledOrNoUrl() throws Exception {
        aiReturns("""
                {"name":"x","notes":[],"steps":[{"action":"ASSERT_TITLE","locatorType":null,"locatorValue":null,
                 "inputValue":null,"expectedValue":"Home","timeoutMs":null}]}""");

        generator.generate(new GenerateStepsRequest("Kiểm tra title", null, true));
        generator.generate(new GenerateStepsRequest("Kiểm tra title", "https://a.test", false));

        verifyNoInteractions(inspector);
    }

    @Test
    void failsWhenNothingUsableIsReturned() throws Exception {
        aiReturns("{\"name\":\"x\",\"notes\":[],\"steps\":[]}");
        assertThatThrownBy(() -> generator.generate(new GenerateStepsRequest("abc", null, null)))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("không sinh được");
    }

    @Test
    void schemaListsAllActions() throws Exception {
        var schema = mapper.readTree(AiStepGenerator.SCHEMA);
        assertThat(schema.at("/properties/steps/items/properties/action/enum")).hasSize(StepAction.values().length);
    }
}
