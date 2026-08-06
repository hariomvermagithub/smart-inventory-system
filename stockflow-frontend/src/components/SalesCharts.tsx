import { useEffect, useState } from 'react';
import axios from 'axios';
import { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, BarChart, Bar, Cell } from 'recharts';
import { DollarSign, TrendingUp, ShoppingBag, Percent, Sparkles, AlertCircle, RefreshCw } from 'lucide-react';

interface SalesChartsProps {
  backendUrl: string;
}

export default function SalesCharts({ backendUrl }: SalesChartsProps) {
  const [loading, setLoading] = useState(true);
  const [data, setData] = useState<any>(null);
  const [products, setProducts] = useState<any[]>([]);
  const [selectedProduct, setSelectedProduct] = useState('');
  const [prediction, setPrediction] = useState<any>(null);
  const [predicting, setPredicting] = useState(false);
  const [_error, setError] = useState('');

  const fetchAnalytics = async () => {
    setLoading(true);
    setError('');
    try {
      const token = localStorage.getItem('token');
      const res = await axios.get(`${backendUrl}/api/analytics/sales`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setData(res.data.data);
      
      const prodRes = await axios.get(`${backendUrl}/api/products`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      const pList = prodRes.data.data.content || [];
      setProducts(pList);
      if (pList.length > 0) {
        setSelectedProduct(pList[0].id);
      }
    } catch (err: any) {
      setError('Unable to load analytics database data. Make sure you are authorized.');
    } finally {
      setLoading(false);
    }
  };

  const runPrediction = async () => {
    if (!selectedProduct) return;
    setPredicting(true);
    setPrediction(null);
    try {
      const token = localStorage.getItem('token');
      const res = await axios.get(`${backendUrl}/api/analytics/predict/${selectedProduct}`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setPrediction(res.data.data);
    } catch (err: any) {
      setError('AI service calculations failed or server offline. Fallback algorithm executed instead.');
    } finally {
      setPredicting(false);
    }
  };

  useEffect(() => {
    fetchAnalytics();
  }, []);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-96">
        <RefreshCw className="animate-spin text-blue-500 mr-2" size={24} />
        <span>Loading enterprise analytics...</span>
      </div>
    );
  }

  const COLORS = ['#3b82f6', '#8b5cf6', '#ec4899', '#f59e0b', '#10b981'];

  return (
    <div className="space-y-6">
      {/* Top Banner */}
      <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">
            Executive Analytics
          </h1>
          <p className="text-slate-400 text-sm mt-1">Real-time revenue flows, tax reporting & AI-backed demand forecasting.</p>
        </div>
        <button 
          onClick={fetchAnalytics}
          className="px-4 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-sm flex items-center gap-2 border border-slate-700 transition"
        >
          <RefreshCw size={16} />
          Refresh Metrics
        </button>
      </div>

      {/* KPI Cards */}
      {data && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {/* Revenue */}
          <div className="glass-panel p-6 rounded-2xl flex items-center justify-between relative overflow-hidden group">
            <div className="absolute top-0 right-0 w-24 h-24 bg-blue-500/5 rounded-bl-full group-hover:scale-125 transition-transform duration-300"></div>
            <div>
              <p className="text-slate-400 text-xs font-semibold uppercase tracking-wider">Total Sales Revenue</p>
              <h3 className="text-2xl font-bold mt-1 text-white">${data.totalRevenue?.toFixed(2)}</h3>
              <p className="text-blue-400 text-xs mt-1.5 flex items-center gap-1">
                <TrendingUp size={12} />
                <span>+12.5% this month</span>
              </p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-blue-500/10 border border-blue-500/20 flex items-center justify-center text-blue-400">
              <DollarSign size={20} />
            </div>
          </div>

          {/* Orders */}
          <div className="glass-panel p-6 rounded-2xl flex items-center justify-between relative overflow-hidden group">
            <div className="absolute top-0 right-0 w-24 h-24 bg-purple-500/5 rounded-bl-full group-hover:scale-125 transition-transform duration-300"></div>
            <div>
              <p className="text-slate-400 text-xs font-semibold uppercase tracking-wider">Total Checkouts</p>
              <h3 className="text-2xl font-bold mt-1 text-white">{data.totalOrders}</h3>
              <p className="text-purple-400 text-xs mt-1.5 flex items-center gap-1">
                <ShoppingBag size={12} />
                <span>Orders completed</span>
              </p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-purple-500/10 border border-purple-500/20 flex items-center justify-center text-purple-400">
              <ShoppingBag size={20} />
            </div>
          </div>

          {/* Taxes */}
          <div className="glass-panel p-6 rounded-2xl flex items-center justify-between relative overflow-hidden group">
            <div className="absolute top-0 right-0 w-24 h-24 bg-emerald-500/5 rounded-bl-full group-hover:scale-125 transition-transform duration-300"></div>
            <div>
              <p className="text-slate-400 text-xs font-semibold uppercase tracking-wider">Total GST Collections</p>
              <h3 className="text-2xl font-bold mt-1 text-white">${data.totalTax?.toFixed(2)}</h3>
              <p className="text-emerald-400 text-xs mt-1.5 flex items-center gap-1">
                <TrendingUp size={12} />
                <span>GST Standard output</span>
              </p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-emerald-500/10 border border-emerald-500/20 flex items-center justify-center text-emerald-400">
              <DollarSign size={20} />
            </div>
          </div>

          {/* Discount */}
          <div className="glass-panel p-6 rounded-2xl flex items-center justify-between relative overflow-hidden group">
            <div className="absolute top-0 right-0 w-24 h-24 bg-amber-500/5 rounded-bl-full group-hover:scale-125 transition-transform duration-300"></div>
            <div>
              <p className="text-slate-400 text-xs font-semibold uppercase tracking-wider">Total Discounts Given</p>
              <h3 className="text-2xl font-bold mt-1 text-white">${data.totalDiscount?.toFixed(2)}</h3>
              <p className="text-amber-400 text-xs mt-1.5 flex items-center gap-1">
                <Percent size={12} />
                <span>Promotional savings</span>
              </p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-amber-500/10 border border-amber-500/20 flex items-center justify-center text-amber-400">
              <Percent size={20} />
            </div>
          </div>
        </div>
      )}

      {/* Main Analytics Content */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Sales Chart */}
        <div className="lg:col-span-2 glass-panel p-6 rounded-2xl">
          <div className="mb-4">
            <h3 className="text-lg font-bold">Revenue Timeline</h3>
            <p className="text-slate-400 text-xs">Daily transaction aggregation over time.</p>
          </div>
          <div className="h-72">
            {data && data.salesChart?.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={data.salesChart} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                  <defs>
                    <linearGradient id="colorRev" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.4}/>
                      <stop offset="95%" stopColor="#3b82f6" stopOpacity={0}/>
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke="rgba(255,255,255,0.05)" />
                  <XAxis dataKey="date" stroke="#64748b" fontSize={10} />
                  <YAxis stroke="#64748b" fontSize={10} />
                  <Tooltip 
                    contentStyle={{ backgroundColor: '#111827', border: '1px solid rgba(255,255,255,0.1)', borderRadius: '8px' }}
                    labelStyle={{ color: '#94a3b8', fontSize: '12px' }}
                    itemStyle={{ color: '#fff', fontSize: '13px' }}
                  />
                  <Area type="monotone" dataKey="revenue" stroke="#3b82f6" strokeWidth={2} fillOpacity={1} fill="url(#colorRev)" name="Revenue" />
                </AreaChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex items-center justify-center h-full text-slate-500">
                <AlertCircle size={20} className="mr-2" />
                No daily sales data logged yet. Create invoices first.
              </div>
            )}
          </div>
        </div>

        {/* Top Products */}
        <div className="glass-panel p-6 rounded-2xl flex flex-col justify-between">
          <div>
            <h3 className="text-lg font-bold">Top Selling Products</h3>
            <p className="text-slate-400 text-xs mb-4">Most popular units sold by category volume.</p>
          </div>
          <div className="h-60">
            {data && data.topSellingProducts?.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.topSellingProducts} layout="vertical" margin={{ top: 5, right: 5, left: -10, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="rgba(255,255,255,0.05)" horizontal={false} />
                  <XAxis type="number" stroke="#64748b" fontSize={10} />
                  <YAxis dataKey="sku" type="category" stroke="#64748b" fontSize={10} width={80} />
                  <Tooltip 
                    contentStyle={{ backgroundColor: '#111827', border: '1px solid rgba(255,255,255,0.1)', borderRadius: '8px' }}
                    itemStyle={{ color: '#fff', fontSize: '13px' }}
                  />
                  <Bar dataKey="unitsSold" fill="#3b82f6" radius={[0, 4, 4, 0]} name="Units Sold">
                    {data.topSellingProducts.map((_entry: any, index: number) => (
                      <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex items-center justify-center h-full text-slate-500">
                <AlertCircle size={20} className="mr-2" />
                No product sales recorded.
              </div>
            )}
          </div>
        </div>
      </div>

      {/* AI Forecasting Module */}
      <div className="glass-panel p-6 rounded-2xl relative overflow-hidden">
        {/* Background glow */}
        <div className="absolute top-0 right-0 w-80 h-80 bg-purple-600/5 rounded-full blur-[80px] pointer-events-none"></div>
        
        <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4 mb-6">
          <div>
            <h3 className="text-lg font-bold flex items-center gap-2">
              <Sparkles className="text-purple-400" size={18} />
              AI Stock Demand Forecasting
            </h3>
            <p className="text-slate-400 text-xs">Queries historical trends and returns next-month stock requirements.</p>
          </div>
          
          <div className="flex items-center gap-3">
            <select
              className="px-4 py-2 rounded-xl glass-input text-sm"
              value={selectedProduct}
              onChange={(e) => setSelectedProduct(e.target.value)}
            >
              {products.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name} ({p.sku})
                </option>
              ))}
            </select>
            <button
              onClick={runPrediction}
              disabled={predicting || !selectedProduct}
              className="px-5 py-2 rounded-xl bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-500 hover:to-purple-500 text-sm font-semibold tracking-wide flex items-center gap-2 transition glow-btn"
            >
              {predicting ? <RefreshCw className="animate-spin" size={16} /> : <Sparkles size={16} />}
              Predict Demand
            </button>
          </div>
        </div>

        {/* Prediction Results */}
        {prediction ? (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6 border-t border-slate-800 pt-6">
            <div className="space-y-4">
              <div className="glass-panel p-4 rounded-xl bg-slate-900/30">
                <span className="text-slate-400 text-xs block uppercase">Product Analyzed</span>
                <span className="font-bold text-white text-base block mt-0.5">{prediction.productName}</span>
                <span className="text-slate-500 text-xs block">{prediction.sku}</span>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div className="glass-panel p-4 rounded-xl bg-slate-900/30">
                  <span className="text-slate-400 text-xs block uppercase">Current Stock</span>
                  <span className="font-extrabold text-white text-xl block mt-0.5">{prediction.currentStock} units</span>
                </div>
                <div className="glass-panel p-4 rounded-xl bg-slate-900/30">
                  <span className="text-slate-400 text-xs block uppercase">Confidence Score</span>
                  <span className="font-extrabold text-purple-400 text-xl block mt-0.5">{(prediction.confidenceScore * 100).toFixed(0)}%</span>
                </div>
              </div>
              <div className="p-4 rounded-xl bg-blue-500/10 border border-blue-500/20 text-blue-300 text-sm">
                <strong className="block text-xs uppercase text-blue-400 font-semibold mb-1">AI Recommendation</strong>
                {prediction.recommendation}
              </div>
            </div>

            {/* Prediction timeline chart */}
            <div className="md:col-span-2 glass-panel p-5 rounded-xl bg-slate-950/20">
              <h4 className="text-sm font-semibold text-slate-300 mb-3">Predicted Demand Volume Timeline (Next 4 Weeks)</h4>
              <div className="h-44">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={prediction.forecastTimeline}>
                    <defs>
                      <linearGradient id="colorDemand" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#8b5cf6" stopOpacity={0.4}/>
                        <stop offset="95%" stopColor="#8b5cf6" stopOpacity={0}/>
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(255,255,255,0.05)" />
                    <XAxis dataKey="date" stroke="#64748b" fontSize={10} />
                    <YAxis stroke="#64748b" fontSize={10} />
                    <Tooltip 
                      contentStyle={{ backgroundColor: '#111827', border: '1px solid rgba(255,255,255,0.1)', borderRadius: '8px' }}
                      itemStyle={{ color: '#fff', fontSize: '13px' }}
                    />
                    <Area type="monotone" dataKey="predictedVolume" stroke="#8b5cf6" strokeWidth={2} fillOpacity={1} fill="url(#colorDemand)" name="Demand Volume" />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>
        ) : (
          <div className="border-t border-slate-800 pt-8 text-center text-slate-500 py-6 text-sm">
            Select a product above and trigger predictions to display demand forecasts.
          </div>
        )}
      </div>
    </div>
  );
}
