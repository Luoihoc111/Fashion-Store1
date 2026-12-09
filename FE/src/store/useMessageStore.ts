import { create } from 'zustand';
import { Conversation, MessageItem } from '@/types';

interface MessageState {
  conversations: Conversation[];
  activeConversationId: string;
  searchQuery: string;

  setActiveConversationId: (id: string) => void;
  setSearchQuery: (query: string) => void;
  sendMessage: (conversationId: string, text: string) => void;
  markAsRead: (conversationId: string) => void;
}

export const useMessageStore = create<MessageState>((set) => ({
  conversations: [],
  activeConversationId: '',
  searchQuery: '',

  setActiveConversationId: (id) => {
    set({ activeConversationId: id });
    // Auto mark as read
    set((state) => ({
      conversations: state.conversations.map((c) =>
        c.id === id ? { ...c, unreadCount: 0 } : c
      ),
    }));
  },

  setSearchQuery: (searchQuery) => set({ searchQuery }),

  sendMessage: (conversationId, text) => {
    const now = new Date();
    const timeStr = `${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}`;
    const newMsg: MessageItem = {
      id: `m-${Date.now()}`,
      sender: 'admin',
      text,
      timestamp: timeStr,
    };

    set((state) => ({
      conversations: state.conversations.map((c) => {
        if (c.id === conversationId) {
          return {
            ...c,
            lastMessage: text,
            lastMessageTime: timeStr,
            messages: [...c.messages, newMsg],
          };
        }
        return c;
      }),
    }));
  },

  markAsRead: (conversationId) => {
    set((state) => ({
      conversations: state.conversations.map((c) =>
        c.id === conversationId ? { ...c, unreadCount: 0 } : c
      ),
    }));
  },
}));

