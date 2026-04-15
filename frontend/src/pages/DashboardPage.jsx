import React, { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { wsClient } from '../services/wsClient';
import { apiClient } from '../services/apiClient';
import ConversationList from '../components/chat/ConversationList';
import ChatWindow from '../components/chat/ChatWindow';
import TicTacToePanel from '../components/game/TicTacToePanel';
import UserProfilePanel from '../components/profile/UserProfilePanel';
import toast from 'react-hot-toast';

export default function DashboardPage() {
  const { user } = useAuth();
  const [activeChatId, setActiveChatId] = useState(null);
  const [activeChatMeta, setActiveChatMeta] = useState(null);
  const [messages, setMessages] = useState([]);
  const [game, setGame] = useState(null);
  const [showGamePanel, setShowGamePanel] = useState(false);
  const [showProfile, setShowProfile] = useState(false);
  const [hasUnreadInvite, setHasUnreadInvite] = useState(false);

  useEffect(() => {
    if (!user?.id) return;

    wsClient.connect(() => {
      wsClient.subscribe(`/user/queue/messages`, (msg) => {
        setMessages(prev => [...prev, msg]);
        if (msg.receiverId === user.id) {
           apiClient.patch(`/api/chat/messages/${msg.id}/delivered`).catch(() => {});
        }
      });
      
      wsClient.subscribe(`/user/queue/game`, (data) => {
        setGame(data);
        if (!data) {
          setHasUnreadInvite(false);
          return;
        }

        const isMeX = data.playerXUserId === user.id;
        const isMeO = data.playerOUserId === user.id;

        if (data.status === 'WAITING' && isMeO) {
          // Receiver gets a badge, but no auto-open
          setHasUnreadInvite(true);
          toast("New Game Challenge!", { icon: '🎮', position: 'bottom-left' });
        } else if (data.status === 'IN_PROGRESS' || (data.status === 'WAITING' && isMeX)) {
          // Sender OR active game, auto-open
          setShowGamePanel(true);
          setHasUnreadInvite(false);
        } else if (data.status === 'CANCELLED') {
          // Keep panel open so they see the cancelled message
          // but don't force it open if it was closed
          setHasUnreadInvite(false);
        }
      });
      
      wsClient.subscribe(`/user/queue/game-errors`, (err) => {
        toast.error(err.message || 'Game action failed');
      });
    });

    return () => {
      wsClient.disconnect();
    };
  }, [user?.id]);

  const loadHistory = async (target) => {
    const userId = typeof target === 'object' ? target?.id : target;
    if (!userId) return;

    try {
      const res = await apiClient.get(`/api/chat/history/${userId}`);
      setMessages(res.data.data || []);
      setActiveChatId(userId);
      if (typeof target === 'object') {
        setActiveChatMeta(target);
      } else {
        setActiveChatMeta((prev) => prev?.id === userId ? prev : { id: userId, name: `User #${userId}` });
      }
      apiClient.patch(`/api/chat/history/${userId}/read-all`).catch(() => {});
    } catch (e) {
      toast.error('Failed to load conversation history');
    }
  };

  const handleStartGame = () => {
    if (!activeChatId) return;
    
    // Prevent double-challenge if a game is already active with this person
    const isGameActive = game && (game.status === 'WAITING' || game.status === 'IN_PROGRESS');
    const isSameOpponent = game && (game.playerXUserId === activeChatId || game.playerOUserId === activeChatId);
    
    if (isGameActive && isSameOpponent) {
      setShowGamePanel(true);
      return;
    }

    wsClient.send('/app/game.create', { opponentUserId: activeChatId });
    setShowGamePanel(true);
    toast.success('Game challenge sent!', { icon: '🎮' });
  };

  const getInitials = (name) => {
    if (!name) return '?';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  return (
    <div className="dash-layout">
      {/* Sidebar Layer */}
      <div className="sidebar" style={{ position: 'relative', overflow: 'hidden' }}>
        <div style={{ padding: '16px 20px', borderBottom: '1px solid var(--border-light)', display: 'flex', alignItems: 'center', justifyContent: 'space-between', background: 'rgba(11, 15, 25, 0.95)' }}>
          {/* Avatar to open profile */}
          <div 
            onClick={() => setShowProfile(true)}
            style={{ 
              display: 'flex', 
              alignItems: 'center', 
              gap: '12px', 
              cursor: 'pointer',
              padding: '4px',
              borderRadius: 'var(--radius-md)',
              transition: 'background 0.2s'
            }}
            onMouseEnter={e => e.currentTarget.style.background = 'rgba(255,255,255,0.05)'}
            onMouseLeave={e => e.currentTarget.style.background = 'transparent'}
            title="Profile"
          >
            <div 
              style={{ 
                width: '40px', 
                height: '40px', 
                borderRadius: '50%', 
                background: 'linear-gradient(135deg, var(--accent-primary), #0ca372)', 
                display: 'flex', 
                alignItems: 'center', 
                justifyContent: 'center',
                fontSize: '16px',
                fontWeight: '600',
                color: '#fff',
                boxShadow: '0 4px 12px rgba(16, 185, 129, 0.2)'
              }}
            >
              {getInitials(user?.name)}
            </div>
            <div style={{ fontSize: '15px', fontWeight: '600', color: 'var(--text-main)' }}>
              {user?.name}
            </div>
          </div>
          
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <button
              onClick={() => { setShowGamePanel(true); setHasUnreadInvite(false); }}
              className="btn-icon"
              title="Mini Game"
              style={{ fontSize: '20px', position: 'relative' }}
            >
              🎮
              {hasUnreadInvite && (
                <div style={{ position: 'absolute', top: '0', right: '0', width: '10px', height: '10px', background: '#ef4444', borderRadius: '50%', border: '2px solid var(--bg-panel)', boxShadow: '0 0 8px rgba(239, 68, 68, 0.4)' }}></div>
              )}
            </button>
          </div>
        </div>
        
        <ConversationList onSelectChat={loadHistory} activeChatId={activeChatId} />
        
        {/* WhatsApp-Style Sliding Profile Panel */}
        {showProfile && <UserProfilePanel onClose={() => setShowProfile(false)} />}
      </div>

      {/* Main Content Layer */}
      <div className="main-content">
        {activeChatId ? (
          <ChatWindow 
             activeChatId={activeChatId} 
             activeChatMeta={activeChatMeta}
             messages={messages} 
             onSendMessage={(content, mediaUrl, mediaType) => {
                wsClient.send('/app/chat.send', { receiverId: activeChatId, content, mediaUrl, mediaType });
             }}
             onStartGame={handleStartGame}
             hasUnreadInvite={hasUnreadInvite && game?.playerXUserId === activeChatId}
             activeGame={game && (game.playerXUserId === activeChatId || game.playerOUserId === activeChatId) && (game.status === 'WAITING' || game.status === 'IN_PROGRESS')}
          />
        ) : (
          <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <div className="glass-panel animate-fade-in" style={{ padding: '32px 40px', textAlign: 'center', maxWidth: '350px' }}>
              <div style={{ fontSize: '48px', marginBottom: '12px' }}>✨</div>
              <h3 style={{ marginBottom: '8px', fontSize: '20px' }}>Secure Messaging</h3>
              <p style={{ color: 'var(--text-muted)', fontSize: '14px', lineHeight: 1.6 }}>
                Select a conversation from the sidebar or search a Chat ID to begin messaging.
              </p>
            </div>
          </div>
        )}
      </div>

      {/* Slide-out Game Panel */}
      {showGamePanel && (
        <div
          onClick={() => setShowGamePanel(false)}
          className="animate-fade-in"
          style={{
            position: 'fixed',
            inset: 0,
            background: 'var(--bg-glass)',
            backdropFilter: 'blur(4px)',
            display: 'flex',
            justifyContent: 'flex-end',
            zIndex: 50
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="animate-slide-up"
            style={{
              width: '360px',
              height: '100%',
              background: 'var(--bg-panel)',
              borderLeft: '1px solid var(--border-light)',
              padding: '16px',
              overflowY: 'auto'
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
              <h3 style={{ margin: 0 }}>Tic-Tac-Toe</h3>
              <button onClick={() => setShowGamePanel(false)} className="btn-icon">✕</button>
            </div>
            <TicTacToePanel game={game} user={user} setGame={setGame} />
          </div>
        </div>
      )}
    </div>
  );
}
