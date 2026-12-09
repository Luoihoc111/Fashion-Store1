import React, { useState } from 'react';
import { useMessageStore } from '@/store/useMessageStore';
import { Search, Send, CheckCheck, User, Phone, Mail } from 'lucide-react';
import { Button } from '@/components/common/Button';

export const MessagesPage: React.FC = () => {
  const {
    conversations,
    activeConversationId,
    searchQuery,
    setActiveConversationId,
    setSearchQuery,
    sendMessage,
  } = useMessageStore();

  const [inputMessage, setInputMessage] = useState('');

  const filteredConversations = conversations.filter(
    (c) =>
      c.customerName.toLowerCase().includes(searchQuery.toLowerCase()) ||
      c.lastMessage.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const activeConversation =
    conversations.find((c) => c.id === activeConversationId) || conversations[0];

  const handleSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!inputMessage.trim() || !activeConversation) return;
    sendMessage(activeConversation.id, inputMessage.trim());
    setInputMessage('');
  };

  return (
    <div className="space-y-4">
      {/* Title */}
      <div>
        <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          Hộp thư & Trợ lý CSKH
        </h2>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
          Tương tác, giải đáp thắc mắc và tư vấn thời trang trực tiếp cho khách hàng
        </p>
      </div>

      {/* Main Chat Container */}
      <div className="grid grid-cols-1 md:grid-cols-3 rounded-[14px] border border-slate-200 bg-white shadow-sm overflow-hidden h-[620px] dark:border-slate-800 dark:bg-slate-900">
        {/* Left Column: Conversation List */}
        <div className="border-r border-slate-200 dark:border-slate-800 flex flex-col h-full bg-slate-50/50 dark:bg-slate-950/40">
          {/* Search Bar */}
          <div className="p-3 border-b border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
              <input
                type="text"
                placeholder="Tìm đoạn chat hoặc khách..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full rounded-[10px] border border-slate-200 bg-slate-50 py-1.5 pl-8 pr-3 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100"
              />
            </div>
          </div>

          {/* List items */}
          <div className="flex-1 overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800/60">
            {filteredConversations.map((conv) => {
              const isActive = conv.id === activeConversation?.id;
              return (
                <div
                  key={conv.id}
                  onClick={() => setActiveConversationId(conv.id)}
                  className={`flex items-start gap-3 p-3.5 cursor-pointer transition ${
                    isActive
                      ? 'bg-blue-50/80 dark:bg-blue-950/40 border-l-4 border-l-blue-600'
                      : 'hover:bg-slate-100/70 dark:hover:bg-slate-800/40'
                  }`}
                >
                  <div className="relative shrink-0">
                    <img
                      src={conv.customerAvatar}
                      alt={conv.customerName}
                      className="h-10 w-10 rounded-full object-cover ring-1 ring-slate-200 dark:ring-slate-700"
                    />
                    {conv.online && (
                      <span className="absolute bottom-0 right-0 h-2.5 w-2.5 rounded-full bg-emerald-500 ring-2 ring-white dark:ring-slate-900" />
                    )}
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-slate-900 dark:text-slate-100 truncate">
                        {conv.customerName}
                      </span>
                      <span className="text-[10px] text-slate-400 shrink-0">
                        {conv.lastMessageTime}
                      </span>
                    </div>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate mt-0.5">
                      {conv.lastMessage}
                    </p>
                  </div>
                  {conv.unreadCount > 0 && (
                    <span className="flex h-4 min-w-[16px] px-1 items-center justify-center rounded-full bg-blue-600 text-[9px] font-bold text-white">
                      {conv.unreadCount}
                    </span>
                  )}
                </div>
              );
            })}
          </div>
        </div>

        {/* Right Column: Chat Window */}
        <div className="md:col-span-2 flex flex-col h-full bg-white dark:bg-slate-900">
          {activeConversation ? (
            <>
              {/* Chat Header */}
              <div className="flex items-center justify-between p-3.5 border-b border-slate-200 dark:border-slate-800">
                <div className="flex items-center gap-3">
                  <div className="relative">
                    <img
                      src={activeConversation.customerAvatar}
                      alt={activeConversation.customerName}
                      className="h-9 w-9 rounded-full object-cover"
                    />
                    {activeConversation.online && (
                      <span className="absolute bottom-0 right-0 h-2 w-2 rounded-full bg-emerald-500 ring-2 ring-white dark:ring-slate-900" />
                    )}
                  </div>
                  <div>
                    <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                      {activeConversation.customerName}
                    </h4>
                    <p className="text-[10px] text-slate-400">
                      {activeConversation.online ? 'Đang trực tuyến' : 'Ngoại tuyến'} •{' '}
                      {activeConversation.customerEmail}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2">
                  <span className="text-[11px] font-semibold text-emerald-600 bg-emerald-50 dark:bg-emerald-950/40 px-2 py-0.5 rounded-full border border-emerald-200 dark:border-emerald-800">
                    VIP Customer
                  </span>
                </div>
              </div>

              {/* Message History */}
              <div className="flex-1 p-4 overflow-y-auto space-y-3.5 bg-slate-50/30 dark:bg-slate-950/20">
                {activeConversation.messages.map((msg) => {
                  const isAdmin = msg.sender === 'admin';
                  return (
                    <div
                      key={msg.id}
                      className={`flex flex-col ${isAdmin ? 'items-end' : 'items-start'}`}
                    >
                      <div
                        className={`max-w-md rounded-[14px] px-3.5 py-2.5 text-xs shadow-sm ${
                          isAdmin
                            ? 'bg-blue-600 text-white rounded-br-none'
                            : 'bg-white border border-slate-200 text-slate-800 rounded-bl-none dark:border-slate-800 dark:bg-slate-800 dark:text-slate-200'
                        }`}
                      >
                        {msg.text}
                      </div>
                      <div className="flex items-center gap-1 mt-1 text-[10px] text-slate-400">
                        <span>{msg.timestamp}</span>
                        {isAdmin && <CheckCheck className="h-3 w-3 text-blue-500" />}
                      </div>
                    </div>
                  );
                })}
              </div>

              {/* Chat Input */}
              <form
                onSubmit={handleSend}
                className="p-3 border-t border-slate-200 dark:border-slate-800 flex items-center gap-2 bg-white dark:bg-slate-900"
              >
                <input
                  type="text"
                  placeholder="Nhập nội dung phản hồi khách hàng (Enter để gửi)..."
                  value={inputMessage}
                  onChange={(e) => setInputMessage(e.target.value)}
                  className="flex-1 rounded-[11px] border border-slate-200 bg-slate-50 px-3.5 py-2 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100"
                />
                <Button
                  type="submit"
                  size="sm"
                  rightIcon={<Send className="h-3.5 w-3.5" />}
                  disabled={!inputMessage.trim()}
                >
                  Gửi tin
                </Button>
              </form>
            </>
          ) : (
            <div className="flex-1 flex items-center justify-center text-slate-400 text-xs">
              Chọn một cuộc hội thoại từ danh sách để bắt đầu trò chuyện.
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

