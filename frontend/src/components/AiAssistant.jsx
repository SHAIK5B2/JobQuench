import { useEffect, useRef, useState } from 'react';
import api, { errorMessage } from '../api/client';
import BrandMark from './BrandMark';

/** Floating chat assistant. Answers come from the backend, which calls the AI provider with a server-side key. */
export default function AiAssistant() {
  const [open, setOpen] = useState(false);
  const [status, setStatus] = useState(null);
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const bottom = useRef(null);

  useEffect(() => {
    if (open && !status) api.get('/ai/status').then((r) => setStatus(r.data)).catch((e) => setError(errorMessage(e)));
  }, [open, status]);
  useEffect(() => { bottom.current?.scrollIntoView?.({ behavior: 'smooth' }); }, [messages, busy]);
  // The command palette (Ctrl/Cmd+K) can open the assistant.
  useEffect(() => {
    const h = () => setOpen(true);
    window.addEventListener('jq:open-assistant', h);
    return () => window.removeEventListener('jq:open-assistant', h);
  }, []);
  useEffect(() => {
    if (!open) return undefined;
    const onKey = (e) => { if (e.key === 'Escape') setOpen(false); };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [open]);

  const send = async (content) => {
    const value = (content ?? text).trim();
    if (!value || busy) return;
    if (value.length > 4000) { setError('Messages can be at most 4000 characters.'); return; }
    const next = [...messages, { role: 'user', content: value }];
    setMessages(next);
    setText('');
    setError('');
    setBusy(true);
    try {
      const { data } = await api.post('/ai/chat', { messages: next.slice(-20) });
      setMessages([...next, { role: 'assistant', content: data.reply }]);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <button className="ai-fab" onClick={() => setOpen(!open)} aria-label={open ? 'Close AI assistant' : 'Open AI assistant'} aria-expanded={open} title="AI assistant">
        <i className={`bi bi-${open ? 'x-lg' : 'stars'}`} aria-hidden="true" />
      </button>
      {open && (
        <section className="ai-panel" aria-label="AI assistant">
          <header>
            <span className="ttl"><BrandMark />JobQuench assistant</span>
            <button className="btn btn-sm btn-outline-secondary" onClick={() => setMessages([])} disabled={!messages.length}>Clear</button>
          </header>
          <div className="ai-messages">
            {status && !status.enabled && (
              <div className="alert alert-warning small">The assistant is not switched on for this server yet. The administrator must set <code>ANTHROPIC_API_KEY</code> and restart the backend.</div>
            )}
            {!messages.length && status?.enabled && (
              <div>
                <p className="small text-muted">Ask me about resumes, interviews, hiring or placements. I cannot see other people&apos;s data or change anything in the system. Answers can be wrong, so double-check important details.</p>
                {status.suggestions.map((s) => <button key={s} className="ai-suggest" onClick={() => send(s)}>{s}</button>)}
              </div>
            )}
            {messages.map((m, i) => <div key={i} className={`ai-msg ${m.role}`}>{m.content}</div>)}
            {busy && <div className="ai-msg assistant text-muted"><span className="spinner-border spinner-border-sm me-2" />Thinking...</div>}
            {error && <div className="alert alert-danger small py-2">{error}</div>}
            <div ref={bottom} />
          </div>
          <form className="ai-form" onSubmit={(e) => { e.preventDefault(); send(); }}>
            <input className="form-control" value={text} maxLength={4000} placeholder="Type your question" aria-label="Message" disabled={busy || (status && !status.enabled)} onChange={(e) => setText(e.target.value)} />
            <button className="btn btn-primary" disabled={busy || !text.trim() || (status && !status.enabled)} aria-label="Send"><i className="bi bi-send" aria-hidden="true" /></button>
          </form>
        </section>
      )}
    </>
  );
}
