import React, { useState } from 'react';
import { fileSystemService } from '../lib/api';
import type { SearchInFileResult } from '../lib/api';
import FolderSelectorModal from './FolderSelectorModal';

const SearchInFile = () => {
  const [filepath, setFilepath] = useState('');
  const [keyword, setKeyword] = useState('');
  const [result, setResult] = useState<SearchInFileResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showFolderBrowser, setShowFolderBrowser] = useState(false);

  const handleSearchInFile = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setResult(null);

    if (!filepath || filepath.trim() === '') {
      setError('File path is required');
      setLoading(false);
      return;
    }

    if (!keyword || keyword.trim() === '') {
      setError('Keyword is required');
      setLoading(false);
      return;
    }

    try {
      const data = await fileSystemService.searchInFile(filepath, keyword);
      setResult(data);
      if (data.status === 'ERROR') {
        setError(data.errorMessage || 'Failed to search file');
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
      <h2 className="text-2xl font-bold mb-4" style={{ color: 'var(--solar-base02)' }}>Search in File</h2>
      <form onSubmit={handleSearchInFile} className="space-y-4">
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
          <label htmlFor="keyword" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Keyword
          </label>
          <input
            type="text"
            id="keyword"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="e.g., Python or C++"
            className="w-full px-4 py-2 rounded-lg focus:outline-none focus:ring-2"
            style={{
              border: `1px solid var(--solar-base1)`,
              backgroundColor: 'var(--solar-base3)',
              color: 'var(--solar-base00)',
            } as React.CSSProperties}
          />
        </div>
        <button
          type="submit"
          disabled={loading || !filepath || !keyword}
          className="w-full py-2 px-4 rounded-lg transition-colors disabled:opacity-50"
          style={{
            backgroundColor: loading || !filepath || !keyword ? 'var(--solar-base1)' : 'var(--solar-blue)',
            color: 'var(--solar-base3)',
          }}
        >
          {loading ? 'Searching...' : 'Search'}
        </button>
      </form>

      {error && (
        <div className="mt-4 p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-red)` }}>
          <p style={{ color: 'var(--solar-red)' }}>{error}</p>
        </div>
      )}

      {result && result.status === 'SUCCESS' && (
        <div className="mt-4 space-y-4">
          <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-blue)` }}>
            <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-blue)' }}>Search Results</h3>
            <p className="text-sm" style={{ color: 'var(--solar-base00)' }}>
              <strong>File:</strong> {result.filePath}
            </p>
            <p className="text-sm" style={{ color: 'var(--solar-base00)' }}>
              <strong>Keyword:</strong> "{result.keyword}"
            </p>
            <p className="text-sm" style={{ color: 'var(--solar-base00)' }}>
              <strong>Total Matches:</strong> {result.totalMatches}
            </p>
          </div>

          {result.matches.length > 0 && (
            <div className="p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-base1)` }}>
              <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-base02)' }}>Matches</h3>
              <div className="space-y-3">
                {result.matches.map((match, index) => (
                  <div key={index} className="p-3 rounded" style={{ backgroundColor: 'var(--solar-base3)', border: `1px solid var(--solar-base1)` }}>
                    <div className="flex justify-between items-center mb-1">
                      <span className="text-xs font-medium" style={{ color: 'var(--solar-base01)' }}>Line {match.lineNumber}</span>
                      <span className="text-xs" style={{ color: 'var(--solar-base1)' }}>
                        Position: {match.startPosition} - {match.endPosition}
                      </span>
                    </div>
                    <pre className="text-sm whitespace-pre-wrap break-words font-mono p-2 rounded" style={{ color: 'var(--solar-base00)', backgroundColor: 'var(--solar-base2)' }}>{match.contextSnippet}</pre>
                  </div>
                ))}
              </div>
            </div>
          )}

          {result.totalMatches === 0 && (
            <div className="p-4 rounded-lg text-center" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-yellow)` }}>
              <p style={{ color: 'var(--solar-yellow)' }}>No matches found for "{result.keyword}"</p>
            </div>
          )}
        </div>
      )}

      <FolderSelectorModal
        isOpen={showFolderBrowser}
        onClose={() => setShowFolderBrowser(false)}
        mode="file"
        onSelectFile={(selectedFile) => setFilepath(selectedFile)}
        title="Select Folder & Pick File to Search"
      />
    </div>
  );
};

export default SearchInFile;
