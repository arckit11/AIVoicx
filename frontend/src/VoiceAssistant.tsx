import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCartStore } from './store';
import { PRODUCTS } from './data';
import { Mic, MessageSquare, Sparkles, X } from 'lucide-react';

const GEMINI_API_KEY = 'AIzaSyAuE3UzXYEHkqNNOjfS0bXoY_eboUSmMIg';
const GEMINI_URL = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${GEMINI_API_KEY}`;

export default function VoiceAssistant() {
  const { assistant, setListening, setAssistantResponse, addItem, removeItem, items } = useCartStore();
  const navigate = useNavigate();
  const recognitionRef = useRef<any>(null);
  const [showTranscript, setShowTranscript] = useState(false);

  useEffect(() => {
    // Initialize Web Speech API
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (SpeechRecognition) {
      recognitionRef.current = new SpeechRecognition();
      recognitionRef.current.continuous = false;
      recognitionRef.current.interimResults = false;
      recognitionRef.current.lang = 'en-US';

      recognitionRef.current.onresult = (event: any) => {
        const transcript = event.results[0][0].transcript;
        processCommand(transcript);
      };

      recognitionRef.current.onend = () => {
        setListening(false);
      };

      recognitionRef.current.onerror = (event: any) => {
        console.error('Speech recognition error:', event.error);
        setListening(false);
      };
    }
  }, []);

  const toggleListening = () => {
    if (assistant.isListening) {
      recognitionRef.current?.stop();
    } else {
      setShowTranscript(true);
      setAssistantResponse(null);
      setListening(true);
      recognitionRef.current?.start();
    }
  };

  const processCommand = async (transcript: string) => {
    setAssistantResponse('Analyzing command...');
    
    // Store transcript locally for display
    useCartStore.getState().setTranscript(transcript);

    const productList = PRODUCTS.map(p => p.name).join(', ');
    
    const prompt = `
      You are an AI assistant for "Voix Nova", a premium e-commerce site.
      User said: "${transcript}"
      
      Available Products: [${productList}]
      Available Pages: home, electronics, apparel, accessories, cart, checkout, tracking
      
      Categorize the user's intent and return ONLY a JSON object with this schema:
      {
        "intent": "NAVIGATE" | "ADD_TO_CART" | "REMOVE_FROM_CART" | "PROCEED" | "UNKNOWN",
        "target": "page_name" | "product_name",
        "feedback": "A short, friendly confirmation message"
      }
      
      Examples:
      - "Go to electronics" -> {"intent": "NAVIGATE", "target": "electronics", "feedback": "Navigating to Electronics."}
      - "Add v-neck to cart" -> {"intent": "ADD_TO_CART", "target": "Essential Cotton V-Neck", "feedback": "Added the v-neck to your cart."}
      - "Take me to checkout" -> {"intent": "NAVIGATE", "target": "checkout", "feedback": "Let's get you checked out."}
    `;

    try {
      const response = await fetch(GEMINI_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }]
        })
      });

      const data = await response.json();
      const rawText = data.candidates?.[0]?.content?.parts?.[0]?.text || '{}';
      const cleanJson = rawText.replace(/```json/g, '').replace(/```/g, '').trim();
      const result = JSON.parse(cleanJson);

      executeIntent(result, transcript);
    } catch (error) {
      console.error('Gemini Error:', error);
      setAssistantResponse("Sorry, I couldn't process that. Please try again.");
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
        const product = PRODUCTS.find((p: any) => p.name.toLowerCase().includes(target.toLowerCase()));
        if (product) {
          addItem(product, (product as any).sizes?.[0]);
        }
        break;

      case 'REMOVE_FROM_CART':
        const cartItem = items.find((i: any) => i.product.name.toLowerCase().includes(target.toLowerCase()));
        if (cartItem) {
          removeItem(cartItem.product.id, cartItem.selectedSize);
        }
        break;

      case 'PROCEED':
        if (window.location.pathname === '/cart') navigate('/checkout');
        break;
      
      default:
        // Do nothing or generic feedback
        break;
    }

    setAssistantResponse(feedback || `Processed: ${originalTranscript}`);
  };

  if (!showTranscript && !assistant.isListening) {
     return (
       <button 
         onClick={toggleListening}
         className="fixed bottom-8 right-8 w-16 h-16 bg-gray-900 text-white rounded-full shadow-2xl flex items-center justify-center hover:scale-110 active:scale-95 transition-all z-50 group overflow-hidden"
       >
         <div className="absolute inset-0 bg-indigo-600 opacity-0 group-hover:opacity-100 transition-opacity"></div>
         <Mic className="w-7 h-7 relative z-10" />
       </button>
     );
  }

  return (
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
  );
}
