import { create } from 'zustand'
import { authService } from './services/authService';

export interface Product {
  id: string;
  name: string;
  price: number;
  image: string;
  category: string;
  categories?: string[];
  description: string;
  availability?: boolean;
  stockState?: string;
  stockQuantity?: number;
  sizes?: string[];
}

export interface CartItem {
  product: Product;
  quantity: number;
  selectedSize?: string;
}

export interface AssistantState {
  isListening: boolean;
  isSpeaking: boolean;
  transcript: string;
  response: string | null;
  shoppingQuery: string | null;
  shoppingProducts: Product[];
}

export interface VoiceAuthState {
  mode: 'idle' | 'signin';
  step: 'idle' | 'awaiting_email' | 'confirming_email' | 'awaiting_password' | 'confirming_password' | 'submitting';
  email: string;
  password: string;
  pendingEmail: string;
  pendingPassword: string;
}

export interface PaymentState {
  step: 'shipping' | 'payment' | 'processing';
  cardName: string;
  cardNumber: string;
  expiry: string;
  cvv: string;
}

export interface User {
  userId: string;
  tenantId: string;
  email: string;
  roles: string[];
}

export interface AuthState {
  token: string | null;
  user: User | null;
  isAuthenticated: boolean;
  login: (token: string, user: User) => void;
  logout: () => void;
}

interface CartStore {
  items: CartItem[];
  addItem: (product: Product, selectedSize?: string) => void;
  removeItem: (productId: string, selectedSize?: string) => void;
  updateQuantity: (productId: string, quantity: number, selectedSize?: string) => void;
  clearCart: () => void;
  getCartTotal: () => number;
  
  // Products
  products: Product[];
  productsLoading: boolean;
  productsError: string | null;
  setProducts: (products: Product[]) => void;
  setProductsLoading: (loading: boolean) => void;
  setProductsError: (error: string | null) => void;
  
  // Voice Assistant
  assistant: AssistantState;
  setListening: (isListening: boolean) => void;
  setSpeaking: (isSpeaking: boolean) => void;
  setTranscript: (transcript: string) => void;
  setAssistantResponse: (response: string | null) => void;
  setAssistantShoppingResults: (query: string, products: Product[]) => void;
  clearAssistantShoppingResults: () => void;

  voiceAuth: VoiceAuthState;
  startVoiceSignIn: () => void;
  setVoiceAuthPendingEmail: (email: string) => void;
  confirmVoiceAuthEmail: () => void;
  retryVoiceAuthEmail: () => void;
  setVoiceAuthPendingPassword: (password: string) => void;
  confirmVoiceAuthPassword: () => void;
  retryVoiceAuthPassword: () => void;
  setVoiceAuthSubmitting: () => void;
  resetVoiceAuth: () => void;

  // Sessions
  sessionId: string | null;
  setSessionId: (id: string | null) => void;

  // Checkout process
  payment: PaymentState;
  updatePayment: (data: Partial<PaymentState>) => void;
  resetCheckout: () => void;
}

// Initial state from localStorage
const storedToken = localStorage.getItem('vnova_auth_token');
const storedUserStr = localStorage.getItem('vnova_auth_user');
const storedSessionId = localStorage.getItem('vnova_active_session_id');
let initialUser = null;
let initialToken: string | null = storedToken;

if (storedToken && authService.isTokenExpired(storedToken)) {
  localStorage.removeItem('vnova_auth_token');
  localStorage.removeItem('vnova_auth_user');
  initialToken = null;
}

if (storedUserStr && initialToken) {
  try {
    initialUser = JSON.parse(storedUserStr);
  } catch (e) {
    console.error('Failed to parse stored user', e);
  }
}

export const useCartStore = create<CartStore & AuthState>((set, get) => ({
  items: [],
  addItem: (product, selectedSize) => {
    set((state) => {
      const existingItemIndex = state.items.findIndex(
        (item) => item.product.id === product.id && item.selectedSize === selectedSize
      );

      if (existingItemIndex > -1) {
        const updatedItems = [...state.items];
        updatedItems[existingItemIndex].quantity += 1;
        return { items: updatedItems };
      }

      return { items: [...state.items, { product, quantity: 1, selectedSize }] };
    });
  },
  removeItem: (productId, selectedSize) => {
    set((state) => ({
      items: state.items.filter(
        (item) => !(item.product.id === productId && item.selectedSize === selectedSize)
      ),
    }));
  },
  updateQuantity: (productId, quantity, selectedSize) => {
    set((state) => ({
      items: state.items.map((item) =>
        item.product.id === productId && item.selectedSize === selectedSize
          ? { ...item, quantity }
          : item
      ),
    }));
  },
  clearCart: () => set({ items: [] }),
  getCartTotal: () => {
    return get().items.reduce((total, item) => total + item.product.price * item.quantity, 0);
  },

  // Products
  products: [],
  productsLoading: false,
  productsError: null,
  setProducts: (products) => set({ products }),
  setProductsLoading: (loading) => set({ productsLoading: loading }),
  setProductsError: (error) => set({ productsError: error }),

  // Assistant
  assistant: {
    isListening: false,
    isSpeaking: false,
    transcript: '',
    response: null,
    shoppingQuery: null,
    shoppingProducts: [],
  },
  setListening: (isListening) => set((state) => ({ assistant: { ...state.assistant, isListening } })),
  setSpeaking: (isSpeaking) => set((state) => ({ assistant: { ...state.assistant, isSpeaking } })),
  setTranscript: (transcript) => set((state) => ({ assistant: { ...state.assistant, transcript } })),
  setAssistantResponse: (response) => set((state) => ({ assistant: { ...state.assistant, response } })),
  setAssistantShoppingResults: (query, products) =>
    set((state) => ({
      assistant: {
        ...state.assistant,
        shoppingQuery: query,
        shoppingProducts: products,
      },
    })),
  clearAssistantShoppingResults: () =>
    set((state) => ({
      assistant: {
        ...state.assistant,
        shoppingQuery: null,
        shoppingProducts: [],
      },
    })),

  voiceAuth: {
    mode: 'idle',
    step: 'idle',
    email: '',
    password: '',
    pendingEmail: '',
    pendingPassword: '',
  },
  startVoiceSignIn: () => set({
    voiceAuth: {
      mode: 'signin',
      step: 'awaiting_email',
      email: '',
      password: '',
      pendingEmail: '',
      pendingPassword: '',
    },
  }),
  setVoiceAuthPendingEmail: (email) => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      pendingEmail: email,
      step: 'confirming_email',
    },
  })),
  confirmVoiceAuthEmail: () => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      email: state.voiceAuth.pendingEmail,
      pendingEmail: '',
      step: 'awaiting_password',
    },
  })),
  retryVoiceAuthEmail: () => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      pendingEmail: '',
      step: 'awaiting_email',
    },
  })),
  setVoiceAuthPendingPassword: (password) => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      pendingPassword: password,
      step: 'confirming_password',
    },
  })),
  confirmVoiceAuthPassword: () => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      password: state.voiceAuth.pendingPassword,
      pendingPassword: '',
      step: 'submitting',
    },
  })),
  retryVoiceAuthPassword: () => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      pendingPassword: '',
      step: 'awaiting_password',
    },
  })),
  setVoiceAuthSubmitting: () => set((state) => ({
    voiceAuth: {
      ...state.voiceAuth,
      step: 'submitting',
    },
  })),
  resetVoiceAuth: () => set({
    voiceAuth: {
      mode: 'idle',
      step: 'idle',
      email: '',
      password: '',
      pendingEmail: '',
      pendingPassword: '',
    },
  }),

  // Payment
  payment: {
    step: 'shipping',
    cardName: '',
    cardNumber: '',
    expiry: '',
    cvv: '',
  },
  updatePayment: (data) => set((state) => ({ payment: { ...state.payment, ...data } })),
  resetCheckout: () => set({ payment: { step: 'shipping', cardName: '', cardNumber: '', expiry: '', cvv: '' } }),
  // Sessions
  sessionId: storedSessionId,
  setSessionId: (sessionId) => {
    if (sessionId) localStorage.setItem('vnova_active_session_id', sessionId);
    else localStorage.removeItem('vnova_active_session_id');
    set({ sessionId });
  },

  // Auth
  token: initialToken,
  user: initialUser,
  isAuthenticated: !!initialToken,
  login: (token, user) => {
    localStorage.setItem('vnova_auth_token', token);
    localStorage.setItem('vnova_auth_user', JSON.stringify(user));
    set({ token, user, isAuthenticated: true });
  },
  logout: () => {
    localStorage.removeItem('vnova_auth_token');
    localStorage.removeItem('vnova_auth_user');
    localStorage.removeItem('vnova_active_session_id');
    set({ token: null, user: null, isAuthenticated: false, sessionId: null });
  },
}));
