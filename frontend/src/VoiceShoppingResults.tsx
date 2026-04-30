import { Link } from 'react-router-dom';
import { ArrowRight, Mic, ShoppingBag, Sparkles } from 'lucide-react';
import { useCartStore } from './store';
import { commerceService } from './services/commerceService';

export default function VoiceShoppingResults() {
  const {
    assistant,
    addItem,
  } = useCartStore();

  const featuredProduct = assistant.shoppingProducts[0];
  const supportingProducts = assistant.shoppingProducts.slice(1);

  if (assistant.shoppingProducts.length === 0) {
    return (
      <div className="w-full max-w-6xl mx-auto px-4 sm:px-8 py-16">
        <div className="rounded-[2rem] border border-gray-100 bg-white p-10 shadow-sm text-center">
          <div className="mx-auto mb-5 flex h-14 w-14 items-center justify-center rounded-full bg-indigo-50 text-indigo-600">
            <Mic className="w-6 h-6" />
          </div>
          <h1 className="text-3xl font-black tracking-tight text-gray-900">No guided picks yet</h1>
          <p className="mt-3 text-gray-500 max-w-xl mx-auto">
            Use the voice assistant and ask for something like "show me wireless headphones" to see curated product picks here.
          </p>
          <Link
            to="/"
            className="inline-flex items-center gap-2 mt-8 rounded-full bg-gray-900 px-6 py-3 text-sm font-bold text-white transition-colors hover:bg-indigo-600"
          >
            Back to home <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="w-full max-w-7xl mx-auto px-4 sm:px-8 py-10 sm:py-14 animate-in fade-in duration-500">
      <div className="relative overflow-hidden rounded-[2rem] border border-indigo-100 bg-gradient-to-br from-slate-950 via-slate-900 to-indigo-950 p-8 sm:p-12 text-white shadow-2xl">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(129,140,248,0.35),transparent_35%),radial-gradient(circle_at_bottom_left,rgba(255,255,255,0.08),transparent_30%)]" />
        <div className="relative grid gap-8 lg:grid-cols-[1.2fr_0.8fr] lg:items-end">
          <div>
            <div className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-4 py-2 text-xs font-bold uppercase tracking-[0.25em] text-indigo-100">
              <Sparkles className="w-3.5 h-3.5" />
              Shop Assistant
            </div>
            <h1 className="mt-5 max-w-3xl text-4xl sm:text-5xl font-black tracking-tight">
              Handpicked results for "{assistant.shoppingQuery || assistant.transcript}"
            </h1>
            <p className="mt-5 max-w-2xl text-base sm:text-lg leading-8 text-slate-200">
              {assistant.response || 'I found a few options that should fit what you asked for.'}
            </p>
          </div>

          <div className="rounded-[1.75rem] border border-white/10 bg-white/10 p-6 backdrop-blur">
            <p className="text-xs font-bold uppercase tracking-[0.2em] text-indigo-100">You asked</p>
            <p className="mt-3 text-lg font-semibold text-white leading-8">"{assistant.transcript}"</p>
            <p className="mt-5 text-sm text-slate-300">
              Showing {assistant.shoppingProducts.length} result{assistant.shoppingProducts.length === 1 ? '' : 's'} like a guided in-store recommendation.
            </p>
          </div>
        </div>
      </div>

      {featuredProduct && (
        <section className="mt-10 grid gap-8 lg:grid-cols-[1.05fr_0.95fr]">
          <div className="overflow-hidden rounded-[2rem] bg-white shadow-xl border border-gray-100">
            <div className="aspect-[4/3] overflow-hidden bg-slate-100">
              <img
                src={featuredProduct.image}
                alt={featuredProduct.name}
                className="h-full w-full object-cover transition-transform duration-700 hover:scale-105"
              />
            </div>
            <div className="p-8">
              <p className="text-xs font-bold uppercase tracking-[0.2em] text-indigo-600">{featuredProduct.category}</p>
              <h2 className="mt-3 text-3xl font-black tracking-tight text-gray-900">{featuredProduct.name}</h2>
              <p className="mt-4 text-gray-600 leading-7">{featuredProduct.description}</p>
              <div className="mt-6 flex flex-wrap items-center gap-3 text-sm">
                <span className="rounded-full bg-emerald-50 px-4 py-2 font-bold text-emerald-700">
                  {featuredProduct.stockState === 'OUT_OF_STOCK' ? 'Currently unavailable' : `${featuredProduct.stockQuantity ?? 0} in stock`}
                </span>
                <span className="rounded-full bg-slate-100 px-4 py-2 font-bold text-slate-700">
                  Guided pick
                </span>
              </div>
              <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <p className="text-3xl font-black text-gray-900">${featuredProduct.price.toFixed(2)}</p>
                <div className="flex gap-3">
                  <Link
                    to={`/product/${featuredProduct.id}`}
                    className="inline-flex items-center justify-center rounded-full border border-gray-200 px-5 py-3 text-sm font-bold text-gray-900 transition-colors hover:border-indigo-200 hover:text-indigo-700"
                  >
                    View details
                  </Link>
                  <button
                    onClick={() => {
                      addItem(featuredProduct);
                      commerceService.addToCart(featuredProduct.id, 1).catch(() => undefined);
                    }}
                    className="inline-flex items-center justify-center gap-2 rounded-full bg-gray-900 px-5 py-3 text-sm font-bold text-white transition-colors hover:bg-indigo-600"
                  >
                    <ShoppingBag className="w-4 h-4" />
                    Add to cart
                  </button>
                </div>
              </div>
            </div>
          </div>

          <div className="grid gap-5 content-start">
            {supportingProducts.map((product) => (
              <div key={product.id} className="grid gap-4 rounded-[1.75rem] border border-gray-100 bg-white p-4 shadow-sm sm:grid-cols-[128px_1fr] sm:items-center">
                <img
                  src={product.image}
                  alt={product.name}
                  className="h-32 w-full rounded-[1.25rem] object-cover sm:w-32"
                />
                <div>
                  <p className="text-xs font-bold uppercase tracking-[0.2em] text-indigo-600">{product.category}</p>
                  <h3 className="mt-2 text-xl font-black text-gray-900">{product.name}</h3>
                  <p className="mt-2 text-sm leading-6 text-gray-600">{product.description}</p>
                  <div className="mt-4 flex flex-wrap items-center gap-3">
                    <span className="text-lg font-black text-gray-900">${product.price.toFixed(2)}</span>
                    <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-bold text-slate-700">
                      {product.stockState === 'OUT_OF_STOCK' ? 'Unavailable' : `${product.stockQuantity ?? 0} left`}
                    </span>
                    <Link to={`/product/${product.id}`} className="text-sm font-bold text-indigo-700 hover:text-indigo-900">
                      See product
                    </Link>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
