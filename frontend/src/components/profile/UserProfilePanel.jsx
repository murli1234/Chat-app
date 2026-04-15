import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { apiClient } from '../../services/apiClient';
import toast from 'react-hot-toast';

export default function UserProfilePanel({ onClose }) {
  const { user, logout, updateUser } = useAuth();
  const [chatIdInput, setChatIdInput] = useState('');
  const [chatIdSaving, setChatIdSaving] = useState(false);

  useEffect(() => {
    setChatIdInput(user?.chatId || '');
  }, [user?.chatId]);

  const handleSaveChatId = async () => {
    const value = chatIdInput.trim().toUpperCase();
    if (!value) return;
    try {
      setChatIdSaving(true);
      const res = await apiClient.patch('/api/user/chat-id', { chatId: value });
      const next = res?.data?.data || {};
      updateUser({ chatId: next.chatId || value });
      setChatIdInput(next.chatId || value);
      toast.success('Chat ID updated successfully');
    } catch (e) {
      toast.error(e?.response?.data?.message || 'Chat ID update failed');
    } finally {
      setChatIdSaving(false);
    }
  };

  // Generate initials for the avatar
  const getInitials = (name) => {
    if (!name) return '?';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  return (
    <div 
      className="profile-sidebar-panel animate-slide-right glass-panel"
      style={{
        position: 'absolute',
        top: 0,
        left: 0,
        width: '100%',
        height: '100%',
        zIndex: 20,
        display: 'flex',
        flexDirection: 'column',
        borderRadius: 0,
        border: 'none',
        borderRight: '1px solid var(--border-light)'
      }}
    >
      {/* Header */}
      <div style={{ display: 'flex', alignItems: 'center', padding: '24px 20px', background: 'rgba(11, 15, 25, 0.95)', borderBottom: '1px solid var(--border-light)', gap: '20px' }}>
        <button onClick={onClose} className="btn-icon" style={{ fontSize: '20px', color: 'var(--text-main)', padding: '4px 8px' }} title="Back">
          ←
        </button>
        <h2 style={{ margin: 0, fontSize: '18px', fontWeight: '600' }}>Profile</h2>
      </div>

      <div style={{ flex: 1, overflowY: 'auto', padding: '24px' }}>
        {/* Avatar Section */}
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', marginBottom: '32px' }}>
          <div 
            style={{ 
              width: '120px', 
              height: '120px', 
              borderRadius: '50%', 
              background: 'linear-gradient(135deg, var(--accent-primary), #0ca372)', 
              display: 'flex', 
              alignItems: 'center', 
              justifyContent: 'center',
              fontSize: '48px',
              fontWeight: '700',
              color: '#fff',
              boxShadow: '0 8px 32px rgba(16, 185, 129, 0.3)',
              marginBottom: '16px'
            }}
          >
            {getInitials(user?.name)}
          </div>
          <h3 style={{ margin: '0 0 4px 0', fontSize: '22px' }}>{user?.name}</h3>
          <p style={{ margin: 0, color: 'var(--text-muted)', fontSize: '14px' }}>{user?.email}</p>
        </div>

        {/* Info Section */}
        <div className="glass-panel" style={{ padding: '20px', borderRadius: 'var(--radius-md)', marginBottom: '24px' }}>
          <label style={{ display: 'block', fontSize: '12px', color: 'var(--accent-primary)', fontWeight: '600', marginBottom: '8px', textTransform: 'uppercase' }}>
            Unique Chat ID
          </label>
          <p style={{ margin: '0 0 16px 0', fontSize: '13px', color: 'var(--text-muted)', lineHeight: '1.4' }}>
            Your Chat ID allows other people to search for you and start a conversation.
          </p>
          
          <div style={{ display: 'flex', gap: '8px' }}>
            <input
              type="text"
              value={chatIdInput}
              onChange={(e) => setChatIdInput(e.target.value.toUpperCase())}
              placeholder="e.g. CHAT-XYZ123"
              style={{ flex: 1, padding: '10px 14px', fontSize: '14px' }}
            />
            <button
              disabled={chatIdSaving}
              onClick={handleSaveChatId}
              className="btn-primary"
              style={{ padding: '10px 16px' }}
            >
              {chatIdSaving ? 'Saving...' : 'Save'}
            </button>
          </div>
        </div>

        {/* Global Actions */}
        <div style={{ marginTop: 'auto', paddingTop: '16px' }}>
          <button 
            onClick={logout} 
            style={{ 
              width: '100%', 
              padding: '14px', 
              background: 'rgba(239, 68, 68, 0.1)', 
              color: '#ef4444', 
              border: '1px solid rgba(239, 68, 68, 0.3)', 
              borderRadius: 'var(--radius-md)', 
              cursor: 'pointer', 
              fontWeight: '600',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: '8px',
              transition: 'all 0.2s'
            }}
            onMouseEnter={e => e.currentTarget.style.background = 'rgba(239, 68, 68, 0.2)'}
            onMouseLeave={e => e.currentTarget.style.background = 'rgba(239, 68, 68, 0.1)'}
          >
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path><polyline points="16 17 21 12 16 7"></polyline><line x1="21" y1="12" x2="9" y2="12"></line></svg>
            Log Out
          </button>
        </div>
      </div>
      
      <style dangerouslySetInnerHTML={{__html: `
        @keyframes slideRight {
          from { transform: translateX(-100%); }
          to { transform: translateX(0); }
        }
        .animate-slide-right {
          animation: slideRight 0.3s cubic-bezier(0.2, 0.8, 0.2, 1) forwards;
        }
      `}} />
    </div>
  );
}
