/*
 * MTANAV map-screen UI (web).
 * Unified #0F4C3A / #D4AF37 / #F59E0B brand theme, 10x10 2-level categories with outline SVG icons,
 * street-level zoom (15) with 1km -> 3km -> 5km -> Show All expansion, grouped EN/SW search,
 * verified ranking boost, WhatsApp + Call + Navigate on popups and NEARBY cards.
 */
(function () {
    'use strict';

    var I18N = {
        en: {
            products: 'Products', services: 'Services', publicPlaces: 'Public Places', publicShort: 'Public', loadMore: 'Load more', promotions: 'Deals & Offers', jobs: 'Local Jobs', earn: 'Earn Money',
            search: 'Search products, services, shops...',
            findBuy: 'FIND & BUY', opportunities: 'OPPORTUNITIES (FURSA)',
            filter: 'Filter', signIn: 'Sign in / Register', myAccount: 'My Account', ownerDashboard: 'My Shop', adminPanel: 'Admin Panel', back: 'Back',
            tabExplore: 'Explore', tabDeals: 'Deals', tabJobs: 'Jobs', tabEarn: 'Earn',
            nearby: 'Nearby', showAll: 'Show All', loading: 'Finding shops near you...', failed: 'Could not load shops.',
            retry: 'Retry', noResults: 'No shops found here yet.', noResultsHint: 'Try another category or expand the distance.',
            noShopsWithin: 'No shops found within {km} km', noServicesWithin: 'No services found within {km} km',
            expandTo: 'Expand to {km} km', allLabel: 'All',
            groupProducts: 'Products', groupServices: 'Services', groupShops: 'Shops', groupCategories: 'Categories',
            verified: 'Verified businesses only', verifiedBadge: 'Verified',
            whatsapp: 'WhatsApp', call: 'Call', viewShop: 'VIEW SHOP', navigate: 'Navigate',
            fLocation: 'Location & Distance', useMyLocation: 'Use My Current Location', locating: 'Locating...',
            locAcquired: 'Location found', locDenied: 'Location permission denied. Showing area names only.', locUnsupported: 'Location is not supported by this browser.',
            region: 'Region', allRegions: 'All Regions', allTanzania: 'All Tanzania', district: 'District', allDistricts: 'All Districts',
            area: 'Neighbourhood / Area', distance: 'Distance', anyDistance: 'Any distance',
            withinKm: 'Within {km} km', showAllInRegion: 'Show All in Region',
            tumaMkoaniBadge: 'Tuma Mkoani', tumaMkoaniFilter: 'Tuma Mkoani (Ships Nationwide)',
            fPrice: 'Price (TZS) & Sort', minPrice: 'Min', maxPrice: 'Max', sort: 'Sort', sortDefault: 'Default',
            sortNearest: 'Nearest first', sortLow: 'Lowest price first', sortHigh: 'Highest price first', sortRated: 'Highest rated first',
            fMore: 'More options', inStock: 'Available in stock only', freeOnly: 'Free services only',
            withPromos: 'With promotions', minRating: 'Minimum rating', anyRating: 'Any rating',
            apply: 'Apply', clear: 'Clear',
            legendProducts: 'Product Shops', legendServices: 'Service Providers', legendYou: 'You', youAreHere: 'You are here',
            servicesNearbyOne: '1 service nearby — zoom out',
            servicesNearbyMany: '{n} services nearby — zoom out',
            msgWithItem: 'Hello, I saw "{item}" from {shop} on CAMPNAV. Is it still available?',
            msgNoItem: 'Hello, I saw {shop} on CAMPNAV. Is it still available?'
        },
        sw: {
            products: 'Bidhaa', services: 'Huduma', publicPlaces: 'Maeneo ya Umma', publicShort: 'Umma', loadMore: 'Pakia zaidi', promotions: 'Ofa & Punguzo', jobs: 'Kazi', earn: 'Pata Kipato',
            search: 'Tafuta bidhaa, huduma, maduka...',
            findBuy: 'TAFUTA & NUNUA', opportunities: 'FURSA',
            filter: 'Chuja', signIn: 'Ingia / Jisajili', myAccount: 'Akaunti Yangu', ownerDashboard: 'Duka Langu', adminPanel: 'Paneli ya Admin', back: 'Rudi',
            tabExplore: 'Gundua', tabDeals: 'Ofa', tabJobs: 'Kazi', tabEarn: 'Kipato',
            nearby: 'Karibu nawe', showAll: 'Onyesha Zote', loading: 'Tunatafuta maduka karibu nawe...', failed: 'Imeshindwa kupakia maduka.',
            retry: 'Jaribu tena', noResults: 'Hakuna duka lililopatikana bado.', noResultsHint: 'Jaribu kundi lingine au panua umbali.',
            noShopsWithin: 'Hakuna maduka ndani ya km {km}', noServicesWithin: 'Hakuna huduma ndani ya km {km}',
            expandTo: 'Panua hadi km {km}', allLabel: 'Zote',
            groupProducts: 'Bidhaa', groupServices: 'Huduma', groupShops: 'Maduka', groupCategories: 'Makundi',
            verified: 'Biashara zilizothibitishwa pekee', verifiedBadge: 'Imethibitishwa',
            whatsapp: 'WhatsApp', call: 'Piga simu', viewShop: 'ANGALIA DUKA', navigate: 'Nenda',
            fLocation: 'Eneo & Umbali', useMyLocation: 'Tumia Eneo Nilipo', locating: 'Inatafuta eneo...',
            locAcquired: 'Eneo limepatikana', locDenied: 'Ruhusa ya eneo imekataliwa. Tunaonyesha mtaa pekee.', locUnsupported: 'Kivinjari hiki hakisaidii eneo.',
            region: 'Mkoa', allRegions: 'Mikoa yote', allTanzania: 'Tanzania Nzima', district: 'Wilaya', allDistricts: 'Wilaya zote',
            area: 'Mtaa / Eneo', distance: 'Umbali', anyDistance: 'Umbali wowote',
            withinKm: 'Ndani ya km {km}', showAllInRegion: 'Onyesha Zote Mkoani',
            tumaMkoaniBadge: 'Tuma Mkoani', tumaMkoaniFilter: 'Tuma Mkoani (Usafirishaji Mikoani)',
            fPrice: 'Bei (TZS) & Mpangilio', minPrice: 'Chini', maxPrice: 'Juu', sort: 'Panga', sortDefault: 'Kawaida',
            sortNearest: 'Karibu kwanza', sortLow: 'Bei ya chini kwanza', sortHigh: 'Bei ya juu kwanza', sortRated: 'Zenye nyota nyingi kwanza',
            fMore: 'Zaidi', inStock: 'Zilizopo dukani pekee', freeOnly: 'Huduma za bure pekee',
            withPromos: 'Zenye ofa', minRating: 'Nyota za chini', anyRating: 'Yoyote',
            apply: 'Tumia', clear: 'Futa',
            legendProducts: 'Maduka ya Bidhaa', legendServices: 'Watoa Huduma', legendYou: 'Upo hapa', youAreHere: 'Upo hapa',
            servicesNearbyOne: 'Huduma 1 karibu — panua ramani',
            servicesNearbyMany: 'Huduma {n} karibu — panua ramani',
            msgWithItem: 'Habari, nimeona {item} ({shop}) kwenye CAMPNAV. Je, bado ipo?',
            msgNoItem: 'Habari, nimeona {shop} kwenye CAMPNAV. Je, bado ipo?'
        }
    };

    function catSvg(inner) {
        return '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + inner + '</svg>';
    }

    var CAT_ICONS = {
        phones: catSvg('<rect x="5" y="2" width="14" height="20" rx="2" ry="2"></rect><line x1="12" y1="18" x2="12.01" y2="18"></line>'),
        electronics: catSvg('<path d="M20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9"></path><path d="M2 16h20v1a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2z"></path>'),
        fashion: catSvg('<path d="M20.38 3.46 16 2a4 4 0 0 1-8 0L3.62 3.46a2 2 0 0 0-1.34 2.23l.58 3.47a1 1 0 0 0 .99.84H6v10c0 1.1.9 2 2 2h8a2 2 0 0 0 2-2V10h2.15a1 1 0 0 0 .99-.84l.58-3.47a2 2 0 0 0-1.34-2.23z"></path>'),
        home: catSvg('<path d="M3 10.5 12 3l9 7.5"></path><path d="M5 9.5V20a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5"></path><path d="M9 21v-6a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v6"></path>'),
        furniture: catSvg('<path d="M4 11V7a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v4"></path><path d="M2 13a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v4H2z"></path><path d="M4 17v3"></path><path d="M20 17v3"></path>'),
        food: catSvg('<path d="M5 11l4-7"></path><path d="M19 11l-4-7"></path><path d="M2 11h20"></path><path d="M3.5 11l1.6 7.4A2 2 0 0 0 7 20h10a2 2 0 0 0 2-1.6l1.5-7.4"></path><path d="M9 11v5"></path><path d="M12 11v5"></path><path d="M15 11v5"></path>'),
        beauty: catSvg('<path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9L12 3z"></path><path d="M19 15l.7 1.8L21.5 17.5l-1.8.7L19 20l-.7-1.8-1.8-.7 1.8-.7L19 15z"></path><path d="M5 4l.5 1.3L6.8 5.8 5.5 6.3 5 7.6 4.5 6.3 3.2 5.8l1.3-.5L5 4z"></path>'),
        hardware: catSvg('<path d="M15 12l-8.5 8.5c-.83.83-2.17.83-3 0a2.12 2.12 0 0 1 0-3L12 9"></path><path d="M17.64 15L22 10.64"></path><path d="M20.91 11.7l-1.25-1.25c-.6-.6-.93-1.4-.93-2.25v-.86L16.01 4.6a5.56 5.56 0 0 0-3.94-1.64H9l.92.82A6.18 6.18 0 0 1 12 8.4v1.56l2 2h2.47l2.26 1.91"></path>'),
        auto: catSvg('<path d="M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9L18 10l-2.3-4.6A2 2 0 0 0 13.9 4H10.1a2 2 0 0 0-1.8 1.4L6 10l-2.5 1.1C2.7 11.3 2 12.1 2 13v3c0 .6.4 1 1 1h2"></path><circle cx="7" cy="17" r="2"></circle><path d="M9 17h6"></path><circle cx="17" cy="17" r="2"></circle>'),
        stationery: catSvg('<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"></path><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"></path><line x1="8" y1="7" x2="16" y2="7"></line><line x1="8" y1="11" x2="14" y2="11"></line>'),
        health: catSvg('<path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"></path><path d="M3.22 12H9.5l.5-1 2 4.5 2-7 1.5 3.5h5.27"></path>'),
        garage: catSvg('<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>'),
        salon: catSvg('<circle cx="6" cy="6" r="3"></circle><circle cx="6" cy="18" r="3"></circle><line x1="20" y1="4" x2="8.12" y2="15.88"></line><line x1="14.47" y1="14.48" x2="20" y2="20"></line><line x1="8.12" y1="8.12" x2="12" y2="12"></line>'),
        repair: catSvg('<rect x="4" y="4" width="16" height="16" rx="2"></rect><rect x="9" y="9" width="6" height="6"></rect><path d="M9 1v3"></path><path d="M15 1v3"></path><path d="M9 20v3"></path><path d="M15 20v3"></path><path d="M20 9h3"></path><path d="M20 14h3"></path><path d="M1 9h3"></path><path d="M1 14h3"></path>'),
        financial: catSvg('<line x1="3" y1="22" x2="21" y2="22"></line><line x1="6" y1="18" x2="6" y2="11"></line><line x1="10" y1="18" x2="10" y2="11"></line><line x1="14" y1="18" x2="14" y2="11"></line><line x1="18" y1="18" x2="18" y2="11"></line><polygon points="12 2 20 7 4 7 12 2"></polygon>'),
        delivery: catSvg('<rect x="1" y="3" width="15" height="13"></rect><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon><circle cx="5.5" cy="18.5" r="2.5"></circle><circle cx="18.5" cy="18.5" r="2.5"></circle>'),
        homelaundry: catSvg('<path d="M7 16.3c2.2 0 4-1.83 4-4.05 0-1.16-.57-2.26-1.71-3.19S7.29 6.75 7 5.3c-.29 1.45-1.14 2.84-2.29 3.76S3 11.1 3 12.25c0 2.22 1.8 4.05 4 4.05z"></path><path d="M12.56 6.6A10.97 10.97 0 0 0 14 3.02c.5 2.5 2 4.9 4 6.5s3 3.5 3 5.5a6.98 6.98 0 0 1-11.91 4.97"></path>'),
        printing: catSvg('<polyline points="6 9 6 2 18 2 18 9"></polyline><path d="M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"></path><rect x="6" y="14" width="12" height="8"></rect>'),
        fundi: catSvg('<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path><line x1="3" y1="3" x2="8" y2="8"></line>'),
        education: catSvg('<path d="M22 10l-10-5L2 10l10 5 10-5z"></path><path d="M6 12v5c3 3 9 3 12 0v-5"></path><line x1="22" y1="10" x2="22" y2="16"></line>'),
        agriculture: catSvg('<path d="M12 22V12"></path><path d="M12 12C12 7 7 3 2 3c0 5 4 9 10 9z"></path><path d="M12 15c0-4 4-8 10-8-1 5-4 8-10 8z"></path>'),
        sports: catSvg('<circle cx="12" cy="12" r="10"></circle><path d="M12 6l4 3-1.5 4.5h-5L8 9l4-3z"></path>'),
        catering: catSvg('<path d="M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2"></path><path d="M7 2v20"></path><path d="M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3v7"></path>'),
        events: catSvg('<path d="M9 18V5l12-2v13"></path><circle cx="6" cy="18" r="3"></circle><circle cx="18" cy="16" r="3"></circle>'),
        beaches: catSvg('<path d="M2 18c2-2 4-2 6 0s4 2 6 0 4-2 6 0"></path><path d="M12 10V3"></path><path d="M7 8a5 5 0 0 1 10 0"></path>'),
        schools: catSvg('<path d="M22 10l-10-5L2 10l10 5 10-5z"></path><path d="M6 12v5c3 3 9 3 12 0v-5"></path>'),
        worship: catSvg('<path d="M12 2v5"></path><path d="M9 5h6"></path><path d="M5 22V10l7-4 7 4v12"></path>'),
        government: catSvg('<path d="M3 22h18"></path><path d="M5 22V10"></path><path d="M9 22V10"></path><path d="M15 22V10"></path><path d="M19 22V10"></path><path d="M2 10l10-7 10 7H2z"></path>'),
        markets: catSvg('<path d="M3 9l2-5h14l2 5"></path><path d="M5 12v9h14v-9"></path><path d="M9 21v-5h6v5"></path>')
    };

    // 10 Product categories + 10 Service categories, each with Level-2 subcategories
    var CATS = {
        products: [
            { id: 'phones', icon: CAT_ICONS.phones, en: 'Phones & Accessories', sw: 'Simu & Vifaa',
              kw: ['phone', 'simu', 'smartphone', 'charger', 'chaja', 'earphone', 'iphone', 'samsung', 'tecno', 'infinix', 'powerbank'],
              subs: [['smartphones', 'Smartphones', 'Simu Janja'], ['chargers', 'Chargers', 'Chaja'], ['earphones', 'Earphones', 'Hedifoni'], ['cases', 'Cases & Glass', 'Kava & Kioo'], ['powerbanks', 'Power Banks', 'Power Bank']] },
            { id: 'electronics', icon: CAT_ICONS.electronics, en: 'Electronics', sw: 'Elektroniki',
              kw: ['laptop', 'computer', 'kompyuta', 'tv', 'television', 'speaker', 'radio', 'tablet', 'camera', 'electronic'],
              subs: [['laptops', 'Laptops', 'Laptop'], ['tv', 'TV & Audio', 'TV & Spika'], ['appliances', 'Appliances', 'Vifaa vya Umeme'], ['tablets', 'Tablets', 'Tableti'], ['cameras', 'Cameras', 'Kamera']] },
            { id: 'fashion', icon: CAT_ICONS.fashion, en: 'Fashion & Shoes', sw: 'Mavazi & Viatu',
              kw: ['shoe', 'viatu', 'cloth', 'nguo', 'shirt', 'dress', 'trouser', 'jeans', 'bag', 'watch', 'fashion'],
              subs: [['shoes', 'Shoes', 'Viatu'], ['men', "Men's", 'Za Kiume'], ['women', "Women's", 'Za Kike'], ['kids', 'Kids', 'Za Watoto'], ['bags', 'Bags & Watches', 'Mikoba & Saa']] },
            { id: 'home', icon: CAT_ICONS.home, en: 'Home & Kitchen', sw: 'Nyumbani & Jikoni',
              kw: ['spoon', 'kijiko', 'pan', 'pot', 'sufuria', 'cookware', 'utensil', 'plate', 'sahani', 'kitchen', 'bedding', 'shuka'],
              subs: [['cookware', 'Cookware', 'Sufuria'], ['utensils', 'Plates & Spoons', 'Sahani & Vijiko'], ['bedding', 'Bedding', 'Mashuka'], ['storage', 'Storage', 'Ndoo & Vyombo'], ['cleaning', 'Cleaning', 'Usafi']] },
            { id: 'furniture', icon: CAT_ICONS.furniture, en: 'Furniture', sw: 'Samani',
              kw: ['furniture', 'samani', 'bed', 'kitanda', 'sofa', 'chair', 'kiti', 'table', 'meza', 'wardrobe', 'godoro', 'mattress'],
              subs: [['sofas', 'Sofas', 'Makochi'], ['beds', 'Beds', 'Vitanda'], ['mattresses', 'Mattresses', 'Magodoro'], ['chairs', 'Chairs & Desks', 'Viti & Meza'], ['wardrobes', 'Wardrobes', 'Makabati']] },
            { id: 'food', icon: CAT_ICONS.food, en: 'Food & Groceries', sw: 'Chakula & Vyakula',
              kw: ['rice', 'mchele', 'maize', 'unga', 'flour', 'bean', 'maharage', 'sugar', 'sukari', 'oil', 'mafuta', 'spice', 'grocery', 'food'],
              subs: [['rice', 'Rice & Grains', 'Mchele & Nafaka'], ['flour', 'Flour & Sugar', 'Unga & Sukari'], ['oils', 'Cooking Oil', 'Mafuta'], ['spices', 'Spices & Tea', 'Viungo & Chai'], ['snacks', 'Drinks & Snacks', 'Vinywaji']] },
            { id: 'beauty', icon: CAT_ICONS.beauty, en: 'Beauty & Cosmetics', sw: 'Urembo & Vipodozi',
              kw: ['cosmetic', 'vipodozi', 'makeup', 'lotion', 'perfume', 'manukato', 'hair', 'wig', 'soap', 'beauty'],
              subs: [['skincare', 'Skincare', 'Losheni'], ['perfume', 'Perfumes', 'Manukato'], ['hair', 'Hair & Wigs', 'Nywele & Wigi'], ['makeup', 'Makeup', 'Vipodozi'], ['mens', 'Grooming', 'Za Kiume']] },
            { id: 'hardware', icon: CAT_ICONS.hardware, en: 'Hardware & Building', sw: 'Ujenzi & Vifaa',
              kw: ['cement', 'saruji', 'paint', 'rangi', 'nail', 'tool', 'pipe', 'bomba', 'electrical', 'wire', 'hammer', 'hardware', 'bati'],
              subs: [['cement', 'Cement', 'Saruji'], ['paint', 'Paint', 'Rangi'], ['electrical', 'Electrical', 'Umeme'], ['plumbing', 'Plumbing', 'Bomba'], ['tools', 'Tools', 'Zana']] },
            { id: 'auto', icon: CAT_ICONS.auto, en: 'Auto Parts', sw: 'Spea za Magari',
              kw: ['spare', 'spea', 'tyre', 'tire', 'tairi', 'engine', 'battery', 'betri', 'bodaboda', 'brake', 'filter'],
              subs: [['tyres', 'Tyres', 'Matairi'], ['batteries', 'Batteries', 'Betri'], ['oils', 'Oils & Filters', 'Oili'], ['brakes', 'Brakes & Engine', 'Breki & Injini'], ['boda', 'Bodaboda', 'Bodaboda']] },
            { id: 'stationery', icon: CAT_ICONS.stationery, en: 'Stationery & Books', sw: 'Vitabu & Shule',
              kw: ['stationery', 'book', 'vitabu', 'pen', 'kalamu', 'notebook', 'daftari', 'paper', 'uniform', 'ink'],
              subs: [['books', 'Books', 'Vitabu'], ['school', 'Notebooks', 'Madaftari'], ['office', 'Office', 'Ofisi'], ['uniforms', 'Uniforms', 'Sare'], ['ink', 'Ink & Toner', 'Wino']] }
        ],
        services: [
            { id: 'health', icon: CAT_ICONS.health, en: 'Health & Pharmacy', sw: 'Afya & Dawa',
              kw: ['medical', 'health', 'afya', 'clinic', 'kliniki', 'pharmacy', 'dawa', 'hospital', 'hospitali', 'lab', 'dental', 'meno'],
              subs: [['pharmacy', 'Pharmacy', 'Duka la Dawa'], ['clinic', 'Clinic', 'Kliniki'], ['hospital', 'Hospital', 'Hospitali'], ['lab', 'Lab', 'Maabara'], ['dental', 'Dental', 'Meno']] },
            { id: 'garage', icon: CAT_ICONS.garage, en: 'Garage & Car Wash', sw: 'Gereji & Car Wash',
              kw: ['mechanic', 'garage', 'gereji', 'car wash', 'tire', 'tairi', 'vulcanizing', 'oil change', 'auto'],
              subs: [['mechanic', 'Mechanic', 'Fundi Gari'], ['carwash', 'Car Wash', 'Kuosha Gari'], ['tyres', 'Tyre Repair', 'Panja'], ['oil', 'Oil Service', 'Oili'], ['ac', 'Auto AC', 'Umeme Gari']] },
            { id: 'salon', icon: CAT_ICONS.salon, en: 'Salon & Barber', sw: 'Saluni & Kinyozi',
              kw: ['salon', 'saluni', 'barber', 'kinyozi', 'hair', 'nywele', 'spa', 'massage', 'nail', 'kucha'],
              subs: [['salon', 'Salon', 'Saluni'], ['barber', 'Barber', 'Kinyozi'], ['nails', 'Nails', 'Kucha'], ['spa', 'Spa', 'Spa'], ['bridal', 'Bridal', 'Harusi']] },
            { id: 'repair', icon: CAT_ICONS.repair, en: 'Phone & PC Repair', sw: 'Fundi Simu & PC',
              kw: ['phone repair', 'fundi simu', 'computer repair', 'laptop repair', 'it support', 'screen', 'repair'],
              subs: [['phones', 'Phone Repair', 'Fundi Simu'], ['laptops', 'PC & Laptop', 'Kompyuta'], ['software', 'Software', 'Programu'], ['tv', 'TV Repair', 'TV'], ['network', 'CCTV & Wi-Fi', 'CCTV']] },
            { id: 'financial', icon: CAT_ICONS.financial, en: 'Financial & Wakala', sw: 'Fedha & Wakala',
              kw: ['financial', 'banking', 'bank', 'benki', 'wakala', 'mpesa', 'm-pesa', 'mixx', 'airtel', 'halopesa', 'insurance', 'bima'],
              subs: [['wakala', 'Wakala', 'Wakala'], ['bank', 'Bank Agent', 'Benki'], ['forex', 'Forex', 'Fedha'], ['insurance', 'Insurance', 'Bima'], ['accounting', 'Tax & TRA', 'Uhasibu']] },
            { id: 'delivery', icon: CAT_ICONS.delivery, en: 'Delivery & Bodaboda', sw: 'Usafiri & Bodaboda',
              kw: ['delivery', 'usafirishaji', 'bodaboda', 'bajaji', 'cargo', 'mizigo', 'moving', 'truck', 'courier'],
              subs: [['bodaboda', 'Bodaboda', 'Bodaboda'], ['bajaji', 'Bajaji', 'Bajaji'], ['cargo', 'Cargo', 'Mizigo'], ['moving', 'Moving', 'Kuhama'], ['courier', 'Courier', 'Mjumbe']] },
            { id: 'homelaundry', icon: CAT_ICONS.homelaundry, en: 'Home & Laundry', sw: 'Dobi & Usafi',
              kw: ['washing', 'laundry', 'dobi', 'dry clean', 'tailoring', 'cherehani', 'cleaning', 'usafi'],
              subs: [['laundry', 'Dobi', 'Dobi'], ['dryclean', 'Dry Clean', 'Dry Clean'], ['tailoring', 'Tailor', 'Fundi Nguo'], ['cleaning', 'Cleaning', 'Usafi'], ['carpet', 'Carpet', 'Zulia']] },
            { id: 'printing', icon: CAT_ICONS.printing, en: 'Printing & Tech', sw: 'Uchapishaji & Tech',
              kw: ['printing', 'uchapishaji', 'graphic', 'design', 'copy', 'photocopy', 'scanning', 'binding', 'branding'],
              subs: [['printing', 'Print & Copy', 'Print'], ['design', 'Design', 'Ubunifu'], ['branding', 'Banners', 'Mabango'], ['binding', 'Binding', 'Scan & Bind'], ['cyber', 'Internet Cafe', 'Mtandao']] },
            { id: 'fundi', icon: CAT_ICONS.fundi, en: 'Fundi & Repairs', sw: 'Fundi & Matengenezo',
              kw: ['fundi', 'plumber', 'bomba', 'electrician', 'umeme', 'carpenter', 'seremala', 'painter', 'welder', 'ac repair'],
              subs: [['plumber', 'Plumber', 'Fundi Bomba'], ['electrician', 'Electrician', 'Fundi Umeme'], ['carpenter', 'Carpenter', 'Seremala'], ['ac', 'AC & Fridge', 'AC / Friji'], ['painter', 'Painter', 'Rangi']] },
            { id: 'education', icon: CAT_ICONS.education, en: 'Education & Training', sw: 'Elimu & Mafunzo',
              kw: ['education', 'elimu', 'training', 'mafunzo', 'tuition', 'tutor', 'driving', 'udreva', 'course'],
              subs: [['driving', 'Driving', 'Udreva'], ['computer', 'Computer', 'Kompyuta'], ['tuition', 'Tuition', 'Masomo'], ['languages', 'Languages', 'Lugha'], ['vocational', 'Skills', 'Ufundi']] }
        ],
        public: [
            { id: 'beaches', icon: CAT_ICONS.beaches, en: 'Beaches, Leisure & Refreshment Areas', sw: 'Fukwe, Starehe na Mapumziko',
              kw: ['beaches', 'fukwe', 'pwani', 'resort', 'baa', 'park', 'bustani', 'gym', 'cinema', 'makumbusho'], subs: [] },
            { id: 'schools', icon: CAT_ICONS.schools, en: 'Schools, Colleges & Universities', sw: 'Shule, Vyuo na Elimu',
              kw: ['schools', 'shule', 'chuo kikuu', 'university', 'college', 'chekechea', 'sekondari', 'veta', 'maktaba'], subs: [] },
            { id: 'worship', icon: CAT_ICONS.worship, en: 'Places of Worship', sw: 'Nyumba za Ibada',
              kw: ['worship', 'ibada', 'kanisa', 'church', 'msikiti', 'mosque', 'kkkt', 'catholic', 'madrasa'], subs: [] },
            { id: 'government', icon: CAT_ICONS.government, en: 'Government & Public Services', sw: 'Huduma za Serikali na Umma',
              kw: ['government', 'serikali', 'nida', 'tra', 'rita', 'polisi', 'tanesco', 'dawasa', 'posta', 'stendi', 'sgr'], subs: [] },
            { id: 'markets', icon: CAT_ICONS.markets, en: 'Markets & Shopping Centers', sw: 'Masoko na Maduka Makubwa',
              kw: ['markets', 'soko', 'soko kuu', 'soko la samaki', 'ferry', 'mnada', 'machinga complex', 'mlimani city', 'mall'], subs: [] }
        ]
    };

    var SERVICE_CAT_IDS = {
        health: true, garage: true, salon: true, repair: true, financial: true,
        delivery: true, homelaundry: true, printing: true, catering: true, events: true, fundi: true, education: true
    };

    var TZ_REGIONS = {
        'Dar es Salaam': { lat: -6.8182, lng: 39.2778, zoom: 12, districts: ['Ilala', 'Kinondoni', 'Temeke', 'Ubungo', 'Kigamboni'] },
        'Arusha': { lat: -3.3869, lng: 36.6830, zoom: 12, districts: ['Arusha City', 'Arusha DC', 'Meru', 'Monduli', 'Karatu', 'Longido', 'Ngorongoro'] },
        'Mwanza': { lat: -2.5164, lng: 32.9175, zoom: 12, districts: ['Nyamagana', 'Ilemela', 'Magu', 'Misungwi', 'Sengerema', 'Ukerewe', 'Kwimba'] },
        'Dodoma': { lat: -6.1630, lng: 35.7516, zoom: 12, districts: ['Dodoma City', 'Chamwino', 'Kondoa', 'Kongwa', 'Mpwapwa', 'Bahi', 'Chemba'] },
        'Mbeya': { lat: -8.9094, lng: 33.4608, zoom: 12, districts: ['Mbeya City', 'Mbeya DC', 'Rungwe', 'Kyela', 'Mbarali', 'Chunya'] },
        'Morogoro': { lat: -6.8278, lng: 37.6591, zoom: 12, districts: ['Morogoro Municipal', 'Kilosa', 'Kilombero', 'Mvomero', 'Ulanga', 'Gairo'] },
        'Tanga': { lat: -5.0689, lng: 39.0988, zoom: 12, districts: ['Tanga City', 'Muheza', 'Korogwe', 'Lushoto', 'Handeni', 'Pangani'] },
        'Zanzibar': { lat: -6.1659, lng: 39.2026, zoom: 11, districts: ['Mjini Magharibi', 'Stone Town', 'Kaskazini Unguja', 'Kusini Unguja', 'Pemba'] },
        'Kilimanjaro': { lat: -3.3398, lng: 37.3407, zoom: 12, districts: ['Moshi Municipal', 'Moshi DC', 'Hai', 'Siha', 'Rombo', 'Mwanga', 'Same'] },
        'Iringa': { lat: -7.7700, lng: 35.6900, zoom: 12, districts: ['Iringa Municipal', 'Iringa DC', 'Kilolo', 'Mufindi', 'Mafinga'] },
        'Tabora': { lat: -5.0162, lng: 32.8266, zoom: 12, districts: ['Tabora Municipal', 'Nzega', 'Igunga', 'Uyui', 'Urambo', 'Sikonge'] },
        'Kahama/Shinyanga': { lat: -3.8375, lng: 32.6000, zoom: 11, districts: ['Kahama Municipal', 'Shinyanga Municipal', 'Shinyanga DC', 'Kishapu', 'Msalala', 'Ushetu'] },
        'Mtwara': { lat: -10.2736, lng: 40.1828, zoom: 12, districts: ['Mtwara Municipal', 'Masasi', 'Newala', 'Tandahimba', 'Nanyumbu'] },
        'Kigoma': { lat: -4.8769, lng: 29.6267, zoom: 12, districts: ['Kigoma-Ujiji', 'Kasulu', 'Kibondo', 'Kakonko', 'Uvinza', 'Buhigwe'] }
    };
    var ALL_TZ_CENTER = { lat: -6.3690, lng: 34.8888, zoom: 6 };
    var DEFAULT_FALLBACK_CENTER = { lat: -6.8182, lng: 39.2778 };

    function findRegionMeta(name) {
        if (!name) return null;
        if (TZ_REGIONS[name]) return TZ_REGIONS[name];
        var lower = String(name).trim().toLowerCase();
        var keys = Object.keys(TZ_REGIONS);
        for (var i = 0; i < keys.length; i++) {
            if (keys[i].toLowerCase() === lower) return TZ_REGIONS[keys[i]];
        }
        return null;
    }

    function matchesRegion(regionFilter, b) {
        if (!regionFilter) return true;
        var reg = String(regionFilter).trim().toLowerCase();
        if (!reg || reg === 'all regions' || reg === 'all tanzania') return true;
        var hay = [b.city || '', b.region || '', b.address || ''].join(' ').toLowerCase();
        if (hay.indexOf(reg) !== -1) return true;
        if (reg.indexOf('/') !== -1) {
            return reg.split('/').some(function (part) {
                var p = part.trim();
                return p && hay.indexOf(p) !== -1;
            });
        }
        return false;
    }

    var KNOWN_META = {
        1: { type: 'product', category: 'home', categories: ['home', 'food'], phone: '+255711000001', shipsNationwide: true },
        2: { type: 'product', category: 'electronics', categories: ['electronics', 'phones'], phone: '+255711000002', shipsNationwide: true },
        3: { type: 'product', category: 'hardware', categories: ['hardware', 'home', 'furniture'], phone: '+255711000003', shipsNationwide: true },
        4: { type: 'service', category: 'garage', categories: ['garage'], phone: '+255711000004', shipsNationwide: false },
        5: { type: 'both', category: 'printing', categories: ['printing', 'repair', 'salon', 'electronics', 'phones'], phone: '+255711000005', shipsNationwide: false },
        6: { type: 'product', category: 'fashion', categories: ['fashion'], phone: '+255711000006', shipsNationwide: false },
        7: { type: 'service', category: 'salon', categories: ['salon'], phone: '+255711000007', shipsNationwide: false },
        8: { type: 'service', category: 'financial', categories: ['financial'], phone: '+255711000008', shipsNationwide: true }
    };

    var SERVICE_TERMS = [
        'garage', 'gereji', 'car wash', 'salon', 'saluni', 'barber', 'kinyozi', 'wakala',
        'bank', 'financial', 'clinic', 'hospital', 'pharmacy', 'laundry', 'dobi', 'printing',
        'repair', 'fundi', 'delivery', 'bodaboda', 'plumber', 'spa', 'tech hub', 'education', 'training'
    ];
    var PRODUCT_TERMS = [
        'shop', 'duka', 'store', 'electronics', 'household', 'kitchen', 'hardware', 'fashion',
        'shoes', 'viatu', 'grocery', 'groceries', 'supermarket', 'boutique', 'phones', 'charger',
        'rice', 'spoon', 'furniture', 'samani', 'laptop', 'stationery', 'books'
    ];

    var FALLBACK_BUSINESSES = [
        { id: 1, type: 'product', category: 'home', categories: ['home', 'food'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Demo Household Shop (Kariakoo)', latitude: -6.8182, longitude: 39.2778, address: 'Swahili Street / Aggrey, Kariakoo', city: 'Dar es Salaam', region: 'Ilala', rating: 4.8, reviewCount: 42, matchingItemName: 'Spoon & Rice', startingPrice: 2800, phone: '+255711000001', tags: ['household', 'kitchen', 'spoon', 'pan', 'pot', 'rice', 'food', 'mchele', 'kijiko'] },
        { id: 2, type: 'product', category: 'electronics', categories: ['electronics', 'phones'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Demo Electronics Store (Mlimani)', latitude: -6.7725, longitude: 39.2215, address: 'Mlimani City Mall, Sinza', city: 'Dar es Salaam', region: 'Ubungo', rating: 4.6, reviewCount: 28, matchingItemName: 'Phones & Chargers', startingPrice: 25000, phone: '+255711000002', tags: ['electronics', 'phone', 'charger', 'laptop', 'simu', 'chaja'] },
        { id: 3, type: 'product', category: 'hardware', categories: ['hardware', 'home', 'furniture'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Demo Kitchen & Hardware (Sinza)', latitude: -6.7845, longitude: 39.2280, address: 'Sinza Mori', city: 'Dar es Salaam', region: 'Kinondoni', rating: 4.5, reviewCount: 19, matchingItemName: 'Hardware & Furniture', startingPrice: 18000, phone: '+255711000003', tags: ['hardware', 'kitchen', 'spoon', 'furniture', 'samani', 'cement'] },
        { id: 4, type: 'service', category: 'garage', categories: ['garage'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Demo Auto Garage & Car Wash (Mikocheni)', latitude: -6.7580, longitude: 39.2450, address: 'Mikocheni B', city: 'Dar es Salaam', region: 'Kinondoni', rating: 4.7, reviewCount: 35, matchingItemName: 'Garage & Car Wash', startingPrice: 15000, phone: '+255711000004', tags: ['garage', 'gereji', 'mechanic', 'car wash', 'tairi'] },
        { id: 5, type: 'both', category: 'printing', categories: ['printing', 'repair', 'electronics', 'phones'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Demo Printing & Tech Hub (Posta)', latitude: -6.8150, longitude: 39.2880, address: 'Posta Mpya, Samora Avenue', city: 'Dar es Salaam', region: 'Ilala', rating: 4.4, reviewCount: 15, matchingItemName: 'Printing & Phone Repair', startingPrice: 35000, phone: '+255711000005', tags: ['printing', 'phone repair', 'fundi simu', 'charger', 'design'] },
        { id: 6, type: 'product', category: 'fashion', categories: ['fashion'], verified: false, verificationStatus: 'UNVERIFIED', shipsNationwide: false, name: 'Msimbazi Footwear & Fashion', latitude: -6.8190, longitude: 39.2760, address: 'Msimbazi Street, Kariakoo', city: 'Dar es Salaam', region: 'Ilala', rating: 4.8, reviewCount: 56, matchingItemName: 'Shoes & Fashion', startingPrice: 45000, phone: '+255711000006', tags: ['fashion', 'shoes', 'viatu', 'nguo'] },
        { id: 7, type: 'service', category: 'salon', categories: ['salon'], verified: false, verificationStatus: 'UNVERIFIED', shipsNationwide: false, name: 'Kinondoni Beauty Salon & Spa', latitude: -6.7910, longitude: 39.2620, address: 'Kinondoni Studio', city: 'Dar es Salaam', region: 'Kinondoni', rating: 4.9, reviewCount: 64, matchingItemName: 'Salon & Spa', startingPrice: 25000, phone: '+255711000007', tags: ['salon', 'saluni', 'barber', 'kinyozi', 'hair'] },
        { id: 8, type: 'service', category: 'financial', categories: ['financial'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Posta Wakala & Financial Hub', latitude: -6.8132, longitude: 39.2865, address: 'Azikiwe Street, Posta', city: 'Dar es Salaam', region: 'Ilala', rating: 4.6, reviewCount: 31, matchingItemName: 'Banking & Wakala', startingPrice: 0, phone: '+255711000008', tags: ['financial', 'bank', 'wakala', 'mpesa', 'mixx', 'airtel'] },
        { id: 20, type: 'product', category: 'electronics', categories: ['electronics', 'phones'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Arusha Clocktower Electronics & Phones', latitude: -3.3869, longitude: 36.6830, address: 'Sokoine Road, Clocktower, Arusha', city: 'Arusha', region: 'Arusha City', rating: 4.8, reviewCount: 34, matchingItemName: 'Smartphones & Laptops', startingPrice: 420000, phone: '+255711000020', tags: ['electronics', 'phones', 'laptop', 'simu', 'arusha'] },
        { id: 21, type: 'service', category: 'garage', categories: ['garage'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Mwanza Rock City Auto & Spare Garage', latitude: -2.5164, longitude: 32.9175, address: 'Kenyatta Road, Nyamagana, Mwanza', city: 'Mwanza', region: 'Nyamagana', rating: 4.7, reviewCount: 27, matchingItemName: 'Auto Diagnostics & Spares', startingPrice: 30000, phone: '+255711000021', tags: ['garage', 'gereji', 'auto', 'mwanza'] },
        { id: 22, type: 'product', category: 'fashion', categories: ['fashion'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Dodoma Capital Fashion & Textiles', latitude: -6.1630, longitude: 35.7516, address: 'Nyerere Road, Dodoma City', city: 'Dodoma', region: 'Dodoma City', rating: 4.6, reviewCount: 19, matchingItemName: 'Kitenge & Shoes', startingPrice: 38000, phone: '+255711000022', tags: ['fashion', 'clothes', 'shoes', 'dodoma'] },
        { id: 23, type: 'product', category: 'food', categories: ['food'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Mbeya Highlands Agro & Groceries', latitude: -8.9094, longitude: 33.4608, address: 'Mwanjelwa Market, Mbeya City', city: 'Mbeya', region: 'Mbeya City', rating: 4.9, reviewCount: 41, matchingItemName: 'Kyela Super Rice', startingPrice: 3200, phone: '+255711000023', tags: ['food', 'rice', 'mchele', 'groceries', 'mbeya'] },
        { id: 24, type: 'product', category: 'beauty', categories: ['beauty', 'food'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: true, name: 'Stone Town Spice & Beauty Boutique', latitude: -6.1659, longitude: 39.2026, address: 'Darajani Street, Stone Town, Zanzibar', city: 'Zanzibar', region: 'Mjini Magharibi', rating: 4.8, reviewCount: 39, matchingItemName: 'Spices & Skincare', startingPrice: 18000, phone: '+255711000024', tags: ['beauty', 'spices', 'skincare', 'zanzibar'] },
        { id: 25, type: 'both', category: 'hardware', categories: ['hardware', 'printing'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Morogoro Msamvu Hardware & Printing Hub', latitude: -6.8278, longitude: 37.6591, address: 'Madaraka Road, Morogoro Municipal', city: 'Morogoro', region: 'Morogoro Municipal', rating: 4.5, reviewCount: 18, matchingItemName: 'Hardware & Printing', startingPrice: 15000, phone: '+255711000025', tags: ['hardware', 'printing', 'morogoro'] },
        { id: 101, type: 'public', category: 'beaches', categories: ['beaches'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Coco Beach (Fukwe za Umma Oysterbay)', latitude: -6.7510, longitude: 39.2770, address: 'Toure Drive, Oysterbay', city: 'Dar es Salaam', region: 'Kinondoni', rating: 4.7, reviewCount: 128, matchingItemName: 'Public Beach', startingPrice: null, phone: '', tags: ['beach', 'fukwe', 'pwani'] },
        { id: 102, type: 'public', category: 'schools', categories: ['schools'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'University of Dar es Salaam (UDSM)', latitude: -6.7810, longitude: 39.2055, address: 'University Road, Ubungo', city: 'Dar es Salaam', region: 'Ubungo', rating: 4.8, reviewCount: 210, matchingItemName: 'Chuo Kikuu', startingPrice: null, phone: '', tags: ['university', 'chuo kikuu', 'shule'] },
        { id: 103, type: 'public', category: 'worship', categories: ['worship'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'St. Joseph Catholic Cathedral', latitude: -6.8178, longitude: 39.2892, address: 'Sokoine Drive, Posta', city: 'Dar es Salaam', region: 'Ilala', rating: 4.9, reviewCount: 95, matchingItemName: 'Kanisa Katoliki', startingPrice: null, phone: '', tags: ['church', 'kanisa', 'ibada'] },
        { id: 104, type: 'public', category: 'government', categories: ['government'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Magufuli Bus Terminal (Stendi Kuu) & NIDA Hub', latitude: -6.7885, longitude: 39.1325, address: 'Morogoro Road, Mbezi Luis', city: 'Dar es Salaam', region: 'Ubungo', rating: 4.5, reviewCount: 160, matchingItemName: 'Stendi & Government Services', startingPrice: null, phone: '', tags: ['stendi', 'nida', 'tra', 'government'] },
        { id: 105, type: 'public', category: 'markets', categories: ['markets'], verified: true, verificationStatus: 'VERIFIED', shipsNationwide: false, name: 'Kariakoo Main Market (Soko Kuu)', latitude: -6.8191, longitude: 39.2764, address: 'Sikukuu & Swahili Street, Kariakoo', city: 'Dar es Salaam', region: 'Ilala', rating: 4.6, reviewCount: 305, matchingItemName: 'Soko Kuu', startingPrice: null, phone: '', tags: ['market', 'soko kuu', 'soko'] }
    ];

    var DEFAULT_FILTERS = {
        region: '', district: '', area: '', distance: '', minPrice: '', maxPrice: '', sort: '',
        minRating: '', verifiedOnly: false, inStock: false, hasPromotions: false, freeOnly: false, tumaMkoani: false
    };

    var cfg = { apiBase: 'https://mtanav-3.fly.dev/api', onAuth: noop, onPromotions: noop, onJobs: noop, onEarn: noop, onViewShop: noop, onLangChange: noop };
    var state = {
        lang: 'en',
        authState: 'guest',
        view: 'home',
        activeTab: 'all',           // all | products | services
        kind: 'products',
        context: { type: 'all' },   // all | category | search
        selectedSubcat: 'all',
        selectedSubtype: 'all',
        radiusKm: 1,                // default 1km radius
        userExplicitDistance: false,
        pendingFocusId: null,       // focus nearest pin after search suggestion tap
        filters: clone(DEFAULT_FILTERS),
        userLat: null, userLng: null,
        rawListings: [],
        filteredListings: [],
        usingFallback: false,
        selectedBusinessId: null,
        page: 0,
        size: 20,
        hasMore: false,
        loadingMore: false,
        loading: false, error: false
    };
    var rootsCache = {};
    var childrenCache = {};
    var searchAbortCtrl = null;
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
    function subName(s) { return state.lang === 'sw' ? s[2] : s[1]; }

    function zoomForRadius(km) {
        if (km === 1) return 15;
        if (km === 3) return 13;
        if (km === 5) return 12;
        return 12;
    }

    function getActiveRadiusCenter() {
        var regMeta = findRegionMeta(state.filters.region);
        if (state.userLat != null && state.userLng != null) {
            if (!regMeta) return { lat: state.userLat, lng: state.userLng };
            if (haversine(state.userLat, state.userLng, regMeta.lat, regMeta.lng) <= 100) {
                return { lat: state.userLat, lng: state.userLng };
            }
            return { lat: regMeta.lat, lng: regMeta.lng };
        }
        if (regMeta) return { lat: regMeta.lat, lng: regMeta.lng };
        return DEFAULT_FALLBACK_CENTER;
    }

    function populateDistrictOptions(regionName) {
        var sel = $('filter-district');
        if (!sel) return;
        var currentVal = sel.value;
        var meta = findRegionMeta(regionName) || TZ_REGIONS['Dar es Salaam'];
        var list = meta ? meta.districts : [];
        var html = '<option value="" data-i18n="allDistricts">' + esc(t('allDistricts')) + '</option>';
        list.forEach(function (d) {
            html += '<option value="' + esc(d) + '">' + esc(d) + '</option>';
        });
        sel.innerHTML = html;
        if (list.indexOf(currentVal) !== -1) {
            sel.value = currentVal;
        } else {
            sel.value = '';
        }
    }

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
    function openWhatsApp(phone, shop, item, bizId, preOpenedWin) {
        var num = normalizePhone(phone);
        if (!num) {
            if (preOpenedWin) { try { preOpenedWin.close(); } catch (e) {} }
            return;
        }
        if (bizId) fetch(cfg.apiBase + '/businesses/' + bizId + '/track?event=WHATSAPP_LEAD', { method: 'POST' }).catch(noop);
        var url = 'https://wa.me/' + num + '?text=' + encodeURIComponent(waMessage(shop, item));
        if (preOpenedWin) {
            preOpenedWin.location.href = url;
        } else {
            window.open(url, '_blank', 'noopener,noreferrer');
        }
    }
    function launchWhatsAppForBiz(b) {
        var item = b.matchingProduct || b.matchingService || b.matchingItemName || '';
        var known = b.phone || phoneCache[b.id] || '';
        if (known) {
            openWhatsApp(known, b.name, item, b.id);
            return;
        }
        var win = window.open('', '_blank');
        fetchPhone(b.id).then(function (p) {
            var resolved = p || (KNOWN_META[Number(b.id)] ? KNOWN_META[Number(b.id)].phone : '');
            openWhatsApp(resolved, b.name, item, b.id, win);
        });
    }
    function openCall(phone) {
        var num = normalizePhone(phone);
        if (!num) return;
        window.location.href = 'tel:+' + num;
    }
    function launchCallForBiz(b) {
        var known = b.phone || phoneCache[b.id] || '';
        if (known) {
            openCall(known);
            return;
        }
        fetchPhone(b.id).then(function (p) {
            var resolved = p || (KNOWN_META[Number(b.id)] ? KNOWN_META[Number(b.id)].phone : '');
            if (resolved) openCall(resolved);
        });
    }
    function openNav(lat, lng, name, area) {
        var numLat = lat == null || lat === '' ? NaN : Number(lat);
        var numLng = lng == null || lng === '' ? NaN : Number(lng);
        var hasCoords = isFinite(numLat) && isFinite(numLng) && !(numLat === 0 && numLng === 0) &&
            numLat >= -90 && numLat <= 90 && numLng >= -180 && numLng <= 180;
        var dest;
        if (hasCoords) {
            dest = numLat + ',' + numLng;
        } else {
            var query = [name, area].filter(function (v) { return v != null && String(v).trim().length > 0; }).join(', ');
            if (!query) return;
            dest = encodeURIComponent(query);
        }
        window.open('https://www.google.com/maps/dir/?api=1&destination=' + dest, '_blank', 'noopener,noreferrer');
    }
    function fetchPhone(id) {
        if (Object.prototype.hasOwnProperty.call(phoneCache, id)) return Promise.resolve(phoneCache[id]);
        if (hydrating[id]) return hydrating[id];
        hydrating[id] = fetch(cfg.apiBase + '/businesses/' + id)
            .then(function (r) { return r.json(); })
            .then(function (j) {
                var p = j && j.data && j.data.phone ? String(j.data.phone) : '';
                phoneCache[id] = p;
                return p;
            })
            .catch(function () { return ''; })
            .then(function (p) { delete hydrating[id]; return p; });
        return hydrating[id];
    }

    var WA_SVG = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#073B1C" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z"></path></svg>';
    var NAV_SVG = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><polygon points="3 11 22 2 13 21 11 13 3 11"></polygon></svg>';
    var STAR_SVG = '<svg width="12" height="12" viewBox="0 0 24 24" fill="#F59E0B" stroke="#F59E0B" stroke-width="1.5" style="vertical-align:-1px;margin-right:2px;"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon></svg>';
    function callSvg(color) {
        return '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="' + color + '" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"></path></svg>';
    }

    function buildInfoHtml(b) {
        var id = esc(b.id);
        var verBadge = b.verified
            ? '<span style="display:inline-block;margin-left:6px;padding:1px 6px;border-radius:999px;background:#FEF3C7;color:#92400E;font-size:10px;font-weight:800;">' + esc(t('verifiedBadge')) + '</span>' : '';
        var tumaBadge = b.shipsNationwide
            ? '<span style="display:inline-block;margin-left:5px;padding:1px 6px;border-radius:999px;background:#CCFBF1;color:#0F766E;font-size:10px;font-weight:800;">📦 ' + esc(t('tumaMkoaniBadge')) + '</span>' : '';
        var match = '';
        if (b.matchingProduct) {
            match = '<div style="background:#E4F3EE;color:#0F4C3A;font-weight:700;font-size:12px;padding:4px 8px;border-radius:6px;margin-top:6px;">' +
                esc(b.matchingProduct) + (b.price ? ' • TSh ' + fmtMoney(b.price) : '') + '</div>';
        } else if (b.matchingService) {
            match = '<div style="background:#FEF3C7;color:#92400E;font-weight:700;font-size:12px;padding:4px 8px;border-radius:6px;margin-top:6px;">' +
                esc(b.matchingService) + '</div>';
        }
        var contact =
            '<div id="mtanav-contact-' + id + '" style="display:flex;gap:8px;margin-top:10px;">' +
                '<button id="mtanav-btn-wa-' + id + '" style="flex:1;min-height:40px;background:#25D366;color:#073B1C;border:none;border-radius:8px;font-size:13px;font-weight:900;cursor:pointer;display:flex;align-items:center;justify-content:center;gap:6px;">' +
                    WA_SVG + '<span>' + esc(t('whatsapp')) + '</span></button>' +
                '<button id="mtanav-btn-call-' + id + '" aria-label="' + esc(t('call')) + '" title="' + esc(t('call')) + '" style="width:44px;min-height:40px;background:#E4F3EE;border:1px solid #0F4C3A;border-radius:8px;cursor:pointer;display:flex;align-items:center;justify-content:center;">' +
                    callSvg('#0F4C3A') + '</button>' +
            '</div>';
        return '<div style="padding:8px 6px 4px;font-family:-apple-system,BlinkMacSystemFont,sans-serif;color:#1E2D28;width:min(285px,74vw);">' +
            '<div style="font-weight:800;font-size:15px;margin-bottom:3px;color:#0F4C3A;padding-right:18px;">' + esc(b.name) + verBadge + tumaBadge + '</div>' +
            '<div style="color:#61726C;font-size:12px;">' + STAR_SVG + esc(Number(b.rating || 0).toFixed(1)) + ' (' + esc(b.reviewCount || 0) + ') • ' + esc(b.address || '') + '</div>' +
            match + contact +
            '<div style="display:flex;gap:8px;margin-top:8px;">' +
                '<button id="mtanav-btn-view-' + id + '" style="flex:1;min-height:38px;background:#0F4C3A;color:#fff;border:none;border-radius:8px;font-size:12px;font-weight:800;cursor:pointer;">' + esc(t('viewShop')) + '</button>' +
                '<button id="mtanav-btn-nav-' + id + '" style="flex:1;min-height:38px;background:#F59E0B;color:#0F4C3A;border:none;border-radius:8px;font-size:12px;font-weight:900;cursor:pointer;">' + esc(t('navigate').toUpperCase()) + '</button>' +
            '</div></div>';
    }

    function wirePopup(b, onView, onNav) {
        if (!b.phone && !phoneCache[b.id]) fetchPhone(b.id);
        var tries = 0;
        (function attempt() {
            var viewBtn = $('mtanav-btn-view-' + b.id);
            if (!viewBtn) { if (tries++ < 30) setTimeout(attempt, 50); return; }
            viewBtn.onclick = function (e) {
                if (e) { e.stopPropagation(); e.preventDefault(); }
                onView();
            };
            var navBtn = $('mtanav-btn-nav-' + b.id);
            if (navBtn) {
                navBtn.onclick = function (e) {
                    if (e) { e.stopPropagation(); e.preventDefault(); }
                    onNav();
                };
            }
            var wa = $('mtanav-btn-wa-' + b.id);
            var call = $('mtanav-btn-call-' + b.id);
            if (wa) {
                wa.onclick = function (e) {
                    if (e) { e.stopPropagation(); e.preventDefault(); }
                    launchWhatsAppForBiz(b);
                };
            }
            if (call) {
                call.onclick = function (e) {
                    if (e) { e.stopPropagation(); e.preventDefault(); }
                    launchCallForBiz(b);
                };
            }
        })();
    }

    function normalizeListing(raw) {
        var b = Object.assign({}, raw);
        var meta = KNOWN_META[Number(b.id)] || null;
        var hay = [b.name, b.description, b.address, b.matchingItemName, b.category].join(' ').toLowerCase();
        var rawType = b.type ? String(b.type).toLowerCase().trim() : '';
        var type;
        if (rawType === 'products' || rawType === 'product') type = 'product';
        else if (rawType === 'services' || rawType === 'service') type = 'service';
        else if (rawType === 'both') type = 'both';
        else if (meta) type = meta.type;
        else {
            var hasSrv = SERVICE_TERMS.some(function (k) { return hay.indexOf(k) !== -1; });
            var hasProd = PRODUCT_TERMS.some(function (k) { return hay.indexOf(k) !== -1; });
            type = (hasSrv && hasProd) ? 'both' : (hasSrv ? 'service' : 'product');
        }
        b.type = type;
        b.verified = b.verified === true || String(b.verificationStatus || '').toUpperCase() === 'VERIFIED' || (meta && meta.id !== 6 && meta.id !== 7 && !b.verificationStatus);
        b.shipsNationwide = b.shipsNationwide === true || (meta && meta.shipsNationwide === true);
        if (!b.phone && phoneCache[b.id]) b.phone = phoneCache[b.id];
        if (!b.phone && meta && meta.phone) b.phone = meta.phone;

        var cats = Array.isArray(b.categories) ? b.categories.map(function (c) { return String(c).toLowerCase(); }) : [];
        if (b.category && cats.indexOf(String(b.category).toLowerCase()) === -1) cats.unshift(String(b.category).toLowerCase());
        if (!cats.length && meta && meta.categories) cats = meta.categories.slice();
        if (!cats.length) {
            var groups = (type === 'both') ? CATS.services.concat(CATS.products) : (type === 'service' ? CATS.services : CATS.products);
            groups.forEach(function (cat) {
                if (cat.kw.some(function (k) { return hay.indexOf(k.toLowerCase()) !== -1; })) {
                    if (cats.indexOf(cat.id) === -1) cats.push(cat.id);
                }
            });
        }
        if (!cats.length) cats.push(type === 'service' ? 'garage' : 'home');
        b.categories = cats;
        b.category = b.category ? String(b.category).toLowerCase() : (meta && meta.category ? meta.category : cats[0]);
        return b;
    }

    var PIN_URL_CACHE = {
        product: 'data:image/svg+xml;charset=UTF-8,' + encodeURIComponent(
            '<svg xmlns="http://www.w3.org/2000/svg" width="40" height="50" viewBox="0 0 40 50">' +
            '<ellipse cx="20" cy="46.5" rx="7" ry="2.6" fill="rgba(0,0,0,0.28)"/>' +
            '<path d="M20 2.5C11.4 2.5 4.5 9.4 4.5 18c0 11.4 15.5 27.5 15.5 27.5S35.5 29.4 35.5 18C35.5 9.4 28.6 2.5 20 2.5z" fill="#0F4C3A" stroke="#FFFFFF" stroke-width="2.5" stroke-linejoin="round"/>' +
            '<g transform="translate(11 9)" fill="none" stroke="#FFFFFF" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">' +
            '<path d="M3 5l-1.5 2v9a1.5 1.5 0 0 0 1.5 1.5h12a1.5 1.5 0 0 0 1.5-1.5V7L15 5z"/>' +
            '<line x1="1.5" y1="7" x2="16.5" y2="7"/><path d="M12.5 9.5a3.5 3.5 0 0 1-7 0"/></g></svg>'
        ),
        service: 'data:image/svg+xml;charset=UTF-8,' + encodeURIComponent(
            '<svg xmlns="http://www.w3.org/2000/svg" width="40" height="50" viewBox="0 0 40 50">' +
            '<ellipse cx="20" cy="46.5" rx="7" ry="2.6" fill="rgba(0,0,0,0.28)"/>' +
            '<path d="M20 2.5C11.4 2.5 4.5 9.4 4.5 18c0 11.4 15.5 27.5 15.5 27.5S35.5 29.4 35.5 18C35.5 9.4 28.6 2.5 20 2.5z" fill="#D97706" stroke="#FFFFFF" stroke-width="2.5" stroke-linejoin="round"/>' +
            '<g transform="translate(11 9) scale(0.76)" fill="none" stroke="#FFFFFF" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">' +
            '<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/></g></svg>'
        )
    };

    var USER_LOC_URL = 'data:image/svg+xml;charset=UTF-8,' + encodeURIComponent(
        '<svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 40 40">' +
        '<circle cx="20" cy="20" r="16" fill="#3B82F6" fill-opacity="0.22"/>' +
        '<circle cx="20" cy="20" r="7.5" fill="#2563EB" stroke="#FFFFFF" stroke-width="3"/></svg>'
    );

    function buildPinUrl(pinKind) { return pinKind === 'service' ? PIN_URL_CACHE.service : PIN_URL_CACHE.product; }
    function buildUserLocationUrl() { return USER_LOC_URL; }
    function resolveSlug(nameEn, entityType) {
        var n = String(nameEn || '').toLowerCase();
        var et = String(entityType || 'PRODUCT').toUpperCase();
        if (et === 'PUBLIC') {
            if (n.indexOf('beach') !== -1 || n.indexOf('leisure') !== -1) return 'beaches';
            if (n.indexOf('school') !== -1 || n.indexOf('universit') !== -1) return 'schools';
            if (n.indexOf('worship') !== -1) return 'worship';
            if (n.indexOf('government') !== -1) return 'government';
            if (n.indexOf('market') !== -1 || n.indexOf('shopping') !== -1) return 'markets';
            return 'government';
        }
        if (et === 'SERVICE') {
            if (n.indexOf('fundi') !== -1 || n.indexOf('home repair') !== -1) return 'fundi';
            if (n.indexOf('financial') !== -1 || n.indexOf('wakala') !== -1) return 'financial';
            if (n.indexOf('health') !== -1 || n.indexOf('medical') !== -1) return 'health';
            if (n.indexOf('garage') !== -1 || n.indexOf('car wash') !== -1) return 'garage';
            if (n.indexOf('beauty') !== -1 || n.indexOf('salon') !== -1) return 'salon';
            if (n.indexOf('transport') !== -1 || n.indexOf('delivery') !== -1) return 'delivery';
            if (n.indexOf('phone') !== -1 && n.indexOf('repair') !== -1) return 'repair';
            if (n.indexOf('printing') !== -1 || n.indexOf('document') !== -1) return 'printing';
            if (n.indexOf('food') !== -1 || n.indexOf('catering') !== -1) return 'catering';
            if (n.indexOf('laundry') !== -1 || n.indexOf('cleaning') !== -1) return 'homelaundry';
            if (n.indexOf('event') !== -1 || n.indexOf('media') !== -1) return 'events';
            if (n.indexOf('education') !== -1 || n.indexOf('real estate') !== -1) return 'education';
            return 'garage';
        }
        if (n.indexOf('phone') !== -1 || n.indexOf('tablet') !== -1) return 'phones';
        if (n.indexOf('electronic') !== -1 || n.indexOf('computer') !== -1) return 'electronics';
        if (n.indexOf('fashion') !== -1 || n.indexOf('clothing') !== -1) return 'fashion';
        if (n.indexOf('food') !== -1 || n.indexOf('grocer') !== -1) return 'food';
        if (n.indexOf('home') !== -1 || n.indexOf('kitchen') !== -1) return 'home';
        if (n.indexOf('furniture') !== -1) return 'furniture';
        if (n.indexOf('hardware') !== -1 || n.indexOf('building') !== -1) return 'hardware';
        if (n.indexOf('health') !== -1 || n.indexOf('beauty') !== -1) return 'beauty';
        if (n.indexOf('vehicle') !== -1 || n.indexOf('auto') !== -1) return 'auto';
        if (n.indexOf('agriculture') !== -1 || n.indexOf('livestock') !== -1) return 'agriculture';
        if (n.indexOf('stationery') !== -1 || n.indexOf('office') !== -1) return 'stationery';
        if (n.indexOf('sport') !== -1 || n.indexOf('baby') !== -1) return 'sports';
        return 'home';
    }

    function kindToEntityType(kind) {
        if (kind === 'services') return 'SERVICE';
        if (kind === 'public') return 'PUBLIC';
        return 'PRODUCT';
    }

    function ensureRoots(kind) {
        var et = kindToEntityType(kind);
        if (rootsCache[et]) return Promise.resolve(rootsCache[et]);
        return fetch(cfg.apiBase + '/categories/roots?entityType=' + encodeURIComponent(et))
            .then(function (r) { return r.json(); })
            .then(function (j) {
                var rows = (j && Array.isArray(j.data)) ? j.data : [];
                if (rows.length) {
                    var mapped = rows.map(function (c) {
                        var slug = resolveSlug(c.nameEn, c.entityType || et);
                        return {
                            id: slug,
                            dbId: c.id,
                            entityType: c.entityType || et,
                            icon: CAT_ICONS[slug] || CAT_ICONS.home,
                            en: c.nameEn,
                            sw: c.nameSw || c.nameEn,
                            kw: c.searchKeywords ? c.searchKeywords.split(',').map(function (k) { return k.trim(); }).filter(Boolean) : [],
                            subs: []
                        };
                    });
                    rootsCache[et] = mapped;
                    CATS[kind] = mapped;
                    return mapped;
                }
                return CATS[kind] || [];
            })
            .catch(function () { return CATS[kind] || []; });
    }

    function ensureChildren(parentId) {
        if (parentId == null) return Promise.resolve([]);
        var key = String(parentId);
        if (childrenCache[key]) return Promise.resolve(childrenCache[key]);
        return fetch(cfg.apiBase + '/categories/' + encodeURIComponent(key) + '/children')
            .then(function (r) { return r.json(); })
            .then(function (j) {
                var rows = (j && Array.isArray(j.data)) ? j.data : [];
                childrenCache[key] = rows;
                return rows;
            })
            .catch(function () { return []; });
    }

    function resolvePinKind(b) {
        var bType = b && b.type ? String(b.type).toLowerCase() : 'product';
        if (bType === 'public') return 'public';
        if (bType === 'service') return 'service';
        if (bType === 'product') return 'product';
        if (state.activeTab === 'services') return 'service';
        if (state.activeTab === 'products') return 'product';
        if (state.activeTab === 'public') return 'public';
        var cat = b && b.category ? String(b.category).toLowerCase() : '';
        return SERVICE_CAT_IDS[cat] ? 'service' : 'product';
    }

    function setSelectedBusiness(id) {
        state.selectedBusinessId = id == null ? null : String(id);
        Array.prototype.forEach.call(document.querySelectorAll('#results-list .biz-card'), function (el) {
            var isSel = state.selectedBusinessId != null && el.getAttribute('data-id') === state.selectedBusinessId;
            el.classList.toggle('selected', isSel);
            if (isSel && typeof el.scrollIntoView === 'function') el.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
        });
    }

    function buildParams(pageOverride) {
        var c = state.context, f = state.filters, p = [];
        var pageNum = pageOverride != null ? pageOverride : (state.page || 0);
        p.push('page=' + pageNum);
        p.push('size=' + (state.size || 20));
        if (state.view === 'results' && c.type !== 'search' && state.activeTab !== 'all') {
            p.push('type=' + (state.activeTab === 'services' ? 'service' : (state.activeTab === 'public' ? 'public' : 'product')));
        }
        if (c.type === 'category') {
            p.push('category=' + encodeURIComponent(c.dbId != null ? String(c.dbId) : c.id));
            if (state.selectedSubtype && state.selectedSubtype !== 'all') {
                p.push('subcategory=' + encodeURIComponent(state.selectedSubtype));
            } else if (state.selectedSubcat && state.selectedSubcat !== 'all') {
                p.push('subcategory=' + encodeURIComponent(state.selectedSubcat));
            }
            if (c.keywords && c.keywords.length) p.push('keywords=' + encodeURIComponent(c.keywords.join(',')));
        } else if (c.type === 'search' && c.query) {
            p.push('query=' + encodeURIComponent(c.query));
        }
        if (f.region) p.push('region=' + encodeURIComponent(f.region));
        if (f.district) p.push('district=' + encodeURIComponent(f.district));
        if (f.area) p.push('area=' + encodeURIComponent(f.area));
        var effKm = state.userExplicitDistance ? (f.distance || '') : (state.radiusKm != null ? String(state.radiusKm) : '');
        var refC = getActiveRadiusCenter();
        p.push('lat=' + refC.lat);
        p.push('lng=' + refC.lng);
        p.push('userLat=' + refC.lat);
        p.push('userLng=' + refC.lng);
        if (effKm) {
            p.push('radiusKm=' + effKm);
            p.push('maxDistanceKm=' + effKm);
        }
        if (f.minPrice) p.push('minPrice=' + f.minPrice);
        if (f.maxPrice) p.push('maxPrice=' + f.maxPrice);
        if (f.sort) p.push('sort=' + f.sort);
        if (f.minRating) p.push('minRating=' + f.minRating);
        if (f.verifiedOnly) p.push('verifiedOnly=true');
        if (f.inStock && state.kind !== 'services') p.push('inStockOnly=true');
        if (f.hasPromotions) p.push('hasPromotions=true');
        if (f.tumaMkoani) p.push('shipsNationwide=true');
        if (f.freeOnly && state.kind === 'services') p.push('freeOnly=true');
        return p.join('&');
    }

    function computeFilteredListings() {
        var c = state.context, f = state.filters;
        var hasLoc = state.userLat != null && state.userLng != null;
        var list = state.rawListings.map(normalizeListing);

        if (state.view === 'results' && c.type !== 'search' && state.activeTab !== 'all') {
            if (state.activeTab === 'products') list = list.filter(function (b) { return b.type === 'product' || b.type === 'both'; });
            else if (state.activeTab === 'services') list = list.filter(function (b) { return b.type === 'service' || b.type === 'both'; });
            else if (state.activeTab === 'public') list = list.filter(function (b) { return b.type === 'public'; });
        }

        if (c.type === 'category' && c.id) {
            var catId = String(c.id).toLowerCase();
            list = list.filter(function (b) {
                return b.category === catId || (Array.isArray(b.categories) && b.categories.indexOf(catId) !== -1);
            });
            if (state.selectedSubcat && state.selectedSubcat !== 'all' && state.usingFallback) {
                var subTerm = state.selectedSubcat.toLowerCase();
                var subLabel = '';
                var catObj = CATS[state.kind] && CATS[state.kind].filter(function (x) { return x.id === catId; })[0];
                if (catObj && Array.isArray(catObj.subs)) {
                    var subObj = catObj.subs.filter(function (s) { return s[0] === state.selectedSubcat; })[0];
                    if (subObj) subLabel = (subObj[1] + ' ' + subObj[2]).toLowerCase();
                }
                list = list.filter(function (b) {
                    var hay = [b.name, b.matchingItemName, b.address, b.category, (b.categories || []).join(' '), (b.tags || []).join(' ')].join(' ').toLowerCase();
                    if (hay.indexOf(subTerm) !== -1) return true;
                    if (subLabel) {
                        var tokens = subLabel.split(/[\s\/&,]+/).filter(function (tok) { return tok.length > 2; });
                        return tokens.some(function (tok) { return hay.indexOf(tok) !== -1; });
                    }
                    return false;
                });
            }
        } else if (c.type === 'search' && c.query) {
            var q = c.query.toLowerCase();
            // Keep backend-matched Swahili synonym results intact when rawListings came from API
            var localMatched = list.filter(function (b) {
                var hay = [b.name, b.address, b.matchingItemName, b.category, (b.categories || []).join(' '), (b.tags || []).join(' ')].join(' ').toLowerCase();
                return hay.indexOf(q) !== -1;
            });
            if (localMatched.length > 0) list = localMatched;
        }

        if (f.verifiedOnly) list = list.filter(function (b) { return b.verified; });
        if (f.tumaMkoani) list = list.filter(function (b) { return b.shipsNationwide === true; });
        if (f.region) {
            list = list.filter(function (b) { return matchesRegion(f.region, b); });
        }
        if (f.district) {
            var distStr = f.district.toLowerCase();
            list = list.filter(function (b) {
                return (b.address || '').toLowerCase().indexOf(distStr) !== -1 ||
                    (b.region || '').toLowerCase().indexOf(distStr) !== -1 ||
                    (b.city || '').toLowerCase().indexOf(distStr) !== -1;
            });
        }
        if (f.area) {
            var areaStr = f.area.toLowerCase();
            list = list.filter(function (b) { return (b.address || '').toLowerCase().indexOf(areaStr) !== -1 || (b.name || '').toLowerCase().indexOf(areaStr) !== -1; });
        }
        if (f.minPrice) list = list.filter(function (b) { return (b.startingPrice || 0) >= Number(f.minPrice); });
        if (f.maxPrice) list = list.filter(function (b) { return b.startingPrice != null && b.startingPrice <= Number(f.maxPrice); });
        if (f.freeOnly && state.kind === 'services') list = list.filter(function (b) { return !b.startingPrice || Number(b.startingPrice) === 0; });
        if (f.minRating) list = list.filter(function (b) { return (b.rating || 0) >= Number(f.minRating); });

        var effectiveKm = state.userExplicitDistance ? (f.distance ? Number(f.distance) : null) : state.radiusKm;
        var refCenter = getActiveRadiusCenter();
        var useDistOrigin = hasLoc || effectiveKm != null;
        list.forEach(function (b) {
            b._dist = useDistOrigin && b.latitude != null && b.longitude != null
                ? haversine(refCenter.lat, refCenter.lng, b.latitude, b.longitude)
                : null;
            if (!b.phone && phoneCache[b.id]) b.phone = phoneCache[b.id];
        });

        if (effectiveKm != null) {
            list = list.filter(function (b) { return b._dist != null && b._dist <= effectiveKm; });
        }

        if (f.sort === 'LOWEST_PRICE') {
            list.sort(function (a, b) {
                var d = (a.startingPrice == null ? 1e12 : a.startingPrice) - (b.startingPrice == null ? 1e12 : b.startingPrice);
                return d !== 0 ? d : (b.verified ? 1 : 0) - (a.verified ? 1 : 0);
            });
        } else if (f.sort === 'HIGHEST_PRICE') {
            list.sort(function (a, b) {
                var d = (b.startingPrice == null ? -1 : b.startingPrice) - (a.startingPrice == null ? -1 : a.startingPrice);
                return d !== 0 ? d : (b.verified ? 1 : 0) - (a.verified ? 1 : 0);
            });
        } else if (f.sort === 'HIGHEST_RATED' || f.sort === 'HIGHEST_RATING') {
            list.sort(function (a, b) {
                var d = (b.rating || 0) - (a.rating || 0);
                return d !== 0 ? d : (b.verified ? 1 : 0) - (a.verified ? 1 : 0);
            });
        } else if (hasLoc) {
            // Distance sort with subtle Verified boost (-0.25 km tie-breaker)
            list.sort(function (a, b) {
                var sa = (a._dist == null ? 1e9 : a._dist) - (a.verified ? 0.25 : 0);
                var sb = (b._dist == null ? 1e9 : b._dist) - (b.verified ? 0.25 : 0);
                return sa - sb;
            });
        } else {
            // Default boost: Verified shops first, then rating desc
            list.sort(function (a, b) {
                var v = (b.verified ? 1 : 0) - (a.verified ? 1 : 0);
                return v !== 0 ? v : (b.rating || 0) - (a.rating || 0);
            });
        }
        return list;
    }

    function updateNearbyServicesPill() {
        var pill = $('map-services-pill');
        var textEl = $('map-services-pill-text');
        if (!pill || !textEl) return;
        if (state.activeTab === 'products') {
            pill.style.display = 'none';
            return;
        }
        var bounds = (mapRef && typeof mapRef.getBounds === 'function') ? mapRef.getBounds() : null;
        var filteredIds = {};
        state.filteredListings.forEach(function (b) { filteredIds[String(b.id)] = true; });
        var hiddenCount = 0;
        var seen = {};
        state.rawListings.map(normalizeListing).forEach(function (b) {
            if (seen[String(b.id)]) return;
            seen[String(b.id)] = true;
            var isSrv = b.type === 'service' || b.type === 'both' || resolvePinKind(b) === 'service';
            if (!isSrv) return;
            var hasCoords = b.latitude != null && b.longitude != null && isFinite(Number(b.latitude)) && isFinite(Number(b.longitude));
            var filteredOut = !filteredIds[String(b.id)] && state.radiusKm != null;
            var outsideBounds = false;
            if (bounds && hasCoords && typeof bounds.contains === 'function') {
                outsideBounds = !bounds.contains({ lat: Number(b.latitude), lng: Number(b.longitude) });
            }
            if (filteredOut || outsideBounds) {
                hiddenCount++;
            }
        });
        if (hiddenCount > 0) {
            textEl.textContent = hiddenCount === 1
                ? t('servicesNearbyOne')
                : t('servicesNearbyMany').replace('{n}', String(hiddenCount));
            pill.style.display = 'inline-flex';
        } else {
            pill.style.display = 'none';
        }
    }

    function syncListingsAndMap(autoFitOverride) {
        state.filteredListings = computeFilteredListings();
        var hasStreetZoom = state.radiusKm != null && !state.userExplicitDistance;
        var shouldFit = autoFitOverride !== undefined ? autoFitOverride : !hasStreetZoom;
        pushMarkers(shouldFit);
        renderList();
        hydratePhones();
        setTimeout(updateNearbyServicesPill, 150);

        if (state.pendingFocusId != null) {
            var targetId = state.pendingFocusId;
            state.pendingFocusId = null;
            var match = state.filteredListings.filter(function (x) { return String(x.id) === String(targetId); })[0]
                || state.filteredListings[0];
            if (match) focusBusiness(match.id);
        }
    }

    function load(autoFitOverride, pageOverride, append) {
        var seq = ++reqSeq;
        var targetPage = pageOverride != null ? pageOverride : 0;
        if (append) {
            state.loadingMore = true;
        } else {
            state.loading = true;
            state.error = false;
        }
        renderList();
        window.mtanavUiOwnsMarkers = true;

        fetch(cfg.apiBase + '/businesses/map?' + buildParams(targetPage))
            .then(function (r) { return r.json(); })
            .then(function (json) {
                if (seq !== reqSeq) return;
                state.usingFallback = false;
                var rows = (json && Array.isArray(json.data)) ? json.data : [];
                state.page = targetPage;
                state.hasMore = rows.length >= (state.size || 20);
                if (append) {
                    var seen = {};
                    state.rawListings.forEach(function (x) { seen[String(x.id)] = true; });
                    rows.forEach(function (x) {
                        if (!seen[String(x.id)]) {
                            seen[String(x.id)] = true;
                            state.rawListings.push(x);
                        }
                    });
                } else {
                    state.rawListings = rows;
                }
                state.loading = false;
                state.loadingMore = false;
                syncListingsAndMap(autoFitOverride);
            })
            .catch(function () {
                if (seq !== reqSeq) return;
                state.usingFallback = true;
                state.page = 0;
                state.hasMore = false;
                state.rawListings = FALLBACK_BUSINESSES.slice();
                state.loading = false;
                state.loadingMore = false;
                state.error = false;
                syncListingsAndMap(autoFitOverride);
            });
    }

    function pushMarkers(autoFit) {
        if (typeof window.mtanavUpdateMapMarkers === 'function') {
            var activeMode = state.activeTab === 'all' ? 'home' : state.activeTab;
            window.mtanavUpdateMapMarkers(state.filteredListings, activeMode, autoFit !== false);
        }
    }

    function updateLegendUserDot() {
        var dot = $('legend-you');
        if (dot) dot.style.display = (state.userLat != null && state.userLng != null) ? '' : 'none';
    }

    function requestLocation(statusCb) {
        if (!navigator.geolocation) {
            state.userLat = null; state.userLng = null;
            updateLegendUserDot();
            if (typeof window.mtanavClearUserLocation === 'function') window.mtanavClearUserLocation();
            if (state.rawListings.length) syncListingsAndMap();
            if (statusCb) statusCb('unsupported');
            return;
        }
        navigator.geolocation.getCurrentPosition(function (pos) {
            state.userLat = pos.coords.latitude;
            state.userLng = pos.coords.longitude;
            updateLegendUserDot();
            if (typeof window.mtanavSetUserLocation === 'function') window.mtanavSetUserLocation(state.userLat, state.userLng, t('youAreHere'));
            if (state.view === 'results' && state.activeTab !== 'all' && !state.userExplicitDistance && state.radiusKm == null) {
                state.radiusKm = 1;
                if (typeof window.mtanavMoveCamera === 'function') window.mtanavMoveCamera(state.userLat, state.userLng, 15);
            }
            if (state.rawListings.length) syncListingsAndMap();
            if (statusCb) statusCb('ok');
        }, function () {
            state.userLat = null; state.userLng = null;
            updateLegendUserDot();
            if (typeof window.mtanavClearUserLocation === 'function') window.mtanavClearUserLocation();
            if (state.rawListings.length) syncListingsAndMap();
            if (statusCb) statusCb('denied');
        }, { timeout: 10000, enableHighAccuracy: true, maximumAge: 300000 });
    }

    function actionsHtml(b) {
        return '<div class="biz-actions">' +
            '<button type="button" class="btn-wa" data-act="wa" data-id="' + esc(b.id) + '">' + WA_SVG + '<span>' + esc(t('whatsapp')) + '</span></button>' +
            '<button type="button" class="btn-call" data-act="call" data-id="' + esc(b.id) + '" aria-label="' + esc(t('call')) + '" title="' + esc(t('call')) + '">' + callSvg('#FFFFFF') + '</button>' +
            '<button type="button" class="btn-nav" data-act="nav" data-id="' + esc(b.id) + '">' + NAV_SVG + '<span>' + esc(t('navigate')) + '</span></button>' +
            '</div>' +
            '<button type="button" class="btn-shop" data-act="view" data-id="' + esc(b.id) + '">' + esc(t('viewShop')) + '</button>';
    }

    function cardHtml(b) {
        var dist = b._dist != null ? '<span class="biz-dist">' + fmtKm(b._dist) + '</span>' : '';
        var ver = b.verified ? '<span class="biz-verified">' + esc(t('verifiedBadge')) + '</span>' : '';
        var tuma = b.shipsNationwide ? '<span class="biz-tuma">📦 ' + esc(t('tumaMkoaniBadge')) + '</span>' : '';
        var item = b.matchingItemName
            ? '<div class="biz-item">' + esc(b.matchingItemName) + (b.startingPrice ? ' • TSh ' + fmtMoney(b.startingPrice) : '') + '</div>' : '';
        var selClass = state.selectedBusinessId != null && String(b.id) === state.selectedBusinessId ? ' selected' : '';
        return '<div class="biz-card' + selClass + '" data-id="' + esc(b.id) + '">' +
            '<div><div class="biz-top"><div class="biz-name">' + esc(b.name) + ver + tuma + '</div>' + dist + '</div>' +
            '<div class="biz-meta">' + STAR_SVG + esc(Number(b.rating || 0).toFixed(1)) + ' (' + esc(b.reviewCount || 0) + ') • ' + esc(b.address || '') + '</div>' +
            item + '</div>' + actionsHtml(b) + '</div>';
    }

    function buildExpandButtonsHtml(activeKm) {
        var buttons = '';
        if (activeKm < 3) buttons += '<button type="button" class="btn-expand" data-expand="3">' + esc(t('expandTo').replace('{km}', 3)) + '</button>';
        if (activeKm < 5) buttons += '<button type="button" class="btn-expand" data-expand="5">' + esc(t('expandTo').replace('{km}', 5)) + '</button>';
        buttons += '<button type="button" class="btn-expand" data-expand="all">' + esc(t('showAllInRegion')) + '</button>';
        return buttons;
    }

    function renderList() {
        var box = $('results-list');
        var chip = $('count-chip');
        var reset = $('reset-chip');
        var radPill = $('radius-pill');
        var expandBar = $('radius-expand-bar');
        if (!box) return;

        var activeKm = !state.userExplicitDistance ? state.radiusKm : (state.filters.distance ? Number(state.filters.distance) : null);
        var filtered = state.context.type !== 'all' || activeFilterCount() > 0 || state.radiusKm != null;
        reset.style.display = filtered ? '' : 'none';
        chip.textContent = state.loading ? '…' : String(state.filteredListings.length);

        if (radPill) {
            if (activeKm != null) {
                radPill.textContent = t('withinKm').replace('{km}', activeKm);
                radPill.style.display = 'inline-flex';
            } else {
                radPill.style.display = 'none';
            }
        }
        if (expandBar) {
            if (!state.loading && !state.error && activeKm != null && state.filteredListings.length > 0) {
                expandBar.innerHTML = buildExpandButtonsHtml(activeKm);
                expandBar.style.display = 'flex';
            } else {
                expandBar.innerHTML = '';
                expandBar.style.display = 'none';
            }
        }

        if (state.loading) {
            box.innerHTML = '<div class="state-box"><div class="spinner"></div>' + esc(t('loading')) + '</div>';
            return;
        }
        if (state.error) {
            box.innerHTML = '<div class="state-box">' + esc(t('failed')) + '<br><button type="button" class="btn-gold" data-act="retry">' + esc(t('retry')) + '</button></div>';
            return;
        }
        if (!state.filteredListings.length) {
            if (activeKm != null) {
                var emptyTpl = state.kind === 'services' ? t('noServicesWithin') : t('noShopsWithin');
                var emptyTitle = emptyTpl.replace('{km}', activeKm);
                box.innerHTML = '<div class="state-box"><strong>' + esc(emptyTitle) + '</strong><br><small>' + esc(t('noResultsHint')) + '</small>' +
                    '<div class="expand-row">' + buildExpandButtonsHtml(activeKm) + '</div></div>';
            } else {
                box.innerHTML = '<div class="state-box"><strong>' + esc(t('noResults')) + '</strong><br><small>' + esc(t('noResultsHint')) + '</small>' +
                    (filtered ? '<br><button type="button" class="btn-gold" data-act="reset">' + esc(t('showAllInRegion')) + '</button>' : '') + '</div>';
            }
            return;
        }
        var loadMoreHtml = state.hasMore
            ? '<button type="button" class="btn-gold" style="width:100%;margin-top:8px;" data-act="load-more"' + (state.loadingMore ? ' disabled' : '') + '>' + esc(state.loadingMore ? t('loading') : t('loadMore')) + '</button>'
            : '';
        box.innerHTML = state.filteredListings.map(cardHtml).join('') + loadMoreHtml;
        hydratePhones();
    }

    function hydratePhones() {
        var pending = state.filteredListings.filter(function (b) { return !b.phone; }).slice(0, 15);
        pending.forEach(function (b) {
            fetchPhone(b.id).then(function (p) { if (p && !b.phone) b.phone = p; });
        });
    }

    function renderCategories() {
        var grid = $('cat-grid');
        var cats = CATS[state.kind] || [];
        var activeId = state.context.type === 'category' ? state.context.id : null;
        grid.innerHTML = cats.map(function (c) {
            return '<button type="button" class="cat-tile' + (c.id === activeId ? ' active' : '') + '" data-cat="' + c.id + '">' +
                '<span class="cat-ico">' + (c.icon || CAT_ICONS.home) + '</span><span class="cat-name">' + esc(catName(c)) + '</span></button>';
        }).join('');
        renderSubcategories();
    }

    function renderSubcategories() {
        var strip = $('subcat-pills');
        var stStrip = $('subtype-pills');
        if (!strip) return;
        if (state.context.type !== 'category' || !state.context.id) {
            strip.classList.remove('show');
            strip.innerHTML = '';
            if (stStrip) { stStrip.classList.remove('show'); stStrip.innerHTML = ''; }
            return;
        }
        var cat = (CATS[state.kind] || []).filter(function (c) { return c.id === state.context.id; })[0];
        var cachedL2 = (cat && cat.dbId != null && childrenCache[String(cat.dbId)]) || [];
        if (cachedL2.length) {
            var htmlDb = '<button type="button" class="subcat-pill' + (state.selectedSubcat === 'all' ? ' active' : '') + '" data-sub="all">' + esc(t('allLabel')) + '</button>';
            cachedL2.forEach(function (s) {
                var lbl = state.lang === 'sw' ? (s.nameSw || s.nameEn) : s.nameEn;
                htmlDb += '<button type="button" class="subcat-pill' + (String(state.selectedSubcat) === String(s.id) ? ' active' : '') + '" data-sub="' + esc(String(s.id)) + '">' + esc(lbl) + '</button>';
            });
            strip.innerHTML = htmlDb;
            strip.classList.add('show');
        } else if (cat && cat.subs && cat.subs.length) {
            var html = '<button type="button" class="subcat-pill' + (state.selectedSubcat === 'all' ? ' active' : '') + '" data-sub="all">' + esc(t('allLabel')) + '</button>';
            cat.subs.forEach(function (s) {
                html += '<button type="button" class="subcat-pill' + (state.selectedSubcat === s[0] ? ' active' : '') + '" data-sub="' + esc(s[0]) + '">' + esc(subName(s)) + '</button>';
            });
            strip.innerHTML = html;
            strip.classList.add('show');
        } else {
            strip.classList.remove('show');
            strip.innerHTML = '';
        }

        if (stStrip) {
            var cachedL3 = (state.selectedSubcat && state.selectedSubcat !== 'all' && childrenCache[String(state.selectedSubcat)]) || [];
            if (cachedL3.length) {
                var stHtml = '';
                cachedL3.forEach(function (s) {
                    var lbl = state.lang === 'sw' ? (s.nameSw || s.nameEn) : s.nameEn;
                    stHtml += '<button type="button" class="subcat-pill' + (String(state.selectedSubtype) === String(s.id) ? ' active' : '') + '" data-subtype="' + esc(String(s.id)) + '">' + esc(lbl) + '</button>';
                });
                stStrip.innerHTML = stHtml;
                stStrip.classList.add('show');
            } else {
                stStrip.classList.remove('show');
                stStrip.innerHTML = '';
            }
        }
    }

    function renderChrome() {
        var title = $('results-title');
        if (title) title.textContent = state.activeTab === 'all' ? t('allLabel') : (state.kind === 'services' ? t('services') : (state.kind === 'public' ? t('publicPlaces') : t('products')));
        Array.prototype.forEach.call(document.querySelectorAll('#kind-seg button'), function (b) {
            b.classList.toggle('active', b.getAttribute('data-kind') === state.activeTab);
        });
        Array.prototype.forEach.call(document.querySelectorAll('.lang-toggle button'), function (b) {
            b.classList.toggle('active', b.getAttribute('data-lang') === state.lang);
        });
        var regSel = $('region-switcher');
        if (regSel && regSel.value !== (state.filters.region || '')) {
            regSel.value = state.filters.region || '';
        }
        var n = activeFilterCount();
        ['filter-badge', 'filter-badge-mobile'].forEach(function (bid) {
            var badge = $(bid);
            if (!badge) return;
            badge.textContent = String(n);
            badge.classList.toggle('show', n > 0);
        });

        $('view-home').classList.toggle('active', state.view === 'home');
        $('view-results').classList.toggle('active', state.view === 'results');

        var authKey = state.authState === 'customer' ? 'myAccount'
            : state.authState === 'owner' ? 'ownerDashboard'
            : state.authState === 'admin' ? 'adminPanel'
            : 'signIn';
        var sidebarAuthSpan = document.querySelector('#sidebar-auth-btn span');
        if (sidebarAuthSpan) sidebarAuthSpan.textContent = t(authKey);
        var accountBtn = $('account-btn');
        var accountLabel = $('account-btn-label');
        if (accountBtn) {
            var authTitle = t(authKey);
            accountBtn.setAttribute('title', authTitle);
            accountBtn.setAttribute('aria-label', authTitle);
            if (accountLabel) {
                if (state.authState !== 'guest') {
                    accountLabel.textContent = authTitle;
                    accountLabel.style.display = 'inline';
                    accountBtn.classList.add('has-label');
                } else {
                    accountLabel.style.display = 'none';
                    accountBtn.classList.remove('has-label');
                }
            }
        }
    }

    function applyLang(silent) {
        document.documentElement.lang = state.lang;
        Array.prototype.forEach.call(document.querySelectorAll('[data-i18n]'), function (el) { el.textContent = t(el.getAttribute('data-i18n')); });
        Array.prototype.forEach.call(document.querySelectorAll('[data-i18n-ph]'), function (el) { el.setAttribute('placeholder', t(el.getAttribute('data-i18n-ph'))); });
        Array.prototype.forEach.call(document.querySelectorAll('[data-i18n-title]'), function (el) {
            var v = t(el.getAttribute('data-i18n-title'));
            el.setAttribute('title', v); el.setAttribute('aria-label', v);
        });
        try { localStorage.setItem('mtanav_lang', state.lang); } catch (e) {}
        if (!silent) cfg.onLangChange(state.lang);
        renderChrome();
        renderCategories();
        renderList();
        if (typeof updateSheetLayout === 'function') updateSheetLayout();
    }

    function activeFilterCount() {
        var f = state.filters, n = 0;
        ['region', 'district', 'area', 'distance', 'minPrice', 'maxPrice', 'sort', 'minRating'].forEach(function (k) { if (f[k]) n++; });
        ['verifiedOnly', 'hasPromotions', 'tumaMkoani'].forEach(function (k) { if (f[k]) n++; });
        if (state.kind !== 'services' && f.inStock) n++;
        if (state.kind === 'services' && f.freeOnly) n++;
        return n;
    }

    function activateStreetRadius() {
        if (!state.userExplicitDistance) {
            state.radiusKm = 1;
            var center = getActiveRadiusCenter();
            if (typeof window.mtanavMoveCamera === 'function') {
                window.mtanavMoveCamera(center.lat, center.lng, 15);
            }
            return false; // do not autoFit
        }
        return true;
    }

    function selectRegion(regionVal) {
        state.filters.region = regionVal || '';
        state.filters.district = '';
        state.filters.distance = '';
        state.radiusKm = null;
        state.userExplicitDistance = false;
        populateDistrictOptions(state.filters.region);
        writeFilterForm();
        renderChrome();
        var meta = findRegionMeta(state.filters.region);
        if (typeof window.mtanavMoveCamera === 'function') {
            if (meta) {
                window.mtanavMoveCamera(meta.lat, meta.lng, meta.zoom);
            } else {
                window.mtanavMoveCamera(ALL_TZ_CENTER.lat, ALL_TZ_CENTER.lng, ALL_TZ_CENTER.zoom);
            }
        }
        load(false);
    }

    function expandRadius(val) {
        if (val === 'all') {
            state.radiusKm = null;
            state.userExplicitDistance = false;
            state.filters.distance = '';
            var meta = findRegionMeta(state.filters.region);
            load(true);
            setTimeout(function () {
                if (state.filteredListings.length > 0 && typeof window.mtanavFitBounds === 'function') {
                    window.mtanavFitBounds();
                } else if (typeof window.mtanavMoveCamera === 'function') {
                    if (meta) window.mtanavMoveCamera(meta.lat, meta.lng, meta.zoom);
                    else window.mtanavMoveCamera(ALL_TZ_CENTER.lat, ALL_TZ_CENTER.lng, ALL_TZ_CENTER.zoom);
                }
            }, 180);
            return;
        }
        var km = Number(val);
        state.radiusKm = km;
        state.userExplicitDistance = false;
        var center = getActiveRadiusCenter();
        if (typeof window.mtanavMoveCamera === 'function') {
            window.mtanavMoveCamera(center.lat, center.lng, zoomForRadius(km));
        }
        load(false);
    }

    function openKind(kind, expandSheet) {
        state.activeTab = kind === 'all' ? 'all' : kind;
        if (kind === 'products' || kind === 'services' || kind === 'public') state.kind = kind;
        state.view = 'results';
        state.context = { type: 'all' };
        state.selectedSubcat = 'all';
        state.selectedSubtype = 'all';
        state.selectedBusinessId = null;
        if (state.activeTab === 'services' || state.activeTab === 'public') state.filters.inStock = false;
        if (state.activeTab === 'products' || state.activeTab === 'public') state.filters.freeOnly = false;
        $('search-input').value = '';
        var autoFit = state.activeTab === 'all' ? true : activateStreetRadius();
        if (state.activeTab === 'all') {
            state.radiusKm = null;
            state.userExplicitDistance = false;
        }
        renderChrome();
        renderCategories();
        if (kind === 'products' || kind === 'services' || kind === 'public') {
            ensureRoots(kind).then(function () {
                if (state.kind === kind) renderCategories();
            });
        }
        load(autoFit);
        if (expandSheet && isMobile()) setSheet('half');
    }

    function selectCategory(id) {
        var cat = (CATS[state.kind] || []).filter(function (c) { return c.id === id; })[0];
        if (!cat) return;
        state.activeTab = state.kind;
        state.selectedBusinessId = null;
        state.selectedSubcat = 'all';
        state.selectedSubtype = 'all';
        if (state.context.type === 'category' && state.context.id === id) {
            state.context = { type: 'all' };
        } else {
            state.context = { type: 'category', id: id, dbId: cat.dbId, label: catName(cat), keywords: cat.kw };
            if (cat.dbId != null) {
                ensureChildren(cat.dbId).then(function () {
                    if (state.context.type === 'category' && state.context.dbId === cat.dbId) {
                        renderSubcategories();
                    }
                });
            }
        }
        $('search-input').value = '';
        state.view = 'results';
        var autoFit = activateStreetRadius();
        renderChrome(); renderCategories();
        load(autoFit);
        if (isMobile()) setSheet('half');
    }

    function selectSubcategory(subId) {
        state.selectedSubcat = subId || 'all';
        state.selectedSubtype = 'all';
        state.selectedBusinessId = null;
        renderSubcategories();
        if (subId && subId !== 'all' && /^\d+$/.test(String(subId))) {
            ensureChildren(subId).then(function () {
                if (String(state.selectedSubcat) === String(subId)) {
                    renderSubcategories();
                }
            });
        }
        var autoFit = activateStreetRadius();
        load(autoFit);
    }

    function selectSubtype(subtypeId) {
        state.selectedSubtype = (String(state.selectedSubtype) === String(subtypeId)) ? 'all' : (subtypeId || 'all');
        state.selectedBusinessId = null;
        renderSubcategories();
        var autoFit = activateStreetRadius();
        load(autoFit);
    }

    function runSearch(query, focusBizId) {
        query = (query || '').trim();
        if (!query) return;
        state.view = 'results';
        state.context = { type: 'search', query: query };
        state.selectedSubcat = 'all';
        state.selectedBusinessId = null;
        state.pendingFocusId = focusBizId != null ? focusBizId : null;
        $('suggestions').style.display = 'none';
        var autoFit = activateStreetRadius();
        renderChrome(); renderCategories();
        load(autoFit);
        if (isMobile()) setSheet('half');
    }

    function goHome() {
        state.view = isMobile() ? 'results' : 'home';
        state.activeTab = 'all';
        state.context = { type: 'all' };
        state.selectedSubcat = 'all';
        state.radiusKm = null;
        state.userExplicitDistance = false;
        state.selectedBusinessId = null;
        $('search-input').value = '';
        renderChrome(); renderCategories();
        load(true);
    }

    function resetAll() {
        state.filters = clone(DEFAULT_FILTERS);
        state.activeTab = 'all';
        state.context = { type: 'all' };
        state.selectedSubcat = 'all';
        state.radiusKm = null;
        state.userExplicitDistance = false;
        state.selectedBusinessId = null;
        $('search-input').value = '';
        writeFilterForm();
        renderChrome(); renderCategories();
        load(true);
    }

    function focusBusiness(id) {
        setSelectedBusiness(id);
        if (typeof window.mtanavFocusBusiness === 'function') window.mtanavFocusBusiness(id);
        if (isMobile()) setSheet('peek');
    }

    var priceChips = [];
    function writeFilterForm() {
        var f = state.filters;
        $('filter-region').value = f.region;
        populateDistrictOptions(f.region);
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
        var tumaEl = $('filter-tuma-mkoani');
        if (tumaEl) tumaEl.checked = !!f.tumaMkoani;
        syncPriceChips();
    }
    function readFilterForm() {
        var f = state.filters;
        f.region = $('filter-region').value;
        f.district = $('filter-district').value;
        f.area = $('filter-area').value.trim();
        f.distance = $('filter-distance').value;
        state.userExplicitDistance = !!f.distance;
        f.minPrice = $('filter-min-price').value;
        f.maxPrice = $('filter-max-price').value;
        f.sort = $('filter-sort').value;
        f.minRating = $('filter-min-rating').value;
        f.verifiedOnly = $('filter-verified-only').checked;
        f.inStock = $('filter-in-stock').checked;
        f.hasPromotions = $('filter-has-promotions').checked;
        f.freeOnly = $('filter-free-only').checked;
        var tumaEl = $('filter-tuma-mkoani');
        f.tumaMkoani = tumaEl ? tumaEl.checked : false;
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

    var sheet = { name: 'peek', vis: 170, dragging: false };
    function sheetMetrics() {
        var panel = $('panel');
        var H = panel.offsetHeight;
        var top = $('sheet-top').offsetHeight;
        var cats = $('cat-grid').offsetHeight;
        var subStrip = $('subcat-pills');
        var subH = (subStrip && subStrip.classList.contains('show')) ? subStrip.offsetHeight + 8 : 0;
        var peek = Math.min(H, top + cats + subH + 20);
        var half = Math.min(H, Math.max(peek + 60, Math.round(window.innerHeight * 0.52)));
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
        if (!isMobile()) { panel.style.transform = ''; $('panel-scroll').style.height = ''; return; }
        setSheet(sheet.name);
    }
    function bindSheetDrag() {
        var handle = $('sheet-top');
        var startY = 0, startVis = 0, lastY = 0, lastT = 0, velocity = 0, moved = 0, m = null;
        handle.addEventListener('pointerdown', function (e) {
            if (!isMobile()) return;
            sheet.dragging = true; m = sheetMetrics();
            startY = lastY = e.clientY; startVis = sheet.vis; lastT = Date.now(); velocity = 0; moved = 0;
            $('panel').classList.add('dragging');
            try { handle.setPointerCapture(e.pointerId); } catch (err) {}
        });
        handle.addEventListener('pointermove', function (e) {
            if (!sheet.dragging) return;
            var now = Date.now(); var dt = Math.max(1, now - lastT);
            velocity = (lastY - e.clientY) / dt; lastY = e.clientY; lastT = now;
            moved = Math.max(moved, Math.abs(startY - e.clientY));
            var vis = Math.min(m.full, Math.max(m.peek, startVis + (startY - e.clientY)));
            applySheetVisible(vis, m);
        });
        function end() {
            if (!sheet.dragging) return;
            sheet.dragging = false; $('panel').classList.remove('dragging');
            if (moved < 6) { setSheet(sheet.name === 'peek' ? 'half' : (sheet.name === 'half' ? 'full' : 'peek')); return; }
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

    // Unified Search (Products, Services, Shops, Public Categories — EN & SW, 300ms debounce + AbortController)
    function bindSearch() {
        var input = $('search-input');
        var box = $('suggestions');
        input.addEventListener('input', function () {
            var q = input.value.trim();
            if (suggestTimer) clearTimeout(suggestTimer);
            if (searchAbortCtrl) {
                try { searchAbortCtrl.abort(); } catch (e) {}
                searchAbortCtrl = null;
            }
            if (q.length < 2) { box.style.display = 'none'; return; }
            suggestTimer = setTimeout(function () {
                var ctrl = typeof AbortController === 'function' ? new AbortController() : null;
                searchAbortCtrl = ctrl;
                var fetchOpts = ctrl ? { signal: ctrl.signal } : {};
                var localCats = findCategoryMatches(q);
                var catSearchPromise = fetch(cfg.apiBase + '/categories/search?q=' + encodeURIComponent(q) + '&limit=15', fetchOpts)
                    .then(function (r) { return r.json(); })
                    .then(function (j) {
                        var rows = (j && Array.isArray(j.data)) ? j.data : [];
                        return rows.map(function (c) {
                            return {
                                id: c.id,
                                type: 'CATEGORY',
                                name: state.lang === 'sw' ? (c.nameSw || c.nameEn) : c.nameEn,
                                businessName: (c.entityType || 'PRODUCT') + ':' + c.id + ':' + (c.level || 1)
                            };
                        });
                    })
                    .catch(function (err) {
                        if (err && err.name === 'AbortError') return null;
                        return [];
                    });
                var sugPromise = fetch(cfg.apiBase + '/search/suggestions?q=' + encodeURIComponent(q), fetchOpts)
                    .then(function (r) { return r.json(); })
                    .then(function (j) { return (j && Array.isArray(j.data)) ? j.data : []; })
                    .catch(function (err) {
                        if (err && err.name === 'AbortError') return null;
                        return [];
                    });
                Promise.all([sugPromise, catSearchPromise]).then(function (results) {
                    if (results[0] === null || results[1] === null) return; // aborted
                    var otherItems = results[0].filter(function (it) { return String(it.type || '').toUpperCase() !== 'CATEGORY'; });
                    var catItems = results[1].length ? results[1] : results[0].filter(function (it) { return String(it.type || '').toUpperCase() === 'CATEGORY'; });
                    renderSuggestions(otherItems.concat(catItems), localCats);
                });
            }, 300);
        });
        input.addEventListener('keydown', function (e) {
            if (e.key === 'Enter') { e.stopPropagation(); runSearch(input.value); input.blur(); }
        });
        input.addEventListener('focus', function () { if (isMobile() && sheet.name === 'full') setSheet('half'); });
        document.addEventListener('click', function (e) {
            if (!box.contains(e.target) && e.target !== input) box.style.display = 'none';
        });
    }

    function findCategoryMatches(q) {
        var lower = q.toLowerCase();
        var matches = [];
        ['products', 'services', 'public'].forEach(function (kind) {
            (CATS[kind] || []).forEach(function (c) {
                var hay = [c.en, c.sw].concat(c.kw || []).join(' ').toLowerCase();
                if (hay.indexOf(lower) !== -1 && matches.length < 4) {
                    matches.push({ type: 'CATEGORY', name: catName(c), kind: kind, catId: c.id });
                }
            });
        });
        return matches;
    }

    function renderSuggestions(items, localCats) {
        var box = $('suggestions');
        var groups = { PRODUCT: [], SERVICE: [], BUSINESS: [], CATEGORY: [] };
        items.forEach(function (it) {
            var k = String(it.type || 'PRODUCT').toUpperCase();
            if (k === 'SHOP') k = 'BUSINESS';
            if (!groups[k]) groups[k] = [];
            groups[k].push(it);
        });
        if (!groups.CATEGORY.length && localCats && localCats.length) groups.CATEGORY = localCats;

        var order = [
            ['PRODUCT', t('groupProducts')],
            ['SERVICE', t('groupServices')],
            ['BUSINESS', t('groupShops')],
            ['CATEGORY', t('groupCategories')]
        ];
        var html = '';
        order.forEach(function (pair) {
            var list = groups[pair[0]];
            if (!list || !list.length) return;
            html += '<div class="suggest-group-head">' + esc(pair[1]) + '</div>';
            var maxItems = pair[0] === 'CATEGORY' ? 15 : 4;
            list.slice(0, maxItems).forEach(function (it) {
                var text = it.name || it.text || '';
                var meta = '';
                if (pair[0] === 'PRODUCT' || pair[0] === 'SERVICE') {
                    meta = it.price ? 'TSh ' + fmtMoney(it.price) : (it.businessName || '');
                } else if (pair[0] === 'BUSINESS') {
                    meta = it.businessName || '';
                }
                var bizId = it.businessId != null ? String(it.businessId) : '';
                var catSpec = it.catId ? (it.kind + ':' + it.catId) : (pair[0] === 'CATEGORY' && it.businessName ? it.businessName : '');
                html += '<div class="suggestion-item" data-text="' + esc(text) + '" data-biz="' + esc(bizId) + '" data-cat-spec="' + esc(catSpec) + '">' +
                    '<span>' + esc(text) + '</span>' +
                    (meta ? '<span class="suggestion-type">' + esc(meta) + '</span>' : '') +
                    '</div>';
            });
        });

        if (!html) { box.style.display = 'none'; return; }
        box.innerHTML = html;
        box.style.display = 'block';
        Array.prototype.forEach.call(box.querySelectorAll('.suggestion-item'), function (child) {
            child.onclick = function () {
                var catSpec = child.getAttribute('data-cat-spec');
                if (catSpec) {
                    var parts = catSpec.split(':');
                    var kindToken = parts[0].toLowerCase();
                    var kindRaw = kindToken.indexOf('service') !== -1 ? 'services' : (kindToken.indexOf('public') !== -1 ? 'public' : 'products');
                    var catIdOrNum = parts[1] || '';
                    var lvl = parts[2] ? Number(parts[2]) : 1;
                    $('suggestions').style.display = 'none';
                    if (lvl > 1) {
                        var textQ = child.getAttribute('data-text');
                        $('search-input').value = textQ;
                        runSearch(textQ, null);
                        return;
                    }
                    state.kind = kindRaw;
                    state.context = { type: 'all' };
                    ensureRoots(kindRaw).then(function () {
                        var resolved = (CATS[kindRaw] || []).filter(function (c) {
                            return String(c.dbId) === String(catIdOrNum) || c.id === catIdOrNum;
                        })[0];
                        selectCategory(resolved ? resolved.id : catIdOrNum);
                    });
                    return;
                }
                var text = child.getAttribute('data-text');
                var bizId = child.getAttribute('data-biz');
                $('search-input').value = text;
                runSearch(text, bizId || null);
            };
        });
    }

    function bindDom() {
        bound = true;
        Array.prototype.forEach.call(document.querySelectorAll('.lang-toggle button'), function (b) {
            b.addEventListener('click', function () { state.lang = b.getAttribute('data-lang'); applyLang(); });
        });
        $('nav-products').addEventListener('click', function () { openKind('products'); });
        $('nav-services').addEventListener('click', function () { openKind('services'); });
        if ($('nav-public')) $('nav-public').addEventListener('click', function () { openKind('public'); });
        $('nav-promotions').addEventListener('click', function () { cfg.onPromotions(); });
        $('nav-jobs').addEventListener('click', function () { cfg.onJobs(); });
        $('nav-earn').addEventListener('click', function () { cfg.onEarn(); });
        $('sidebar-auth-btn').addEventListener('click', function () { cfg.onAuth(); });
        $('results-back').addEventListener('click', goHome);

        $('tab-explore').addEventListener('click', function () {
            if (isMobile()) setSheet(sheet.name === 'peek' ? 'half' : 'peek');
        });
        $('tab-deals').addEventListener('click', function () { cfg.onPromotions(); });
        $('tab-jobs').addEventListener('click', function () { cfg.onJobs(); });
        $('tab-earn').addEventListener('click', function () { cfg.onEarn(); });
        $('account-btn').addEventListener('click', function () { cfg.onAuth(); });
        Array.prototype.forEach.call(document.querySelectorAll('#kind-seg button'), function (b) {
            b.addEventListener('click', function () { openKind(b.getAttribute('data-kind'), true); });
        });

        $('cat-grid').addEventListener('click', function (e) {
            var tile = e.target.closest('.cat-tile');
            if (tile) selectCategory(tile.getAttribute('data-cat'));
        });
        var subStrip = $('subcat-pills');
        if (subStrip) {
            subStrip.addEventListener('click', function (e) {
                var pill = e.target.closest('.subcat-pill');
                if (pill) selectSubcategory(pill.getAttribute('data-sub'));
            });
        }
        var subtypeStrip = $('subtype-pills');
        if (subtypeStrip) {
            subtypeStrip.addEventListener('click', function (e) {
                var pill = e.target.closest('.subcat-pill');
                if (pill) selectSubtype(pill.getAttribute('data-subtype'));
            });
        }
        $('reset-chip').addEventListener('click', resetAll);

        $('results-list').addEventListener('click', function (e) {
            var exp = e.target.closest('[data-expand]');
            if (exp) {
                e.stopPropagation();
                expandRadius(exp.getAttribute('data-expand'));
                return;
            }
            var act = e.target.closest('[data-act]');
            if (act) {
                e.stopPropagation(); e.preventDefault();
                var a = act.getAttribute('data-act');
                var id = act.getAttribute('data-id');
                if (a === 'retry') { load(); return; }
                if (a === 'reset') { resetAll(); return; }
                if (a === 'load-more') { load(false, (state.page || 0) + 1, true); return; }
                var biz = state.filteredListings.filter(function (x) { return String(x.id) === id; })[0];
                if (!biz) return;
                if (a === 'wa') {
                    launchWhatsAppForBiz(biz);
                } else if (a === 'call') {
                    launchCallForBiz(biz);
                } else if (a === 'nav') {
                    openNav(biz.latitude, biz.longitude, biz.name, biz.address || biz.city);
                } else if (a === 'view') {
                    cfg.onViewShop(Number(biz.id));
                }
                return;
            }
            var card = e.target.closest('.biz-card');
            if (card) focusBusiness(Number(card.getAttribute('data-id')));
        });

        var svcPill = $('map-services-pill');
        if (svcPill) {
            svcPill.addEventListener('click', function (e) {
                e.stopPropagation();
                state.radiusKm = null;
                state.userExplicitDistance = false;
                state.filters.distance = '';
                state.activeTab = 'all';
                renderChrome();
                load(true);
                setTimeout(function () { if (typeof window.mtanavFitBounds === 'function') window.mtanavFitBounds(); }, 180);
            });
        }

        var regSwitcher = $('region-switcher');
        if (regSwitcher) {
            regSwitcher.addEventListener('change', function () {
                selectRegion(regSwitcher.value);
            });
        }
        var filterRegionEl = $('filter-region');
        if (filterRegionEl) {
            filterRegionEl.addEventListener('change', function () {
                populateDistrictOptions(filterRegionEl.value);
            });
        }
        var expandBarEl = $('radius-expand-bar');
        if (expandBarEl) {
            expandBarEl.addEventListener('click', function (e) {
                var exp = e.target.closest('[data-expand]');
                if (exp) {
                    e.stopPropagation();
                    expandRadius(exp.getAttribute('data-expand'));
                }
            });
        }

        $('filter-btn').addEventListener('click', openFilter);
        var mobileFilterBtn = $('filter-btn-mobile');
        if (mobileFilterBtn) mobileFilterBtn.addEventListener('click', openFilter);
        $('filter-close').addEventListener('click', closeFilter);
        $('filter-overlay').addEventListener('click', function (e) { if (e.target === $('filter-overlay')) closeFilter(); });
        document.addEventListener('keydown', function (e) { if (e.key === 'Escape') closeFilter(); });
        $('btn-apply-filters').addEventListener('click', function () {
            var prevRegion = state.filters.region;
            readFilterForm(); closeFilter();
            if (state.filters.region !== prevRegion) {
                state.radiusKm = null;
                var meta = findRegionMeta(state.filters.region);
                if (typeof window.mtanavMoveCamera === 'function') {
                    if (meta) window.mtanavMoveCamera(meta.lat, meta.lng, meta.zoom);
                    else window.mtanavMoveCamera(ALL_TZ_CENTER.lat, ALL_TZ_CENTER.lng, ALL_TZ_CENTER.zoom);
                }
            }
            if (state.filters.distance && state.userLat == null) requestLocation(function () { load(); });
            state.view = 'results';
            renderChrome();
            load(!state.userExplicitDistance && state.filters.region === prevRegion);
            if (isMobile()) setSheet('half');
        });
        $('btn-clear-filters').addEventListener('click', function () {
            state.filters = clone(DEFAULT_FILTERS);
            state.userExplicitDistance = false;
            writeFilterForm(); renderChrome(); load(true);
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
                    status.textContent = state.userLat.toFixed(4) + ', ' + state.userLng.toFixed(4);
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

    function init(opts) {
        opts = opts || {};
        mapRef = opts.map || mapRef;
        if (opts.apiBase) cfg.apiBase = opts.apiBase;
        cfg.onAuth = opts.onAuth || noop;
        cfg.onPromotions = opts.onPromotions || noop;
        cfg.onJobs = opts.onJobs || noop;
        cfg.onEarn = opts.onEarn || noop;
        cfg.onViewShop = opts.onViewShop || noop;
        cfg.onLangChange = opts.onLangChange || noop;
        if (opts.authState) state.authState = opts.authState;

        if (!bound) {
            try {
                var saved = localStorage.getItem('mtanav_lang');
                if (saved === 'en' || saved === 'sw') state.lang = saved;
            } catch (e) {}
            bindDom();
            state.view = isMobile() ? 'results' : 'home';
            state.activeTab = 'all';
            applyLang();
            requestLocation();
        } else if ((opts.lang === 'en' || opts.lang === 'sw') && opts.lang !== state.lang) {
            state.lang = opts.lang;
            applyLang();
        }
        if (opts.focusBusinessId != null) {
            state.filters = clone(DEFAULT_FILTERS);
            state.radiusKm = null;
            state.userExplicitDistance = false;
            state.activeTab = 'all';
            state.context = { type: 'all' };
            state.pendingFocusId = opts.focusBusinessId;
        }
        renderChrome();
        load(opts.focusBusinessId == null);
        setTimeout(updateSheetLayout, 0);
    }

    function setLang(lang) {
        if (lang !== 'en' && lang !== 'sw') return;
        if (state.lang === lang) return;
        state.lang = lang;
        applyLang(true);
    }

    function focusBusinessOnMap(id) {
        if (id == null) return;
        state.filters = clone(DEFAULT_FILTERS);
        state.radiusKm = null;
        state.userExplicitDistance = false;
        state.activeTab = 'all';
        state.context = { type: 'all' };
        state.pendingFocusId = id;
        var existing = state.rawListings.filter(function (x) { return String(x.id) === String(id); })[0];
        if (existing) {
            syncListingsAndMap(false);
        } else {
            load(false);
        }
    }

    function setAuthState(nextState) { state.authState = nextState || 'guest'; renderChrome(); }
    function onMarkerClick() { if (isMobile()) setSheet('peek'); }

    window.MtanavUI = {
        init: init,
        setAuthState: setAuthState,
        setLang: setLang,
        focusBusinessOnMap: focusBusinessOnMap,
        buildInfoHtml: buildInfoHtml,
        wirePopup: wirePopup,
        onMarkerClick: onMarkerClick,
        buildPinUrl: buildPinUrl,
        buildUserLocationUrl: buildUserLocationUrl,
        resolvePinKind: resolvePinKind,
        setSelectedBusiness: setSelectedBusiness,
        updateNearbyServicesPill: updateNearbyServicesPill
    };
})();
