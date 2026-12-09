import React, { useState, useEffect } from 'react';
import { Product, ProductStatus } from '@/types';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { Input } from '@/components/common/Input';
import { Select } from '@/components/common/Select';
import { useCategoryStore } from '@/store/useCategoryStore';
import { MAIN_CATALOG_MENU } from '@/constants/catalogMenu';

interface ProductFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSubmit: (data: Omit<Product, 'id' | 'createdAt' | 'salesCount' | 'rating'>) => void;
  initialData?: Product | null;
}

export const ProductFormModal: React.FC<ProductFormModalProps> = ({
  isOpen,
  onClose,
  onSubmit,
  initialData,
}) => {
  const { categories } = useCategoryStore();

  const [name, setName] = useState('');
  const [sku, setSku] = useState('');
  const [category, setCategory] = useState('');
  const [subCategory, setSubCategory] = useState('');
  const [brand, setBrand] = useState('');
  const [gender, setGender] = useState<'MALE' | 'FEMALE' | 'UNISEX' | 'KIDS'>('UNISEX');
  const [price, setPrice] = useState<number | ''>('');
  const [originalPrice, setOriginalPrice] = useState<number | ''>('');
  const [stock, setStock] = useState<number | ''>('');
  const [status, setStatus] = useState<ProductStatus>('in_stock');
  const [image, setImage] = useState('');
  const [description, setDescription] = useState('');

  // Validation errors
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (initialData) {
      setName(initialData.name);
      setSku(initialData.sku);
      setCategory(initialData.category);
      setSubCategory(initialData.subCategory || '');
      setBrand(initialData.brand || '');
      setGender(initialData.gender || 'UNISEX');
      setPrice(initialData.price);
      setOriginalPrice(initialData.originalPrice || '');
      setStock(initialData.stock);
      setStatus(initialData.status);
      setImage(initialData.image);
      setDescription(initialData.description);
    } else {
      setName('');
      setSku(`SKU-${Math.floor(1000 + Math.random() * 9000)}`);
      setCategory(categories[0]?.name || 'Áo');
      setSubCategory('');
      setBrand('');
      setGender('UNISEX');
      setPrice('');
      setOriginalPrice('');
      setStock(50);
      setStatus('in_stock');
      setImage(
        'https://images.unsplash.com/photo-1539533018447-63fcce2678e3?w=500&auto=format&fit=crop&q=60'
      );
      setDescription('');
    }
    setErrors({});
  }, [initialData, isOpen, categories]);

  const activeCatalog = MAIN_CATALOG_MENU.find(
    (m) => m.key.toLowerCase() === (category || '').toLowerCase()
  );

  const validate = () => {
    const newErrors: Record<string, string> = {};
    if (!name.trim() || name.trim().length < 3) {
      newErrors.name = 'Tên sản phẩm phải có ít nhất 3 ký tự';
    }
    if (!sku.trim()) newErrors.sku = 'Vui lòng nhập mã SKU';
    if (!price || Number(price) <= 0) newErrors.price = 'Giá bán phải lớn hơn 0đ';
    if (stock === '' || Number(stock) < 0) newErrors.stock = 'Tồn kho không được nhỏ hơn 0';
    if (Number(stock) === 0 && status !== 'out_of_stock') {
      newErrors.stock = 'Trạng thái Còn hàng yêu cầu số lượng tồn kho > 0';
    }
    if (!image.trim()) newErrors.image = 'Vui lòng cung cấp link hình ảnh';
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate()) return;

    const stockNum = Number(stock);
    let computedStatus: ProductStatus = status;
    if (stockNum === 0) computedStatus = 'out_of_stock';
    else if (stockNum <= 5) computedStatus = 'low_stock';
    else computedStatus = 'in_stock';

    onSubmit({
      name: name.trim(),
      sku: sku.trim().toUpperCase(),
      category: category || categories[0]?.name || 'Áo',
      subCategory: subCategory.trim() || undefined,
      brand: brand.trim() || undefined,
      gender,
      price: Number(price),
      originalPrice: originalPrice ? Number(originalPrice) : undefined,
      stock: stockNum,
      status: computedStatus,
      image: image.trim(),
      description: description.trim(),
    });

    onClose();
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={initialData ? 'Chỉnh sửa sản phẩm' : 'Thêm sản phẩm mới'}
      description="Điền thông tin chi tiết của sản phẩm thời trang"
      size="lg"
      footer={
        <>
          <Button variant="outline" onClick={onClose} type="button">
            Hủy bỏ
          </Button>
          <Button onClick={handleSubmit} type="submit">
            {initialData ? 'Lưu thay đổi' : 'Tạo sản phẩm'}
          </Button>
        </>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Input
            label="Tên sản phẩm *"
            placeholder="Ví dụ: Áo Blazer Nữ Cổ Vest..."
            value={name}
            onChange={(e) => setName(e.target.value)}
            error={errors.name}
          />
          <Input
            label="Mã SKU *"
            placeholder="BLZ-001"
            value={sku}
            onChange={(e) => setSku(e.target.value)}
            error={errors.sku}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Select
            label="Danh mục ngành hàng *"
            value={category}
            onChange={(e) => {
              setCategory(e.target.value);
              setSubCategory('');
            }}
          >
            {categories.map((c) => (
              <option key={c.id} value={c.name}>
                {c.name}
              </option>
            ))}
          </Select>

          <Select
            label="Loại sản phẩm chi tiết"
            value={subCategory}
            onChange={(e) => setSubCategory(e.target.value)}
          >
            <option value="">-- Chọn loại chi tiết --</option>
            {(activeCatalog?.subOptions || []).map((sub) => (
              <option key={sub} value={sub}>
                {sub}
              </option>
            ))}
          </Select>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <Input
            label="Thương hiệu"
            placeholder="Ví dụ: Coolmate, Nike, Adidas..."
            value={brand}
            onChange={(e) => setBrand(e.target.value)}
          />

          <Select
            label="Giới tính"
            value={gender}
            onChange={(e) =>
              setGender(e.target.value as 'MALE' | 'FEMALE' | 'UNISEX' | 'KIDS')
            }
          >
            <option value="UNISEX">Unisex</option>
            <option value="MALE">Nam</option>
            <option value="FEMALE">Nữ</option>
            <option value="KIDS">Trẻ em</option>
          </Select>

          <Select
            label="Trạng thái ban đầu"
            value={status}
            onChange={(e) => {
              const nextStatus = e.target.value as ProductStatus;
              setStatus(nextStatus);
              if (nextStatus === 'in_stock' && Number(stock || 0) === 0) {
                setStock(10);
              } else if (nextStatus === 'low_stock' && (Number(stock || 0) === 0 || Number(stock) > 5)) {
                setStock(5);
              } else if (nextStatus === 'out_of_stock') {
                setStock(0);
              }
            }}
          >
            <option value="in_stock">Còn hàng (In Stock)</option>
            <option value="low_stock">Sắp hết hàng (Low Stock)</option>
            <option value="out_of_stock">Hết hàng (Out of Stock)</option>
          </Select>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <Input
            label="Giá bán thực tế (VND) *"
            type="number"
            placeholder="1250000"
            value={price}
            onChange={(e) => setPrice(e.target.value === '' ? '' : Number(e.target.value))}
            error={errors.price}
          />
          <Input
            label="Giá niêm yết (Gốc)"
            type="number"
            placeholder="1500000"
            value={originalPrice}
            onChange={(e) =>
              setOriginalPrice(e.target.value === '' ? '' : Number(e.target.value))
            }
          />
          <Input
            label="Số lượng tồn kho *"
            type="number"
            placeholder="50"
            value={stock}
            onChange={(e) => {
              if (e.target.value === '') {
                setStock('');
                return;
              }
              const nextStock = Math.max(0, Number(e.target.value));
              setStock(nextStock);
              if (nextStock === 0) setStatus('out_of_stock');
              else if (nextStock <= 5) setStatus('low_stock');
              else setStatus('in_stock');
            }}
            error={errors.stock}
          />
        </div>

        <div>
          <Input
            label="Link ảnh sản phẩm (URL) *"
            placeholder="https://images.unsplash.com/..."
            value={image}
            onChange={(e) => setImage(e.target.value)}
            error={errors.image}
          />
          {image && (
            <div className="mt-2 flex items-center gap-3">
              <span className="text-xs text-slate-500">Xem trước ảnh:</span>
              <img
                src={image}
                alt="Preview"
                className="h-14 w-14 rounded-[10px] object-cover border border-slate-200 dark:border-slate-800"
                onError={(e) => {
                  (e.target as HTMLImageElement).src =
                    'https://via.placeholder.com/150?text=No+Image';
                }}
              />
            </div>
          )}
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
            Mô tả chi tiết sản phẩm
          </label>
          <textarea
            rows={3}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Mô tả chất liệu, kiểu dáng, cách phối đồ và bảo quản..."
            className="w-full rounded-[11px] border border-slate-200 bg-white p-3 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-100"
          />
        </div>
      </form>
    </Modal>
  );
};

