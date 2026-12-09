import React, { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Flame,
  Sparkles,
} from 'lucide-react';
import { ProductCard } from '@/components/client';
import { ClientProduct } from '@/types';
import { productService } from '@/services';
import { mapProductToClient } from '@/lib/mappers';
import { isInnerwearProduct, MAIN_CATALOG_MENU } from '@/constants/catalogMenu';

function normalizeText(value: string): string {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase()
    .trim();
}

export const HomePage: React.FC = () => {
  const [selectedFilter, setSelectedFilter] = useState<string>('ALL');
  const [favorites, setFavorites] = useState<Record<string, boolean>>({});
  const [products, setProducts] = useState<ClientProduct[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    productService
      .search({ keyword: 'ALL', page: 0, limit: 200 })
      .then((res) => {
        setProducts((res.data || []).map(mapProductToClient));
      })
      .catch(() => {
        setProducts([]);
      })
      .finally(() => setLoading(false));
  }, []);

  const toggleFav = (id: string) => {
    setFavorites((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  const categories = useMemo(
    () => [
      { key: 'ALL', name: 'Tất cả' },
      ...MAIN_CATALOG_MENU.map((m) => ({
        key: m.key,
        name: m.key,
      })),
      { key: 'SALE', name: 'Đang giảm giá' },
    ],
    []
  );

  const filteredProducts = useMemo(() => {
    const base = products.filter((p) => {
      if (isInnerwearProduct(p.name)) return false;
      if (selectedFilter === 'ALL') return true;
      if (selectedFilter === 'SALE') {
        return p.originalPrice > p.price;
      }
      const target = normalizeText(selectedFilter);
      const prodCat = normalizeText(p.category || '');
      const prodName = normalizeText(p.name || '');
      return prodCat.includes(target) || prodName.includes(target);
    });

    if (selectedFilter === 'ALL') {
      // Feature a balanced showcase prioritizing shirts, pants & jackets with real images
      const rank = (p: ClientProduct) => {
        const sub = (p.subCategory || '').toLowerCase();
        if (sub.includes('áo khoác')) return 0;
        if (sub.includes('polo') || sub.includes('áo thun')) return 1;
        if (sub.includes('quần short') || sub.includes('jogger') || sub.includes('jean')) return 2;
        if (sub.includes('hoodie') || sub.includes('dài tay')) return 3;
        if (p.category === 'Giày') return 5;
        return 4;
      };
      return [...base].sort((a, b) => rank(a) - rank(b));
    }

    return base;
  }, [products, selectedFilter]);

  const displayedProducts = filteredProducts.slice(0, 8);

  const viewAllHref =
    selectedFilter === 'ALL'
      ? '/products'
      : selectedFilter === 'SALE'
      ? '/products?sale=true'
      : `/products?category=${encodeURIComponent(selectedFilter)}`;

  return (
    <div className="space-y-12">
      {/* 1. HERO SECTION */}
      <section className="relative bg-[#1a1a1a] text-white overflow-hidden">
        <div className="max-w-7xl mx-auto px-6 py-20 lg:py-28 grid grid-cols-1 lg:grid-cols-2 gap-12 items-center">
          <div className="space-y-6">
            <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-1.5 text-xs font-bold tracking-widest text-slate-200">
              <Sparkles className="h-3.5 w-3.5 text-amber-400" />
              <span>THU ĐÔNG 2026</span>
            </div>

            <div className="space-y-2">
              <h1 className="text-4xl sm:text-6xl font-black tracking-tight leading-tight">
                FALL / WINTER '26
              </h1>
              <h2 className="text-3xl sm:text-5xl font-black tracking-tight text-slate-400">
                NEW COLLECTION
              </h2>
            </div>

            <p className="text-sm text-slate-300 max-w-lg leading-relaxed">
              Bộ sưu tập thời trang Thu Đông 2026 với những thiết kế hiện đại, chất liệu len cashmere, phao lông vũ chống thấm cao cấp.
            </p>

            <div className="pt-2 flex flex-wrap items-center gap-4">
              <Link
                to="/products"
                className="inline-flex items-center gap-2 rounded-full bg-white px-8 py-3.5 text-xs font-extrabold text-slate-900 shadow-xl hover:bg-slate-100 transition transform hover:-translate-y-0.5"
              >
                <span>MUA NGAY</span>
                <ArrowRight className="h-4 w-4" />
              </Link>
              <button
                type="button"
                onClick={() => setSelectedFilter('SALE')}
                className="inline-flex items-center gap-2 rounded-full border border-white/30 px-6 py-3.5 text-xs font-bold text-white hover:bg-white/10 transition"
              >
                <span>KHÁM PHÁ SALE -50%</span>
              </button>
            </div>
          </div>

          {/* Hero Visual Mockup */}
          <div className="grid grid-cols-3 gap-4 p-4 rounded-3xl bg-white/5 border border-white/10">
            <div className="rounded-2xl bg-slate-800/80 p-6 flex flex-col items-center justify-center text-center shadow-lg aspect-[3/4]">
              <span className="text-6xl">🧥</span>
              <p className="mt-4 text-xs font-bold text-slate-200">#Puffer Jacket</p>
              <p className="text-[10px] text-amber-400 mt-1">Giảm 35%</p>
            </div>
            <div className="rounded-2xl bg-slate-800/80 p-6 flex flex-col items-center justify-center text-center shadow-lg aspect-[3/4] translate-y-4">
              <span className="text-6xl">👗</span>
              <p className="mt-4 text-xs font-bold text-slate-200">#Maxi Dress</p>
              <p className="text-[10px] text-rose-400 mt-1">Mới ra mắt</p>
            </div>
            <div className="rounded-2xl bg-slate-800/80 p-6 flex flex-col items-center justify-center text-center shadow-lg aspect-[3/4]">
              <span className="text-6xl">👖</span>
              <p className="mt-4 text-xs font-bold text-slate-200">#Slimfit Jean</p>
              <p className="text-[10px] text-emerald-400 mt-1">Bán chạy nhất</p>
            </div>
          </div>
        </div>
      </section>

      {/* 2. INLINE PRODUCT SHOWCASE */}
      <section className="max-w-7xl mx-auto px-6 space-y-6">
        {/* Inline Filtered Header (Minimal Coolmate-style) */}
        <div className="flex flex-wrap items-baseline justify-between gap-4 pb-2">
          <div className="flex flex-wrap items-baseline gap-6 sm:gap-8">
            <h3 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-slate-900">
              Sản phẩm nổi bật
            </h3>
            <div className="flex flex-wrap items-baseline gap-5">
              {categories.map((c) => {
                const isSelected = selectedFilter === c.key;
                return (
                  <button
                    key={c.key}
                    type="button"
                    onClick={() => setSelectedFilter(c.key)}
                    className={`text-sm transition ${
                      isSelected
                        ? 'font-bold text-slate-900'
                        : 'font-medium text-slate-400 hover:text-slate-700'
                    }`}
                  >
                    {c.name}
                  </button>
                );
              })}
            </div>
          </div>

          <Link
            to={viewAllHref}
            className="inline-flex items-center gap-1.5 rounded-sm border border-slate-200 px-4 py-1.5 text-xs font-bold text-slate-700 hover:border-slate-900 hover:text-slate-900 transition self-center"
          >
            <span>Xem tất cả</span>
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>

        {/* Product Grid Directly Below */}
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-6">
          {loading ? (
            <div className="col-span-full py-12 text-center text-sm text-slate-400">
              Đang tải sản phẩm...
            </div>
          ) : displayedProducts.length === 0 ? (
            <div className="col-span-full rounded-2xl border border-dashed border-slate-200 bg-slate-50 py-12 px-6 text-center space-y-3">
              <p className="text-sm font-bold text-slate-700">
                Hiện chưa có sản phẩm nào trong mục "{selectedFilter === 'SALE' ? 'Đang giảm giá' : selectedFilter}".
              </p>
              <button
                type="button"
                onClick={() => setSelectedFilter('ALL')}
                className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-bold text-white hover:bg-blue-600 transition"
              >
                Xem tất cả sản phẩm
              </button>
            </div>
          ) : (
            displayedProducts.map((p) => (
              <ProductCard
                key={p.id}
                product={p}
                isFavorite={!!favorites[p.id]}
                onToggleFavorite={toggleFav}
              />
            ))
          )}
        </div>
      </section>

      {/* 3. FLASH SALE BANNER */}
      <section className="max-w-7xl mx-auto px-6 pb-12">
        <button
          type="button"
          onClick={() => setSelectedFilter('SALE')}
          className="w-full text-left rounded-2xl bg-rose-50 border border-rose-200 p-6 flex flex-col md:flex-row items-center justify-between gap-4 hover:bg-rose-100/70 transition"
        >
          <div className="flex items-center gap-4">
            <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-rose-600 text-white shadow-md shadow-rose-500/30">
              <Flame className="h-6 w-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 className="text-lg font-black text-rose-700">FLASH SALE HÔM NAY</h3>
                <span className="rounded-full bg-rose-600 px-2.5 py-0.5 text-[10px] font-extrabold text-white">
                  UP TO 50%
                </span>
              </div>
              <p className="text-xs text-rose-900/80 mt-0.5">
                Nhấn để xem ngay các sản phẩm đang giảm giá trong hôm nay
              </p>
            </div>
          </div>

          {/* Countdown Clock */}
          <div className="flex items-center gap-2">
            <span className="text-xs font-bold text-rose-800">Kết thúc sau:</span>
            <div className="flex items-center gap-1.5 text-xs font-black">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-rose-600 text-white">02</div>
              <span className="text-rose-600 font-bold">:</span>
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-rose-600 text-white">15</div>
              <span className="text-rose-600 font-bold">:</span>
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-rose-600 text-white">30</div>
            </div>
          </div>
        </button>
      </section>
    </div>
  );
};
