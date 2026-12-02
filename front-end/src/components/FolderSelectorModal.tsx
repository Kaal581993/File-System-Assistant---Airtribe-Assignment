import React, { useState, useEffect, useCallback } from 'react';
import { fileSystemService } from '../lib/api';
import type { FileMetaData } from '../lib/api';

interface FolderSelectorModalProps {
  isOpen: boolean;
  onClose: () => void;
  mode: 'folder' | 'file' | 'folder-or-file';
  initialDirectory?: string;
  onSelectFolder?: (directory: string) => void;
  onSelectFile?: (filepath: string) => void;
  title?: string;
}

const FolderSelectorModal: React.FC<FolderSelectorModalProps> = ({
  isOpen,
  onClose,
  mode,
  initialDirectory = '.',
  onSelectFolder,
  onSelectFile,
  title,
}) => {
  const [currentPath, setCurrentPath] = useState(initialDirectory || '.');
  const [rootDir, setRootDir] = useState<string>('');
  const [directories, setDirectories] = useState<string[]>([]);
  const [files, setFiles] = useState<FileMetaData[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const loadDirectoryContents = useCallback(async (pathToLoad: string) => {
    setLoading(true);
    setError('');
    try {
      const [dirs, fileList] = await Promise.all([
        fileSystemService.listDirectories(pathToLoad),
        fileSystemService.listFiles(pathToLoad),
      ]);
      setDirectories(dirs);
      setFiles(fileList);
    } catch (err: any) {
      if (err.response?.data?.message) {
        setError(err.response.data.message);
      } else {
        setError('Failed to load folder contents');
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (!isOpen) return;
    const startPath = initialDirectory && initialDirectory.trim() !== '' ? initialDirectory.trim() : '.';
    setCurrentPath(startPath);
    loadDirectoryContents(startPath);
    fileSystemService
      .getRootInfo()
      .then((info) => setRootDir(info.rootDir))
      .catch(() => {});
  }, [isOpen, initialDirectory, loadDirectoryContents]);

  if (!isOpen) return null;

  const navigateTo = (nextPath: string) => {
    setCurrentPath(nextPath);
    loadDirectoryContents(nextPath);
  };

  const handleEnterFolder = (folderName: string) => {
    const nextPath = currentPath === '.' ? folderName : `${currentPath}/${folderName}`;
    navigateTo(nextPath);
  };

  const handleGoUp = () => {
    if (currentPath === '.' || currentPath === '') return;
    const parts = currentPath.split('/').filter(Boolean);
    parts.pop();
    const parent = parts.length === 0 ? '.' : parts.join('/');
    navigateTo(parent);
  };

  const handleSelectCurrentFolder = () => {
    if (onSelectFolder) {
      onSelectFolder(currentPath || '.');
    }
    onClose();
  };

  const handlePickFile = (file: FileMetaData) => {
    if (onSelectFile) {
      onSelectFile(file.filePath);
      onClose();
    }
  };

  const formatBytes = (bytes: number) => {
    if (bytes === 0) return '0 B';
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return Math.round((bytes / Math.pow(k, i)) * 10) / 10 + ' ' + sizes[i];
  };

  const defaultTitle =
    mode === 'folder'
      ? 'Select Folder'
      : mode === 'file'
        ? 'Select Folder & File'
        : 'Select Target Folder or File';

  const pathSegments = currentPath === '.' ? [] : currentPath.split('/').filter(Boolean);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(0, 43, 54, 0.65)' }}
      onClick={onClose}
    >
      <div
        className="w-full max-w-2xl rounded-xl shadow-2xl overflow-hidden flex flex-col max-h-[85vh]"
        style={{
          backgroundColor: 'var(--solar-base3)',
          border: '1px solid var(--solar-base1)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div
          className="px-5 py-4 flex items-center justify-between"
          style={{
            backgroundColor: 'var(--solar-base2)',
            borderBottom: '1px solid var(--solar-base1)',
          }}
        >
          <div>
            <h3 className="text-lg font-bold" style={{ color: 'var(--solar-base02)' }}>
              📁 {title || defaultTitle}
            </h3>
            {rootDir && (
              <p className="text-xs mt-0.5 font-mono" style={{ color: 'var(--solar-base01)' }}>
                Root: {rootDir}
              </p>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            className="px-2.5 py-1 rounded-md text-sm font-medium"
            style={{
              backgroundColor: 'var(--solar-base3)',
              color: 'var(--solar-base01)',
              border: '1px solid var(--solar-base1)',
            }}
          >
            ✕ Close
          </button>
        </div>

        {/* Breadcrumb / Navigation bar */}
        <div
          className="px-5 py-2.5 flex items-center justify-between gap-2 flex-wrap"
          style={{
            backgroundColor: 'var(--solar-base2)',
            borderBottom: '1px solid var(--solar-base1)',
          }}
        >
          <div className="flex items-center gap-1 flex-wrap text-sm font-mono">
            <button
              type="button"
              onClick={() => navigateTo('.')}
              className="px-2 py-0.5 rounded hover:underline font-semibold"
              style={{ color: 'var(--solar-blue)' }}
            >
              root (.)
            </button>
            {pathSegments.map((seg, idx) => {
              const segPath = pathSegments.slice(0, idx + 1).join('/');
              return (
                <React.Fragment key={segPath}>
                  <span style={{ color: 'var(--solar-base1)' }}>/</span>
                  <button
                    type="button"
                    onClick={() => navigateTo(segPath)}
                    className="px-1.5 py-0.5 rounded hover:underline"
                    style={{ color: 'var(--solar-blue)' }}
                  >
                    {seg}
                  </button>
                </React.Fragment>
              );
            })}
          </div>
          <button
            type="button"
            onClick={handleGoUp}
            disabled={currentPath === '.' || loading}
            className="px-3 py-1 rounded text-xs font-medium disabled:opacity-40"
            style={{
              backgroundColor: 'var(--solar-base3)',
              color: 'var(--solar-base02)',
              border: '1px solid var(--solar-base1)',
            }}
          >
            ⬆️ Up
          </button>
        </div>

        {/* Body */}
        <div className="p-5 overflow-y-auto flex-1 space-y-4">
          {error && (
            <div
              className="p-3 rounded-lg text-sm"
              style={{
                backgroundColor: 'var(--solar-base2)',
                border: '1px solid var(--solar-red)',
                color: 'var(--solar-red)',
              }}
            >
              {error}
            </div>
          )}

          {loading ? (
            <div className="py-8 text-center text-sm" style={{ color: 'var(--solar-base01)' }}>
              Loading folder contents...
            </div>
          ) : (
            <>
              {/* Subfolders */}
              <div>
                <h4
                  className="text-xs font-semibold uppercase tracking-wider mb-2"
                  style={{ color: 'var(--solar-base01)' }}
                >
                  Folders ({directories.length})
                </h4>
                {directories.length === 0 ? (
                  <p className="text-sm italic" style={{ color: 'var(--solar-base1)' }}>
                    No subdirectories in this folder
                  </p>
                ) : (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    {directories.map((dir) => (
                      <button
                        key={dir}
                        type="button"
                        onClick={() => handleEnterFolder(dir)}
                        className="flex items-center gap-2 px-3 py-2 rounded-lg text-left transition-colors"
                        style={{
                          backgroundColor: 'var(--solar-base2)',
                          border: '1px solid var(--solar-base1)',
                          color: 'var(--solar-base02)',
                        }}
                      >
                        <span>📁</span>
                        <span className="truncate text-sm font-medium">{dir}</span>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Files in current folder */}
              <div>
                <h4
                  className="text-xs font-semibold uppercase tracking-wider mb-2"
                  style={{ color: 'var(--solar-base01)' }}
                >
                  Files in "{currentPath}" ({files.length})
                  {(mode === 'file' || mode === 'folder-or-file') && files.length > 0 && (
                    <span className="ml-2 normal-case font-normal" style={{ color: 'var(--solar-blue)' }}>
                      — click a file to select
                    </span>
                  )}
                </h4>
                {files.length === 0 ? (
                  <p className="text-sm italic" style={{ color: 'var(--solar-base1)' }}>
                    No files in this folder
                  </p>
                ) : (
                  <div className="space-y-1.5 max-h-60 overflow-y-auto">
                    {files.map((file) => {
                      const clickable = mode === 'file' || mode === 'folder-or-file';
                      return (
                        <div
                          key={file.filePath}
                          onClick={() => clickable && handlePickFile(file)}
                          className={`flex items-center justify-between px-3 py-2 rounded-lg text-sm ${
                            clickable ? 'cursor-pointer hover:opacity-90' : ''
                          }`}
                          style={{
                            backgroundColor: 'var(--solar-base2)',
                            border: `1px solid ${clickable ? 'var(--solar-blue)' : 'var(--solar-base1)'}`,
                            color: 'var(--solar-base02)',
                          }}
                        >
                          <div className="flex items-center gap-2 min-w-0">
                            <span>📄</span>
                            <span className="truncate font-medium">{file.fileName}</span>
                            {file.fileExtension && (
                              <span
                                className="text-xs px-1.5 py-0.5 rounded font-mono uppercase"
                                style={{
                                  backgroundColor: 'var(--solar-base3)',
                                  color: 'var(--solar-cyan)',
                                }}
                              >
                                {file.fileExtension}
                              </span>
                            )}
                          </div>
                          <div className="flex items-center gap-3 shrink-0 ml-2">
                            <span className="text-xs" style={{ color: 'var(--solar-base01)' }}>
                              {formatBytes(file.fileSizeInBytes)}
                            </span>
                            {clickable && (
                              <span
                                className="text-xs font-semibold px-2 py-0.5 rounded"
                                style={{
                                  backgroundColor: 'var(--solar-blue)',
                                  color: 'var(--solar-base3)',
                                }}
                              >
                                Select
                              </span>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            </>
          )}
        </div>

        {/* Footer */}
        <div
          className="px-5 py-3 flex items-center justify-between gap-3"
          style={{
            backgroundColor: 'var(--solar-base2)',
            borderTop: '1px solid var(--solar-base1)',
          }}
        >
          <span className="text-xs font-mono truncate" style={{ color: 'var(--solar-base01)' }}>
            Current: {currentPath}
          </span>
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-lg text-sm font-medium"
              style={{
                backgroundColor: 'var(--solar-base3)',
                color: 'var(--solar-base01)',
                border: '1px solid var(--solar-base1)',
              }}
            >
              Cancel
            </button>
            {(mode === 'folder' || mode === 'folder-or-file') && onSelectFolder && (
              <button
                type="button"
                onClick={handleSelectCurrentFolder}
                className="px-4 py-2 rounded-lg text-sm font-semibold"
                style={{
                  backgroundColor: 'var(--solar-green)',
                  color: 'var(--solar-base3)',
                }}
              >
                ✓ Select This Folder
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export default FolderSelectorModal;
