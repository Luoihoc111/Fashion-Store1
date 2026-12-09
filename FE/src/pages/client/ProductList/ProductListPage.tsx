import React, { useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ClientFilterSidebar, ProductCard } from '@/components/client';
import { ClientProduct } from '@/types';
import { productService } from '@/services';
import { mapProductToClient } from '@/lib/mappers';
import { isInnerwearProduct } from '@/constants/catalogMenu';

function normalizeText(value: string): string {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase()
    .trim();
}

export const ProductListPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const keyword = searchParams.get('keyword') || '';
  const categoryParam = searchParams.get('category') || searchParams.get('cat') || 'all';
  const subParam = searchParams.get('sub') || '';
  const brandParam = searchParams.get('brand') || '';
  const genderParam = searchParams.get('gender') || '';
  const saleParam = searchParams.get('sale') === 'true';

  const [products, setProducts] = useState<ClientProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const [sortBy, setSortBy] = useState('popular');
  const [priceRange, setPriceRange] = useState('all');
  const PAGE_STEP = 12;
  const [visibleCount, setVisibleCount] = useState(PAGE_STEP);

  useEffect(() => {
    setVisibleCount(PAGE_STEP);
  }, [keyword, categoryParam, subParam, brandParam, genderParam, saleParam, priceRange, sortBy]);

  useEffect(() => {
    setLoading(true);
    let minPrice = 0;
    let maxPrice = 0;
    if (priceRange === 'under-500') maxPrice = 500000;
    else if (priceRange === '500-1000') {
      minPrice = 500000;
      maxPrice = 1000000;
    } else if (priceRange === 'over-1000') {
      minPrice = 1000000;
    }

    const sortParam =
      sortBy === 'price-desc' ? 'price_desc' : sortBy === 'price-asc' ? 'asc' : 'asc';

    productService
      .search({
        keyword: keyword || 'ALL',
        minPrice,
        maxPrice,
        sortBy: sortParam,
        page: 0,
        limit: 200,
      })
      .then((res) => {
        setProducts((res.data || []).map(mapProductToClient));
      })
      .catch(() => setProducts([]))
      .finally(() => setLoading(false));
  }, [keyword, priceRange, sortBy]);

  const handleSelectCat = (cat: string) => {
    const next = new URLSearchParams(searchParams);
    next.delete('cat');
    next.delete('sub');
    next.delete('brand');
    if (cat === 'all') {
      next.delete('category');
      next.delete('gender');
    } else {
      next.set('category', cat);
    }
    setSearchParams(next);
  };

  const handleSelectSub = (sub: string) => {
    const next = new URLSearchParams(searchParams);
    if (!sub) next.delete('sub');
    else next.set('sub', sub);
    setSearchParams(next);
  };

  const handleSelectBrand = (brand: string) => {
    const next = new URLSearchParams(searchParams);
    if (!brand) next.delete('brand');
    else next.set('brand', brand);
    setSearchParams(next);
  };

  const handleSelectGender = (gender: string) => {
    const next = new URLSearchParams(searchParams);
    if (!gender) next.delete('gender');
    else next.set('gender', gender);
    setSearchParams(next);
  };

  const handleToggleSale = (nextSale: boolean) => {
    const next = new URLSearchParams(searchParams);
    if (nextSale) next.set('sale', 'true');
    else next.delete('sale');
    setSearchParams(next);
  };

  const filtered = useMemo(() => {
    const normCat = normalizeText(categoryParam);
    const normSub = normalizeText(subParam);
    const normBrand = normalizeText(brandParam);

    const matched = products.filter((p) => {
      if (saleParam && !(p.originalPrice > p.price)) {
        return false;
      }

      if (normCat && normCat !== 'all') {
        const prodCat = normalizeText(p.category || '');
        if (!prodCat.includes(normCat)) {
          return false;
        }
      }

      if (normSub) {
        const prodSub = normalizeText(p.subCategory || '');
        const prodName = normalizeText(p.name || '');
        if (!prodSub.includes(normSub) && !prodName.includes(normSub)) {
          return false;
        }
      }

      if (normBrand) {
        const prodBrand = normalizeText(p.brand || '');
        const prodName = normalizeText(p.name || '');
        if (!prodBrand.includes(normBrand) && !prodName.includes(normBrand)) {
          return false;
        }
      }

      if (genderParam) {
        if (p.gender && p.gender !== genderParam && p.gender !== 'UNISEX') {
          return false;
        }
      }

      return true;
    });

    // Always place innerwear/underwear items at the bottom of the list
    return [...matched].sort(
      (a, b) => Number(isInnerwearProduct(a.name)) - Number(isInnerwearProduct(b.name))
    );
  }, [products, categoryParam, subParam, brandParam, genderParam, saleParam]);

  const titleParts: string[] = [];
  if (categoryParam !== 'all') titleParts.push(categoryParam);
  if (subParam) titleParts.push(subParam);
  if (brandParam) titleParts.push(brandParam);
  if (genderParam) {
    titleParts.push(genderParam === 'MALE' ? 'Nam' : genderParam === 'FEMALE' ? 'Nữ' : 'Unisex');
  }
  if (saleParam) titleParts.push('Đang SALE');

  const pageHeading = keyword
    ? `Kết quả tìm kiếm cho "${keyword}"`
    : titleParts.length > 0
    ? titleParts.join(' • ')
    : 'Tất cả sản phẩm thời trang';

  return (
    <div className="max-w-7xl mx-auto px-6 py-8">
      {/* Header */}
      <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">{pageHeading}</h2>
          <p className="text-xs text-slate-500 mt-1">
            {loading ? 'Đang tải sản phẩm...' : `Tìm thấy ${filtered.length} sản phẩm phù hợp`}
          </p>
        </div>
        {(categoryParam !== 'all' || subParam || brandParam || genderParam || saleParam || keyword) && (
          <button
            type="button"
            onClick={() => {
              setPriceRange('all');
              setSearchParams({});
            }}
            className="text-xs font-bold text-blue-600 hover:underline"
          >
            Xóa bộ lọc
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-4 gap-8">
        {/* Filter Sidebar (1 col) */}
        <ClientFilterSidebar
          selectedCat={categoryParam}
          onSelectCat={handleSelectCat}
          selectedSub={subParam}
          onSelectSub={handleSelectSub}
          selectedBrand={brandParam}
          onSelectBrand={handleSelectBrand}
          selectedGender={genderParam}
          onSelectGender={handleSelectGender}
          priceRange={priceRange}
          onSelectPriceRange={setPriceRange}
          onlySale={saleParam}
          onToggleSale={handleToggleSale}
        />

        {/* Product Grid (3 cols) */}
        <div className="lg:col-span-3 space-y-6">
          <div className="flex items-center justify-between bg-slate-50 p-3 rounded-xl border border-slate-200 text-xs">
            <span className="font-semibold text-slate-600">Sắp xếp theo:</span>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value)}
              className="bg-white border border-slate-200 rounded-lg px-3 py-1.5 font-semibold text-slate-700 focus:outline-none focus:border-blue-600"
            >
              <option value="popular">Phổ biến nhất</option>
              <option value="price-asc">Giá: Thấp đến Cao</option>
              <option value="price-desc">Giá: Cao đến Thấp</option>
              <option value="newest">Mới nhất 2026</option>
            </select>
          </div>

          {!loading && filtered.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-200 bg-slate-50 p-12 text-center space-y-3">
              <p className="text-sm font-bold text-slate-700">
                Không tìm thấy sản phẩm phù hợp với bộ lọc hiện tại
              </p>
              <button
                type="button"
                onClick={() => {
                  setPriceRange('all');
                  setSearchParams({});
                }}
                className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-bold text-white hover:bg-blue-600 transition"
              >
                Xem tất cả sản phẩm
              </button>
            </div>
          ) : (
            <>
              <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-6">
                {filtered.slice(0, visibleCount).map((p) => (
                  <ProductCard key={p.id} product={p} showRating={false} />
                ))}
              </div>

              {filtered.length > PAGE_STEP && (
                <div className="pt-6 flex flex-col items-center gap-3">
                  {visibleCount < filtered.length ? (
                    <button
                      type="button"
                      onClick={() => setVisibleCount((c) => c + PAGE_STEP)}
                      className="border border-slate-900 bg-white px-8 py-3 text-xs font-bold text-slate-900 hover:bg-slate-900 hover:text-white transition"
                    >
                      Xem thêm sản phẩm
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => setVisibleCount(PAGE_STEP)}
                      className="border border-slate-300 bg-white px-6 py-2.5 text-xs font-bold text-slate-600 hover:border-slate-900 hover:text-slate-900 transition"
                    >
                      Thu gọn
                    </button>
                  )}

                  <div className="w-48 h-1 bg-slate-200 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-slate-900 transition-all duration-300"
                      style={{
                        width: `${Math.min(
                          100,
                          (Math.min(visibleCount, filtered.length) / filtered.length) * 100
                        )}%`,
                      }}
                    />
                  </div>
                  <p className="text-xs font-medium text-slate-500">
                    {Math.min(visibleCount, filtered.length)} / {filtered.length}
                  </p>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
};
