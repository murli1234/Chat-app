import React, { useEffect, useState } from 'react';
import { apiClient } from '../../services/apiClient';

export default function ConversationList({ onSelectChat, activeChatId }) {
  const [conversations, setConversations] = useState([]);
  const [allUsers, setAllUsers] = useState([]);
  const [query, setQuery] = useState('');
  const [searchError, setSearchError] = useState('');

  useEffect(() => {
    apiClient.get('/api/chat/conversations').then(res => {
      setConversations(res.data.data || []);
    }).catch(() => {});

    apiClient.get('/api/user/all').then(res => {
      setAllUsers(res.data.data || []);
    }).catch(() => {});
  }, []);

  const filteredUsers = query.trim()
    ? allUsers.filter((u) => {
        const q = query.trim().toLowerCase();
        return (u.chatId || '').toLowerCase().includes(q);
      })
    : [];

  const startChatWithQuery = () => {
    const q = query.trim().toUpperCase();
    if (!q) return;

    const exactByChatId = allUsers.find((u) => (u.chatId || '').toUpperCase() === q);
    if (exactByChatId) {
      setSearchError('');
      onSelectChat({ id: exactByChatId.id, name: exactByChatId.name, chatId: exactByChatId.chatId });
      setQuery('');
      return;
    }

    if (filteredUsers.length === 1) {
      setSearchError('');
      onSelectChat(filteredUsers[0].id);
      setQuery('');
      return;
    }

    setSearchError('User not found. Enter a valid Chat ID.');
  };

  const getInitials = (name) => {
    if (!name) return '?';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  return (
    <div style={{ flex: 1, overflowY: 'auto', padding: '16px 12px', display: 'flex', flexDirection: 'column', gap: '8px' }}>
      <div style={{ position: 'sticky', top: 0, zIndex: 2, paddingBottom: '16px', background: 'rgba(11, 15, 25, 0.95)', borderBottom: '1px solid var(--border-light)' }}>
        <input
          type="text"
          placeholder="🔍 Search Chat ID (e.g. CHAT-3X9)"
          value={query}
          onChange={(e) => {
            setQuery(e.target.value);
            setSearchError('');
          }}
          onKeyDown={(e) => e.key === 'Enter' && startChatWithQuery()}
        />
        {searchError && <p style={{ margin: '8px 4px 0', fontSize: '12px', color: '#ef4444' }}>{searchError}</p>}
      </div>

      {query.trim() && filteredUsers.length > 0 && (
        <div style={{ marginBottom: '16px' }}>
          <h4 style={{ fontSize: '12px', textTransform: 'uppercase', color: 'var(--text-muted)', marginBottom: '8px', padding: '0 4px' }}>Search Results</h4>
          <ul style={{ listStyle: 'none', padding: 0 }}>
            {filteredUsers.slice(0, 5).map((u) => (
              <li
                key={u.id}
                onClick={() => {
                  onSelectChat({ id: u.id, name: u.name, chatId: u.chatId });
                  setQuery('');
                  setSearchError('');
                }}
                className="glass-panel"
                style={{ display: 'flex', alignItems: 'center', gap: '12px', padding: '12px', cursor: 'pointer', borderRadius: 'var(--radius-sm)', marginBottom: '8px', transition: 'all 0.2s ease' }}
                onMouseEnter={e => e.currentTarget.style.background = 'var(--bg-panel-hover)'}
                onMouseLeave={e => e.currentTarget.style.background = 'var(--bg-panel)'}
              >
                <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'linear-gradient(135deg, #8b5cf6, #3b82f6)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '14px', fontWeight: 'bold', color: '#fff', flexShrink: 0 }}>
                  {getInitials(u.name)}
                </div>
                <div>
                  <div style={{ fontSize: '14px', fontWeight: '500', color: 'var(--text-main)' }}>{u.name}</div>
                  <div style={{ fontSize: '12px', color: 'var(--accent-primary)', marginTop: '2px' }}>{u.chatId || 'No ID'}</div>
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}

      {conversations.length === 0 ? (
        <p style={{ fontSize: '13px', color: 'var(--text-muted)', textAlign: 'center', marginTop: '20px' }}>No active chats yet.</p>
      ) : (
        <ul style={{ listStyle: 'none', padding: 0 }}>
          {conversations.map(c => {
            const targetId = c.userId || c.id;
            const targetName = c.userName || c.name || `User #${targetId}`;
            const selected = Number(activeChatId) === Number(targetId);
            return (
              <li 
                key={targetId}
                onClick={() => onSelectChat({ id: targetId, name: targetName })}
                style={{
                  padding: '12px',
                  cursor: 'pointer',
                  background: selected ? 'var(--bg-panel-hover)' : 'transparent',
                  borderRadius: 'var(--radius-sm)',
                  marginBottom: '4px',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  transition: 'background 0.2s',
                  border: selected ? '1px solid var(--border-light)' : '1px solid transparent'
                }}
                onMouseEnter={e => !selected && (e.currentTarget.style.background = 'rgba(255,255,255,0.03)')}
                onMouseLeave={e => !selected && (e.currentTarget.style.background = 'transparent')}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                  <div style={{ width: '44px', height: '44px', borderRadius: '50%', background: 'linear-gradient(135deg, #8b5cf6, #3b82f6)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '15px', fontWeight: 'bold', color: '#fff', flexShrink: 0, boxShadow: '0 4px 10px rgba(139, 92, 246, 0.15)' }}>
                    {getInitials(targetName)}
                  </div>
                  <div style={{ fontWeight: '500', fontSize: '14px', color: 'var(--text-main)' }}>{targetName}</div>
                </div>
                {c.unreadCount > 0 && (
                  <span style={{ 
                    fontSize: '11px', 
                    background: 'var(--accent-primary)', 
                    color: '#fff', 
                    fontWeight: 'bold',
                    padding: '2px 6px', 
                    borderRadius: 'var(--radius-full)', 
                    boxShadow: 'var(--shadow-glow)'
                  }}>
                    {c.unreadCount}
                  </span>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
