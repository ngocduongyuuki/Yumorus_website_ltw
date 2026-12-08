/**
 * YUMORUS AI Fragrance Sommelier Chat Client
 * 
 * Quản lý phiên hội thoại AI:
 * - Lưu phiên hội thoại khi chuyển trang trong cùng một tài khoản
 * - TỰ ĐỘNG RESET toàn bộ câu trả lời cũ khi:
 *   + Chuyển sang Gmail/tài khoản khác
 *   + Mỗi lần đăng nhập tài khoản mới
 *   + Đăng xuất tài khoản
 */
(function () {
    const container = document.getElementById('aiAdvisorContainer');
    const trigger = document.getElementById('aiAdvisorTrigger');
    const chatWindow = document.getElementById('aiChatWindow');
    const closeBtn = document.getElementById('aiChatCloseBtn');
    const clearBtn = document.getElementById('aiChatClearBtn');
    const chatForm = document.getElementById('aiChatForm');
    const chatInput = document.getElementById('aiChatInput');
    const chatMessages = document.getElementById('aiChatMessages');
    const typingIndicator = document.getElementById('aiTypingIndicator');

    if (!trigger || !chatWindow || !chatForm || !chatMessages) return;

    // Lấy thông tin user hiện tại từ container attribute
    const currentUser = (container ? (container.getAttribute('data-current-user') || '') : '').toLowerCase().trim();

    // Khóa lưu trữ riêng biệt theo từng tài khoản (cách ly hoàn toàn hội thoại)
    const userStorageKey = currentUser ? ('_' + encodeURIComponent(currentUser)) : '_guest';
    const STORAGE_KEY_HISTORY = 'yumorus_ai_history' + userStorageKey;
    const STORAGE_KEY_HTML = 'yumorus_ai_html' + userStorageKey;
    const STORAGE_KEY_OPEN = 'yumorus_ai_is_open' + userStorageKey;
    const STORAGE_KEY_LAST_USER = 'yumorus_ai_last_user';

    let chatHistory = [];

    // Nội dung khởi tạo ban đầu
    const initialWelcomeHtml = `
        <div class="ai-message ai-message-system">
            <div class="ai-bubble">
                <p class="mb-2"><strong>Xin chào! ✨</strong></p>
                <p class="mb-2">Tôi là <strong>YUMORUS AI Sommelier</strong> – Chuyên gia tư vấn mùi hương.</p>
                <p class="mb-0">Bạn muốn trò chuyện trực tiếp để tìm mùi hương, hay muốn trải nghiệm <strong>Bài Test Mùi Hương (1 phút)</strong> để tìm ra chân ái của mình?</p>
            </div>
        </div>
        <div class="ai-chips-container my-2" id="aiQuickChips">
            <button type="button" class="ai-chip" data-query="Mình muốn làm Bài Test Mùi Hương để tìm chân ái">🧪 Làm Bài Test Mùi Hương</button>
            <button type="button" class="ai-chip" data-query="Tư vấn nước hoa nam đi làm công sở lịch sự">👔 Nam công sở lịch lãm</button>
            <button type="button" class="ai-chip" data-query="Gợi ý nước hoa nữ quyến rũ hẹn hò">🌹 Nữ quyến rũ hẹn hò</button>
            <button type="button" class="ai-chip" data-query="Nước hoa Unisex độc bản, lưu hương lâu">✨ Unisex độc bản</button>
            <button type="button" class="ai-chip" data-query="Chính sách bảo hành đến giọt cuối cùng là gì?">🛡️ Bảo hành giọt cuối</button>
            <button type="button" class="ai-chip" data-query="Tư vấn nước hoa chiết 10ml tiết kiệm">📦 Nước hoa chiết 10ml</button>
        </div>
    `;

    // 1. Hàm xóa toàn bộ dữ liệu chat AI khỏi localStorage
    function clearAllAiStorage() {
        try {
            const keysToRemove = [];
            for (let i = 0; i < localStorage.length; i++) {
                const k = localStorage.key(i);
                if (k && (k.startsWith('yumorus_ai_') || k === 'yumorus_ai_history' || k === 'yumorus_ai_html')) {
                    keysToRemove.push(k);
                }
            }
            keysToRemove.forEach(k => localStorage.removeItem(k));
        } catch (e) {
            console.warn('Lỗi khi dọn dẹp AI storage:', e);
        }
    }

    // Đọc cookie
    function getCookie(name) {
        const matches = document.cookie.match(new RegExp('(?:^|; )' + name.replace(/([\.$?*|{}\(\)\[\]\\\/\+^])/g, '\\$1') + '=([^;]*)'));
        return matches ? decodeURIComponent(matches[1]) : undefined;
    }

    // Xóa cookie
    function deleteCookie(name) {
        document.cookie = name + '=; Path=/; Expires=Thu, 01 Jan 1970 00:00:01 GMT;';
    }

    // 2. Hàm reset giao diện và dữ liệu cuộc trò chuyện
    function resetChat() {
        chatHistory = [];
        chatMessages.innerHTML = initialWelcomeHtml;
        try {
            localStorage.removeItem(STORAGE_KEY_HISTORY);
            localStorage.removeItem(STORAGE_KEY_HTML);
            localStorage.removeItem(STORAGE_KEY_OPEN);
            localStorage.removeItem('yumorus_ai_history');
            localStorage.removeItem('yumorus_ai_html');
            localStorage.removeItem('yumorus_ai_is_open');
        } catch (e) {}
        attachChipEvents();
    }

    // 3. Kiểm tra và thực hiện reset khi đổi tài khoản hoặc đăng nhập mới
    function checkAndHandleUserReset() {
        const hasResetCookie = getCookie('yumorus_ai_reset');
        const lastUser = (localStorage.getItem(STORAGE_KEY_LAST_USER) || '').toLowerCase().trim();

        // Trường hợp 1: Server phát tín hiệu đăng nhập mới hoặc đăng xuất
        if (hasResetCookie) {
            deleteCookie('yumorus_ai_reset');
            clearAllAiStorage();
            localStorage.setItem(STORAGE_KEY_LAST_USER, currentUser);
            resetChat();
            return true;
        }

        // Trường hợp 2: Chuyển đổi giữa các tài khoản (chuyển Gmail) hoặc Khách <-> Thành viên
        if (currentUser !== lastUser) {
            clearAllAiStorage();
            localStorage.setItem(STORAGE_KEY_LAST_USER, currentUser);
            resetChat();
            return true;
        }

        return false;
    }

    // 4. Phục hồi lịch sử chat từ localStorage nếu trong cùng phiên làm việc
    function restoreSession() {
        try {
            const didReset = checkAndHandleUserReset();
            if (didReset) {
                return;
            }

            const savedHistory = localStorage.getItem(STORAGE_KEY_HISTORY);
            const savedHtml = localStorage.getItem(STORAGE_KEY_HTML);
            const isOpen = localStorage.getItem(STORAGE_KEY_OPEN);

            if (savedHistory && savedHtml) {
                chatHistory = JSON.parse(savedHistory);
                chatMessages.innerHTML = savedHtml;
                attachChipEvents();
            } else {
                chatMessages.innerHTML = initialWelcomeHtml;
                attachChipEvents();
            }

            if (isOpen === 'true') {
                chatWindow.classList.remove('d-none');
                setTimeout(scrollToBottom, 200);
            }
        } catch (e) {
            console.warn('Cannot restore AI chat session', e);
            chatMessages.innerHTML = initialWelcomeHtml;
            attachChipEvents();
        }
    }

    // 5. Lưu trạng thái vào localStorage
    function saveSession() {
        try {
            localStorage.setItem(STORAGE_KEY_HISTORY, JSON.stringify(chatHistory));
            localStorage.setItem(STORAGE_KEY_HTML, chatMessages.innerHTML);
            localStorage.setItem(STORAGE_KEY_LAST_USER, currentUser);
        } catch (e) {
            console.warn('Cannot save AI chat session', e);
        }
    }

    // Toggle Chat Window
    trigger.addEventListener('click', function () {
        chatWindow.classList.toggle('d-none');
        const isOpen = !chatWindow.classList.contains('d-none');
        localStorage.setItem(STORAGE_KEY_OPEN, isOpen ? 'true' : 'false');
        if (isOpen) {
            chatInput.focus();
            scrollToBottom();
        }
    });

    closeBtn.addEventListener('click', function () {
        chatWindow.classList.add('d-none');
        localStorage.setItem(STORAGE_KEY_OPEN, 'false');
    });

    // Làm mới cuộc trò chuyện (Clear / Reset AI)
    clearBtn.addEventListener('click', function () {
        resetChat();
        chatInput.focus();
    });

    // Quick Chips delegation
    function attachChipEvents() {
        document.querySelectorAll('.ai-chip').forEach(function (btn) {
            btn.onclick = function () {
                const query = this.getAttribute('data-query');
                if (query) {
                    sendMessage(query);
                }
            };
        });
    }

    // Form Submit
    chatForm.addEventListener('submit', function (e) {
        e.preventDefault();
        const msg = chatInput.value.trim();
        if (!msg) return;
        chatInput.value = '';
        sendMessage(msg);
    });

    // Send message to backend AI API
    async function sendMessage(text) {
        // Render user message
        appendMessage('user', text);
        chatHistory.push({ sender: 'user', content: text });
        saveSession();
        scrollToBottom();

        // Show typing
        typingIndicator.classList.remove('d-none');
        scrollToBottom();

        try {
            const res = await fetch('/api/ai-advisor/chat', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    message: text,
                    history: chatHistory
                })
            });

            if (!res.ok) {
                throw new Error('API error: ' + res.status);
            }

            const data = await res.json();
            typingIndicator.classList.add('d-none');

            // Render AI response
            appendMessage('ai', data.reply, data.suggestedProducts);
            chatHistory.push({ sender: 'ai', content: data.reply });
            saveSession();
            scrollToBottom();
        } catch (err) {
            typingIndicator.classList.add('d-none');
            appendMessage('ai', 'Dạ, hiện tại kết nối tư vấn đang bận. Bạn có thể gọi trực tiếp hotline **0862 446 828** để chuyên viên YUMORUS hỗ trợ ngay lập tức ạ!');
            saveSession();
            scrollToBottom();
        }
    }

    function appendMessage(sender, rawText, products) {
        const msgDiv = document.createElement('div');
        msgDiv.className = `ai-message ai-message-${sender}`;

        const bubble = document.createElement('div');
        bubble.className = 'ai-bubble';
        bubble.innerHTML = formatMarkdown(rawText);

        msgDiv.appendChild(bubble);

        // If AI recommended products, render product cards
        if (products && products.length > 0) {
            const cardsContainer = document.createElement('div');
            cardsContainer.className = 'ai-suggested-products mt-2';

            products.forEach(p => {
                const card = document.createElement('div');
                card.className = 'ai-product-card d-flex align-items-center gap-2 p-2 mb-2 bg-white rounded border shadow-xs';
                let stockBadge = '';
                if (p.quantity !== undefined && p.quantity !== null && p.quantity > 0) {
                    if (p.quantity <= 5) {
                        stockBadge = `<span class="badge bg-danger-subtle text-danger border border-danger fw-bold ms-1" style="font-size:0.68rem;"><i class="fas fa-fire me-1"></i>Chỉ còn ${p.quantity} chai</span>`;
                    } else {
                        stockBadge = `<span class="badge bg-light text-muted border ms-1" style="font-size:0.68rem;">Còn ${p.quantity} chai</span>`;
                    }
                }

                card.innerHTML = `
                    <img src="${p.imageUrl}" alt="${p.name}" class="rounded border p-1" style="width: 48px; height: 48px; object-fit: contain;" onerror="this.src='/images/perfumes/luxury-perfume-1.jpg';">
                    <div class="flex-grow-1" style="min-width: 0;">
                        <div class="fw-bold text-dark text-truncate small">${p.name}</div>
                        <div class="d-flex align-items-center gap-1">
                            <span class="text-danger fw-bold small">${formatVND(p.priceAfterDiscount)}</span>
                            ${stockBadge}
                        </div>
                        <div class="text-muted" style="font-size: 0.72rem;">${p.vibe}</div>
                    </div>
                    <div>
                        <a href="/products/Details?id=${p.id}" class="btn btn-sm btn-dark rounded-pill px-3 py-1 fw-bold text-warning" style="font-size: 0.75rem;" title="Xem chi tiết sản phẩm">
                            Xem <i class="fas fa-external-link-alt ms-1"></i>
                        </a>
                    </div>
                `;
                cardsContainer.appendChild(card);
            });

            msgDiv.appendChild(cardsContainer);
        }

        chatMessages.appendChild(msgDiv);
    }

    function formatVND(amount) {
        return new Intl.NumberFormat('vi-VN').format(amount) + ' ₫';
    }

    function formatMarkdown(text) {
        if (!text) return '';
        let html = text
            .replace(/^### (.*$)/gim, '<h6 class="fw-bold text-dark mt-2 mb-1">$1</h6>')
            .replace(/^## (.*$)/gim, '<h5 class="fw-bold text-dark mt-2 mb-1">$1</h5>')
            .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
            .replace(/\*(.*?)\*/g, '<em>$1</em>')
            .replace(/^\- (.*$)/gim, '<li class="mb-1">$1</li>')
            .replace(/^1\. (.*$)/gim, '<li class="mb-1">$1</li>')
            .replace(/\n\n/g, '<br/>')
            .replace(/\n/g, '<br/>');

        return html;
    }

    function scrollToBottom() {
        chatMessages.scrollTo({
            top: chatMessages.scrollHeight,
            behavior: 'smooth'
        });
    }

    // Lắng nghe sự kiện đăng xuất và submit đăng nhập để xóa dữ liệu AI kịp thời
    document.addEventListener('DOMContentLoaded', function () {
        // Mọi form đăng xuất
        document.querySelectorAll('form[action*="Logout"], form[asp-page*="Logout"]').forEach(function (f) {
            f.addEventListener('submit', function () {
                clearAllAiStorage();
            });
        });

        // Form đăng nhập
        const loginForm = document.getElementById('account');
        if (loginForm) {
            loginForm.addEventListener('submit', function () {
                clearAllAiStorage();
            });
        }
    });

    // Khởi chạy phục hồi session khi trang load
    restoreSession();
    attachChipEvents();
})();
