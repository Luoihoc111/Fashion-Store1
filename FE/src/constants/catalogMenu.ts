export interface SubCategoryItem {
  label: string;
  query: string;
  paramKey?: 'sub' | 'brand' | 'gender' | 'sale';
}

export interface MegaMenuColumn {
  title: string;
  titleLink?: string;
  items: SubCategoryItem[];
}

export interface MainCategoryConfig {
  key: 'Áo' | 'Quần' | 'Giày';
  label: string;
  path: string;
  columns: MegaMenuColumn[];
  subOptions: string[];
  brandOptions?: string[];
}

export const MAIN_CATALOG_MENU: MainCategoryConfig[] = [
  {
    key: 'Áo',
    label: 'ÁO',
    path: '/products?category=Áo',
    subOptions: [
      'Áo Khoác',
      'Áo Dài Tay & Hoodies',
      'Áo Thun',
      'Áo Polo & Sơ Mi',
      'Áo Tanktop',
      'Áo in bản quyền',
    ],
    columns: [
      {
        title: 'TẤT CẢ ĐỒ ÁO',
        titleLink: '/products?category=Áo',
        items: [
          { label: 'Tất cả áo', query: '' },
          { label: 'Áo đang giảm giá', query: 'true', paramKey: 'sale' },
        ],
      },
      {
        title: 'LOẠI ÁO',
        titleLink: '/products?category=Áo',
        items: [
          { label: 'Tất cả áo', query: '' },
          { label: 'Áo Khoác', query: 'Áo Khoác', paramKey: 'sub' },
          { label: 'Áo Dài Tay & Hoodies', query: 'Áo Dài Tay & Hoodies', paramKey: 'sub' },
          { label: 'Áo Thun', query: 'Áo Thun', paramKey: 'sub' },
          { label: 'Áo Polo & Sơ Mi', query: 'Áo Polo & Sơ Mi', paramKey: 'sub' },
          { label: 'Áo Tanktop', query: 'Áo Tanktop', paramKey: 'sub' },
          { label: 'Áo in bản quyền', query: 'Áo in bản quyền', paramKey: 'sub' },
        ],
      },
      {
        title: 'THEO GIỚI TÍNH',
        items: [
          { label: 'Áo Nam', query: 'MALE', paramKey: 'gender' },
          { label: 'Áo Nữ', query: 'FEMALE', paramKey: 'gender' },
          { label: 'Unisex', query: 'UNISEX', paramKey: 'gender' },
        ],
      },
    ],
  },
  {
    key: 'Quần',
    label: 'QUẦN',
    path: '/products?category=Quần',
    subOptions: [
      'Quần Short',
      'Quần Jean & Kaki',
      'Quần Jogger & Pants',
    ],
    columns: [
      {
        title: 'TẤT CẢ ĐỒ QUẦN',
        titleLink: '/products?category=Quần',
        items: [
          { label: 'Tất cả quần', query: '' },
          { label: 'Quần đang giảm giá', query: 'true', paramKey: 'sale' },
        ],
      },
      {
        title: 'LOẠI QUẦN',
        titleLink: '/products?category=Quần',
        items: [
          { label: 'Tất cả quần', query: '' },
          { label: 'Quần Short', query: 'Quần Short', paramKey: 'sub' },
          { label: 'Quần Jean & Kaki', query: 'Quần Jean & Kaki', paramKey: 'sub' },
          { label: 'Quần Jogger & Pants', query: 'Quần Jogger & Pants', paramKey: 'sub' },
        ],
      },
      {
        title: 'THEO GIỚI TÍNH',
        items: [
          { label: 'Quần Nam', query: 'MALE', paramKey: 'gender' },
          { label: 'Quần Nữ', query: 'FEMALE', paramKey: 'gender' },
          { label: 'Unisex', query: 'UNISEX', paramKey: 'gender' },
        ],
      },
    ],
  },
  {
    key: 'Giày',
    label: 'GIÀY',
    path: '/products?category=Giày',
    subOptions: [
      'Giày Sneaker & Thời trang',
      'Giày Chạy bộ',
      'Giày Thể thao & Sân tập',
    ],
    brandOptions: ['Nike', 'Adidas', 'Puma', 'Asics'],
    columns: [
      {
        title: 'TẤT CẢ GIÀY',
        titleLink: '/products?category=Giày',
        items: [
          { label: 'Tất cả giày', query: '' },
          { label: 'Giày đang giảm giá', query: 'true', paramKey: 'sale' },
        ],
      },
      {
        title: 'DÒNG GIÀY',
        titleLink: '/products?category=Giày',
        items: [
          { label: 'Tất cả dòng giày', query: '' },
          { label: 'Giày Sneaker & Thời trang', query: 'Giày Sneaker & Thời trang', paramKey: 'sub' },
          { label: 'Giày Chạy bộ', query: 'Giày Chạy bộ', paramKey: 'sub' },
          { label: 'Giày Thể thao & Sân tập', query: 'Giày Thể thao & Sân tập', paramKey: 'sub' },
        ],
      },
      {
        title: 'THƯƠNG HIỆU',
        items: [
          { label: 'Giày Nike', query: 'Nike', paramKey: 'brand' },
          { label: 'Giày Adidas', query: 'Adidas', paramKey: 'brand' },
          { label: 'Giày Puma', query: 'Puma', paramKey: 'brand' },
          { label: 'Giày Asics', query: 'Asics', paramKey: 'brand' },
        ],
      },
    ],
  },
];

export function buildCategoryFilterUrl(
  categoryKey: string,
  item: SubCategoryItem
): string {
  const params = new URLSearchParams();
  params.set('category', categoryKey);
  if (item.paramKey && item.query) {
    params.set(item.paramKey, item.query);
  }
  return `/products?${params.toString()}`;
}

export function isInnerwearProduct(name?: string): boolean {
  if (!name) return false;
  const n = name
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase();
  return (
    n.includes('quan lot') ||
    n.includes('trunk') ||
    n.includes('brief') ||
    n.includes('boxer') ||
    n.includes('mac trong') ||
    n.includes('long tights')
  );
}

