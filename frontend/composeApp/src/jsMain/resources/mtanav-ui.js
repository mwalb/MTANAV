/*
 * MTANAV map-screen UI (web).
 *
 * Responsibilities
 *  - Desktop: grouped sidebar (Find & Buy / Opportunities), Earn Money card above Sign in.
 *  - Mobile : floating search + Filter + SW|EN, full-screen map, swipe-up bottom sheet, 4-tab bottom nav.
 *  - Tapping a category (or Products / Services) immediately lists nearby shops and puts them on the map.
 *  - All advanced filters live in a modal opened by the Filter icon button.
 *  - Swahili / English toggle (persisted in localStorage).
 *  - WhatsApp / Call buttons for map popups and result cards.
 *
 * The Kotlin side (WebNativeMapController) calls MtanavUI.init(...) once the Google map exists and uses
 * MtanavUI.buildInfoHtml / wirePopup to render marker popups.
 */
(function () {
    'use strict';

    // ------------------------------------------------------------------
    // Translations
    // ------------------------------------------------------------------
    var I18N = {
        en: {
            products: 'Products', services: 'Services', promotions: 'Promotions', jobs: 'Local Jobs', earn: 'Earn Money',
            search: 'Search products & services...',
            findBuy: 'FIND & BUY', opportunities: 'OPPORTUNITIES (FURSA)',
            filter: 'Filter', signIn: 'Sign in / Register', myAccount: 'My Account', ownerDashboard: 'Owner Dashboard', adminPanel: 'Admin Panel', back: 'Back',
            tabExplore: 'Explore', tabDeals: 'Deals', tabJobs: 'Jobs', tabEarn: 'Earn',
            nearby: 'Nearby', showAll: 'Show all', loading: 'Finding shops near you...', failed: 'Could not load shops.',
            retry: 'Retry', noResults: 'No shops found here yet.', noResultsHint: 'Try another category or clear the filters.',
            whatsapp: 'WhatsApp', call: 'Call', viewShop: 'VIEW SHOP', navigate: 'NAVIGATE',
            fLocation: 'Location & Distance', useMyLocation: 'Use My Current Location', locating: 'Locating...',
            locAcquired: '✓ Location found', locDenied: 'Location permission denied. Choose an area instead.', locUnsupported: 'Location is not supported by this browser.',
            region: 'Region', allRegions: 'All Regions', district: 'District', allDistricts: 'All Districts',
            area: 'Neighbourhood / Area', distance: 'Distance', anyDistance: 'Any distance',
            fPrice: 'Price (TZS) & Sort', minPrice: 'Min', maxPrice: 'Max', sort: 'Sort', sortDefault: 'Default',
            sortNearest: 'Nearest first', sortLow: 'Lowest price first', sortHigh: 'Highest price first', sortRated: 'Highest rated first',
            fMore: 'More options', inStock: 'Available in stock only', freeOnly: 'Free services only',
            verified: 'Verified businesses only', withPromos: 'With promotions', minRating: 'Minimum rating', anyRating: 'Any rating',
            apply: 'Apply', clear: 'Clear',
            msgWithItem: 'Hello, I found {shop} on MTANAV. Is "{item}" available? What is the price?',
            msgNoItem: 'Hello, I found {shop} on MTANAV. Is your item/service available? What is the price?'
        },
        sw: {
            products: 'Bidhaa', services: 'Huduma', promotions: 'Ofa', jobs: 'Kazi', earn: 'Pata Kipato',
            search: 'Tafuta bidhaa au huduma...',
            findBuy: 'TAFUTA & NUNUA', opportunities: 'FURSA',
            filter: 'Chuja', signIn: 'Ingia / Jisajili', myAccount: 'Akaunti Yangu', ownerDashboard: 'Dashibodi ya Mmiliki', adminPanel: 'Paneli ya Admin', back: 'Rudi',
            tabExplore: 'Gundua', tabDeals: 'Ofa', tabJobs: 'Kazi', tabEarn: 'Kipato',
            nearby: 'Karibu nawe', showAll: 'Onyesha zote', loading: 'Tunatafuta maduka karibu nawe...', failed: 'Imeshindwa kupakia maduka.',
            retry: 'Jaribu tena', noResults: 'Hakuna duka lililopatikana bado.', noResultsHint: 'Jaribu kundi lingine au futa vichujio.',
            whatsapp: 'WhatsApp', call: 'Piga simu', viewShop: 'ANGALIA DUKA', navigate: 'NENDA',
            fLocation: 'Eneo & Umbali', useMyLocation: 'Tumia Eneo Nilipo', locating: 'Inatafuta eneo...',
            locAcquired: '✓ Eneo limepatikana', locDenied: 'Ruhusa ya eneo imekataliwa. Chagua eneo mwenyewe.', locUnsupported: 'Kivinjari hiki hakisaidii eneo.',
            region: 'Mkoa', allRegions: 'Mikoa yote', district: 'Wilaya', allDistricts: 'Wilaya zote',
            area: 'Mtaa / Eneo', distance: 'Umbali', anyDistance: 'Umbali wowote',
            fPrice: 'Bei (TZS) & Mpangilio', minPrice: 'Chini', maxPrice: 'Juu', sort: 'Panga', sortDefault: 'Kawaida',
            sortNearest: 'Karibu kwanza', sortLow: 'Bei ya chini kwanza', sortHigh: 'Bei ya juu kwanza', sortRated: 'Zenye nyota nyingi kwanza',
            fMore: 'Zaidi', inStock: 'Zilizopo dukani pekee', freeOnly: 'Huduma za bure pekee',
            verified: 'Biashara zilizothibitishwa pekee', withPromos: 'Zenye ofa', minRating: 'Nyota za chini', anyRating: 'Yoyote',
            apply: 'Tumia', clear: 'Futa',
            msgWithItem: 'Habari, nimeona {shop} kwenye MTANAV. Je, "{item}" inapatikana? Bei ni ngapi?',
            msgNoItem: 'Habari, nimeona {shop} kwenye MTANAV. Je, bidhaa/huduma yenu inapatikana? Bei ni ngapi?'
        }
    };

    // ------------------------------------------------------------------
    // Broad categories (6–8 per kind). `kw` = search keywords sent to the backend (matches any).
    // ------------------------------------------------------------------
    var CATS = {
        products: [
            { id: 'electronics', icon: '💻', en: 'Electronics', sw: 'Elektroniki',
              kw: ['laptop', 'computer', 'tv', 'television', 'speaker', 'radio', 'tablet', 'headphone', 'camera', 'cable', 'electronic', 'charger'] },
            { id: 'phones', icon: '📱', en: 'Phones', sw: 'Simu',
              kw: ['phone', 'simu', 'smartphone', 'charger', 'earphone', 'iphone', 'samsung', 'tecno', 'infinix'] },
            { id: 'fashion', icon: '👕', en: 'Fashion', sw: 'Mavazi',
              kw: ['shoe', 'viatu', 'cloth', 'nguo', 'shirt', 'dress', 'trouser', 'jeans', 'bag', 'watch', 'jewelry', 'fashion'] },
            { id: 'home', icon: '🍳', en: 'Home & Kitchen', sw: 'Nyumbani',
              kw: ['spoon', 'kijiko', 'pan', 'pot', 'sufuria', 'cookware', 'furniture', 'bed', 'sofa', 'utensil', 'plate', 'kitchen', 'bedding'] },
            { id: 'food', icon: '🛒', en: 'Food & Groceries', sw: 'Chakula',
              kw: ['rice', 'mchele', 'maize', 'unga', 'flour', 'bean', 'maharage', 'sugar', 'sukari', 'oil', 'spice', 'grocery', 'groceries', 'tea', 'food'] },
            { id: 'beauty', icon: '💄', en: 'Beauty', sw: 'Urembo',
              kw: ['cosmetic', 'makeup', 'lotion', 'perfume', 'hair', 'wig', 'soap', 'skincare', 'beauty', 'salon'] },
            { id: 'hardware', icon: '🔨', en: 'Hardware', sw: 'Ujenzi',
              kw: ['cement', 'paint', 'nail', 'tool', 'pipe', 'plumbing', 'electrical', 'wire', 'hammer', 'hardware', 'bati'] },
            { id: 'auto', icon: '🚗', en: 'Auto Parts', sw: 'Magari',
              kw: ['spare', 'tyre', 'tire', 'engine', 'battery', 'motor', 'car', 'bodaboda', 'brake', 'filter', 'garage'] }
        ],
        services: [
            { id: 'financial', icon: '🏦', en: 'Financial', sw: 'Fedha & Wakala',
              kw: ['financial', 'banking', 'bank', 'wakala', 'mpesa', 'm-pesa', 'tigopesa', 'airtel', 'money', 'microfinance', 'insurance', 'accounting'] },
            { id: 'garage', icon: '🔧', en: 'Garage', sw: 'Gereji',
              kw: ['mechanic', 'garage', 'car wash', 'tire', 'vulcanizing', 'oil change', 'auto'] },
            { id: 'salon', icon: '💇', en: 'Salon & Barber', sw: 'Saluni',
              kw: ['salon', 'barber', 'hair', 'spa', 'massage', 'nail'] },
            { id: 'repair', icon: '📲', en: 'Phone & PC Repair', sw: 'Fundi Simu',
              kw: ['phone repair', 'computer repair', 'laptop repair', 'it support', 'repair'] },
            { id: 'delivery', icon: '🛵', en: 'Delivery', sw: 'Usafirishaji',
              kw: ['delivery', 'bodaboda', 'bajaji', 'cargo', 'moving', 'truck'] },
            { id: 'homelaundry', icon: '🛠️', en: 'Home & Laundry', sw: 'Mafundi',
              kw: ['washing', 'laundry', 'tailoring', 'plumbing', 'plumber', 'electrician', 'cleaning', 'painting', 'carpenter', 'carpentry'] },
            { id: 'printing', icon: '🖨️', en: 'Printing', sw: 'Uchapishaji',
              kw: ['printing', 'graphic', 'design', 'copy', 'photocopy', 'scanning'] },
            { id: 'health', icon: '🏥', en: 'Health', sw: 'Afya',
              kw: ['medical', 'health', 'clinic', 'pharmacy', 'hospital'] }
        ]
    };

    var FALLBACK_BUSINESSES = [
        { id: 1, name: 'Vunjabei Household Shop (Kariakoo)', latitude: -6.8182, longitude: 39.2778, address: 'Swahili Street / Aggrey, Kariakoo', city: 'Dar es Salaam', rating: 4.8, reviewCount: 42, matchingItemName: 'Spoon & Rice', startingPrice: 2800, phone: '+255711000001', tags: ['household', 'kitchen', 'spoon', 'pan', 'pot', 'cookware', 'rice', 'food', 'grocery', 'groceries', 'mchele', 'kijiko', 'utensil'] },
        { id: 2, name: 'Vunjabei Electronics Store (Mlimani)', latitude: -6.7725, longitude: 39.2215, address: 'Mlimani City Mall, Sinza', city: 'Dar es Salaam', rating: 4.6, reviewCount: 28, matchingItemName: 'Phones & Chargers', startingPrice: 25000, phone: '+255711000002', tags: ['electronic', 'electronics', 'phone', 'phones', 'smartphone', 'charger', 'laptop', 'computer', 'tv', 'speaker', 'tablet', 'cable', 'simu'] },
        { id: 3, name: 'Vunjabei Kitchen & Hardware (Sinza)', latitude: -6.7845, longitude: 39.2280, address: 'Sinza Mori', city: 'Dar es Salaam', rating: 4.5, reviewCount: 19, matchingItemName: 'Hardware & Furniture', startingPrice: 18000, phone: '+255711000003', tags: ['hardware', 'kitchen', 'spoon', 'pan', 'furniture', 'tool', 'paint', 'cement', 'plumbing', 'electrical', 'hammer', 'shoe', 'shoes'] },
        { id: 4, name: 'Vunjabei Auto Garage & Car Wash (Mikocheni)', latitude: -6.7580, longitude: 39.2450, address: 'Mikocheni B', city: 'Dar es Salaam', rating: 4.7, reviewCount: 35, matchingItemName: 'Garage & Car Wash', startingPrice: 15000, phone: '+255711000004', tags: ['garage', 'mechanic', 'car wash', 'auto', 'tire', 'tyre', 'engine', 'battery', 'spare', 'car', 'oil change'] },
        { id: 5, name: 'Vunjabei Printing & Tech Hub (Posta)', latitude: -6.8150, longitude: 39.2880, address: 'Posta Mpya, Samora Avenue', city: 'Dar es Salaam', rating: 4.4, reviewCount: 15, matchingItemName: 'Printing & Phone Repair', startingPrice: 35000, phone: '+255711000005', tags: ['printing', 'copy', 'photocopy', 'scanning', 'design', 'phone repair', 'computer repair', 'laptop repair', 'repair', 'charger', 'delivery', 'bodaboda'] },
        { id: 6, name: 'Vunjabei Footwear & Fashion (Kariakoo)', latitude: -6.8190, longitude: 39.2760, address: 'Msimbazi Street, Kariakoo', city: 'Dar es Salaam', rating: 4.8, reviewCount: 56, matchingItemName: 'Shoes & Fashion', startingPrice: 45000, phone: '+255711000006', tags: ['fashion', 'shoe', 'shoes', 'viatu', 'cloth', 'clothes', 'nguo', 'shirt', 'dress', 'trouser', 'bag', 'watch', 'beauty'] },
        { id: 7, name: 'Vunjabei Beauty Salon & Spa (Kinondoni)', latitude: -6.7910, longitude: 39.2620, address: 'Kinondoni Studio', city: 'Dar es Salaam', rating: 4.9, reviewCount: 64, matchingItemName: 'Salon & Spa', startingPrice: 25000, phone: '+255711000007', tags: ['salon', 'barber', 'hair', 'spa', 'massage', 'nail', 'beauty', 'cosmetic', 'lotion', 'perfume', 'health', 'clinic', 'pharmacy'] },
        { id: 8, name: 'Vunjabei Wakala & Financial Hub (Posta)', latitude: -6.8132, longitude: 39.2865, address: 'Azikiwe Street, Posta', city: 'Dar es Salaam', rating: 4.6, reviewCount: 31, matchingItemName: 'Banking & Wakala', startingPrice: 0, phone: '+255711000008', tags: ['financial', 'banking', 'bank', 'wakala', 'mpesa', 'm-pesa', 'tigopesa', 'airtel', 'money', 'microfinance', 'insurance', 'accounting'] }
    ];

    var DEFAULT_FILTERS = {
        region: '', district: '', area: '', distance: '', minPrice: '', maxPrice: '', sort: '',
        minRating: '', verifiedOnly: false, inStock: false, hasPromotions: false, freeOnly: false
    };

    // ------------------------------------------------------------------
    // State
    // ------------------------------------------------------------------
    var cfg = { apiBase: 'https://mtanav-3.fly.dev/api', onAuth: noop, onPromotions: noop, onJobs: noop, onEarn: noop, onLangChange: noop };
    var state = {
        lang: 'en',
        authState: 'guest',
        view: 'home',            // 'home' (desktop only) | 'results'
        kind: 'products',        // 'products' | 'services'
        context: { type: 'all' },// all | category | search
        filters: clone(DEFAULT_FILTERS),
        userLat: null, userLng: null,
        list: [], loading: false, error: false
    };
    var reqSeq = 0;
    var bound = false;
    var mapRef = null;
    var phoneCache = {};
    var hydrating = {};
    var suggestTimer = null;

    function noop() {}
    function clone(o) { return JSON.parse(JSON.stringify(o)); }
    function $(id) { return document.getElementById(id); }
    function t(key) { var d = I18N[state.lang] || I18N.en; return d[key] != null ? d[key] : (I18N.en[key] || key); }
    function esc(s) {
        return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
            return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
        });
    }
    function isMobile() { return window.matchMedia('(max-width: 1023px)').matches; }
    function fmtMoney(n) { return Math.round(Number(n)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ','); }
    function fmtKm(km) { return km < 1 ? Math.max(50, Math.round(km * 1000 / 50) * 50) + ' m' : (km < 10 ? km.toFixed(1) : Math.round(km)) + ' km'; }
    function haversine(lat1, lng1, lat2, lng2) {
        var R = 6371, rad = Math.PI / 180;
        var dLat = (lat2 - lat1) * rad, dLng = (lng2 - lng1) * rad;
        var a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1 * rad) * Math.cos(lat2 * rad) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
    function catName(c) { return state.lang === 'sw' ? c.sw : c.en; }

    // ------------------------------------------------------------------
    // Contact helpers (WhatsApp / Call)
    // ------------------------------------------------------------------
    function normalizePhone(raw) {
        var digits = String(raw || '').replace(/[^\d]/g, '');
        if (!digits) return '';
        if (digits.indexOf('00') === 0) digits = digits.substring(2);
        if (digits.charAt(0) === '0') digits = '255' + digits.substring(1);
        else if (digits.length === 9) digits = '255' + digits;
        return digits;
    }
    function waMessage(shop, item) {
        var tpl = item ? t('msgWithItem') : t('msgNoItem');
        return tpl.replace('{shop}', shop).replace('{item}', item || '');
    }
    function openWhatsApp(phone, shop, item) {
        var num = normalizePhone(phone);
        if (!num) return;
        window.open('https://wa.me/' + num + '?text=' + encodeURIComponent(waMessage(shop, item)), '_blank');
    }
    function openCall(phone) {
        var num = normalizePhone(phone);
        if (!num) return;
        window.location.href = 'tel:+' + num;
    }
    function fetchPhone(id) {
        if (Object.prototype.hasOwnProperty.call(phoneCache, id)) return Promise.resolve(phoneCache[id]);
        if (hydrating[id]) return hydrating[id];
        hydrating[id] = fetch(cfg.apiBase + '/businesses/' + id)
            .then(function (r) { return r.json(); })
            .then(function (j) {
                var p = j && j.data && j.data.phone ? String(j.data.phone) : '';
                phoneCache[id] = p;             // '' is cached too, so shops without a number are not re-fetched
                return p;
            })
            .catch(function () { return ''; })
            .then(function (p) { delete hydrating[id]; return p; });
        return hydrating[id];
    }

    var WA_SVG = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#073B1C" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z"></path></svg>';
    function callSvg(color) {
        return '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="' + color + '" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"></path></svg>';
    }

    // ------------------------------------------------------------------
    // Marker popup (used by Kotlin: WebNativeMapController)
    // ------------------------------------------------------------------
    function buildInfoHtml(b) {
        var id = esc(b.id);
        var phone = b.phone || phoneCache[b.id] || '';
        var match = '';
        if (b.matchingProduct) {
            match = '<div style="background:#E4F3F0;color:#176B65;font-weight:700;font-size:12px;padding:4px 8px;border-radius:6px;margin-top:6px;">' +
                esc(b.matchingProduct) + (b.price ? ' • TSh ' + fmtMoney(b.price) : '') + '</div>';
        } else if (b.matchingService) {
            match = '<div style="background:#E4F3F0;color:#176B65;font-weight:700;font-size:12px;padding:4px 8px;border-radius:6px;margin-top:6px;">' +
                esc(b.matchingService) + '</div>';
        }
        var contact =
            '<div id="mtanav-contact-' + id + '" style="display:flex;gap:8px;margin-top:10px;">' +
                '<button id="mtanav-btn-wa-' + id + '" style="flex:1;min-height:42px;background:#25D366;color:#073B1C;border:none;border-radius:8px;font-size:13.5px;font-weight:900;cursor:pointer;display:flex;align-items:center;justify-content:center;gap:6px;">' +
                    WA_SVG + '<span>' + esc(t('whatsapp')) + '</span></button>' +
                '<button id="mtanav-btn-call-' + id + '" aria-label="' + esc(t('call')) + '" title="' + esc(t('call')) + '" style="width:46px;min-height:42px;background:#E4F3F0;border:1px solid #176B65;border-radius:8px;cursor:pointer;display:flex;align-items:center;justify-content:center;">' +
                    callSvg('#124E4A') + '</button>' +
            '</div>';
        return '<div style="padding:8px 6px 4px;font-family:-apple-system,BlinkMacSystemFont,sans-serif;color:#0F172A;width:min(280px,72vw);">' +
            '<div style="font-weight:800;font-size:15px;margin-bottom:3px;color:#124E4A;padding-right:18px;">' + esc(b.name) + '</div>' +
            '<div style="color:#64748B;font-size:12px;">⭐ ' + esc(Number(b.rating || 0).toFixed(1)) + ' (' + esc(b.reviewCount || 0) + ') • ' + esc(b.address) + '</div>' +
            match + contact +
            '<div style="display:flex;gap:8px;margin-top:8px;">' +
                '<button id="mtanav-btn-view-' + id + '" style="flex:1;min-height:38px;background:#124E4A;color:#fff;border:none;border-radius:8px;font-size:12px;font-weight:800;cursor:pointer;">' + esc(t('viewShop')) + '</button>' +
                '<button id="mtanav-btn-nav-' + id + '" style="flex:1;min-height:38px;background:#E8AD4A;color:#124E4A;border:none;border-radius:8px;font-size:12px;font-weight:800;cursor:pointer;">' + esc(t('navigate')) + '</button>' +
            '</div></div>';
    }

    function wirePopup(b, onView, onNav) {
        if (!b.phone && !phoneCache[b.id]) fetchPhone(b.id);
        var tries = 0;
        (function attempt() {
            var viewBtn = $('mtanav-btn-view-' + b.id);
            if (!viewBtn) { if (tries++ < 30) setTimeout(attempt, 50); return; }
            viewBtn.onclick = function () { onView(); };
            var navBtn = $('mtanav-btn-nav-' + b.id);
            if (navBtn) navBtn.onclick = function () { onNav(); };

            var wa = $('mtanav-btn-wa-' + b.id);
            var call = $('mtanav-btn-call-' + b.id);
            var item = b.matchingProduct || b.matchingService || '';
            if (wa) {
                wa.onclick = function () {
                    var phone = b.phone || phoneCache[b.id] || '+255711000001';
                    openWhatsApp(phone, b.name, item);
                };
            }
            if (call) {
                call.onclick = function () {
                    var phone = b.phone || phoneCache[b.id] || '+255711000001';
                    openCall(phone);
                };
            }
        })();
    }

    // ------------------------------------------------------------------
    // Data loading
    // ------------------------------------------------------------------
    function buildParams() {
        var c = state.context, f = state.filters, p = [];
        if (c.type === 'category') {
            p.push('keywords=' + encodeURIComponent(c.keywords.join(',')));
        } else if (c.type === 'search' && c.query) {
            p.push('query=' + encodeURIComponent(c.query));
        }
        if (f.region) p.push('region=' + encodeURIComponent(f.region));
        if (f.district) p.push('district=' + encodeURIComponent(f.district));
        if (f.area) p.push('area=' + encodeURIComponent(f.area));
        if (state.userLat != null && state.userLng != null) {
            p.push('userLat=' + state.userLat);
            p.push('userLng=' + state.userLng);
            if (f.distance) p.push('maxDistanceKm=' + f.distance);
        }
        if (f.minPrice) p.push('minPrice=' + f.minPrice);
        if (f.maxPrice) p.push('maxPrice=' + f.maxPrice);
        if (f.sort) p.push('sort=' + f.sort);
        if (f.minRating) p.push('minRating=' + f.minRating);
        if (f.verifiedOnly) p.push('verifiedOnly=true');
        if (f.inStock && state.kind !== 'services') p.push('inStockOnly=true');
        if (f.hasPromotions) p.push('hasPromotions=true');
        if (f.freeOnly && state.kind === 'services') p.push('freeOnly=true');
        return p.join('&');
    }

    function filterFallback() {
        var c = state.context, f = state.filters;
        var list = FALLBACK_BUSINESSES.slice();
        if (c.type === 'category' && c.keywords && c.keywords.length) {
            var kws = c.keywords.map(function (k) { return k.toLowerCase(); });
            list = list.filter(function (b) {
                var hay = (b.name + ' ' + b.matchingItemName + ' ' + b.tags.join(' ')).toLowerCase();
                return kws.some(function (k) { return hay.indexOf(k) !== -1; });
            });
        } else if (c.type === 'search' && c.query) {
            var q = c.query.toLowerCase();
            list = list.filter(function (b) {
                var hay = (b.name + ' ' + b.address + ' ' + b.matchingItemName + ' ' + b.tags.join(' ')).toLowerCase();
                return hay.indexOf(q) !== -1;
            });
        }
        if (f.region) list = list.filter(function (b) { return b.city.toLowerCase().indexOf(f.region.toLowerCase()) !== -1 || b.address.toLowerCase().indexOf(f.region.toLowerCase()) !== -1; });
        if (f.district) list = list.filter(function (b) { return b.address.toLowerCase().indexOf(f.district.toLowerCase()) !== -1 || b.city.toLowerCase().indexOf(f.district.toLowerCase()) !== -1; });
        if (f.area) list = list.filter(function (b) { return b.address.toLowerCase().indexOf(f.area.toLowerCase()) !== -1 || b.name.toLowerCase().indexOf(f.area.toLowerCase()) !== -1; });
        if (f.minPrice) list = list.filter(function (b) { return b.startingPrice >= Number(f.minPrice); });
        if (f.maxPrice) list = list.filter(function (b) { return b.startingPrice <= Number(f.maxPrice); });
        if (f.minRating) list = list.filter(function (b) { return b.rating >= Number(f.minRating); });
        return list.map(function (b) { return clone(b); });
    }

    function load() {
        var seq = ++reqSeq;
        state.loading = true;
        state.error = false;
        renderList();
        window.mtanavUiOwnsMarkers = true;

        fetch(cfg.apiBase + '/businesses/map' + (buildParams() ? '?' + buildParams() : ''))
            .then(function (r) { return r.json(); })
            .then(function (json) {
                if (seq !== reqSeq) return;
                state.list = (json && json.data) ? json.data : [];
                state.loading = false;
                decorateAndSort();
                pushMarkers();
                renderList();
            })
            .catch(function () {
                if (seq !== reqSeq) return;
                state.list = filterFallback();
                state.loading = false;
                state.error = false;
                decorateAndSort();
                pushMarkers();
                renderList();
            });
    }

    function decorateAndSort() {
        var hasLoc = state.userLat != null && state.userLng != null;
        state.list.forEach(function (b) {
            b._dist = hasLoc && b.latitude != null ? haversine(state.userLat, state.userLng, b.latitude, b.longitude) : null;
            if (!b.phone && phoneCache[b.id]) b.phone = phoneCache[b.id];
        });
        var serverSorted = state.filters.sort && state.filters.sort !== 'NEAREST';
        if (hasLoc && !serverSorted) {
            state.list.sort(function (a, b) { return (a._dist == null ? 1e9 : a._dist) - (b._dist == null ? 1e9 : b._dist); });
        }
    }

    function pushMarkers() {
        if (window.mtanavUpdateMapMarkers) window.mtanavUpdateMapMarkers(state.list);
    }

    function requestLocation(statusCb) {
        if (!navigator.geolocation) { if (statusCb) statusCb('unsupported'); return; }
        navigator.geolocation.getCurrentPosition(function (pos) {
            var first = state.userLat == null;
            state.userLat = pos.coords.latitude;
            state.userLng = pos.coords.longitude;
            if (statusCb) statusCb('ok');
            if (first && state.list.length) { decorateAndSort(); renderList(); }
        }, function () {
            if (statusCb) statusCb('denied');
        }, { timeout: 10000, enableHighAccuracy: false, maximumAge: 300000 });
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------
    function actionsHtml(b) {
        if (!b.phone) return '';
        return '<div class="biz-actions">' +
            '<button type="button" class="btn-wa" data-act="wa" data-id="' + esc(b.id) + '">' + WA_SVG + '<span>' + esc(t('whatsapp')) + '</span></button>' +
            '<button type="button" class="btn-call" data-act="call" data-id="' + esc(b.id) + '" aria-label="' + esc(t('call')) + '">' + callSvg('#FFFFFF') + '</button>' +
            '</div>';
    }

    function cardHtml(b) {
        var dist = b._dist != null ? '<span class="biz-dist">' + fmtKm(b._dist) + '</span>' : '';
        var item = b.matchingItemName
            ? '<div class="biz-item">' + esc(b.matchingItemName) + (b.startingPrice ? ' • TSh ' + fmtMoney(b.startingPrice) : '') + '</div>' : '';
        return '<div class="biz-card" data-id="' + esc(b.id) + '">' +
            '<div><div class="biz-top"><div class="biz-name">' + esc(b.name) + '</div>' + dist + '</div>' +
            '<div class="biz-meta">⭐ ' + esc(Number(b.rating || 0).toFixed(1)) + ' (' + esc(b.reviewCount || 0) + ') • ' + esc(b.address || '') + '</div>' +
            item + '</div>' + actionsHtml(b) + '</div>';
    }

    function renderList() {
        var box = $('results-list');
        var chip = $('count-chip');
        var reset = $('reset-chip');
        if (!box) return;

        var filtered = state.context.type !== 'all' || activeFilterCount() > 0;
        reset.style.display = filtered ? '' : 'none';
        chip.textContent = state.loading ? '…' : String(state.list.length);

        if (state.loading) {
            box.innerHTML = '<div class="state-box"><div class="spinner"></div>' + esc(t('loading')) + '</div>';
            return;
        }
        if (state.error) {
            box.innerHTML = '<div class="state-box">' + esc(t('failed')) + '<br><button type="button" class="btn-gold" data-act="retry">' + esc(t('retry')) + '</button></div>';
            return;
        }
        if (!state.list.length) {
            box.innerHTML = '<div class="state-box"><strong>' + esc(t('noResults')) + '</strong><br><small>' + esc(t('noResultsHint')) + '</small>' +
                (filtered ? '<br><button type="button" class="btn-gold" data-act="reset">' + esc(t('showAll')) + '</button>' : '') + '</div>';
            return;
        }
        box.innerHTML = state.list.map(cardHtml).join('');
        hydratePhones();
    }

    // Older backends do not return `phone` on the map endpoint: fetch it lazily so WhatsApp / Call still work.
    function hydratePhones() {
        var pending = state.list.filter(function (b) { return !b.phone; }).slice(0, 15);
        pending.forEach(function (b) {
            fetchPhone(b.id).then(function (p) {
                if (!p || b.phone) return;
                b.phone = p;
                var card = document.querySelector('.biz-card[data-id="' + b.id + '"]');
                if (card && !card.querySelector('.biz-actions')) card.insertAdjacentHTML('beforeend', actionsHtml(b));
            });
        });
    }

    function renderCategories() {
        var grid = $('cat-grid');
        var cats = CATS[state.kind];
        var activeId = state.context.type === 'category' ? state.context.id : null;
        grid.innerHTML = cats.map(function (c) {
            return '<button type="button" class="cat-tile' + (c.id === activeId ? ' active' : '') + '" data-cat="' + c.id + '">' +
                '<span class="cat-ico">' + c.icon + '</span><span class="cat-name">' + esc(catName(c)) + '</span></button>';
        }).join('');
    }

    function renderChrome() {
        // titles / segmented control / filter badge / language buttons
        var title = $('results-title');
        if (title) title.textContent = state.kind === 'services' ? t('services') : t('products');
        var segs = document.querySelectorAll('#kind-seg button');
        Array.prototype.forEach.call(segs, function (b) { b.classList.toggle('active', b.getAttribute('data-kind') === state.kind); });
        Array.prototype.forEach.call(document.querySelectorAll('.lang-toggle button'), function (b) {
            b.classList.toggle('active', b.getAttribute('data-lang') === state.lang);
        });
        var badge = $('filter-badge');
        var n = activeFilterCount();
        badge.textContent = String(n);
        badge.classList.toggle('show', n > 0);

        $('view-home').classList.toggle('active', state.view === 'home');
        $('view-results').classList.toggle('active', state.view === 'results');

        var authKey = state.authState === 'customer' ? 'myAccount'
            : state.authState === 'owner' ? 'ownerDashboard'
            : state.authState === 'admin' ? 'adminPanel'
            : 'signIn';
        var sidebarAuthSpan = document.querySelector('#sidebar-auth-btn span');
        if (sidebarAuthSpan) sidebarAuthSpan.textContent = t(authKey);
        var accountBtn = $('account-btn');
        if (accountBtn) {
            var authTitle = t(authKey);
            accountBtn.setAttribute('title', authTitle);
            accountBtn.setAttribute('aria-label', authTitle);
        }
    }

    function applyLang() {
        document.documentElement.lang = state.lang;
        Array.prototype.forEach.call(document.querySelectorAll('[data-i18n]'), function (el) { el.textContent = t(el.getAttribute('data-i18n')); });
        Array.prototype.forEach.call(document.querySelectorAll('[data-i18n-ph]'), function (el) { el.setAttribute('placeholder', t(el.getAttribute('data-i18n-ph'))); });
        Array.prototype.forEach.call(document.querySelectorAll('[data-i18n-title]'), function (el) {
            var v = t(el.getAttribute('data-i18n-title'));
            el.setAttribute('title', v); el.setAttribute('aria-label', v);
        });
        try { localStorage.setItem('mtanav_lang', state.lang); } catch (e) { /* ignore */ }
        cfg.onLangChange(state.lang);
        renderChrome();
        renderCategories();
        renderList();
        if (typeof updateSheetLayout === 'function') updateSheetLayout();
    }

    function activeFilterCount() {
        var f = state.filters, n = 0;
        ['region', 'district', 'area', 'distance', 'minPrice', 'maxPrice', 'sort', 'minRating'].forEach(function (k) { if (f[k]) n++; });
        ['verifiedOnly', 'inStock', 'hasPromotions', 'freeOnly'].forEach(function (k) { if (f[k]) n++; });
        return n;
    }

    // ------------------------------------------------------------------
    // Navigation / flows
    // ------------------------------------------------------------------
    function openKind(kind, expandSheet) {
        state.kind = kind;
        state.view = 'results';
        state.context = { type: 'all' };
        $('search-input').value = '';
        renderChrome(); renderCategories();
        load();
        if (expandSheet && isMobile()) setSheet('half');
    }

    function selectCategory(id) {
        var cat = CATS[state.kind].filter(function (c) { return c.id === id; })[0];
        if (!cat) return;
        if (state.context.type === 'category' && state.context.id === id) {
            state.context = { type: 'all' };           // tap again = back to everything
        } else {
            state.context = { type: 'category', id: id, label: catName(cat), keywords: cat.kw };
        }
        $('search-input').value = '';
        state.view = 'results';
        renderChrome(); renderCategories();
        load();
        if (isMobile()) setSheet('half');
    }

    function runSearch(query) {
        query = (query || '').trim();
        if (!query) return;
        state.view = 'results';
        state.context = { type: 'search', query: query };
        $('suggestions').style.display = 'none';
        renderChrome(); renderCategories();
        load();
        if (isMobile()) setSheet('half');
    }

    function goHome() {
        state.view = isMobile() ? 'results' : 'home';
        state.context = { type: 'all' };
        $('search-input').value = '';
        renderChrome(); renderCategories();
        load();
    }

    function resetAll() {
        state.filters = clone(DEFAULT_FILTERS);
        state.context = { type: 'all' };
        $('search-input').value = '';
        writeFilterForm();
        renderChrome(); renderCategories();
        load();
    }

    function focusBusiness(id) {
        if (window.mtanavFocusBusiness) window.mtanavFocusBusiness(id);
        if (isMobile()) setSheet('peek');
    }

    // ------------------------------------------------------------------
    // Filter modal
    // ------------------------------------------------------------------
    var priceChips = [];
    function writeFilterForm() {
        var f = state.filters;
        $('filter-region').value = f.region;
        $('filter-district').value = f.district;
        $('filter-area').value = f.area;
        $('filter-distance').value = f.distance;
        $('filter-min-price').value = f.minPrice;
        $('filter-max-price').value = f.maxPrice;
        $('filter-sort').value = f.sort;
        $('filter-min-rating').value = f.minRating;
        $('filter-verified-only').checked = f.verifiedOnly;
        $('filter-in-stock').checked = f.inStock;
        $('filter-has-promotions').checked = f.hasPromotions;
        $('filter-free-only').checked = f.freeOnly;
        syncPriceChips();
    }

    function readFilterForm() {
        var f = state.filters;
        f.region = $('filter-region').value;
        f.district = $('filter-district').value;
        f.area = $('filter-area').value.trim();
        f.distance = $('filter-distance').value;
        f.minPrice = $('filter-min-price').value;
        f.maxPrice = $('filter-max-price').value;
        f.sort = $('filter-sort').value;
        f.minRating = $('filter-min-rating').value;
        f.verifiedOnly = $('filter-verified-only').checked;
        f.inStock = $('filter-in-stock').checked;
        f.hasPromotions = $('filter-has-promotions').checked;
        f.freeOnly = $('filter-free-only').checked;
    }

    function syncPriceChips() {
        var min = $('filter-min-price').value, max = $('filter-max-price').value;
        priceChips.forEach(function (c) {
            c.classList.toggle('active', (c.getAttribute('data-min') || '') === min && (c.getAttribute('data-max') || '') === max && (min || max));
        });
    }

    function openFilter() {
        writeFilterForm();
        $('row-in-stock').style.display = state.kind === 'services' ? 'none' : 'flex';
        $('row-free').style.display = state.kind === 'services' ? 'flex' : 'none';
        $('filter-overlay').classList.add('open');
    }
    function closeFilter() { $('filter-overlay').classList.remove('open'); }

    // ------------------------------------------------------------------
    // Mobile bottom sheet (peek / half / full) with swipe
    // ------------------------------------------------------------------
    var sheet = { name: 'peek', vis: 170, dragging: false };

    function sheetMetrics() {
        var panel = $('panel');
        var H = panel.offsetHeight;
        var top = $('sheet-top').offsetHeight;
        var cats = $('cat-grid').offsetHeight;
        var peek = Math.min(H, top + cats + 18);
        var half = Math.min(H, Math.max(peek + 60, Math.round(window.innerHeight * 0.5)));
        return { H: H, top: top, peek: peek, half: half, full: H };
    }

    function applySheetVisible(vis, m) {
        m = m || sheetMetrics();
        sheet.vis = vis;
        $('panel').style.transform = 'translateY(' + (m.H - vis) + 'px)';
        $('panel-scroll').style.height = Math.max(0, vis - m.top) + 'px';
    }

    function setSheet(name) {
        if (!isMobile()) return;
        var m = sheetMetrics();
        sheet.name = name;
        applySheetVisible(m[name], m);
    }

    function updateSheetLayout() {
        var panel = $('panel');
        if (!isMobile()) {
            panel.style.transform = '';
            $('panel-scroll').style.height = '';
            return;
        }
        setSheet(sheet.name);
    }

    function bindSheetDrag() {
        var handle = $('sheet-top');
        var startY = 0, startVis = 0, lastY = 0, lastT = 0, velocity = 0, moved = 0, m = null;

        handle.addEventListener('pointerdown', function (e) {
            if (!isMobile()) return;
            sheet.dragging = true;
            m = sheetMetrics();
            startY = lastY = e.clientY; startVis = sheet.vis; lastT = Date.now(); velocity = 0; moved = 0;
            $('panel').classList.add('dragging');
            try { handle.setPointerCapture(e.pointerId); } catch (err) { /* ignore */ }
        });
        handle.addEventListener('pointermove', function (e) {
            if (!sheet.dragging) return;
            var now = Date.now();
            var dt = Math.max(1, now - lastT);
            velocity = (lastY - e.clientY) / dt;                  // px/ms, positive = moving up
            lastY = e.clientY; lastT = now;
            moved = Math.max(moved, Math.abs(startY - e.clientY));
            var vis = Math.min(m.full, Math.max(m.peek, startVis + (startY - e.clientY)));
            applySheetVisible(vis, m);
        });
        function end() {
            if (!sheet.dragging) return;
            sheet.dragging = false;
            $('panel').classList.remove('dragging');
            if (moved < 6) {                                        // tap on the grip cycles the sheet
                setSheet(sheet.name === 'peek' ? 'half' : (sheet.name === 'half' ? 'full' : 'peek'));
                return;
            }
            var projected = sheet.vis + velocity * 180;
            var best = 'peek', bestDelta = Infinity;
            ['peek', 'half', 'full'].forEach(function (n) {
                var d = Math.abs(m[n] - projected);
                if (d < bestDelta) { bestDelta = d; best = n; }
            });
            setSheet(best);
        }
        handle.addEventListener('pointerup', end);
        handle.addEventListener('pointercancel', end);
    }

    // ------------------------------------------------------------------
    // Search box + suggestions
    // ------------------------------------------------------------------
    function bindSearch() {
        var input = $('search-input');
        var box = $('suggestions');

        input.addEventListener('input', function () {
            var q = input.value.trim();
            if (suggestTimer) clearTimeout(suggestTimer);
            if (q.length < 2) { box.style.display = 'none'; return; }
            suggestTimer = setTimeout(function () {
                fetch(cfg.apiBase + '/search/suggestions?q=' + encodeURIComponent(q))
                    .then(function (r) { return r.json(); })
                    .then(function (j) { renderSuggestions((j && j.data) ? j.data : []); })
                    .catch(function () { box.style.display = 'none'; });
            }, 220);
        });
        input.addEventListener('keydown', function (e) {
            if (e.key === 'Enter') { e.stopPropagation(); runSearch(input.value); input.blur(); }
        });
        input.addEventListener('focus', function () { if (isMobile() && sheet.name === 'full') setSheet('half'); });

        document.addEventListener('click', function (e) {
            if (!box.contains(e.target) && e.target !== input) box.style.display = 'none';
        });
    }

    function renderSuggestions(items) {
        var box = $('suggestions');
        if (!items.length) { box.style.display = 'none'; return; }
        box.innerHTML = items.slice(0, 8).map(function (it) {
            var text = it.text || it.name || '';
            var tag = it.category || it.type || '';
            return '<div class="suggestion-item" data-text="' + esc(text) + '"><span>' + esc(text) + '</span>' +
                (tag ? '<span class="suggestion-type">' + esc(tag) + '</span>' : '') + '</div>';
        }).join('');
        box.style.display = 'block';
        Array.prototype.forEach.call(box.children, function (child) {
            child.onclick = function () {
                var text = child.getAttribute('data-text');
                $('search-input').value = text;
                runSearch(text);
            };
        });
    }

    // ------------------------------------------------------------------
    // DOM bindings (once)
    // ------------------------------------------------------------------
    function bindDom() {
        bound = true;

        // Language toggles
        Array.prototype.forEach.call(document.querySelectorAll('.lang-toggle button'), function (b) {
            b.addEventListener('click', function () { state.lang = b.getAttribute('data-lang'); applyLang(); });
        });

        // Desktop sidebar navigation
        $('nav-products').addEventListener('click', function () { openKind('products'); });
        $('nav-services').addEventListener('click', function () { openKind('services'); });
        $('nav-promotions').addEventListener('click', function () { cfg.onPromotions(); });
        $('nav-jobs').addEventListener('click', function () { cfg.onJobs(); });
        $('nav-earn').addEventListener('click', function () { cfg.onEarn(); });
        $('sidebar-auth-btn').addEventListener('click', function () { cfg.onAuth(); });
        $('results-back').addEventListener('click', goHome);

        // Mobile bottom nav + account + products/services segmented control
        $('tab-explore').addEventListener('click', function () { if (isMobile()) { setSheet('half'); } });
        $('tab-deals').addEventListener('click', function () { cfg.onPromotions(); });
        $('tab-jobs').addEventListener('click', function () { cfg.onJobs(); });
        $('tab-earn').addEventListener('click', function () { cfg.onEarn(); });
        $('account-btn').addEventListener('click', function () { cfg.onAuth(); });
        Array.prototype.forEach.call(document.querySelectorAll('#kind-seg button'), function (b) {
            b.addEventListener('click', function () { openKind(b.getAttribute('data-kind'), true); });
        });

        // Categories (event delegation)
        $('cat-grid').addEventListener('click', function (e) {
            var tile = e.target.closest('.cat-tile');
            if (tile) selectCategory(tile.getAttribute('data-cat'));
        });
        $('reset-chip').addEventListener('click', resetAll);

        // Results list (event delegation)
        $('results-list').addEventListener('click', function (e) {
            var act = e.target.closest('[data-act]');
            if (act) {
                e.stopPropagation();
                var a = act.getAttribute('data-act');
                var id = act.getAttribute('data-id');
                if (a === 'retry') { load(); return; }
                if (a === 'reset') { resetAll(); return; }
                var biz = state.list.filter(function (x) { return String(x.id) === id; })[0];
                if (!biz) return;
                if (a === 'wa') openWhatsApp(biz.phone, biz.name, biz.matchingItemName);
                if (a === 'call') openCall(biz.phone);
                return;
            }
            var card = e.target.closest('.biz-card');
            if (card) focusBusiness(Number(card.getAttribute('data-id')));
        });

        // Filter modal
        $('filter-btn').addEventListener('click', openFilter);
        $('filter-close').addEventListener('click', closeFilter);
        $('filter-overlay').addEventListener('click', function (e) { if (e.target === $('filter-overlay')) closeFilter(); });
        document.addEventListener('keydown', function (e) { if (e.key === 'Escape') closeFilter(); });
        $('btn-apply-filters').addEventListener('click', function () {
            readFilterForm();
            closeFilter();
            if (state.filters.distance && state.userLat == null) {
                requestLocation(function () { load(); });
            }
            state.view = 'results';
            renderChrome();
            load();
            if (isMobile()) setSheet('half');
        });
        $('btn-clear-filters').addEventListener('click', function () {
            state.filters = clone(DEFAULT_FILTERS);
            writeFilterForm();
            renderChrome();
            load();
        });
        priceChips = Array.prototype.slice.call(document.querySelectorAll('.price-chip'));
        priceChips.forEach(function (chip) {
            chip.addEventListener('click', function () {
                var on = chip.classList.contains('active');
                $('filter-min-price').value = on ? '' : (chip.getAttribute('data-min') || '');
                $('filter-max-price').value = on ? '' : (chip.getAttribute('data-max') || '');
                syncPriceChips();
            });
        });
        $('filter-min-price').addEventListener('input', syncPriceChips);
        $('filter-max-price').addEventListener('input', syncPriceChips);
        $('btn-use-my-location').addEventListener('click', function () {
            var label = $('geo-btn-label'), status = $('geo-status');
            label.textContent = t('locating');
            requestLocation(function (res) {
                status.style.display = 'block';
                if (res === 'ok') {
                    label.textContent = t('locAcquired');
                    status.textContent = '📍 ' + state.userLat.toFixed(4) + ', ' + state.userLng.toFixed(4);
                } else {
                    label.textContent = t('useMyLocation');
                    status.textContent = res === 'unsupported' ? t('locUnsupported') : t('locDenied');
                }
            });
        });

        bindSearch();
        bindSheetDrag();
        window.addEventListener('resize', function () {
            if (isMobile() && state.view === 'home') { state.view = 'results'; renderChrome(); }
            updateSheetLayout();
        });
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------
    function init(opts) {
        opts = opts || {};
        mapRef = opts.map || mapRef;
        if (opts.apiBase) cfg.apiBase = opts.apiBase;
        cfg.onAuth = opts.onAuth || noop;
        cfg.onPromotions = opts.onPromotions || noop;
        cfg.onJobs = opts.onJobs || noop;
        cfg.onEarn = opts.onEarn || noop;
        cfg.onLangChange = opts.onLangChange || noop;
        if (opts.authState) state.authState = opts.authState;

        if (!bound) {
            try {
                var saved = localStorage.getItem('mtanav_lang');
                if (saved === 'en' || saved === 'sw') state.lang = saved;
            } catch (e) { /* ignore */ }
            bindDom();
            state.view = isMobile() ? 'results' : 'home';
            applyLang();
            requestLocation();
        } else if ((opts.lang === 'en' || opts.lang === 'sw') && opts.lang !== state.lang) {
            state.lang = opts.lang;
            applyLang();
        }
        // (Re)load markers for the current context — the map instance may have been re-created.
        renderChrome();
        load();
        setTimeout(updateSheetLayout, 0);
    }

    function setAuthState(nextState) {
        state.authState = nextState || 'guest';
        renderChrome();
    }

    function onMarkerClick() { if (isMobile()) setSheet('peek'); }

    window.MtanavUI = {
        init: init,
        setAuthState: setAuthState,
        buildInfoHtml: buildInfoHtml,
        wirePopup: wirePopup,
        onMarkerClick: onMarkerClick
    };
})();
