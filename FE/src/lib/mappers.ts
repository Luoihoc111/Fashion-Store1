import {
  Category,
  ClientOrder,
  ClientProduct,
  Customer,
  Order,
  OrderStatus,
  PaymentMethod,
  PaymentStatus,
  Product,
  ProductStatus,
} from '@/types';
import {
  ProductApiResponse,
  OrderApiResponse,
  CategoryApiResponse,
  UserApiResponse,
} from '@/services';
import { resolveImageUrl } from '@/lib/utils';

export function mapProductToClient(p: ProductApiResponse): ClientProduct {
  const hasStockInfo = p.total_stock !== undefined || p.in_stock !== undefined;
  const stock = p.total_stock ?? (p.in_stock === false ? 0 : 99);
  let status: ClientProduct['status'] = 'active';
  if (p.active === false) status = 'draft';
  else if (hasStockInfo && (stock <= 0 || p.in_stock === false)) status = 'out_of_stock';
  else if (hasStockInfo && stock <= 5) status = 'low_stock';

  const mappedSizes = (p.sizes || [])
    .filter((s) => s.id != null)
    .map((s) => ({
      id: Number(s.id ?? s.size_id),
      name: s.name || s.size_name || 'Standard',
      color: s.color,
      total: Number(s.total ?? s.stock ?? s.quantity ?? 0),
    }));

  return {
    id: String(p.id),
    name: p.name,
    sku: `SP-${p.id}`,
    category: p.category_name || 'Thời trang',
    price: p.display_price ?? p.price,
    originalPrice: p.price,
    stock,
    status,
    thumbnail: p.thumbnail ? resolveImageUrl(p.thumbnail) : '👕',
    variants: mappedSizes.map((s) => s.name).filter(Boolean).join(', ') || 'S, M, L',
    description: p.description,
    images: (p.images || []).map((img) => resolveImageUrl(img)),
    sizes: mappedSizes,
    color: p.color,
    material: p.material,
    brand: p.brand || '',
    subCategory: p.sub_category || '',
    gender: p.gender,
  };
}

export function mapProductToAdmin(p: ProductApiResponse): Product {
  const stock = p.total_stock ?? 0;
  let status: ProductStatus = 'in_stock';
  if (stock <= 0 || p.in_stock === false) status = 'out_of_stock';
  else if (stock <= 5) status = 'low_stock';

  return {
    id: String(p.id),
    name: p.name,
    sku: `SP-${p.id}`,
    category: p.category_name || 'Thời trang',
    subCategory: p.sub_category || '',
    brand: p.brand || '',
    gender: p.gender,
    price: p.display_price ?? p.price,
    originalPrice: p.price,
    stock,
    status,
    image: resolveImageUrl(p.thumbnail),
    description: p.description || '',
    salesCount: 0,
    rating: 5,
    createdAt: p.created_at || new Date().toISOString(),
  };
}

export function mapCategoryToAdmin(c: CategoryApiResponse): Category {
  return {
    id: String(c.id),
    name: c.name,
    slug: c.name.toLowerCase().replace(/\s+/g, '-'),
    description: '',
    productCount: 0,
    status: c.active ? 'active' : 'inactive',
    icon: '🏷️',
    createdAt: c.created_at || new Date().toISOString(),
  };
}

function normalizeOrderStatus(status?: string): OrderStatus {
  const s = (status || 'pending').toLowerCase();
  if (s === 'processing' || s === 'confirmed') return 'processing';
  if (s === 'shipped' || s === 'shipping') return 'shipped';
  if (s === 'delivered' || s === 'completed') return 'delivered';
  if (s === 'cancelled' || s === 'canceled') return 'cancelled';
  return 'pending';
}

export function mapOrderToAdmin(o: OrderApiResponse): Order {
  const payStatus = (o.payment_status || 'UNPAID').toLowerCase() as PaymentStatus;
  const methodRaw = (o.payment_method || 'cod').toLowerCase();
  let paymentMethod: PaymentMethod = 'cod';
  if (methodRaw.includes('vnpay')) paymentMethod = 'vnpay';
  else if (methodRaw.includes('card')) paymentMethod = 'credit_card';
  else if (methodRaw.includes('bank') || methodRaw.includes('vietqr')) paymentMethod = 'bank_transfer';

  return {
    id: String(o.id),
    orderNumber: `DH-${o.id}`,
    customerName: o.fullname,
    customerEmail: o.email,
    customerPhone: o.phone_number,
    customerAddress: o.shipping_address || o.address,
    items: (o.order_details || []).map((d) => ({
      id: String(d.id),
      productId: String(d.product_id || d.id),
      productName: d.product_name || 'Sản phẩm',
      productImage: d.product_thumbnail || '',
      price: d.price,
      quantity: d.number_of_products,
      size: d.size,
      color: d.color,
    })),
    subtotal: o.total_money + (o.coupon_discount || 0),
    discount: o.coupon_discount || 0,
    shippingFee: 0,
    total: o.total_money,
    status: normalizeOrderStatus(o.status),
    paymentStatus: payStatus,
    paymentMethod,
    notes: o.note,
    createdAt: o.order_date || new Date().toISOString(),
    updatedAt: o.order_date || new Date().toISOString(),
  };
}

export function mapOrderToClient(o: OrderApiResponse): ClientOrder {
  const s = (o.status || 'pending').toLowerCase();
  let status: ClientOrder['status'] = 'pending';
  if (s === 'processing' || s === 'confirmed') status = 'processing';
  else if (s === 'shipped' || s === 'shipping') status = 'shipping';
  else if (s === 'delivered' || s === 'completed') status = 'completed';
  else if (s === 'cancelled' || s === 'canceled') status = 'cancelled';

  return {
    id: String(o.id),
    orderCode: `DH-${o.id}`,
    customerName: o.fullname,
    customerPhone: o.phone_number,
    itemsSummary:
      (o.order_details || [])
        .map((d) => `${d.product_name || 'Sản phẩm'} x${d.number_of_products}`)
        .join(', ') || 'Đơn hàng thời trang',
    totalAmount: o.total_money,
    status,
    paymentStatus: o.payment_status,
    paymentGateway: o.payment_gateway,
    createdAt: o.order_date || '',
    paymentMethod: o.payment_method || 'COD',
    shippingAddress: o.shipping_address || o.address,
  };
}

export function mapUserToCustomer(u: UserApiResponse): Customer {
  return {
    id: String(u.id),
    name: u.fullname,
    email: '',
    phone: u.phone_number,
    avatar: '',
    tier: 'Bronze',
    status: u.is_active ? 'active' : 'blocked',
    totalOrders: 0,
    totalSpent: 0,
    lastOrderDate: u.updated_at || '',
    address: u.address || '',
    joinedAt: u.created_at || new Date().toISOString(),
  };
}
