import React, { useState } from 'react';
import { fileSystemService } from '../lib/api';
import type { FileWriteResult } from '../lib/api';
import FolderSelectorModal from './FolderSelectorModal';

const WriteFile = () => {
  const [filepath, setFilepath] = useState('');
  const [content, setContent] = useState('');
  const [result, setResult] = useState<FileWriteResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [uploadFileName, setUploadFileName] = useState('');
  const [showFolderBrowser, setShowFolderBrowser] = useState(false);

  const handleWriteFile = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setResult(null);

    if (!filepath || filepath.trim() === '') {
      setError('File path is required');
      setLoading(false);
      return;
    }

    if (content === null) {
      setError('Content is required');
      setLoading(false);
      return;
    }

    try {
      const data = await fileSystemService.writeFile(filepath, content);
      setResult(data);
      if (!data.success) {
        setError(data.message || 'Failed to write file');
      }
    } catch (err: any) {
      if (err.response?.data) {
        const errorData = err.response.data;
        setError(
          errorData.field
            ? `${errorData.field}: ${errorData.message}`
            : errorData.message || 'Failed to write file'
        );
      } else {
        setError('Error connecting to server');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      setUploadFileName(file.name);
      if (!filepath) {
        setFilepath(file.name);
      }
      const reader = new FileReader();
      reader.onload = (event) => {
        setContent(event.target?.result as string);
      };
      reader.readAsText(file);
    }
  };

  const handleFolderSelected = (selectedFolder: string) => {
    const existingName = filepath.trim().split('/').pop() || 'newfile.txt';
    if (selectedFolder === '.' || selectedFolder === '') {
      setFilepath(existingName);
    } else {
      setFilepath(`${selectedFolder}/${existingName}`);
    }
  };

  return (
    <div className="p-6 rounded-lg shadow-md" style={{ backgroundColor: 'var(--solar-base3)' }}>
      <h2 className="text-2xl font-bold mb-4" style={{ color: 'var(--solar-base02)' }}>Write File</h2>
      <form onSubmit={handleWriteFile} className="space-y-4">
        <div>
          <label htmlFor="file-upload" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Upload File (optional)
          </label>
          <input
            type="file"
            id="file-upload"
            onChange={handleFileUpload}
            className="w-full px-4 py-2 rounded-lg focus:outline-none focus:ring-2"
            style={{
              border: `1px solid var(--solar-base1)`,
              backgroundColor: 'var(--solar-base3)',
              color: 'var(--solar-base00)',
            } as React.CSSProperties}
          />
          {uploadFileName && (
            <p className="text-sm mt-1" style={{ color: 'var(--solar-green)' }}>
              Uploaded: {uploadFileName}
            </p>
          )}
        </div>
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
              placeholder="e.g., newfile.txt or subdir/newfile.txt"
              className="flex-1 px-4 py-2 rounded-lg focus:outline-none focus:ring-2"
              style={{
                border: `1px solid var(--solar-base1)`,
                backgroundColor: 'var(--solar-base3)',
                color: 'var(--solar-base00)',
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
        <div>
          <label htmlFor="content" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Content
          </label>
          <textarea
            id="content"
            value={content}
            onChange={(e) => setContent(e.target.value)}
            placeholder="Enter file content here..."
            rows={10}
            className="w-full px-4 py-2 rounded-lg focus:outline-none focus:ring-2 font-mono text-sm"
            style={{
              border: `1px solid var(--solar-base1)`,
              backgroundColor: 'var(--solar-base3)',
              color: 'var(--solar-base00)',
            } as React.CSSProperties}
          />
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
          {loading ? 'Writing...' : 'Write File'}
        </button>
      </form>

      {error && (
        <div className="mt-4 p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-red)` }}>
          <p style={{ color: 'var(--solar-red)' }}>{error}</p>
        </div>
      )}

      {result && result.success && (
        <div className="mt-4 p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-green)` }}>
          <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-green)' }}>Success!</h3>
          <p className="text-sm" style={{ color: 'var(--solar-base00)' }}>{result.message}</p>
          <p className="text-sm mt-1" style={{ color: 'var(--solar-base00)' }}>
            <strong>Path:</strong> {result.path}
          </p>
          <p className="text-sm" style={{ color: 'var(--solar-base00)' }}>
            <strong>Bytes written:</strong> {result.bytesWritten}
          </p>
        </div>
      )}

      <FolderSelectorModal
        isOpen={showFolderBrowser}
        onClose={() => setShowFolderBrowser(false)}
        mode="folder-or-file"
        onSelectFolder={handleFolderSelected}
        onSelectFile={(selectedFile) => setFilepath(selectedFile)}
        title="Select Target Folder or Existing File"
      />
    </div>
  );
};

export default WriteFile;
