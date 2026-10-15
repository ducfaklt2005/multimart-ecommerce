/* ===================================================================
   MultiMart – script dùng chung (vanilla JS, không phụ thuộc jQuery)
   =================================================================== */
(function () {
  'use strict';

  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || 'X-CSRF-TOKEN';
  const isAuthenticated = document.body.dataset.authenticated === 'true';
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  const money = (v) => (Math.round(Number(v) || 0)).toLocaleString('vi-VN') + '₫';

  /* ---------- Chế độ sáng / tối ---------- */
  const THEME_KEY = 'mm-theme';
  function applyTheme(theme) {
    document.documentElement.setAttribute('data-bs-theme', theme);
    document.querySelectorAll('[data-theme-toggle] i').forEach(i => { i.className = theme === 'dark' ? 'bi bi-sun' : 'bi bi-moon-stars'; });
    document.querySelectorAll('[data-theme-toggle]').forEach(b => b.title = theme === 'dark' ? 'Chuyển sang giao diện sáng' : 'Chuyển sang giao diện tối');
  }
  applyTheme(document.documentElement.getAttribute('data-bs-theme') || 'light');
  document.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-theme-toggle]');
    if (!btn) return;
    const next = document.documentElement.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
    try { localStorage.setItem(THEME_KEY, next); } catch (_) { /* bỏ qua */ }
    applyTheme(next);
  });

  /* ---------- Toast ---------- */
  function ensureToastContainer() {
    let c = document.getElementById('toast-container');
    if (!c) {
      c = document.createElement('div');
      c.id = 'toast-container';
      c.className = 'toast-container position-fixed top-0 end-0 p-3';
      document.body.appendChild(c);
    }
    return c;
  }

  function showToast(message, type = 'success') {
    const icons = { success: 'bi-check-circle-fill text-success', error: 'bi-x-circle-fill text-danger', info: 'bi-info-circle-fill text-primary', warning: 'bi-exclamation-triangle-fill text-warning' };
    const el = document.createElement('div');
    el.className = 'toast mm-toast align-items-center';
    el.setAttribute('role', 'alert');
    el.innerHTML = `<div class="d-flex"><div class="toast-body"><i class="bi ${icons[type] || icons.info}"></i><span></span></div>
      <button type="button" class="btn-close me-2 m-auto" data-bs-dismiss="toast" aria-label="Đóng"></button></div>`;
    el.querySelector('span').textContent = message;
    ensureToastContainer().appendChild(el);
    const t = new bootstrap.Toast(el, { delay: 3200 });
    el.addEventListener('hidden.bs.toast', () => el.remove());
    t.show();
  }
  window.showToast = showToast;

  /* ---------- Fetch helper ---------- */
  async function postJson(url, body) {
    if (!isAuthenticated) {
      window.location.href = '/login';
      return null;
    }
    const headers = { 'Content-Type': 'application/json', 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' };
    if (csrfToken) headers[csrfHeader] = csrfToken;
    const res = await fetch(url, { method: 'POST', headers, body: JSON.stringify(body || {}), credentials: 'same-origin' });
    if (res.redirected || !(res.headers.get('content-type') || '').includes('application/json')) {
      window.location.href = '/login';
      return null;
    }
    const data = await res.json();
    if (!res.ok || data.success === false) {
      throw new Error(data.message || 'Có lỗi xảy ra, vui lòng thử lại');
    }
    return data;
  }
  window.postJson = postJson;

  function updateCartBadge(count) {
    document.querySelectorAll('[data-cart-count]').forEach(b => {
      b.textContent = count;
      b.classList.toggle('d-none', !count);
      b.classList.remove('bump');
      void b.offsetWidth;
      b.classList.add('bump');
    });
  }

  /* ---------- Sự kiện toàn cục (event delegation) ---------- */
  document.addEventListener('click', async (e) => {
    // Thêm vào giỏ (AJAX)
    const addBtn = e.target.closest('[data-add-to-cart]');
    if (addBtn) {
      e.preventDefault();
      const productId = addBtn.dataset.productId;
      const qtyInput = addBtn.dataset.qtyInput ? document.querySelector(addBtn.dataset.qtyInput) : null;
      const quantity = qtyInput ? parseInt(qtyInput.value, 10) || 1 : 1;
      addBtn.disabled = true;
      const original = addBtn.innerHTML;
      try {
        const data = await postJson('/api/cart/add', { productId, quantity });
        if (data) {
          updateCartBadge(data.cartCount);
          showToast(data.message, 'success');
          addBtn.innerHTML = '<i class="bi bi-check2"></i>';
          setTimeout(() => { addBtn.innerHTML = original; }, 1200);
        }
      } catch (err) {
        showToast(err.message, 'error');
      } finally {
        addBtn.disabled = false;
      }
      return;
    }

    // Yêu thích
    const wishBtn = e.target.closest('[data-wishlist]');
    if (wishBtn) {
      e.preventDefault();
      try {
        const data = await postJson('/api/wishlist/toggle', { productId: wishBtn.dataset.productId });
        if (data) {
          wishBtn.classList.toggle('active', data.wishlisted);
          const icon = wishBtn.querySelector('i');
          if (icon) icon.className = data.wishlisted ? 'bi bi-heart-fill' : 'bi bi-heart';
          const label = wishBtn.querySelector('[data-wish-label]');
          if (label) label.textContent = data.wishlisted ? 'Đã yêu thích' : 'Yêu thích';
          showToast(data.message, data.wishlisted ? 'success' : 'info');
        }
      } catch (err) {
        showToast(err.message, 'error');
      }
      return;
    }

    // Theo dõi shop
    const followBtn = e.target.closest('[data-follow]');
    if (followBtn) {
      e.preventDefault();
      try {
        const data = await postJson('/api/shops/' + followBtn.dataset.shopId + '/follow', {});
        if (data) {
          followBtn.classList.toggle('btn-primary', !data.following);
          followBtn.classList.toggle('btn-outline-primary', data.following);
          followBtn.innerHTML = data.following ? '<i class="bi bi-check2 me-1"></i>Đang theo dõi' : '<i class="bi bi-plus-lg me-1"></i>Theo dõi';
          document.querySelectorAll('[data-follower-count]').forEach(el => el.textContent = data.followerCount);
          showToast(data.message, 'success');
        }
      } catch (err) {
        showToast(err.message, 'error');
      }
      return;
    }

    // Bộ đếm số lượng
    const stepBtn = e.target.closest('[data-qty-minus],[data-qty-plus]');
    if (stepBtn) {
      const wrap = stepBtn.closest('.qty-stepper');
      const input = wrap?.querySelector('input');
      if (!input) return;
      const min = parseInt(input.min || '1', 10);
      const max = parseInt(input.max || '99', 10);
      let v = parseInt(input.value, 10) || min;
      v += stepBtn.hasAttribute('data-qty-plus') ? 1 : -1;
      v = Math.max(min, Math.min(max, v));
      input.value = v;
      input.dispatchEvent(new Event('change', { bubbles: true }));
      return;
    }

    // Thumbnail gallery
    const thumb = e.target.closest('[data-gallery-thumb]');
    if (thumb) {
      const main = document.getElementById('gallery-main');
      if (main) {
        main.style.opacity = '0';
        setTimeout(() => { main.src = thumb.dataset.src || thumb.src; main.style.opacity = '1'; }, 120);
      }
      document.querySelectorAll('[data-gallery-thumb]').forEach(t => t.classList.remove('active'));
      thumb.classList.add('active');
      return;
    }

    // Copy mã voucher
    const copyBtn = e.target.closest('[data-copy]');
    if (copyBtn) {
      e.preventDefault();
      navigator.clipboard?.writeText(copyBtn.dataset.copy).then(() => showToast('Đã sao chép mã ' + copyBtn.dataset.copy, 'success'));
      return;
    }

    // Sidebar mobile
    const toggle = e.target.closest('[data-sidebar-toggle]');
    if (toggle) {
      document.querySelector('.sidebar')?.classList.toggle('show');
      document.querySelector('.sidebar-backdrop')?.classList.toggle('show');
      return;
    }
    if (e.target.classList.contains('sidebar-backdrop')) {
      e.target.classList.remove('show');
      document.querySelector('.sidebar')?.classList.remove('show');
    }
  });

  /* ---------- Xác nhận trước khi submit (modal thay cho confirm()) ---------- */
  let pendingForm = null;
  document.addEventListener('submit', (e) => {
    const form = e.target;
    if (form.matches('form[data-confirm]') && !form.dataset.confirmed) {
      e.preventDefault();
      pendingForm = form;
      const modalEl = document.getElementById('confirmModal');
      if (!modalEl) {
        if (window.confirm(form.dataset.confirm)) { form.dataset.confirmed = '1'; form.submit(); }
        return;
      }
      modalEl.querySelector('[data-confirm-message]').textContent = form.dataset.confirm;
      const okBtn = modalEl.querySelector('[data-confirm-ok]');
      okBtn.className = 'btn ' + (form.dataset.confirmClass || 'btn-danger');
      okBtn.textContent = form.dataset.confirmLabel || 'Xác nhận';
      bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }
  });
  document.addEventListener('click', (e) => {
    if (e.target.closest('[data-confirm-ok]') && pendingForm) {
      pendingForm.dataset.confirmed = '1';
      const modalEl = document.getElementById('confirmModal');
      bootstrap.Modal.getOrCreateInstance(modalEl).hide();
      pendingForm.submit();
      pendingForm = null;
    }
  });

  /* ---------- Tự submit form khi đổi số lượng trong giỏ ---------- */
  document.addEventListener('change', (e) => {
    const input = e.target;
    if (input.matches('[data-auto-submit]')) {
      input.closest('form')?.submit();
    }
    // Xem trước ảnh upload
    if (input.matches('input[type="file"][data-preview]')) {
      const target = document.querySelector(input.dataset.preview);
      if (!target) return;
      target.innerHTML = '';
      Array.from(input.files || []).forEach(file => {
        if (!file.type.startsWith('image/')) return;
        const img = document.createElement('img');
        img.src = URL.createObjectURL(file);
        target.appendChild(img);
      });
      const nameEl = document.querySelector(input.dataset.previewName);
      if (nameEl) nameEl.textContent = input.files.length ? `Đã chọn ${input.files.length} ảnh` : '';
    }
  });

  /* ---------- Gợi ý tìm kiếm ---------- */
  const searchInput = document.getElementById('search-input');
  const suggestBox = document.getElementById('search-suggest');
  if (searchInput && suggestBox) {
    let timer = null;
    let lastQuery = '';
    const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    const render = (data, q) => {
      if (!data.products.length && !data.shops.length) { suggestBox.classList.remove('show'); return; }
      let html = '';
      if (data.shops.length) {
        html += '<div class="group">Shop</div>';
        data.shops.forEach(s => {
          const logo = s.logo ? `<img src="${esc(s.logo)}" alt="">` : `<span class="avatar avatar-sm shop-logo">${esc(s.initials)}</span>`;
          html += `<a class="item" href="/shops/${esc(s.slug)}">${logo}<div><div class="fw-semibold">${esc(s.name)}</div><small class="text-muted">${s.products} sản phẩm</small></div></a>`;
        });
      }
      if (data.products.length) {
        html += '<div class="group">Sản phẩm</div>';
        data.products.forEach(p => {
          html += `<a class="item" href="/products/${esc(p.slug)}"><img src="${esc(p.thumbnail || '/images/placeholder.svg')}" alt="">
            <div class="min-w-0"><div class="line-clamp-1 fw-semibold">${esc(p.name)}</div><small><span class="price">${esc(p.price)}</span> · <span class="text-muted">${esc(p.shop)}</span></small></div></a>`;
        });
      }
      html += `<a class="item justify-content-center text-primary fw-semibold" href="/products?keyword=${encodeURIComponent(q)}"><i class="bi bi-search me-1"></i>Xem tất cả kết quả cho "${esc(q)}"</a>`;
      suggestBox.innerHTML = html;
      suggestBox.classList.add('show');
    };
    searchInput.addEventListener('input', () => {
      const q = searchInput.value.trim();
      clearTimeout(timer);
      if (q.length < 2) { suggestBox.classList.remove('show'); return; }
      timer = setTimeout(async () => {
        lastQuery = q;
        try {
          const res = await fetch('/api/search/suggest?q=' + encodeURIComponent(q), { headers: { 'Accept': 'application/json' } });
          const data = await res.json();
          if (q === lastQuery) render(data, q);
        } catch (_) { /* bỏ qua */ }
      }, 220);
    });
    document.addEventListener('click', (e) => {
      if (!e.target.closest('.search-box')) suggestBox.classList.remove('show');
    });
    searchInput.addEventListener('focus', () => { if (suggestBox.innerHTML && searchInput.value.trim().length >= 2) suggestBox.classList.add('show'); });
  }

  /* ---------- Đếm ngược flash sale (đến hết ngày) ---------- */
  const cd = document.querySelector('[data-countdown]');
  if (cd) {
    const tick = () => {
      const now = new Date();
      const end = new Date(now); end.setHours(23, 59, 59, 999);
      let diff = Math.max(0, Math.floor((end - now) / 1000));
      const h = Math.floor(diff / 3600), m = Math.floor((diff % 3600) / 60), s = diff % 60;
      cd.innerHTML = [h, m, s].map(v => `<span>${String(v).padStart(2, '0')}</span>`).join('<b>:</b>');
    };
    tick();
    setInterval(tick, 1000);
  }

  /* ---------- Xuất hiện khi cuộn + ảnh mờ dần ---------- */
  const revealEls = Array.from(document.querySelectorAll('.reveal'));
  const revealAll = () => revealEls.forEach(el => el.classList.add('in'));
  if (reduceMotion || !('IntersectionObserver' in window)) {
    revealAll();
  } else {
    const io = new IntersectionObserver((entries) => {
      entries.forEach(en => { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); } });
    }, { rootMargin: '0px 0px -4% 0px', threshold: 0 });
    revealEls.forEach(el => io.observe(el));
    // Dự phòng: kiểm tra theo vị trí khi cuộn / đổi kích thước và sau một khoảng thời gian
    let ticking = false;
    const check = () => {
      ticking = false;
      const h = window.innerHeight || document.documentElement.clientHeight;
      revealEls.forEach(el => { if (!el.classList.contains('in') && el.getBoundingClientRect().top < h * 1.05) el.classList.add('in'); });
    };
    const onScroll = () => { if (!ticking) { ticking = true; requestAnimationFrame(check); } };
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll);
    window.addEventListener('load', check);
    setTimeout(check, 300);
    setTimeout(revealAll, 3500);
  }
  document.querySelectorAll('img.fade-img').forEach(img => {
    if (img.complete) img.classList.add('is-loaded');
    else img.addEventListener('load', () => img.classList.add('is-loaded'), { once: true });
    img.addEventListener('error', () => img.classList.add('is-loaded'), { once: true });
  });

  /* ---------- Flash messages từ server ---------- */
  document.querySelectorAll('[data-flash]').forEach(el => {
    showToast(el.dataset.flash, el.dataset.flashType || 'success');
  });

  /* ---------- Mở modal theo yêu cầu server ---------- */
  document.querySelectorAll('[data-open-modal]').forEach(el => {
    const m = document.getElementById(el.dataset.openModal);
    if (m) bootstrap.Modal.getOrCreateInstance(m).show();
  });

  /* ---------- Tooltip ---------- */
  document.querySelectorAll('[data-bs-toggle="tooltip"]').forEach(el => new bootstrap.Tooltip(el));

  /* ---------- Thanh khoảng giá: đảm bảo min <= max ---------- */
  const priceForm = document.getElementById('price-filter-form');
  if (priceForm) {
    priceForm.addEventListener('submit', (e) => {
      const min = priceForm.querySelector('[name="minPrice"]');
      const max = priceForm.querySelector('[name="maxPrice"]');
      if (min.value && max.value && Number(min.value) > Number(max.value)) {
        e.preventDefault();
        showToast('Khoảng giá không hợp lệ', 'warning');
      }
    });
  }

  /* ---------- Biểu đồ dashboard (Chart.js) ---------- */
  const css = (name) => getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  window.renderRevenueChart = function (canvasId, series, options = {}) {
    const el = document.getElementById(canvasId);
    if (!el || typeof Chart === 'undefined') return null;
    const ctx = el.getContext('2d');
    const teal = css('--teal') || '#0f8b8d';
    const coral = css('--coral') || '#ee6c4d';
    const grid = css('--line') || '#e7e2d7';
    const text = css('--muted') || '#6d7189';
    const grad = ctx.createLinearGradient(0, 0, 0, 300);
    grad.addColorStop(0, 'rgba(15,139,141,.35)');
    grad.addColorStop(1, 'rgba(15,139,141,0)');
    Chart.defaults.font.family = 'Be Vietnam Pro, system-ui, sans-serif';
    Chart.defaults.color = text;
    return new Chart(ctx, {
      type: 'bar',
      data: {
        labels: series.labels,
        datasets: [
          { type: 'line', label: 'Doanh thu', data: series.revenue, borderColor: teal, backgroundColor: grad, fill: true, tension: .38, yAxisID: 'y', pointRadius: 3, pointBackgroundColor: teal, borderWidth: 2.5 },
          { type: 'bar', label: 'Số đơn', data: series.orders, backgroundColor: coral + '99', borderRadius: 8, yAxisID: 'y1', maxBarThickness: 26 }
        ]
      },
      options: {
        responsive: true, maintainAspectRatio: false,
        interaction: { mode: 'index', intersect: false },
        plugins: {
          legend: { position: 'top', align: 'end', labels: { usePointStyle: true, boxWidth: 8, font: { size: 11 } } },
          tooltip: { callbacks: { label: (c) => c.dataset.label + ': ' + (c.dataset.yAxisID === 'y' ? money(c.parsed.y) : c.parsed.y + ' đơn') } }
        },
        scales: {
          x: { grid: { display: false }, ticks: { font: { size: 11 } } },
          y: { position: 'left', grid: { color: grid }, ticks: { callback: (v) => v >= 1e6 ? (v / 1e6).toFixed(1).replace('.0', '') + 'tr' : v >= 1e3 ? (v / 1e3) + 'k' : v, font: { size: 11 } } },
          y1: { position: 'right', grid: { drawOnChartArea: false }, ticks: { precision: 0, font: { size: 11 } } }
        },
        ...options
      }
    });
  };

  window.renderStatusChart = function (canvasId, labels, values, colors) {
    const el = document.getElementById(canvasId);
    if (!el || typeof Chart === 'undefined') return null;
    return new Chart(el.getContext('2d'), {
      type: 'doughnut',
      data: { labels, datasets: [{ data: values, backgroundColor: colors, borderWidth: 2, borderColor: css('--paper') || '#fff', hoverOffset: 6 }] },
      options: { responsive: true, maintainAspectRatio: false, cutout: '70%', plugins: { legend: { position: 'right', labels: { usePointStyle: true, boxWidth: 8, font: { size: 11 } } } } }
    });
  };
})();
