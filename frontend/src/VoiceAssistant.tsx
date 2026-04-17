import { useEffect, useRef, useState } from 'react';
import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { assistantService } from './services/assistantService';
import { commerceService } from './services/commerceService';
import { Mic, MessageSquare, Sparkles, X, AlertCircle, Loader } from 'lucide-react';

interface UIState {
  isListening: boolean;
  isProcessing: boolean;
  hasError: boolean;
  errorMessage?: string;
}

export default function VoiceAssistant() {
  const { assistant, setListening, setAssistantResponse, addItem, removeItem, items, products } = useCartStore();
  const navigate = useNavigate();
  const recognitionRef = useRef<any>(null);
  const audioRef = useRef<HTMLAudioElement>(null);
  
  const [showTranscript, setShowTranscript] = useState(false);
  const [isPlayingAudio, setIsPlayingAudio] = useState(false);
  const [currentTurnId, setCurrentTurnId] = useState<string | null>(null);
  const [uiState, setUiState] = useState<UIState>({
    isListening: false,
    isProcessing: false,
    hasError: false,
  });

  const getActiveSessionId = (): string | null => {
    return useCartStore.getState().sessionId || localStorage.getItem('vnova_active_session_id');
  };

  useEffect(() => {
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
        setUiState(prev => ({ ...prev, isListening: false }));
      };

      recognitionRef.current.onerror = (event: any) => {
        console.error('Speech recognition error:', event.error);
        const errorMessage = getErrorMessage(event.error);
        setAssistantResponse(`Microphone Error: ${errorMessage}`);
        setListening(false);
        setUiState(prev => ({ ...prev, isListening: false }));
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

  const handleBargein = () => {
    if (isPlayingAudio && audioRef.current) {
      console.log('User barge-in detected, stopping audio...');
      audioRef.current.pause();
      audioRef.current.currentTime = 0;
      setIsPlayingAudio(false);
      
      // Register interruption with backend
      if (currentTurnId) {
        const activeSessionId = getActiveSessionId();
        if (activeSessionId) {
          assistantService.registerInterruption(activeSessionId, currentTurnId)
          .catch(err => console.error('Failed to register interruption:', err));
        }
      }
      
      // Start listening for new input
      toggleListening();
    }
  };

  /**
   * Process command: Use helper to initiate turn + subscribe to SSE + handle completion.
   */
  const processCommand = async (transcript: string) => {
    setAssistantResponse('Sending request...');
    setUiState(prev => ({ ...prev, isProcessing: true, hasError: false }));
    
    // Store transcript locally for display
    useCartStore.getState().setTranscript(transcript);

    try {
      // Step 1: Ensure active session (create if needed)
      const activeSessionId = await assistantService.ensureSession();
      
      console.info(`[VoiceAssistant] Processing command | session_id=${activeSessionId}`);

      // Use the service helper for the complete async flow
      // The helper handles: send turn → subscribe SSE → wait for completion
      const completionEvent = await assistantService.processTurnAsync(
        transcript,
        activeSessionId,
        () => {
          // onProcessing callback - called when TURN_PROCESSING event arrives
          setAssistantResponse('Processing your request...');
        }
      );

      // Extract turn_id for audio playback
      const turnId = completionEvent.streamEvent.turn_id;
      setCurrentTurnId(turnId);

      if (completionEvent.event === 'completed') {
        // Success: Display response and play audio if available
        console.info(`[VoiceAssistant] Turn completed | turn_id=${turnId}`);
        
        setAssistantResponse(`Response ready: ${completionEvent.streamEvent.message}`);
        
        // Play audio if available
        try {
          await playAudioResponse(turnId);
        } catch (error) {
          console.warn('[VoiceAssistant] Audio playback skipped or failed:', error);
        } finally {
          setUiState(prev => ({
            ...prev,
            isProcessing: false,
            hasError: false,
          }));
        }

        // Execute intent if available
        if (completionEvent.completionData?.intent && completionEvent.completionData?.action) {
          executeIntent({
            intent: completionEvent.completionData.intent,
            target: completionEvent.completionData.action,
            feedback: completionEvent.streamEvent.message,
          });
        }
      } else {
        // Failure: Show error
        console.error(`[VoiceAssistant] Turn failed | error=${completionEvent.failureData?.failureReason}`);
        
        const errorMsg = `${completionEvent.failureData?.failureReason}: ${completionEvent.failureData?.errorMessage}`;
        setAssistantResponse(`Error: ${errorMsg}`);
        setUiState(prev => ({
          ...prev,
          isProcessing: false,
          hasError: true,
          errorMessage: errorMsg,
        }));
      }
    } catch (error: any) {
      console.error('[VoiceAssistant] Unexpected error:', error);
      const errorMsg = error.message || "Sorry, I couldn't process that. Please try again.";
      setAssistantResponse(errorMsg);
      setUiState(prev => ({
        ...prev,
        isProcessing: false,
        hasError: true,
        errorMessage: errorMsg,
      }));
    }
  };

  /**
   * Toggle microphone listening.
   */
  const toggleListening = async () => {
    if (uiState.isListening) {
      // Stop listening
      recognitionRef.current?.stop();
    } else {
      // Start listening
      // Request microphone permission first
      try {
        const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
        stream.getTracks().forEach(track => track.stop());
      } catch (error: any) {
        console.error('Microphone permission denied:', error);
        setAssistantResponse('Microphone permission denied. Please enable microphone access in browser settings.');
        return;
      }

      if (!recognitionRef.current) {
        setAssistantResponse('Speech Recognition not available. Please try a different browser.');
        return;
      }

      setShowTranscript(true);
      setAssistantResponse(null);
      setListening(true);
      setUiState(prev => ({ ...prev, isListening: true }));

      try {
        console.log('Starting speech recognition...');
        recognitionRef.current.start();
      } catch (error: any) {
        console.error('Failed to start speech recognition:', error);
        setAssistantResponse(`Failed to start microphone: ${error.message}`);
        setListening(false);
        setUiState(prev => ({ ...prev, isListening: false }));
      }
    }
  };

  /**
   * Play audio response from TTS synthesis.
   */
  const playAudioResponse = async (turnId: string): Promise<void> => {
    try {
      console.log(`Playing audio response | turn_id=${turnId}`);
      setIsPlayingAudio(true);
      
      // Fetch audio from backend
      const audioUrl = await assistantService.getAudioUrl(turnId);
      
      if (audioRef.current) {
        audioRef.current.src = audioUrl;
        return new Promise((resolve, reject) => {
          const onPlayEnd = () => {
            console.log('Audio playback completed');
            setIsPlayingAudio(false);
            audioRef.current?.removeEventListener('ended', onPlayEnd);
            audioRef.current?.removeEventListener('error', onPlayError);
            resolve();
          };

          const onPlayError = (error: any) => {
            console.warn('Audio playback error:', error);
            setIsPlayingAudio(false);
            audioRef.current?.removeEventListener('ended', onPlayEnd);
            audioRef.current?.removeEventListener('error', onPlayError);
            reject(error);
          };

          audioRef.current?.addEventListener('ended', onPlayEnd);
          audioRef.current?.addEventListener('error', onPlayError);

          audioRef.current?.play().catch(err => {
            console.warn('Audio play() failed:', err);
            setIsPlayingAudio(false);
            reject(err);
          });
        });
      }
    } catch (error) {
      console.error('Failed to play audio response:', error);
      setIsPlayingAudio(false);
      throw error;
    }
  };

  const executeIntent = (result: any, originalTranscript: string = '') => {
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
        break;

      case 'PROCEED':
        if (window.location.pathname === '/cart') navigate('/checkout');
        break;
      
      default:
        break;
    }

    setAssistantResponse(feedback || `Processed: ${originalTranscript}`);
  };

  /**
   * Retry turn processing on error.
   */
  const handleRetry = () => {
    setUiState(prev => ({ ...prev, hasError: false, errorMessage: undefined }));
    const transcript = useCartStore.getState().assistant.transcript;
    if (transcript) {
      processCommand(transcript);
    }
  };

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

        <div className="space-y-4">
          {uiState.isListening ? (
             <div className="flex flex-col items-center gap-4 py-4">
               <div className="relative">
                 <div className="absolute inset-0 bg-indigo-500 rounded-full animate-ping opacity-20"></div>
                 <div className="w-12 h-12 bg-indigo-600 rounded-full flex items-center justify-center relative">
                   <Mic className="w-5 h-5 text-white" />
                 </div>
               </div>
               <p className="text-sm font-medium text-gray-500 italic">Listening to you...</p>
             </div>
          ) : uiState.isProcessing ? (
             // Processing state: show spinner and "Processing..." message
             <div className="flex flex-col items-center gap-4 py-4">
               <div className="w-12 h-12 bg-indigo-600 rounded-full flex items-center justify-center animate-pulse">
                 <Loader className="w-5 h-5 text-white animate-spin" />
               </div>
               <p className="text-sm font-medium text-gray-500 italic">Processing your request...</p>
             </div>
          ) : uiState.hasError ? (
             // Error state: show error message and retry button
             <div className="space-y-3">
               <div className="bg-gray-50 p-3 rounded-xl">
                 <p className="text-xs text-gray-400 font-bold uppercase mb-1 flex items-center gap-1">
                   <MessageSquare className="w-3 h-3" /> You said
                 </p>
                 <p className="text-sm text-gray-700 font-medium">"{assistant.transcript || '...'}"</p>
               </div>
               <div className="bg-red-50 p-3 rounded-xl border border-red-200">
                 <p className="text-xs text-red-500 font-bold uppercase mb-1 flex items-center gap-1">
                   <AlertCircle className="w-3 h-3" /> Error
                 </p>
                 <p className="text-sm text-red-900 font-medium">
                   {uiState.errorMessage || 'An error occurred. Please try again.'}
                 </p>
               </div>
             </div>
          ) : (
             // Normal state: show transcript and response
             <div className="space-y-3">
               <div className="bg-gray-50 p-3 rounded-xl">
                 <p className="text-xs text-gray-400 font-bold uppercase mb-1 flex items-center gap-1">
                   <MessageSquare className="w-3 h-3" /> You said
                 </p>
                 <p className="text-sm text-gray-700 font-medium">"{assistant.transcript || '...'}"</p>
               </div>
              
               {assistant.response && (
                 <div className="bg-indigo-50 p-3 rounded-xl border border-indigo-100">
                   <p className="text-xs text-indigo-400 font-bold uppercase mb-1 flex items-center gap-1">
                     <Sparkles className="w-3 h-3" /> Assistant
                   </p>
                   <p className="text-sm text-indigo-900 font-medium">
                     {assistant.response}
                   </p>
                 </div>
               )}
             </div>
          )}
        </div>
        
        <div className="flex gap-2 mt-6">
          {uiState.hasError ? (
            <>
              <button 
                onClick={handleRetry}
                className="flex-1 py-3 bg-indigo-600 text-white rounded-xl text-sm font-bold hover:bg-indigo-700 transition-colors"
              >
                Retry
              </button>
              <button 
                onClick={toggleListening}
                className="flex-1 py-3 bg-gray-900 text-white rounded-xl text-sm font-bold hover:bg-gray-800 transition-colors flex items-center justify-center gap-2"
              >
                <Mic className="w-4 h-4" /> New command
              </button>
            </>
          ) : !uiState.isListening && !uiState.isProcessing ? (
            <button 
              onClick={toggleListening}
              className="w-full py-3 bg-gray-900 text-white rounded-xl text-sm font-bold flex items-center justify-center gap-2 hover:bg-indigo-600 transition-colors"
            >
              <Mic className="w-4 h-4" /> Try another command
            </button>
          ) : null}
        </div>
      </div>
      </div>
    </>
  );
}
