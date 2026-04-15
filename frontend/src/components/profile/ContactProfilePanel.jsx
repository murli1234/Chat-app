import React from 'react';

export default function ContactProfilePanel({ activeChatMeta, onClose }) {
  // Generate initials for the avatar
  const getInitials = (name) => {
    if (!name) return '?';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  const displayName = activeChatMeta?.name || `User #${activeChatMeta?.id}`;

  return (
    <div 
      className="glass-panel animate-slide-left contact-profile-panel"
      style={{
        width: '340px',
        height: '100%',
        borderLeft: '1px solid var(--border-light)',
        borderTop: 'none',
        borderBottom: 'none',
        borderRight: 'none',
        borderRadius: 0,
        display: 'flex',
        flexDirection: 'column',
        background: 'rgba(11, 15, 25, 0.95)',
        zIndex: 15
      }}
    >
      {/* Header */}
      <div style={{ display: 'flex', alignItems: 'center', padding: '16px 20px', borderBottom: '1px solid var(--border-light)', gap: '16px' }}>
        <button onClick={onClose} className="btn-icon" style={{ fontSize: '20px', color: 'var(--text-main)', padding: '4px' }} title="Close">
          ✕
        </button>
        <h2 style={{ margin: 0, fontSize: '16px', fontWeight: '600' }}>Contact Info</h2>
      </div>

      <div style={{ flex: 1, overflowY: 'auto' }}>
        {/* Avatar & Name Section */}
        <div className="glass-panel" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', padding: '32px 20px', borderLeft: 'none', borderRight: 'none', borderTop: 'none', borderRadius: 0 }}>
          <div 
            style={{ 
              width: '180px', 
              height: '180px', 
              borderRadius: '50%', 
              background: 'linear-gradient(135deg, #8b5cf6, #3b82f6)', 
              display: 'flex', 
              alignItems: 'center', 
              justifyContent: 'center',
              fontSize: '72px',
              fontWeight: '700',
              color: '#fff',
              boxShadow: '0 8px 32px rgba(139, 92, 246, 0.3)',
              marginBottom: '20px'
            }}
          >
            {getInitials(displayName)}
          </div>
          <h3 style={{ margin: '0 0 4px 0', fontSize: '22px' }}>{displayName}</h3>
          {activeChatMeta?.chatId && (
             <p style={{ margin: 0, color: 'var(--accent-primary)', fontSize: '14px', fontWeight: '500' }}>
               {activeChatMeta.chatId}
             </p>
          )}
        </div>

        {/* Security Section */}
        <div className="glass-panel" style={{ padding: '20px', marginTop: '12px', borderLeft: 'none', borderRight: 'none', borderRadius: 0 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '8px' }}>
            <span style={{ fontSize: '20px' }}>🔒</span>
            <h4 style={{ margin: 0, fontSize: '15px' }}>Encryption</h4>
          </div>
          <p style={{ margin: 0, fontSize: '13px', color: 'var(--text-muted)', lineHeight: '1.5' }}>
            Messages are end-to-end encrypted. No one outside of this chat, not even the server, can read or listen to them.
          </p>
        </div>
      </div>

      <style dangerouslySetInnerHTML={{__html: `
        @keyframes slideLeft {
          from { transform: translateX(100%); }
          to { transform: translateX(0); }
        }
        .contact-profile-panel.animate-slide-left {
          animation: slideLeft 0.3s cubic-bezier(0.2, 0.8, 0.2, 1) forwards;
        }
      `}} />
    </div>
  );
}
