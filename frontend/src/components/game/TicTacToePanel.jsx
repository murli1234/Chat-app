import React, { useState } from 'react';
import { wsClient } from '../../services/wsClient';
import toast from 'react-hot-toast';

export default function TicTacToePanel({ game, user, setGame }) {
  const [joinId, setJoinId] = useState('');

  if (!game) {
    return (
      <div style={{ padding: '12px', textAlign: 'center' }}>
        <div style={{ fontSize: '48px', marginBottom: '16px' }}>🎮</div>
        <h3 style={{ margin: '0 0 8px', color: 'var(--text-main)', fontSize: '20px' }}>Tic-Tac-Toe</h3>
        <p style={{ color: 'var(--text-muted)', fontSize: '14px', marginBottom: '24px' }}>
          Challenge your friends to a quick match of Tic-Tac-Toe!
        </p>

        <div className="glass-panel" style={{ padding: '20px', borderRadius: '16px', background: 'rgba(255,255,255,0.03)' }}>
          <h4 style={{ margin: '0 0 12px', fontSize: '14px', color: 'var(--text-main)' }}>Join Active Match</h4>
          <div style={{ display: 'flex', gap: '8px' }}>
            <input 
              type="text" 
              placeholder="Enter Game ID..." 
              value={joinId} 
              onChange={(e) => setJoinId(e.target.value)} 
              className="glass-pill"
              style={{ flex: 1, padding: '10px 14px', border: '1px solid var(--border-light)', fontSize: '14px' }} 
            />
            <button 
              onClick={() => { if (joinId) wsClient.send('/app/game.join', { gameId: joinId }); setJoinId(''); }} 
              className="btn-primary" 
              style={{ padding: '10px 16px' }}
            >
              Join
            </button>
          </div>
        </div>

        <div style={{ marginTop: '32px' }}>
           <p style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
             Or click the 🎮 icon in any chat header to challenge that contact directly.
           </p>
        </div>
      </div>
    );
  }

  const isPlayerX = game.playerXUserId === user.id;
  const isPlayerO = game.playerOUserId === user.id;
  const mySymbol = isPlayerX ? 'X' : isPlayerO ? 'O' : null;
  const isMyTurn = game.currentTurn === mySymbol;
  const isSpectator = !isPlayerX && !isPlayerO;

  const handleLeave = () => {
     wsClient.send('/app/game.leave', { gameId: game.gameId });
     setGame(null); // Immediate UI feedback locally
     toast.success('Match closed');
  };

  const handleDecline = () => {
    wsClient.send('/app/game.leave', { gameId: game.gameId });
    setGame(null);
    toast.success('Challenge declined');
  };

  return (
    <div style={{ textAlign: 'center', animation: 'fadeIn 0.4s ease-out' }}>
      <div className="glass-panel" style={{ padding: '20px', borderRadius: '20px', marginBottom: '24px', background: 'linear-gradient(145deg, rgba(255,255,255,0.05), rgba(255,255,255,0.01))' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
           <div style={{ textAlign: 'left' }}>
              <div style={{ fontSize: '11px', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '1px' }}>Status</div>
              <div style={{ fontSize: '16px', fontWeight: 'bold', color: 'var(--accent-primary)' }}>{game.status.replace('_', ' ')}</div>
           </div>
           
           {game.status === 'WAITING' && (
              <div style={{ textAlign: 'center', width: '100%' }}>
                {isPlayerO ? (
                   <div className="animate-slide-up" style={{ padding: '8px' }}>
                      <div style={{ fontSize: '32px', marginBottom: '12px' }}>⚔️</div>
                      <h3 style={{ margin: '0 0 8px', fontSize: '18px' }}>Challenge Received!</h3>
                      <p style={{ color: 'var(--text-muted)', fontSize: '13.5px', marginBottom: '20px' }}>
                         A friend has invited you to a match. Ready to play?
                      </p>
                      <div style={{ display: 'flex', gap: '12px' }}>
                         <button 
                           onClick={handleDecline}
                           className="btn-secondary"
                           style={{ flex: 1, padding: '12px', borderRadius: '12px', background: 'rgba(239, 68, 68, 0.1)', color: '#ef4444', border: '1px solid rgba(239, 68, 68, 0.2)', cursor: 'pointer' }}
                         >
                            Decline
                         </button>
                         <button 
                           onClick={() => wsClient.send('/app/game.join', { gameId: game.gameId })}
                           className="btn-primary"
                           style={{ flex: 1, padding: '12px', borderRadius: '12px' }}
                         >
                            Accept
                         </button>
                      </div>
                   </div>
                ) : (
                   <div style={{ textAlign: 'center' }}>
                     <div className="typing-dot-container" style={{ display: 'flex', justifyContent: 'center', gap: '4px', marginBottom: '12px' }}>
                       <span className="typing-dot" style={{ animationDelay: '0s' }}>.</span>
                       <span className="typing-dot" style={{ animationDelay: '0.2s' }}>.</span>
                       <span className="typing-dot" style={{ animationDelay: '0.4s' }}>.</span>
                     </div>
                     <p style={{ margin: 0, fontSize: '14px', color: 'var(--text-muted)' }}>Waiting for opponent to accept...</p>
                     <div style={{ fontSize: '11px', color: 'var(--text-muted)', marginTop: '12px' }}>Invite Code: <strong>{game.gameId.substring(0, 8)}</strong></div>
                   </div>
                )}
              </div>
           )}
        </div>

        {game.status === 'IN_PROGRESS' && (
           <div style={{ 
             padding: '8px', borderRadius: '8px', 
             background: isMyTurn ? 'rgba(16, 185, 129, 0.1)' : 'rgba(255,255,255,0.05)',
             border: `1px solid ${isMyTurn ? 'var(--accent-primary)' : 'transparent'}`,
             transition: 'all 0.3s',
             marginBottom: '24px'
           }}>
              <p style={{ fontSize: '13px', color: isMyTurn ? 'var(--accent-primary)' : 'var(--text-muted)', margin: 0, fontWeight: isMyTurn ? '600' : '400' }}>
                 {isSpectator ? "👀 Spectating..." : (isMyTurn ? "✨ Your Move!" : "⌛ Waiting for opponent...")}
              </p>
           </div>
        )}
      </div>

      <div style={{ 
        display: 'grid', 
        gridTemplateColumns: 'repeat(3, 1fr)', 
        gap: '12px', 
        aspectRatio: '1/1',
        maxWidth: '300px',
        margin: '0 auto 32px' 
      }}>
        {game.board && game.board.map((rowArr, rowIndex) => (
          rowArr.map((cell, colIndex) => {
            const isDisabled = cell !== "" || game.status !== 'IN_PROGRESS' || !isMyTurn || isSpectator;
            const isX = cell === 'X';
            const isO = cell === 'O';
            
            return (
              <button 
                 key={`${rowIndex}-${colIndex}`} 
                 onClick={() => handleMove(rowIndex, colIndex)}
                 disabled={isDisabled}
                 className="glass-panel"
                 style={{ 
                    width: '100%', 
                    height: '100%', 
                    fontSize: '42px', 
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    borderRadius: '16px',
                    boxShadow: isX ? '0 0 20px rgba(139, 92, 246, 0.15)' : isO ? '0 0 20px rgba(16, 185, 129, 0.15)' : 'none',
                    border: isDisabled ? '1px solid rgba(255,255,255,0.05)' : '1px solid rgba(255,255,255,0.15)',
                    color: isX ? 'var(--accent-secondary)' : isO ? 'var(--accent-primary)' : 'transparent', 
                    cursor: isDisabled ? 'default' : 'pointer',
                    transition: 'all 0.2s cubic-bezier(0.4, 0, 0.2, 1)',
                    fontWeight: 'bold',
                    background: cell ? 'rgba(255,255,255,0.05)' : 'rgba(255,255,255,0.02)',
                    transform: cell ? 'scale(1)' : 'scale(0.98)',
                    opacity: cell ? 1 : 0.8
                 }}
                 onMouseEnter={e => !isDisabled && (e.currentTarget.style.background = 'rgba(255,255,255,0.08)')}
                 onMouseLeave={e => !isDisabled && (e.currentTarget.style.background = 'rgba(255,255,255,0.02)')}
              >
                {cell === 'X' ? '✕' : cell === 'O' ? '○' : ""}
              </button>
            )
          })
        ))}
      </div>
      
      {game.status !== 'IN_PROGRESS' && game.status !== 'WAITING' && (
         <div className="animate-slide-up" style={{ 
           padding: '16px', borderRadius: '16px', marginBottom: '24px', 
           background: game.status === 'CANCELLED' ? 'rgba(239, 68, 68, 0.1)' : (game.winner === mySymbol ? 'rgba(16, 185, 129, 0.15)' : 'rgba(239, 68, 68, 0.1)'), 
           border: `1px solid ${game.status === 'CANCELLED' ? 'rgba(239, 68, 68, 0.3)' : (game.winner === mySymbol ? 'var(--accent-primary)' : 'rgba(239, 68, 68, 0.3)')}` 
         }}>
            <div style={{ fontSize: '24px', marginBottom: '8px' }}>
               {game.status === 'CANCELLED' ? (isPlayerX ? '🥀' : '🚫') : (game.status === 'DRAW' ? '🤝' : (game.winner === mySymbol ? '🏆' : '💀'))}
            </div>
            <div style={{ color: 'var(--text-main)', fontWeight: 'bold', fontSize: '18px' }}>
               {game.status === 'CANCELLED' ? (isPlayerX ? 'Challenge Declined' : 'Invite Withdrawn') : (game.status === 'DRAW' ? 'Draw Match!' : (game.winner === mySymbol ? 'Victory!' : 'Defeated'))}
            </div>
            <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginTop: '4px' }}>
               {game.status === 'CANCELLED' ? (isPlayerX ? "They weren't up for a challenge." : "You declined the invite.") : (game.status === 'DRAW' ? "Well played by both!" : (game.winner === mySymbol ? "You are the champion!" : "Better luck next time!"))}
            </p>
         </div>
      )}

      <div style={{ display: 'flex', gap: '12px' }}>
        <button 
          style={{ 
            flex: 1, padding: '12px', background: 'rgba(255,255,255,0.05)', 
            color: 'var(--text-main)', border: '1px solid rgba(255,255,255,0.1)', 
            borderRadius: '12px', cursor: 'pointer', fontWeight: '600', transition: 'all 0.2s' 
          }} 
          onClick={handleLeave}
          onMouseEnter={e => e.currentTarget.style.background = 'rgba(239, 68, 68, 0.1)'}
          onMouseLeave={e => e.currentTarget.style.background = 'rgba(255,255,255,0.05)'}
        >
           {game.status === 'WAITING' ? (isPlayerX ? 'Cancel Invite' : 'Close') : 'Leave Game'}
        </button>
        
        {(game.status === 'X_WON' || game.status === 'O_WON' || game.status === 'DRAW' || game.status === 'CANCELLED') && (
           <button 
             style={{ 
               flex: 1, padding: '12px', background: 'var(--accent-primary)', 
               color: '#fff', border: 'none', borderRadius: '12px', cursor: 'pointer', fontWeight: '600' 
             }} 
             onClick={() => {
               if (game.status === 'CANCELLED') {
                 setGame(null);
               } else {
                 wsClient.send('/app/game.restart', { gameId: game.gameId });
               }
             }}
           >
              {game.status === 'CANCELLED' ? 'Return to Menu' : 'Rematch'}
           </button>
        )}
      </div>
      
      {(game.status === 'X_WON' || game.status === 'O_WON' || game.status === 'DRAW') && (
        <button 
          onClick={() => setGame(null)}
          style={{ background: 'none', border: 'none', color: 'var(--text-muted)', fontSize: '13px', marginTop: '16px', cursor: 'pointer', textDecoration: 'underline' }}
        >
          Exit to Menu
        </button>
      )}
    </div>
  );

  function handleMove(row, col) {
    wsClient.send('/app/game.move', { gameId: game.gameId, row, col });
  }
}
