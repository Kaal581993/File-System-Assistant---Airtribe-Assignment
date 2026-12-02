# File System Assistant

A full-stack **File System Assistant** built with **Java 25 + Micronaut**, **LangChain4j**, and a **React + TypeScript + Tailwind CSS** web interface. It provides sandboxed document parsing and file system operations (`read`, `list`, `write`, `search`) alongside LLM function calling / tool use via **OpenAI** or local **Ollama**.

---

## Features

### Part A — Core File System Tools
- **Read File (`readFile`)**: Extracts text, word count, character count, and metadata from `PDF` (Apache PDFBox), `DOCX` (Apache POI), `TXT`, and `MD` (CommonMark) files.
- **List Files & Directories (`listFiles`, `listDirectories`)**: Lists files in any folder within the sandbox root with optional extension filtering (`extension` can be omitted to list all files), plus interactive folder browsing across all UI operations.
- **Write File (`writeFile`)**: Creates or overwrites files, automatically creating parent directories when needed.
- **Search in File (`searchInFile`)**: Case-insensitive keyword search returning line numbers, character offsets, and surrounding context snippets.
- **Path Sandboxing**: Prevents directory traversal outside the configured `filesystem.root-dir`.

### Part B — LLM Integration (Function Calling / Tool Use)
- Powered by **LangChain4j** (`AiServices` + `@Tool`) with autonomous multi-step tool calling (`listDirectories`, `listFiles`, `readFile`, `searchInFile`, `writeFile`).
- Supports **OpenAI** (`gpt-4o-mini`, etc.) and **local Ollama** OpenAI-compatible endpoints (e.g., `qwen3:4b-instruct-2507-q4_K_M`, `kaal-qwen3:4b`).
- Interactive **AI Assistant (LLM)** UI tab with folder context selection, provider/model switching, example prompts, and full tool-call execution traces.

---

## Demo Video

📹 **[Watch / Download Full Application Walkthrough Video (MP4, 3.2 MB)](docs/demo/file-system-assistant-demo.mp4)**

The screen recording demonstrates end-to-end usage across every operation:
1. **List Files & Folder Selector Modal** — Browsing folders, listing all files without requiring an extension filter, and filtering by `txt`.
2. **Read File** — Picking `sample.txt` from the folder modal and inspecting metadata, word/character statistics, and parsed content.
3. **Search in File** — Selecting `sample.txt` and searching for `parser` to view line matches and context snippets.
4. **Write File** — Selecting a target folder and writing a new file with status confirmation.
5. **AI Assistant (LLM)** — Querying local Ollama (`qwen3:4b-instruct-2507-q4_K_M`) with autonomous `listFiles` and `readFile` tool calls, execution trace inspection, and Solarized Dark/Light theme switching.

---

## UI Screenshots

### 1. List Files (with Optional Extension Filter & Folder Selector)
![List Files UI](docs/screenshots/list-files.png)

### 2. Reusable Folder & File Selector Modal
![Folder Selector Modal](docs/screenshots/folder-selector-modal.png)

### 3. Read File (Metadata, Statistics & Extracted Content)
![Read File UI](docs/screenshots/read-file.png)

### 4. Search in File (Case-Insensitive Matches & Context Snippets)
![Search in File UI](docs/screenshots/search-in-file.png)

### 5. Write File (with Target Folder Selection & File Upload)
![Write File UI](docs/screenshots/write-file.png)

### 6. AI Assistant (Live LLM Integration & Tool Execution Trace)
![AI Assistant LLM UI](docs/screenshots/ai-assistant.png)

---

## Implementation Details

### Backend Architecture (Java 25 + Micronaut + LangChain4j)

The backend follows a layered, design-pattern-driven architecture under `src/main/java/com/airtribe/filesystemassistant/`:

1. **Strategy & Factory Pattern for Document Parsing (`strategy/`, `factory/`)**:
   - [`DocumentParser`](src/main/java/com/airtribe/filesystemassistant/strategy/DocumentParser.java) defines the common parsing contract (`parse(Path)` and `supportedExtensions()`).
   - Concrete `@Singleton` implementations:
     - [`PdfDocumentParser`](src/main/java/com/airtribe/filesystemassistant/strategy/impl/PdfDocumentParser.java) (Apache PDFBox 3.0.3)
     - [`DocxDocumentParser`](src/main/java/com/airtribe/filesystemassistant/strategy/impl/DocxDocumentParser.java) (Apache POI 5.4.0)
     - [`TxtDocumentParser`](src/main/java/com/airtribe/filesystemassistant/strategy/impl/TxtDocumentParser.java) (UTF-8 plain text)
     - [`MarkDownFileParser`](src/main/java/com/airtribe/filesystemassistant/strategy/impl/MarkDownFileParser.java) (CommonMark 0.24.0)
   - [`DocumentParserFactory`](src/main/java/com/airtribe/filesystemassistant/factory/DocumentParserFactory.java) receives all `DocumentParser` beans via Micronaut DI and maps normalized extensions to their corresponding strategy.

2. **Facade & Sandboxed File Operations (`facade/FileSystemService.java`)**:
   - Provides `readFile`, `listFiles`, `listDirectories`, `writeFile`, and `searchInFile`.
   - `resolveSafePath(String)` normalizes both relative and absolute paths and enforces `resolved.startsWith(rootDir)`, throwing a `SecurityException` on any directory traversal attempt (`../`).
   - `searchInFile` splits content line-by-line and uses `Pattern.compile(Pattern.quote(keyword), Pattern.CASE_INSENSITIVE)` to safely match special characters (like `C++`) and extract 60-character context windows around each match.

3. **Immutable Domain Records (`domain_records/`)**:
   - Uses Java records annotated with Micronaut `@Serdeable` and `@StagedBuilder` (`FileMetaData`, `FileReadResult`, `FileWriteResult`, `SearchInFileResult`, `KeywordMatch`, `AssistantQueryResult`, `AssistantStatusResult`, `ToolCallTrace`).
   - Null fields are omitted cleanly during serialization for compact REST and LLM payloads.

4. **LLM Tool-Calling Loop (`tool/ToolCaller.java`)**:
   - Uses LangChain4j `AiServices.builder(LlmAssistant.class)` with `OpenAiChatModel` and `maxToolCallingRoundTrips(10)`.
   - Exposes [`FileSystemLlmTools`](src/main/java/com/airtribe/filesystemassistant/tool/ToolCaller.java), a Jackson-safe adapter over `FileSystemService` that converts `java.time.Instant` timestamps into ISO-8601 strings so LangChain4j's `JacksonJsonCodec` serializes tool responses reliably without JSR-310 errors.
   - Automatically resolves the active LLM provider (`auto` uses OpenAI when `OPENAI_API_KEY` is present, or falls back to local Ollama using `OLLAMA_HOST` / `OLLAMA_BASE_URL` `/v1`).
   - Maps `Result<String>.toolExecutions()` into `List<ToolCallTrace>` (tool name, JSON arguments, truncated result preview, failure flag, and duration in ms).

5. **REST Controllers (`controller/`)**:
   - [`FilesystemController`](src/main/java/com/airtribe/filesystemassistant/controller/FilesystemController.java) exposes `/api/filesystem/root`, `/directories`, `/list` (optional `extension`), `/read`, `/write` (`@Serdeable` `WriteFileRequest`), and `/search`.
   - [`AssistantController`](src/main/java/com/airtribe/filesystemassistant/controller/AssistantController.java) exposes `/api/assistant/status` (probes OpenAI config and live Ollama `/api/tags` models) and `/api/assistant/query`.

### Frontend Architecture (React 19 + TypeScript + Vite + Tailwind CSS v4)

The frontend lives under `front-end/src/`:

1. **Typed API Client (`src/lib/api.ts`)**:
   - Centralized Axios instance (`http://localhost:8080`) with TypeScript interfaces matching all Micronaut `@Serdeable` responses (`FileMetaData`, `FileReadResult`, `FileWriteResult`, `SearchInFileResult`, `AssistantQueryResult`, `AssistantStatusResult`).

2. **Dashboard & Solarized Theme (`src/components/Dashboard.tsx`, `src/styles.css`)**:
   - Responsive sidebar navigation switching between **List Files**, **Read File**, **Write File**, **Search in File**, and **AI Assistant (LLM)**.
   - Live backend connectivity indicator polling `/api/filesystem/root`.
   - Persistent Light/Dark Solarized theme toggle backed by CSS custom properties (`--solar-base3`, `--solar-blue`, `--solar-cyan`, etc.) and `localStorage`.

3. **Reusable Folder & File Browser (`src/components/FolderSelectorModal.tsx`)**:
   - Integrated across **all 5 operations** via the **📁 Select Folder** button.
   - Fetches subdirectories (`/api/filesystem/directories`) and files (`/api/filesystem/list` without extension filter) simultaneously, displaying interactive breadcrumbs, an **Up** navigation button, folder cards, and file rows with extension badges and sizes.
   - Supports three modes:
     - `folder` (`ListFiles`, `AiAssistant`): lets the user browse and confirm **Select This Folder**.
     - `file` (`ReadFile`, `SearchInFile`): lets the user navigate folders and click any file to populate `filepath`.
     - `folder-or-file` (`WriteFile`): lets the user pick either a target folder (preserving/appending the filename) or an existing file to overwrite.

4. **AI Assistant Interface (`src/components/AiAssistant.tsx`)**:
   - Displays live LLM provider health and available Ollama models from `/api/assistant/status`.
   - Lets users switch between `Auto`, `Local Ollama`, and `OpenAI` (with optional per-request API key input), choose a target folder context, click example queries from `problem-statement.md`, and inspect both the synthesized LLM answer and the **Tools Called by LLM** execution trace.

---

## Prerequisites

- **Java 25** (JDK 25 installed and on `PATH`)
- **Node.js 18+** and **npm**
- **LLM Provider** (choose one):
  - **Local Ollama** (recommended for free local runs): Install [Ollama](https://ollama.com/) and pull a tool-capable model:
    ```bash
    ollama pull qwen3:4b-instruct-2507-q4_K_M
    ```
  - **OpenAI API**: An OpenAI API key (`OPENAI_API_KEY`).

---

## Configuration

Edit `src/main/resources/application.properties` or pass environment variables:

```properties
# Sandbox root directory (update this to the folder you want the assistant to access)
filesystem.root-dir=/home/kaal/Desktop

# LLM Provider Configuration (auto | openai | ollama)
llm.provider=${LLM_PROVIDER:auto}
llm.temperature=${LLM_TEMPERATURE:0.2}

# OpenAI Configuration
llm.openai.api-key=${OPENAI_API_KEY:}
llm.openai.base-url=https://api.openai.com/v1
llm.openai.model=${OPENAI_MODEL:gpt-4o-mini}

# Ollama OpenAI-Compatible Configuration
llm.ollama.base-url=http://localhost:11434/v1
llm.ollama.model=qwen3:4b-instruct-2507-q4_K_M
```

> **Note:** In `auto` mode, if `OPENAI_API_KEY` is set (or provided in the UI), OpenAI is used; otherwise, the backend automatically uses local Ollama (`OLLAMA_HOST` / `OLLAMA_BASE_URL` env vars are also detected automatically).

---

## Setup & Running Locally

### Option 1: Quick Start Script (Backend + Frontend)

```bash
chmod +x start-all-services.sh
./start-all-services.sh
```

This starts:
- **Micronaut Backend:** `http://localhost:8080` (logs: `/tmp/backend.log`)
- **React Frontend:** `http://localhost:3000` (logs: `/tmp/frontend.log`)

### Option 2: Start Services Manually

1. **Install frontend dependencies:**
   ```bash
   cd front-end
   npm install
   cd ..
   ```

2. **Start the Micronaut backend (Terminal 1):**
   ```bash
   # Optional: export OPENAI_API_KEY=sk-...
   ./gradlew run
   ```
   Backend runs at `http://localhost:8080`.

3. **Start the React frontend (Terminal 2):**
   ```bash
   cd front-end
   npm run dev
   ```
   Frontend runs at `http://localhost:3000`.

---

## Running Tests & Builds

### Backend Tests (JUnit 5 + Mockito)
```bash
./gradlew test
```

### Frontend Typecheck & Production Build
```bash
cd front-end
npx tsc --noEmit && npm run build
```

---

## REST API Reference

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/filesystem/root` | Returns the configured sandbox root directory |
| `GET` | `/api/filesystem/directories?directory=.` | Lists subdirectories in the given directory |
| `GET` | `/api/filesystem/list?directory=.&extension=` | Lists files in a directory (`extension` is optional) |
| `GET` | `/api/filesystem/read?filepath=...` | Reads and parses a `PDF`, `DOCX`, `TXT`, or `MD` file |
| `POST` | `/api/filesystem/write` | Writes text content to a file (`{ "filepath", "content" }`) |
| `GET` | `/api/filesystem/search?filepath=...&keyword=...` | Case-insensitive keyword search with context snippets |
| `GET` | `/api/assistant/status` | Checks active LLM provider, OpenAI config, and Ollama models |
| `POST` | `/api/assistant/query` | Runs a natural language query through the LLM tool-calling loop |

### Example LLM Query (`curl`)
```bash
curl -X POST http://localhost:8080/api/assistant/query \
  -H "Content-Type: application/json" \
  -d '{
    "query": "List all files in this folder and summarize any resumes mentioning Python",
    "directory": "resumes"
  }'
```

---

## Project Structure

```text
.
├── build.gradle
├── start-all-services.sh
├── problem-statement.md
├── docs/
│   ├── demo/                 # Screen recording walkthrough (file-system-assistant-demo.mp4)
│   └── screenshots/          # UI screenshots embedded in README
├── src/
│   ├── main/
│   │   ├── java/com/airtribe/filesystemassistant/
│   │   │   ├── controller/       # REST endpoints (FilesystemController, AssistantController)
│   │   │   ├── domain_records/   # @Serdeable domain records & staged builders
│   │   │   ├── facade/           # FileSystemService (@Tool implementations & sandboxing)
│   │   │   ├── factory/          # DocumentParserFactory
│   │   │   ├── strategy/         # DocumentParser strategy & PDF/DOCX/TXT/MD parsers
│   │   │   └── tool/             # ToolCaller (LangChain4j AiServices tool-calling loop)
│   │   └── resources/application.properties
│   └── test/                     # Unit tests for parsers, service, controller & LLM ToolCaller
└── front-end/
    ├── package.json
    └── src/
        ├── lib/api.ts            # Axios API client
        └── components/           # Dashboard, FolderSelectorModal, ListFiles, ReadFile, WriteFile, SearchInFile, AiAssistant
```
