import type { Product } from '../store';

const EXECUTION_API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8083/api/execution') as string;

const categoryImageMap: Record<string, string> = {
  electronics: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&q=80&w=800',
  fashion: 'https://images.unsplash.com/photo-1505857336902-78a63ab60908?auto=format&fit=crop&q=80&w=800',
  apparel: 'https://images.unsplash.com/photo-1505857336902-78a63ab60908?auto=format&fit=crop&q=80&w=800',
  accessories: 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&q=80&w=800',
  home: 'https://images.unsplash.com/photo-1556909114-f6e7ad7d3136?auto=format&fit=crop&q=80&w=800',
  beauty: 'https://images.unsplash.com/photo-1596462502278-af242a95ab23?auto=format&fit=crop&q=80&w=800',
  sports: 'https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&q=80&w=800',
  books: 'https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&q=80&w=800',
  stationery: 'https://images.unsplash.com/photo-1577720643272-265a57ca5b9f?auto=format&fit=crop&q=80&w=800',
};

function buildAuthHeaders(): HeadersInit {
  const token = localStorage.getItem('vnova_auth_token');
  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

function getImageUrlForCategory(category: string): string {
  const normalized = (category || 'electronics').toLowerCase();
  return categoryImageMap[normalized] || categoryImageMap.electronics;
}

export interface AssistantSearchProduct {
  id: string;
  name: string;
  category: string;
  price: number;
  currency: string;
  availability: string;
  stockQuantity: number;
  description: string;
}

export interface AssistantSearchResult {
  transcript: string;
  query: string;
  category: string | null;
  limit: number;
  totalMatches: number;
  products: AssistantSearchProduct[];
}

export interface AssistantSearchResponse {
  transcript: string;
  assistantResponse: string;
  toolInvoked: boolean;
  toolName: string;
  model: string;
  responseId: string;
  searchResult: AssistantSearchResult;
}

function mapAssistantProduct(product: AssistantSearchProduct): Product {
  return {
    id: product.id,
    name: product.name,
    price: product.price,
    image: getImageUrlForCategory(product.category),
    category: (product.category || 'electronics').toLowerCase(),
    categories: product.category ? [product.category.toLowerCase()] : [],
    description: product.description,
    availability: product.availability === 'IN_STOCK' || product.availability === 'LOW_STOCK',
    stockState: product.availability,
    stockQuantity: product.stockQuantity,
  };
}

export async function searchProductsWithAssistant(transcript: string, limit = 4): Promise<{
  assistantResponse: string;
  transcript: string;
  query: string;
  products: Product[];
}> {
  const response = await fetch(`${EXECUTION_API_BASE_URL}/products/assistant-search`, {
    method: 'POST',
    headers: buildAuthHeaders(),
    body: JSON.stringify({
      transcript,
      limit,
    }),
  });

  if (!response.ok) {
    const errorText = await response.text();
    throw new Error(errorText || `Assistant search failed with status ${response.status}`);
  }

  const data = (await response.json()) as AssistantSearchResponse;
  return {
    assistantResponse: data.assistantResponse,
    transcript: data.transcript,
    query: data.searchResult.query || transcript,
    products: data.searchResult.products.map(mapAssistantProduct),
  };
}
