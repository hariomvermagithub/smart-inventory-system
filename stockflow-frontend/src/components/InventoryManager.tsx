import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { Search, Plus, RotateCw, AlertTriangle } from 'lucide-react';

interface InventoryManagerProps {
  backendUrl: string;
}

export default function InventoryManager({ backendUrl }: InventoryManagerProps) {
  const [products, setProducts] = useState<any[]>([]);
  const [categories, setCategories] = useState<any[]>([]);
  const [suppliers, setSuppliers] = useState<any[]>([]);
  
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [error, setError] = useState('');

  // Update Stock Modal State
  const [showStockModal, setShowStockModal] = useState(false);
  const [selectedProduct, setSelectedProduct] = useState<any>(null);
  const [stockQty, setStockQty] = useState(0);
  const [stockReason, setStockReason] = useState('Manual restock');

  // Add Product Modal State
  const [showAddModal, setShowAddModal] = useState(false);
  const [newProdName, setNewProdName] = useState('');
  const [newProdSku, setNewProdSku] = useState('');
  const [newProdBarcode, setNewProdBarcode] = useState('');
  const [newProdPurchasePrice, setNewProdPurchasePrice] = useState(0.0);
  const [newProdSellingPrice, setNewProdSellingPrice] = useState(0.0);
  const [newProdGst, setNewProdGst] = useState(18.0);
  const [newProdCategory, setNewProdCategory] = useState('');
  const [newProdSupplier, setNewProdSupplier] = useState('');
  const [newProdExpiry, setNewProdExpiry] = useState('');

  const fetchInventory = async () => {
    setLoading(true);
    setError('');
    const token = localStorage.getItem('token');
    const headers = { Authorization: `Bearer ${token}` };

    // Fetch products — this is the critical call; failure shows the error banner
    try {
      const res = await axios.get(`${backendUrl}/api/products?query=${searchQuery}`, { headers });
      setProducts(res.data.data.content || []);
    } catch (err: any) {
      setError('Failed to fetch inventory items.');
      setLoading(false);
      return; // stop here; no point fetching categories/suppliers if auth is broken
    }

    // Fetch categories — non-fatal: CategoryController returns a flat array (not paginated)
    try {
      const catRes = await axios.get(`${backendUrl}/api/categories`, { headers });
      // CategoryController returns ApiResponse<List<CategoryResponse>> — flat array, no .content
      setCategories(catRes.data.data || []);
    } catch (err: any) {
      console.warn('Could not load categories:', err.response?.data?.message || err.message);
      setCategories([]);
    }

    // Fetch suppliers — non-fatal
    try {
      const supRes = await axios.get(`${backendUrl}/api/suppliers`, { headers });
      setSuppliers(supRes.data.data || []);
    } catch (err: any) {
      console.warn('Could not load suppliers:', err.response?.data?.message || err.message);
      setSuppliers([]);
    }

    setLoading(false);
  };

  useEffect(() => {
    fetchInventory();
  }, [searchQuery]);

  const handleUpdateStockSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedProduct) return;
    try {
      const token = localStorage.getItem('token');
      // POST mapping to /api/inventory/product/{productId}/update-stock
      await axios.post(`${backendUrl}/api/inventory/product/${selectedProduct.id}/update-stock`, {
        warehouseId: 1, // Central Warehouse A (id 1)
        quantity: stockQty,
        reason: stockReason
      }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      setShowStockModal(false);
      setStockQty(0);
      fetchInventory();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to adjust stock levels.');
    }
  };

  const handleAddProductSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const token = localStorage.getItem('token');
      await axios.post(`${backendUrl}/api/products`, {
        name: newProdName,
        sku: newProdSku,
        barcode: newProdBarcode || undefined,
        purchasePrice: newProdPurchasePrice,
        sellingPrice: newProdSellingPrice,
        gstPercentage: newProdGst,
        categoryId: newProdCategory ? parseInt(newProdCategory) : undefined,
        supplierId: newProdSupplier ? parseInt(newProdSupplier) : undefined,
        expiryDate: newProdExpiry || undefined
      }, {
        headers: { Authorization: `Bearer ${token}` }
      });
      
      // Reset form
      setNewProdName('');
      setNewProdSku('');
      setNewProdBarcode('');
      setNewProdPurchasePrice(0.0);
      setNewProdSellingPrice(0.0);
      setNewProdCategory('');
      setNewProdSupplier('');
      setNewProdExpiry('');
      setShowAddModal(false);
      fetchInventory();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to create new product.');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">
            Smart Inventory Manager
          </h1>
          <p className="text-slate-400 text-sm mt-1">Manage standard stock listings, check barcode QR mapping, and update stock counts.</p>
        </div>
        <button
          onClick={() => setShowAddModal(true)}
          className="px-5 py-2.5 bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-500 hover:to-purple-500 rounded-xl text-sm font-semibold tracking-wide flex items-center gap-2 transition glow-btn"
        >
          <Plus size={16} />
          Add Product
        </button>
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-red-500/10 border border-red-500/20 text-red-400 text-sm">
          {error}
        </div>
      )}

      {/* Lookup Bar */}
      <div className="glass-panel p-5 rounded-2xl flex gap-3">
        <div className="relative flex-1">
          <span className="absolute left-4 top-3 text-slate-500"><Search size={16} /></span>
          <input
            type="text"
            placeholder="Search items by SKU, Name or Barcode..."
            className="w-full pl-11 pr-4 py-2.5 rounded-xl glass-input text-sm"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
          />
        </div>
        <button
          onClick={fetchInventory}
          className="px-4 py-2.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 rounded-xl text-sm transition"
        >
          Search
        </button>
      </div>

      {/* Grid inventory list */}
      {loading ? (
        <div className="flex justify-center items-center h-64">
          <RotateCw className="animate-spin text-blue-500 mr-2" size={24} />
          <span>Syncing inventory...</span>
        </div>
      ) : (
        <div className="glass-panel rounded-2xl overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-800 bg-slate-900/50 text-slate-400 text-xs font-semibold uppercase tracking-wider">
                  <th className="p-4">Product Details</th>
                  <th className="p-4">SKU / Barcode</th>
                  <th className="p-4">Purchase Price</th>
                  <th className="p-4">Selling Price</th>
                  <th className="p-4">Current Stock</th>
                  <th className="p-4 text-center">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800 text-sm">
                {products.map((p) => {
                  const isLow = p.totalStock <= 10;
                  return (
                    <tr key={p.id} className="hover:bg-slate-900/20 transition">
                      <td className="p-4">
                        <div className="font-semibold text-white">{p.name}</div>
                        <span className="text-xs text-slate-500">{p.categoryName || 'No Category'}</span>
                      </td>
                      <td className="p-4">
                        <span className="font-mono text-slate-300 block text-xs">{p.sku}</span>
                        <span className="text-[10px] text-slate-500 block mt-0.5">Barcode: {p.barcode || 'N/A'}</span>
                      </td>
                      <td className="p-4 font-medium text-slate-300">${p.purchasePrice?.toFixed(2)}</td>
                      <td className="p-4 font-medium text-slate-300">
                        ${p.sellingPrice?.toFixed(2)}
                        <span className="text-[10px] text-slate-500 block">+{p.gstPercentage}% GST</span>
                      </td>
                      <td className="p-4">
                        <div className="flex items-center gap-2">
                          <span className={`font-bold ${isLow ? 'text-amber-400' : 'text-emerald-400'}`}>
                            {p.totalStock ?? 0} units
                          </span>
                          {isLow && (
                            <span className="text-amber-500" title="Low Stock Warn"><AlertTriangle size={14} /></span>
                          )}
                        </div>
                      </td>
                      <td className="p-4">
                        <div className="flex justify-center gap-2">
                          <button
                            onClick={() => {
                              setSelectedProduct(p);
                              setShowStockModal(true);
                            }}
                            className="px-3 py-1.5 bg-blue-600/10 hover:bg-blue-600/20 border border-blue-500/20 rounded-lg text-blue-400 text-xs font-semibold transition"
                          >
                            Update Stock
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* UPDATE STOCK MODAL */}
      {showStockModal && selectedProduct && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="glass-panel max-w-md w-full rounded-2xl p-6 relative">
            <h3 className="text-lg font-bold mb-1">Adjust Stock Count</h3>
            <p className="text-xs text-slate-400 mb-4">Adjust inventory levels for "{selectedProduct.name}".</p>

            <form onSubmit={handleUpdateStockSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-400 uppercase mb-2">Quantity Adjustment</label>
                <input
                  type="number"
                  required
                  placeholder="e.g. 50 (to add) or -10 (to subtract)"
                  className="w-full px-3 py-2 rounded-xl glass-input text-sm"
                  value={stockQty}
                  onChange={(e) => setStockQty(parseInt(e.target.value) || 0)}
                />
                <span className="text-[10px] text-slate-500 mt-1 block">Use positive numbers to restock, negative numbers to adjust losses.</span>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 uppercase mb-2">Reason</label>
                <input
                  type="text"
                  required
                  className="w-full px-3 py-2 rounded-xl glass-input text-sm"
                  value={stockReason}
                  onChange={(e) => setStockReason(e.target.value)}
                />
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setShowStockModal(false)}
                  className="px-4 py-2 bg-slate-800 hover:bg-slate-700 rounded-xl text-sm transition"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-blue-600 hover:bg-blue-500 rounded-xl text-sm font-semibold transition"
                >
                  Confirm Adjustment
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ADD PRODUCT MODAL */}
      {showAddModal && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4 overflow-y-auto">
          <div className="glass-panel max-w-lg w-full rounded-2xl p-6 relative my-8">
            <h3 className="text-xl font-bold mb-1">Create New Product</h3>
            <p className="text-xs text-slate-400 mb-6">Specify product pricing, taxation and linked suppliers.</p>

            <form onSubmit={handleAddProductSubmit} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Product Name</label>
                  <input
                    type="text"
                    required
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm"
                    value={newProdName}
                    onChange={(e) => setNewProdName(e.target.value)}
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">SKU Code</label>
                  <input
                    type="text"
                    required
                    placeholder="e.g. ELEC-IPHONE15"
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm"
                    value={newProdSku}
                    onChange={(e) => setNewProdSku(e.target.value)}
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Barcode (Optional)</label>
                  <input
                    type="text"
                    placeholder="Leave empty to fallback to SKU"
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm"
                    value={newProdBarcode}
                    onChange={(e) => setNewProdBarcode(e.target.value)}
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Expiry Date (Optional)</label>
                  <input
                    type="date"
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm"
                    value={newProdExpiry}
                    onChange={(e) => setNewProdExpiry(e.target.value)}
                  />
                </div>
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Purchase ($)</label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm text-right"
                    value={newProdPurchasePrice}
                    onChange={(e) => setNewProdPurchasePrice(parseFloat(e.target.value) || 0)}
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Selling ($)</label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm text-right"
                    value={newProdSellingPrice}
                    onChange={(e) => setNewProdSellingPrice(parseFloat(e.target.value) || 0)}
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">GST Rate (%)</label>
                  <input
                    type="number"
                    required
                    className="w-full px-3 py-2 rounded-xl glass-input text-sm text-right"
                    value={newProdGst}
                    onChange={(e) => setNewProdGst(parseFloat(e.target.value) || 18.0)}
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Category</label>
                  <select
                    className="w-full px-3 py-2.5 rounded-xl glass-input text-sm"
                    value={newProdCategory}
                    onChange={(e) => setNewProdCategory(e.target.value)}
                    required
                  >
                    <option value="">Select Category</option>
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>{c.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-400 uppercase mb-1.5">Supplier</label>
                  <select
                    className="w-full px-3 py-2.5 rounded-xl glass-input text-sm"
                    value={newProdSupplier}
                    onChange={(e) => setNewProdSupplier(e.target.value)}
                    required
                  >
                    <option value="">Select Supplier</option>
                    {suppliers.map((s) => (
                      <option key={s.id} value={s.id}>{s.companyName}</option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="flex justify-end gap-3 pt-4 border-t border-slate-800">
                <button
                  type="button"
                  onClick={() => setShowAddModal(false)}
                  className="px-4 py-2 bg-slate-800 hover:bg-slate-700 rounded-xl text-sm transition"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-5 py-2 bg-gradient-to-r from-blue-600 to-purple-600 hover:from-blue-500 hover:to-purple-500 rounded-xl text-sm font-semibold transition shadow-lg glow-btn"
                >
                  Create Product
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
