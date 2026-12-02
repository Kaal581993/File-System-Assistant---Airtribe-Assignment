package com.airtribe.filesystemassistant.tool;

import com.airtribe.filesystemassistant.domain_records.AssistantQueryResult;
import com.airtribe.filesystemassistant.domain_records.AssistantStatusResult;
import com.airtribe.filesystemassistant.domain_records.FileMetaData;
import com.airtribe.filesystemassistant.domain_records.FileReadResult;
import com.airtribe.filesystemassistant.domain_records.FileWriteResult;
import com.airtribe.filesystemassistant.domain_records.SearchInFileResult;
import com.airtribe.filesystemassistant.domain_records.ToolCallTrace;
import com.airtribe.filesystemassistant.facade.FileSystemService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.ToolExecution;
import io.micronaut.context.annotation.Value;
import io.micronaut.core.annotation.Nullable;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Singleton
public class ToolCaller {

    private static final Logger LOG = LoggerFactory.getLogger(ToolCaller.class);
    private static final int RESULT_PREVIEW_MAX_LEN = 600;
    private static final String DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1";
    private static final String DEFAULT_OLLAMA_BASE_URL = "http://localhost:11434/v1";
    private static final String DEFAULT_OLLAMA_MODEL = "qwen3:4b-instruct-2507-q4_K_M";

    private final FileSystemService fileSystemService;
    private final String configuredProvider;
    private final double temperature;
    private final String openAiApiKey;
    private final String openAiBaseUrl;
    private final String openAiModel;
    private final String ollamaBaseUrl;
    private final String ollamaModel;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public interface LlmAssistant {
        @SystemMessage("""
                You are a helpful File System Assistant that helps users inspect, search, summarize, and manage documents (PDF, TXT, DOCX, MD).
                You have access to these file system tools:
                - listDirectories(directory): list subdirectories inside a directory
                - listFiles(directory, extension): list files in a directory (pass null or empty string for extension to list all files)
                - readFile(filepath): read text content and metadata of PDF, TXT, DOCX, or MD files
                - searchInFile(filepath, keyword): search case-insensitively for a keyword in a file
                - writeFile(filepath, content): write content to a file, creating parent directories if needed

                Rules:
                1. Always use the tools to inspect real files and directories before answering. Never guess or fabricate file contents or file names.
                2. All paths are relative to the sandbox root directory ('.' is the root directory).
                3. When asked about resumes or files in a folder, call listFiles first to discover the exact file paths, then call readFile or searchInFile on those paths.
                4. When asked to create a summary file, read the target file first, then call writeFile with a clear summary.
                """)
        Result<String> chat(@UserMessage String userMessage);
    }

    /**
     * Adapter exposing FileSystemService tools with Jackson-safe DTOs (no java.time.Instant)
     * so LangChain4j's JacksonJsonCodec serializes tool results reliably.
     */
    public static class FileSystemLlmTools {
        private final FileSystemService service;

        public FileSystemLlmTools(FileSystemService service) {
            this.service = service;
        }

        @Tool("Lists subdirectories in a given directory")
        public List<String> listDirectories(
                @P("Directory path relative to root directory (e.g. '.' or 'resumes')")
                String directory) {
            return service.listDirectories(directory);
        }

        @Tool("Lists files in a directory with an optional extension filter")
        public List<LlmFileInfo> listFiles(
                @P("Directory path relative to root directory (e.g. '.' or 'resumes')")
                String directory,
                @P(value = "Optional file extension filter (e.g. 'pdf', 'txt', 'docx'). Omit or pass null/empty to list all files.", required = false)
                @Nullable String extension) {
            return service.listFiles(directory, extension).stream()
                    .map(FileSystemLlmTools::toLlmFileInfo)
                    .toList();
        }

        @Tool("Reads a document file (PDF, TXT, DOCX, MD) and returns its text content and metadata")
        public LlmFileReadInfo readFile(
                @P("Path to the file to read, relative to the root directory (e.g. 'sample.txt' or 'resumes/john_doe.pdf')")
                String filepath) {
            FileReadResult res = service.readFile(filepath);
            FileMetaData meta = res.metadata();
            return new LlmFileReadInfo(
                    res.status().name(),
                    res.wordCount(),
                    res.characterCount(),
                    meta != null ? meta.fileName() : null,
                    meta != null ? meta.filePath() : filepath,
                    meta != null ? meta.fileExtension() : null,
                    res.content(),
                    res.errorMessage()
            );
        }

        @Tool("Writes text content to a file, creating parent directories if needed")
        public FileWriteResult writeFile(
                @P("Target file path relative to root directory (e.g. 'summary.txt' or 'resumes/summary.txt')")
                String filepath,
                @P("Text content to write to the file")
                String content) {
            return service.writeFile(filepath, content);
        }

        @Tool("Searches case-insensitively for a keyword in a file and returns matches with surrounding context")
        public SearchInFileResult searchInFile(
                @P("Path to the file to search in, relative to root directory")
                String filepath,
                @P("Keyword to search for (case-insensitive)")
                String keyword) {
            return service.searchInFile(filepath, keyword);
        }

        private static LlmFileInfo toLlmFileInfo(FileMetaData meta) {
            return new LlmFileInfo(
                    meta.fileName(),
                    meta.filePath(),
                    meta.fileExtension(),
                    meta.fileSizeInBytes(),
                    meta.fileLastModifiedTime() != null ? meta.fileLastModifiedTime().toString() : null
            );
        }
    }

    public record LlmFileInfo(
            String fileName,
            String filePath,
            String fileExtension,
            long fileSizeInBytes,
            String lastModified
    ) {}

    public record LlmFileReadInfo(
            String status,
            int wordCount,
            int characterCount,
            String fileName,
            String filePath,
            String fileExtension,
            String content,
            String errorMessage
    ) {}

    @Inject
    public ToolCaller(
            FileSystemService fileSystemService,
            @Value("${llm.provider:auto}") String configuredProvider,
            @Value("${llm.temperature:0.2}") double temperature,
            @Value("${llm.openai.api-key:}") String openAiApiKey,
            @Value("${llm.openai.base-url:}") String openAiBaseUrl,
            @Value("${llm.openai.model:gpt-4o-mini}") String openAiModel,
            @Value("${llm.ollama.base-url:}") String ollamaBaseUrl,
            @Value("${llm.ollama.model:}") String ollamaModel) {
        this.fileSystemService = fileSystemService;
        this.configuredProvider = configuredProvider;
        this.temperature = temperature;
        this.openAiApiKey = openAiApiKey != null ? openAiApiKey.trim() : "";
        this.openAiBaseUrl = resolveOpenAiBaseUrl(openAiBaseUrl);
        this.openAiModel = (openAiModel != null && !openAiModel.isBlank()) ? openAiModel.trim() : "gpt-4o-mini";
        this.ollamaBaseUrl = resolveOllamaBaseUrl(ollamaBaseUrl);
        this.ollamaModel = resolveOllamaModel(ollamaModel);
    }

    /**
     * Convenience constructor for simple programmatic use or unit tests.
     */
    public ToolCaller(FileSystemService fileSystemService) {
        this(
                fileSystemService,
                "auto",
                0.2,
                "",
                DEFAULT_OPENAI_BASE_URL,
                "gpt-4o-mini",
                DEFAULT_OLLAMA_BASE_URL,
                DEFAULT_OLLAMA_MODEL
        );
    }

    /**
     * Processes a user query through the LLM tool-calling loop.
     *
     * @param userQuery the natural language query from the user
     * @return the LLM's synthesized conversational answer
     */
    public String processQuery(String userQuery) {
        AssistantQueryResult result = processQueryDetailed(userQuery, null, null, null, null);
        if (!result.success()) {
            throw new IllegalStateException(result.errorMessage());
        }
        return result.answer();
    }

    /**
     * Processes a user query with optional folder context and LLM provider overrides,
     * returning the final answer along with tool execution traces.
     */
    public AssistantQueryResult processQueryDetailed(
            String userQuery,
            @Nullable String directory,
            @Nullable String requestedProvider,
            @Nullable String requestedModel,
            @Nullable String requestedApiKey) {

        if (userQuery == null || userQuery.isBlank()) {
            return new AssistantQueryResult(false, null, "none", "none", List.of(), null, "Query must not be empty");
        }

        ResolvedConfig config = resolveConfig(requestedProvider, requestedModel, requestedApiKey);

        if ("openai".equals(config.provider()) && (config.apiKey() == null || config.apiKey().isBlank())) {
            return new AssistantQueryResult(
                    false,
                    null,
                    "openai",
                    config.model(),
                    List.of(),
                    null,
                    "OpenAI API key is not configured. Set OPENAI_API_KEY, provide an API key in the UI, or switch provider to Ollama."
            );
        }

        String prompt = buildPromptWithFolderContext(userQuery, directory);

        try {
            ChatModel chatModel = buildChatModel(config.baseUrl(), config.apiKey(), config.model());
            LlmAssistant assistant = AiServices.builder(LlmAssistant.class)
                    .chatModel(chatModel)
                    .tools(new FileSystemLlmTools(fileSystemService))
                    .maxToolCallingRoundTrips(10)
                    .build();

            Result<String> result = assistant.chat(prompt);
            List<ToolCallTrace> traces = mapToolExecutions(result.toolExecutions());
            Integer totalTokens = result.tokenUsage() != null ? result.tokenUsage().totalTokenCount() : null;

            return new AssistantQueryResult(
                    true,
                    result.content(),
                    config.provider(),
                    config.model(),
                    traces,
                    totalTokens,
                    null
            );
        } catch (Exception e) {
            LOG.error("LLM query execution failed (provider={}, model={}): {}", config.provider(), config.model(), e.getMessage(), e);
            return new AssistantQueryResult(
                    false,
                    null,
                    config.provider(),
                    config.model(),
                    List.of(),
                    null,
                    "LLM execution failed (" + config.provider() + " / " + config.model() + "): " + e.getMessage()
            );
        }
    }

    public AssistantStatusResult getStatus() {
        boolean openaiConfigured = !openAiApiKey.isBlank();
        List<String> ollamaModels = fetchOllamaModels();
        boolean ollamaReachable = !ollamaModels.isEmpty() || isOllamaEndpointReachable();

        ResolvedConfig active = resolveConfig(null, null, null);
        boolean available = "openai".equals(active.provider()) ? openaiConfigured : ollamaReachable;

        String activeModel = active.model();
        if ("ollama".equals(active.provider()) && !ollamaModels.isEmpty() && !ollamaModels.contains(activeModel)) {
            activeModel = selectPreferredOllamaModel(ollamaModels);
        }

        String message;
        if ("openai".equals(active.provider()) && openaiConfigured) {
            message = "OpenAI configured (" + activeModel + ")";
        } else if (ollamaReachable) {
            message = "Connected to local Ollama (" + ollamaModels.size() + " model(s) available)";
        } else {
            message = "No LLM reachable. Start Ollama or configure OPENAI_API_KEY.";
        }

        return new AssistantStatusResult(
                available,
                active.provider(),
                activeModel,
                openaiConfigured,
                ollamaReachable,
                ollamaModels,
                message
        );
    }

    protected ChatModel buildChatModel(String baseUrl, String apiKey, String modelName) {
        return OpenAiChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(120))
                .maxRetries(1)
                .build();
    }

    private ResolvedConfig resolveConfig(
            @Nullable String requestedProvider,
            @Nullable String requestedModel,
            @Nullable String requestedApiKey) {

        String effectiveApiKey = (requestedApiKey != null && !requestedApiKey.isBlank())
                ? requestedApiKey.trim()
                : openAiApiKey;

        String provider = (requestedProvider != null && !requestedProvider.isBlank() && !"auto".equalsIgnoreCase(requestedProvider))
                ? requestedProvider.trim().toLowerCase(Locale.ROOT)
                : configuredProvider.trim().toLowerCase(Locale.ROOT);

        if ("auto".equals(provider)) {
            provider = !effectiveApiKey.isBlank() ? "openai" : "ollama";
        }

        if ("openai".equals(provider)) {
            String model = (requestedModel != null && !requestedModel.isBlank()) ? requestedModel.trim() : openAiModel;
            return new ResolvedConfig("openai", openAiBaseUrl, effectiveApiKey, model);
        }

        // Default to Ollama (OpenAI-compatible endpoint)
        String model = (requestedModel != null && !requestedModel.isBlank()) ? requestedModel.trim() : ollamaModel;
        return new ResolvedConfig("ollama", ollamaBaseUrl, "ollama", model);
    }

    private String buildPromptWithFolderContext(String userQuery, @Nullable String directory) {
        if (directory == null || directory.isBlank() || ".".equals(directory.trim())) {
            return userQuery;
        }
        return "[Context: The user selected folder '" + directory.trim() + "' relative to the root directory. " +
                "Use this folder when listing or reading files unless the user explicitly mentions another folder.]\n\n" +
                userQuery;
    }

    private List<ToolCallTrace> mapToolExecutions(@Nullable List<ToolExecution> executions) {
        if (executions == null || executions.isEmpty()) {
            return List.of();
        }
        List<ToolCallTrace> traces = new ArrayList<>(executions.size());
        for (ToolExecution exec : executions) {
            String name = exec.request() != null ? exec.request().name() : "unknown";
            String args = exec.request() != null && exec.request().arguments() != null ? exec.request().arguments() : "{}";
            String rawResult = exec.result() != null ? exec.result() : "";
            String preview = rawResult.length() > RESULT_PREVIEW_MAX_LEN
                    ? rawResult.substring(0, RESULT_PREVIEW_MAX_LEN) + "... [truncated]"
                    : rawResult;
            long durationMs = exec.duration() != null ? exec.duration().toMillis() : 0L;
            traces.add(new ToolCallTrace(name, args, preview, exec.hasFailed(), durationMs));
        }
        return traces;
    }

    private String resolveOpenAiBaseUrl(@Nullable String configuredUrl) {
        String envUrl = System.getenv("OPENAI_BASE_URL");
        if (envUrl != null && !envUrl.isBlank()) {
            return envUrl.trim();
        }
        return (configuredUrl != null && !configuredUrl.isBlank()) ? configuredUrl.trim() : DEFAULT_OPENAI_BASE_URL;
    }

    private String resolveOllamaBaseUrl(@Nullable String configuredUrl) {
        String envOllamaBaseUrl = System.getenv("OLLAMA_BASE_URL");
        if (envOllamaBaseUrl != null && !envOllamaBaseUrl.isBlank()) {
            return ensureV1Suffix(envOllamaBaseUrl.trim());
        }
        String envOllamaHost = System.getenv("OLLAMA_HOST");
        if (envOllamaHost != null && !envOllamaHost.isBlank()) {
            String normalized = envOllamaHost.trim();
            if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
                normalized = "http://" + normalized;
            }
            return ensureV1Suffix(normalized);
        }
        String base = (configuredUrl != null && !configuredUrl.isBlank()) ? configuredUrl.trim() : DEFAULT_OLLAMA_BASE_URL;
        return ensureV1Suffix(base);
    }

    private String resolveOllamaModel(@Nullable String configuredModel) {
        String envModel = System.getenv("OLLAMA_MODEL");
        if (envModel != null && !envModel.isBlank()) {
            return envModel.trim();
        }
        return (configuredModel != null && !configuredModel.isBlank()) ? configuredModel.trim() : DEFAULT_OLLAMA_MODEL;
    }

    private String ensureV1Suffix(String url) {
        String cleaned = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        return cleaned.endsWith("/v1") ? cleaned : cleaned + "/v1";
    }

    private String getOllamaTagsUrl() {
        String base = ollamaBaseUrl.endsWith("/v1")
                ? ollamaBaseUrl.substring(0, ollamaBaseUrl.length() - 3)
                : ollamaBaseUrl;
        return base + "/api/tags";
    }

    private List<String> fetchOllamaModels() {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(getOllamaTagsUrl()))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return List.of();
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode modelsNode = root.get("models");
            if (modelsNode == null || !modelsNode.isArray()) {
                return List.of();
            }
            List<String> models = new ArrayList<>();
            for (JsonNode modelNode : modelsNode) {
                JsonNode nameNode = modelNode.get("name");
                if (nameNode != null && !nameNode.asText().isBlank()) {
                    models.add(nameNode.asText());
                }
            }
            return models;
        } catch (Exception e) {
            return List.of();
        }
    }

    private boolean isOllamaEndpointReachable() {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(getOllamaTagsUrl()))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 500;
        } catch (Exception e) {
            return false;
        }
    }

    private String selectPreferredOllamaModel(List<String> models) {
        for (String candidate : List.of(DEFAULT_OLLAMA_MODEL, "kaal-qwen3:4b", "kaal-qwen2.5-coder:1.5b")) {
            if (models.contains(candidate)) {
                return candidate;
            }
        }
        return models.get(0);
    }

    private record ResolvedConfig(String provider, String baseUrl, String apiKey, String model) {}
}
