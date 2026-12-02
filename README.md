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
