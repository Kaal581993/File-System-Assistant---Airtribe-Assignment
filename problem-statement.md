# Problem Statement

## Brief
This assignment focuses on building file system tools for document and resume processing, and integrating them with an LLM via function calling / tool use.

## Learning Objectives
- Understand LLM function calling / tool use
- Implement structured tool interfaces
- Handle file I/O operations programmatically
- Parse and validate documents

---

## Assignment Requirements

### Part A: Core File System Tools (60%)

Create a Python module `fs_tools.py` with the following tools:

#### 1. `read_file(filepath: str) -> dict`
- Read resume files (`PDF`, `TXT`, `DOCX`)
- Extract text content
- Return structured response with content and metadata
- Handle errors gracefully

#### 2. `list_files(directory: str, extension: str = None) -> list`
- List all files in a directory
- Filter by extension (e.g., `.pdf`, `.txt`)
- Return file metadata (name, size, modified date)

#### 3. `write_file(filepath: str, content: str) -> dict`
- Write content to file
- Create directories if needed
- Return success/failure status

#### 4. `search_in_file(filepath: str, keyword: str) -> dict`
- Search for keywords in file content
- Return matches with context (surrounding text)
- Case-insensitive search

---

### Part B: LLM Integration (40%)

Create `llm_file_assistant.py`:
- Integrate tools with an LLM (OpenAI / Anthropic / etc.)
- LLM should be able to call tools based on user queries

#### Example Queries:
- *"Read all resumes in the resumes folder"*
- *"Find resumes mentioning Python experience"*
- *"Create a summary file for resume_john_doe.pdf"*

---

## Our Step-by-Step Learning Roadmap

To build this cleanly, we will break the project into 4 progressive phases:

- [ ] **Phase 1: Domain Models & Parser Strategy (Part A)**
  - Define structured return types (`FileMetadata`, `FileReadResult`, `SearchResult`).
  - Design the `DocumentParser` interface and `DocumentParserFactory`.
- [ ] **Phase 2: Core File Tools Implementation (Part A)**
  - Implement `read_file`, `list_files`, `write_file`, and `search_in_file` with context windowing.
  - Implement error handling & path sandboxing.
- [ ] **Phase 3: LLM Integration & Tool Registry (Part B)**
  - Explore LangChain4j / Micronaut integration or OpenAI function schemas.
  - Create the tool execution loop.
- [ ] **Phase 4: Unit Testing & Mock Interview Practice**
  - Write test cases for parsers and search algorithms.
  - Practice explaining your architecture and answering classic interview curveballs.
