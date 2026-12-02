import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080';

export interface FileMetaData {
  fileName: string;
  filePath: string;
  fileExtension: string;
  fileSizeInBytes: number;
  fileCreationDate: string;
  fileLastModifiedTime: string;
  fileLastAccessTime?: string;
}

export interface FileReadResult {
  status: 'SUCCESS' | 'ERROR';
  wordCount: number;
  characterCount: number;
  content?: string;
  metadata?: FileMetaData;
  errorMessage?: string;
}

export interface FileWriteResult {
  success: boolean;
  path: string;
  bytesWritten: number;
  message: string;
}

export interface KeywordMatch {
  lineNumber: number;
  contextSnippet: string;
  startPosition: number;
  endPosition: number;
}

export interface SearchInFileResult {
  status: 'SUCCESS' | 'ERROR';
  filePath: string;
  keyword: string;
  totalMatches: number;
  matches: KeywordMatch[];
  errorMessage?: string;
}

export interface ToolCallTrace {
  toolName: string;
  arguments: string;
  resultPreview: string;
  failed: boolean;
  durationMs: number;
}

export interface AssistantQueryRequest {
  query: string;
  directory?: string;
  provider?: string;
  model?: string;
  apiKey?: string;
}

export interface AssistantQueryResult {
  success: boolean;
  answer?: string;
  provider: string;
  model: string;
  toolCalls: ToolCallTrace[];
  totalTokens?: number;
  errorMessage?: string;
}

export interface AssistantStatusResult {
  available: boolean;
  activeProvider: string;
  activeModel: string;
  openaiConfigured: boolean;
  ollamaReachable: boolean;
  ollamaModels: string[];
  message: string;
}

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

export const fileSystemService = {
  getRootInfo: async (): Promise<{ rootDir: string }> => {
    const response = await api.get<{ rootDir: string }>('/api/filesystem/root');
    return response.data;
  },

  readFile: async (filepath: string): Promise<FileReadResult> => {
    const response = await api.get<FileReadResult>(`/api/filesystem/read?filepath=${encodeURIComponent(filepath)}`);
    return response.data;
  },

  listFiles: async (directory?: string, extension?: string): Promise<FileMetaData[]> => {
    const params = new URLSearchParams();
    params.append('directory', directory && directory.trim() !== '' ? directory.trim() : '.');
    if (extension && extension.trim() !== '') {
      params.append('extension', extension.trim());
    }
    const response = await api.get<FileMetaData[]>('/api/filesystem/list', { params });
    return response.data;
  },

  listDirectories: async (directory = '.'): Promise<string[]> => {
    const params = new URLSearchParams();
    params.append('directory', directory && directory.trim() !== '' ? directory.trim() : '.');
    const response = await api.get<string[]>('/api/filesystem/directories', { params });
    return response.data;
  },

  writeFile: async (filepath: string, content: string): Promise<FileWriteResult> => {
    const response = await api.post<FileWriteResult>('/api/filesystem/write', { filepath, content });
    return response.data;
  },

  searchInFile: async (filepath: string, keyword: string): Promise<SearchInFileResult> => {
    const response = await api.get<SearchInFileResult>(
      `/api/filesystem/search?filepath=${encodeURIComponent(filepath)}&keyword=${encodeURIComponent(keyword)}`
    );
    return response.data;
  },

  getAssistantStatus: async (): Promise<AssistantStatusResult> => {
    const response = await api.get<AssistantStatusResult>('/api/assistant/status');
    return response.data;
  },

  askAssistant: async (request: AssistantQueryRequest): Promise<AssistantQueryResult> => {
    const response = await api.post<AssistantQueryResult>('/api/assistant/query', request);
    return response.data;
  },
};

export default api;
