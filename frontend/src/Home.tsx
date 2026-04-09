import { Link } from 'react-router-dom';
import { ArrowRight, Star } from 'lucide-react';
import { useCartStore } from './store';

export default function Home() {
  const { products } = useCartStore();
  const trending = products.slice(0, 3);
  const addItem = useCartStore(state => state.addItem);

  return (
    <div className="w-full animation-fade-in">
      {/* Hero Section */}
      <section className="relative bg-gray-950 text-white overflow-hidden min-h-[80vh] flex items-center">
        {/* Background Image & Gradient */}
        <div className="absolute inset-0 z-0">
          <img 
            src="https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&q=80&w=2000" 
            alt="Premium Storefront" 
            className="w-full h-full object-cover opacity-40 select-none scale-105"
          />
          <div className="absolute inset-0 bg-gradient-to-r from-gray-950 via-gray-950/80 to-transparent"></div>
          <div className="absolute inset-x-0 bottom-0 h-32 bg-gradient-to-t from-white to-transparent"></div>
        </div>
        
        {/* Decorative Glass Elements */}
        <div className="absolute top-1/4 -right-20 w-96 h-96 bg-indigo-500/20 rounded-full blur-3xl animate-pulse"></div>
        <div className="absolute bottom-1/4 -left-20 w-80 h-80 bg-purple-500/10 rounded-full blur-3xl"></div>
        
        <div className="relative z-10 w-full px-4 sm:px-8 lg:px-12 py-32">
          <div className="max-w-4xl">
            <h1 className="text-5xl sm:text-7xl lg:text-8xl font-extrabold tracking-tight mb-8 text-white leading-[1.1]">
              Elevate Your <br />
              <span className="text-transparent bg-clip-text bg-gradient-to-r from-indigo-400 to-purple-400 text-glow">
                Everyday
              </span>
            </h1>
            <p className="text-xl sm:text-2xl text-gray-300 mb-12 max-w-2xl font-light leading-relaxed">
              Experience the future of commerce with Voix Nova. Curated premium electronics and apparel, powered by voice AI.
            </p>
            <div className="flex flex-wrap gap-6">
              <Link to="/category/electronics" className="inline-flex items-center justify-center rounded-full bg-white px-10 py-4 text-lg font-bold text-gray-950 shadow-xl hover:bg-gray-100 hover:scale-105 active:scale-95 transition-all duration-300">
                Shop Collection
              </Link>
              <Link to="/category/fashion" className="inline-flex items-center justify-center rounded-full border border-white/20 bg-white/5 backdrop-blur-xl px-10 py-4 text-lg font-bold text-white shadow-xl hover:bg-white/10 transition-all duration-300">
                View Lookbook
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* Featured Categories */}
      <section className="max-w-7xl mx-auto px-4 sm:px-8 py-24">
        <h2 className="text-3xl font-bold tracking-tight text-gray-900 mb-12">Shop by Category</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
          
          <Link to="/category/electronics" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1498049794561-7780e7231661?auto=format&fit=crop&q=80&w=800" alt="Electronics" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Electronics</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Explore <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>
          
          <Link to="/category/fashion" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1523381210434-271e8be1f52b?auto=format&fit=crop&q=80&w=800" alt="Fashion" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Fashion</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Shop <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>
          
          <Link to="/category/beauty" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1596462502278-af242a95ab23?auto=format&fit=crop&q=80&w=800" alt="Beauty" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Beauty</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Discover <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>

          <Link to="/category/home" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1556909114-f6e7ad7d3136?auto=format&fit=crop&q=80&w=800" alt="Home" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Home</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Browse <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>

          <Link to="/category/sports" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&q=80&w=800" alt="Sports" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Sports</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Explore <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>

          <Link to="/category/books" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&q=80&w=800" alt="Books" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Books</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Read <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>

          <Link to="/category/stationery" className="group relative h-64 rounded-2xl overflow-hidden shadow-md">
            <img src="https://images.unsplash.com/photo-1577720643272-265a57ca5b9f?auto=format&fit=crop&q=80&w=800" alt="Stationery" className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-110" />
            <div className="absolute inset-0 bg-gradient-to-t from-gray-900/80 via-gray-900/20 to-transparent"></div>
            <div className="absolute bottom-0 left-0 p-6">
              <h3 className="text-xl font-bold text-white mb-1">Stationery</h3>
              <p className="text-gray-200 text-xs flex items-center font-medium group-hover:text-indigo-300 transition-colors">
                Shop <ArrowRight className="ml-1 w-3 h-3" />
              </p>
            </div>
          </Link>
          
        </div>
      </section>

      {/* Trending Products */}
      <section className="bg-white border-t border-gray-100 py-24">
        <div className="max-w-7xl mx-auto px-4 sm:px-8">
          <div className="flex justify-between items-end mb-12">
            <div>
              <h2 className="text-3xl font-bold tracking-tight text-gray-900 mb-2">Trending Now</h2>
              <p className="text-gray-500">Our most popular items this week.</p>
            </div>
          </div>
          
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-8 gap-y-12">
            {trending.map(product => (
              <div key={product.id} className="group relative">
                <div className="aspect-h-1 aspect-w-1 w-full overflow-hidden rounded-xl bg-gray-100 lg:aspect-none shadow-sm relative z-0">
                  <img
                    src={product.image}
                    alt={product.name}
                    className="h-full w-full object-cover object-center lg:h-80 transition-transform duration-700 group-hover:scale-105"
                  />
                  <div className="absolute top-4 right-4 flex bg-white/90 backdrop-blur-sm px-2 py-1 rounded-full items-center text-xs font-bold text-gray-900 shadow-sm">
                     <Star className="w-3 h-3 text-yellow-500 mr-1 fill-yellow-500" />
                     4.9
                  </div>
                </div>
                <div className="mt-6 flex justify-between">
                  <div>
                    <h3 className="text-lg font-medium text-gray-900">
                      <Link to={`/product/${product.id}`}>
                        <span aria-hidden="true" className="absolute inset-0 z-10" />
                        {product.name}
                      </Link>
                    </h3>
                    <p className="mt-1 text-sm text-gray-500 capitalize">{product.category}</p>
                  </div>
                  <p className="text-lg font-bold text-gray-900">${product.price.toFixed(2)}</p>
                </div>
                
                {/* Quick Add Button (bypasses detail page if no sizes exist, otherwise redirects to details for size selection) */}
                <div className="mt-4 relative z-20">
                  <button 
                    onClick={(e) => {
                       e.preventDefault();
                       e.stopPropagation();
                       if(product.sizes && product.sizes.length > 0) {
                          // Usually we'd redirect to `/product/${product.id}` here, but Link overlay already covers the card.
                          // It's technically underneath the absolute inset-0 link overlay due to z-index.
                          // For simplicity in a demo, we will just add the first size.
                          addItem(product, product.sizes[0]);
                       } else {
                          addItem(product);
                       }
                    }}
                    className="w-full flex items-center justify-center rounded-xl bg-white border-2 border-indigo-100 py-2.5 px-4 text-sm font-semibold text-indigo-700 shadow-sm hover:bg-indigo-50 hover:border-indigo-200 transition-colors"
                  >
                    Quick Add to Cart
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

    </div>
  );
}
