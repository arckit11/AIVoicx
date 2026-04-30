import { useEffect, useState } from 'react';
import { Link, BrowserRouter, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { ShoppingBag, Search, User, Menu, Mic } from 'lucide-react';
import { useCartStore } from './store';
import { fetchProducts } from './services/productService';
import VoiceAssistant from './VoiceAssistant';
import type { FakeOrderModel, OrderStatus } from './types';

import Home from './Home';
import Category from './Category';
import ProductDetail from './ProductDetail';
import Cart from './Cart';
import Checkout from './Checkout';
import OrderConfirmation from './OrderConfirmation';
import Login from './Login';
import VoiceShoppingResults from './VoiceShoppingResults';

const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:3000';

const buildAuthHeaders = (): HeadersInit => {
  const token = localStorage.getItem('vnova_auth_token');
  return token ? { Authorization: `Bearer ${token}` } : {};
};

function Tracking() {
  const [orderQuery, setOrderQuery] = useState('');
  const [order, setOrder] = useState<FakeOrderModel | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [overrideStatus, setOverrideStatus] = useState<OrderStatus>('CREATED');
  const [overrideLoading, setOverrideLoading] = useState(false);

  const fetchOrder = async (queryId: string) => {
    setLoading(true);
    setError(null);
    setOrder(null);
    try {
      const res = await fetch(`${CORE_BASE_URL}/api/fake-orders/${queryId}`, {
        headers: buildAuthHeaders(),
      });
      if (!res.ok) {
        if (res.status === 404) {
          throw new Error('Order not found or invalid format.');
        }
        throw new Error('Failed to fetch order status.');
      }
      const data: FakeOrderModel = await res.json();
      setOrder(data);
    } catch (err: any) {
      setError(err.message || 'An error occurred.');
    } finally {
      setLoading(false);
    }
  };

  const handleOverride = async () => {
    if (!order) {
      return;
    }
    setOverrideLoading(true);
    setError(null);
    try {
      const res = await fetch(`${CORE_BASE_URL}/api/fake-orders/${order.orderId}/override`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...buildAuthHeaders() },
        body: JSON.stringify({ status: overrideStatus }),
      });
      if (!res.ok) {
        throw new Error('Failed to set override.');
      }
      await fetchOrder(order.orderId);
    } catch (err: any) {
      setError(err.message || 'Error setting override.');
    } finally {
      setOverrideLoading(false);
    }
  };

  const handleClearOverride = async () => {
    if (!order) {
      return;
    }
    setOverrideLoading(true);
    setError(null);
    try {
      const res = await fetch(`${CORE_BASE_URL}/api/fake-orders/${order.orderId}/override`, {
        method: 'DELETE',
        headers: buildAuthHeaders(),
      });
      if (!res.ok) {
        throw new Error('Failed to clear override.');
      }
      await fetchOrder(order.orderId);
    } catch (err: any) {
      setError(err.message || 'Error clearing override.');
    } finally {
      setOverrideLoading(false);
    }
  };

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (orderQuery.trim()) {
      fetchOrder(orderQuery.trim().toUpperCase());
    }
  };

  const allStatuses: OrderStatus[] = [
    'CREATED',
    'PAYMENT_PENDING',
    'PAYMENT_FAILED',
    'CONFIRMED',
    'SHIPPED',
    'OUT_FOR_DELIVERY',
    'DELIVERED',
    'CANCELLED',
  ];

  return (
    <div className="w-full animation-fade-in py-12 px-4 sm:px-8 max-w-7xl mx-auto">
      <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 mb-8 max-w-2xl mx-auto text-center">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">Track Your Order</h2>
        <p className="text-gray-500 mb-6">Enter your ORD-XXXX tracking number below.</p>
        <form onSubmit={handleSearch} className="flex gap-4">
          <input
            type="text"
            className="flex-1 rounded-xl border border-gray-300 shadow-sm focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500 sm:text-sm px-4 py-3"
            placeholder="e.g. ORD-12345"
            value={orderQuery}
            onChange={(e) => setOrderQuery(e.target.value)}
          />
          <button
            type="submit"
            className="inline-flex justify-center rounded-xl border border-transparent bg-indigo-600 py-3 px-8 text-base font-bold text-white shadow-sm hover:bg-indigo-700 transition-colors disabled:opacity-50"
            disabled={!orderQuery.trim() || loading}
          >
            {loading ? 'Searching...' : 'Search'}
          </button>
        </form>
        {error && <p className="text-red-500 text-sm mt-4 font-medium">{error}</p>}
      </div>

      {order && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
          <div className="bg-white p-8 rounded-2xl shadow-sm border border-gray-100">
            <h3 className="text-lg font-bold text-gray-900 mb-8">
              Status Timeline: <span className="font-mono text-indigo-600 ml-2">{order.orderId}</span>
            </h3>
            <div className="flow-root">
              <ul role="list" className="-mb-8">
                {order.timeline.map((event: any, eventIdx: number) => (
                  <li key={event.status}>
                    <div className="relative pb-8">
                      {eventIdx !== order.timeline.length - 1 ? (
                        <span className="absolute top-4 left-4 -ml-px h-full w-0.5 bg-gray-200" aria-hidden="true" />
                      ) : null}
                      <div className="relative flex space-x-3">
                        <div>
                          <span className="h-8 w-8 rounded-full bg-indigo-500 flex items-center justify-center ring-8 ring-white">
                            <div className="h-2.5 w-2.5 rounded-full bg-white" />
                          </span>
                        </div>
                        <div className="flex min-w-0 flex-1 justify-between space-x-4 pt-1.5 border border-transparent hover:border-gray-100 hover:bg-gray-50 p-2 rounded-lg transition-colors -m-2">
                          <div>
                            <p className="text-sm font-bold text-gray-900">{event.status.replace(/_/g, ' ')}</p>
                          </div>
                          <div className="whitespace-nowrap text-right text-sm text-gray-500 font-medium overflow-hidden text-clip ml-2">
                            <time dateTime={event.timestamp}>{new Date(event.timestamp).toLocaleString()}</time>
                          </div>
                        </div>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
            </div>
          </div>

          <div className="bg-white p-8 rounded-2xl shadow-xl border border-indigo-100 flex flex-col h-fit relative overflow-hidden">
            <div className="absolute top-0 left-0 w-full h-1 bg-indigo-500" />
            <h3 className="text-lg font-bold text-gray-900 mb-2">Simulated Testing Controls</h3>
            <p className="text-sm text-gray-500 mb-8 leading-relaxed">
              For developer verification: forcefully pin the backend deterministic state cache to a chosen payload response.
            </p>
            <div className="space-y-6">
              <div>
                <label className="block text-sm font-semibold text-gray-700 mb-2">Target Override State</label>
                <select
                  className="block w-full rounded-xl border-gray-300 py-3 px-4 text-sm font-medium focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 border bg-white shadow-sm"
                  value={overrideStatus}
                  onChange={(e) => setOverrideStatus(e.target.value as OrderStatus)}
                >
                  {allStatuses.map((status) => (
                    <option key={status} value={status}>
                      {status.replace(/_/g, ' ')}
                    </option>
                  ))}
                </select>
              </div>
              <div className="flex space-x-4 pt-4 border-t border-gray-100">
                <button
                  onClick={handleOverride}
                  disabled={overrideLoading}
                  className="flex-1 rounded-xl bg-gray-900 py-3 text-sm font-bold text-white shadow-sm hover:bg-indigo-600 transition-colors disabled:opacity-50"
                >
                  {overrideLoading ? 'Applying...' : 'Apply Force'}
                </button>
                <button
                  onClick={handleClearOverride}
                  disabled={overrideLoading}
                  className="flex-1 rounded-xl border border-gray-200 bg-white py-3 text-sm font-bold text-gray-700 shadow-sm hover:bg-gray-50 hover:text-red-600 transition-colors disabled:opacity-50"
                >
                  Revert Base
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function RequireAuth() {
  const { isAuthenticated } = useCartStore();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  return <Outlet />;
}

function Layout({ children }: { children: React.ReactNode }) {
  const navigate = useNavigate();
  const {
    items,
    products,
    productsError,
    setProducts,
    setProductsLoading,
    setProductsError,
    isAuthenticated,
    user,
    logout,
  } = useCartStore();
  const cartCount = items.reduce((sum, item) => sum + item.quantity, 0);
  const [showUserMenu, setShowUserMenu] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const handleCatalogSearch = () => {
    const trimmed = searchQuery.trim();
    if (!trimmed) {
      navigate('/category/all');
      return;
    }

    navigate(`/category/all?q=${encodeURIComponent(trimmed)}`);
  };

  useEffect(() => {
      const initializeProducts = async () => {
        setProductsLoading(true);
        try {
          const fetchedProducts = await fetchProducts();
          setProducts(fetchedProducts);
          setProductsError(null);
        } catch (error) {
          console.error('Failed to load products:', error);
          setProductsError(error instanceof Error ? error.message : 'Failed to load products');
        } finally {
          setProductsLoading(false);
        }
      };

    if (products.length === 0) {
      initializeProducts();
    }
  }, [products.length, setProducts, setProductsError, setProductsLoading]);

  return (
    <div className="min-h-screen bg-white font-sans flex flex-col relative selection:bg-indigo-100 selection:text-indigo-900">
      <nav className="sticky top-0 z-50 bg-white/70 backdrop-blur-xl border-b border-gray-100 shadow-sm transition-all duration-300">
        <div className="w-full px-4 sm:px-8 lg:px-12">
          <div className="flex justify-between items-center h-20 sm:h-24">
            <div className="flex items-center gap-8">
              <Link to="/" className="flex items-center gap-2 group">
                <div className="w-10 h-10 bg-gray-900 rounded-xl flex items-center justify-center group-hover:bg-indigo-600 transition-all shadow-lg group-hover:shadow-indigo-200">
                  <Mic className="w-6 h-6 text-white" />
                </div>
                <span className="text-xl font-black text-gray-900 tracking-tighter uppercase">Voix Nova</span>
              </Link>

              <div className="hidden md:flex items-center gap-6">
                <Link to="/category/electronics" className="text-sm font-bold text-gray-500 hover:text-gray-900 transition-colors">Electronics</Link>
                <Link to="/category/apparel" className="text-sm font-bold text-gray-500 hover:text-gray-900 transition-colors">Apparel</Link>
                <Link to="/category/accessories" className="text-sm font-bold text-gray-500 hover:text-gray-900 transition-colors">Accessories</Link>
              </div>
            </div>

            <div className="flex items-center gap-3">
              <Link to="/tracking" className="hidden sm:block px-4 py-2 bg-indigo-50 text-indigo-700 rounded-full text-xs font-bold hover:bg-indigo-100 transition-all">
                Track Order
              </Link>

              <div className="flex items-center gap-2 bg-gray-50 border border-gray-100 rounded-full px-3 py-1.5 max-w-[180px] sm:max-w-none">
                <Search className="w-4 h-4 text-gray-400" />
                <input
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      handleCatalogSearch();
                    }
                  }}
                  placeholder="Search products"
                  className="w-20 sm:w-40 bg-transparent text-sm text-gray-700 placeholder:text-gray-400 focus:outline-none"
                />
                <button
                  type="button"
                  onClick={handleCatalogSearch}
                  className="text-xs font-bold text-indigo-700 hover:text-indigo-900 transition-colors"
                >
                  Go
                </button>
              </div>

              <div className="relative">
                {isAuthenticated ? (
                  <button
                    onClick={() => setShowUserMenu(!showUserMenu)}
                    className="flex items-center gap-2 p-1.5 pr-4 bg-gray-50 hover:bg-gray-100 rounded-full transition-all border border-gray-100"
                  >
                    <div className="w-7 h-7 bg-indigo-100 text-indigo-700 rounded-full flex items-center justify-center text-xs font-bold">
                      {user?.email.charAt(0).toUpperCase()}
                    </div>
                    <span className="text-xs font-bold text-gray-700 max-w-[100px] truncate">
                      {user?.email.split('@')[0]}
                    </span>
                  </button>
                ) : (
                  <Link to="/login" className="p-2 text-gray-400 hover:text-gray-900 bg-gray-50 hover:bg-indigo-50 hover:text-indigo-600 rounded-full transition-all flex items-center justify-center">
                    <User className="w-5 h-5" />
                  </Link>
                )}

                {isAuthenticated && showUserMenu && (
                  <div className="absolute right-0 mt-2 w-48 bg-white rounded-2xl shadow-xl border border-gray-100 py-2 z-50 animation-fade-in">
                    <div className="px-4 py-2 border-b border-gray-50 mb-2">
                      <p className="text-xs font-medium text-gray-500 truncate">{user?.email}</p>
                    </div>
                    <Link to="/tracking" onClick={() => setShowUserMenu(false)} className="block px-4 py-2 text-sm font-bold text-gray-700 hover:bg-gray-50 hover:text-indigo-600 transition-colors">
                      My Orders
                    </Link>
                    <button
                      onClick={() => {
                        logout();
                        setShowUserMenu(false);
                      }}
                      className="w-full text-left px-4 py-2 text-sm font-bold text-gray-700 hover:bg-red-50 hover:text-red-600 transition-colors"
                    >
                      Sign Out
                    </button>
                  </div>
                )}
              </div>

              <Link to="/cart" className="p-2 text-gray-400 hover:text-gray-900 bg-gray-50 rounded-full transition-all relative">
                <ShoppingBag className="w-5 h-5" />
                {cartCount > 0 && (
                  <span className="absolute -top-1 -right-1 bg-indigo-600 text-white text-[10px] font-bold w-5 h-5 rounded-full flex items-center justify-center border-2 border-white animate-in zoom-in duration-300">
                    {cartCount}
                  </span>
                )}
              </Link>
              <button className="md:hidden p-2 text-gray-400 hover:text-gray-900 bg-gray-50 rounded-full transition-all">
                <Menu className="w-5 h-5" />
              </button>
            </div>
          </div>
        </div>
      </nav>

      <main className="flex-grow">
        {productsError && (
          <div className="mx-auto max-w-7xl px-4 pt-6 sm:px-8">
            <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-700">
              {productsError}
            </div>
          </div>
        )}
        {children}
      </main>

      <VoiceAssistant />

      <footer className="bg-gray-50 border-t border-gray-100 py-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 grid grid-cols-1 md:grid-cols-4 gap-12">
          <div className="col-span-1 md:col-span-2">
            <h3 className="text-xl font-black text-gray-900 mb-6 uppercase tracking-tighter">Voix Nova</h3>
            <p className="text-gray-500 max-w-sm leading-relaxed font-medium">
              Experience the future of seamless voice-activated commerce. Premium quality, instant delivery, and the next generation of shopping technology.
            </p>
          </div>
          <div>
            <h4 className="font-bold text-gray-900 mb-6 uppercase text-xs tracking-widest">Shop</h4>
            <ul className="space-y-4 text-sm font-bold text-gray-400">
              <li><Link to="/category/electronics" className="hover:text-indigo-600 transition-colors">Electronics</Link></li>
              <li><Link to="/category/apparel" className="hover:text-indigo-600 transition-colors">Apparel</Link></li>
              <li><Link to="/category/accessories" className="hover:text-indigo-600 transition-colors">Accessories</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="font-bold text-gray-900 mb-6 uppercase text-xs tracking-widest">Support</h4>
            <ul className="space-y-4 text-sm font-bold text-gray-400">
              <li><Link to="/tracking" className="hover:text-indigo-600 transition-colors">Track Order</Link></li>
              <li><a href="#" className="hover:text-indigo-600 transition-colors">Returns</a></li>
              <li><a href="#" className="hover:text-indigo-600 transition-colors">Contact Us</a></li>
            </ul>
          </div>
        </div>
      </footer>
    </div>
  );
}

function App() {
  return (
    <BrowserRouter>
      <Layout>
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/category/:id" element={<Category />} />
          <Route path="/product/:id" element={<ProductDetail />} />
          <Route path="/assistant-shopping" element={<VoiceShoppingResults />} />
          <Route path="/cart" element={<Cart />} />
          <Route path="/login" element={<Login />} />
          <Route element={<RequireAuth />}>
            <Route path="/checkout" element={<Checkout />} />
            <Route path="/order-confirmation/:id" element={<OrderConfirmation />} />
          </Route>
          <Route path="/tracking" element={<Tracking />} />
        </Routes>
      </Layout>
    </BrowserRouter>
  );
}

export default App;
