import React, { useState } from 'react';
import { fileSystemService } from '../lib/api';
import type { FileReadResult } from '../lib/api';
import FolderSelectorModal from './FolderSelectorModal';

const ReadFile = () => {
  const [filepath, setFilepath] = useState('');
  const [result, setResult] = useState<FileReadResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showFolderBrowser, setShowFolderBrowser] = useState(false);

  const handleReadFile = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setResult(null);

    if (!filepath || filepath.trim() === '') {
      setError('File path is required');
      setLoading(false);
      return;
    }

    try {
      const data = await fileSystemService.readFile(filepath);
      setResult(data);
      if (data.status === 'ERROR') {
        setError(data.errorMessage || 'Failed to read file');
      }
    } catch (err: any) {
      if (err.response?.data) {
        const errorData = err.response.data;
        setError(`${errorData.field}: ${errorData.message}`);
      } else {
        setError('Error connecting to server');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="p-6 rounded-lg shadow-md" style={{ backgroundColor: 'var(--solar-base3)' }}>
      <h2 className="text-2xl font-bold mb-4" style={{ color: 'var(--solar-base02)' }}>Read File</h2>
      <form onSubmit={handleReadFile} className="space-y-4">
        <div>
          <label htmlFor="filepath" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            File Path
          </label>
          <div className="flex gap-2">
            <input
              type="text"
              id="filepath"
              value={filepath}
              onChange={(e) => setFilepath(e.target.value)}
              placeholder="e.g., sample.txt or folder/resume.pdf"
              className="flex-1 px-4 py-2 rounded-lg focus:outline-none focus:ring-2"
              style={{
                border: `1px solid var(--solar-base1)`,
                backgroundColor: 'var(--solar-base3)',
                color: 'var(--solar-base00)',
                '--tw-ring-color': 'var(--solar-blue)',
              } as React.CSSProperties}
            />
            <button
              type="button"
              onClick={() => setShowFolderBrowser(true)}
              className="px-4 py-2 rounded-lg font-medium whitespace-nowrap transition-colors"
              style={{
                backgroundColor: 'var(--solar-cyan)',
                color: 'var(--solar-base3)',
              }}
            >
              📁 Select Folder
            </button>
          </div>
        </div>
        <button
          type="submit"
          disabled={loading || !filepath}
          className="w-full py-2 px-4 rounded-lg transition-colors disabled:opacity-50"
          style={{
            backgroundColor: loading || !filepath ? 'var(--solar-base1)' : 'var(--solar-blue)',
            color: 'var(--solar-base3)',
          }}
        >
          {loading ? 'Reading...' : 'Read File'}
        </button>
      </form>

      {error && (
        <div className="mt-4 p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-red)` }}>
          <p style={{ color: 'var(--solar-red)' }}>{error}</p>
        </div>
      )}

      {result && result.status === 'SUCCESS' && (
        <div className="mt-4 space-y-4">
          <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-green)` }}>
            <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-green)' }}>File Metadata</h3>
            {result.metadata && (
              <div className="text-sm space-y-1" style={{ color: 'var(--solar-base00)' }}>
                <p><strong>Name:</strong> {result.metadata.fileName}</p>
                <p><strong>Path:</strong> {result.metadata.filePath}</p>
                <p><strong>Size:</strong> {result.metadata.fileSizeInBytes} bytes</p>
                <p><strong>Extension:</strong> {result.metadata.fileExtension}</p>
              </div>
            )}
          </div>
          <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-blue)` }}>
            <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-blue)' }}>Statistics</h3>
            <p className="text-sm" style={{ color: 'var(--solar-base00)' }}>
              <strong>Words:</strong> {result.wordCount} | <strong>Characters:</strong> {result.characterCount}
            </p>
          </div>
          <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-base1)` }}>
            <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-base02)' }}>Content</h3>
            <pre className="text-sm whitespace-pre-wrap break-words" style={{ color: 'var(--solar-base00)' }}>{result.content}</pre>
          </div>
        </div>
      )}

      <FolderSelectorModal
        isOpen={showFolderBrowser}
        onClose={() => setShowFolderBrowser(false)}
        mode="file"
        onSelectFile={(selectedFile) => setFilepath(selectedFile)}
        title="Select Folder & Pick File to Read"
      />
    </div>
  );
};

export default ReadFile;
