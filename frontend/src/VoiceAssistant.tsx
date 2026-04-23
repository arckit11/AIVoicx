import { useEffect, useRef, useState } from 'react';
import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { assistantService } from './services/assistantService';
import { commerceService } from './services/commerceService';
import { Mic, MessageSquare, Sparkles, X } from 'lucide-react';

export default function VoiceAssistant() {
  const { assistant, setListening, setAssistantResponse, addItem, removeItem, items, products } = useCartStore();
  const navigate = useNavigate();
  const recognitionRef = useRef<any>(null);
  const audioRef = useRef<HTMLAudioElement>(null);
  const [showTranscript, setShowTranscript] = useState(false);
  const [isPlayingAudio, setIsPlayingAudio] = useState(false);
  const [currentTurnId, setCurrentTurnId] = useState<string | null>(null);

  const getActiveSessionId = (): string | null => {
    return useCartStore.getState().sessionId || localStorage.getItem('vnova_active_session_id');
  };

  const productSearchAliases: Record<string, string[]> = {
    shoes: ['shoe', 'shoes', 'sneaker', 'sneakers', 'running'],
    shirt: ['shirt', 'tee', 't-shirt', 'top', 'cotton'],
    headphones: ['headphone', 'headphones', 'audio'],
    watch: ['watch', 'timepiece'],
    sunglasses: ['sunglasses', 'glasses', 'aviator'],
  };

  const categoryAliases: Record<string, string[]> = {
    electronics: ['electronics', 'gadgets', 'tech'],
    fashion: ['fashion', 'apparel', 'clothing'],
    accessories: ['accessories', 'accessory'],
    home: ['home', 'furniture', 'kitchen', 'decor'],
    beauty: ['beauty', 'skincare', 'makeup', 'personal-care'],
    sports: ['sports', 'fitness', 'outdoors'],
    books: ['books', 'book'],
    stationery: ['stationery', 'office-supplies'],
  };

  const normalizeCategory = (value: string) => {
    const normalized = value.trim().toLowerCase();

    for (const [canonicalCategory, aliases] of Object.entries(categoryAliases)) {
      if (aliases.includes(normalized)) {
        return canonicalCategory;
      }
    }

    return normalized;
  };

  const parseFilters = (query: string) => {
    const normalizedQuery = query.toLowerCase();
    const maxPriceMatch = normalizedQuery.match(/(?:under|below|less than|max(?:imum)?(?: price)?(?: of)?|up to)\s*(?:rs\.?|inr|\$)?\s*(\d+(?:\.\d+)?)/i);
    const minPriceMatch = normalizedQuery.match(/(?:above|over|more than|min(?:imum)?(?: price)?(?: of)?|starting from)\s*(?:rs\.?|inr|\$)?\s*(\d+(?:\.\d+)?)/i);
    const betweenPriceMatch = normalizedQuery.match(/between\s*(?:rs\.?|inr|\$)?\s*(\d+(?:\.\d+)?)\s*(?:and|to)\s*(?:rs\.?|inr|\$)?\s*(\d+(?:\.\d+)?)/i);

    const category = Object.entries(categoryAliases).find(([, aliases]) =>
      aliases.some((alias) => normalizedQuery.includes(alias))
    )?.[0];

    let stock: string | undefined;
    if (/out of stock|unavailable|sold out/i.test(normalizedQuery)) {
      stock = 'OUT_OF_STOCK';
    } else if (/low stock|few left|almost gone/i.test(normalizedQuery)) {
      stock = 'LOW_STOCK';
    } else if (/in stock|available|available now|ready to ship/i.test(normalizedQuery)) {
      stock = 'IN_STOCK';
    }

    const ignoredTerms = new Set([
      'show', 'find', 'search', 'browse', 'looking', 'look', 'for', 'me', 'products', 'product',
      'items', 'item', 'with', 'that', 'are', 'is', 'the', 'a', 'an', 'in', 'on', 'under', 'below',
      'above', 'over', 'between', 'and', 'to', 'of', 'available', 'stock', 'price', 'category',
      'less', 'more', 'than', 'up', 'all',
    ]);

    const searchQuery = normalizedQuery
      .replace(/(?:under|below|less than|max(?:imum)?(?: price)?(?: of)?|up to)\s*(?:rs\.?|inr|\$)?\s*\d+(?:\.\d+)?/gi, ' ')
      .replace(/(?:above|over|more than|min(?:imum)?(?: price)?(?: of)?|starting from)\s*(?:rs\.?|inr|\$)?\s*\d+(?:\.\d+)?/gi, ' ')
      .replace(/between\s*(?:rs\.?|inr|\$)?\s*\d+(?:\.\d+)?\s*(?:and|to)\s*(?:rs\.?|inr|\$)?\s*\d+(?:\.\d+)?/gi, ' ')
      .split(/[^a-z0-9-]+/)
      .filter(Boolean)
      .filter((term) => !ignoredTerms.has(term))
      .filter((term) => !Object.values(categoryAliases).flat().includes(term))
      .join(' ');

    const filters: {
      category?: string;
      q?: string;
      minPrice?: number;
      maxPrice?: number;
      stock?: string;
    } = {};

    if (category) {
      filters.category = category;
    }
    if (betweenPriceMatch) {
      filters.minPrice = Number(betweenPriceMatch[1]);
      filters.maxPrice = Number(betweenPriceMatch[2]);
    } else {
      if (minPriceMatch) {
        filters.minPrice = Number(minPriceMatch[1]);
      }
      if (maxPriceMatch) {
        filters.maxPrice = Number(maxPriceMatch[1]);
      }
    }
    if (stock) {
      filters.stock = stock;
    }
    if (searchQuery) {
      filters.q = searchQuery;
    }

    return filters;
  };

  const findMatchingProducts = (query: string) => {
    const normalizedQuery = query.toLowerCase();
    const aliasTerms = Object.entries(productSearchAliases)
      .filter(([key, aliases]) => normalizedQuery.includes(key) || aliases.some(alias => normalizedQuery.includes(alias)))
      .flatMap(([, aliases]) => aliases);

    const searchTerms = Array.from(new Set([
      ...normalizedQuery.split(/[^a-z0-9]+/).filter(Boolean),
      ...aliasTerms,
    ]));

    return products.filter((product: any) => {
      const haystack = [
        product.name,
        product.category,
        ...(product.categories || []),
        product.description,
        product.stockState,
      ].join(' ').toLowerCase();

      return searchTerms.some(term => haystack.includes(term));
    });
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
  };

  const processCommand = async (transcript: string) => {
    setAssistantResponse('Analyzing command...');
    
    // Store transcript locally for display
    useCartStore.getState().setTranscript(transcript);

    try {
      const activeSessionId = getActiveSessionId();
      if (!activeSessionId) {
        throw new Error("No active conversation session. Please log in.");
      }

      const turnResponse = await assistantService.sendTurn(transcript, activeSessionId);
      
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
      }
    } catch (error: any) {
      console.error('Assistant Error:', error);
      setAssistantResponse(error.message || "Sorry, I couldn't process that. Please try again.");
    }
  };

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
    const parsedFilters = parseFilters(originalTranscript);
    const matchingProducts = findMatchingProducts(originalTranscript).filter((product: any) => {
      const normalizedCategory = normalizeCategory(product.category);
      const normalizedCategories = (product.categories || []).map(normalizeCategory);
      const matchesCategory = !parsedFilters.category
        || normalizedCategory === parsedFilters.category
        || normalizedCategories.includes(parsedFilters.category);
      const matchesMinPrice = parsedFilters.minPrice === undefined || product.price >= parsedFilters.minPrice;
      const matchesMaxPrice = parsedFilters.maxPrice === undefined || product.price <= parsedFilters.maxPrice;
      const matchesStock = !parsedFilters.stock
        || (parsedFilters.stock === 'IN_STOCK' && product.stockState !== 'OUT_OF_STOCK')
        || product.stockState === parsedFilters.stock;

      return matchesCategory && matchesMinPrice && matchesMaxPrice && matchesStock;
    });
    const isFilterRequest = /show|find|search|looking|browse|under|below|above|over|between|available|stock/i.test(originalTranscript);

    switch (intent) {
      case 'NAVIGATE':
        if (isFilterRequest) {
          const categoryTarget = parsedFilters.category
            || (matchingProducts.length > 0 ? normalizeCategory(matchingProducts[0].category) : undefined)
            || (typeof target === 'string' ? normalizeCategory(target) : undefined)
            || 'all';
          const params = new URLSearchParams();
          if (parsedFilters.q) {
            params.set('q', parsedFilters.q);
          }
          if (parsedFilters.minPrice !== undefined) {
            params.set('minPrice', String(parsedFilters.minPrice));
          }
          if (parsedFilters.maxPrice !== undefined) {
            params.set('maxPrice', String(parsedFilters.maxPrice));
          }
          if (parsedFilters.stock) {
            params.set('stock', parsedFilters.stock);
          }

          const destination = `/category/${categoryTarget}${params.toString() ? `?${params.toString()}` : ''}`;

          if (matchingProducts.length === 1) {
            navigate(`/product/${matchingProducts[0].id}`);
          } else {
            navigate(destination);
          }
          break;
        }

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
        if (matchingProducts.length > 0 && isFilterRequest) {
          if (matchingProducts.length === 1) {
            navigate(`/product/${matchingProducts[0].id}`);
          } else {
            const categoryTarget = parsedFilters.category || normalizeCategory(matchingProducts[0].category);
            const params = new URLSearchParams();
            if (parsedFilters.q) {
              params.set('q', parsedFilters.q);
            }
            if (parsedFilters.minPrice !== undefined) {
              params.set('minPrice', String(parsedFilters.minPrice));
            }
            if (parsedFilters.maxPrice !== undefined) {
              params.set('maxPrice', String(parsedFilters.maxPrice));
            }
            if (parsedFilters.stock) {
              params.set('stock', parsedFilters.stock);
            }
            navigate(`/category/${categoryTarget}${params.toString() ? `?${params.toString()}` : ''}`);
          }
        }
        break;
    }

    if (matchingProducts.length > 0 && isFilterRequest) {
      const productNames = matchingProducts.slice(0, 3).map((product: any) => product.name).join(', ');
      const extraCount = matchingProducts.length > 3 ? ` and ${matchingProducts.length - 3} more` : '';
      setAssistantResponse(feedback || `Showing available products: ${productNames}${extraCount}.`);
      return;
    }

    setAssistantResponse(feedback || `Processed: ${originalTranscript}`);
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
          {assistant.isListening ? (
             <div className="flex flex-col items-center gap-4 py-4">
               <div className="relative">
                 <div className="absolute inset-0 bg-indigo-500 rounded-full animate-ping opacity-20"></div>
                 <div className="w-12 h-12 bg-indigo-600 rounded-full flex items-center justify-center relative">
                   <Mic className="w-5 h-5 text-white" />
                 </div>
               </div>
               <p className="text-sm font-medium text-gray-500 italic">Listening to you...</p>
             </div>
          ) : (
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
                  <p className="text-sm text-indigo-900 font-bold">
                    {assistant.response}
                  </p>
                </div>
              )}
            </div>
          )}
        </div>
        
        {!assistant.isListening && (
          <button 
            onClick={toggleListening}
            className="w-full mt-6 py-3 bg-gray-900 text-white rounded-xl text-sm font-bold flex items-center justify-center gap-2 hover:bg-indigo-600 transition-colors"
          >
            <Mic className="w-4 h-4" /> Try another command
          </button>
        )}
      </div>
      </div>
    </>
  );
}
