import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AlertCircle, Loader, MessageSquare, Mic, Sparkles, X } from 'lucide-react';
import { useCartStore } from './store';
import { assistantService } from './services/assistantService';
import { commerceService } from './services/commerceService';
import { authService } from './services/authService';
import { sessionService } from './services/sessionService';
import { searchProductsWithAssistant } from './services/shoppingAssistantService';
import { searchProducts } from './services/productService';

export default function VoiceAssistant() {
  const {
    assistant,
    setListening,
    setAssistantResponse,
    setAssistantShoppingResults,
    addItem,
    removeItem,
    items,
    products,
    setProducts,
    login,
    setSessionId,
    voiceAuth,
    startVoiceSignIn,
    setVoiceAuthPendingEmail,
    confirmVoiceAuthEmail,
    retryVoiceAuthEmail,
    setVoiceAuthPendingPassword,
    confirmVoiceAuthPassword,
    retryVoiceAuthPassword,
    resetVoiceAuth,
  } = useCartStore();
  const navigate = useNavigate();
  const recognitionRef = useRef<any>(null);
  const audioRef = useRef<HTMLAudioElement>(null);
  const [showTranscript, setShowTranscript] = useState(false);
  const [isPlayingAudio, setIsPlayingAudio] = useState(false);
  const [currentTurnId, setCurrentTurnId] = useState<string | null>(null);
  const [isProcessing, setIsProcessing] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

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

  const isProductDiscoveryRequest = (transcript: string) => {
    const normalized = transcript.trim().toLowerCase();
    return /\b(list|show|find|search|browse|display|looking for|look for|recommend|suggest|need|want|shop|buy)\b/.test(normalized)
      && /\b(product|products|item|items|headphone|headphones|earbuds|speaker|keyboard|mouse|charger|stand|cable|electronics|accessories|shoe|shoes|sneaker|sneakers|shirt|shirts|watch|watches|sunglasses|glasses|fashion|apparel|clothing)\b/.test(normalized);
  };

  const getAuthNavigationTarget = (transcript: string): '/login' | '/login?mode=signup' | null => {
    const normalized = transcript.trim().toLowerCase();

    if (/\b(sign\s*up|signup|register|create (?:an )?account)\b/.test(normalized)) {
      return '/login?mode=signup';
    }

    if (/\b(log\s*in|login|sign\s*in|signin)\b/.test(normalized)) {
      return '/login';
    }

    return null;
  };

  const getDirectNavigationTarget = (transcript: string): string | null => {
    const normalized = transcript.trim().toLowerCase();

    if (/\b(cart|basket|bag)\b/.test(normalized)) {
      return '/cart';
    }

    if (/\b(checkout|check out|payment|pay now)\b/.test(normalized)) {
      return '/checkout';
    }

    if (/\b(track(?:ing)?|order status|where is my order)\b/.test(normalized)) {
      return '/tracking';
    }

    if (/\b(home|home page|homepage|main page|landing page)\b/.test(normalized)) {
      return '/';
    }

    const categoryTarget = Object.entries(categoryAliases).find(([, aliases]) =>
      aliases.some((alias) => normalized.includes(alias))
    )?.[0];

    if (categoryTarget) {
      return `/category/${categoryTarget}`;
    }

    return null;
  };

  const isAffirmative = (transcript: string) =>
    /\b(yes|yeah|yep|correct|right|confirm|confirmed|that'?s right|looks good|go ahead|continue)\b/i.test(transcript.trim());

  const isNegative = (transcript: string) =>
    /\b(no|nope|nah|incorrect|wrong|change|retry|start over|not correct)\b/i.test(transcript.trim());

  const normalizeSpokenEmail = (transcript: string) => {
    const tokenMap: Record<string, string> = {
      at: '@',
      '@': '@',
      dot: '.',
      period: '.',
      point: '.',
      underscore: '_',
      dash: '-',
      hyphen: '-',
      minus: '-',
      plus: '+',
    };

    const joinPairs: Record<string, string> = {
      'g mail': 'gmail',
      'google mail': 'gmail',
      'out look': 'outlook',
      'hot mail': 'hotmail',
      'yahoo mail': 'yahoomail',
      'i cloud': 'icloud',
      'pro ton': 'proton',
      'pro tonmail': 'protonmail',
    };

    const joinTriples: Record<string, string> = {
      'g mail com': 'gmailcom',
      'out look com': 'outlookcom',
      'hot mail com': 'hotmailcom',
      'i cloud com': 'icloudcom',
    };

    const normalized = transcript
      .trim()
      .toLowerCase()
      .replace(/[,:;]/g, ' ')
      .replace(/\s+at the rate\s+/g, ' at ')
      .replace(/\s+/g, ' ');

    const rawTokens = normalized.split(' ').filter(Boolean);
    const collapsedTokens: string[] = [];

    for (let index = 0; index < rawTokens.length; index += 1) {
      const triple = rawTokens.slice(index, index + 3).join(' ');
      if (joinTriples[triple]) {
        collapsedTokens.push(joinTriples[triple]);
        index += 2;
        continue;
      }

      const pair = rawTokens.slice(index, index + 2).join(' ');
      if (joinPairs[pair]) {
        collapsedTokens.push(joinPairs[pair]);
        index += 1;
        continue;
      }

      collapsedTokens.push(rawTokens[index]);
    }

    const tokens = collapsedTokens.flatMap((token) => {
      if (token === 'gmailcom') return ['gmail', 'com'];
      if (token === 'outlookcom') return ['outlook', 'com'];
      if (token === 'hotmailcom') return ['hotmail', 'com'];
      if (token === 'icloudcom') return ['icloud', 'com'];
      return [token];
    });
    let result = '';

    for (let index = 0; index < tokens.length; index += 1) {
      const token = tokens[index];

      if (tokenMap[token]) {
        result += tokenMap[token];
        continue;
      }

      if (
        token === 'co'
        && (tokens[index + 1] === 'in' || tokens[index + 1] === 'uk' || tokens[index + 1] === 'jp')
      ) {
        result += `.co.${tokens[index + 1]}`;
        index += 1;
        continue;
      }

      if (token === 'com' || token === 'org' || token === 'net' || token === 'edu' || token === 'gov') {
        if (!result.endsWith('.')) {
          result += '.';
        }
        result += token;
        continue;
      }

      if (token === 'in' || token === 'uk' || token === 'jp' || token === 'io' || token === 'ai') {
        if (!result.endsWith('.')) {
          result += '.';
        }
        result += token;
        continue;
      }

      if (/^[a-z0-9]$/.test(token)) {
        result += token;
        continue;
      }

      result += token.replace(/[^a-z0-9@._+-]/g, '');
    }

    return result;
  };

  const formatEmailForSpeech = (email: string) =>
    email
      .replace(/@/g, ' at ')
      .replace(/\./g, ' dot ')
      .replace(/_/g, ' underscore ')
      .replace(/-/g, ' dash ')
      .replace(/\+/g, ' plus ');

  const normalizeSpokenPassword = (transcript: string) => {
    const tokenMap: Record<string, string> = {
      zero: '0',
      one: '1',
      two: '2',
      three: '3',
      four: '4',
      five: '5',
      six: '6',
      seven: '7',
      eight: '8',
      nine: '9',
      ten: '10',
      exclamation: '!',
      'exclamation mark': '!',
      at: '@',
      hash: '#',
      hashtag: '#',
      pound: '#',
      dollar: '$',
      percent: '%',
      caret: '^',
      ampersand: '&',
      star: '*',
      asterisk: '*',
      underscore: '_',
      dash: '-',
      hyphen: '-',
      minus: '-',
      plus: '+',
      equals: '=',
      question: '?',
      'question mark': '?',
      dot: '.',
      period: '.',
      comma: ',',
      slash: '/',
      'forward slash': '/',
      'back slash': '\\',
      colon: ':',
      semicolon: ';',
      quote: "'",
      'single quote': "'",
      apostrophe: "'",
      'double quote': '"',
      space: ' ',
      'open bracket': '[',
      'close bracket': ']',
      'open parenthesis': '(',
      'close parenthesis': ')',
      'open brace': '{',
      'close brace': '}',
      less: '<',
      greater: '>',
      tilde: '~',
      backtick: '`',
      pipe: '|',
    };

    const raw = transcript
      .trim()
      .replace(/[,:;]/g, ' $& ')
      .replace(/\s+/g, ' ')
      .toLowerCase();

    const baseTokens = raw.split(' ').filter(Boolean);
    const tokens: string[] = [];

    for (let index = 0; index < baseTokens.length; index += 1) {
      const triple = baseTokens.slice(index, index + 3).join(' ');
      if (triple === 'capital letter') {
        tokens.push('capital_letter');
        index += 1;
        continue;
      }

      const pair = baseTokens.slice(index, index + 2).join(' ');
      if (pair === 'capital letter') {
        tokens.push('capital_letter');
        index += 1;
        continue;
      }
      if (pair === 'upper case' || pair === 'uppercase') {
        tokens.push('uppercase');
        index += 1;
        continue;
      }
      if (pair === 'lower case' || pair === 'lowercase') {
        tokens.push('lowercase');
        index += 1;
        continue;
      }
      if (pair === 'exclamation mark' || pair === 'question mark' || pair === 'forward slash' || pair === 'back slash'
        || pair === 'single quote' || pair === 'double quote' || pair === 'open bracket' || pair === 'close bracket'
        || pair === 'open parenthesis' || pair === 'close parenthesis' || pair === 'open brace' || pair === 'close brace') {
        tokens.push(pair);
        index += 1;
        continue;
      }

      tokens.push(baseTokens[index]);
    }

    let result = '';
    let uppercaseNext = false;
    let lowercaseNext = false;

    for (const token of tokens) {
      if (token === 'capital' || token === 'uppercase' || token === 'capital_letter') {
        uppercaseNext = true;
        lowercaseNext = false;
        continue;
      }

      if (token === 'lowercase') {
        lowercaseNext = true;
        uppercaseNext = false;
        continue;
      }

      let value = '';

      if (tokenMap[token]) {
        value = tokenMap[token];
      } else if (/^[a-z]$/.test(token)) {
        value = token;
      } else if (/^\d+$/.test(token)) {
        value = token;
      } else {
        value = token.replace(/\s+/g, '');
      }

      if (value.length === 1 && /[a-z]/.test(value)) {
        if (uppercaseNext) {
          value = value.toUpperCase();
        } else if (lowercaseNext) {
          value = value.toLowerCase();
        }
      }

      uppercaseNext = false;
      lowercaseNext = false;
      result += value;
    }

    return result;
  };

  const getPasswordSummary = (password: string) => {
    const count = password.length;
    const uppercase = (password.match(/[A-Z]/g) || []).length;
    const lowercase = (password.match(/[a-z]/g) || []).length;
    const digits = (password.match(/[0-9]/g) || []).length;
    const symbols = (password.match(/[^A-Za-z0-9]/g) || []).length;
    const pieces = [
      count === 1 ? '1 character' : `${count} characters`,
      uppercase ? `${uppercase} uppercase` : null,
      lowercase ? `${lowercase} lowercase` : null,
      digits ? `${digits} numbers` : null,
      symbols ? `${symbols} symbols` : null,
    ].filter(Boolean);

    return pieces.join(', ');
  };

  const completeVoiceLogin = async (email: string, password: string) => {
    const response = await authService.login(email, password);
    const claims = authService.parseJwt(response.access_token);
    if (!claims) {
      throw new Error('Received an invalid login token from the server');
    }

    login(response.access_token, {
      userId: claims.user_id,
      tenantId: claims.tenant_id,
      email: claims.email,
      roles: claims.roles || [],
    });

    try {
      const session = await sessionService.createSession(claims.tenant_id, claims.user_id);
      setSessionId(session.session_id);
    } catch (sessionErr: any) {
      const errorMsg = sessionErr?.message || String(sessionErr);
      setAssistantResponse(`Signed in, but session setup failed: ${errorMsg}. Voice features may be limited.`);
      resetVoiceAuth();
      navigate('/');
      return;
    }

    setAssistantResponse(`Signed in successfully. Welcome back, ${claims.email}.`);
    resetVoiceAuth();
    navigate('/');
  };

  const handleVoiceSignInStep = async (transcript: string): Promise<boolean> => {
    if (voiceAuth.mode !== 'signin') {
      return false;
    }

    switch (voiceAuth.step) {
      case 'awaiting_email': {
        const normalizedEmail = normalizeSpokenEmail(transcript);
        if (!normalizedEmail.includes('@') || !normalizedEmail.includes('.')) {
          setAssistantResponse('I did not catch a valid email. Please say your email address again.');
          return true;
        }

        setVoiceAuthPendingEmail(normalizedEmail);
        setAssistantResponse(`I heard ${formatEmailForSpeech(normalizedEmail)}. Is that correct?`);
        return true;
      }

      case 'confirming_email':
        if (isAffirmative(transcript)) {
          confirmVoiceAuthEmail();
          setAssistantResponse('Great. Now say your password.');
          return true;
        }

        if (isNegative(transcript)) {
          retryVoiceAuthEmail();
          setAssistantResponse('Okay. Please say your email address again.');
          return true;
        }

        setAssistantResponse('Please say yes to confirm your email, or no to try again.');
        return true;

      case 'awaiting_password': {
        const normalizedPassword = normalizeSpokenPassword(transcript);
        if (normalizedPassword.length < 8) {
          setAssistantResponse('I heard a password shorter than 8 characters. Please say your password again.');
          return true;
        }

        setVoiceAuthPendingPassword(normalizedPassword);
        setAssistantResponse(`I heard a password with ${getPasswordSummary(normalizedPassword)}. Is that correct?`);
        return true;
      }

      case 'confirming_password':
        if (isAffirmative(transcript)) {
          const email = voiceAuth.email;
          const password = voiceAuth.pendingPassword;
          confirmVoiceAuthPassword();
          setAssistantResponse('Signing you in...');

          try {
            await completeVoiceLogin(email, password);
          } catch (error: any) {
            const errorMsg = error?.message || 'Unable to sign in.';
            setAssistantResponse(`${errorMsg} Say login to try again.`);
            resetVoiceAuth();
          }
          return true;
        }

        if (isNegative(transcript)) {
          retryVoiceAuthPassword();
          setAssistantResponse('Okay. Please say your password again.');
          return true;
        }

        setAssistantResponse('Please say yes to confirm your password, or no to try again.');
        return true;

      case 'submitting':
        setAssistantResponse('I am still signing you in.');
        return true;

      default:
        return false;
    }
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
      .filter(([key, aliases]) => normalizedQuery.includes(key) || aliases.some((alias) => normalizedQuery.includes(alias)))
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

      return searchTerms.some((term) => haystack.includes(term));
    });
  };

  const matchesParsedFilters = (product: any, parsedFilters: ReturnType<typeof parseFilters>) => {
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
  };

  const showProductDiscoveryResults = async (transcript: string, parsedFilters = parseFilters(transcript)) => {
    try {
      const assistantResult = await searchProductsWithAssistant(transcript, 4);
      const filteredAssistantProducts = assistantResult.products.filter((product) => matchesParsedFilters(product, parsedFilters));

      if (filteredAssistantProducts.length > 0) {
        setAssistantShoppingResults(assistantResult.query, filteredAssistantProducts);
        setAssistantResponse(assistantResult.assistantResponse);
        setProducts(
          [
            ...filteredAssistantProducts,
            ...useCartStore.getState().products,
          ].filter((product, index, allProducts) => allProducts.findIndex((candidate) => candidate.id === product.id) === index),
        );
        speakAssistantText(assistantResult.assistantResponse);
        navigate('/assistant-shopping');
        return true;
      }
    } catch (error) {
      console.warn('Assistant product discovery failed, falling back to catalog search:', error);
    }

    const fallbackQuery = parsedFilters.q || transcript;
    const searchedProducts = await searchProducts({
      query: fallbackQuery,
      category: parsedFilters.category,
      minPrice: parsedFilters.minPrice,
      maxPrice: parsedFilters.maxPrice,
      stock: parsedFilters.stock,
    });
    const filteredProducts = searchedProducts.filter((product) => matchesParsedFilters(product, parsedFilters));

    if (filteredProducts.length > 0) {
      setAssistantShoppingResults(fallbackQuery, filteredProducts);
      setProducts(
        [
          ...filteredProducts,
          ...useCartStore.getState().products,
        ].filter((product, index, allProducts) => allProducts.findIndex((candidate) => candidate.id === product.id) === index),
      );
      setAssistantResponse(`I found ${filteredProducts.length} matching product${filteredProducts.length === 1 ? '' : 's'} for you.`);
      navigate('/assistant-shopping');
      return true;
    }

    if (parsedFilters.category) {
      navigateToFilteredResults([], parsedFilters, parsedFilters.category);
      setAssistantResponse(`Showing ${parsedFilters.category} products.`);
      return true;
    }

    return false;
  };

  useEffect(() => {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRecognition) {
      setAssistantResponse('Speech Recognition not supported. Please use Chrome, Edge, or Safari.');
      return;
    }

    recognitionRef.current = new SpeechRecognition();
    recognitionRef.current.continuous = false;
    recognitionRef.current.interimResults = false;
    recognitionRef.current.lang = 'en-US';

    recognitionRef.current.onstart = () => {
      if (isPlayingAudio) {
        handleBargein();
      }
    };

    recognitionRef.current.onresult = (event: any) => {
      if (event.results && event.results.length > 0) {
        const transcript = event.results[event.results.length - 1][0].transcript;
        processCommand(transcript);
      }
    };

    recognitionRef.current.onend = () => {
      setListening(false);
    };

    recognitionRef.current.onerror = (event: any) => {
      console.error('Speech Recognition Error:', event.error);
      setAssistantResponse(`Microphone Error: ${getErrorMessage(event.error)}`);
      setListening(false);
    };

    // Cleanup on unmount
    return () => {
      if (recognitionRef.current) {
        try {
          recognitionRef.current.abort();
        } catch (e) {
          // Ignore errors on cleanup
        }
      }
    };
  }, []);

  React.useEffect(() => {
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
      'service-not-allowed': 'Speech Recognition service is not allowed. Check your browser permissions.',
      'bad-grammar': 'Speech recognition grammar error. Please try again.',
      'network-error': 'Network error. Check your internet connection.',
    };
    return errorMap[error] || `Microphone Error: ${error}`;
  };

  const requestMicrophonePermission = async (): Promise<boolean> => {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      // Store the stream reference for later use if needed
      stream.getTracks().forEach((track) => track.stop());
      return true;
    } catch (error: any) {
      console.error('Microphone Permission Error:', error);
      if (error.name === 'NotAllowedError') {
        setAssistantResponse('Microphone permission denied. Please enable it in browser settings and reload the page.');
      } else if (error.name === 'NotFoundError') {
        setAssistantResponse('No microphone found on your device. Please connect a microphone and try again.');
      } else if (error.name === 'SecurityError') {
        setAssistantResponse('Microphone access requires a secure context (HTTPS). Please use a secure connection.');
      } else if (error.name === 'TypeError') {
        setAssistantResponse('Microphone API not available. Please use a supported browser (Chrome, Edge, Firefox, Safari).');
      } else {
        setAssistantResponse(`Unable to access microphone: ${error.message}`);
      }
      return false;
    }
  };

  const handleBargein = () => {
    window.speechSynthesis?.cancel();

    if (isPlayingAudio && audioRef.current) {
      audioRef.current.pause();
      audioRef.current.currentTime = 0;
      setIsPlayingAudio(false);

      if (currentTurnId) {
        const activeSessionId = getActiveSessionId();
        if (activeSessionId) {
          assistantService.registerInterruption(activeSessionId, currentTurnId).catch(() => undefined);
        }
      }
    }
  };

  const speakAssistantText = (text: string) => {
    if (!('speechSynthesis' in window) || !text.trim()) {
      return;
    }

    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.rate = 1;
    utterance.pitch = 1.02;
    utterance.onstart = () => useCartStore.getState().setSpeaking(true);
    utterance.onend = () => useCartStore.getState().setSpeaking(false);
    utterance.onerror = () => useCartStore.getState().setSpeaking(false);
    window.speechSynthesis.speak(utterance);
  };

  const toggleListening = async () => {
    if (assistant.isListening) {
      recognitionRef.current?.stop();
      return;
    }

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
    setErrorMessage(null);
    setListening(true);

    try {
      recognitionRef.current.start();
    } catch (error: any) {
      setAssistantResponse(`Failed to start microphone: ${error.message}`);
      setListening(false);
    }
  };

  const processCommand = async (transcript: string) => {
    setAssistantResponse('Sending request...');
    setErrorMessage(null);
    setIsProcessing(true);
    useCartStore.getState().setTranscript(transcript);

    try {
      if (await handleVoiceSignInStep(transcript)) {
        return;
      }

      const authNavigationTarget = getAuthNavigationTarget(transcript);
      const isAuthenticated = useCartStore.getState().isAuthenticated;
      if (authNavigationTarget === '/login' && !isAuthenticated) {
        startVoiceSignIn();
        setAssistantResponse('Opening sign in. Please say your email address.');
        navigate('/login');
        return;
      }

      if (authNavigationTarget === '/login?mode=signup' && !isAuthenticated) {
        setAssistantResponse('Opening sign up...');
        navigate(authNavigationTarget);
        return;
      }

      const directNavigationTarget = getDirectNavigationTarget(transcript);
      if (directNavigationTarget) {
        if (directNavigationTarget === '/cart') {
          setAssistantResponse('Opening your cart.');
        } else if (directNavigationTarget === '/checkout') {
          setAssistantResponse('Taking you to checkout.');
        } else if (directNavigationTarget === '/tracking') {
          setAssistantResponse('Opening order tracking.');
        } else if (directNavigationTarget === '/') {
          setAssistantResponse('Taking you home.');
        } else {
          const pageName = directNavigationTarget.split('/').pop()?.replace(/-/g, ' ') || 'that section';
          setAssistantResponse(`Opening ${pageName}.`);
        }
        navigate(directNavigationTarget);
        return;
      }

      if (isProductDiscoveryRequest(transcript)) {
        setAssistantResponse('Finding the best matches for you...');
        const handled = await showProductDiscoveryResults(transcript);
        if (!handled) {
          setAssistantResponse(`I couldn't find a product match for "${transcript}". Please try another product name.`);
        }
        return;
      }

      const activeSessionId = await assistantService.ensureSession();
      const completionEvent = await assistantService.processTurnAsync(
        transcript,
        activeSessionId,
        () => setAssistantResponse('Processing your request...'),
      );

      const turnId = completionEvent.streamEvent.turn_id;
      setCurrentTurnId(turnId);

      if (completionEvent.event === 'completed') {
        playAudioResponse(turnId).catch(() => undefined);
        executeIntent({
          intent: completionEvent.completionData?.intent,
          action: completionEvent.completionData?.action,
          feedback: completionEvent.streamEvent.message,
        }, transcript);
      } else {
        const errorMsg = `${completionEvent.failureData?.failureReason}: ${completionEvent.failureData?.errorMessage}`;
        setAssistantResponse(`Error: ${errorMsg}`);
        setErrorMessage(errorMsg);
      }
    } catch (error: any) {
      const errorMsg = error.message || "Sorry, I couldn't process that. Please try again.";
    setAssistantResponse(errorMsg);
    setErrorMessage(errorMsg);
  } finally {
    setIsProcessing(false);
  }
  };

  const playAudioResponse = async (turnId: string): Promise<void> => {
    const audioUrl = await assistantService.getAudioUrl(turnId);
    if (!audioRef.current) {
      return;
    }

    audioRef.current.src = audioUrl;
    return new Promise((resolve, reject) => {
      const onEnded = () => {
        cleanup();
        resolve();
      };
      const onError = (error: any) => {
        cleanup();
        reject(error);
      };
      const cleanup = () => {
        audioRef.current?.removeEventListener('ended', onEnded);
        audioRef.current?.removeEventListener('error', onError);
      };

      audioRef.current?.addEventListener('ended', onEnded);
      audioRef.current?.addEventListener('error', onError);
      audioRef.current?.play().catch(onError);
    });
  };

  const navigateToFilteredResults = (matchingProducts: any[], parsedFilters: ReturnType<typeof parseFilters>, target: unknown) => {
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

    if (matchingProducts.length === 1) {
      navigate(`/product/${matchingProducts[0].id}`);
      return;
    }

    navigate(`/category/${categoryTarget}${params.toString() ? `?${params.toString()}` : ''}`);
  };

  const executeIntent = async (result: any, originalTranscript: string) => {
    const { intent, action, feedback } = result;
    const parsedFilters = parseFilters(originalTranscript);
    const matchingProducts = findMatchingProducts(originalTranscript).filter((product: any) => matchesParsedFilters(product, parsedFilters));
    const isFilterRequest = /show|find|search|looking|browse|list|display|under|below|above|over|between|available|stock/i.test(originalTranscript);
    const normalizedIntent = typeof intent === 'string' ? intent.trim().toUpperCase() : '';
    const normalizedAction = typeof action === 'string' ? action.trim().toUpperCase() : '';
    const normalizedActionTarget = typeof action === 'string' ? action.trim().toLowerCase() : '';
    const routeKey = normalizedAction || normalizedIntent;

    switch (routeKey) {
      case 'NAVIGATE':
        if (isFilterRequest) {
          navigateToFilteredResults(matchingProducts, parsedFilters, action);
          break;
        }

        if (['home', 'main', 'homepage', 'landing'].includes(normalizedActionTarget)) {
          navigate('/');
        } else if (['cart', 'cart_view', 'view_cart', 'cartview'].includes(normalizedActionTarget)) {
          navigate('/cart');
        } else if (['checkout', 'payment'].includes(normalizedActionTarget)) {
          navigate('/checkout');
        } else if (['tracking', 'order_tracking', 'track_order'].includes(normalizedActionTarget)) {
          navigate('/tracking');
        } else if (action) {
          navigate(`/category/${action}`);
        }
        break;

      case 'VIEW_CART':
      case 'CART_VIEW':
        navigate('/cart');
        break;

      case 'CHECKOUT':
      case 'INITIATE_CHECKOUT':
        navigate('/checkout');
        break;

      case 'CATALOG_SEARCH':
      case 'SEARCH':
      case 'PRODUCT_SEARCH':
        if (!(await showProductDiscoveryResults(originalTranscript, parsedFilters)) && (matchingProducts.length > 0 || parsedFilters.category)) {
          navigateToFilteredResults(matchingProducts, parsedFilters, action);
        }
        break;

      case 'ADD_TO_CART': {
        const product = products.find((p: any) => p.name.toLowerCase().includes(String(action || '').toLowerCase()));
        if (product) {
          addItem(product, (product as any).sizes?.[0]);
          commerceService.addToCart(product.id, 1).catch(() => undefined);
        }
        break;
      }

      case 'CART_ADD': {
        const product = matchingProducts[0]
          || products.find((p: any) => p.name.toLowerCase().includes(originalTranscript.toLowerCase()));
        if (product) {
          addItem(product, (product as any).sizes?.[0]);
          commerceService.addToCart(product.id, 1).catch(() => undefined);
          setAssistantResponse(feedback || `Added ${product.name} to your cart.`);
          return;
        }
        break;
      }

      case 'REMOVE_FROM_CART': {
        const cartItem = items.find((item: any) => item.product.name.toLowerCase().includes(String(action || '').toLowerCase()));
        if (cartItem) {
          removeItem(cartItem.product.id, cartItem.selectedSize);
          commerceService.removeFromCart(cartItem.product.id).catch(() => undefined);
        }
        break;
      }

      case 'CART_REMOVE': {
        const cartItem = items.find((item: any) => item.product.name.toLowerCase().includes(originalTranscript.toLowerCase()));
        if (cartItem) {
          removeItem(cartItem.product.id, cartItem.selectedSize);
          commerceService.removeFromCart(cartItem.product.id).catch(() => undefined);
          setAssistantResponse(feedback || `Removed ${cartItem.product.name} from your cart.`);
          return;
        }
        break;
      }

      case 'PROCEED':
        if (window.location.pathname === '/cart') {
          navigate('/checkout');
        }
        break;

      default:
        if ((normalizedActionTarget === 'catalog_search' || normalizedIntent === 'PRODUCT_SEARCH' || normalizedIntent === 'UNSUPPORTED') && (matchingProducts.length > 0 || parsedFilters.category)) {
          navigateToFilteredResults(matchingProducts, parsedFilters, action);
        }
        break;
    }

    if (matchingProducts.length > 0 && isFilterRequest) {
      const productNames = matchingProducts.slice(0, 3).map((product: any) => product.name).join(', ');
      const extraCount = matchingProducts.length > 3 ? ` and ${matchingProducts.length - 3} more` : '';
      setAssistantResponse(feedback || `Showing available products: ${productNames}${extraCount}.`);
      return;
    }

    if (normalizedActionTarget === 'catalog_search' && parsedFilters.category) {
      setAssistantResponse(feedback || `Showing ${parsedFilters.category} products.`);
      return;
    }

    setAssistantResponse(feedback || `Processed: ${originalTranscript}`);
  };

  const handleRetry = () => {
    const transcript = useCartStore.getState().assistant.transcript;
    if (transcript) {
      processCommand(transcript);
    }
  };

  if (!showTranscript && !assistant.isListening) {
    return (
      <>
        <audio ref={audioRef} className="hidden" crossOrigin="anonymous" />
        <button
          onClick={toggleListening}
          className="fixed bottom-8 right-8 w-16 h-16 bg-gray-900 text-white rounded-full shadow-2xl flex items-center justify-center hover:scale-110 active:scale-95 transition-all z-50 group overflow-hidden"
        >
          <div className="absolute inset-0 bg-indigo-600 opacity-0 group-hover:opacity-100 transition-opacity" />
          <Mic className="w-7 h-7 relative z-10" />
        </button>
      </>
    );
  }

  return (
    <>
      <audio ref={audioRef} className="hidden" crossOrigin="anonymous" />
      <div className="fixed bottom-8 right-8 z-50 flex flex-col items-end gap-4 animate-in fade-in slide-in-from-bottom-4 duration-300">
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
                  <div className="absolute inset-0 bg-indigo-500 rounded-full animate-ping opacity-20" />
                  <div className="w-12 h-12 bg-indigo-600 rounded-full flex items-center justify-center relative">
                    <Mic className="w-5 h-5 text-white" />
                  </div>
                </div>
                <p className="text-sm font-medium text-gray-500 italic">Listening to you...</p>
              </div>
            ) : isProcessing ? (
              <div className="flex flex-col items-center gap-4 py-4">
                <div className="w-12 h-12 bg-indigo-600 rounded-full flex items-center justify-center animate-pulse">
                  <Loader className="w-5 h-5 text-white animate-spin" />
                </div>
                <p className="text-sm font-medium text-gray-500 italic">Processing your request...</p>
              </div>
            ) : errorMessage ? (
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
                  <p className="text-sm text-red-900 font-medium">{errorMessage}</p>
                </div>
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
                    <p className="text-sm text-indigo-900 font-bold">{assistant.response}</p>
                  </div>
                )}
              </div>
            )}
          </div>

          <div className="flex gap-2 mt-6">
            {errorMessage ? (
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
            ) : !assistant.isListening && !isProcessing ? (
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
