/* YUMORUS - Phan he Guest + User: lazy loading, bo loc, validate phia client */
(function () {
    'use strict';

    // ---- Lazy loading "Xem them" tren trang chu ----
    var loadBtn = document.getElementById('loadMoreBest');
    var grid = document.getElementById('bestSellerGrid');
    if (loadBtn && grid) {
        loadBtn.addEventListener('click', function () {
            var page = parseInt(loadBtn.getAttribute('data-next-page') || '1', 10);
            var spinner = loadBtn.querySelector('.spinner-border');
            loadBtn.disabled = true;
            if (spinner) spinner.classList.remove('d-none');
            fetch(loadBtn.getAttribute('data-url') + '?page=' + page, { headers: { 'X-Requested-With': 'XMLHttpRequest' } })
                .then(function (res) {
                    if (!res.ok) throw new Error('HTTP ' + res.status);
                    return res.text();
                })
                .then(function (html) {
                    var tmp = document.createElement('div');
                    tmp.innerHTML = html;
                    var cols = tmp.querySelectorAll('.col');
                    cols.forEach(function (c) { grid.appendChild(c); });
                    var last = cols.length ? cols[cols.length - 1] : null;
                    if (!last || last.getAttribute('data-has-next') !== 'true') {
                        loadBtn.parentElement.remove();
                    } else {
                        loadBtn.setAttribute('data-next-page', String(page + 1));
                    }
                })
                .catch(function () {
                    if (window.toastr) toastr.error('Không tải được thêm sản phẩm, vui lòng thử lại.');
                })
                .finally(function () {
                    loadBtn.disabled = false;
                    if (spinner) spinner.classList.add('d-none');
                });
        });
    }

    // ---- Bo loc san pham ----
    var form = document.getElementById('filterForm');
    if (form) {
        var minInput = form.querySelector('[name="minPrice"]');
        var maxInput = form.querySelector('[name="maxPrice"]');
        var priceError = document.getElementById('priceError');

        // Chon khoang gia nhanh: chi dien gia + to sang, chi loc khi bam "Ap dung"
        var chips = form.querySelectorAll('.sf-chip');
        var markChips = function () {
            chips.forEach(function (c) {
                var on = c.getAttribute('data-min') === minInput.value && c.getAttribute('data-max') === maxInput.value;
                c.classList.toggle('active', on);
                c.setAttribute('aria-pressed', on ? 'true' : 'false');
            });
        };
        chips.forEach(function (chip) {
            chip.addEventListener('click', function () {
                if (chip.classList.contains('active')) {      // bam lai -> bo chon
                    minInput.value = '';
                    maxInput.value = '';
                } else {
                    minInput.value = chip.getAttribute('data-min');
                    maxInput.value = chip.getAttribute('data-max');
                }
                if (priceError) priceError.textContent = '';
                minInput.classList.remove('is-invalid');
                maxInput.classList.remove('is-invalid');
                markChips();
            });
        });
        minInput.addEventListener('input', markChips);
        maxInput.addEventListener('input', markChips);
        markChips();

        // Doi sap xep -> loc ngay
        var sortSelect = document.getElementById('sortSelect');
        if (sortSelect) {
            sortSelect.addEventListener('change', function () {
                form.requestSubmit ? form.requestSubmit() : form.submit();
            });
        }

        form.addEventListener('submit', function (e) {
            var min = minInput.value === '' ? null : Number(minInput.value);
            var max = maxInput.value === '' ? null : Number(maxInput.value);
            var msg = '';
            if ((min !== null && (isNaN(min) || min < 0)) || (max !== null && (isNaN(max) || max < 0))) {
                msg = 'Giá phải là số không âm.';
            } else if (min !== null && max !== null && min > max) {
                msg = 'Giá từ phải nhỏ hơn hoặc bằng giá đến.';
            }
            if (msg) {
                e.preventDefault();
                priceError.textContent = msg;
                minInput.classList.add('is-invalid');
                maxInput.classList.add('is-invalid');
                return;
            }
            // Bo cac tham so rong cho URL gon
            form.querySelectorAll('input, select').forEach(function (el) {
                if (el.name && el.value === '' ) el.disabled = true;
            });
            if (sortSelect && sortSelect.value === 'NEWEST') sortSelect.disabled = true;
        });
    }
})();

/* ---------------- Module 2: Thich, lazy load danh gia, so luong ---------------- */
(function () {
    'use strict';

    function csrfHeaders() {
        var el = document.getElementById('sfCsrf');
        var h = { 'X-Requested-With': 'XMLHttpRequest', 'Accept': 'application/json' };
        if (el && el.getAttribute('data-header')) h[el.getAttribute('data-header')] = el.getAttribute('data-token');
        return h;
    }
    function notify(type, msg) {
        if (window.toastr) toastr[type](msg); else if (type === 'error') alert(msg);
    }

    // Nut Thich
    document.querySelectorAll('.sf-like-btn').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var id = btn.getAttribute('data-product-id');
            btn.disabled = true;
            fetch('/wishlist/toggle/' + encodeURIComponent(id), { method: 'POST', headers: csrfHeaders(), credentials: 'same-origin' })
                .then(function (res) {
                    if (res.status === 401 || res.status === 403 || res.redirected) {
                        window.location.href = btn.getAttribute('data-login-url') || '/login';
                        return null;
                    }
                    return res.json().then(function (body) {
                        if (!res.ok) throw new Error(body && body.message ? body.message : 'Có lỗi xảy ra');
                        return body;
                    });
                })
                .then(function (data) {
                    if (!data) return;
                    btn.classList.toggle('active', data.liked);
                    btn.setAttribute('data-liked', data.liked);
                    var icon = btn.querySelector('i');
                    if (icon) icon.className = data.liked ? 'fas fa-heart' : 'far fa-heart';
                    var label = btn.querySelector('.sf-like-label');
                    if (label) label.textContent = data.liked ? 'Đã thích' : 'Thích';
                    var cnt = document.getElementById('likeCount');
                    if (cnt) cnt.textContent = data.likeCount;
                    notify('success', data.message);
                })
                .catch(function (e) { notify('error', e.message || 'Không thực hiện được, vui lòng thử lại.'); })
                .finally(function () { btn.disabled = false; });
        });
    });

    // Lazy load danh gia
    var moreBtn = document.getElementById('loadMoreReviews');
    var list = document.getElementById('reviewList');
    if (moreBtn && list) {
        moreBtn.addEventListener('click', function () {
            var page = parseInt(moreBtn.getAttribute('data-next-page') || '1', 10);
            var spinner = moreBtn.querySelector('.spinner-border');
            moreBtn.disabled = true;
            if (spinner) spinner.classList.remove('d-none');
            fetch(moreBtn.getAttribute('data-url') + '?page=' + page)
                .then(function (res) { if (!res.ok) throw new Error(); return res.text(); })
                .then(function (html) {
                    var tmp = document.createElement('div');
                    tmp.innerHTML = html;
                    var items = tmp.querySelectorAll('.sf-review-wrap');
                    items.forEach(function (it) { list.appendChild(it); });
                    var last = items.length ? items[items.length - 1] : null;
                    if (!last || last.getAttribute('data-has-next') !== 'true') moreBtn.parentElement.remove();
                    else moreBtn.setAttribute('data-next-page', String(page + 1));
                })
                .catch(function () { notify('error', 'Không tải được thêm đánh giá.'); })
                .finally(function () { moreBtn.disabled = false; if (spinner) spinner.classList.add('d-none'); });
        });
    }

    // O so luong + validate truoc khi them vao gio
    var cartForm = document.getElementById('addToCartForm');
    if (cartForm) {
        var qty = cartForm.querySelector('input[name="quantity"]');
        var err = document.getElementById('qtyError');
        cartForm.querySelectorAll('[data-qty-step]').forEach(function (b) {
            b.addEventListener('click', function () {
                if (!qty) return;
                var max = parseInt(qty.getAttribute('max') || '1', 10);
                var v = (parseInt(qty.value, 10) || 1) + parseInt(b.getAttribute('data-qty-step'), 10);
                qty.value = Math.max(1, Math.min(max, v));
            });
        });
        cartForm.addEventListener('submit', function (e) {
            if (!qty) return;
            var max = parseInt(qty.getAttribute('max') || '1', 10);
            var v = Number(qty.value);
            var msg = '';
            if (!Number.isInteger(v) || v < 1) msg = 'Số lượng phải là số nguyên từ 1 trở lên.';
            else if (v > max) msg = 'Chỉ có thể chọn tối đa ' + max + ' sản phẩm.';
            if (msg) {
                e.preventDefault();
                qty.classList.add('is-invalid');
                if (err) err.textContent = msg;
            }
        });
    }
})();

/* ---------------- Module 3: Gio hang ---------------- */
(function () {
    'use strict';

    // Xac nhan cho cac nut co data-confirm
    document.querySelectorAll('[data-confirm]').forEach(function (b) {
        b.addEventListener('click', function (e) {
            if (!confirm(b.getAttribute('data-confirm'))) e.preventDefault();
        });
    });

    // Sua so luong: nut +/- va o nhap -> tu gui form sau khi ngung thao tac 0.6s
    document.querySelectorAll('.sf-qty-form').forEach(function (form) {
        var input = form.querySelector('input[name="quantity"]');
        var err = form.querySelector('.sf-qty-error');
        var timer = null;
        function validate() {
            var max = parseInt(input.getAttribute('max') || '1', 10);
            var v = Number(input.value);
            var msg = '';
            if (input.value === '' || !Number.isInteger(v) || v < 1) msg = 'Số lượng phải là số nguyên từ 1 trở lên.';
            else if (v > max) msg = 'Chỉ có thể đặt tối đa ' + max + '.';
            input.classList.toggle('is-invalid', !!msg);
            if (err) err.textContent = msg;
            return !msg;
        }
        function scheduleSubmit() {
            clearTimeout(timer);
            if (!validate()) return;
            if (input.value === input.getAttribute('data-original')) return;
            timer = setTimeout(function () { form.submit(); }, 600);
        }
        form.querySelectorAll('[data-qty-step]').forEach(function (b) {
            b.addEventListener('click', function () {
                var max = parseInt(input.getAttribute('max') || '1', 10);
                var v = (parseInt(input.value, 10) || 1) + parseInt(b.getAttribute('data-qty-step'), 10);
                input.value = Math.max(1, Math.min(max, v));
                scheduleSubmit();
            });
        });
        input.addEventListener('input', scheduleSubmit);
        form.addEventListener('submit', function (e) { if (!validate()) e.preventDefault(); });
    });

    // Chon san pham de thanh toan + tinh tam tinh
    var totalEl = document.getElementById('cartSelectedTotal');
    if (!totalEl) return;
    var qtyEl = document.getElementById('cartSelectedQty');
    var allBox = document.getElementById('cartSelectAll');
    var lineBoxes = Array.prototype.slice.call(document.querySelectorAll('.sf-line-check'));
    var fmt = new Intl.NumberFormat('vi-VN');

    function refresh() {
        var total = 0, qty = 0;
        lineBoxes.forEach(function (b) {
            if (b.checked && !b.disabled) {
                total += parseFloat(b.getAttribute('data-total')) || 0;
                qty += parseInt(b.getAttribute('data-qty'), 10) || 0;
            }
        });
        totalEl.textContent = fmt.format(Math.round(total)) + ' ₫';
        qtyEl.textContent = qty;
        document.querySelectorAll('.sf-cart-shop').forEach(function (shop) {
            var boxes = Array.prototype.slice.call(shop.querySelectorAll('.sf-line-check:not(:disabled)'));
            var sb = shop.querySelector('.sf-shop-check');
            sb.disabled = boxes.length === 0;
            sb.checked = boxes.length > 0 && boxes.every(function (b) { return b.checked; });
        });
        var enabled = lineBoxes.filter(function (b) { return !b.disabled; });
        allBox.disabled = enabled.length === 0;
        allBox.checked = enabled.length > 0 && enabled.every(function (b) { return b.checked; });
        document.getElementById('checkoutError').textContent = '';
    }
    lineBoxes.forEach(function (b) { b.addEventListener('change', refresh); });
    document.querySelectorAll('.sf-cart-shop').forEach(function (shop) {
        shop.querySelector('.sf-shop-check').addEventListener('change', function (e) {
            shop.querySelectorAll('.sf-line-check:not(:disabled)').forEach(function (b) { b.checked = e.target.checked; });
            refresh();
        });
    });
    allBox.addEventListener('change', function () {
        lineBoxes.forEach(function (b) { if (!b.disabled) b.checked = allBox.checked; });
        refresh();
    });
    document.getElementById('checkoutForm').addEventListener('submit', function (e) {
        if (!lineBoxes.some(function (b) { return b.checked && !b.disabled; })) {
            e.preventDefault();
            document.getElementById('checkoutError').textContent = 'Vui lòng chọn ít nhất 1 sản phẩm để mua hàng.';
        }
    });
    refresh();
})();

/* ---------------- Module 4: Thanh toan ---------------- */
(function () {
    'use strict';
    var form = document.getElementById('checkoutPlaceForm');
    if (!form) return;
    var fmt = new Intl.NumberFormat('vi-VN');
    function money(n) { return fmt.format(Math.round(n)) + ' ₫'; }
    var groups = Array.prototype.slice.call(form.querySelectorAll('.sf-co-group'));
    var discounts = {}; // shopId -> so tien giam

    function shipFee() {
        var c = form.querySelector('input[name="carrierId"]:checked');
        return c ? parseFloat(c.getAttribute('data-fee')) || 0 : 0;
    }
    function itemsQuery() {
        return Array.prototype.map.call(form.querySelectorAll('input[name="items"]'), function (i) {
            return 'items=' + encodeURIComponent(i.value);
        }).join('&');
    }
    function recalc() {
        var fee = shipFee(), sub = 0, dis = 0;
        groups.forEach(function (g) {
            var id = g.getAttribute('data-shop-id');
            var s = parseFloat(g.getAttribute('data-subtotal')) || 0;
            var d = discounts[id] || 0;
            sub += s; dis += d;
            g.querySelector('.sf-g-discount').textContent = '-' + money(d);
            g.querySelector('.sf-g-ship').textContent = money(fee);
            g.querySelector('.sf-g-total').textContent = money(Math.max(0, s - d + fee));
        });
        document.getElementById('coDiscount').textContent = '-' + money(dis);
        document.getElementById('coShip').textContent = money(fee * groups.length);
        document.getElementById('coTotal').textContent = money(Math.max(0, sub - dis + fee * groups.length));
    }

    groups.forEach(function (g) {
        var id = g.getAttribute('data-shop-id');
        var input = g.querySelector('.sf-voucher-input');
        var msg = g.querySelector('.sf-voucher-msg');
        var applyBtn = g.querySelector('.sf-voucher-apply');
        var removeBtn = g.querySelector('.sf-voucher-remove');
        function setMsg(text, ok) {
            msg.textContent = text;
            msg.className = 'small mt-1 sf-voucher-msg ' + (ok ? 'text-success' : 'text-danger');
        }
        function clearVoucher() {
            delete discounts[id];
            input.value = '';
            input.readOnly = false;
            removeBtn.classList.add('d-none');
            applyBtn.classList.remove('d-none');
            msg.textContent = '';
            recalc();
        }
        function apply() {
            var code = input.value.trim().toUpperCase();
            input.value = code;
            if (!code) { setMsg('Vui lòng nhập mã giảm giá', false); return; }
            if (!/^[A-Z0-9_-]{1,30}$/.test(code)) { setMsg('Mã giảm giá không hợp lệ', false); return; }
            applyBtn.disabled = true;
            fetch(form.getAttribute('data-voucher-url') + '?shopId=' + id + '&code=' + encodeURIComponent(code) + '&' + itemsQuery(),
                { headers: { 'Accept': 'application/json' }, credentials: 'same-origin' })
                .then(function (r) { return r.json().then(function (b) { return { ok: r.ok, body: b }; }); })
                .then(function (res) {
                    if (!res.ok) { delete discounts[id]; setMsg(res.body.message || 'Mã không áp dụng được', false); recalc(); return; }
                    discounts[id] = parseFloat(res.body.discount) || 0;
                    input.readOnly = true;
                    applyBtn.classList.add('d-none');
                    removeBtn.classList.remove('d-none');
                    setMsg(res.body.message + ' (-' + money(discounts[id]) + ')', true);
                    recalc();
                })
                .catch(function () { setMsg('Không kiểm tra được mã, vui lòng thử lại', false); })
                .finally(function () { applyBtn.disabled = false; });
        }
        applyBtn.addEventListener('click', apply);
        removeBtn.addEventListener('click', clearVoucher);
        input.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); apply(); } });
        input.addEventListener('input', function () { if (!input.readOnly) msg.textContent = ''; });
        g.querySelectorAll('.sf-voucher-chip').forEach(function (chip) {
            chip.addEventListener('click', function () {
                if (input.readOnly) clearVoucher();
                input.value = chip.getAttribute('data-code');
                apply();
            });
        });
    });

    form.querySelectorAll('input[name="carrierId"]').forEach(function (r) { r.addEventListener('change', recalc); });

    form.addEventListener('submit', function (e) {
        var err = document.getElementById('placeError');
        var msgs = [];
        if (!form.querySelector('input[name="addressId"]:checked')) msgs.push('Vui lòng chọn địa chỉ nhận hàng.');
        if (!form.querySelector('input[name="carrierId"]:checked')) msgs.push('Vui lòng chọn nhà vận chuyển.');
        if (!form.querySelector('input[name="paymentMethod"]:checked')) msgs.push('Vui lòng chọn phương thức thanh toán.');
        // Ma da nhap nhung chua ap dung thanh cong -> khong gui len
        groups.forEach(function (g) {
            var input = g.querySelector('.sf-voucher-input');
            if (input.value.trim() && !input.readOnly) msgs.push('Mã "' + input.value.trim() + '" chưa được áp dụng. Bấm "Áp dụng" hoặc xóa mã.');
        });
        var note = document.getElementById('note');
        if (note && note.value.length > 255) msgs.push('Ghi chú tối đa 255 ký tự.');
        if (msgs.length) { e.preventDefault(); err.innerHTML = msgs.map(function (m) { return '<div>' + m + '</div>'; }).join(''); return; }
        var btn = document.getElementById('placeOrderBtn');
        btn.disabled = true; // chong bam 2 lan
        btn.querySelector('.spinner-border').classList.remove('d-none');
    });

    var modal = document.getElementById('addressModal');
    if (modal && modal.getAttribute('data-auto-open') === 'true' && window.bootstrap) {
        new bootstrap.Modal(modal).show();
    }
    recalc();
})();

/* ---------------- Module 5: Don mua, tra hang, danh gia ---------------- */
(function () {
    'use strict';
    var IMG = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
    var VID = ['video/mp4', 'video/webm', 'video/quicktime'];
    var MAX_BYTES = 5 * 1024 * 1024;

    // Kiem tra + xem truoc file anh/video
    function checkFiles(input) {
        var maxImg = parseInt(input.getAttribute('data-max-images') || '0', 10);
        var maxVid = parseInt(input.getAttribute('data-max-videos') || '0', 10);
        var imgs = 0, vids = 0, total = 0, err = '';
        Array.prototype.forEach.call(input.files || [], function (f) {
            total += f.size;
            if (IMG.indexOf(f.type) >= 0) imgs++;
            else if (VID.indexOf(f.type) >= 0) vids++;
            else err = err || ('File "' + f.name + '" không đúng định dạng cho phép.');
            if (f.size > MAX_BYTES) err = err || ('File "' + f.name + '" vượt quá 5MB.');
        });
        if (!err && imgs > maxImg) err = 'Tối đa ' + maxImg + ' ảnh.';
        if (!err && vids > maxVid) err = maxVid === 0 ? 'Không được tải video ở mục này.' : 'Tối đa ' + maxVid + ' video.';
        if (!err && total > 12 * 1024 * 1024) err = 'Tổng dung lượng các file tối đa 12MB.';
        return err;
    }
    document.querySelectorAll('.sf-media-input').forEach(function (input) {
        var form = input.closest('form');
        var preview = form.querySelector('.sf-media-preview');
        var errBox = form.querySelector('.sf-form-error');
        input.addEventListener('change', function () {
            var err = checkFiles(input);
            errBox.textContent = err;
            input.classList.toggle('is-invalid', !!err);
            preview.innerHTML = '';
            if (err) return;
            Array.prototype.forEach.call(input.files, function (f) {
                var url = URL.createObjectURL(f);
                var el = document.createElement(VID.indexOf(f.type) >= 0 ? 'video' : 'img');
                el.src = url;
                el.className = 'sf-review-media';
                if (el.tagName === 'VIDEO') { el.muted = true; el.controls = true; }
                preview.appendChild(el);
            });
        });
    });

    function busy(form) {
        var btn = form.querySelector('button[type="submit"]');
        if (!btn) return;
        btn.disabled = true;
        var sp = btn.querySelector('.spinner-border');
        if (sp) sp.classList.remove('d-none');
    }

    // Form danh gia
    var rf = document.getElementById('reviewForm');
    if (rf) {
        var min = parseInt(rf.getAttribute('data-min'), 10), max = parseInt(rf.getAttribute('data-max'), 10);
        var ta = document.getElementById('comment'), cnt = document.getElementById('commentCount');
        var cErr = document.getElementById('commentError');
        var labels = { 1: 'Tệ', 2: 'Không hài lòng', 3: 'Bình thường', 4: 'Hài lòng', 5: 'Tuyệt vời' };
        function len() { return Array.from(ta.value.trim().replace(/[ \t]+/g, ' ')).length; }
        function update() {
            var n = len();
            cnt.textContent = n;
            cnt.parentElement.classList.toggle('text-danger', n < min || n > max);
            cnt.parentElement.classList.toggle('text-success', n >= min && n <= max);
            if (n >= min) cErr.textContent = '';
        }
        ta.addEventListener('input', update);
        rf.querySelectorAll('input[name="rating"]').forEach(function (r) {
            r.addEventListener('change', function () { document.getElementById('ratingText').textContent = labels[r.value]; });
        });
        var checked = rf.querySelector('input[name="rating"]:checked');
        if (checked) document.getElementById('ratingText').textContent = labels[checked.value];
        rf.addEventListener('submit', function (e) {
            var n = len(), msg = '';
            if (!rf.querySelector('input[name="rating"]:checked')) msg = 'Vui lòng chọn số sao.';
            else if (n < min) msg = 'Nội dung tối thiểu ' + min + ' ký tự (còn thiếu ' + (min - n) + ').';
            else if (n > max) msg = 'Nội dung tối đa ' + max + ' ký tự.';
            var fileInput = rf.querySelector('.sf-media-input');
            var fErr = fileInput && !fileInput.disabled ? checkFiles(fileInput) : '';
            if (msg || fErr) {
                e.preventDefault();
                cErr.textContent = msg;
                rf.querySelector('.sf-form-error').textContent = fErr;
                if (msg) ta.focus();
                return;
            }
            busy(rf);
        });
        update();
    }

    // Form tra hang
    var ret = document.getElementById('returnForm');
    if (ret) {
        var desc = ret.querySelector('textarea[name="description"]');
        var dc = ret.querySelector('[data-count-for="description"]');
        desc.addEventListener('input', function () { dc.textContent = desc.value.trim().length; });
        ret.addEventListener('submit', function (e) {
            var msg = '';
            if (!ret.querySelector('select[name="reason"]').value) msg = 'Vui lòng chọn lý do trả hàng.';
            else if (desc.value.trim().length < 20) msg = 'Mô tả chi tiết tối thiểu 20 ký tự.';
            else msg = checkFiles(ret.querySelector('.sf-media-input'));
            if (msg) { e.preventDefault(); ret.querySelector('.sf-form-error').textContent = msg; return; }
            busy(ret);
        });
    }

    // Form huy don
    var cf = document.getElementById('cancelForm');
    if (cf) {
        var sel = cf.querySelector('select[name="reason"]'), other = cf.querySelector('input[name="otherReason"]');
        sel.addEventListener('change', function () { other.classList.toggle('d-none', sel.value !== 'Lý do khác'); });
        cf.addEventListener('submit', function (e) {
            var msg = '';
            if (!sel.value) msg = 'Vui lòng chọn lý do hủy.';
            else if (sel.value === 'Lý do khác' && (other.value.trim().length < 10 || other.value.trim().length > 200)) msg = 'Lý do khác từ 10 đến 200 ký tự.';
            if (msg) { e.preventDefault(); cf.querySelector('.sf-form-error').textContent = msg; }
        });
    }
})();

// ---- Thanh tab cuon ngang: tu dua muc dang chon vao giua (khong nhay ve dau) ----
(function () {
    function centerActive() {
        document.querySelectorAll('.sf-subnav .overflow-auto, .sf-tabs.overflow-auto').forEach(function (box) {
            var act = box.querySelector('.active');
            if (!act || box.scrollWidth <= box.clientWidth) return;
            var b = box.getBoundingClientRect(), a = act.getBoundingClientRect();
            box.scrollLeft += (a.left - b.left) - (box.clientWidth - a.width) / 2;
        });
    }
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', centerActive);
    } else {
        centerActive();
    }
    window.addEventListener('load', centerActive);
})();
