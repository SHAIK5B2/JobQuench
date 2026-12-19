import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Card, EmptyState, ErrorState, Loader, PageHeader } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime, initials, pretty } from '../../utils/format';
import { connectSocket } from '../../utils/socket';

export default function Chat() {
  const { user } = useAuth();
  const toast = useToast();
  const [params] = useSearchParams();
  const toParam = params.get('to') ? Number(params.get('to')) : null;
  const conversations = useFetch('/chat/conversations');
  const [active, setActive] = useState(null); // { id, otherUserId, otherUserName }
  const [messages, setMessages] = useState([]);
  const [loadingMsgs, setLoadingMsgs] = useState(false);
  const [msgError, setMsgError] = useState('');
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const bottomRef = useRef(null);
  const activeRef = useRef(null);
  const reloadRef = useRef(conversations.reload);
  activeRef.current = active;
  reloadRef.current = conversations.reload;

  const list = conversations.data || [];

  const markRead = useCallback(async (id) => {
    if (!id) return;
    try {
      await api.put(`/chat/conversations/${id}/read`);
      reloadRef.current();
    } catch { /* non critical */ }
  }, []);

  const openConversation = useCallback(async (conv) => {
    setActive(conv);
    setMessages([]);
    setMsgError('');
    if (!conv.id) return;
    setLoadingMsgs(true);
    try {
      const { data } = await api.get(`/chat/conversations/${conv.id}/messages`, { params: { page: 0, size: 100 } });
      setMessages([...data.content].sort((a, b) => new Date(a.sentAt) - new Date(b.sentAt)));
      markRead(conv.id);
    } catch (e) {
      setMsgError(errorMessage(e));
    } finally {
      setLoadingMsgs(false);
    }
  }, [markRead]);

  // open the conversation requested through ?to=<userId> once conversations are loaded
  const startedFor = useRef(null);
  useEffect(() => {
    if (!toParam || !conversations.data || startedFor.current === toParam) return;
    startedFor.current = toParam;
    const existing = conversations.data.find((c) => c.otherUserId === toParam);
    if (existing) openConversation({ id: existing.id, otherUserId: existing.otherUserId, otherUserName: existing.otherUserName });
    else openConversation({ id: null, otherUserId: toParam, otherUserName: 'New conversation' });
  }, [toParam, conversations.data, openConversation]);

  useEffect(() => {
    const socket = connectSocket({
      '/user/queue/messages': (m) => {
        const cur = activeRef.current;
        if (cur && cur.id && cur.id === m.conversationId) {
          setMessages((prev) => (prev.some((x) => x.id === m.id) ? prev : [...prev, m]));
          if (m.senderId !== user.id) markRead(m.conversationId);
        } else if (cur && !cur.id && (m.senderId === cur.otherUserId || m.receiverId === cur.otherUserId)) {
          setActive({ ...cur, id: m.conversationId });
          setMessages((prev) => (prev.some((x) => x.id === m.id) ? prev : [...prev, m]));
        }
        reloadRef.current();
      },
      '/user/queue/read-receipts': (r) => {
        if (r.readerId === user.id) return;
        setMessages((prev) => prev.map((x) => (x.conversationId === r.conversationId && x.senderId === user.id ? { ...x, read: true, readAt: r.readAt } : x)));
      },
    });
    return () => socket.disconnect();
  }, [user.id, markRead]);

  useEffect(() => { bottomRef.current?.scrollIntoView({ behavior: 'smooth' }); }, [messages]);

  const send = async (e) => {
    e.preventDefault();
    const content = text.trim();
    if (!content || !active) return;
    if (content.length > 2000) { toast.error('Messages can be at most 2000 characters.'); return; }
    setSending(true);
    try {
      const { data } = await api.post('/chat/messages', { recipientId: active.otherUserId, content });
      setText('');
      setMessages((prev) => (prev.some((x) => x.id === data.id) ? prev : [...prev, data]));
      if (!active.id) setActive({ ...active, id: data.conversationId });
      conversations.reload();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setSending(false);
    }
  };

  const activeName = useMemo(() => {
    if (!active) return '';
    const c = list.find((x) => x.id === active.id);
    return c?.otherUserName || active.otherUserName;
  }, [active, list]);

  return (
    <>
      <PageHeader title="Chat" subtitle="Direct messages between students and alumni" />
      <div className="row g-3 chat-layout">
        <div className="col-md-4 h-100">
          <Card title="Conversations" className="h-100" bodyClassName="p-0 chat-list">
            {conversations.loading && !conversations.data ? <Loader /> : conversations.error ? (
              <div className="p-3"><ErrorState message={conversations.error} onRetry={conversations.reload} /></div>
            ) : list.length === 0 && !active ? (
              <EmptyState icon="chat-dots" title="No conversations" text="Open someone's profile (for example an alumni profile) and choose Message to start one." />
            ) : (
              <ul className="list-group list-group-flush">
                {active && !active.id && (
                  <li className="list-group-item conversation-item active"><strong>{active.otherUserName}</strong><div className="small text-muted">Not started yet</div></li>
                )}
                {list.map((c) => (
                  <li key={c.id} className={`list-group-item conversation-item ${active?.id === c.id ? 'active' : ''}`}
                    onClick={() => openConversation({ id: c.id, otherUserId: c.otherUserId, otherUserName: c.otherUserName })}>
                    <div className="d-flex align-items-center gap-2">
                      <span className="avatar bg-primary text-white">{initials(c.otherUserName)}</span>
                      <div className="flex-grow-1 overflow-hidden">
                        <div className="d-flex justify-content-between">
                          <strong className="text-truncate">{c.otherUserName}</strong>
                          {c.unreadCount > 0 && <span className="badge rounded-pill bg-danger">{c.unreadCount}</span>}
                        </div>
                        <div className="small text-muted">{pretty(c.otherUserRole)}</div>
                        <div className="small text-truncate">{c.lastMessage}</div>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
        <div className="col-md-8 h-100">
          <div className="card border-0 shadow-sm h-100 d-flex flex-column">
            {!active ? (
              <div className="m-auto"><EmptyState icon="chat-square-text" title="Select a conversation" /></div>
            ) : (
              <>
                <div className="card-header bg-white fw-semibold">{activeName}</div>
                <div className="card-body chat-thread flex-grow-1">
                  {loadingMsgs ? <Loader /> : msgError ? <ErrorState message={msgError} /> : messages.length === 0 ? (
                    <p className="text-muted text-center mt-4">No messages yet. Say hello!</p>
                  ) : messages.map((m) => {
                    const mine = m.senderId === user.id;
                    return (
                      <div key={m.id} className="mb-2 d-flex flex-column">
                        <div className={`chat-bubble ${mine ? 'mine' : 'theirs'}`}>{m.content}</div>
                        <div className={`small text-muted ${mine ? 'text-end' : ''}`}>
                          {fmtDateTime(m.sentAt)}{mine && (m.read ? ' - Read' : ' - Sent')}
                        </div>
                      </div>
                    );
                  })}
                  <div ref={bottomRef} />
                </div>
                <form className="card-footer bg-white d-flex gap-2" onSubmit={send}>
                  <input className="form-control" placeholder="Type a message" value={text} maxLength={2000} onChange={(e) => setText(e.target.value)} aria-label="Message" />
                  <button className="btn btn-primary" disabled={sending || !text.trim()}><i className="bi bi-send" /></button>
                </form>
              </>
            )}
          </div>
        </div>
      </div>
    </>
  );
}
