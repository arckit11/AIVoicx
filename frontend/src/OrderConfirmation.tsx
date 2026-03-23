import { useParams, Link } from 'react-router-dom';
import { CheckCircle, Package } from 'lucide-react';

export default function OrderConfirmation() {
  const { id } = useParams<{ id: string }>();

  return (
    <div className="w-full animation-fade-in py-24 px-4 sm:px-8 max-w-3xl mx-auto text-center">
      <div className="bg-white rounded-3xl shadow-xl border border-gray-100 p-8 sm:p-16 flex flex-col items-center">
        
        <div className="w-24 h-24 bg-green-50 rounded-full flex items-center justify-center mb-8 relative">
           <div className="absolute inset-0 bg-green-100 rounded-full animate-ping opacity-20"></div>
           <CheckCircle className="w-12 h-12 text-green-500" />
        </div>
        
        <h1 className="text-4xl font-extrabold text-gray-900 tracking-tight mb-4">Order Confirmed!</h1>
        <p className="text-lg text-gray-500 mb-8 max-w-md">
          Thank you for shopping with Voix Nova. Your premium experience is just beginning. We'll send shipping details shortly.
        </p>
        
        <div className="bg-gray-50 rounded-2xl w-full p-6 sm:p-8 mb-10 border border-gray-100 flex flex-col items-center">
          <p className="text-sm font-semibold text-gray-500 uppercase tracking-wider mb-2">Order Tracking Number</p>
          <div className="flex items-center space-x-3">
             <Package className="w-6 h-6 text-indigo-600" />
             <span className="text-3xl font-mono font-bold text-gray-900">{id}</span>
          </div>
        </div>
        
        <div className="flex flex-col sm:flex-row gap-4 w-full sm:justify-center">
          <Link 
            to="/" 
            className="flex-1 sm:flex-none inline-flex items-center justify-center rounded-xl border border-gray-200 bg-white px-8 py-4 text-base font-bold text-gray-700 shadow-sm hover:bg-gray-50 transition-colors"
          >
            Continue Shopping
          </Link>
          <Link 
            to="/tracking" // Let's create this route next to house the old Dashboard UI
            className="flex-1 sm:flex-none inline-flex items-center justify-center rounded-xl bg-indigo-600 px-8 py-4 text-base font-bold text-white shadow-lg shadow-indigo-200 hover:bg-indigo-700 transition-colors"
          >
            Track Order Status
          </Link>
        </div>
        
      </div>
    </div>
  );
}
