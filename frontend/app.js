/**
 * AUREUM Auction House - Frontend Application
 * Interactive 3D SPA with real-time auction features
 */

const API = 'http://localhost:5500/api';
// Replace with your Google Cloud Console OAuth 2.0 Client ID
const GOOGLE_CLIENT_ID = '441987404667-k0pdesv3rlep8s93941fjkif79d44v5k.apps.googleusercontent.com';
let currentUser = null;
let allItems = [];
let currentItemId = null;
let activeCategory = 'all';
let googleInitialized = false;

// ==================== INITIALIZATION ====================
document.addEventListener('DOMContentLoaded', () => {
    const saved = localStorage.getItem('auctionUser');
    if (saved) {
        currentUser = JSON.parse(saved);
        updateAuthUI();
    }
    loadStats();
    loadItems();
    initScrollEffects();
    init3DTiltCards();
    initGavelInteraction();
    setInterval(refreshTimers, 1000);
    setInterval(() => { loadStats(); loadItems(); }, 15000);
});

// ==================== NAVIGATION ====================
function navigateTo(page) {
    document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
    const target = document.getElementById('page-' + page);
    if (target) {
        target.classList.add('active');
        target.style.opacity = '0';
        requestAnimationFrame(() => { target.style.opacity = '1'; });
    }
    document.querySelectorAll('.nav-links a').forEach(a => {
        a.classList.toggle('active', a.dataset.page === page);
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
    if (page === 'auctions') loadItems();
    if (page === 'dashboard') loadDashboard();
}

// ==================== AUTH ====================
function showAuthModal(type) {
    document.getElementById('authModal').classList.add('show');
    document.getElementById('loginForm').classList.toggle('hidden', type !== 'login');
    document.getElementById('registerForm').classList.toggle('hidden', type !== 'register');
    clearAlerts();
}

function closeAuthModal() {
    document.getElementById('authModal').classList.remove('show');
}

async function handleLogin() {
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value.trim();
    if (!username || !password) return showAlert('loginError', 'Please fill in all fields');
    try {
        const res = await fetch(`${API}/auth/login`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });
        const data = await res.json();
        if (data.success) {
            currentUser = data.user;
            localStorage.setItem('auctionUser', JSON.stringify(currentUser));
            updateAuthUI();
            closeAuthModal();
            showToast('Welcome back, ' + currentUser.fullName + '!', 'success');
        } else {
            showAlert('loginError', data.error || 'Login failed');
        }
    } catch (e) { showAlert('loginError', 'Server unavailable. Start the Java backend.'); }
}

async function handleRegister() {
    const fullName = document.getElementById('regFullName').value.trim();
    const email = document.getElementById('regEmail').value.trim();
    const username = document.getElementById('regUsername').value.trim();
    const password = document.getElementById('regPassword').value.trim();
    const role = document.getElementById('regRole').value;
    if (!fullName || !email || !username || !password) return showAlert('registerError', 'Please fill in all fields');
    try {
        const res = await fetch(`${API}/auth/register`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ fullName, email, username, password, role })
        });
        const data = await res.json();
        if (data.success) {
            currentUser = data.user;
            localStorage.setItem('auctionUser', JSON.stringify(currentUser));
            updateAuthUI();
            closeAuthModal();
            showToast('Account created! Welcome to AUREUM.', 'success');
        } else {
            showAlert('registerError', data.error || 'Registration failed');
        }
    } catch (e) { showAlert('registerError', 'Server unavailable. Start the Java backend.'); }
}

// ==================== GOOGLE SIGN-IN ====================

/**
 * Initializes the Google Identity Services client.
 * Called lazily when user clicks the Google button.
 */
function initGoogleSignIn() {
    if (googleInitialized || !window.google) return false;
    try {
        google.accounts.id.initialize({
            client_id: GOOGLE_CLIENT_ID,
            callback: handleGoogleCredential,
            auto_select: false,
            cancel_on_tap_outside: true,
        });
        googleInitialized = true;
        return true;
    } catch (e) {
        console.error('Google Sign-In init error:', e);
        return false;
    }
}

/**
 * Triggers the Google Sign-In popup via GIS.
 * Falls back to prompt if One Tap is not available.
 */
function triggerGoogleSignIn() {
    if (!window.google || !window.google.accounts) {
        showToast('Google Sign-In is loading. Please try again in a moment.', 'error');
        return;
    }
    if (!googleInitialized) {
        if (!initGoogleSignIn()) {
            showToast('Could not initialize Google Sign-In. Check your Client ID.', 'error');
            return;
        }
    }
    // Use prompt() which shows the account chooser
    google.accounts.id.prompt((notification) => {
        if (notification.isNotDisplayed() || notification.isSkippedMoment()) {
            // Fallback: render an inline button temporarily
            const tempDiv = document.createElement('div');
            tempDiv.id = 'g_id_temp';
            tempDiv.style.cssText = 'position:fixed;top:50%;left:50%;transform:translate(-50%,-50%);z-index:9999;';
            document.body.appendChild(tempDiv);
            google.accounts.id.renderButton(tempDiv, {
                theme: 'filled_black',
                size: 'large',
                shape: 'pill',
                text: 'signin_with',
                width: 300,
            });
            // Auto-click the rendered button
            setTimeout(() => {
                const btn = tempDiv.querySelector('div[role="button"]') || tempDiv.querySelector('iframe');
                if (btn) btn.click();
            }, 300);
            // Clean up after a delay
            setTimeout(() => { if (tempDiv.parentNode) tempDiv.remove(); }, 30000);
        }
    });
}

/**
 * Callback when Google returns the credential (ID token).
 * Sends it to our Java backend for verification.
 */
async function handleGoogleCredential(response) {
    // Remove temp button if exists
    const tempDiv = document.getElementById('g_id_temp');
    if (tempDiv) tempDiv.remove();

    if (!response.credential) {
        showToast('Google Sign-In failed. No credential received.', 'error');
        return;
    }
    try {
        const res = await fetch(`${API}/auth/google`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ credential: response.credential })
        });
        const data = await res.json();
        if (data.success) {
            currentUser = data.user;
            localStorage.setItem('auctionUser', JSON.stringify(currentUser));
            updateAuthUI();
            closeAuthModal();
            showToast('Welcome, ' + currentUser.fullName + '! Signed in with Google.', 'success');
        } else {
            showToast(data.error || 'Google Sign-In failed.', 'error');
        }
    } catch (e) {
        showToast('Server unavailable. Start the Java backend.', 'error');
    }
}

function logout() {
    currentUser = null;
    localStorage.removeItem('auctionUser');
    updateAuthUI();
    navigateTo('home');
    showToast('Logged out successfully', 'success');
}

function updateAuthUI() {
    const loggedIn = !!currentUser;
    document.getElementById('btnLogin').classList.toggle('hidden', loggedIn);
    document.getElementById('btnRegister').classList.toggle('hidden', loggedIn);
    document.getElementById('userInfo').classList.toggle('hidden', !loggedIn);
    document.getElementById('navDashboard').classList.toggle('hidden', !loggedIn);
    if (loggedIn) {
        document.getElementById('userAvatar').textContent = currentUser.fullName.charAt(0).toUpperCase();
        document.getElementById('userName').textContent = currentUser.fullName;
        document.getElementById('userBalance').textContent = '$' + formatNumber(currentUser.balance);
    }
}

// ==================== STATS ====================
async function loadStats() {
    try {
        const res = await fetch(`${API}/stats`);
        const data = await res.json();
        animateCount('statUsers', data.totalUsers);
        animateCount('statItems', data.totalItems);
        animateCount('statBids', data.totalBids);
        document.getElementById('statValue').textContent = '$' + formatNumber(data.totalActiveValue);
    } catch (e) {
        // Fallback for when server is not running
        document.getElementById('statUsers').textContent = '4';
        document.getElementById('statItems').textContent = '6';
        document.getElementById('statBids').textContent = '0';
        document.getElementById('statValue').textContent = '$248,000';
    }
}

function animateCount(id, target) {
    const el = document.getElementById(id);
    const start = parseInt(el.textContent) || 0;
    const diff = target - start;
    if (diff === 0) return;
    const steps = 30;
    let step = 0;
    const timer = setInterval(() => {
        step++;
        el.textContent = Math.round(start + (diff * (step / steps)));
        if (step >= steps) { el.textContent = target; clearInterval(timer); }
    }, 30);
}

// ==================== ITEMS ====================
async function loadItems() {
    try {
        const res = await fetch(`${API}/items`);
        allItems = await res.json();
    } catch (e) { allItems = []; }
    renderFeatured();
    renderAuctions();
}

function renderFeatured() {
    const grid = document.getElementById('featuredGrid');
    const featured = allItems.filter(i => i.status === 'active').slice(0, 3);
    grid.innerHTML = featured.length ? featured.map(cardHTML).join('') : '<p style="text-align:center;color:var(--text-secondary);grid-column:1/-1">No active auctions. Start the Java backend server!</p>';
    init3DTiltCards();
}

function renderAuctions() {
    const grid = document.getElementById('auctionsGrid');
    let items = allItems;
    if (activeCategory !== 'all') items = items.filter(i => i.category === activeCategory);
    grid.innerHTML = items.length ? items.map(cardHTML).join('') : '<p style="text-align:center;color:var(--text-secondary);grid-column:1/-1">No items found.</p>';
    init3DTiltCards();
}

function filterCategory(cat) {
    activeCategory = cat;
    document.querySelectorAll('.cat-pill').forEach(p => p.classList.toggle('active', p.textContent === cat || (cat === 'all' && p.textContent === 'All')));
    renderAuctions();
}

function cardHTML(item) {
    const badgeClass = item.status === 'active' ? 'badge-active' : item.status === 'sold' ? 'badge-sold' : 'badge-ended';
    const timeLeft = item.status === 'active' ? getTimeLeft(item.endTime) : item.status.toUpperCase();
    return `
    <div class="auction-card tilt-card" onclick="openItemDetail('${item.id}')">
        <div class="card-image">
            <img src="${item.imageUrl}" alt="${item.title}" onerror="this.src='https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?w=600'" loading="lazy">
            <span class="card-badge ${badgeClass}">${item.status}</span>
            <span class="card-category">${item.category}</span>
        </div>
        <div class="card-body">
            <h3>${item.title}</h3>
            <p class="card-desc">${item.description}</p>
            <div class="card-meta">
                <div>
                    <div class="card-price-label">Current Bid</div>
                    <div class="card-price">$${formatNumber(item.currentBid)}</div>
                </div>
                <div class="card-timer">
                    <div class="timer-label">${item.status === 'active' ? 'Ends in' : 'Status'}</div>
                    <div class="timer-value" data-end="${item.endTime}">${timeLeft}</div>
                </div>
            </div>
        </div>
    </div>`;
}

// ==================== ITEM DETAIL ====================
async function openItemDetail(id) {
    currentItemId = id;
    const item = allItems.find(i => i.id === id);
    if (!item) return;

    document.getElementById('detailImage').src = item.imageUrl;
    document.getElementById('detailImage').onerror = function() { this.src = 'https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?w=600'; };
    document.getElementById('detailCategory').textContent = item.category;
    document.getElementById('detailTitle').textContent = item.title;
    document.getElementById('detailDesc').textContent = item.description;
    document.getElementById('detailCurrentBid').textContent = '$' + formatNumber(item.currentBid);
    document.getElementById('detailStartPrice').textContent = '$' + formatNumber(item.startingPrice);
    document.getElementById('detailTotalBids').textContent = item.totalBids;
    document.getElementById('detailTimeLeft').textContent = item.status === 'active' ? getTimeLeft(item.endTime) : item.status.toUpperCase();

    const canBid = item.status === 'active' && currentUser && currentUser.id !== item.sellerId;
    document.getElementById('bidInputRow').style.display = canBid ? 'flex' : 'none';
    document.getElementById('bidAmount').value = '';
    document.getElementById('bidAmount').placeholder = 'Min: $' + formatNumber(item.currentBid + 1);
    clearAlerts();

    // Load bid history
    try {
        const res = await fetch(`${API}/bids?itemId=${id}`);
        const bids = await res.json();
        const historyEl = document.getElementById('bidHistory');
        if (bids.length) {
            historyEl.innerHTML = bids.reverse().map(b => `
                <div class="bid-entry">
                    <div>
                        <div class="bidder">${b.bidderName}</div>
                        <div class="bid-time">${new Date(b.timestamp).toLocaleString()}</div>
                    </div>
                    <div class="bid-amount">$${formatNumber(b.amount)}</div>
                </div>`).join('');
        } else {
            historyEl.innerHTML = '<p style="color:var(--text-secondary);font-size:0.85rem;padding:0.5rem 0">No bids yet. Be the first!</p>';
        }
    } catch (e) {
        document.getElementById('bidHistory').innerHTML = '<p style="color:var(--text-secondary);font-size:0.85rem">Unable to load bid history</p>';
    }
    document.getElementById('itemModal').classList.add('show');
}

function closeItemModal() { document.getElementById('itemModal').classList.remove('show'); }

async function handlePlaceBid() {
    if (!currentUser) return showAuthModal('login');
    const amount = parseFloat(document.getElementById('bidAmount').value);
    if (!amount || isNaN(amount)) return showAlert('bidError', 'Enter a valid amount');
    try {
        const res = await fetch(`${API}/bids`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ itemId: currentItemId, bidderId: currentUser.id, amount: amount })
        });
        const data = await res.json();
        if (data.success) {
            showToast('Bid placed successfully! $' + formatNumber(amount), 'success');
            closeItemModal();
            loadItems();
        } else {
            showAlert('bidError', data.error || 'Bid rejected');
        }
    } catch (e) { showAlert('bidError', 'Server unavailable'); }
}

// ==================== CREATE ITEM ====================
function showCreateModal() {
    if (!currentUser) return showAuthModal('login');
    document.getElementById('createItemModal').classList.add('show');
    clearAlerts();
}
function closeCreateModal() { document.getElementById('createItemModal').classList.remove('show'); }

async function handleCreateItem() {
    const title = document.getElementById('createTitle').value.trim();
    const desc = document.getElementById('createDesc').value.trim();
    const category = document.getElementById('createCategory').value;
    const imageUrl = document.getElementById('createImage').value.trim();
    const price = document.getElementById('createPrice').value;
    const duration = document.getElementById('createDuration').value;
    if (!title || !desc || !price) return showAlert('createError', 'Title, description and price are required');
    try {
        const res = await fetch(`${API}/items`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ title, description: desc, category, imageUrl, sellerId: currentUser.id, startingPrice: price, duration })
        });
        const data = await res.json();
        if (data.success) {
            showToast('Item listed successfully!', 'success');
            closeCreateModal();
            loadItems();
            loadDashboard();
        } else showAlert('createError', data.error);
    } catch (e) { showAlert('createError', 'Server unavailable'); }
}

// ==================== DASHBOARD ====================
async function loadDashboard() {
    if (!currentUser) return;
    document.getElementById('dashWelcome').textContent = `Welcome back, ${currentUser.fullName}!`;
    const isSeller = currentUser.role === 'seller' || currentUser.role === 'admin';
    document.getElementById('btnCreateItem').classList.toggle('hidden', !isSeller);
    document.getElementById('dashSectionTitle').textContent = isSeller ? 'My Listings' : 'My Bids';

    // Stats cards
    const statsEl = document.getElementById('dashStats');
    statsEl.innerHTML = `
        <div class="stat-card tilt-card">
            <div class="stat-number" style="font-size:1.6rem">$${formatNumber(currentUser.balance)}</div>
            <div class="stat-label">Account Balance</div>
        </div>
        <div class="stat-card tilt-card">
            <div class="stat-number" style="font-size:1.6rem">${currentUser.role.toUpperCase()}</div>
            <div class="stat-label">Account Type</div>
        </div>
        <div class="stat-card tilt-card">
            <div class="stat-number" style="font-size:1.6rem">${currentUser.username}</div>
            <div class="stat-label">Username</div>
        </div>`;

    // Load user-specific items or bids
    const grid = document.getElementById('dashGrid');
    if (isSeller) {
        try {
            const res = await fetch(`${API}/items?seller=${currentUser.id}`);
            const items = await res.json();
            grid.innerHTML = items.length ? items.map(cardHTML).join('') : '<p style="color:var(--text-secondary)">No listings yet. Create your first auction!</p>';
        } catch (e) { grid.innerHTML = '<p style="color:var(--text-secondary)">Unable to load data</p>'; }
    } else {
        try {
            const res = await fetch(`${API}/bids?bidderId=${currentUser.id}`);
            const bids = await res.json();
            if (bids.length) {
                grid.innerHTML = bids.reverse().map(b => `
                    <div class="stat-card tilt-card" style="text-align:left;cursor:pointer" onclick="openItemDetail('${b.itemId}')">
                        <div style="display:flex;justify-content:space-between;align-items:center">
                            <div class="stat-number" style="font-size:1.3rem">$${formatNumber(b.amount)}</div>
                            <div style="color:var(--text-secondary);font-size:0.75rem">${new Date(b.timestamp).toLocaleDateString()}</div>
                        </div>
                        <div class="stat-label" style="margin-top:8px">Item: ${b.itemId}</div>
                    </div>`).join('');
            } else grid.innerHTML = '<p style="color:var(--text-secondary)">No bids placed yet. Explore auctions!</p>';
        } catch (e) { grid.innerHTML = '<p style="color:var(--text-secondary)">Unable to load data</p>'; }
    }
    init3DTiltCards();
}

// ==================== 3D TILT EFFECT ====================
function init3DTiltCards() {
    document.querySelectorAll('.tilt-card').forEach(card => {
        card.removeEventListener('mousemove', handleTilt);
        card.removeEventListener('mouseleave', resetTilt);
        card.addEventListener('mousemove', handleTilt);
        card.addEventListener('mouseleave', resetTilt);
    });
}

function handleTilt(e) {
    const card = e.currentTarget;
    const rect = card.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    const centerX = rect.width / 2;
    const centerY = rect.height / 2;
    const rotateX = ((y - centerY) / centerY) * -8;
    const rotateY = ((x - centerX) / centerX) * 8;
    card.style.transform = `perspective(800px) rotateX(${rotateX}deg) rotateY(${rotateY}deg) translateY(-8px) scale(1.02)`;
}

function resetTilt(e) {
    e.currentTarget.style.transform = '';
}

// ==================== 3D GAVEL INTERACTION ====================
function initGavelInteraction() {
    const gavel = document.getElementById('gavel3d');
    const scene = document.getElementById('gavelScene');
    if (!gavel || !scene) return;
    let isDragging = false, startX = 0, currentRotation = 0;

    gavel.addEventListener('mousedown', e => { isDragging = true; startX = e.clientX; scene.style.animationPlayState = 'paused'; });
    document.addEventListener('mousemove', e => {
        if (!isDragging) return;
        const delta = e.clientX - startX;
        scene.style.transform = `rotateY(${currentRotation + delta}deg)`;
    });
    document.addEventListener('mouseup', e => {
        if (!isDragging) return;
        isDragging = false;
        currentRotation += e.clientX - startX;
        scene.style.animationPlayState = 'running';
    });
}

// ==================== SCROLL EFFECTS ====================
function initScrollEffects() {
    const navbar = document.getElementById('navbar');
    window.addEventListener('scroll', () => {
        navbar.classList.toggle('scrolled', window.scrollY > 50);
    });
    // Intersection Observer for fade-in
    const observer = new IntersectionObserver(entries => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                entry.target.style.opacity = '1';
                entry.target.style.transform = 'translateY(0)';
            }
        });
    }, { threshold: 0.1 });

    document.querySelectorAll('.section').forEach(sec => {
        sec.style.opacity = '0';
        sec.style.transform = 'translateY(30px)';
        sec.style.transition = 'all 0.8s ease-out';
        observer.observe(sec);
    });
}

// ==================== TIMER ====================
function getTimeLeft(endTime) {
    const diff = endTime - Date.now();
    if (diff <= 0) return 'ENDED';
    const d = Math.floor(diff / 86400000);
    const h = Math.floor((diff % 86400000) / 3600000);
    const m = Math.floor((diff % 3600000) / 60000);
    const s = Math.floor((diff % 60000) / 1000);
    if (d > 0) return `${d}d ${h}h ${m}m`;
    if (h > 0) return `${h}h ${m}m ${s}s`;
    return `${m}m ${s}s`;
}

function refreshTimers() {
    document.querySelectorAll('.timer-value[data-end]').forEach(el => {
        const end = parseInt(el.dataset.end);
        if (end) el.textContent = getTimeLeft(end);
    });
}

// ==================== UTILITIES ====================
function formatNumber(n) {
    return parseFloat(n).toLocaleString('en-US', { minimumFractionDigits: 0, maximumFractionDigits: 0 });
}

function showAlert(id, msg) {
    const el = document.getElementById(id);
    if (el) { el.textContent = msg; el.classList.add('show'); }
}

function clearAlerts() {
    document.querySelectorAll('.alert').forEach(a => { a.classList.remove('show'); a.textContent = ''; });
}

function showToast(msg, type = 'success') {
    const container = document.getElementById('toastContainer');
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.innerHTML = `<span>${type === 'success' ? '✓' : '✗'}</span> ${msg}`;
    container.appendChild(toast);
    setTimeout(() => { toast.style.opacity = '0'; toast.style.transform = 'translateX(100px)'; setTimeout(() => toast.remove(), 400); }, 4000);
}
