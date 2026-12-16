// PRJ-6: Araç Servis ve Bakım Yönetim Sistemi — Frontend Uygulaması

const state = {
    token: localStorage.getItem('servis_token') || null,
    user: null,
    activePage: null,
    serviceTypes: [],
    pricingStrategies: [],
    notifications: []
};

const WORK_ORDER_STEPS = [
    { code: 'BEKLIYOR', label: 'Bekliyor' },
    { code: 'ISLEME_ALINDI', label: 'İşleme Alındı' },
    { code: 'BAKIM_DEVAM_EDIYOR', label: 'Bakım/Onarım' },
    { code: 'TAMAMLANDI', label: 'Tamamlandı' },
    { code: 'TESLIM_EDILDI', label: 'Teslim Edildi' }
];

const STATUS_LABELS = {
    BEKLIYOR: 'Bekliyor',
    ONAYLANDI: 'Onaylandı',
    IS_EMRINE_DONUSTU: 'İş Emrine Dönüştü',
    ISLEME_ALINDI: 'İşleme Alındı',
    BAKIM_DEVAM_EDIYOR: 'Bakım/Onarım Devam Ediyor',
    TAMAMLANDI: 'Tamamlandı',
    TESLIM_EDILDI: 'Teslim Edildi',
    IPTAL_EDILDI: 'İptal Edildi'
};

const PRICING_LABELS = {
    STANDARD: 'Standart',
    URGENT: 'Acil (+%25)',
    DISCOUNTED: 'İndirimli (%15)'
};

// ==================== API HELPER ====================
async function api(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.token) {
        headers['X-Auth-Token'] = state.token;
    }
    const resp = await fetch(path, { ...options, headers });
    const text = await resp.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }

    if (!resp.ok) {
        const msg = (data && data.error) ? data.error : `İstek başarısız (${resp.status})`;
        if (resp.status === 401 && state.token && !path.includes('/api/auth/login')) {
            clearSession();
        }
        throw new Error(msg);
    }
    return data;
}

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 4200);
}

function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function formatMoney(val) {
    const num = Number(val || 0);
    return num.toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' ₺';
}

function formatDateTime(dt) {
    if (!dt) return '-';
    return String(dt).replace('T', ' ').substring(0, 16);
}

// ==================== AUTH FLOW ====================
function switchAuthTab(tab) {
    const isLogin = tab === 'login';
    document.getElementById('tab-login').classList.toggle('active', isLogin);
    document.getElementById('tab-register').classList.toggle('active', !isLogin);
    document.getElementById('login-form').classList.toggle('hidden', !isLogin);
    document.getElementById('register-form').classList.toggle('hidden', isLogin);
}

function fillDemoLogin(email, password) {
    switchAuthTab('login');
    document.getElementById('login-email').value = email;
    document.getElementById('login-password').value = password;
    showToast('Demo hesap bilgileri dolduruldu. "Giriş Yap" butonuna tıklayabilirsiniz.', 'info');
}

async function handleLogin(e) {
    e.preventDefault();
    try {
        const email = document.getElementById('login-email').value.trim();
        const password = document.getElementById('login-password').value;
        const res = await api('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ email, password })
        });
        state.token = res.token;
        state.user = res.user;
        localStorage.setItem('servis_token', res.token);
        showToast(`Hoş geldiniz, ${res.user.fullName}!`, 'success');
        await enterApp();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    try {
        const body = {
            fullName: document.getElementById('reg-fullname').value.trim(),
            email: document.getElementById('reg-email').value.trim(),
            phone: document.getElementById('reg-phone').value.trim(),
            address: document.getElementById('reg-address').value.trim(),
            password: document.getElementById('reg-password').value
        };
        const res = await api('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify(body)
        });
        state.token = res.token;
        state.user = res.user;
        localStorage.setItem('servis_token', res.token);
        showToast('Müşteri kaydınız oluşturuldu!', 'success');
        await enterApp();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleLogout() {
    try {
        if (state.token) {
            await api('/api/auth/logout', { method: 'POST' });
        }
    } catch { /* ignore */ }
    clearSession();
    showToast('Oturum kapatıldı.', 'info');
}

function clearSession() {
    state.token = null;
    state.user = null;
    localStorage.removeItem('servis_token');
    document.getElementById('app-view').classList.add('hidden');
    document.getElementById('auth-view').classList.remove('hidden');
}

// ==================== APP BOOTSTRAP ====================
async function init() {
    if (state.token) {
        try {
            state.user = await api('/api/auth/me');
            await enterApp();
            return;
        } catch {
            clearSession();
        }
    }
    document.getElementById('auth-view').classList.remove('hidden');
}

async function enterApp() {
    document.getElementById('auth-view').classList.add('hidden');
    document.getElementById('app-view').classList.remove('hidden');

    const u = state.user;
    document.getElementById('sidebar-user-name').textContent = u.fullName;
    document.getElementById('sidebar-user-email').textContent = u.email;
    document.getElementById('user-avatar').textContent = (u.fullName || 'U').charAt(0).toUpperCase();
    document.getElementById('sidebar-role-label').textContent = u.roleDisplayName || u.role;

    const badge = document.getElementById('topbar-role-badge');
    badge.textContent = u.roleDisplayName || u.role;
    badge.className = 'role-pill ' + (u.role === 'ADMIN' ? 'pill-admin' : u.role === 'SERVICE_STAFF' ? 'pill-staff' : 'pill-customer');

    const notifBell = document.getElementById('notif-bell-btn');
    notifBell.classList.toggle('hidden', u.role !== 'CUSTOMER');

    // Ortak referans verileri
    state.serviceTypes = await api('/api/service-types');
    state.pricingStrategies = await api('/api/work-orders/pricing-strategies');
    if (u.role === 'CUSTOMER') {
        await refreshNotifications();
    }

    buildNavigation();
    const defaultPage = u.role === 'ADMIN' ? 'admin-dashboard'
        : u.role === 'SERVICE_STAFF' ? 'staff-appointments'
        : 'customer-overview';
    navigateTo(defaultPage);
}

async function refreshNotifications() {
    try {
        state.notifications = await api('/api/notifications');
        const unread = state.notifications.filter(n => !n.read).length;
        const badge = document.getElementById('notif-badge');
        badge.textContent = unread;
        badge.classList.toggle('hidden', unread === 0);
        const navBadge = document.getElementById('nav-notif-badge');
        if (navBadge) {
            navBadge.textContent = unread;
            navBadge.classList.toggle('hidden', unread === 0);
        }
    } catch { /* ignore */ }
}

function buildNavigation() {
    const role = state.user.role;
    let items = [];

    if (role === 'CUSTOMER') {
        const unread = state.notifications.filter(n => !n.read).length;
        items = [
            { id: 'customer-overview', icon: '🏠', label: 'Genel Bakış' },
            { id: 'customer-vehicles', icon: '🚗', label: 'Araçlarım' },
            { id: 'customer-appointments', icon: '📅', label: 'Randevularım' },
            { id: 'customer-workorders', icon: '🔧', label: 'İş Emirleri & Geçmiş' },
            { id: 'notifications', icon: '🔔', label: 'Bildirimler', badge: unread },
            { id: 'profile', icon: '👤', label: 'Profilim' }
        ];
    } else if (role === 'SERVICE_STAFF') {
        items = [
            { id: 'staff-appointments', icon: '📅', label: 'Randevu Yönetimi' },
            { id: 'staff-workorders', icon: '🔧', label: 'İş Emirleri (State/Strategy)' },
            { id: 'staff-customers', icon: '👥', label: 'Müşteri & Araçlar' },
            { id: 'maintenance-history', icon: '📋', label: 'Bakım Geçmişi' },
            { id: 'profile', icon: '👤', label: 'Profilim' }
        ];
    } else if (role === 'ADMIN') {
        items = [
            { id: 'admin-dashboard', icon: '📊', label: 'Özet Panel' },
            { id: 'admin-staff', icon: '🧑‍🔧', label: 'Servis Personeli' },
            { id: 'admin-services', icon: '🏷️', label: 'Servis Türleri & Fiyatlar' },
            { id: 'staff-appointments', icon: '📅', label: 'Tüm Randevular' },
            { id: 'staff-workorders', icon: '🔧', label: 'Tüm İş Emirleri' },
            { id: 'staff-customers', icon: '👥', label: 'Müşteri & Araçlar' },
            { id: 'maintenance-history', icon: '📋', label: 'Bakım Geçmişi' },
            { id: 'profile', icon: '👤', label: 'Profilim' }
        ];
    }

    const nav = document.getElementById('sidebar-nav');
    nav.innerHTML = items.map(item => `
        <button type="button" class="nav-item" id="nav-${item.id}" onclick="navigateTo('${item.id}')">
            <span class="nav-item-left"><span>${item.icon}</span> <span>${item.label}</span></span>
            ${item.id === 'notifications'
                ? `<span id="nav-notif-badge" class="nav-badge ${item.badge ? '' : 'hidden'}">${item.badge || 0}</span>`
                : ''}
        </button>
    `).join('');
}

function toggleSidebar() {
    document.getElementById('sidebar').classList.toggle('open');
}

async function navigateTo(pageId) {
    state.activePage = pageId;
    document.querySelectorAll('.nav-item').forEach(el => el.classList.remove('active'));
    const activeBtn = document.getElementById(`nav-${pageId}`);
    if (activeBtn) activeBtn.classList.add('active');
    document.getElementById('sidebar').classList.remove('open');

    const titleMap = {
        'customer-overview': 'Müşteri Paneli — Genel Bakış',
        'customer-vehicles': 'Araçlarım',
        'customer-appointments': 'Randevularım',
        'customer-workorders': 'İş Emri Takibi & Bakım Geçmişi',
        'notifications': 'Bildirimlerim',
        'staff-appointments': 'Randevu Yönetimi',
        'staff-workorders': 'İş Emirleri Yönetimi',
        'staff-customers': 'Müşteri ve Araç Yönetimi',
        'maintenance-history': 'Araç Bakım Geçmişi',
        'admin-dashboard': 'Yönetici Özet Paneli',
        'admin-staff': 'Servis Personeli Yönetimi',
        'admin-services': 'Servis Türleri ve Fiyat Listesi',
        'profile': 'Profil Bilgilerim'
    };
    document.getElementById('page-title').textContent = titleMap[pageId] || 'Panel';

    const content = document.getElementById('content-area');
    content.innerHTML = '<div class="empty-state">Yükleniyor...</div>';

    try {
        switch (pageId) {
            case 'customer-overview': await renderCustomerOverview(); break;
            case 'customer-vehicles': await renderCustomerVehicles(); break;
            case 'customer-appointments': await renderCustomerAppointments(); break;
            case 'customer-workorders': await renderCustomerWorkOrders(); break;
            case 'notifications': await renderNotificationsPage(); break;
            case 'staff-appointments': await renderStaffAppointments(); break;
            case 'staff-workorders': await renderStaffWorkOrders(); break;
            case 'staff-customers': await renderStaffCustomers(); break;
            case 'maintenance-history': await renderMaintenanceHistory(); break;
            case 'admin-dashboard': await renderAdminDashboard(); break;
            case 'admin-staff': await renderAdminStaff(); break;
            case 'admin-services': await renderAdminServices(); break;
            case 'profile': renderProfilePage(); break;
        }
    } catch (err) {
        content.innerHTML = `<div class="card"><p style="color:var(--danger)">Hata: ${escapeHtml(err.message)}</p></div>`;
    }
}

// ==================== WORK ORDER STEPPER HELPER ====================
function renderStepper(status) {
    if (status === 'IPTAL_EDILDI') {
        return `<span class="badge badge-IPTAL_EDILDI">İptal Edildi</span>`;
    }
    const idx = WORK_ORDER_STEPS.findIndex(s => s.code === status);
    return `<div class="stepper">
        ${WORK_ORDER_STEPS.map((s, i) => {
            const cls = i < idx ? 'done' : i === idx ? 'current' : '';
            return `<span class="step-dot ${cls}">${s.label}</span>`;
        }).join('')}
    </div>`;
}

// ==================== CUSTOMER PAGES ====================
async function renderCustomerOverview() {
    const [vehicles, appointments, workOrders] = await Promise.all([
        api('/api/vehicles'),
        api('/api/appointments'),
        api('/api/work-orders')
    ]);
    await refreshNotifications();

    const activeWo = workOrders.filter(w => !['TESLIM_EDILDI', 'IPTAL_EDILDI'].includes(w.status));
    const unreadNotifs = state.notifications.filter(n => !n.read);

    document.getElementById('content-area').innerHTML = `
        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-label">Kayıtlı Araçlarım</div>
                <div class="stat-value">${vehicles.length}</div>
                <div class="stat-sub">Sistemde tanımlı araç</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Toplam Randevu</div>
                <div class="stat-value">${appointments.length}</div>
                <div class="stat-sub">Aktif & geçmiş randevular</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Aktif İş Emirleri</div>
                <div class="stat-value">${activeWo.length}</div>
                <div class="stat-sub">Serviste devam eden</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Okunmamış Bildirim</div>
                <div class="stat-value">${unreadNotifs.length}</div>
                <div class="stat-sub">Observer otomatik bildirimleri</div>
            </div>
        </div>

        <div class="card">
            <div class="card-header">
                <h3>🔧 Aktif İş Emirlerim</h3>
                <button class="btn btn-primary btn-sm" onclick="navigateTo('customer-appointments')">+ Yeni Randevu Oluştur</button>
            </div>
            ${activeWo.length === 0
                ? '<div class="empty-state">Şu anda serviste devam eden iş emriniz bulunmuyor.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>#</th><th>Araç</th><th>Servis Türü</th><th>Durum Süreci</th><th>Ücret</th></tr></thead>
                    <tbody>
                        ${activeWo.map(w => `<tr>
                            <td>#${w.id}</td>
                            <td><span class="plate-tag">${escapeHtml(w.vehiclePlate)}</span><br><small>${escapeHtml(w.vehicleBrandModel)}</small></td>
                            <td><strong>${escapeHtml(w.serviceTypeName)}</strong><br><small>${escapeHtml(w.technicianNotes || '')}</small></td>
                            <td>${renderStepper(w.status)}</td>
                            <td><strong>${formatMoney(w.totalPrice)}</strong></td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>

        <div class="card">
            <div class="card-header">
                <h3>🔔 Son Bildirimler</h3>
                <button class="btn btn-secondary btn-sm" onclick="navigateTo('notifications')">Tümünü Gör</button>
            </div>
            ${state.notifications.length === 0
                ? '<div class="empty-state">Henüz bildiriminiz yok.</div>'
                : `<div class="notif-list">
                    ${state.notifications.slice(0, 4).map(n => `
                        <div class="notif-item ${n.read ? '' : 'unread'}">
                            <div>
                                <h4>${escapeHtml(n.title)}</h4>
                                <p>${escapeHtml(n.message)}</p>
                                <small>${formatDateTime(n.createdAt)}</small>
                            </div>
                            ${!n.read ? `<button class="btn btn-secondary btn-sm" onclick="markNotifRead(${n.id})">Okundu</button>` : ''}
                        </div>
                    `).join('')}
                </div>`
            }
        </div>
    `;
}

async function renderCustomerVehicles() {
    const vehicles = await api('/api/vehicles');
    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🚗 Kayıtlı Araçlarım (${vehicles.length})</h3>
                <button class="btn btn-primary btn-sm" onclick="openVehicleModal()">+ Yeni Araç Ekle</button>
            </div>
            ${vehicles.length === 0
                ? '<div class="empty-state">Henüz aracınız yok. Randevu oluşturmak için önce araç ekleyin.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>Plaka</th><th>Marka / Model</th><th>Yıl</th><th>Kilometre</th><th>İşlem</th></tr></thead>
                    <tbody>
                        ${vehicles.map(v => `<tr>
                            <td><span class="plate-tag">${escapeHtml(v.plate)}</span></td>
                            <td><strong>${escapeHtml(v.brand)}</strong> ${escapeHtml(v.model)}</td>
                            <td>${v.year}</td>
                            <td>${Number(v.mileage).toLocaleString('tr-TR')} km</td>
                            <td>
                                <div class="btn-group">
                                    <button class="btn btn-secondary btn-sm" onclick='openVehicleModal(${JSON.stringify(v)})'>Düzenle</button>
                                    <button class="btn btn-danger btn-sm" onclick="deleteVehicle(${v.id}, '${escapeHtml(v.plate)}')">Sil</button>
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>
    `;
}

function openVehicleModal(vehicle = null, customers = null) {
    const isStaff = state.user.role !== 'CUSTOMER';
    const isEdit = Boolean(vehicle);
    const title = isEdit ? 'Araç Bilgilerini Güncelle' : 'Yeni Araç Ekle';

    let customerSelectHtml = '';
    if (isStaff && customers) {
        customerSelectHtml = `
            <div class="form-group">
                <label>Araç Sahibi Müşteri</label>
                <select id="v-customer-id" required>
                    <option value="">Müşteri seçiniz...</option>
                    ${customers.map(c => `<option value="${c.id}" ${vehicle && vehicle.customerId === c.id ? 'selected' : ''}>${escapeHtml(c.fullName)} (${escapeHtml(c.phone)})</option>`).join('')}
                </select>
            </div>
        `;
    }

    openModal(title, `
        <form onsubmit="submitVehicleForm(event, ${isEdit ? vehicle.id : 'null'})">
            ${customerSelectHtml}
            <div class="form-group">
                <label>Plaka</label>
                <input type="text" id="v-plate" required value="${escapeHtml(vehicle ? vehicle.plate : '')}" placeholder="34 ABC 123">
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>Marka</label>
                    <input type="text" id="v-brand" required value="${escapeHtml(vehicle ? vehicle.brand : '')}" placeholder="Toyota">
                </div>
                <div class="form-group">
                    <label>Model</label>
                    <input type="text" id="v-model" required value="${escapeHtml(vehicle ? vehicle.model : '')}" placeholder="Corolla">
                </div>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>Model Yılı</label>
                    <input type="number" id="v-year" required min="1950" max="2027" value="${vehicle ? vehicle.year : 2022}">
                </div>
                <div class="form-group">
                    <label>Kilometre (km)</label>
                    <input type="number" id="v-mileage" required min="0" value="${vehicle ? vehicle.mileage : 0}">
                </div>
            </div>
            <div class="btn-group" style="justify-content:flex-end;margin-top:14px;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">${isEdit ? 'Güncelle' : 'Kaydet'}</button>
            </div>
        </form>
    `);
}

async function submitVehicleForm(e, vehicleId) {
    e.preventDefault();
    try {
        const payload = {
            plate: document.getElementById('v-plate').value.trim(),
            brand: document.getElementById('v-brand').value.trim(),
            model: document.getElementById('v-model').value.trim(),
            year: parseInt(document.getElementById('v-year').value, 10),
            mileage: parseInt(document.getElementById('v-mileage').value, 10)
        };
        const custEl = document.getElementById('v-customer-id');
        if (custEl) payload.customerId = parseInt(custEl.value, 10);

        if (vehicleId) {
            await api(`/api/vehicles/${vehicleId}`, { method: 'PUT', body: JSON.stringify(payload) });
            showToast('Araç bilgileri güncellendi.', 'success');
        } else {
            await api('/api/vehicles', { method: 'POST', body: JSON.stringify(payload) });
            showToast('Yeni araç başarıyla eklendi.', 'success');
        }
        closeModal();
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function deleteVehicle(vehicleId, plate) {
    if (!confirm(`"${plate}" plakalı aracı silmek istediğinize emin misiniz?`)) return;
    try {
        await api(`/api/vehicles/${vehicleId}`, { method: 'DELETE' });
        showToast('Araç başarıyla silindi.', 'success');
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function renderCustomerAppointments() {
    const [vehicles, appointments, serviceTypes] = await Promise.all([
        api('/api/vehicles'),
        api('/api/appointments'),
        api('/api/service-types')
    ]);
    state.serviceTypes = serviceTypes;
    const today = new Date().toISOString().split('T')[0];

    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>➕ Yeni Servis Randevusu Oluştur</h3>
            </div>
            ${vehicles.length === 0
                ? '<p>Randevu oluşturmak için önce <a href="#" onclick="navigateTo(\'customer-vehicles\');return false;">Araçlarım</a> sayfasından araç eklemelisiniz.</p>'
                : `<form onsubmit="submitCustomerAppointment(event)">
                    <div class="form-row-3">
                        <div class="form-group">
                            <label>Araç Seçin</label>
                            <select id="apt-vehicle" required>
                                ${vehicles.map(v => `<option value="${v.id}">${escapeHtml(v.plate)} — ${escapeHtml(v.brand)} ${escapeHtml(v.model)}</option>`).join('')}
                            </select>
                        </div>
                        <div class="form-group">
                            <label>Servis Türü</label>
                            <select id="apt-service" required>
                                ${serviceTypes.map(st => `<option value="${st.id}">${escapeHtml(st.name)} (${formatMoney(st.basePrice)})</option>`).join('')}
                            </select>
                        </div>
                        <div class="form-group">
                            <label>Randevu Tarihi</label>
                            <input type="date" id="apt-date" required min="${today}" value="${today}">
                        </div>
                    </div>
                    <div class="form-group">
                        <label>Şikayet / Açıklama</label>
                        <textarea id="apt-desc" rows="2" placeholder="Aracınızla ilgili özel not veya şikayetlerinizi yazabilirsiniz..."></textarea>
                    </div>
                    <button type="submit" class="btn btn-primary">Randevu Oluştur</button>
                </form>`
            }
        </div>

        <div class="card">
            <div class="card-header">
                <h3>📅 Randevularım (${appointments.length})</h3>
            </div>
            ${appointments.length === 0
                ? '<div class="empty-state">Henüz randevunuz bulunmuyor.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>#</th><th>Tarih</th><th>Araç</th><th>Servis Türü</th><th>Açıklama</th><th>Durum</th><th>İşlem</th></tr></thead>
                    <tbody>
                        ${appointments.map(a => `<tr>
                            <td>#${a.id}</td>
                            <td><strong>${escapeHtml(a.appointmentDate)}</strong></td>
                            <td><span class="plate-tag">${escapeHtml(a.vehiclePlate)}</span><br><small>${escapeHtml(a.vehicleBrandModel)}</small></td>
                            <td>${escapeHtml(a.serviceTypeName)}<br><small>${formatMoney(a.serviceBasePrice)}</small></td>
                            <td>${escapeHtml(a.description || '-')}</td>
                            <td><span class="badge badge-${a.status}">${STATUS_LABELS[a.status] || a.status}</span></td>
                            <td>
                                <div class="btn-group">
                                    ${['BEKLIYOR', 'ONAYLANDI'].includes(a.status)
                                        ? `<button class="btn btn-warning btn-sm" onclick="cancelAppointment(${a.id})">İptal Et</button>`
                                        : ''}
                                    ${['BEKLIYOR', 'IPTAL_EDILDI'].includes(a.status)
                                        ? `<button class="btn btn-danger btn-sm" onclick="deleteAppointment(${a.id})">Sil</button>`
                                        : ''}
                                    ${a.status === 'IS_EMRINE_DONUSTU' ? '<small style="color:var(--slate-500)">-</small>' : ''}
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>
    `;
}

async function submitCustomerAppointment(e) {
    e.preventDefault();
    try {
        await api('/api/appointments', {
            method: 'POST',
            body: JSON.stringify({
                vehicleId: parseInt(document.getElementById('apt-vehicle').value, 10),
                serviceTypeId: parseInt(document.getElementById('apt-service').value, 10),
                appointmentDate: document.getElementById('apt-date').value,
                description: document.getElementById('apt-desc').value.trim()
            })
        });
        showToast('Randevunuz başarıyla oluşturuldu!', 'success');
        navigateTo('customer-appointments');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function cancelAppointment(id) {
    if (!confirm('Bu randevuyu iptal etmek istediğinize emin misiniz?')) return;
    try {
        await api(`/api/appointments/${id}/cancel`, { method: 'PUT' });
        showToast('Randevu iptal edildi.', 'info');
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function deleteAppointment(id) {
    if (!confirm(`#${id} numaralı randevu kaydını kalıcı olarak silmek istediğinize emin misiniz?`)) return;
    try {
        await api(`/api/appointments/${id}`, { method: 'DELETE' });
        showToast('Randevu kaydı silindi.', 'success');
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function renderCustomerWorkOrders() {
    const [workOrders, history] = await Promise.all([
        api('/api/work-orders'),
        api('/api/maintenance-history')
    ]);

    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🔧 İş Emirlerim (${workOrders.length})</h3>
            </div>
            ${workOrders.length === 0
                ? '<div class="empty-state">Henüz adınıza açılmış bir iş emri bulunmuyor.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>#</th><th>Araç</th><th>Servis / Teknisyen</th><th>Durum & Aşamalar</th><th>Fiyatlandırma</th><th>Notlar</th></tr></thead>
                    <tbody>
                        ${workOrders.map(w => `<tr>
                            <td><strong>#${w.id}</strong><br><small>${formatDateTime(w.createdAt)}</small></td>
                            <td><span class="plate-tag">${escapeHtml(w.vehiclePlate)}</span><br><small>${escapeHtml(w.vehicleBrandModel)}</small></td>
                            <td><strong>${escapeHtml(w.serviceTypeName)}</strong><br><small>Teknisyen: ${escapeHtml(w.staffName || 'Atanmadı')}</small></td>
                            <td>
                                <span class="badge badge-${w.status}">${STATUS_LABELS[w.status] || w.status}</span>
                                ${renderStepper(w.status)}
                            </td>
                            <td>
                                <strong>${formatMoney(w.totalPrice)}</strong><br>
                                <small>${PRICING_LABELS[w.pricingType] || w.pricingType} (Ek Parça: ${formatMoney(w.extraPartsCost)})</small>
                            </td>
                            <td>${escapeHtml(w.technicianNotes || '-')}</td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>

        <div class="card">
            <div class="card-header">
                <h3>📋 Araç Bakım Geçmişim (Otomatik Observer Kayıtları)</h3>
            </div>
            ${renderHistoryTable(history)}
        </div>
    `;
}

async function renderNotificationsPage() {
    await refreshNotifications();
    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🔔 Bildirimler (${state.notifications.length})</h3>
                ${state.notifications.some(n => !n.read)
                    ? `<button class="btn btn-secondary btn-sm" onclick="markAllNotifsRead()">Tümünü Okundu İşaretle</button>`
                    : ''}
            </div>
            ${state.notifications.length === 0
                ? '<div class="empty-state">Hiç bildiriminiz bulunmuyor.</div>'
                : `<div class="notif-list">
                    ${state.notifications.map(n => `
                        <div class="notif-item ${n.read ? '' : 'unread'}">
                            <div>
                                <h4>${escapeHtml(n.title)}</h4>
                                <p>${escapeHtml(n.message)}</p>
                                <small>${formatDateTime(n.createdAt)}</small>
                            </div>
                            ${!n.read ? `<button class="btn btn-secondary btn-sm" onclick="markNotifRead(${n.id})">Okundu</button>` : '<span class="badge badge-passive">Okundu</span>'}
                        </div>
                    `).join('')}
                </div>`
            }
        </div>
    `;
}

async function markNotifRead(id) {
    await api(`/api/notifications/${id}/read`, { method: 'PUT' });
    await refreshNotifications();
    navigateTo(state.activePage);
}

async function markAllNotifsRead() {
    await api('/api/notifications/read-all', { method: 'PUT' });
    await refreshNotifications();
    showToast('Tüm bildirimler okundu işaretlendi.', 'success');
    navigateTo('notifications');
}

// ==================== STAFF & ADMIN SHARED PAGES ====================
async function renderStaffAppointments(filters = {}) {
    const params = new URLSearchParams();
    if (filters.date) params.append('date', filters.date);
    if (filters.customer) params.append('customer', filters.customer);
    if (filters.plate) params.append('plate', filters.plate);
    if (filters.serviceTypeId) params.append('serviceTypeId', filters.serviceTypeId);
    if (filters.status) params.append('status', filters.status);

    const [appointments, serviceTypes] = await Promise.all([
        api('/api/appointments' + (params.toString() ? '?' + params.toString() : '')),
        api('/api/service-types?all=true')
    ]);
    state.serviceTypes = serviceTypes;

    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>📅 Randevu Filtreleme ve Yönetimi</h3>
            </div>
            <form class="filter-bar" onsubmit="applyAppointmentFilter(event)">
                <div class="filter-field">
                    <label>Tarih</label>
                    <input type="date" id="flt-date" value="${escapeHtml(filters.date || '')}">
                </div>
                <div class="filter-field">
                    <label>Müşteri</label>
                    <input type="text" id="flt-customer" placeholder="Ad soyad veya telefon..." value="${escapeHtml(filters.customer || '')}">
                </div>
                <div class="filter-field">
                    <label>Plaka</label>
                    <input type="text" id="flt-plate" placeholder="34 ABC..." value="${escapeHtml(filters.plate || '')}">
                </div>
                <div class="filter-field">
                    <label>Servis Türü</label>
                    <select id="flt-service">
                        <option value="">Tümü</option>
                        ${serviceTypes.map(st => `<option value="${st.id}" ${String(filters.serviceTypeId || '') === String(st.id) ? 'selected' : ''}>${escapeHtml(st.name)}</option>`).join('')}
                    </select>
                </div>
                <div class="filter-field">
                    <label>Durum</label>
                    <select id="flt-status">
                        <option value="">Tümü</option>
                        <option value="BEKLIYOR" ${filters.status === 'BEKLIYOR' ? 'selected' : ''}>Bekliyor</option>
                        <option value="ONAYLANDI" ${filters.status === 'ONAYLANDI' ? 'selected' : ''}>Onaylandı</option>
                        <option value="IS_EMRINE_DONUSTU" ${filters.status === 'IS_EMRINE_DONUSTU' ? 'selected' : ''}>İş Emrine Dönüştü</option>
                        <option value="IPTAL_EDILDI" ${filters.status === 'IPTAL_EDILDI' ? 'selected' : ''}>İptal Edildi</option>
                    </select>
                </div>
                <div class="btn-group">
                    <button type="submit" class="btn btn-primary btn-sm">Filtrele</button>
                    <button type="button" class="btn btn-secondary btn-sm" onclick="renderStaffAppointments({})">Temizle</button>
                </div>
            </form>

            ${appointments.length === 0
                ? '<div class="empty-state">Filtre kriterlerine uygun randevu bulunamadı.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>#</th><th>Tarih</th><th>Müşteri</th><th>Araç</th><th>Servis Türü</th><th>Durum</th><th>İşlemler</th></tr></thead>
                    <tbody>
                        ${appointments.map(a => `<tr>
                            <td>#${a.id}</td>
                            <td><strong>${escapeHtml(a.appointmentDate)}</strong></td>
                            <td>${escapeHtml(a.customerName)}<br><small>${escapeHtml(a.customerPhone)}</small></td>
                            <td><span class="plate-tag">${escapeHtml(a.vehiclePlate)}</span><br><small>${escapeHtml(a.vehicleBrandModel)}</small></td>
                            <td>${escapeHtml(a.serviceTypeName)}<br><small>${escapeHtml(a.description || '')}</small></td>
                            <td><span class="badge badge-${a.status}">${STATUS_LABELS[a.status] || a.status}</span></td>
                            <td>
                                <div class="btn-group">
                                    ${a.status === 'BEKLIYOR' ? `<button class="btn btn-success btn-sm" onclick="approveAppointment(${a.id})">Onayla</button>` : ''}
                                    ${['BEKLIYOR', 'ONAYLANDI'].includes(a.status) ? `<button class="btn btn-secondary btn-sm" onclick='openEditAppointmentModal(${JSON.stringify(a)})'>Düzenle</button>` : ''}
                                    ${['BEKLIYOR', 'ONAYLANDI'].includes(a.status) ? `<button class="btn btn-primary btn-sm" onclick='openCreateWorkOrderFromAptModal(${JSON.stringify(a)})'>İş Emri Aç</button>` : ''}
                                    ${['BEKLIYOR', 'ONAYLANDI'].includes(a.status) ? `<button class="btn btn-warning btn-sm" onclick="cancelAppointment(${a.id})">İptal</button>` : ''}
                                    ${a.status !== 'IS_EMRINE_DONUSTU' ? `<button class="btn btn-danger btn-sm" onclick="deleteAppointment(${a.id})">Sil</button>` : ''}
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>
    `;
}

function applyAppointmentFilter(e) {
    e.preventDefault();
    renderStaffAppointments({
        date: document.getElementById('flt-date').value,
        customer: document.getElementById('flt-customer').value.trim(),
        plate: document.getElementById('flt-plate').value.trim(),
        serviceTypeId: document.getElementById('flt-service').value,
        status: document.getElementById('flt-status').value
    });
}

function openEditAppointmentModal(apt) {
    const today = new Date().toISOString().split('T')[0];
    const activeServices = state.serviceTypes.filter(st => st.active);
    openModal(`Randevu Güncelle (#${apt.id})`, `
        <p style="margin-bottom:12px;font-size:13.5px;color:var(--slate-600);">
            <span class="plate-tag">${escapeHtml(apt.vehiclePlate)}</span> — <strong>${escapeHtml(apt.customerName)}</strong>
        </p>
        <form onsubmit="submitEditAppointment(event, ${apt.id})">
            <div class="form-row">
                <div class="form-group">
                    <label>Randevu Tarihi</label>
                    <input type="date" id="eapt-date" required min="${today}" value="${escapeHtml(apt.appointmentDate)}">
                </div>
                <div class="form-group">
                    <label>Servis Türü</label>
                    <select id="eapt-service" required>
                        ${activeServices.map(st => `<option value="${st.id}" ${st.id === apt.serviceTypeId ? 'selected' : ''}>${escapeHtml(st.name)} (${formatMoney(st.basePrice)})</option>`).join('')}
                    </select>
                </div>
            </div>
            <div class="form-group">
                <label>Açıklama</label>
                <textarea id="eapt-desc" rows="3">${escapeHtml(apt.description || '')}</textarea>
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">Randevuyu Güncelle</button>
            </div>
        </form>
    `);
}

async function submitEditAppointment(e, id) {
    e.preventDefault();
    try {
        await api(`/api/appointments/${id}`, {
            method: 'PUT',
            body: JSON.stringify({
                appointmentDate: document.getElementById('eapt-date').value,
                serviceTypeId: parseInt(document.getElementById('eapt-service').value, 10),
                description: document.getElementById('eapt-desc').value.trim()
            })
        });
        closeModal();
        showToast('Randevu bilgileri güncellendi.', 'success');
        navigateTo('staff-appointments');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function approveAppointment(id) {
    try {
        await api(`/api/appointments/${id}/approve`, { method: 'PUT' });
        showToast('Randevu onaylandı.', 'success');
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function openCreateWorkOrderFromAptModal(apt) {
    openModal(`Randevudan İş Emri Oluştur (#${apt.id})`, `
        <p style="margin-bottom:14px;font-size:13.5px;color:var(--slate-600);">
            <strong>${escapeHtml(apt.vehiclePlate)}</strong> (${escapeHtml(apt.customerName)}) için
            <strong>${escapeHtml(apt.serviceTypeName)}</strong> iş emri <em>WorkOrderBuilder</em> ve <em>PricingStrategy</em> desenleriyle oluşturulacak.
        </p>
        <form onsubmit="submitWorkOrderFromApt(event, ${apt.id})">
            <div class="form-group">
                <label>Fiyatlandırma Stratejisi (Strategy Deseni)</label>
                <select id="wo-pricing-type" onchange="updatePricePreview(${apt.serviceBasePrice})">
                    ${state.pricingStrategies.map(s => `<option value="${s.code}">${escapeHtml(s.displayName)}</option>`).join('')}
                </select>
            </div>
            <div class="form-group">
                <label>Ek Parça / İşçilik Ücreti (₺)</label>
                <input type="number" id="wo-extra-cost" step="0.01" min="0" value="0" oninput="updatePricePreview(${apt.serviceBasePrice})">
            </div>
            <div class="price-preview-box">
                <div>
                    <div style="font-size:12px;color:var(--slate-600);">Temel Ücret: ${formatMoney(apt.serviceBasePrice)}</div>
                    <div id="wo-preview-desc" style="font-size:12px;color:var(--slate-500);">Standart Fiyatlandırma</div>
                </div>
                <strong id="wo-preview-total">${formatMoney(apt.serviceBasePrice)}</strong>
            </div>
            <div class="form-group">
                <label>Teknisyen Notları</label>
                <textarea id="wo-notes" rows="3">${escapeHtml(apt.description || '')}</textarea>
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">İş Emri Oluştur</button>
            </div>
        </form>
    `);
}

async function updatePricePreview(basePrice) {
    const pricingType = document.getElementById('wo-pricing-type').value;
    const extraPartsCost = parseFloat(document.getElementById('wo-extra-cost').value || '0');
    const baseInput = document.getElementById('wo-base-price');
    const actualBase = baseInput ? parseFloat(baseInput.value || '0') : basePrice;

    try {
        const res = await api('/api/work-orders/pricing-preview', {
            method: 'POST',
            body: JSON.stringify({ basePrice: actualBase, pricingType, extraPartsCost })
        });
        document.getElementById('wo-preview-total').textContent = formatMoney(res.totalPrice);
        document.getElementById('wo-preview-desc').textContent = res.strategyName;
    } catch { /* ignore */ }
}

async function submitWorkOrderFromApt(e, appointmentId) {
    e.preventDefault();
    try {
        await api(`/api/work-orders/from-appointment/${appointmentId}`, {
            method: 'POST',
            body: JSON.stringify({
                pricingType: document.getElementById('wo-pricing-type').value,
                extraPartsCost: parseFloat(document.getElementById('wo-extra-cost').value || '0'),
                technicianNotes: document.getElementById('wo-notes').value.trim()
            })
        });
        closeModal();
        showToast('İş emri Builder & Observer desenleriyle oluşturuldu!', 'success');
        navigateTo('staff-workorders');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function renderStaffWorkOrders(filters = {}) {
    const params = new URLSearchParams();
    if (filters.status) params.append('status', filters.status);
    if (filters.plate) params.append('plate', filters.plate);

    const [workOrders, vehicles, serviceTypes] = await Promise.all([
        api('/api/work-orders' + (params.toString() ? '?' + params.toString() : '')),
        api('/api/vehicles'),
        api('/api/service-types')
    ]);
    state.serviceTypes = serviceTypes;

    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🔧 İş Emirleri Yönetimi (State, Strategy, Observer & Builder)</h3>
                <button class="btn btn-primary btn-sm" onclick='openDirectWorkOrderModal(${JSON.stringify(vehicles)})'>+ Doğrudan İş Emri Aç</button>
            </div>
            <form class="filter-bar" onsubmit="applyWorkOrderFilter(event)">
                <div class="filter-field">
                    <label>Plaka</label>
                    <input type="text" id="wo-flt-plate" placeholder="Plaka ara..." value="${escapeHtml(filters.plate || '')}">
                </div>
                <div class="filter-field">
                    <label>Durum</label>
                    <select id="wo-flt-status">
                        <option value="">Tümü</option>
                        ${['BEKLIYOR', 'ISLEME_ALINDI', 'BAKIM_DEVAM_EDIYOR', 'TAMAMLANDI', 'TESLIM_EDILDI', 'IPTAL_EDILDI']
                            .map(st => `<option value="${st}" ${filters.status === st ? 'selected' : ''}>${STATUS_LABELS[st]}</option>`).join('')}
                    </select>
                </div>
                <div class="btn-group">
                    <button type="submit" class="btn btn-primary btn-sm">Filtrele</button>
                    <button type="button" class="btn btn-secondary btn-sm" onclick="renderStaffWorkOrders({})">Temizle</button>
                </div>
            </form>

            ${workOrders.length === 0
                ? '<div class="empty-state">İş emri bulunamadı.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>#</th><th>Araç & Müşteri</th><th>Servis & Notlar</th><th>Durum (State Deseni)</th><th>Ücret (Strategy)</th><th>İşlemler</th></tr></thead>
                    <tbody>
                        ${workOrders.map(w => `<tr>
                            <td><strong>#${w.id}</strong><br><small>${formatDateTime(w.createdAt)}</small></td>
                            <td>
                                <span class="plate-tag">${escapeHtml(w.vehiclePlate)}</span><br>
                                <strong>${escapeHtml(w.customerName)}</strong><br>
                                <small>${escapeHtml(w.vehicleBrandModel)}</small>
                            </td>
                            <td>
                                <strong>${escapeHtml(w.serviceTypeName)}</strong><br>
                                <small>Teknisyen: ${escapeHtml(w.staffName || '-')}</small><br>
                                <small style="color:var(--slate-600)">${escapeHtml(w.technicianNotes || '')}</small>
                            </td>
                            <td>
                                <span class="badge badge-${w.status}">${STATUS_LABELS[w.status] || w.status}</span>
                                ${renderStepper(w.status)}
                            </td>
                            <td>
                                <strong>${formatMoney(w.totalPrice)}</strong><br>
                                <small>${PRICING_LABELS[w.pricingType] || w.pricingType}</small><br>
                                <small>Temel: ${formatMoney(w.basePrice)} + Ek: ${formatMoney(w.extraPartsCost)}</small>
                            </td>
                            <td>
                                <div class="btn-group">
                                    ${(w.allowedNextStatuses && w.allowedNextStatuses.length > 0)
                                        ? `<button class="btn btn-primary btn-sm" onclick='openStateTransitionModal(${JSON.stringify(w)})'>Durum İlerlet</button>`
                                        : ''}
                                    ${!['TESLIM_EDILDI', 'IPTAL_EDILDI'].includes(w.status)
                                        ? `<button class="btn btn-warning btn-sm" onclick='openPricingModal(${JSON.stringify(w)})'>Ücret Hesapla</button>`
                                        : ''}
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>
    `;
}

function applyWorkOrderFilter(e) {
    e.preventDefault();
    renderStaffWorkOrders({
        plate: document.getElementById('wo-flt-plate').value.trim(),
        status: document.getElementById('wo-flt-status').value
    });
}

function openDirectWorkOrderModal(vehicles) {
    if (!vehicles || vehicles.length === 0) {
        showToast('Önce sisteme araç eklenmelidir.', 'error');
        return;
    }
    const firstPrice = state.serviceTypes[0] ? state.serviceTypes[0].basePrice : 0;
    openModal('Doğrudan İş Emri Oluştur (Builder Deseni)', `
        <form onsubmit="submitDirectWorkOrder(event)">
            <div class="form-group">
                <label>Araç</label>
                <select id="dwo-vehicle" required>
                    ${vehicles.map(v => `<option value="${v.id}">${escapeHtml(v.plate)} — ${escapeHtml(v.brand)} ${escapeHtml(v.model)} (${escapeHtml(v.customerName)})</option>`).join('')}
                </select>
            </div>
            <div class="form-group">
                <label>Servis Türü</label>
                <select id="dwo-service" required onchange="onDirectServiceChange()">
                    ${state.serviceTypes.map(st => `<option value="${st.id}" data-price="${st.basePrice}">${escapeHtml(st.name)} (${formatMoney(st.basePrice)})</option>`).join('')}
                </select>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>Fiyatlandırma Stratejisi</label>
                    <select id="wo-pricing-type" onchange="onDirectServiceChange()">
                        ${state.pricingStrategies.map(s => `<option value="${s.code}">${escapeHtml(s.displayName)}</option>`).join('')}
                    </select>
                </div>
                <div class="form-group">
                    <label>Ek Parça Ücreti (₺)</label>
                    <input type="number" id="wo-extra-cost" step="0.01" min="0" value="0" oninput="onDirectServiceChange()">
                </div>
            </div>
            <div class="price-preview-box">
                <div id="wo-preview-desc" style="font-size:13px;color:var(--slate-600);">Standart Fiyatlandırma</div>
                <strong id="wo-preview-total">${formatMoney(firstPrice)}</strong>
            </div>
            <div class="form-group">
                <label>Teknisyen Notları</label>
                <textarea id="dwo-notes" rows="2" placeholder="Yapılacak işlemler..."></textarea>
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">İş Emri Oluştur</button>
            </div>
        </form>
    `);
}

function onDirectServiceChange() {
    const sel = document.getElementById('dwo-service');
    const opt = sel.options[sel.selectedIndex];
    const basePrice = parseFloat(opt.getAttribute('data-price') || '0');
    updatePricePreview(basePrice);
}

async function submitDirectWorkOrder(e) {
    e.preventDefault();
    try {
        await api('/api/work-orders', {
            method: 'POST',
            body: JSON.stringify({
                vehicleId: parseInt(document.getElementById('dwo-vehicle').value, 10),
                serviceTypeId: parseInt(document.getElementById('dwo-service').value, 10),
                pricingType: document.getElementById('wo-pricing-type').value,
                extraPartsCost: parseFloat(document.getElementById('wo-extra-cost').value || '0'),
                technicianNotes: document.getElementById('dwo-notes').value.trim()
            })
        });
        closeModal();
        showToast('İş emri oluşturuldu!', 'success');
        navigateTo('staff-workorders');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function openStateTransitionModal(wo) {
    const allStates = ['BEKLIYOR', 'ISLEME_ALINDI', 'BAKIM_DEVAM_EDIYOR', 'TAMAMLANDI', 'TESLIM_EDILDI', 'IPTAL_EDILDI'];
    const allowed = wo.allowedNextStatuses || [];
    openModal(`İş Emri Durum Geçişi (#${wo.id}) — State Deseni`, `
        <p style="margin-bottom:12px;font-size:13.5px;">
            Mevcut Durum: <span class="badge badge-${wo.status}">${STATUS_LABELS[wo.status]}</span>
        </p>
        <p style="margin-bottom:14px;font-size:12.5px;color:var(--slate-500);">
            İzin verilen sonraki adımlar işaretlenmiştir. State deseni doğrulamasını test etmek için geçersiz bir durum da seçebilirsiniz (sunucu engelleyecektir).
        </p>
        <form onsubmit="submitStateTransition(event, ${wo.id})">
            <div class="form-group">
                <label>Hedef Durum</label>
                <select id="st-target" required>
                    ${allStates.filter(s => s !== wo.status).map(s => {
                        const isValid = allowed.includes(s);
                        return `<option value="${s}" ${isValid && s !== 'IPTAL_EDILDI' ? 'selected' : ''}>
                            ${isValid ? '✅ ' : '⛔ (Geçersiz) '}${STATUS_LABELS[s]}
                        </option>`;
                    }).join('')}
                </select>
            </div>
            <div class="form-group">
                <label>Teknisyen Güncelleme Notu</label>
                <textarea id="st-notes" rows="3" placeholder="Yapılan işlem veya teslim notu...">${escapeHtml(wo.technicianNotes || '')}</textarea>
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">Durumu Güncelle</button>
            </div>
        </form>
    `);
}

async function submitStateTransition(e, workOrderId) {
    e.preventDefault();
    try {
        const res = await api(`/api/work-orders/${workOrderId}/status`, {
            method: 'PUT',
            body: JSON.stringify({
                targetStatus: document.getElementById('st-target').value,
                technicianNotes: document.getElementById('st-notes').value.trim()
            })
        });
        closeModal();
        showToast(`İş emri "${STATUS_LABELS[res.status]}" durumuna geçirildi. Müşteri bildirimi ve bakım geçmişi güncellendi!`, 'success');
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function openPricingModal(wo) {
    openModal(`Ücret Hesaplama (#${wo.id}) — Strategy Deseni`, `
        <form onsubmit="submitPricingUpdate(event, ${wo.id})">
            <div class="form-group">
                <label>Fiyatlandırma Stratejisi</label>
                <select id="wo-pricing-type" onchange="updatePricePreview(${wo.basePrice})">
                    ${state.pricingStrategies.map(s => `<option value="${s.code}" ${wo.pricingType === s.code ? 'selected' : ''}>${escapeHtml(s.displayName)}</option>`).join('')}
                </select>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>Servis Temel Ücreti (₺)</label>
                    <input type="number" id="wo-base-price" step="0.01" min="0" value="${wo.basePrice}" oninput="updatePricePreview(${wo.basePrice})">
                </div>
                <div class="form-group">
                    <label>Ek Parça / İşçilik (₺)</label>
                    <input type="number" id="wo-extra-cost" step="0.01" min="0" value="${wo.extraPartsCost}" oninput="updatePricePreview(${wo.basePrice})">
                </div>
            </div>
            <div class="price-preview-box">
                <div id="wo-preview-desc" style="font-size:13px;color:var(--slate-600);">${PRICING_LABELS[wo.pricingType] || wo.pricingType}</div>
                <strong id="wo-preview-total">${formatMoney(wo.totalPrice)}</strong>
            </div>
            <div class="form-group">
                <label>Teknisyen Notları</label>
                <textarea id="pr-notes" rows="2">${escapeHtml(wo.technicianNotes || '')}</textarea>
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">Hesapla ve Kaydet</button>
            </div>
        </form>
    `);
}

async function submitPricingUpdate(e, workOrderId) {
    e.preventDefault();
    try {
        const res = await api(`/api/work-orders/${workOrderId}/pricing`, {
            method: 'PUT',
            body: JSON.stringify({
                pricingType: document.getElementById('wo-pricing-type').value,
                basePrice: parseFloat(document.getElementById('wo-base-price').value || '0'),
                extraPartsCost: parseFloat(document.getElementById('wo-extra-cost').value || '0'),
                technicianNotes: document.getElementById('pr-notes').value.trim()
            })
        });
        closeModal();
        showToast(`Ücret Strategy deseniyle hesaplandı ve kaydedildi: ${formatMoney(res.totalPrice)}`, 'success');
        navigateTo(state.activePage);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function renderStaffCustomers(searchQuery = '') {
    const qParam = searchQuery ? '?q=' + encodeURIComponent(searchQuery) : '';
    const [customers, vehicles] = await Promise.all([
        api('/api/customers' + qParam),
        api('/api/vehicles' + qParam)
    ]);

    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🔍 Müşteri ve Araç Arama (Ad / Telefon / Plaka)</h3>
                <div class="btn-group">
                    <button class="btn btn-primary btn-sm" onclick="openCustomerModal()">+ Yeni Müşteri</button>
                    <button class="btn btn-success btn-sm" onclick='openVehicleModal(null, ${JSON.stringify(customers)})'>+ Yeni Araç</button>
                </div>
            </div>
            <form class="filter-bar" onsubmit="event.preventDefault(); renderStaffCustomers(document.getElementById('cust-search').value.trim())">
                <div class="filter-field">
                    <label>Arama Terimi</label>
                    <input type="text" id="cust-search" placeholder="Müşteri adı, telefon veya plaka..." value="${escapeHtml(searchQuery)}">
                </div>
                <div class="btn-group">
                    <button type="submit" class="btn btn-primary btn-sm">Ara</button>
                    <button type="button" class="btn btn-secondary btn-sm" onclick="renderStaffCustomers('')">Sıfırla</button>
                </div>
            </form>

            <h4 style="margin-bottom:10px;">👥 Müşteriler (${customers.length})</h4>
            ${customers.length === 0
                ? '<div class="empty-state">Müşteri bulunamadı.</div>'
                : `<div class="table-wrap" style="margin-bottom:24px;"><table>
                    <thead><tr><th>Ad Soyad</th><th>E-posta</th><th>Telefon</th><th>Adres</th><th>Durum</th><th>İşlem</th></tr></thead>
                    <tbody>
                        ${customers.map(c => `<tr>
                            <td><strong>${escapeHtml(c.fullName)}</strong></td>
                            <td>${escapeHtml(c.email)}</td>
                            <td>${escapeHtml(c.phone)}</td>
                            <td>${escapeHtml(c.address || '-')}</td>
                            <td><span class="badge ${c.active ? 'badge-active' : 'badge-passive'}">${c.active ? 'Aktif' : 'Pasif'}</span></td>
                            <td><button class="btn btn-secondary btn-sm" onclick='openCustomerModal(${JSON.stringify(c)})'>Düzenle</button></td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }

            <h4 style="margin-bottom:10px;">🚗 Araçlar (${vehicles.length})</h4>
            ${vehicles.length === 0
                ? '<div class="empty-state">Araç bulunamadı.</div>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>Plaka</th><th>Marka / Model</th><th>Yıl</th><th>KM</th><th>Müşteri</th><th>İşlem</th></tr></thead>
                    <tbody>
                        ${vehicles.map(v => `<tr>
                            <td><span class="plate-tag">${escapeHtml(v.plate)}</span></td>
                            <td><strong>${escapeHtml(v.brand)}</strong> ${escapeHtml(v.model)}</td>
                            <td>${v.year}</td>
                            <td>${Number(v.mileage).toLocaleString('tr-TR')} km</td>
                            <td>${escapeHtml(v.customerName)}<br><small>${escapeHtml(v.customerPhone)}</small></td>
                            <td>
                                <div class="btn-group">
                                    <button class="btn btn-secondary btn-sm" onclick='openVehicleModal(${JSON.stringify(v)}, ${JSON.stringify(customers)})'>Düzenle</button>
                                    <button class="btn btn-danger btn-sm" onclick="deleteVehicle(${v.id}, '${escapeHtml(v.plate)}')">Sil</button>
                                </div>
                            </td>
                        </tr>`).join('')}
                    </tbody>
                </table></div>`
            }
        </div>
    `;
}

function openCustomerModal(customer = null) {
    const isEdit = Boolean(customer);
    openModal(isEdit ? 'Müşteri Bilgilerini Güncelle' : 'Yeni Müşteri Ekle (Factory Deseni)', `
        <form onsubmit="submitCustomerModal(event, ${isEdit ? customer.id : 'null'})">
            <div class="form-group">
                <label>Ad Soyad</label>
                <input type="text" id="c-name" required value="${escapeHtml(customer ? customer.fullName : '')}">
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>E-posta</label>
                    <input type="email" id="c-email" required value="${escapeHtml(customer ? customer.email : '')}">
                </div>
                <div class="form-group">
                    <label>Telefon</label>
                    <input type="text" id="c-phone" required value="${escapeHtml(customer ? customer.phone : '')}">
                </div>
            </div>
            <div class="form-group">
                <label>Adres</label>
                <input type="text" id="c-address" value="${escapeHtml(customer ? (customer.address || '') : '')}">
            </div>
            ${!isEdit ? `
            <div class="form-group">
                <label>Başlangıç Şifresi (boş bırakılırsa: musteri123)</label>
                <input type="password" id="c-pass" minlength="6" placeholder="En az 6 karakter">
            </div>` : `
            <div class="form-group">
                <label>Hesap Durumu</label>
                <select id="c-active">
                    <option value="true" ${customer.active ? 'selected' : ''}>Aktif</option>
                    <option value="false" ${!customer.active ? 'selected' : ''}>Pasif</option>
                </select>
            </div>`}
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">${isEdit ? 'Güncelle' : 'Kaydet'}</button>
            </div>
        </form>
    `);
}

async function submitCustomerModal(e, id) {
    e.preventDefault();
    try {
        const body = {
            fullName: document.getElementById('c-name').value.trim(),
            email: document.getElementById('c-email').value.trim(),
            phone: document.getElementById('c-phone').value.trim(),
            address: document.getElementById('c-address').value.trim()
        };
        if (id) {
            body.active = document.getElementById('c-active').value === 'true';
            await api(`/api/customers/${id}`, { method: 'PUT', body: JSON.stringify(body) });
            showToast('Müşteri güncellendi.', 'success');
        } else {
            const pass = document.getElementById('c-pass').value;
            if (pass) body.password = pass;
            await api('/api/customers', { method: 'POST', body: JSON.stringify(body) });
            showToast('Yeni müşteri eklendi.', 'success');
        }
        closeModal();
        renderStaffCustomers();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function renderMaintenanceHistory() {
    const history = await api('/api/maintenance-history');
    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>📋 Tüm Araç Bakım Geçmişi (${history.length})</h3>
            </div>
            ${renderHistoryTable(history)}
        </div>
    `;
}

function renderHistoryTable(history) {
    if (!history || history.length === 0) {
        return '<div class="empty-state">Henüz bakım geçmişi kaydı bulunmuyor.</div>';
    }
    return `<div class="table-wrap"><table>
        <thead><tr><th>Tarih</th><th>Araç</th><th>Servis Türü</th><th>İşlemi Yapan</th><th>KM</th><th>Durum</th><th>Tutar</th><th>Notlar</th></tr></thead>
        <tbody>
            ${history.map(h => `<tr>
                <td>${formatDateTime(h.serviceDate)}</td>
                <td><span class="plate-tag">${escapeHtml(h.vehiclePlate)}</span><br><small>${escapeHtml(h.vehicleBrandModel)}</small></td>
                <td><strong>${escapeHtml(h.serviceTypeName)}</strong></td>
                <td>${escapeHtml(h.performedByName || '-')}</td>
                <td>${Number(h.mileageAtService || 0).toLocaleString('tr-TR')} km</td>
                <td><span class="badge badge-TAMAMLANDI">${escapeHtml(h.status)}</span></td>
                <td><strong>${formatMoney(h.totalCost)}</strong></td>
                <td>${escapeHtml(h.notes || '-')}</td>
            </tr>`).join('')}
        </tbody>
    </table></div>`;
}

// ==================== ADMIN PAGES ====================
async function renderAdminDashboard() {
    const data = await api('/api/admin/dashboard');
    const s = data.stats;

    document.getElementById('content-area').innerHTML = `
        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-label">Toplam Ciro (Tamamlanan)</div>
                <div class="stat-value" style="color:var(--success)">${formatMoney(s.totalRevenue)}</div>
                <div class="stat-sub">${s.completedWorkOrders} tamamlanan iş emri</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Aktif İş Emirleri</div>
                <div class="stat-value" style="color:var(--primary)">${s.activeWorkOrders}</div>
                <div class="stat-sub">Toplam ${s.totalWorkOrders} iş emri</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Bekleyen Randevular</div>
                <div class="stat-value" style="color:var(--warning)">${s.pendingAppointments}</div>
                <div class="stat-sub">Onaylı: ${s.confirmedAppointments} / Toplam: ${s.totalAppointments}</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Müşteri & Araç</div>
                <div class="stat-value">${s.totalCustomers} / ${s.totalVehicles}</div>
                <div class="stat-sub">Personel: ${s.totalStaff} · Servis Türü: ${s.totalServiceTypes}</div>
            </div>
        </div>

        <div class="card">
            <div class="card-header">
                <h3>📅 Tüm Randevular Özeti (${data.appointments.length})</h3>
                <button class="btn btn-secondary btn-sm" onclick="navigateTo('staff-appointments')">Detaylı Yönet</button>
            </div>
            ${data.appointments.length === 0 ? '<div class="empty-state">Randevu yok.</div>' : `
            <div class="table-wrap"><table>
                <thead><tr><th>#</th><th>Tarih</th><th>Müşteri</th><th>Plaka</th><th>Servis Türü</th><th>Durum</th></tr></thead>
                <tbody>
                    ${data.appointments.slice(0, 8).map(a => `<tr>
                        <td>#${a.id}</td>
                        <td>${escapeHtml(a.appointmentDate)}</td>
                        <td>${escapeHtml(a.customerName)}</td>
                        <td><span class="plate-tag">${escapeHtml(a.vehiclePlate)}</span></td>
                        <td>${escapeHtml(a.serviceTypeName)}</td>
                        <td><span class="badge badge-${a.status}">${STATUS_LABELS[a.status] || a.status}</span></td>
                    </tr>`).join('')}
                </tbody>
            </table></div>`}
        </div>

        <div class="card">
            <div class="card-header">
                <h3>🔧 Tüm İş Emirleri Özeti (${data.workOrders.length})</h3>
                <button class="btn btn-secondary btn-sm" onclick="navigateTo('staff-workorders')">Detaylı Yönet</button>
            </div>
            ${data.workOrders.length === 0 ? '<div class="empty-state">İş emri yok.</div>' : `
            <div class="table-wrap"><table>
                <thead><tr><th>#</th><th>Plaka</th><th>Müşteri</th><th>Servis</th><th>Teknisyen</th><th>Durum</th><th>Tutar</th></tr></thead>
                <tbody>
                    ${data.workOrders.slice(0, 8).map(w => `<tr>
                        <td>#${w.id}</td>
                        <td><span class="plate-tag">${escapeHtml(w.vehiclePlate)}</span></td>
                        <td>${escapeHtml(w.customerName)}</td>
                        <td>${escapeHtml(w.serviceTypeName)}</td>
                        <td>${escapeHtml(w.staffName || '-')}</td>
                        <td><span class="badge badge-${w.status}">${STATUS_LABELS[w.status] || w.status}</span></td>
                        <td><strong>${formatMoney(w.totalPrice)}</strong></td>
                    </tr>`).join('')}
                </tbody>
            </table></div>`}
        </div>
    `;
}

async function renderAdminStaff() {
    const staffList = await api('/api/admin/staff');
    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🧑‍🔧 Servis Personeli Listesi (${staffList.length})</h3>
                <button class="btn btn-primary btn-sm" onclick="openStaffModal()">+ Yeni Personel Ekle</button>
            </div>
            ${staffList.length === 0 ? '<div class="empty-state">Henüz personel yok.</div>' : `
            <div class="table-wrap"><table>
                <thead><tr><th>Sicil No</th><th>Ad Soyad</th><th>E-posta</th><th>Telefon</th><th>Uzmanlık</th><th>Durum</th><th>İşlem</th></tr></thead>
                <tbody>
                    ${staffList.map(s => `<tr>
                        <td><code>${escapeHtml(s.employeeCode || '-')}</code></td>
                        <td><strong>${escapeHtml(s.fullName)}</strong></td>
                        <td>${escapeHtml(s.email)}</td>
                        <td>${escapeHtml(s.phone)}</td>
                        <td>${escapeHtml(s.specialization || '-')}</td>
                        <td><span class="badge ${s.active ? 'badge-active' : 'badge-passive'}">${s.active ? 'Aktif' : 'Pasif'}</span></td>
                        <td>
                            <div class="btn-group">
                                <button class="btn btn-secondary btn-sm" onclick='openStaffModal(${JSON.stringify(s)})'>Düzenle</button>
                                <button class="btn btn-danger btn-sm" onclick="deleteStaff(${s.id}, '${escapeHtml(s.fullName)}')">Sil</button>
                            </div>
                        </td>
                    </tr>`).join('')}
                </tbody>
            </table></div>`}
        </div>
    `;
}

function openStaffModal(staff = null) {
    const isEdit = Boolean(staff);
    openModal(isEdit ? 'Servis Personeli Güncelle' : 'Yeni Servis Personeli Ekle (Factory Deseni)', `
        <form onsubmit="submitStaffModal(event, ${isEdit ? staff.id : 'null'})">
            <div class="form-row">
                <div class="form-group">
                    <label>Ad Soyad</label>
                    <input type="text" id="sf-name" required value="${escapeHtml(staff ? staff.fullName : '')}">
                </div>
                <div class="form-group">
                    <label>Personel Kodu</label>
                    <input type="text" id="sf-code" placeholder="SRV-102" value="${escapeHtml(staff ? (staff.employeeCode || '') : '')}">
                </div>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>E-posta</label>
                    <input type="email" id="sf-email" required value="${escapeHtml(staff ? staff.email : '')}">
                </div>
                <div class="form-group">
                    <label>Telefon</label>
                    <input type="text" id="sf-phone" required value="${escapeHtml(staff ? staff.phone : '')}">
                </div>
            </div>
            <div class="form-group">
                <label>Uzmanlık Alanı</label>
                <input type="text" id="sf-spec" placeholder="Örn: Elektrik & Diyagnostik" value="${escapeHtml(staff ? (staff.specialization || '') : '')}">
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label>${isEdit ? 'Yeni Şifre (opsiyonel)' : 'Şifre (en az 6 karakter)'}</label>
                    <input type="password" id="sf-pass" ${isEdit ? '' : 'required'} minlength="6" placeholder="••••••••">
                </div>
                ${isEdit ? `
                <div class="form-group">
                    <label>Durum</label>
                    <select id="sf-active">
                        <option value="true" ${staff.active ? 'selected' : ''}>Aktif</option>
                        <option value="false" ${!staff.active ? 'selected' : ''}>Pasif</option>
                    </select>
                </div>` : '<div></div>'}
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">${isEdit ? 'Güncelle' : 'Personel Oluştur'}</button>
            </div>
        </form>
    `);
}

async function submitStaffModal(e, id) {
    e.preventDefault();
    try {
        const body = {
            fullName: document.getElementById('sf-name').value.trim(),
            employeeCode: document.getElementById('sf-code').value.trim(),
            email: document.getElementById('sf-email').value.trim(),
            phone: document.getElementById('sf-phone').value.trim(),
            specialization: document.getElementById('sf-spec').value.trim()
        };
        const pass = document.getElementById('sf-pass').value;
        if (id) {
            body.active = document.getElementById('sf-active').value === 'true';
            if (pass) body.newPassword = pass;
            await api(`/api/admin/staff/${id}`, { method: 'PUT', body: JSON.stringify(body) });
            showToast('Personel bilgileri güncellendi.', 'success');
        } else {
            body.password = pass;
            await api('/api/admin/staff', { method: 'POST', body: JSON.stringify(body) });
            showToast('Yeni servis personeli eklendi.', 'success');
        }
        closeModal();
        renderAdminStaff();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function deleteStaff(id, name) {
    if (!confirm(`"${name}" adlı servis personelini silmek istediğinize emin misiniz?`)) return;
    try {
        await api(`/api/admin/staff/${id}`, { method: 'DELETE' });
        showToast('Servis personeli silindi.', 'success');
        renderAdminStaff();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function renderAdminServices() {
    const services = await api('/api/service-types?all=true');
    document.getElementById('content-area').innerHTML = `
        <div class="card">
            <div class="card-header">
                <h3>🏷️ Servis Türleri ve Temel Fiyatlar (${services.length})</h3>
                <button class="btn btn-primary btn-sm" onclick="openServiceTypeModal()">+ Yeni Servis Türü</button>
            </div>
            <div class="table-wrap"><table>
                <thead><tr><th>Servis Adı</th><th>Açıklama</th><th>Temel Fiyat</th><th>Tahmini Süre</th><th>Durum</th><th>İşlem</th></tr></thead>
                <tbody>
                    ${services.map(st => `<tr>
                        <td><strong>${escapeHtml(st.name)}</strong></td>
                        <td>${escapeHtml(st.description || '-')}</td>
                        <td><strong>${formatMoney(st.basePrice)}</strong></td>
                        <td>${st.estimatedDurationMinutes} dk</td>
                        <td><span class="badge ${st.active ? 'badge-active' : 'badge-passive'}">${st.active ? 'Aktif' : 'Pasif'}</span></td>
                        <td>
                            <div class="btn-group">
                                <button class="btn btn-secondary btn-sm" onclick='openServiceTypeModal(${JSON.stringify(st)})'>Düzenle</button>
                                <button class="btn btn-danger btn-sm" onclick="deleteServiceType(${st.id}, '${escapeHtml(st.name)}')">Sil</button>
                            </div>
                        </td>
                    </tr>`).join('')}
                </tbody>
            </table></div>
        </div>
    `;
}

function openServiceTypeModal(st = null) {
    const isEdit = Boolean(st);
    openModal(isEdit ? 'Servis Türü Güncelle' : 'Yeni Servis Türü Tanımla', `
        <form onsubmit="submitServiceTypeModal(event, ${isEdit ? st.id : 'null'})">
            <div class="form-group">
                <label>Servis Adı</label>
                <input type="text" id="srv-name" required value="${escapeHtml(st ? st.name : '')}" placeholder="Örn: Triger Kayışı Değişimi">
            </div>
            <div class="form-group">
                <label>Açıklama</label>
                <textarea id="srv-desc" rows="2">${escapeHtml(st ? (st.description || '') : '')}</textarea>
            </div>
            <div class="form-row-3">
                <div class="form-group">
                    <label>Temel Fiyat (₺)</label>
                    <input type="number" id="srv-price" required step="0.01" min="0" value="${st ? st.basePrice : 1500}">
                </div>
                <div class="form-group">
                    <label>Süre (dk)</label>
                    <input type="number" id="srv-dur" required min="5" value="${st ? st.estimatedDurationMinutes : 60}">
                </div>
                <div class="form-group">
                    <label>Durum</label>
                    <select id="srv-active">
                        <option value="true" ${!st || st.active ? 'selected' : ''}>Aktif</option>
                        <option value="false" ${st && !st.active ? 'selected' : ''}>Pasif</option>
                    </select>
                </div>
            </div>
            <div class="btn-group" style="justify-content:flex-end;">
                <button type="button" class="btn btn-secondary" onclick="closeModal()">Vazgeç</button>
                <button type="submit" class="btn btn-primary">${isEdit ? 'Güncelle' : 'Kaydet'}</button>
            </div>
        </form>
    `);
}

async function submitServiceTypeModal(e, id) {
    e.preventDefault();
    try {
        const body = {
            name: document.getElementById('srv-name').value.trim(),
            description: document.getElementById('srv-desc').value.trim(),
            basePrice: parseFloat(document.getElementById('srv-price').value),
            estimatedDurationMinutes: parseInt(document.getElementById('srv-dur').value, 10),
            active: document.getElementById('srv-active').value === 'true'
        };
        if (id) {
            await api(`/api/admin/service-types/${id}`, { method: 'PUT', body: JSON.stringify(body) });
            showToast('Servis türü güncellendi.', 'success');
        } else {
            await api('/api/admin/service-types', { method: 'POST', body: JSON.stringify(body) });
            showToast('Yeni servis türü eklendi.', 'success');
        }
        closeModal();
        renderAdminServices();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function deleteServiceType(id, name) {
    if (!confirm(`"${name}" servis türünü silmek istediğinize emin misiniz?`)) return;
    try {
        await api(`/api/admin/service-types/${id}`, { method: 'DELETE' });
        showToast('Servis türü silindi.', 'success');
        renderAdminServices();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ==================== PROFILE PAGE ====================
function renderProfilePage() {
    const u = state.user;
    document.getElementById('content-area').innerHTML = `
        <div class="card" style="max-width:640px;">
            <div class="card-header">
                <h3>👤 Profil Bilgilerim</h3>
                <span class="role-pill ${u.role === 'ADMIN' ? 'pill-admin' : u.role === 'SERVICE_STAFF' ? 'pill-staff' : 'pill-customer'}">${escapeHtml(u.roleDisplayName)}</span>
            </div>
            <form onsubmit="submitProfileForm(event)">
                <div class="form-row">
                    <div class="form-group">
                        <label>Ad Soyad</label>
                        <input type="text" id="prof-name" required value="${escapeHtml(u.fullName)}">
                    </div>
                    <div class="form-group">
                        <label>Telefon</label>
                        <input type="text" id="prof-phone" required value="${escapeHtml(u.phone)}">
                    </div>
                </div>
                <div class="form-group">
                    <label>E-posta (değiştirilemez)</label>
                    <input type="email" value="${escapeHtml(u.email)}" disabled>
                </div>
                ${u.role === 'CUSTOMER' ? `
                <div class="form-group">
                    <label>Adres</label>
                    <input type="text" id="prof-address" value="${escapeHtml(u.address || '')}">
                </div>` : ''}
                ${u.role === 'SERVICE_STAFF' ? `
                <div class="form-group">
                    <label>Uzmanlık Alanı</label>
                    <input type="text" id="prof-spec" value="${escapeHtml(u.specialization || '')}">
                </div>` : ''}
                ${u.role === 'ADMIN' ? `
                <div class="form-group">
                    <label>Departman</label>
                    <input type="text" id="prof-dept" value="${escapeHtml(u.department || '')}">
                </div>` : ''}
                <div class="form-group">
                    <label>Yeni Şifre (değiştirmek istemiyorsanız boş bırakın)</label>
                    <input type="password" id="prof-pass" minlength="6" placeholder="••••••••">
                </div>
                <button type="submit" class="btn btn-primary">Değişiklikleri Kaydet</button>
            </form>
        </div>
    `;
}

async function submitProfileForm(e) {
    e.preventDefault();
    try {
        const body = {
            fullName: document.getElementById('prof-name').value.trim(),
            phone: document.getElementById('prof-phone').value.trim(),
            newPassword: document.getElementById('prof-pass').value
        };
        const addr = document.getElementById('prof-address');
        const spec = document.getElementById('prof-spec');
        const dept = document.getElementById('prof-dept');
        if (addr) body.address = addr.value.trim();
        if (spec) body.specialization = spec.value.trim();
        if (dept) body.department = dept.value.trim();

        state.user = await api('/api/auth/profile', { method: 'PUT', body: JSON.stringify(body) });
        document.getElementById('sidebar-user-name').textContent = state.user.fullName;
        document.getElementById('user-avatar').textContent = state.user.fullName.charAt(0).toUpperCase();
        showToast('Profil bilgileriniz güncellendi.', 'success');
        renderProfilePage();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ==================== MODAL HELPERS ====================
function openModal(title, bodyHtml) {
    document.getElementById('modal-title').textContent = title;
    document.getElementById('modal-body').innerHTML = bodyHtml;
    document.getElementById('modal-overlay').classList.remove('hidden');
}

function closeModal() {
    document.getElementById('modal-overlay').classList.add('hidden');
}

function closeModalOnBackdrop(e) {
    if (e.target.id === 'modal-overlay') closeModal();
}

// Başlat
window.addEventListener('DOMContentLoaded', init);
