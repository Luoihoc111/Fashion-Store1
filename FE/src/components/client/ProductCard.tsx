import React from 'react';
import { Link } from 'react-router-dom';
import { Heart, ShoppingBag, Star } from 'lucide-react';
import { ClientProduct } from '@/types';
import { useCart } from '@/context';
import { productService } from '@/services';
import { toast } from '@/store';

interface ProductCardProps {
  product: ClientProduct;
  isFavorite?: boolean;
  onToggleFavorite?: (id: string) => void;
  showRating?: boolean;
}

/**
 * Reusable product card component for client storefront grids.
 */
export const ProductCard: React.FC<ProductCardProps> = ({
  product,
  isFavorite = false,
  onToggleFavorite,
  showRating = true,
}) => {
  const { addToCart } = useCart();

  const handleAddToCart = async () => {
    let chosenSizeId = product.sizes?.find((s) => s.total > 0)?.id ?? product.sizes?.[0]?.id;
    let chosenSizeName =
      product.sizes?.find((s) => s.id === chosenSizeId)?.name ?? 'L';

    if (!chosenSizeId) {
      try {
        const detail = await productService.getById(product.id);
        const sizes = detail.sizes || [];
        const picked = sizes.find((s) => (s.total ?? s.stock ?? 0) > 0) || sizes[0];
        if (picked?.id) {
          chosenSizeId = picked.id;
          chosenSizeName = picked.name || picked.size_name || 'L';
        }
      } catch {
        // Fallback to product-only item; BE will auto-resolve if available
      }
    }

    addToCart({
      productId: product.id,
      name: product.name,
      price: product.price,
      originalPrice: product.originalPrice,
      quantity: 1,
      sizeId: chosenSizeId,
      size: chosenSizeName,
      thumbnail: product.thumbnail,
    });
    toast.success(`Đã thêm "${product.name}" vào giỏ hàng!`);
  };

  return (
    <div className="group rounded-2xl border border-slate-200 bg-white p-4 shadow-sm hover:shadow-xl transition flex flex-col justify-between">
      {/* Photo & Badge */}
      <div className="relative rounded-xl bg-slate-100 aspect-square flex items-center justify-center text-6xl shadow-inner overflow-hidden">
        <Link to={`/products/${product.id}`} className="h-full w-full flex items-center justify-center">
          {product.thumbnail.startsWith('http') || product.thumbnail.startsWith('/') ? (
            <img
              src={product.thumbnail}
              alt={product.name}
              className="h-full w-full object-cover transform group-hover:scale-110 transition duration-300"
            />
          ) : (
            <span className="transform group-hover:scale-110 transition duration-300">
              {product.thumbnail}
            </span>
          )}
        </Link>

        {product.originalPrice > product.price && (
          <span className="absolute top-2.5 left-2.5 rounded-md bg-rose-600 px-2 py-0.5 text-[10px] font-bold text-white shadow-sm">
            SALE
          </span>
        )}

        {onToggleFavorite && (
          <button
            type="button"
            onClick={() => onToggleFavorite(product.id)}
            aria-label="Yêu thích"
            className="absolute top-2.5 right-2.5 flex h-8 w-8 items-center justify-center rounded-full bg-white/90 text-slate-600 shadow-sm hover:text-rose-600 transition"
          >
            <Heart className={`h-4 w-4 ${isFavorite ? 'fill-rose-600 text-rose-600' : ''}`} />
          </button>
        )}
      </div>

      {/* Details */}
      <div className="mt-4 space-y-2">
        <p className="text-[11px] font-medium text-slate-400">{product.category}</p>
        <Link
          to={`/products/${product.id}`}
          className="block font-bold text-sm text-slate-900 group-hover:text-blue-600 transition line-clamp-1"
        >
          {product.name}
        </Link>

        {showRating && (
          <div className="flex items-center gap-1 text-amber-500 text-xs">
            <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />
            <span className="font-bold text-slate-700">4.9</span>
            <span className="text-[11px] text-slate-400">(128 đánh giá)</span>
          </div>
        )}

        <div className="flex items-baseline gap-2 pt-1">
          <span className="text-base font-black text-slate-900">
            {product.price.toLocaleString('vi-VN')}đ
          </span>
          {product.originalPrice > product.price && (
            <span className="text-xs text-slate-400 line-through">
              {product.originalPrice.toLocaleString('vi-VN')}đ
            </span>
          )}
        </div>
      </div>

      {/* Add to Cart Button */}
      <div className="mt-4 pt-3 border-t border-slate-100">
        <button
          type="button"
          onClick={handleAddToCart}
          className="w-full flex items-center justify-center gap-2 rounded-xl bg-slate-900 py-2.5 text-xs font-bold text-white shadow-sm hover:bg-blue-600 transition"
        >
          <ShoppingBag className="h-4 w-4" />
          <span>Thêm vào giỏ</span>
        </button>
      </div>
    </div>
  );
};
