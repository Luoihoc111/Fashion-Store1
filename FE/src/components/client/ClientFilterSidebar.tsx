import React from 'react';
import { Filter, Flame } from 'lucide-react';
import { MAIN_CATALOG_MENU } from '@/constants/catalogMenu';

interface ClientFilterSidebarProps {
  selectedCat: string;
  onSelectCat: (cat: string) => void;
  selectedSub?: string;
  onSelectSub?: (sub: string) => void;
  selectedBrand?: string;
  onSelectBrand?: (brand: string) => void;
  selectedGender?: string;
  onSelectGender?: (gender: string) => void;
  priceRange: string;
  onSelectPriceRange: (range: string) => void;
  onlySale?: boolean;
  onToggleSale?: (onlySale: boolean) => void;
}

const PRICE_RANGES = [
  { key: 'all', label: 'Tất cả mức giá' },
  { key: 'under-500', label: 'Dưới 500.000đ' },
  { key: '500-1000', label: '500.000đ - 1.000.000đ' },
  { key: 'over-1000', label: 'Trên 1.000.000đ' },
];

const GENDER_OPTIONS = [
  { key: '', label: 'Tất cả giới tính' },
  { key: 'MALE', label: 'Nam' },
  { key: 'FEMALE', label: 'Nữ' },
  { key: 'UNISEX', label: 'Unisex' },
];

/**
 * Filter sidebar for the client product listing page (Áo / Quần / Giày).
 */
export const ClientFilterSidebar: React.FC<ClientFilterSidebarProps> = ({
  selectedCat,
  onSelectCat,
  selectedSub = '',
  onSelectSub,
  selectedBrand = '',
  onSelectBrand,
  selectedGender = '',
  onSelectGender,
  priceRange,
  onSelectPriceRange,
  onlySale = false,
  onToggleSale,
}) => {
  const activeCatConfig = MAIN_CATALOG_MENU.find(
    (m) => m.key.toLowerCase() === selectedCat.toLowerCase()
  );

  return (
    <div className="space-y-6">
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-6">
        <h3 className="font-bold text-sm text-slate-900 flex items-center gap-2">
          <Filter className="h-4 w-4" />
          <span>Bộ lọc tìm kiếm</span>
        </h3>

        {/* Main Categories: Áo, Quần, Giày */}
        <div>
          <label className="block text-xs font-bold text-slate-700 uppercase mb-2">
            Danh mục chính
          </label>
          <div className="space-y-1 text-xs text-slate-600">
            {['all', ...MAIN_CATALOG_MENU.map((m) => m.key)].map((c) => {
              const isSelected = selectedCat.toLowerCase() === c.toLowerCase();
              return (
                <button
                  key={c}
                  type="button"
                  onClick={() => onSelectCat(c)}
                  className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                    isSelected ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                  }`}
                >
                  {c === 'all' ? 'Tất cả sản phẩm' : c}
                </button>
              );
            })}
          </div>
        </div>

        {/* Sub-categories depending on selected main category */}
        {activeCatConfig && onSelectSub && (
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase mb-2">
              Loại {activeCatConfig.key}
            </label>
            <div className="space-y-1 text-xs text-slate-600">
              <button
                type="button"
                onClick={() => onSelectSub('')}
                className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                  !selectedSub ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                }`}
              >
                Tất cả {activeCatConfig.key.toLowerCase()}
              </button>
              {activeCatConfig.subOptions.map((sub) => {
                const isSelected = selectedSub.toLowerCase() === sub.toLowerCase();
                return (
                  <button
                    key={sub}
                    type="button"
                    onClick={() => onSelectSub(sub)}
                    className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                      isSelected ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                    }`}
                  >
                    {sub}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {/* Shoe Brands when Giày is active */}
        {activeCatConfig?.brandOptions && onSelectBrand && (
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase mb-2">
              Thương hiệu
            </label>
            <div className="space-y-1 text-xs text-slate-600">
              <button
                type="button"
                onClick={() => onSelectBrand('')}
                className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                  !selectedBrand ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                }`}
              >
                Tất cả thương hiệu
              </button>
              {activeCatConfig.brandOptions.map((brand) => {
                const isSelected = selectedBrand.toLowerCase() === brand.toLowerCase();
                return (
                  <button
                    key={brand}
                    type="button"
                    onClick={() => onSelectBrand(brand)}
                    className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                      isSelected ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                    }`}
                  >
                    {brand}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {/* Gender filter when Áo or Quần is selected */}
        {(selectedCat === 'Áo' || selectedCat === 'Quần') && onSelectGender && (
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase mb-2">
              Giới tính
            </label>
            <div className="space-y-1 text-xs text-slate-600">
              {GENDER_OPTIONS.map((g) => (
                <button
                  key={g.key || 'all'}
                  type="button"
                  onClick={() => onSelectGender(g.key)}
                  className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                    selectedGender === g.key ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                  }`}
                >
                  {g.label}
                </button>
              ))}
            </div>
          </div>
        )}

        {/* Sale Filter */}
        {onToggleSale && (
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase mb-2">
              Khuyến mãi
            </label>
            <button
              type="button"
              onClick={() => onToggleSale(!onlySale)}
              className={`flex items-center gap-2 w-full text-left py-2 px-2.5 rounded-lg text-xs transition border ${
                onlySale
                  ? 'border-rose-300 bg-rose-50 text-rose-700 font-bold'
                  : 'border-slate-200 text-slate-600 hover:bg-slate-50'
              }`}
            >
              <Flame className={`h-3.5 w-3.5 ${onlySale ? 'text-rose-600' : 'text-slate-400'}`} />
              <span>Chỉ xem sản phẩm đang SALE</span>
            </button>
          </div>
        )}

        {/* Price Filter */}
        <div>
          <label className="block text-xs font-bold text-slate-700 uppercase mb-2">
            Khoảng giá
          </label>
          <div className="space-y-1 text-xs text-slate-600">
            {PRICE_RANGES.map((pr) => (
              <button
                key={pr.key}
                type="button"
                onClick={() => onSelectPriceRange(pr.key)}
                className={`block w-full text-left py-1.5 px-2.5 rounded-lg transition ${
                  priceRange === pr.key ? 'bg-blue-50 text-blue-600 font-bold' : 'hover:bg-slate-50'
                }`}
              >
                {pr.label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
