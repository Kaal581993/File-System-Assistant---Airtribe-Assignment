import React, { useState, useEffect } from 'react';
import { fileSystemService } from '../lib/api';
import type { AssistantQueryResult, AssistantStatusResult } from '../lib/api';
import FolderSelectorModal from './FolderSelectorModal';

const EXAMPLE_QUERIES = [
  'List all files in the selected folder and tell me what types of documents are there',
  'Read all resumes in the resumes folder',
  'Find resumes mentioning Python experience',
  'Create a summary file for resume_john_doe.pdf',
];

const AiAssistant = () => {
  const [query, setQuery] = useState('');
  const [directory, setDirectory] = useState('.');
  const [provider, setProvider] = useState<'auto' | 'ollama' | 'openai'>('auto');
  const [model, setModel] = useState('');
  const [apiKey, setApiKey] = useState('');
  const [status, setStatus] = useState<AssistantStatusResult | null>(null);
  const [result, setResult] = useState<AssistantQueryResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [statusLoading, setStatusLoading] = useState(false);
  const [error, setError] = useState('');
  const [showFolderBrowser, setShowFolderBrowser] = useState(false);

  const loadStatus = async () => {
    setStatusLoading(true);
    try {
      const s = await fileSystemService.getAssistantStatus();
      setStatus(s);
      if (!model && s.activeModel) {
        setModel(s.activeModel);
      }
    } catch {
      setStatus(null);
    } finally {
      setStatusLoading(false);
    }
  };

  useEffect(() => {
    loadStatus();
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!query.trim()) {
      setError('Please enter a natural language query');
      return;
    }

    setLoading(true);
    setError('');
    setResult(null);

    try {
      const response = await fileSystemService.askAssistant({
        query: query.trim(),
        directory: directory.trim() || '.',
        provider,
        model: model.trim() || undefined,
        apiKey: apiKey.trim() || undefined,
      });
      setResult(response);
      if (!response.success) {
        setError(response.errorMessage || 'Assistant query failed');
      }
    } catch (err: any) {
      if (err.response?.data?.message) {
        setError(err.response.data.message);
      } else {
        setError('Error connecting to backend LLM service');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="p-6 rounded-lg shadow-md space-y-5 min-w-0" style={{ backgroundColor: 'var(--solar-base3)' }}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold" style={{ color: 'var(--solar-base02)' }}>
            AI File Assistant (LLM Integration)
          </h2>
          <p className="text-sm mt-1" style={{ color: 'var(--solar-base01)' }}>
            Ask natural language questions — the LLM autonomously calls read, list, search, and write file tools.
          </p>
        </div>
        <button
          type="button"
          onClick={loadStatus}
          disabled={statusLoading}
          className="px-3 py-1.5 rounded-lg text-xs font-medium"
          style={{
            backgroundColor: 'var(--solar-base2)',
            color: 'var(--solar-base02)',
            border: '1px solid var(--solar-base1)',
          }}
        >
          {statusLoading ? 'Checking...' : '↻ Refresh LLM Status'}
        </button>
      </div>

      {/* Status Banner */}
      {status && (
        <div
          className="p-3 rounded-lg flex flex-wrap items-center justify-between gap-2 text-sm"
          style={{
            backgroundColor: 'var(--solar-base2)',
            border: `1px solid ${status.available ? 'var(--solar-green)' : 'var(--solar-orange)'}`,
          }}
        >
          <div className="flex items-center gap-2">
            <span
              className="inline-block w-2.5 h-2.5 rounded-full"
              style={{ backgroundColor: status.available ? 'var(--solar-green)' : 'var(--solar-orange)' }}
            />
            <span style={{ color: 'var(--solar-base02)' }}>{status.message}</span>
          </div>
          <span className="text-xs font-mono" style={{ color: 'var(--solar-base01)' }}>
            Active: {status.activeProvider} / {status.activeModel}
          </span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        {/* Folder Context with Select Folder button */}
        <div>
          <label htmlFor="assistant-dir" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Target Folder Context
          </label>
          <div className="flex gap-2">
            <input
              type="text"
              id="assistant-dir"
              value={directory}
              onChange={(e) => setDirectory(e.target.value)}
              placeholder="e.g., . or resumes"
              className="flex-1 min-w-0 px-4 py-2 rounded-lg focus:outline-none focus:ring-2"
              style={{
                border: '1px solid var(--solar-base1)',
                backgroundColor: 'var(--solar-base3)',
                color: 'var(--solar-base00)',
              }}
            />
            <button
              type="button"
              onClick={() => setShowFolderBrowser(true)}
              className="px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors shrink-0"
              style={{
                backgroundColor: 'var(--solar-cyan)',
                color: 'var(--solar-base3)',
              }}
            >
              📁 Select Folder
            </button>
          </div>
        </div>

        {/* LLM Provider & Model Config */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label htmlFor="llm-provider" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
              LLM Provider
            </label>
            <select
              id="llm-provider"
              value={provider}
              onChange={(e) => {
                const next = e.target.value as 'auto' | 'ollama' | 'openai';
                setProvider(next);
                if (next === 'openai') {
                  setModel('gpt-4o-mini');
                } else if (next === 'ollama' && status?.ollamaModels?.length) {
                  setModel(status.ollamaModels[0]);
                }
              }}
              className="w-full px-3 py-2 rounded-lg focus:outline-none"
              style={{
                border: '1px solid var(--solar-base1)',
                backgroundColor: 'var(--solar-base3)',
                color: 'var(--solar-base00)',
              }}
            >
              <option value="auto">Auto (OpenAI if key set, else Local Ollama)</option>
              <option value="ollama">Local Ollama (OpenAI-compatible)</option>
              <option value="openai">OpenAI</option>
            </select>
          </div>

          <div>
            <label htmlFor="llm-model" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
              Model
            </label>
            {provider !== 'openai' && status?.ollamaModels && status.ollamaModels.length > 0 ? (
              <select
                id="llm-model"
                value={model}
                onChange={(e) => setModel(e.target.value)}
                className="w-full px-3 py-2 rounded-lg focus:outline-none"
                style={{
                  border: '1px solid var(--solar-base1)',
                  backgroundColor: 'var(--solar-base3)',
                  color: 'var(--solar-base00)',
                }}
              >
                {status.ollamaModels.map((m) => (
                  <option key={m} value={m}>
                    {m}
                  </option>
                ))}
              </select>
            ) : (
              <input
                type="text"
                id="llm-model"
                value={model}
                onChange={(e) => setModel(e.target.value)}
                placeholder="e.g., gpt-4o-mini or qwen3:4b-instruct-2507-q4_K_M"
                className="w-full px-3 py-2 rounded-lg focus:outline-none"
                style={{
                  border: '1px solid var(--solar-base1)',
                  backgroundColor: 'var(--solar-base3)',
                  color: 'var(--solar-base00)',
                }}
              />
            )}
          </div>
        </div>

        {provider === 'openai' && (
          <div>
            <label htmlFor="openai-key" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
              OpenAI API Key (optional if OPENAI_API_KEY env var is set)
            </label>
            <input
              type="password"
              id="openai-key"
              value={apiKey}
              onChange={(e) => setApiKey(e.target.value)}
              placeholder="sk-..."
              className="w-full px-4 py-2 rounded-lg focus:outline-none"
              style={{
                border: '1px solid var(--solar-base1)',
                backgroundColor: 'var(--solar-base3)',
                color: 'var(--solar-base00)',
              }}
            />
          </div>
        )}

        {/* Quick Example Queries */}
        <div>
          <span className="block text-xs font-semibold uppercase tracking-wider mb-2" style={{ color: 'var(--solar-base01)' }}>
            Example Queries (from Problem Statement)
          </span>
          <div className="flex flex-wrap gap-2">
            {EXAMPLE_QUERIES.map((ex) => (
              <button
                key={ex}
                type="button"
                onClick={() => setQuery(ex)}
                className="text-xs px-3 py-1.5 rounded-full transition-colors text-left"
                style={{
                  backgroundColor: 'var(--solar-base2)',
                  color: 'var(--solar-blue)',
                  border: '1px solid var(--solar-base1)',
                }}
              >
                {ex}
              </button>
            ))}
          </div>
        </div>

        {/* Query Input */}
        <div>
          <label htmlFor="assistant-query" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Your Query
          </label>
          <textarea
            id="assistant-query"
            rows={3}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Ask anything about your files or folders..."
            className="w-full px-4 py-2 rounded-lg focus:outline-none focus:ring-2"
            style={{
              border: '1px solid var(--solar-base1)',
              backgroundColor: 'var(--solar-base3)',
              color: 'var(--solar-base00)',
            }}
          />
        </div>

        <button
          type="submit"
          disabled={loading || !query.trim()}
          className="w-full py-2.5 px-4 rounded-lg font-semibold transition-colors disabled:opacity-50"
          style={{
            backgroundColor: loading || !query.trim() ? 'var(--solar-base1)' : 'var(--solar-blue)',
            color: 'var(--solar-base3)',
          }}
        >
          {loading ? '🤖 Thinking & Calling File System Tools...' : '🤖 Ask AI Assistant'}
        </button>
      </form>

      {error && (
        <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: '1px solid var(--solar-red)' }}>
          <p className="text-sm" style={{ color: 'var(--solar-red)' }}>{error}</p>
        </div>
      )}

      {result && result.success && (
        <div className="space-y-4">
          {/* Answer */}
          <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: '1px solid var(--solar-green)' }}>
            <div className="flex flex-wrap items-center justify-between gap-2 mb-2">
              <h3 className="font-semibold" style={{ color: 'var(--solar-green)' }}>
                🤖 Assistant Response
              </h3>
              <span className="text-xs font-mono" style={{ color: 'var(--solar-base01)' }}>
                {result.provider} / {result.model}
                {result.totalTokens != null ? ` • ${result.totalTokens} tokens` : ''}
              </span>
            </div>
            <div className="text-sm whitespace-pre-wrap break-words leading-relaxed" style={{ color: 'var(--solar-base02)' }}>
              {result.answer}
            </div>
          </div>

          {/* Tool Executions Trace */}
          <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: '1px solid var(--solar-blue)' }}>
            <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-blue)' }}>
              🛠️ Tools Called by LLM ({result.toolCalls.length})
            </h3>
            {result.toolCalls.length === 0 ? (
              <p className="text-sm italic" style={{ color: 'var(--solar-base01)' }}>
                No tools were invoked for this response.
              </p>
            ) : (
              <div className="space-y-2.5">
                {result.toolCalls.map((call, idx) => (
                  <div
                    key={idx}
                    className="p-3 rounded-lg text-xs space-y-1.5 min-w-0"
                    style={{
                      backgroundColor: 'var(--solar-base3)',
                      border: `1px solid ${call.failed ? 'var(--solar-red)' : 'var(--solar-base1)'}`,
                    }}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-mono font-bold text-sm" style={{ color: 'var(--solar-cyan)' }}>
                        #{idx + 1} {call.toolName}
                      </span>
                      <div className="flex items-center gap-2 shrink-0">
                        <span style={{ color: 'var(--solar-base01)' }}>{call.durationMs} ms</span>
                        <span
                          className="px-2 py-0.5 rounded font-semibold"
                          style={{
                            backgroundColor: call.failed ? 'var(--solar-red)' : 'var(--solar-green)',
                            color: 'var(--solar-base3)',
                          }}
                        >
                          {call.failed ? 'FAILED' : 'OK'}
                        </span>
                      </div>
                    </div>
                    <div>
                      <span className="font-semibold" style={{ color: 'var(--solar-base01)' }}>Arguments: </span>
                      <code className="font-mono break-all" style={{ color: 'var(--solar-base02)' }}>
                        {call.arguments}
                      </code>
                    </div>
                    <div>
                      <span className="font-semibold" style={{ color: 'var(--solar-base01)' }}>Result: </span>
                      <pre
                        className="mt-1 p-2 rounded font-mono whitespace-pre-wrap break-all max-h-36 overflow-y-auto"
                        style={{ backgroundColor: 'var(--solar-base2)', color: 'var(--solar-base00)' }}
                      >
                        {call.resultPreview}
                      </pre>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      <FolderSelectorModal
        isOpen={showFolderBrowser}
        onClose={() => setShowFolderBrowser(false)}
        mode="folder"
        initialDirectory={directory}
        onSelectFolder={(selectedDir) => setDirectory(selectedDir)}
        title="Select Target Folder for AI Assistant"
      />
    </div>
  );
};

export default AiAssistant;
