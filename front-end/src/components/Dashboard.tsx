import { useState, useEffect } from 'react';
import ReadFile from './ReadFile';
import ListFiles from './ListFiles';
import WriteFile from './WriteFile';
import SearchInFile from './SearchInFile';
import AiAssistant from './AiAssistant';
import { fileSystemService } from '../lib/api';

const Dashboard = () => {
  const [activeTab, setActiveTab] = useState<'read' | 'list' | 'write' | 'search' | 'assistant'>('list');
  const [isDark, setIsDark] = useState(false);
  const [backendConnected, setBackendConnected] = useState<boolean | null>(null);

  useEffect(() => {
    const savedTheme = localStorage.getItem('theme');
    if (savedTheme === 'dark') {
      setIsDark(true);
      document.body.classList.add('dark');
    } else if (savedTheme === 'light') {
      setIsDark(false);
      document.body.classList.remove('dark');
    } else if (window.matchMedia('(prefers-color-scheme: dark)').matches) {
      setIsDark(true);
      document.body.classList.add('dark');
    }

    fileSystemService
      .getRootInfo()
      .then(() => setBackendConnected(true))
      .catch(() => setBackendConnected(false));
  }, []);

  const toggleTheme = () => {
    setIsDark(!isDark);
    if (!isDark) {
      document.body.classList.add('dark');
      localStorage.setItem('theme', 'dark');
    } else {
      document.body.classList.remove('dark');
      localStorage.setItem('theme', 'light');
    }
  };

  const tabs = [
    { id: 'list' as const, label: 'List Files', icon: '📁' },
    { id: 'read' as const, label: 'Read File', icon: '📄' },
    { id: 'write' as const, label: 'Write File', icon: '✏️' },
    { id: 'search' as const, label: 'Search in File', icon: '🔍' },
    { id: 'assistant' as const, label: 'AI Assistant (LLM)', icon: '🤖' },
  ];

  return (
    <div className="min-h-screen" style={{ backgroundColor: 'var(--solar-base3)' }}>
      <header className="shadow-lg" style={{ background: 'linear-gradient(to right, var(--solar-blue), var(--solar-cyan))', color: 'var(--solar-base3)' }}>
        <div className="container mx-auto px-4 py-6 flex justify-between items-center">
          <div>
            <h1 className="text-3xl font-bold">File System Assistant</h1>
            <p className="mt-1" style={{ color: 'var(--solar-base2)' }}>
              Interactive interface for filesystem tools & LLM function calling
            </p>
          </div>
          <button
            onClick={toggleTheme}
            className="px-4 py-2 rounded-lg transition-colors"
            style={{
              backgroundColor: 'var(--solar-base2)',
              color: 'var(--solar-base00)',
              border: `1px solid var(--solar-base1)`,
            }}
            title={isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
          >
            {isDark ? '☀️ Light' : '🌙 Dark'}
          </button>
        </div>
      </header>

      <div className="container mx-auto px-4 py-8">
        <div className="flex flex-col md:flex-row gap-6">
          <aside className="w-full md:w-64 shrink-0">
            <nav className="rounded-lg shadow-md p-4" style={{ backgroundColor: 'var(--solar-base2)' }}>
              <h2 className="text-lg font-semibold mb-4" style={{ color: 'var(--solar-base02)' }}>Operations</h2>
              <ul className="space-y-2">
                {tabs.map((tab) => (
                  <li key={tab.id}>
                    <button
                      onClick={() => setActiveTab(tab.id)}
                      className={`w-full flex items-center gap-3 px-4 py-3 rounded-lg transition-colors ${
                        activeTab === tab.id ? 'text-white' : ''
                      }`}
                      style={{
                        backgroundColor: activeTab === tab.id ? 'var(--solar-blue)' : 'transparent',
                        color: activeTab === tab.id ? 'var(--solar-base3)' : 'var(--solar-base00)',
                      }}
                    >
                      <span className="text-xl">{tab.icon}</span>
                      <span className="font-medium text-left">{tab.label}</span>
                    </button>
                  </li>
                ))}
              </ul>
            </nav>

            <div className="mt-6 rounded-lg shadow-md p-4" style={{ backgroundColor: 'var(--solar-base2)' }}>
              <h3 className="text-sm font-semibold mb-2" style={{ color: 'var(--solar-base02)' }}>Backend Status</h3>
              <div className="flex items-center gap-2">
                <div
                  className={`w-3 h-3 rounded-full ${backendConnected ? 'animate-pulse' : ''}`}
                  style={{
                    backgroundColor:
                      backendConnected === null
                        ? 'var(--solar-yellow)'
                        : backendConnected
                          ? 'var(--solar-green)'
                          : 'var(--solar-red)',
                  }}
                />
                <span className="text-sm" style={{ color: 'var(--solar-base00)' }}>
                  {backendConnected === null
                    ? 'Checking localhost:8080...'
                    : backendConnected
                      ? 'Connected to localhost:8080'
                      : 'Backend unreachable (8080)'}
                </span>
              </div>
            </div>
          </aside>

          <main className="flex-1 min-w-0">
            <div className="rounded-lg shadow-md overflow-hidden" style={{ backgroundColor: 'var(--solar-base2)' }}>
              {activeTab === 'list' && <ListFiles />}
              {activeTab === 'read' && <ReadFile />}
              {activeTab === 'write' && <WriteFile />}
              {activeTab === 'search' && <SearchInFile />}
              {activeTab === 'assistant' && <AiAssistant />}
            </div>
          </main>
        </div>

        <footer className="mt-8 text-center text-sm" style={{ color: 'var(--solar-base1)' }}>
          <p>File System Assistant Testing Interface</p>
          <p className="mt-1">Built with React, TypeScript, Micronaut, and LangChain4j</p>
        </footer>
      </div>
    </div>
  );
};

export default Dashboard;
