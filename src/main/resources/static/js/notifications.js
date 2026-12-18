/**
 * Thong bao realtime qua WebSocket (/ws/notifications).
 * Chi chay khi da dang nhap (server tu choi ket noi neu chua dang nhap).
 */
(function () {
    if (!('WebSocket' in window)) return;
    var protocol = location.protocol === 'https:' ? 'wss://' : 'ws://';
    var url = protocol + location.host + '/ws/notifications';
    var retry = 0;
    var statusEl = document.getElementById('ws-status');

    function setStatus(online) {
        if (!statusEl) return;
        statusEl.className = 'small d-none d-md-inline ' + (online ? 'text-success' : 'text-muted');
        statusEl.title = online ? 'Đang nhận thông báo realtime' : 'Mất kết nối thông báo';
    }

    function show(data) {
        var title = data.title || 'Thông báo';
        var msg = data.message || '';
        if (window.toastr) {
            toastr.options = { closeButton: true, progressBar: true, timeOut: 8000, positionClass: 'toast-bottom-right' };
            if (data.link) toastr.options.onclick = function () { location.href = data.link; };
            (data.type === 'NEW_ORDER' ? toastr.success : toastr.info)(msg, title);
        } else {
            alert(title + '\n' + msg);
        }
    }

    function connect() {
        var ws = new WebSocket(url);
        ws.onopen = function () { retry = 0; setStatus(true); };
        ws.onmessage = function (e) { try { show(JSON.parse(e.data)); } catch (err) { console.warn(err); } };
        ws.onclose = function (e) {
            setStatus(false);
            if (e.code === 1008 || retry > 5) return; // chua dang nhap / thu lai qua nhieu
            retry++;
            setTimeout(connect, 3000 * retry);
        };
    }
    connect();
})();
