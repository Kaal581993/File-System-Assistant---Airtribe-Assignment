package com.airtribe.filesystemassistant.tool;

import com.airtribe.filesystemassistant.domain_records.AssistantQueryResult;
import com.airtribe.filesystemassistant.facade.FileSystemService;
import com.airtribe.filesystemassistant.factory.DocumentParserFactory;
import com.airtribe.filesystemassistant.strategy.impl.TxtDocumentParser;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.FinishReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ToolCallerTest {

    @TempDir
    Path tempDir;

    private FileSystemService fileSystemService;

    @BeforeEach
    void setUp() throws IOException {
        Path resumesDir = tempDir.resolve("resumes");
        Files.createDirectories(resumesDir);
        Files.writeString(resumesDir.resolve("john_doe.txt"), "John Doe - Senior Python & Java Engineer");

        DocumentParserFactory factory = new DocumentParserFactory(List.of(new TxtDocumentParser()));
        fileSystemService = new FileSystemService(factory, tempDir.toString());
    }

    @Test
    void processQueryDetailed_executesToolCallsAndSynthesizesAnswer() {
        AtomicInteger turn = new AtomicInteger(0);
        ChatModel stubChatModel = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                int step = turn.getAndIncrement();
                if (step == 0) {
                    return ChatResponse.builder()
                            .aiMessage(AiMessage.from(
                                    ToolExecutionRequest.builder()
                                            .id("call-1")
                                            .name("listFiles")
                                            .arguments("{\"directory\":\"resumes\"}")
                                            .build()
                            ))
                            .finishReason(FinishReason.TOOL_EXECUTION)
                            .build();
                } else if (step == 1) {
                    return ChatResponse.builder()
                            .aiMessage(AiMessage.from(
                                    ToolExecutionRequest.builder()
                                            .id("call-2")
                                            .name("readFile")
                                            .arguments("{\"filepath\":\"resumes/john_doe.txt\"}")
                                            .build()
                            ))
                            .finishReason(FinishReason.TOOL_EXECUTION)
                            .build();
                }
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("Found John Doe's resume mentioning Python & Java."))
                        .finishReason(FinishReason.STOP)
                        .build();
            }
        };

        ToolCaller toolCaller = new ToolCaller(fileSystemService) {
            @Override
            protected ChatModel buildChatModel(String baseUrl, String apiKey, String modelName) {
                return stubChatModel;
            }
        };

        AssistantQueryResult result = toolCaller.processQueryDetailed(
                "Find resumes mentioning Python",
                "resumes",
                "ollama",
                "qwen3:4b-instruct-2507-q4_K_M",
                null
        );

        assertTrue(result.success());
        assertEquals("Found John Doe's resume mentioning Python & Java.", result.answer());
        assertEquals(2, result.toolCalls().size());
        assertEquals("listFiles", result.toolCalls().get(0).toolName());
        assertFalse(result.toolCalls().get(0).failed());
        assertTrue(result.toolCalls().get(0).resultPreview().contains("john_doe.txt"));
        assertEquals("readFile", result.toolCalls().get(1).toolName());
        assertTrue(result.toolCalls().get(1).resultPreview().contains("Python"));
    }

    @Test
    void processQueryDetailed_openAiWithoutKey_returnsHelpfulError() {
        ToolCaller toolCaller = new ToolCaller(fileSystemService);

        AssistantQueryResult result = toolCaller.processQueryDetailed(
                "List files",
                ".",
                "openai",
                "gpt-4o-mini",
                ""
        );

        assertFalse(result.success());
        assertNotNull(result.errorMessage());
        assertTrue(result.errorMessage().contains("OpenAI API key is not configured"));
    }

    @Test
    void processQueryDetailed_emptyQuery_returnsError() {
        ToolCaller toolCaller = new ToolCaller(fileSystemService);

        AssistantQueryResult result = toolCaller.processQueryDetailed("   ", ".", null, null, null);

        assertFalse(result.success());
        assertEquals("Query must not be empty", result.errorMessage());
    }
}
