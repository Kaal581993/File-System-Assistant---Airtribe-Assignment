import React, { useState } from 'react';
import { fileSystemService } from '../lib/api';
import type { FileMetaData } from '../lib/api';
import FolderSelectorModal from './FolderSelectorModal';

const ListFiles = () => {
  const [directory, setDirectory] = useState('.');
  const [extension, setExtension] = useState('');
  const [files, setFiles] = useState<FileMetaData[]>([]);
  const [hasSearched, setHasSearched] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showFolderBrowser, setShowFolderBrowser] = useState(false);

  const fetchFiles = async (targetDir: string, targetExt: string) => {
    setLoading(true);
    setError('');
    setFiles([]);
    setHasSearched(true);

    try {
      const data = await fileSystemService.listFiles(targetDir, targetExt);
      setFiles(data);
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

  const handleListFiles = async (e: React.FormEvent) => {
    e.preventDefault();
    await fetchFiles(directory, extension);
  };

  const handleFolderSelected = async (selectedDir: string) => {
    setDirectory(selectedDir);
    await fetchFiles(selectedDir, extension);
  };

  const formatBytes = (bytes: number) => {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return Math.round((bytes / Math.pow(k, i)) * 100) / 100 + ' ' + sizes[i];
  };

  const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleString();
  };

  return (
    <div className="p-6 rounded-lg shadow-md" style={{ backgroundColor: 'var(--solar-base3)' }}>
      <h2 className="text-2xl font-bold mb-4" style={{ color: 'var(--solar-base02)' }}>List Files</h2>
      <form onSubmit={handleListFiles} className="space-y-4">
        <div>
          <label htmlFor="directory" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Directory
          </label>
          <div className="flex gap-2">
            <input
              type="text"
              id="directory"
              value={directory}
              onChange={(e) => setDirectory(e.target.value)}
              placeholder="e.g., . or ./subdirectory"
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
          <label htmlFor="extension" className="block text-sm font-medium mb-1" style={{ color: 'var(--solar-base01)' }}>
            Extension Filter (optional — leave blank to list all files)
          </label>
          <input
            type="text"
            id="extension"
            value={extension}
            onChange={(e) => setExtension(e.target.value)}
            placeholder="e.g., txt, pdf, docx (optional)"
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
          disabled={loading}
          className="w-full py-2 px-4 rounded-lg transition-colors disabled:opacity-50"
          style={{
            backgroundColor: loading ? 'var(--solar-base1)' : 'var(--solar-blue)',
            color: 'var(--solar-base3)',
          }}
        >
          {loading ? 'Listing...' : 'List Files'}
        </button>
      </form>

      {error && (
        <div className="mt-4 p-4 rounded-lg" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-red)` }}>
          <p style={{ color: 'var(--solar-red)' }}>{error}</p>
        </div>
      )}

      {files.length > 0 && (
        <div className="mt-4">
          <h3 className="font-semibold mb-2" style={{ color: 'var(--solar-base02)' }}>
            Found {files.length} file{files.length !== 1 ? 's' : ''} in "{directory || '.'}"
          </h3>
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y" style={{ borderColor: 'var(--solar-base1)' }}>
              <thead style={{ backgroundColor: 'var(--solar-base2)' }}>
                <tr>
                  <th className="px-6 py-3 text-left text-xs font-medium uppercase tracking-wider" style={{ color: 'var(--solar-base01)' }}>
                    Name
                  </th>
                  <th className="px-6 py-3 text-left text-xs font-medium uppercase tracking-wider" style={{ color: 'var(--solar-base01)' }}>
                    Path
                  </th>
                  <th className="px-6 py-3 text-left text-xs font-medium uppercase tracking-wider" style={{ color: 'var(--solar-base01)' }}>
                    Extension
                  </th>
                  <th className="px-6 py-3 text-left text-xs font-medium uppercase tracking-wider" style={{ color: 'var(--solar-base01)' }}>
                    Size
                  </th>
                  <th className="px-6 py-3 text-left text-xs font-medium uppercase tracking-wider" style={{ color: 'var(--solar-base01)' }}>
                    Modified
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y" style={{ backgroundColor: 'var(--solar-base3)', borderColor: 'var(--solar-base1)' }}>
                {files.map((file, index) => (
                  <tr
                    key={index}
                    onMouseEnter={(e) => e.currentTarget && (e.currentTarget.style.backgroundColor = 'var(--solar-base2)')}
                    onMouseLeave={(e) => e.currentTarget && (e.currentTarget.style.backgroundColor = 'var(--solar-base3)')}
                  >
                    <td className="px-6 py-4 whitespace-nowrap text-sm font-medium" style={{ color: 'var(--solar-base02)' }}>
                      {file.fileName}
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-xs font-mono" style={{ color: 'var(--solar-base01)' }}>
                      {file.filePath}
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm" style={{ color: 'var(--solar-base00)' }}>
                      {file.fileExtension || '-'}
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm" style={{ color: 'var(--solar-base00)' }}>
                      {formatBytes(file.fileSizeInBytes)}
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm" style={{ color: 'var(--solar-base00)' }}>
                      {formatDate(file.fileLastModifiedTime)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {hasSearched && files.length === 0 && !loading && !error && (
        <div className="mt-4 p-4 rounded-lg text-center" style={{ backgroundColor: 'var(--solar-base2)', border: `1px solid var(--solar-base1)` }}>
          <span style={{ color: 'var(--solar-base00)' }}>No files found in "{directory || '.'}"</span>
        </div>
      )}

      <FolderSelectorModal
        isOpen={showFolderBrowser}
        onClose={() => setShowFolderBrowser(false)}
        mode="folder"
        initialDirectory={directory}
        onSelectFolder={handleFolderSelected}
        title="Select Folder to List Files"
      />
    </div>
  );
};

export default ListFiles;
