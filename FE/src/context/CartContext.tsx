import React, { createContext, useContext, useEffect, useState } from 'react';

export interface CartItem {
  id: string | number;
  productId: string | number;
  name: string;
  price: number;
  originalPrice?: number;
  quantity: number;
  sizeId?: number;
  size?: string;
  color?: string;
  thumbnail: string;
}

interface CartContextType {
  items: CartItem[];
  totalCount: number;
  subTotal: number;
  addToCart: (item: Omit<CartItem, 'id'>) => void;
  updateQuantity: (id: string | number, qty: number) => void;
  removeItem: (id: string | number) => void;
  clearCart: () => void;
}

const CartContext = createContext<CartContextType | undefined>(undefined);

export const CartProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [items, setItems] = useState<CartItem[]>(() => {
    try {
      const saved = localStorage.getItem('fashion_cart');
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });

  useEffect(() => {
    localStorage.setItem('fashion_cart', JSON.stringify(items));
  }, [items]);

  const totalCount = items.reduce((acc, item) => acc + item.quantity, 0);
  const subTotal = items.reduce((acc, item) => acc + item.price * item.quantity, 0);

  const addToCart = (newItem: Omit<CartItem, 'id'>) => {
    setItems((prev) => {
      const existing = prev.find(
        (i) =>
          i.productId === newItem.productId &&
          i.sizeId === newItem.sizeId &&
          i.size === newItem.size &&
          i.color === newItem.color
      );
      if (existing) {
        return prev.map((i) =>
          i === existing ? { ...i, quantity: i.quantity + newItem.quantity } : i
        );
      }
      return [...prev, { ...newItem, id: `cart-${Date.now()}` }];
    });
  };

  const updateQuantity = (id: string | number, qty: number) => {
    if (qty <= 0) {
      removeItem(id);
      return;
    }
    setItems((prev) => prev.map((i) => (i.id === id ? { ...i, quantity: qty } : i)));
  };

  const removeItem = (id: string | number) => {
    setItems((prev) => prev.filter((i) => i.id !== id));
  };

  const clearCart = () => {
    setItems([]);
  };

  return (
    <CartContext.Provider
      value={{
        items,
        totalCount,
        subTotal,
        addToCart,
        updateQuantity,
        removeItem,
        clearCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};

export const useCart = (): CartContextType => {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used within CartProvider');
  return ctx;
};

