import React, { useState, useRef, useEffect } from 'react';
import { apiClient } from '../../services/apiClient';
import { useAuth } from '../../context/AuthContext';
import ContactProfilePanel from '../profile/ContactProfilePanel';
import toast from 'react-hot-toast';

export default function ChatWindow({ activeChatId, activeChatMeta, messages, onSendMessage, onStartGame, hasUnreadInvite, activeGame }) {
  const [text, setText] = useState('');
  const [file, setFile] = useState(null);
  const [aiSuggestions, setAiSuggestions] = useState([]);
  const [translations, setTranslations] = useState({});
  const [uploadData, setUploadData] = useState({ state: false, progress: 0 });
  const [showContactProfile, setShowContactProfile] = useState(false);
  const [isAiLoading, setIsAiLoading] = useState(false);
  const [activeTranslationMenu, setActiveTranslationMenu] = useState(null);
  const [showDraftTranslateMenu, setShowDraftTranslateMenu] = useState(false);
  const [isTranslating, setIsTranslating] = useState(null);
  const [isTranslatingDraft, setIsTranslatingDraft] = useState(false);
  const { user } = useAuth();
  const endRef = useRef(null);
  const fileInputRef = useRef(null);

  useEffect(() => {
     endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  // When active chat changes, close the profile panel automatically
  useEffect(() => {
     setShowContactProfile(false);
  }, [activeChatId]);
  
  const handleSend = async () => {
    let mediaUrl = null;
    let mediaType = null;
    if (file) {
      const formData = new FormData();
      formData.append('file', file);
      try {
        setUploadData({ state: true, progress: 50 });
        const res = await apiClient.post('/api/media/upload', formData);
        mediaUrl = res.data.data?.fileUrl || res.data.data?.url;
        mediaType = file.type?.startsWith('image/') ? 'IMAGE' : 'FILE';
      } catch (e) {
        toast.error("Upload failed");
        setUploadData({ state: false, progress: 0 });
        return;
      }
    }
    
    if(!mediaUrl && !text.trim()) return;
    
    onSendMessage(text, mediaUrl, mediaType);
    setText('');
    setFile(null);
    setUploadData({ state: false, progress: 0 });
    setAiSuggestions([]);
  };

  const loadAiSuggestions = async () => {
    setIsAiLoading(true);
    setAiSuggestions([]);
    try {
      // Find the last message from the other person
      const theirMessages = messages.filter(m => m.senderId !== user?.id && m.content);
      const lastMessage = theirMessages.length > 0 ? theirMessages[theirMessages.length - 1].content : "Hello!";
      
      // Build a small context from the last 4 messages
      const recentMessages = messages.slice(-4).map(m => 
        (m.senderId === user?.id ? "Me: " : "Them: ") + m.content
      ).join('\n');

      const payload = {
        message: lastMessage,
        context: text ? `My draft: ${text}\n\nRecent chat:\n${recentMessages}` : `Recent chat:\n${recentMessages}`
      };

      const res = await apiClient.post('/api/ai/suggestions', payload);
      setAiSuggestions(res.data.data?.suggestions || ["Let's sync up", "Got it, thanks!", "Catch you later!"]);
    } catch (err) {
      console.error("AI Suggestions Error:", err);
      // Fallback to static suggestions locally if API fails
      setAiSuggestions(["Hey! How are you?", "Let's chat later", "Have a great day!"]);
    } finally {
      setIsAiLoading(false);
    }
  };

  const translateMessage = async (msgId, content, targetLang) => {
    setActiveTranslationMenu(null);
    setIsTranslating(msgId);
    try {
      const res = await apiClient.post('/api/translation/message-preview', { 
        text: content, 
        targetLang: targetLang 
      });
      
      if (res.data.data?.source === 'fallback') {
        toast.error('AI Limit reached. Showing original text.', { icon: '🚫' });
      }
      
      setTranslations(prev => ({ ...prev, [msgId]: res.data.data?.translatedText }));
    } catch {
      toast.error('Translation error.');
    } finally {
      setIsTranslating(null);
    }
  };

  const translateDraft = async (targetLang) => {
    if (!text.trim()) return;
    setShowDraftTranslateMenu(false);
    setIsTranslatingDraft(true);
    const loadingToast = toast.loading(`Translating to ${targetLang}...`);
    try {
      const res = await apiClient.post('/api/translation/translate', {
        text: text,
        sourceLang: 'auto',
        targetLang: targetLang
      });
      
      if (res.data.data?.source === 'fallback') {
        toast.error('AI Limit reached.', { id: loadingToast });
      } else {
        setText(res.data.data?.translatedText || text);
        toast.success('Translated!', { id: loadingToast });
      }
    } catch {
      toast.error('Translation failed.', { id: loadingToast });
    } finally {
      setIsTranslatingDraft(false);
    }
  };

  const removeTranslation = (msgId) => {
    const newT = { ...translations };
    delete newT[msgId];
    setTranslations(newT);
  };

  const getInitials = (name) => {
    if (!name) return '?';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  const displayName = activeChatMeta?.name || `User #${activeChatId}`;

  return (
    <div style={{ display: 'flex', height: '100%', width: '100%', overflow: 'hidden' }}>
      <div style={{ display: 'flex', flexDirection: 'column', flex: 1, position: 'relative' }}>
        {/* Header */}
        <div 
          className="glass-panel" 
          style={{ padding: '12px 24px', display: 'flex', alignItems: 'center', justifyContent: 'space-between', zIndex: 10, borderRadius: 0, borderTop: 'none', borderLeft: 'none', borderRight: 'none', cursor: 'pointer' }}
          onClick={() => setShowContactProfile(true)}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
            <div 
              style={{ 
                width: '40px', height: '40px', borderRadius: '50%', background: 'linear-gradient(135deg, #8b5cf6, #3b82f6)', 
                display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '15px', fontWeight: '600', color: '#fff',
                boxShadow: '0 4px 12px rgba(139, 92, 246, 0.2)'
              }}
            >
              {getInitials(displayName)}
            </div>
            <div>
              <h3 style={{ margin: 0, fontSize: '16px', color: 'var(--text-main)' }}>
                {displayName}
              </h3>
              <div style={{ fontSize: '12px', color: 'var(--text-muted)', marginTop: '2px' }}>Click here for contact info</div>
            </div>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
            <button 
              onClick={onStartGame} 
              className="btn-icon" 
              style={{ 
                fontSize: '20px', 
                background: activeGame ? 'rgba(16, 185, 129, 0.1)' : 'rgba(139, 92, 246, 0.1)', 
                color: activeGame ? 'var(--accent-primary)' : 'var(--accent-secondary)', 
                position: 'relative'
              }} 
              title={activeGame ? "View Active Game" : "Challenge to Game"}
            >
              🎮
              {hasUnreadInvite && (
                <div style={{ position: 'absolute', top: '0', right: '0', width: '10px', height: '10px', background: '#ef4444', borderRadius: '50%', border: '2px solid var(--bg-panel)', boxShadow: '0 0 8px rgba(239, 68, 68, 0.4)' }}></div>
              )}
            </button>
            <span style={{ fontSize: '11px', color: 'var(--accent-primary)', display: 'flex', alignItems: 'center', gap: '4px' }}>
              <div style={{ width: '6px', height: '6px', background: 'var(--accent-primary)', borderRadius: '50%', boxShadow: 'var(--shadow-glow)' }}></div>
              End-to-End Encrypted
            </span>
          </div>
        </div>
        
        {/* Body */}
        <div style={{ flex: 1, overflowY: 'auto', padding: '24px', display: 'flex', flexDirection: 'column', gap: '16px' }}>
          {messages.map((m, i) => {
            const isMe = m.senderId === user?.id;
            return (
              <div key={i} className="animate-slide-up" style={{ display: 'flex', flexDirection: 'column', alignItems: isMe ? 'flex-end' : 'flex-start' }}>
                 <div style={{ display: 'flex', alignItems: 'flex-end', gap: '8px', maxWidth: '85%' }}>
                   {!isMe && (
                     <div style={{ width: '28px', height: '28px', borderRadius: '50%', background: 'linear-gradient(135deg, #8b5cf6, #3b82f6)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '11px', fontWeight: 'bold', color: '#fff', flexShrink: 0, boxShadow: '0 2px 8px rgba(139, 92, 246, 0.2)' }} title={displayName}>
                       {getInitials(displayName)}
                     </div>
                   )}
                   <div className={`msg-bubble ${isMe ? 'msg-me' : 'msg-them'}`} style={{ maxWidth: '100%' }}>
                     {m.mediaUrl && (
                        <img src={m.mediaUrl} alt="attachment" style={{ maxWidth: '100%', borderRadius: '8px', marginBottom: '8px', border: '1px solid rgba(255,255,255,0.1)' }} />
                     )}
                     {m.content && <p style={{ margin: 0 }}>{m.content}</p>}
                     {translations[m.id] && (
                        <div style={{ fontStyle: 'italic', fontSize: '13px', color: isMe ? 'rgba(255,255,255,0.8)' : 'var(--text-muted)', marginTop: '8px', borderTop: '1px solid rgba(255,255,255,0.1)', paddingTop: '8px' }}>
                           ✨ {translations[m.id]}
                        </div>
                    )}
                    {isTranslating === m.id && (
                        <div style={{ marginTop: '8px', fontSize: '12px', color: 'var(--accent-primary)', display: 'flex', alignItems: 'center', gap: '6px' }}>
                             <span className="typing-dot" style={{ animationDelay: '0s' }}>.</span>
                             <span className="typing-dot" style={{ animationDelay: '0.2s' }}>.</span>
                             <span className="typing-dot" style={{ animationDelay: '0.4s' }}>.</span>
                             Translating...
                        </div>
                    )}
                   </div>
                   {isMe && (
                     <div style={{ width: '28px', height: '28px', borderRadius: '50%', background: 'linear-gradient(135deg, var(--accent-primary), #0ca372)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '11px', fontWeight: 'bold', color: '#fff', flexShrink: 0, boxShadow: '0 2px 8px rgba(16, 185, 129, 0.2)' }} title={user?.name}>
                       {getInitials(user?.name)}
                     </div>
                   )}
                 </div>
                 
                 {/* Metadata Footer */}
                 <div style={{ fontSize: '11px', color: 'var(--text-muted)', marginTop: '4px', display: 'flex', flexDirection: 'column', alignItems: isMe ? 'flex-end' : 'flex-start', padding: isMe ? '0 36px 0 0' : '0 0 0 36px' }}>
                    <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
                      <span>{new Date(m.timestamp || Date.now()).toLocaleTimeString([], { hour: '2-digit', minute:'2-digit' })}</span>
                      {m.content && !translations[m.id] && (
                        <div style={{ position: 'relative' }}>
                          <button onClick={() => setActiveTranslationMenu(activeTranslationMenu === m.id ? null : m.id)} style={{ background: 'none', border: 'none', color: 'var(--accent-primary)', cursor: 'pointer', fontSize: '11px', padding: 0 }} title="Translate">
                            🌐
                          </button>
                          
                          {activeTranslationMenu === m.id && (
                             <div className="glass-panel animate-slide-up" style={{ position: 'absolute', bottom: '20px', left: isMe ? 'auto' : '0', right: isMe ? '0' : 'auto', display: 'flex', gap: '4px', padding: '6px', borderRadius: '12px', boxShadow: '0 8px 16px rgba(0,0,0,0.3)', zIndex: 100 }}>
                               {[
                                 { label: 'Hindi', code: 'hi' },
                                 { label: 'English', code: 'en' },
                                 { label: 'Spanish', code: 'es' },
                                 { label: 'French', code: 'fr' }
                               ].map(lang => (
                                 <button 
                                   key={lang.code}
                                   onClick={() => translateMessage(m.id, m.content, lang.code)}
                                   style={{ background: 'rgba(255,255,255,0.05)', border: 'none', color: '#fff', fontSize: '10px', padding: '4px 8px', borderRadius: '6px', cursor: 'pointer' }}
                                   onMouseOver={e => e.target.style.background = 'var(--accent-primary)'}
                                   onMouseOut={e => e.target.style.background = 'rgba(255,255,255,0.05)'}
                                 >
                                   {lang.label}
                                 </button>
                               ))}
                             </div>
                          )}
                        </div>
                      )}
                      {translations[m.id] && (
                        <button onClick={() => removeTranslation(m.id)} style={{ background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer', fontSize: '11px', padding: 0 }}>
                           Original
                        </button>
                      )}
                      {isMe && (
                         <span style={{ color: m.read ? 'var(--accent-primary)' : m.delivered ? '#94a3b8' : '#64748b' }}>
                            {m.read ? '✓✓' : m.delivered ? '✓' : '•'}
                         </span>
                      )}
                    </div>
                 </div>
              </div>
            );
          })}
          <div ref={endRef} />
        </div>

        {/* Input */}
        <div className="glass-panel" style={{ padding: '16px 24px', zIndex: 10, borderRadius: 0, borderBottom: 'none', borderLeft: 'none', borderRight: 'none' }}>
          {file && (
            <div className="glass-pill" style={{ marginBottom: '12px', display: 'inline-flex', alignItems: 'center', gap: '8px', padding: '6px 14px' }}>
              <span style={{ fontSize: '12px', color: 'var(--text-main)', maxWidth: '220px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                📎 {file.name}
              </span>
              <button onClick={() => setFile(null)} className="btn-icon" style={{ padding: '2px' }} title="Remove">✕</button>
            </div>
          )}

          {isAiLoading && (
            <div className="animate-fade-in" style={{ marginBottom: '12px', display: 'flex', gap: '8px', paddingBottom: '4px' }}>
              <div className="glass-pill" style={{ padding: '8px 18px', color: 'var(--accent-primary)', fontSize: '13.5px', border: '1px solid var(--border-focus)', background: 'rgba(16, 185, 129, 0.1)', display: 'flex', alignItems: 'center', gap: '6px' }}>
                 ✨ AI is thinking
                 <span style={{ display: 'flex', marginLeft: '2px' }}>
                   <span className="typing-dot" style={{ animationDelay: '0s' }}>.</span>
                   <span className="typing-dot" style={{ animationDelay: '0.2s' }}>.</span>
                   <span className="typing-dot" style={{ animationDelay: '0.4s' }}>.</span>
                 </span>
              </div>
            </div>
          )}
          
          {aiSuggestions.length > 0 && !isAiLoading && (
            <div className="animate-slide-up" style={{ marginBottom: '12px', display: 'flex', gap: '8px', flexWrap: 'wrap', paddingBottom: '4px' }}>
              {aiSuggestions.map((s, i) => (
                <button 
                  key={i} 
                  onClick={() => setText(s)} 
                  className="glass-pill"
                  style={{ 
                    padding: '8px 18px', 
                    color: 'var(--text-main)', 
                    fontSize: '13.5px', 
                    cursor: 'pointer', 
                    border: '1px solid rgba(139, 92, 246, 0.3)', 
                    background: 'linear-gradient(145deg, rgba(30, 41, 59, 0.8), rgba(15, 23, 42, 0.8))',
                    boxShadow: '0 2px 8px rgba(0,0,0,0.15)',
                    transition: 'all 0.2s ease',
                    display: 'flex',
                    alignItems: 'center',
                    gap: '6px'
                  }}
                  onMouseOver={(e) => {
                    e.currentTarget.style.background = 'linear-gradient(145deg, rgba(139, 92, 246, 0.25), rgba(59, 130, 246, 0.25))';
                    e.currentTarget.style.borderColor = 'rgba(139, 92, 246, 0.6)';
                    e.currentTarget.style.transform = 'translateY(-1px)';
                  }}
                  onMouseOut={(e) => {
                    e.currentTarget.style.background = 'linear-gradient(145deg, rgba(30, 41, 59, 0.8), rgba(15, 23, 42, 0.8))';
                    e.currentTarget.style.borderColor = 'rgba(139, 92, 246, 0.3)';
                    e.currentTarget.style.transform = 'translateY(0)';
                  }}
                >
                  <span style={{ fontSize: '14px', color: 'var(--accent-secondary)' }}>✨</span> {s}
                </button>
              ))}
            </div>
          )}

          <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
            <button 
              onClick={loadAiSuggestions} 
              className="btn-icon" 
              style={{ color: 'var(--accent-secondary)', fontSize: '18px', background: 'rgba(139, 92, 246, 0.1)' }} 
              title="AI Smart Replies"
            >
              ✨
            </button>
            
            <button
              onClick={() => fileInputRef.current?.click()}
              className="btn-icon"
              style={{ fontSize: '18px' }}
              title="Attach file"
            >
              📎
            </button>
            <input
              ref={fileInputRef}
              type="file"
              onChange={e => setFile(e.target.files[0])}
              style={{ display: 'none' }}
            />

            <div style={{ position: 'relative' }}>
              <button 
                onClick={() => setShowDraftTranslateMenu(!showDraftTranslateMenu)} 
                className="btn-icon" 
                style={{ color: 'var(--accent-primary)', fontSize: '18px', background: 'rgba(59, 130, 246, 0.1)' }} 
                title="Translate Message"
                disabled={isTranslatingDraft || !text.trim()}
              >
                🌐
              </button>
              
              {showDraftTranslateMenu && (
                <div className="glass-panel animate-slide-up" style={{ position: 'absolute', bottom: '50px', left: '0', display: 'flex', gap: '4px', padding: '6px', borderRadius: '12px', boxShadow: '0 8px 16px rgba(0,0,0,0.3)', zIndex: 100 }}>
                   {[
                     { label: 'Hindi', code: 'hi' },
                     { label: 'English', code: 'en' },
                     { label: 'Spanish', code: 'es' },
                     { label: 'French', code: 'fr' }
                   ].map(lang => (
                     <button 
                       key={lang.code}
                       onClick={() => translateDraft(lang.code)}
                       style={{ background: 'rgba(255,255,255,0.05)', border: 'none', color: '#fff', fontSize: '10px', padding: '4px 8px', borderRadius: '6px', cursor: 'pointer' }}
                       onMouseOver={e => e.target.style.background = 'var(--accent-primary)'}
                       onMouseOut={e => e.target.style.background = 'rgba(255,255,255,0.05)'}
                     >
                       {lang.label}
                     </button>
                   ))}
                </div>
              )}
            </div>
            
            <input 
              type="text" 
              value={text} 
              onChange={e => setText(e.target.value)} 
              placeholder={uploadData.state || isTranslatingDraft ? (isTranslatingDraft ? 'Translating...' : 'Uploading...') : 'Type your message...'} 
              disabled={uploadData.state || isTranslatingDraft}
              className="glass-pill"
              style={{ flex: 1, padding: '12px 20px', fontSize: '14.5px', border: '1px solid var(--border-light)' }} 
              onKeyDown={e => e.key === 'Enter' && handleSend()}
            />
            
            <button 
              disabled={uploadData.state} 
              onClick={handleSend} 
              className="btn-primary" 
              style={{ width: '44px', height: '44px', padding: 0, borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center' }}
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"><line x1="22" y1="2" x2="11" y2="13"></line><polygon points="22 2 15 22 11 13 2 9 22 2"></polygon></svg>
            </button>
          </div>
        </div>
      </div>

      {showContactProfile && (
        <ContactProfilePanel 
           activeChatId={activeChatId} 
           activeChatMeta={activeChatMeta} 
           onClose={() => setShowContactProfile(false)} 
        />
      )}
    </div>
  );
}
