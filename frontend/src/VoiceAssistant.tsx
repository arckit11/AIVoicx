<<<<<<< HEAD
/**
 * VoiceAssistant — Always-On Voice Interface
 *
 * Pipeline:
 *   VAD detects speech → MediaRecorder captures → ElevenLabs STT transcribes
 *   → Gemini detects intent → Execute (navigate / cart / search) + ElevenLabs TTS speaks
 *
 * No tapping required. The mic icon floats in the corner and auto-processes speech.
 */

import { useEffect, useRef, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { transcribeAudio, textToSpeech, playAudioBlob } from './services/elevenLabsService';
import { detectIntent, type Intent } from './services/geminiIntentService';
import { Mic, Volume2, Loader2, Sparkles } from 'lucide-react';

// ─── VAD Tuning constants ──────────────────────────────────────────────────
const SILENCE_THRESHOLD = 18;      // RMS below this = silence  (0-255 scale)
const SPEECH_THRESHOLD  = 22;      // RMS above this = speech started
const SILENCE_DURATION_MS = 1200;  // ms of silence before we stop recording
const MIN_SPEECH_MS = 400;         // ignore blips shorter than this

type Phase = 'idle' | 'listening' | 'recording' | 'transcribing' | 'thinking' | 'speaking' | 'error';
=======
import { useEffect, useRef, useState } from 'react';
import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { assistantService } from './services/assistantService';
import { commerceService } from './services/commerceService';
import { Mic, MessageSquare, Sparkles, X } from 'lucide-react';
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

export default function VoiceAssistant() {
  const { addItem, removeItem, items, products, setTranscript, setAssistantResponse, setSpeaking, setListening, assistant } = useCartStore();
  const navigate = useNavigate();
<<<<<<< HEAD
=======
  const recognitionRef = useRef<any>(null);
  const audioRef = useRef<HTMLAudioElement>(null);
  const [showTranscript, setShowTranscript] = useState(false);
  const [isPlayingAudio, setIsPlayingAudio] = useState(false);
  const [currentTurnId, setCurrentTurnId] = useState<string | null>(null);
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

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

  // ── cleanup on unmount ───────────────────────────────────────────────────
  useEffect(() => {
<<<<<<< HEAD
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
      stopAll();
    };
  }, []);

  const stopAll = () => {
    cancelAnimationFrame(rafRef.current);
    if (vadTimerRef.current) clearTimeout(vadTimerRef.current);
    recorderRef.current?.state !== 'inactive' && recorderRef.current?.stop();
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
    } catch {
      setPhase('error');
      setReply('Microphone access denied. Click the mic to retry.');
    }
  }, []);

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
=======
    // Initialize Web Speech API
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRecognition) {
      console.error('Speech Recognition API not supported in this browser');
      setAssistantResponse('Speech Recognition not supported. Please use Chrome, Edge, or Safari.');
      return;
    }

    try {
      recognitionRef.current = new SpeechRecognition();
      recognitionRef.current.continuous = false;
      recognitionRef.current.interimResults = false;
      recognitionRef.current.lang = 'en-US';

      // Detect barge-in: user started speaking
      recognitionRef.current.onstart = () => {
        console.log('Speech recognition started successfully');
        if (isPlayingAudio) {
          handleBargein();
        }
      };

      recognitionRef.current.onresult = (event: any) => {
        if (event.results && event.results.length > 0) {
          const transcript = event.results[event.results.length - 1][0].transcript;
          console.log('Transcript received:', transcript);
          processCommand(transcript);
        }
      };

      recognitionRef.current.onend = () => {
        console.log('Speech recognition ended');
        setListening(false);
      };

      recognitionRef.current.onerror = (event: any) => {
        console.error('Speech recognition error:', event.error);
        const errorMessage = getErrorMessage(event.error);
        setAssistantResponse(`Microphone Error: ${errorMessage}`);
        setListening(false);
      };
    } catch (error) {
      console.error('Failed to initialize Speech Recognition:', error);
      setAssistantResponse('Failed to initialize microphone');
    }

    // Initialize audio element
    if (audioRef.current) {
      audioRef.current.onplay = () => setIsPlayingAudio(true);
      audioRef.current.onended = () => setIsPlayingAudio(false);
      audioRef.current.onpause = () => setIsPlayingAudio(false);
    }
  }, []);

  /**
   * Get user-friendly error message for Speech Recognition errors.
   */
  const getErrorMessage = (error: string): string => {
    const errorMap: { [key: string]: string } = {
      'no-speech': 'No speech detected. Please try again.',
      'audio-capture': 'Microphone not found or not working. Check your microphone connection.',
      'not-allowed': 'Microphone permission denied. Please enable microphone access in browser settings.',
      'network': 'Network error occurred. Please check your connection.',
      'aborted': 'Microphone access was interrupted.',
    };
    return errorMap[error] || `Error: ${error}`;
  };

  /**
   * Request microphone permissions explicitly.
   */
  const requestMicrophonePermission = async (): Promise<boolean> => {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      // Close the stream immediately - we just wanted to request permission
      stream.getTracks().forEach(track => track.stop());
      console.log('Microphone permission granted');
      return true;
    } catch (error: any) {
      console.error('Microphone permission denied:', error);
      if (error.name === 'NotAllowedError') {
        setAssistantResponse('Microphone permission denied. Please enable it in browser settings.');
      } else if (error.name === 'NotFoundError') {
        setAssistantResponse('No microphone found. Please check your device.');
      } else {
        setAssistantResponse(`Unable to access microphone: ${error.message}`);
      }
      return false;
    }
  };

  /**
   * Detect if user is trying to interrupt while audio is playing.
   */
  const handleBargein = () => {
    if (isPlayingAudio && audioRef.current) {
      console.log('User barge-in detected, stopping audio...');
      audioRef.current.pause();
      audioRef.current.currentTime = 0;
      setIsPlayingAudio(false);
      
      // Register interruption with backend
      if (currentTurnId) {
        assistantService.registerInterruption(sessionId!, currentTurnId)
          .catch(err => console.error('Failed to register interruption:', err));
      }
      
      // Start listening for new input
      toggleListening();
    }
  };

  const toggleListening = async () => {
    if (assistant.isListening) {
      recognitionRef.current?.stop();
    } else {
      // Request microphone permission first
      const hasPermission = await requestMicrophonePermission();
      if (!hasPermission) {
        return;
      }

      if (!recognitionRef.current) {
        setAssistantResponse('Speech Recognition not available. Please try a different browser.');
        return;
      }

      setShowTranscript(true);
      setAssistantResponse(null);
      setListening(true);

      try {
        console.log('Starting speech recognition...');
        recognitionRef.current.start();
      } catch (error: any) {
        console.error('Failed to start speech recognition:', error);
        setAssistantResponse(`Failed to start microphone: ${error.message}`);
        setListening(false);
      }
    }
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
  };

  // ── Start MediaRecorder on speech detection ──────────────────────────────
  const startCapture = () => {
    if (isRecordingRef.current || !streamRef.current) return;
    isRecordingRef.current = true;
    speechStartRef.current = Date.now();
    chunksRef.current = [];
    setPhase('recording');

    const mr = new MediaRecorder(streamRef.current, {
      mimeType: MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
        ? 'audio/webm;codecs=opus'
        : 'audio/webm',
    });
    mr.ondataavailable = e => { if (e.data.size > 0) chunksRef.current.push(e.data); };
    mr.start(80);
    recorderRef.current = mr;
  };

  // ── Stop recording and send to STT ──────────────────────────────────────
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
      const sessionIdOrEmpty = useCartStore.getState().sessionId || '00000000-0000-0000-0000-000000000000';
      
      const formData = new FormData();
      formData.append('audio_file', blob, 'recording.webm');
      formData.append('session_id', sessionIdOrEmpty);

      // 1. Send audio to Backend -> ElevenLabs STT -> Gemini -> ElevenLabs TTS
      const res = await fetch('http://localhost:8081/v1/voice/input', {
        method: 'POST',
        headers: {
            'Authorization': `Bearer ${localStorage.getItem('vnova_auth_token') || ''}`,
        },
        body: formData,
      });

      if (!res.ok) throw new Error(`Backend Error ${res.status}`);
      const data = await res.json();
      const turnResponse = data.data; // Structure from ApiResponse<TurnResponse>
      
      if (!turnResponse || !turnResponse.message) {
         setPhase('listening');
         return;
      }

      // 2. Parse the Intent
      const intentJson = JSON.parse(turnResponse.message);
      setReply(intentJson.feedback || 'Done.');
      setAssistantResponse(intentJson.feedback || 'Done.');
      
<<<<<<< HEAD
      // 3. Execute intent locally
      await executeIntent(intentJson);

      // 4. Play backend TTS audio
      setPhase('speaking');
      setSpeaking(true);
      
      const audioUrl = `http://localhost:8081/v1/voice/output/${turnResponse.turn_id}`;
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
             audio.play().catch(e => resolve());
          });
          URL.revokeObjectURL(objUrl);
      }
    } catch (err: any) {
      console.error('[VoiceAssistant] backend pipeline error:', err);
      setReply(err.message || 'Something went wrong.');
    } finally {
      ttsStopRef.current = null;
      setSpeaking(false);
      if (mountedRef.current) {
        setTimeout(() => {
          if (mountedRef.current) setPhase('listening');
        }, 600);
=======
      // Store turn ID for potential barging-in
      setCurrentTurnId(turnResponse.turn_id);
      
      // If the backend returns an audio path, play it automatically
      if (turnResponse.audio_path) {
        await playAudioResponse(turnResponse.turn_id);
      }
      
      // Parse and execute intent
      if (turnResponse.message.startsWith('{')) {
        const result = JSON.parse(turnResponse.message);
        executeIntent(result, transcript);
      } else {
        setAssistantResponse(turnResponse.message);
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
      }
    }
  };

<<<<<<< HEAD
  // ── Intent execution ─────────────────────────────────────────────────────
  const executeIntent = async (intent: Intent) => {
    switch (intent.intent) {
      case 'NAVIGATE': {
        const t = (intent.target ?? '').toLowerCase();
        if (t === 'home')         navigate('/');
        else if (t === 'cart')    navigate('/cart');
        else if (t === 'checkout') navigate('/checkout');
        else if (t === 'tracking') navigate('/tracking');
        else                      navigate(`/category/${t}`);
        break;
      }
      case 'VIEW_CART':
        navigate('/cart');
        break;
      case 'CHECKOUT':
        navigate('/checkout');
=======
  /**
   * Play audio response from TTS synthesis.
   */
  const playAudioResponse = async (turnId: string): Promise<void> => {
    try {
      setIsPlayingAudio(true);
      
      // Fetch audio from backend
      const audioUrl = `${assistantService.getApiBaseUrl()}/v1/voice/output/${turnId}`;
      
      if (audioRef.current) {
        audioRef.current.src = audioUrl;
        audioRef.current.play().catch(err => {
          console.warn('Audio playback failed:', err);
          setIsPlayingAudio(false);
        });
      }
    } catch (error) {
      console.error('Failed to play audio response:', error);
      setIsPlayingAudio(false);
    }
  };

  const executeIntent = (result: any, originalTranscript: string) => {
    const { intent, target, feedback } = result;

    switch (intent) {
      case 'NAVIGATE':
        if (target === 'home') navigate('/');
        else if (target === 'cart') navigate('/cart');
        else if (target === 'checkout') navigate('/checkout');
        else if (target === 'tracking') navigate('/tracking');
        else navigate(`/category/${target}`);
        break;

      case 'ADD_TO_CART':
        const product = products.find((p: any) => p.name.toLowerCase().includes(target.toLowerCase()));
        if (product) {
          addItem(product, (product as any).sizes?.[0]);
          commerceService.addToCart(product.id, 1).catch((error) => {
            console.error('Add to cart API failed:', error);
          });
        }
        break;

      case 'REMOVE_FROM_CART':
        const cartItem = items.find((i: any) => i.product.name.toLowerCase().includes(target.toLowerCase()));
        if (cartItem) {
          removeItem(cartItem.product.id, cartItem.selectedSize);
          commerceService.removeFromCart(cartItem.product.id).catch((error) => {
            console.error('Remove from cart API failed:', error);
          });
        }
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
        break;
      case 'ADD_TO_CART': {
        const keyword = (intent.target ?? '').toLowerCase();
        const product = products.find(p =>
          p.name.toLowerCase().includes(keyword) ||
          p.category.toLowerCase().includes(keyword)
        );
        if (product) addItem(product, (product as any).sizes?.[0]);
        break;
      }
      case 'REMOVE_FROM_CART': {
        const keyword = (intent.target ?? '').toLowerCase();
        const cartItem = items.find(i =>
          i.product.name.toLowerCase().includes(keyword)
        );
        if (cartItem) removeItem(cartItem.product.id, cartItem.selectedSize);
        break;
      }
      case 'SEARCH':
        navigate(`/category/electronics?q=${encodeURIComponent(intent.target ?? '')}`);
        break;
      case 'GENERAL':
      default:
        break;
    }
  };

<<<<<<< HEAD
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
    recording:   'Got you — speak!',
    transcribing:'Transcribing…',
    thinking:    'Thinking…',
    speaking:    'Speaking…',
    error:       'Error',
  };

  const pulseSize = phase === 'recording' ? 1 + vadLevel * 0.6 : 1;

  return (
    <div className="fixed bottom-8 right-8 z-50 flex flex-col items-end gap-3 select-none">
=======
  // Hidden audio element for playing TTS responses
  React.useEffect(() => {
    if (audioRef.current) {
      audioRef.current.onplay = () => setIsPlayingAudio(true);
      audioRef.current.onended = () => setIsPlayingAudio(false);
      audioRef.current.onpause = () => setIsPlayingAudio(false);
    }
  }, []);

  if (!showTranscript && !assistant.isListening) {
     return (
       <>
         <audio ref={audioRef} className="hidden" crossOrigin="anonymous" />
         <button 
           onClick={toggleListening}
           className="fixed bottom-8 right-8 w-16 h-16 bg-gray-900 text-white rounded-full shadow-2xl flex items-center justify-center hover:scale-110 active:scale-95 transition-all z-50 group overflow-hidden"
         >
         <div className="absolute inset-0 bg-indigo-600 opacity-0 group-hover:opacity-100 transition-opacity"></div>
         <Mic className="w-7 h-7 relative z-10" />
       </button>
       </>
     );
  }

  return (
    <>
      <audio ref={audioRef} className="hidden" crossOrigin="anonymous" />
      <div className="fixed bottom-8 right-8 z-50 flex flex-col items-end gap-4 animate-in fade-in slide-in-from-bottom-4 duration-300">
      
      {/* Transcript Pop-up */}
      <div className="bg-white rounded-3xl shadow-2xl border border-gray-100 p-6 w-72 max-w-[90vw] overflow-hidden">
        <div className="flex justify-between items-center mb-4">
          <div className="flex items-center gap-2 text-indigo-600">
            <Sparkles className="w-4 h-4" />
            <span className="text-xs font-bold uppercase tracking-wider">Voice Assistant</span>
          </div>
          <button onClick={() => setShowTranscript(false)} className="text-gray-400 hover:text-gray-600">
            <X className="w-4 h-4" />
          </button>
        </div>
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

      {/* ── Conversation bubble ─────────────────────────────────── */}
      {(transcript || reply) && phase !== 'idle' && (
        <div
          className="bg-white rounded-2xl shadow-xl border border-gray-100 p-4 w-72 max-w-[88vw] animate-in fade-in slide-in-from-bottom-3 duration-200"
        >
          {transcript && (
            <div className="mb-2">
              <p className="text-[10px] font-bold text-gray-400 uppercase tracking-wider mb-1">You said</p>
              <p className="text-sm text-gray-700 font-medium leading-snug">"{transcript}"</p>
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
<<<<<<< HEAD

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
=======
      </div>
      </div>
    </>
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
  );
}
