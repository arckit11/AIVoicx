/**
 * VoiceAssistant — Always-On Voice Interface
 *
 * Pipeline:
 *   VAD detects speech → MediaRecorder captures → Backend /v1/voice/input
 *   → Backend STT/LLM/TTS processing → JSON Intent + Audio Output
 *   → Frontend executes intent (navigate/cart) + plays audio
 *
 * No tapping required. The mic icon floats in the corner and auto-processes speech.
 */

import { useEffect, useRef, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { Mic, Volume2, Loader2, Sparkles, X } from 'lucide-react';
import { assistantService } from './services/assistantService';
import { commerceService } from './services/commerceService';

// ─── VAD Tuning constants ──────────────────────────────────────────────────
const SILENCE_THRESHOLD = 18;      // RMS below this = silence  (0-255 scale)
const SPEECH_THRESHOLD  = 22;      // RMS above this = speech started
const SILENCE_DURATION_MS = 1200;  // ms of silence before we stop recording
const MIN_SPEECH_MS = 400;         // ignore blips shorter than this

type Phase = 'idle' | 'listening' | 'recording' | 'transcribing' | 'thinking' | 'speaking' | 'error';

export default function VoiceAssistant() {
  const { 
    addItem, 
    removeItem, 
    items, 
    products, 
    setAssistantResponse, 
    setSpeaking, 
    setListening, 
    sessionId 
  } = useCartStore();
  
  const navigate = useNavigate();

  // ── refs (don't need re-render) ─────────────────────────────────────────
  const audioCtxRef    = useRef<AudioContext | null>(null);
  const analyserRef    = useRef<AnalyserNode | null>(null);
  const streamRef      = useRef<MediaStream | null>(null);
  const recorderRef    = useRef<MediaRecorder | null>(null);
  const chunksRef      = useRef<Blob[]>([]);
  const vadTimerRef    = useRef<ReturnType<typeof setTimeout> | null>(null);
  const speechStartRef = useRef<number>(0);
  const isRecordingRef = useRef(false);
  const ttsStopRef     = useRef<(() => void) | null>(null);
  const phaseRef       = useRef<Phase>('idle');
  const rafRef         = useRef<number>(0);
  const mountedRef     = useRef(true);

  // ── state (drives UI only) ───────────────────────────────────────────────
  const [phase, setPhaseState] = useState<Phase>('idle');
  const [transcript, setLocalTranscript] = useState('');
  const [reply, setReply] = useState('');
  const [vadLevel, setVadLevel] = useState(0); // 0-1 for animation

  const setPhase = (p: Phase) => {
    phaseRef.current = p;
    if (mountedRef.current) setPhaseState(p);
  };

  const getActiveSessionId = (): string => {
    return sessionId || localStorage.getItem('vnova_active_session_id') || '00000000-0000-0000-0000-000000000000';
  };

  // ── cleanup on unmount ───────────────────────────────────────────────────
  useEffect(() => {
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
      stopAll();
    };
  }, []);

  const stopAll = () => {
    cancelAnimationFrame(rafRef.current);
    if (vadTimerRef.current) clearTimeout(vadTimerRef.current);
    if (recorderRef.current && recorderRef.current.state !== 'inactive') {
        recorderRef.current.stop();
    }
    streamRef.current?.getTracks().forEach(t => t.stop());
    audioCtxRef.current?.close();
    ttsStopRef.current?.();
    audioCtxRef.current = null;
    streamRef.current = null;
    recorderRef.current = null;
    isRecordingRef.current = false;
  };

  // ── Start always-on listening ────────────────────────────────────────────
  const startListening = useCallback(async () => {
    if (phaseRef.current !== 'idle') return;
    setPhase('listening');
    setListening(true);

    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true }
      });
      streamRef.current = stream;

      const ctx = new AudioContext();
      audioCtxRef.current = ctx;
      const src = ctx.createMediaStreamSource(stream);
      const analyser = ctx.createAnalyser();
      analyser.fftSize = 512;
      analyser.smoothingTimeConstant = 0.4;
      src.connect(analyser);
      analyserRef.current = analyser;

      vadLoop();
    } catch (err) {
      console.error('Mic access error:', err);
      setPhase('error');
      setReply('Microphone access denied. Click the mic to retry.');
    }
  }, [setListening]);

  // ── VAD loop — runs every animation frame ────────────────────────────────
  const vadLoop = () => {
    if (!analyserRef.current || !mountedRef.current) return;
    const buf = new Uint8Array(analyserRef.current.fftSize);

    const tick = () => {
      if (!analyserRef.current || !mountedRef.current) return;
      analyserRef.current.getByteTimeDomainData(buf);

      // RMS calculation
      let sum = 0;
      for (let i = 0; i < buf.length; i++) {
        const v = buf[i] - 128;
        sum += v * v;
      }
      const rms = Math.sqrt(sum / buf.length);
      setVadLevel(Math.min(rms / 40, 1));

      if (phaseRef.current === 'listening') {
        if (rms > SPEECH_THRESHOLD) {
          startCapture();
        }
      } else if (phaseRef.current === 'recording') {
        if (rms < SILENCE_THRESHOLD) {
          // Start silence timer if not already started
          if (!vadTimerRef.current) {
            vadTimerRef.current = setTimeout(() => {
              if (phaseRef.current === 'recording') finishCapture();
            }, SILENCE_DURATION_MS);
          }
        } else {
          // Speech resumed — cancel silence timer
          if (vadTimerRef.current) {
            clearTimeout(vadTimerRef.current);
            vadTimerRef.current = null;
          }
        }
      }

      rafRef.current = requestAnimationFrame(tick);
    };

    rafRef.current = requestAnimationFrame(tick);
  };

  // ── Start MediaRecorder on speech detection ──────────────────────────────
  const startCapture = () => {
    if (isRecordingRef.current || !streamRef.current) return;
    isRecordingRef.current = true;
    speechStartRef.current = Date.now();
    chunksRef.current = [];
    setPhase('recording');
    setLocalTranscript('Listening...');

    const mr = new MediaRecorder(streamRef.current, {
      mimeType: MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
        ? 'audio/webm;codecs=opus'
        : 'audio/webm',
    });
    mr.ondataavailable = (e) => { 
        if (e.data.size > 0) chunksRef.current.push(e.data); 
    };
    mr.start(80);
    recorderRef.current = mr;
  };

  // ── Stop recording and send to Backend ──────────────────────────────────
  const finishCapture = () => {
    if (vadTimerRef.current) { clearTimeout(vadTimerRef.current); vadTimerRef.current = null; }
    if (!isRecordingRef.current || !recorderRef.current) return;
    isRecordingRef.current = false;

    const duration = Date.now() - speechStartRef.current;
    if (duration < MIN_SPEECH_MS) {
      // Too short — discard and go back to listening
      recorderRef.current.stop();
      recorderRef.current = null;
      chunksRef.current = [];
      setPhase('listening');
      return;
    }

    setPhase('transcribing');
    recorderRef.current.onstop = async () => {
      const blob = new Blob(chunksRef.current, { type: 'audio/webm' });
      chunksRef.current = [];
      recorderRef.current = null;
      await processAudio(blob);
    };
    recorderRef.current.stop();
  };

  // ── Full processing pipeline (Backend Integrated) ──────────────────────
  const processAudio = async (blob: Blob) => {
    try {
      setPhase('thinking');
      const activeSessionId = getActiveSessionId();
      
      const formData = new FormData();
      formData.append('audio_file', blob, 'recording.webm');
      formData.append('session_id', activeSessionId);

      // 1. Send audio to Backend -> Processing -> TTS
      const res = await fetch(`${assistantService.getApiBaseUrl()}/v1/voice/input`, {
        method: 'POST',
        headers: {
            'Authorization': `Bearer ${localStorage.getItem('vnova_auth_token') || ''}`,
        },
        body: formData,
      });

      if (!res.ok) throw new Error(`Backend Error ${res.status}`);
      const data = await res.json();
      const turnResponse = data.data; 
      
      if (!turnResponse || !turnResponse.message) {
         setPhase('listening');
         return;
      }

      // 2. Parse the Intent from message JSON
      let intentJson;
      try {
        intentJson = JSON.parse(turnResponse.message);
      } catch (e) {
        // Fallback if not JSON
        intentJson = { intent: 'GENERAL', feedback: turnResponse.message };
      }

      setReply(intentJson.feedback || 'Done.');
      setAssistantResponse(intentJson.feedback || 'Done.');
      
      // 3. Execute intent locally
      await executeIntent(intentJson);

      // 4. Play backend TTS audio
      setPhase('speaking');
      setSpeaking(true);
      
      const audioUrl = `${assistantService.getApiBaseUrl()}/v1/voice/output/${turnResponse.turnId}`;
      const audioRes = await fetch(audioUrl, {
          headers: { 'Authorization': `Bearer ${localStorage.getItem('vnova_auth_token') || ''}` }
      });
      
      if (audioRes.ok) {
          const audioBlob = await audioRes.blob();
          const objUrl = URL.createObjectURL(audioBlob);
          const audio = new Audio(objUrl);
          
          ttsStopRef.current = () => { audio.pause(); audio.currentTime = 0; };
          await new Promise<void>((resolve) => {
             audio.onended = () => resolve();
             audio.onerror = () => resolve();
             audio.play().catch(() => resolve());
          });
          URL.revokeObjectURL(objUrl);
      }
    } catch (err: any) {
      console.error('[VoiceAssistant] backend pipeline error:', err);
      setReply(err.message || 'Something went wrong.');
      setPhase('error');
    } finally {
      ttsStopRef.current = null;
      setSpeaking(false);
      if (mountedRef.current) {
        setTimeout(() => {
          if (mountedRef.current) setPhase('listening');
        }, 800);
      }
    }
  };

  // ── Intent execution ─────────────────────────────────────────────────────
  const executeIntent = async (result: any) => {
    const { intent, target } = result;
    const t = (target ?? '').toLowerCase();

    switch (intent) {
      case 'NAVIGATE':
        if (t === 'home') navigate('/');
        else if (t === 'cart') navigate('/cart');
        else if (t === 'checkout') navigate('/checkout');
        else if (t === 'tracking') navigate('/tracking');
        else if (t === 'electronics') navigate('/category/electronics');
        else if (t === 'apparel') navigate('/category/apparel');
        else if (t === 'accessories') navigate('/category/accessories');
        else navigate(`/category/${t}`);
        break;

      case 'ADD_TO_CART': {
        const product = products.find((p: any) => 
            p.name.toLowerCase().includes(t) || 
            p.category.toLowerCase().includes(t)
        );
        if (product) {
          addItem(product, (product as any).sizes?.[0]);
          commerceService.addToCart(product.id, 1).catch(e => console.error(e));
        }
        break;
      }

      case 'REMOVE_FROM_CART': {
        const cartItem = items.find((i: any) => 
            i.product.name.toLowerCase().includes(t)
        );
        if (cartItem) {
          removeItem(cartItem.product.id, cartItem.selectedSize);
          commerceService.removeFromCart(cartItem.product.id).catch(e => console.error(e));
        }
        break;
      }

      case 'SEARCH':
        navigate(`/category/electronics?q=${encodeURIComponent(t)}`);
        break;

      default:
        break;
    }
  };

  // ── UI helpers ────────────────────────────────────────────────────────────
  const phaseColor: Record<Phase, string> = {
    idle:        'bg-gray-800',
    listening:   'bg-indigo-600',
    recording:   'bg-red-500',
    transcribing:'bg-amber-500',
    thinking:    'bg-violet-600',
    speaking:    'bg-emerald-500',
    error:       'bg-red-700',
  };

  const phaseLabel: Record<Phase, string> = {
    idle:        'Tap to activate',
    listening:   'Listening…',
    recording:   'Speech detected',
    transcribing:'Processing…',
    thinking:    'Thinking…',
    speaking:    'Speaking…',
    error:       'Try again',
  };

  const pulseSize = phase === 'recording' ? 1 + vadLevel * 0.6 : 1;

  return (
    <div className="fixed bottom-8 right-8 z-50 flex flex-col items-end gap-3 select-none">
      
      {/* ── Conversation bubble ─────────────────────────────────── */}
      {(transcript || reply) && phase !== 'idle' && (
        <div className="bg-white rounded-2xl shadow-xl border border-gray-100 p-4 w-72 max-w-[88vw] animate-in fade-in slide-in-from-bottom-3 duration-200">
          {(phase === 'recording' || phase === 'transcribing' || phase === 'thinking') && (
            <div className="mb-2">
              <p className="text-[10px] font-bold text-gray-400 uppercase tracking-wider mb-1">Status</p>
              <p className="text-sm text-gray-700 font-medium leading-snug italic">"{phaseLabel[phase]}"</p>
            </div>
          )}
          {reply && (
            <div className={`rounded-xl px-3 py-2 mt-1 ${phase === 'speaking' ? 'bg-emerald-50 border border-emerald-100' : 'bg-indigo-50 border border-indigo-100'}`}>
              <p className="text-[10px] font-bold uppercase tracking-wider mb-1 flex items-center gap-1 text-indigo-400">
                <Sparkles className="w-2.5 h-2.5" /> Nova
              </p>
              <p className="text-sm text-indigo-900 font-semibold leading-snug">{reply}</p>
            </div>
          )}
        </div>
      )}

      {/* ── Status label ────────────────────────────────────────── */}
      {phase !== 'idle' && (
        <div className="flex items-center justify-end">
          <span className="text-xs font-bold text-gray-500 bg-white/80 backdrop-blur px-3 py-1 rounded-full shadow-sm border border-gray-100">
            {phaseLabel[phase]}
          </span>
        </div>
      )}

      {/* ── Main orb / FAB ──────────────────────────────────────── */}
      <button
        onClick={() => phase === 'idle' ? startListening() : (phase === 'speaking' ? ttsStopRef.current?.() : undefined)}
        className={`
          relative w-16 h-16 rounded-full shadow-2xl flex items-center justify-center
          transition-all duration-300 focus:outline-none active:scale-95
          ${phaseColor[phase]}
        `}
        style={{
          transform: `scale(${pulseSize})`,
          transition: 'transform 80ms ease, background-color 300ms ease',
        }}
        aria-label={phaseLabel[phase]}
      >
        {/* Outer glow ring — visible during active phases */}
        {phase !== 'idle' && (
          <span className={`
            absolute inset-0 rounded-full animate-ping opacity-25
            ${phaseColor[phase]}
          `} />
        )}

        {/* Inner icon */}
        {phase === 'idle' && <Mic className="w-7 h-7 text-white" />}
        {phase === 'listening' && (
          <div className="flex items-end gap-[3px] h-6">
            {[0.4, 0.7, 1, 0.7, 0.4].map((h, i) => (
              <span
                key={i}
                className="w-1 rounded-full bg-white"
                style={{
                  height: `${h * 100}%`,
                  animation: `wave 0.8s ease-in-out ${i * 0.1}s infinite alternate`,
                }}
              />
            ))}
          </div>
        )}
        {phase === 'recording' && <Mic className="w-7 h-7 text-white animate-pulse" />}
        {(phase === 'transcribing' || phase === 'thinking') && (
          <Loader2 className="w-7 h-7 text-white animate-spin" />
        )}
        {phase === 'speaking' && <Volume2 className="w-7 h-7 text-white animate-pulse" />}
        {phase === 'error' && <Mic className="w-7 h-7 text-white opacity-60" />}
      </button>

      {/* Wave keyframe style */}
      <style>{`
        @keyframes wave {
          from { transform: scaleY(0.4); }
          to   { transform: scaleY(1);   }
        }
      `}</style>
    </div>
  );
}
