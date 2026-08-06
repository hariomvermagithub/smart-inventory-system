import React, { useState, useEffect } from 'react';
import axios from 'axios';
import Auth from './components/Auth';
import InventoryManager from './components/InventoryManager';
import POSScanner from './components/POSScanner';
import SalesCharts from './components/SalesCharts';
import {
  LayoutDashboard, Package, ShoppingCart, BarChart3, Bell, Settings,
  Truck, LogOut, Menu, X, ChevronRight, Sparkles, Activity,
  AlertTriangle, TrendingUp, DollarSign, ShoppingBag
} from 'lucide-react';

const BACKEND_URL = 'http://localhost:8080';

type TabKey = 'dashboard' | 'inventory' | 'pos' | 'analytics' | 'suppliers' | 'alerts' | 'settings';

interface NavItem {
  key: TabKey;
  label: string;
  icon: React.ReactNode;
  badge?: number;
}

function App() {
  const [user, setUser] = useState<any>(null);
  const [activeTab, setActiveTab] = useState<TabKey>('dashboard');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [alerts, setAlerts] = useState<any[]>([]);
  const [dashboardStats, setDashboardStats] = useState<any>(null);
  const [recentProducts, setRecentProducts] = useState<any[]>([]);

  useEffect(() => {
    const stored = localStorage.getItem('user');
    if (stored) {
      try {
        setUser(JSON.parse(stored));
      } catch {
        localStorage.clear();
      }
    }
  }, []);

  useEffect(() => {
    const interceptor = axios.interceptors.response.use(
      (response) => response,
      (error) => {
        if (error.response?.status === 401 || error.response?.status === 403) {
          localStorage.clear();
          setUser(null);
        }
        return Promise.reject(error);
      }
    );
    return () => axios.interceptors.response.eject(interceptor);
  }, []);

  useEffect(() => {
    if (user) {
      fetchAlerts();
      fetchDashboardData();
    }
  }, [user]);

  const fetchAlerts = async () => {
    try {
      const token = localStorage.getItem('token');
      const res = await axios.get(`${BACKEND_URL}/api/alerts`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setAlerts(res.data.data || []);
    } catch {
      // Alerts endpoint may not be available yet
    }
  };

  const fetchDashboardData = async () => {
    try {
      const token = localStorage.getItem('token');
      
      // Fetch sales analytics for dashboard
      const salesRes = await axios.get(`${BACKEND_URL}/api/analytics/sales`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setDashboardStats(salesRes.data.data);

      // Fetch recent products
      const prodRes = await axios.get(`${BACKEND_URL}/api/products?size=5`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setRecentProducts(prodRes.data.data?.content || []);
    } catch {
      // Dashboard data may not be available yet
    }
  };

  const handleLogin = (userData: any) => {
    setUser(userData);
  };

  const handleLogout = () => {
    localStorage.clear();
    setUser(null);
  };

  if (!user) {
    return <Auth onLoginSuccess={handleLogin} backendUrl={BACKEND_URL} />;
  }

  const navItems: NavItem[] = [
    { key: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard size={18} /> },
    { key: 'inventory', label: 'Inventory', icon: <Package size={18} /> },
    { key: 'pos', label: 'POS Billing', icon: <ShoppingCart size={18} /> },
    { key: 'analytics', label: 'Analytics & AI', icon: <BarChart3 size={18} /> },
    { key: 'suppliers', label: 'Suppliers', icon: <Truck size={18} /> },
    { key: 'alerts', label: 'Alerts', icon: <Bell size={18} />, badge: alerts.filter(a => !a.isRead).length },
    { key: 'settings', label: 'Settings', icon: <Settings size={18} /> },
  ];

  const unreadAlerts = alerts.filter(a => !a.isRead).length;
  const roleName = user.role?.replace('ROLE_', '') || 'USER';

  return (
    <div className="min-h-screen bg-[#090d16] text-white flex">
      {/* ─── Sidebar ─── */}
      <aside className={`${sidebarOpen ? 'w-64' : 'w-20'} fixed top-0 left-0 h-screen z-40 transition-all duration-300 flex flex-col border-r border-slate-800/50`}
             style={{ background: 'linear-gradient(180deg, rgba(15,23,42,0.98) 0%, rgba(9,13,22,0.98) 100%)' }}>
        
        {/* Brand Header */}
        <div className="p-5 flex items-center justify-between border-b border-slate-800/50">
          <div className={`flex items-center gap-3 ${!sidebarOpen && 'justify-center w-full'}`}>
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-blue-600 to-purple-600 flex items-center justify-center shadow-lg shadow-blue-600/20">
              <Sparkles size={18} className="text-white" />
            </div>
            {sidebarOpen && (
              <div>
                <h1 className="text-sm font-extrabold tracking-tight bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">StockFlow AI</h1>
                <p className="text-[10px] text-slate-500 uppercase tracking-widest">Enterprise Platform</p>
              </div>
            )}
          </div>
          <button onClick={() => setSidebarOpen(!sidebarOpen)} className="text-slate-500 hover:text-white transition hidden md:block">
            {sidebarOpen ? <X size={16} /> : <Menu size={16} />}
          </button>
        </div>

        {/* Navigation */}
        <nav className="flex-1 py-4 px-3 space-y-1 overflow-y-auto">
          {sidebarOpen && <p className="text-[10px] text-slate-500 uppercase tracking-widest font-semibold px-3 mb-3">Main Menu</p>}
          {navItems.map((item) => (
            <button
              key={item.key}
              onClick={() => setActiveTab(item.key)}
              className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 group relative
                ${activeTab === item.key
                  ? 'bg-gradient-to-r from-blue-600/15 to-purple-600/10 text-white border border-blue-500/20 shadow-lg shadow-blue-600/5'
                  : 'text-slate-400 hover:bg-slate-800/50 hover:text-white border border-transparent'
                }
                ${!sidebarOpen && 'justify-center'}
              `}
            >
              <span className={`${activeTab === item.key ? 'text-blue-400' : 'text-slate-500 group-hover:text-slate-300'}`}>
                {item.icon}
              </span>
              {sidebarOpen && <span>{item.label}</span>}
              {sidebarOpen && item.badge && item.badge > 0 ? (
                <span className="ml-auto px-2 py-0.5 rounded-full bg-red-500/20 text-red-400 text-[10px] font-bold">{item.badge}</span>
              ) : null}
              {!sidebarOpen && item.badge && item.badge > 0 ? (
                <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-red-500 text-white text-[8px] flex items-center justify-center font-bold">{item.badge}</span>
              ) : null}
            </button>
          ))}
        </nav>

        {/* User Section */}
        <div className="p-4 border-t border-slate-800/50">
          <div className={`flex items-center gap-3 ${!sidebarOpen && 'justify-center'}`}>
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-emerald-500 to-cyan-500 flex items-center justify-center text-white font-bold text-xs shadow-md">
              {user.username?.charAt(0).toUpperCase() || 'U'}
            </div>
            {sidebarOpen && (
              <div className="flex-1 min-w-0">
                <p className="text-sm font-semibold text-white truncate">{user.username}</p>
                <p className="text-[10px] text-slate-500 uppercase tracking-wider">{roleName}</p>
              </div>
            )}
            {sidebarOpen && (
              <button onClick={handleLogout} className="p-2 text-slate-500 hover:text-red-400 hover:bg-red-500/10 rounded-lg transition" title="Logout">
                <LogOut size={16} />
              </button>
            )}
          </div>
        </div>
      </aside>

      {/* ─── Main Content ─── */}
      <main className={`flex-1 ${sidebarOpen ? 'ml-64' : 'ml-20'} transition-all duration-300`}>
        {/* Top bar */}
        <header className="sticky top-0 z-30 backdrop-blur-xl border-b border-slate-800/50 px-6 py-4"
                style={{ background: 'rgba(9,13,22,0.8)' }}>
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-3">
              <button onClick={() => setSidebarOpen(!sidebarOpen)} className="md:hidden p-2 text-slate-400 hover:text-white rounded-lg hover:bg-slate-800 transition">
                <Menu size={18} />
              </button>
              <div>
                <h2 className="text-lg font-bold capitalize">{activeTab === 'pos' ? 'Point of Sale' : activeTab.replace('_', ' ')}</h2>
                <p className="text-xs text-slate-500">
                  {activeTab === 'dashboard' && 'Overview of your business performance'}
                  {activeTab === 'inventory' && 'Manage products and stock levels'}
                  {activeTab === 'pos' && 'Create bills and process payments'}
                  {activeTab === 'analytics' && 'Sales analytics and AI predictions'}
                  {activeTab === 'suppliers' && 'Manage vendor relationships'}
                  {activeTab === 'alerts' && 'System notifications and warnings'}
                  {activeTab === 'settings' && 'Platform configuration'}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <button
                onClick={() => setActiveTab('alerts')}
                className="relative p-2.5 text-slate-400 hover:text-white hover:bg-slate-800 rounded-xl transition"
              >
                <Bell size={18} />
                {unreadAlerts > 0 && (
                  <span className="absolute -top-0.5 -right-0.5 w-5 h-5 rounded-full bg-red-500 text-white text-[9px] flex items-center justify-center font-bold animate-pulse">
                    {unreadAlerts}
                  </span>
                )}
              </button>
              <div className="hidden sm:flex items-center gap-2 px-3 py-1.5 rounded-full bg-slate-800/50 border border-slate-700/50">
                <Activity size={12} className="text-emerald-400" />
                <span className="text-[10px] font-semibold text-emerald-400 uppercase tracking-wider">System Online</span>
              </div>
            </div>
          </div>
        </header>

        {/* Page Content */}
        <div className="p-6">
          {activeTab === 'dashboard' && <DashboardPage stats={dashboardStats} products={recentProducts} alerts={alerts} onNavigate={setActiveTab} />}
          {activeTab === 'inventory' && <InventoryManager backendUrl={BACKEND_URL} />}
          {activeTab === 'pos' && <POSScanner backendUrl={BACKEND_URL} />}
          {activeTab === 'analytics' && <SalesCharts backendUrl={BACKEND_URL} />}
          {activeTab === 'suppliers' && <SuppliersPage backendUrl={BACKEND_URL} />}
          {activeTab === 'alerts' && <AlertsPage alerts={alerts} onRefresh={fetchAlerts} />}
          {activeTab === 'settings' && <SettingsPage user={user} />}
        </div>
      </main>
    </div>
  );
}

/* ─────────────────────────────────────────────
   Dashboard Page Component
   ───────────────────────────────────────────── */
function DashboardPage({ stats, products, alerts, onNavigate }: any) {
  const quickActions = [
    { label: 'New Sale', icon: <ShoppingCart size={16} />, tab: 'pos', color: 'from-blue-600 to-blue-500' },
    { label: 'Add Product', icon: <Package size={16} />, tab: 'inventory', color: 'from-purple-600 to-purple-500' },
    { label: 'View Analytics', icon: <BarChart3 size={16} />, tab: 'analytics', color: 'from-emerald-600 to-emerald-500' },
    { label: 'Check Alerts', icon: <Bell size={16} />, tab: 'alerts', color: 'from-amber-600 to-amber-500' },
  ];

  return (
    <div className="space-y-6">
      {/* Welcome Banner */}
      <div className="glass-panel-glow rounded-2xl p-6 relative overflow-hidden">
        <div className="absolute top-0 right-0 w-96 h-96 bg-blue-600/5 rounded-full blur-[100px] pointer-events-none"></div>
        <div className="relative z-10">
          <h1 className="text-2xl font-bold bg-gradient-to-r from-white via-slate-200 to-slate-400 bg-clip-text text-transparent">
            Welcome to StockFlow AI
          </h1>
          <p className="text-slate-400 text-sm mt-1">Here's your business performance at a glance.</p>
        </div>
      </div>

      {/* KPI Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <MetricCard
          title="Total Revenue"
          value={stats ? `$${stats.totalRevenue?.toFixed(2) || '0.00'}` : '$0.00'}
          subtitle="+12.5% from last month"
          icon={<DollarSign size={20} />}
          color="blue"
        />
        <MetricCard
          title="Total Orders"
          value={stats?.totalOrders?.toString() || '0'}
          subtitle="Completed checkouts"
          icon={<ShoppingBag size={20} />}
          color="purple"
        />
        <MetricCard
          title="Products Tracked"
          value={products?.length?.toString() || '0'}
          subtitle="Active inventory items"
          icon={<Package size={20} />}
          color="emerald"
        />
        <MetricCard
          title="Active Alerts"
          value={alerts?.filter((a: any) => !a.isRead).length.toString() || '0'}
          subtitle="Unresolved warnings"
          icon={<AlertTriangle size={20} />}
          color="amber"
        />
      </div>

      {/* Quick Actions */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {quickActions.map((action) => (
          <button
            key={action.label}
            onClick={() => onNavigate(action.tab)}
            className={`glass-panel p-4 rounded-xl flex items-center gap-3 hover:scale-[1.02] transition-all duration-200 group border border-slate-800/50`}
          >
            <div className={`w-10 h-10 rounded-xl bg-gradient-to-br ${action.color} flex items-center justify-center text-white shadow-lg group-hover:shadow-xl transition`}>
              {action.icon}
            </div>
            <span className="text-sm font-semibold text-slate-300 group-hover:text-white transition">{action.label}</span>
            <ChevronRight size={14} className="ml-auto text-slate-600 group-hover:text-slate-400 transition" />
          </button>
        ))}
      </div>

      {/* Recent Products and Alerts side by side */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Recent Products */}
        <div className="glass-panel p-6 rounded-2xl">
          <h3 className="text-lg font-bold mb-4 flex items-center gap-2">
            <Package size={18} className="text-blue-400" />
            Recent Products
          </h3>
          {products && products.length > 0 ? (
            <div className="space-y-3">
              {products.map((p: any) => (
                <div key={p.id} className="flex items-center justify-between p-3 rounded-xl bg-slate-900/30 border border-slate-800/50 hover:border-slate-700/50 transition">
                  <div>
                    <p className="text-sm font-semibold text-white">{p.name}</p>
                    <p className="text-[10px] text-slate-500 font-mono">{p.sku}</p>
                  </div>
                  <div className="text-right">
                    <p className="text-sm font-bold text-white">${p.sellingPrice?.toFixed(2)}</p>
                    <p className={`text-[10px] font-semibold ${(p.totalStock || 0) <= 10 ? 'text-amber-400' : 'text-emerald-400'}`}>
                      {p.totalStock || 0} in stock
                    </p>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-slate-500 text-sm text-center py-8">No products registered yet.</p>
          )}
        </div>

        {/* Recent Alerts */}
        <div className="glass-panel p-6 rounded-2xl">
          <h3 className="text-lg font-bold mb-4 flex items-center gap-2">
            <Bell size={18} className="text-amber-400" />
            Recent Alerts
          </h3>
          {alerts && alerts.length > 0 ? (
            <div className="space-y-3">
              {alerts.slice(0, 5).map((alert: any) => (
                <div key={alert.id} className={`p-3 rounded-xl border transition ${
                  alert.isRead 
                    ? 'bg-slate-900/20 border-slate-800/30 opacity-60' 
                    : 'bg-red-500/5 border-red-500/20'
                }`}>
                  <div className="flex items-start gap-3">
                    <AlertTriangle size={14} className={alert.severity === 'CRITICAL' ? 'text-red-400 mt-0.5' : 'text-amber-400 mt-0.5'} />
                    <div className="flex-1 min-w-0">
                      <p className="text-xs font-semibold text-white truncate">{alert.message}</p>
                      <p className="text-[10px] text-slate-500 mt-0.5">{alert.type} • {alert.severity}</p>
                    </div>
                    {!alert.isRead && <span className="w-2 h-2 rounded-full bg-red-400 mt-1.5 flex-shrink-0"></span>}
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-slate-500 text-sm text-center py-8">No alerts — all systems operational.</p>
          )}
        </div>
      </div>
    </div>
  );
}

/* ─── Metric Card ─── */
function MetricCard({ title, value, subtitle, icon, color }: any) {
  const colorClasses: Record<string, string> = {
    blue: 'bg-blue-500/10 border-blue-500/20 text-blue-400',
    purple: 'bg-purple-500/10 border-purple-500/20 text-purple-400',
    emerald: 'bg-emerald-500/10 border-emerald-500/20 text-emerald-400',
    amber: 'bg-amber-500/10 border-amber-500/20 text-amber-400',
  };
  const subtitleColor: Record<string, string> = {
    blue: 'text-blue-400', purple: 'text-purple-400', emerald: 'text-emerald-400', amber: 'text-amber-400'
  };

  return (
    <div className="glass-panel p-6 rounded-2xl flex items-center justify-between relative overflow-hidden group">
      <div className={`absolute top-0 right-0 w-24 h-24 ${colorClasses[color]?.split(' ')[0]?.replace('/10', '/5')} rounded-bl-full group-hover:scale-125 transition-transform duration-300`}></div>
      <div>
        <p className="text-slate-400 text-xs font-semibold uppercase tracking-wider">{title}</p>
        <h3 className="text-2xl font-bold mt-1 text-white">{value}</h3>
        <p className={`${subtitleColor[color]} text-xs mt-1.5 flex items-center gap-1`}>
          <TrendingUp size={12} />
          <span>{subtitle}</span>
        </p>
      </div>
      <div className={`w-12 h-12 rounded-xl ${colorClasses[color]} border flex items-center justify-center`}>
        {icon}
      </div>
    </div>
  );
}

/* ─────────────────────────────────────────────
   Suppliers Page Component
   ───────────────────────────────────────────── */
function SuppliersPage({ backendUrl }: { backendUrl: string }) {
  const [suppliers, setSuppliers] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchSuppliers = async () => {
      try {
        const token = localStorage.getItem('token');
        const res = await axios.get(`${backendUrl}/api/suppliers`, {
          headers: { Authorization: `Bearer ${token}` }
        });
        setSuppliers(res.data.data || []);
      } catch {
        // API might not be available
      } finally {
        setLoading(false);
      }
    };
    fetchSuppliers();
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">Supplier Directory</h1>
        <p className="text-slate-400 text-sm mt-1">Manage vendors, track deliveries, and maintain supplier relationships.</p>
      </div>

      {loading ? (
        <div className="flex justify-center items-center h-64 text-slate-400">Loading suppliers...</div>
      ) : suppliers.length > 0 ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {suppliers.map((supplier: any) => (
            <div key={supplier.id} className="glass-panel p-6 rounded-2xl hover:border-slate-700/50 transition-all group">
              <div className="flex items-start justify-between mb-4">
                <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-cyan-500 to-blue-600 flex items-center justify-center text-white font-bold shadow-lg">
                  {supplier.companyName?.charAt(0) || 'S'}
                </div>
                <div className="flex items-center gap-1 px-2 py-1 rounded-full bg-emerald-500/10 border border-emerald-500/20">
                  <span className="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
                  <span className="text-[10px] font-semibold text-emerald-400 uppercase">Active</span>
                </div>
              </div>
              <h3 className="text-base font-bold text-white">{supplier.companyName}</h3>
              <p className="text-xs text-slate-500 mt-0.5">{supplier.contactPerson || 'N/A'}</p>
              <div className="mt-4 space-y-2 text-xs text-slate-400">
                <div className="flex items-center gap-2">
                  <span className="text-slate-500">✉</span>
                  <span>{supplier.email || 'N/A'}</span>
                </div>
                <div className="flex items-center gap-2">
                  <span className="text-slate-500">📞</span>
                  <span>{supplier.phone || 'N/A'}</span>
                </div>
              </div>
              {supplier.rating && (
                <div className="mt-4 flex items-center gap-2">
                  <div className="flex gap-0.5">
                    {[1,2,3,4,5].map(s => (
                      <span key={s} className={`text-xs ${s <= Math.round(supplier.rating) ? 'text-amber-400' : 'text-slate-700'}`}>★</span>
                    ))}
                  </div>
                  <span className="text-[10px] text-slate-500">{supplier.rating.toFixed(1)}</span>
                </div>
              )}
            </div>
          ))}
        </div>
      ) : (
        <div className="glass-panel p-12 rounded-2xl text-center">
          <Truck size={40} className="mx-auto text-slate-600 mb-4" />
          <h3 className="text-lg font-bold text-slate-400">No Suppliers Found</h3>
          <p className="text-sm text-slate-500 mt-1">Supplier data will populate once the backend is running.</p>
        </div>
      )}
    </div>
  );
}

/* ─────────────────────────────────────────────
   Alerts Page Component
   ───────────────────────────────────────────── */
function AlertsPage({ alerts, onRefresh }: { alerts: any[], onRefresh: () => void }) {
  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">Notification Center</h1>
          <p className="text-slate-400 text-sm mt-1">System alerts, low-stock warnings, and expiry notifications.</p>
        </div>
        <button onClick={onRefresh} className="px-4 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-sm flex items-center gap-2 border border-slate-700 transition">
          Refresh
        </button>
      </div>

      {alerts.length > 0 ? (
        <div className="space-y-3">
          {alerts.map((alert: any) => {
            const severityColors: Record<string, string> = {
              CRITICAL: 'border-red-500/30 bg-red-500/5',
              WARNING: 'border-amber-500/30 bg-amber-500/5',
              INFO: 'border-blue-500/20 bg-blue-500/5',
            };
            const iconColors: Record<string, string> = {
              CRITICAL: 'text-red-400',
              WARNING: 'text-amber-400',
              INFO: 'text-blue-400',
            };

            return (
              <div key={alert.id} className={`glass-panel p-5 rounded-2xl border ${severityColors[alert.severity] || severityColors.INFO} ${alert.isRead ? 'opacity-50' : ''}`}>
                <div className="flex items-start gap-4">
                  <div className={`w-10 h-10 rounded-xl bg-slate-900 border border-slate-800 flex items-center justify-center flex-shrink-0 ${iconColors[alert.severity] || iconColors.INFO}`}>
                    <AlertTriangle size={18} />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2 mb-1">
                      <span className="text-[10px] px-2 py-0.5 rounded-full bg-slate-800 text-slate-400 font-semibold uppercase">{alert.type}</span>
                      <span className="text-[10px] px-2 py-0.5 rounded-full bg-slate-800 text-slate-400 font-semibold uppercase">{alert.severity}</span>
                      {!alert.isRead && <span className="w-2 h-2 rounded-full bg-red-400 animate-pulse"></span>}
                    </div>
                    <p className="text-sm text-white font-medium">{alert.message}</p>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      ) : (
        <div className="glass-panel p-16 rounded-2xl text-center">
          <Bell size={48} className="mx-auto text-slate-700 mb-4" />
          <h3 className="text-xl font-bold text-slate-400">All Clear</h3>
          <p className="text-sm text-slate-500 mt-2">No active alerts. Your systems are running smoothly.</p>
        </div>
      )}
    </div>
  );
}

/* ─────────────────────────────────────────────
   Settings Page Component
   ───────────────────────────────────────────── */
function SettingsPage({ user }: { user: any }) {
  const roleName = user.role?.replace('ROLE_', '') || 'USER';
  return (
    <div className="space-y-6 max-w-2xl">
      <div>
        <h1 className="text-3xl font-bold bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">Account Settings</h1>
        <p className="text-slate-400 text-sm mt-1">Manage your profile and system preferences.</p>
      </div>

      <div className="glass-panel p-6 rounded-2xl space-y-6">
        {/* Profile Info */}
        <div className="flex items-center gap-5">
          <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-emerald-500 to-cyan-500 flex items-center justify-center text-white text-2xl font-bold shadow-lg shadow-emerald-500/20">
            {user.username?.charAt(0).toUpperCase() || 'U'}
          </div>
          <div>
            <h3 className="text-xl font-bold">{user.username}</h3>
            <p className="text-sm text-slate-400">{user.email}</p>
            <div className="flex items-center gap-2 mt-1">
              <span className="px-2 py-0.5 rounded-full bg-blue-500/10 border border-blue-500/20 text-blue-400 text-[10px] font-semibold uppercase">{roleName}</span>
              <span className="px-2 py-0.5 rounded-full bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-[10px] font-semibold uppercase">Active</span>
            </div>
          </div>
        </div>

        <hr className="border-slate-800" />

        {/* System Info */}
        <div className="space-y-4">
          <h4 className="text-sm font-bold text-slate-300 uppercase tracking-wider">System Information</h4>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {[
              { label: 'Platform', value: 'StockFlow AI v1.0.0' },
              { label: 'Backend', value: 'Spring Boot 3 / Java 21' },
              { label: 'Database', value: 'PostgreSQL 16' },
              { label: 'Cache', value: 'Redis 7' },
              { label: 'Message Queue', value: 'RabbitMQ 3' },
              { label: 'AI Engine', value: 'Python FastAPI / scikit-learn' },
            ].map((item) => (
              <div key={item.label} className="p-3 rounded-xl bg-slate-900/30 border border-slate-800/50">
                <p className="text-[10px] text-slate-500 uppercase tracking-wider">{item.label}</p>
                <p className="text-sm text-white font-semibold mt-0.5">{item.value}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export default App;
