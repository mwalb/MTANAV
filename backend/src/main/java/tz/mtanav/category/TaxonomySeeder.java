package tz.mtanav.category;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaxonomySeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    private record SubtypeNode(String nameEn, String nameSw, String keywords) {}
    private record TypeNode(String nameEn, String nameSw, String keywords, List<SubtypeNode> subtypes) {}
    private record MajorNode(String entityType, String nameEn, String nameSw, String keywords, List<TypeNode> types) {}

    @Override
    @Transactional
    public void run(String... args) {
        long existingCount = categoryRepository.count();
        if (existingCount > 0) {
            log.info("Taxonomy already seeded ({} categories present).", existingCount);
            return;
        }

        log.info("Seeding complete Tanzania taxonomy (12 PRODUCT, 17 SERVICE)...");

        List<MajorNode> tree = buildTaxonomyTree();

        // Batch 1: Save all Level 1 major categories
        List<Category> level1Entities = new ArrayList<>(tree.size());
        for (MajorNode m : tree) {
            level1Entities.add(Category.builder()
                    .parentId(null)
                    .entityType(m.entityType())
                    .level(1)
                    .nameEn(trim120(m.nameEn()))
                    .nameSw(trim120(m.nameSw()))
                    .searchKeywords(m.keywords())
                    .build());
        }
        List<Category> savedLevel1 = categoryRepository.saveAll(level1Entities);

        // Batch 2: Save all Level 2 types referencing saved Level 1 IDs
        List<Category> level2Entities = new ArrayList<>();
        List<TypeNode> level2Nodes = new ArrayList<>();
        for (int i = 0; i < tree.size(); i++) {
            MajorNode major = tree.get(i);
            Long parentId = savedLevel1.get(i).getId();
            for (TypeNode type : major.types()) {
                level2Entities.add(Category.builder()
                        .parentId(parentId)
                        .entityType(major.entityType())
                        .level(2)
                        .nameEn(trim120(type.nameEn()))
                        .nameSw(trim120(type.nameSw()))
                        .searchKeywords(type.keywords())
                        .build());
                level2Nodes.add(type);
            }
        }
        List<Category> savedLevel2 = categoryRepository.saveAll(level2Entities);

        // Batch 3: Save all Level 3 subtypes referencing saved Level 2 IDs
        List<Category> level3Entities = new ArrayList<>();
        for (int i = 0; i < level2Nodes.size(); i++) {
            TypeNode type = level2Nodes.get(i);
            Category savedType = savedLevel2.get(i);
            Long parentId = savedType.getId();
            String entityType = savedType.getEntityType();
            for (SubtypeNode sub : type.subtypes()) {
                level3Entities.add(Category.builder()
                        .parentId(parentId)
                        .entityType(entityType)
                        .level(3)
                        .nameEn(trim120(sub.nameEn()))
                        .nameSw(trim120(sub.nameSw()))
                        .searchKeywords(sub.keywords())
                        .build());
            }
        }
        categoryRepository.saveAll(level3Entities);

        log.info("Tanzania taxonomy seeded: {} Level-1, {} Level-2, {} Level-3 (total {}).",
                savedLevel1.size(), savedLevel2.size(), level3Entities.size(),
                savedLevel1.size() + savedLevel2.size() + level3Entities.size());
    }

    private static String trim120(String value) {
        if (value == null) return "";
        return value.length() <= 120 ? value : value.substring(0, 120);
    }

    private static SubtypeNode s(String en, String sw, String kw) {
        return new SubtypeNode(en, sw, kw);
    }

    private static TypeNode t(String en, String sw, String kw, List<SubtypeNode> subs) {
        return new TypeNode(en, sw, kw, subs);
    }

    private static MajorNode product(String en, String sw, String kw, List<TypeNode> types) {
        return new MajorNode("PRODUCT", en, sw, kw, types);
    }

    private static MajorNode service(String en, String sw, String kw, List<TypeNode> types) {
        return new MajorNode("SERVICE", en, sw, kw, types);
    }

    private static MajorNode pub(String en, String sw, String kw, List<TypeNode> types) {
        return new MajorNode("PUBLIC", en, sw, kw, types);
    }

    private List<MajorNode> buildTaxonomyTree() {
        List<MajorNode> list = new ArrayList<>();

        // ============================================================
        // A. PRODUCTS (12 Major Categories)
        // ============================================================

        // 1. Phones, Tablets & Accessories
        list.add(product(
                "Phones, Tablets & Accessories", "Simu na Vifaa Vyake",
                "phone, phones, simu, smartphone, tablet, tableti, accessories, vifaa vya simu, mobile, iphone, samsung, tecno, infinix",
                List.of(
                        t("Mobile Phones", "Simu za Mkononi",
                                "mobile phone, simu, smartphone, feature phone, viswaswadu, kabambe, kitochi, refurbished",
                                List.of(
                                        s("Smartphones (Android, iPhone)", "Simu Janja (Android, iPhone)",
                                                "smartphone, simu janja, android, iphone, samsung, tecno, infinix, redmi, xiaomi, oppo, pixel"),
                                        s("Feature Phones (Viswaswadu)", "Simu za Kawaida (Viswaswadu)",
                                                "feature phone, viswaswadu, kitochi, kabambe, nokia, itel, button phone"),
                                        s("Refurbished / Clean Used (Used Dubai/UK)", "Simu Mtumba / Used (Dubai/UK)",
                                                "refurbished, clean used, used dubai, used uk, mtumba, ex-uk, ex-dubai, second hand phone")
                                )),
                        t("Tablets & Smartwatches", "Tableti na Saa Janja",
                                "tablet, tableti, ipad, smartwatch, saa janja, fitness band",
                                List.of(
                                        s("iPads", "iPad", "ipad, apple tablet, ipad pro, ipad air"),
                                        s("Android Tablets", "Tableti za Android", "android tablet, samsung tab, lenovo tab, tableti"),
                                        s("Kids Tablets", "Tableti za Watoto", "kids tablet, tableti ya watoto, educational tablet"),
                                        s("Smartwatches", "Saa Janja", "smartwatch, saa janja, apple watch, galaxy watch, watch"),
                                        s("Fitness Bands", "Mikanda ya Mazoezi", "fitness band, smart band, mi band, tracker, saa ya mazoezi")
                                )),
                        t("Accessories", "Vifaa vya Simu",
                                "accessories, vifaa vya simu, charger, chaja, cable, power bank, earphone, case, screen protector",
                                List.of(
                                        s("Chargers & Fast Adapters", "Chaja na Adapta", "charger, chaja, fast charger, adapter, type-c charger"),
                                        s("USB-C / Lightning Cables", "Waya wa USB-C / Lightning", "usb-c, lightning cable, waya wa chaja, data cable, micro usb"),
                                        s("Power Banks", "Power Bank", "power bank, powerbank, portable charger, betri ya ziada"),
                                        s("Earphones & AirPods", "Earphones na AirPods", "earphones, airpods, earbuds, headphones, hedifoni, bluetooth earpiece"),
                                        s("Phone Cases & Covers", "Kava za Simu", "phone case, cover, kava, silicone case, back cover"),
                                        s("Screen Protectors", "Kioo cha Simu (Protector)", "screen protector, tempered glass, kioo cha simu, privacy glass"),
                                        s("Ring Lights", "Ring Light", "ring light, selfie light, tripod, taa ya video"),
                                        s("Phone Holders", "Vishikio vya Simu", "phone holder, car mount, kishikio cha simu, phone stand")
                                ))
                )));

        // 2. Electronics & Computers
        list.add(product(
                "Electronics & Computers", "Elektroniki na Kompyuta",
                "electronics, elektroniki, computer, kompyuta, laptop, tv, solar, sola, audio, gaming, decoder",
                List.of(
                        t("Computers", "Kompyuta",
                                "computer, kompyuta, laptop, desktop, monitor, printer, ssd, flash disk, router, mifi",
                                List.of(
                                        s("Laptops (New, Used/Refurbished)", "Laptop (Mpya na Used)",
                                                "laptop, notebook, hp, dell, lenovo, macbook, used laptop, refurbished laptop, kompyuta"),
                                        s("Desktops", "Desktop", "desktop, pc, cpu, all in one, kompyuta ya mezani"),
                                        s("Monitors", "Skrini / Monitor", "monitor, skrini, display, pc screen"),
                                        s("Printers & Scanners", "Printa na Skana", "printer, printa, scanner, skana, epson, hp printer, canon"),
                                        s("Keyboards & Mice", "Kibodi na Kipanya (Mouse)", "keyboard, kibodi, mouse, wireless mouse, webcam"),
                                        s("External Hard Drives & SSDs", "Hard Disk na SSD", "external hard drive, hdd, ssd, nvme, storage"),
                                        s("Flash Disks", "Flash Disk", "flash disk, usb drive, memory card, sd card"),
                                        s("Routers & MiFi", "Ruta na MiFi", "router, mifi, wifi, modem, starlink, 4g router, 5g router")
                                )),
                        t("TV, Audio & Gaming", "TV, Sauti na Gemu",
                                "tv, smart tv, decoder, azam, dstv, startimes, subwoofer, speaker, playstation, xbox, projector",
                                List.of(
                                        s("Smart TVs", "Smart TV", "smart tv, television, led tv, oled, hisense, samsung, lg, tcl, tv ya ukutani"),
                                        s("Decoders (Azam, DStv, StarTimes)", "Ving'amuzi (Azam, DStv, StarTimes)",
                                                "decoder, king'amuzi, azam, dstv, startimes, zuku, dish"),
                                        s("Subwoofers & Home Theatres", "Subwoofer na Home Theatre",
                                                "subwoofer, home theatre, soundbar, spika, music system"),
                                        s("Bluetooth Speakers", "Spika za Bluetooth", "bluetooth speaker, spika, jbl, portable speaker"),
                                        s("PlayStation / Xbox Consoles", "PlayStation / Xbox",
                                                "playstation, ps5, ps4, xbox, gaming console, gemu, controller"),
                                        s("Projectors", "Projekta", "projector, projekta, mini projector, presentation screen")
                                )),
                        t("Power & Solar", "Umeme na Sola",
                                "power, umeme, solar, sola, inverter, generator, stabilizer, fridge guard, extension, ups",
                                List.of(
                                        s("Solar Panels", "Paneli za Sola", "solar panel, paneli za sola, sola, photovoltaic"),
                                        s("Solar Batteries", "Betri za Sola", "solar battery, betri ya sola, lithium battery, deep cycle"),
                                        s("Inverters", "Inverter", "inverter, hybrid inverter, solar inverter, power converter"),
                                        s("Generators", "Jenereta", "generator, jenereta, petrol generator, diesel generator"),
                                        s("Voltage Stabilizers (Fridge Guard / TV Guard)", "Stabilizer (Fridge/TV Guard)",
                                                "voltage stabilizer, fridge guard, tv guard, surge protector, avs"),
                                        s("Extension Cables", "Extension Cable", "extension cable, socket extension, power strip, waya"),
                                        s("UPS Backups", "UPS Backup", "ups, power backup, computer backup, apc")
                                ))
                )));

        // 3. Fashion, Clothing & Footwear
        list.add(product(
                "Fashion, Clothing & Footwear", "Mavazi na Viatu",
                "fashion, mavazi, clothing, nguo, footwear, viatu, vitenge, khanga, mitumba, raba, bags, mikoba",
                List.of(
                        t("Local & Traditional Wear", "Mavazi ya Asili",
                                "vitenge, kitenge, khanga, kanga, batiki, kanzu, kofia, baibui, hijab, maasai shuka, suit",
                                List.of(
                                        s("Vitenge", "Vitenge", "vitenge, kitenge, wax print, java print, hollandais, kitambaa"),
                                        s("Khanga", "Khanga", "khanga, kanga, leso, traditional cloth"),
                                        s("Batiki", "Batiki", "batiki, batik, tie dye, handmade fabric"),
                                        s("Kanzu & Kofia", "Kanzu na Kofia", "kanzu, kofia, islamic wear, baraghashia"),
                                        s("Baibui & Hijab", "Baibui na Hijab", "baibui, hijab, abaya, mtandio, dera"),
                                        s("Maasai Shuka", "Shuka ya Kimaasai", "maasai shuka, shuka, cultural wrap, kikoi"),
                                        s("Custom Tailored Suits", "Suti za Kushona", "custom suit, suti, tailored suit, kaunda suit, blazer")
                                )),
                        t("Everyday & Mitumba", "Mavazi ya Kawaida na Mitumba",
                                "everyday wear, mitumba, mtumba, grade 1, shirts, dresses, jeans, kids clothes, uniforms, sare",
                                List.of(
                                        s("Men's Wear (Shirts, Trousers, Jeans, T-shirts)", "Nguo za Kiume",
                                                "mens wear, nguo za kiume, shirt, shati, trouser, suruali, jeans, t-shirt, tisheti"),
                                        s("Women's Wear (Dresses, Skirts, Tops, Abayas)", "Nguo za Kike",
                                                "womens wear, nguo za kike, dress, gauni, skirt, sketi, top, blouse, abaya, dera"),
                                        s("Kids & Baby Clothes", "Nguo za Watoto", "kids clothes, baby clothes, nguo za watoto, romper"),
                                        s("School Uniforms", "Sare za Shule", "school uniform, sare za shule, uniform, sweater, socks"),
                                        s("Mitumba (Grade 1 / Special)", "Mitumba (Grade 1 / Special)",
                                                "mitumba, mtumba, second hand clothes, grade 1, bale, camera, special")
                                )),
                        t("Footwear", "Viatu",
                                "footwear, viatu, shoes, sneakers, raba, leather shoes, sandals, ndala, makobazi, heels, boots",
                                List.of(
                                        s("Sneakers / Raba", "Raba / Sneakers", "sneakers, raba, sports shoes, trainers, nike, adidas, jordan"),
                                        s("Official Leather Shoes", "Viatu vya Ngozi vya Ofisi", "leather shoes, viatu vya ngozi, official shoes, oxford, loafers"),
                                        s("Sandals & Open Shoes (Ndala / Makobazi)", "Ndala na Makobazi",
                                                "sandals, open shoes, ndala, makobazi, slides, flip flops, yebo"),
                                        s("Heels", "Viatu vya Kike / Visigino", "heels, visigino, wedges, pumps, party shoes"),
                                        s("Safety Boots", "Buti za Usalama", "safety boots, gumboots, work boots, buti za ujenzi"),
                                        s("School Shoes", "Viatu vya Shule", "school shoes, viatu vya shule, black leather school shoes")
                                )),
                        t("Bags & Accessories", "Mikoba na Mapambo",
                                "bags, mikoba, handbag, backpack, suitcase, watches, saa, belts, mikanda, wallets, sunglasses, caps",
                                List.of(
                                        s("Handbags", "Mikoba ya Kike", "handbag, pochi, mkoba, tote bag, shoulder bag"),
                                        s("Backpacks", "Mabegi ya Mgongoni", "backpack, begi, school bag, laptop bag"),
                                        s("Travel Suitcases", "Masanduku ya Safari", "suitcase, luggage, trolley bag, sanduku la safari"),
                                        s("Watches", "Saa", "watch, saa, wrist watch, analog watch, chronograph"),
                                        s("Belts", "Mikanda", "belt, mkanda, leather belt"),
                                        s("Wallets", "Pochi / Wallet", "wallet, pochi, card holder"),
                                        s("Sunglasses", "Miwani ya Jua", "sunglasses, miwani, shades, eyewear"),
                                        s("Caps", "Kofia", "cap, kofia, hat, bucket hat, baseball cap")
                                ))
                )));

        // 4. Food, Groceries & Local Produce
        list.add(product(
                "Food, Groceries & Local Produce", "Vyakula na Mazao",
                "food, chakula, groceries, vyakula, mazao, mchele, sembe, dona, maharage, sukari, mafuta, gesi, mkaa",
                List.of(
                        t("Grains & Staples", "Nafaka",
                                "grains, nafaka, mchele, rice, sembe, dona, ngano, maharage, mafuta, sukari, chumvi",
                                List.of(
                                        s("Rice (Mchele wa Mbeya/Kyela)", "Mchele wa Mbeya / Kyela",
                                                "rice, mchele, mchele wa mbeya, mchele wa kyela, supa, basmati, nafaka"),
                                        s("Maize Flour (Unga wa Sembe / Dona)", "Unga wa Sembe / Dona",
                                                "maize flour, unga wa sembe, sembe, dona, ugali, unga wa mahindi"),
                                        s("Wheat Flour (Ngano)", "Unga wa Ngano", "wheat flour, ngano, unga wa ngano, chapati, azam flour"),
                                        s("Beans (Maharage)", "Maharage", "beans, maharage, maharage ya njano, soya, kunde, choroko"),
                                        s("Cooking Oil (Mafuta ya Alizeti/Korie)", "Mafuta ya Kupikia",
                                                "cooking oil, mafuta ya alizeti, korie, sunflower oil, mafuta ya kupikia"),
                                        s("Sugar", "Sukari", "sugar, sukari, brown sugar, white sugar"),
                                        s("Salt", "Chumvi", "salt, chumvi, iodized salt")
                                )),
                        t("Fresh Market", "Sokoni",
                                "sokoni, fresh market, vegetables, mboga, nyanya, vitunguu, fruits, matunda, viazi, mihogo",
                                List.of(
                                        s("Vegetables (Nyanya, Vitunguu, Mboga za Majani)", "Mboga za Majani, Nyanya na Vitunguu",
                                                "vegetables, nyanya, vitunguu, mboga za majani, mchicha, sukuma wiki, hoho, karoti"),
                                        s("Fruits (Maembe, Ndizi, Parachichi)", "Matunda (Maembe, Ndizi, Parachichi)",
                                                "fruits, matunda, maembe, ndizi, parachichi, machungwa, nanasi, tikiti"),
                                        s("Potatoes (Viazi Mviringo/Vitamu)", "Viazi Mviringo / Vitamu",
                                                "potatoes, viazi, viazi mviringo, viazi vitamu, irish potatoes"),
                                        s("Cassava (Mihogo)", "Mihogo", "cassava, mihogo, muhogo, fresh cassava")
                                )),
                        t("Meat, Fish & Dairy", "Nyama, Samaki na Maziwa",
                                "meat, nyama, fish, samaki, dagaa, dairy, maziwa, beef, goat, kuku, mayai, yoghurt",
                                List.of(
                                        s("Beef (Nyama ya Ng'ombe)", "Nyama ya Ng'ombe", "beef, nyama ya ng'ombe, steak, nyama, butcher"),
                                        s("Goat (Mbuzi)", "Nyama ya Mbuzi", "goat, mbuzi, nyama ya mbuzi, mutton"),
                                        s("Local & Broiler Chicken (Kuku wa Kienyeji/Kisasa)", "Kuku wa Kienyeji / Kisasa",
                                                "chicken, kuku, kuku wa kienyeji, kuku wa kisasa, broiler, layers"),
                                        s("Eggs (Mayai ya Kienyeji/Kisasa)", "Mayai ya Kienyeji / Kisasa",
                                                "eggs, mayai, mayai ya kienyeji, mayai ya kisasa, tray ya mayai"),
                                        s("Fresh & Dried Fish (Samaki, Dagaa wa Mwanza/Kigoma)", "Samaki na Dagaa (Mwanza/Kigoma)",
                                                "fish, samaki, dagaa, dagaa wa mwanza, dagaa wa kigoma, sato, sangara, changu"),
                                        s("Fresh Milk (Maziwa Fresh)", "Maziwa Fresh", "milk, maziwa, maziwa fresh, mtindi, asas, tanga fresh"),
                                        s("Yoghurt", "Yoghurt / Mtindi", "yoghurt, yogurt, mtindi, dairy")
                                )),
                        t("Spices, Snacks & Drinks", "Viungo, Vitafunwa na Vinywaji",
                                "spices, viungo, zanzibar, asali, korosho, karanga, soda, maji, juice, mkate, mandazi",
                                List.of(
                                        s("Zanzibar Spices (Viungo vya Pilau/Chai)", "Viungo vya Zanzibar (Pilau/Chai)",
                                                "zanzibar spices, viungo, pilau masala, chai masala, mdalasini, iliki, karafuu"),
                                        s("Honey (Asali Mbichi)", "Asali Mbichi", "honey, asali, asali mbichi, natural honey"),
                                        s("Cashew Nuts (Korosho)", "Korosho", "cashew, korosho, mtwara cashew, roasted cashew"),
                                        s("Groundnuts (Karanga)", "Karanga", "groundnuts, karanga, peanuts, peanut butter"),
                                        s("Sodas", "Soda", "soda, coca cola, pepsi, fanta, sprite, azam cola, soft drinks"),
                                        s("Bottled Water", "Maji ya Chupa", "water, maji, bottled water, kilimanjaro, uhai, hill water"),
                                        s("Juices", "Juisi", "juice, juisi, azam embe, fresh juice, energy drink"),
                                        s("Bread & Mandazi", "Mikate na Mandazi", "bread, mkate, mandazi, chapati, bakery, vitafunwa")
                                )),
                        t("Cooking Energy", "Nishati ya Kupikia",
                                "cooking energy, nishati, gas cylinder, mtungi wa gesi, oryx, taifa gas, manjis, mihan, mkaa, mafuta ya taa",
                                List.of(
                                        s("Cooking Gas Cylinders (Oryx, Taifa Gas, Manjis, Mihan — 6kg / 15kg)", "Mitungi ya Gesi (6kg / 15kg)",
                                                "gas cylinder, mtungi wa gesi, gesi, oryx, taifa gas, manjis, mihan, total gas, 6kg, 15kg, refill"),
                                        s("Charcoal (Mkaa)", "Mkaa", "charcoal, mkaa, gunia la mkaa, firewood, kuni"),
                                        s("Briquettes (Mkaa Mbadala)", "Mkaa Mbadala", "briquettes, mkaa mbadala, eco charcoal"),
                                        s("Kerosene (Mafuta ya Taa)", "Mafuta ya Taa", "kerosene, mafuta ya taa, paraffin")
                                ))
                )));

        // 5. Home, Kitchen & Appliances
        list.add(product(
                "Home, Kitchen & Appliances", "Vifaa vya Nyumbani na Jikoni",
                "home, nyumbani, kitchen, jikoni, appliances, jokofu, fridge, cooker, sufuria, vijiko, magodoro, chandarua",
                List.of(
                        t("Large Appliances", "Vifaa Vikubwa vya Umeme",
                                "fridge, jokofu, freezer, cooker, jiko la gesi, washing machine, ac, air conditioner, dispenser",
                                List.of(
                                        s("Fridges & Freezers (Jokofu)", "Jokofu na Freezer",
                                                "fridge, freezer, jokofu, friji, deep freezer, refrigerator"),
                                        s("Gas & Electric Cookers (Majiko ya Gesi/Umeme)", "Majiko ya Gesi / Umeme",
                                                "gas cooker, electric cooker, jiko la gesi, jiko la umeme, oven, stove"),
                                        s("Washing Machines", "Mashine za Kufua", "washing machine, mashine ya kufua, dryer"),
                                        s("Air Conditioners (AC)", "Viyoyozi (AC)", "air conditioner, ac, kiyoyozi, split ac"),
                                        s("Water Dispensers", "Water Dispenser", "water dispenser, dispenser ya maji, hot cold water")
                                )),
                        t("Small Appliances", "Vifaa Vidogo vya Umeme",
                                "blender, rice cooker, kettle, microwave, iron, pasi, fan, feni, jiko janja, charcoal stove",
                                List.of(
                                        s("Blenders", "Blenda", "blender, blenda, juicer, mixer"),
                                        s("Rice Cookers", "Rice Cooker", "rice cooker, jiko la wali, pressure cooker"),
                                        s("Electric Kettles", "Birika za Umeme", "electric kettle, kettle, birika la umeme"),
                                        s("Microwaves", "Microwave", "microwave, maikrowevu, toaster"),
                                        s("Irons (Pasi)", "Pasi", "iron, pasi, steam iron, pasi ya umeme"),
                                        s("Fans (Feni)", "Feni", "fan, feni, stand fan, ceiling fan, table fan"),
                                        s("Charcoal Stoves (Majiko ya Mkaa / Jiko Janja)", "Majiko ya Mkaa / Jiko Janja",
                                                "charcoal stove, jiko la mkaa, jiko janja, jiko banifu")
                                )),
                        t("Kitchenware", "Vyombo",
                                "kitchenware, vyombo, sufuria, hotpots, plates, sahani, cups, vikombe, cutlery, vijiko, ndoo, beseni",
                                List.of(
                                        s("Sufuria & Hotpots", "Sufuria na Hotpot", "sufuria, hotpot, cooking pot, pan, frying pan, cookware"),
                                        s("Plates & Cups", "Sahani na Vikombe", "plates, sahani, cups, vikombe, glasses, mugs, dinner set"),
                                        s("Cutlery (Vijiko/Visu)", "Vijiko, Uma na Visu", "cutlery, spoon, kijiko, vijiko, fork, uma, knife, kisu, visu"),
                                        s("Flasks (Chupa za Chai)", "Chupa za Chai", "flask, chupa ya chai, thermos, insulated bottle"),
                                        s("Plastic Buckets & Basins (Ndoo/Beseni)", "Ndoo na Beseni",
                                                "plastic bucket, ndoo, basin, beseni, dustbin, container")
                                )),
                        t("Bedding & Decor", "Malazi na Mapambo",
                                "bedding, malazi, mattress, godoro, magodoro, mashuka, chandarua, pazia, carpet, wall clock",
                                List.of(
                                        s("Mattresses (Magodoro — Dodoma, QFL, Banco)", "Magodoro (Dodoma, QFL, Banco)",
                                                "mattress, godoro, magodoro, dodoma, qfl, banco, tanfoam, vitafoam"),
                                        s("Bed Sheets (Mashuka)", "Mashuka", "bed sheet, mashuka, shuka, duvet, blanket, pillow, mto"),
                                        s("Mosquito Nets (Chandarua)", "Chandarua", "mosquito net, chandarua, net, treated net"),
                                        s("Curtains (Pazia)", "Pazia", "curtain, pazia, mapazia, curtain rod"),
                                        s("Carpets & Rugs", "Mazulia", "carpet, zulia, rug, doormat, mkeka"),
                                        s("Wall Clocks", "Saa za Ukutani", "wall clock, saa ya ukutani, decor, mirror, kioo")
                                ))
                )));

        // 6. Furniture
        list.add(product(
                "Furniture", "Samani",
                "furniture, samani, sofa, makochi, bed, kitanda, vitanda, wardrobe, kabati, table, meza, chair, kiti",
                List.of(
                        t("Living Room", "Sebuleni",
                                "living room, sebuleni, sofa, makochi, coffee table, tv stand, showcase, bookshelf",
                                List.of(
                                        s("Sofa Sets (Makochi)", "Makochi / Sofa", "sofa, makochi, kochi, couch, l-shape sofa, recliner"),
                                        s("Coffee Tables", "Meza za Sebuleni", "coffee table, meza ya kati, side table, glass table"),
                                        s("TV Stands / Showcases", "Stendi ya TV / Showcase", "tv stand, showcase, cabinet, stendi ya tv"),
                                        s("Bookshelves", "Rafu za Vitabu", "bookshelf, rafu, shelf, display rack")
                                )),
                        t("Bedroom", "Chumbani",
                                "bedroom, chumbani, bed, kitanda, vitanda, wardrobe, kabati la nguo, dressing table",
                                List.of(
                                        s("Wooden & Metal Beds (Vitanda)", "Vitanda vya Mbao na Chuma",
                                                "bed, kitanda, vitanda, 5x6, 6x6, wooden bed, metal bed, bunk bed"),
                                        s("Wardrobes (Makabati ya Nguo)", "Makabati ya Nguo", "wardrobe, kabati la nguo, closet, sliding wardrobe"),
                                        s("Dressing Tables", "Meza za Kujipamba (Dressing Table)", "dressing table, vanity, kioo cha chumbani, nightstand")
                                )),
                        t("Dining & Office", "Meza na Ofisi",
                                "dining table, office desk, swivel chair, plastic chair, viti vya plastiki",
                                List.of(
                                        s("Dining Tables & Chairs", "Meza na Viti vya Kula", "dining table, dining chair, meza ya chakula, 6 seater"),
                                        s("Office Desks", "Meza za Ofisi", "office desk, executive desk, computer table, meza ya ofisi"),
                                        s("Swivel Chairs", "Viti vya Kuzunguka", "swivel chair, office chair, ergonomic chair, kiti cha ofisi"),
                                        s("Plastic Chairs & Tables (Viti vya Plastiki)", "Viti na Meza za Plastiki",
                                                "plastic chair, kiti cha plastiki, viti vya plastiki, plastic table, event chair")
                                ))
                )));

        // 7. Hardware, Building & Construction
        list.add(product(
                "Hardware, Building & Construction", "Vifaa vya Ujenzi",
                "hardware, building, construction, vifaa vya ujenzi, cement, saruji, nondo, mabati, matofali, vigae, rangi, simtank, pipes",
                List.of(
                        t("Heavy Materials", "Vifaa Vikubwa vya Ujenzi",
                                "cement, saruji, twiga, dangote, tanga, nondo, mabati, matofali, mchanga, kokoto, mbao",
                                List.of(
                                        s("Cement (Saruji — Twiga, Dangote, Tanga)", "Saruji (Twiga, Dangote, Tanga)",
                                                "cement, saruji, twiga, dangote, tanga, nyati, simba, 50kg"),
                                        s("Steel Rebars (Nondo)", "Nondo", "steel rebar, nondo, iron bar, 8mm, 10mm, 12mm, 16mm, binding wire"),
                                        s("Roofing Sheets (Mabati)", "Mabati", "roofing sheets, mabati, bati, alaf, msouth, migongo mipana, gauge 28, gauge 30"),
                                        s("Bricks & Blocks (Matofali)", "Matofali", "bricks, blocks, matofali, tofali, pavers, paving blocks"),
                                        s("Sand & Aggregates (Mchanga, Kokoto)", "Mchanga na Kokoto", "sand, mchanga, aggregates, kokoto, gravel, ballast, kifusi"),
                                        s("Timber (Mbao)", "Mbao", "timber, mbao, wood, plywood, marine board, milingoti")
                                )),
                        t("Finishing & Fittings", "Umaliziaji na Milango",
                                "tiles, vigae, paint, rangi, gypsum, aluminum, wooden doors, padlock, kufuli, gates",
                                List.of(
                                        s("Floor & Wall Tiles (Vigae)", "Vigae vya Sakafu na Ukuta", "tiles, vigae, floor tiles, wall tiles, porcelain, ceramic, grout"),
                                        s("Paints (Rangi)", "Rangi", "paint, rangi, emulsion, silk, weatherguard, primer, putty, brush, roller"),
                                        s("Gypsum Boards", "Gypsum Board", "gypsum, gypsum board, ceiling board, cornice, channels"),
                                        s("Aluminum Windows & Doors", "Madirisha na Milango ya Aluminiamu",
                                                "aluminum window, aluminum door, aluminiamu, sliding window, glass door"),
                                        s("Wooden Doors", "Milango ya Mbao", "wooden door, mlango wa mbao, flush door, mninga, mkongo"),
                                        s("Padlocks & Locks (Kufuli)", "Kufuli na Vitasa", "padlock, kufuli, door lock, kitasa, hinges, bawaba"),
                                        s("Iron Gates & Grills", "Mageti na Grili", "iron gate, geti, grill, security door, fence wire")
                                )),
                        t("Plumbing & Electrical", "Mabomba na Umeme",
                                "plumbing, mabomba, pvc, ppr, water tank, simtank, tap, shower, toilet, sink, wire, switch, socket, bulb",
                                List.of(
                                        s("PVC/PPR Pipes", "Mabomba ya PVC / PPR", "pvc pipe, ppr pipe, bomba, pipes, elbow, valve, fitting"),
                                        s("Water Tanks (Simtank)", "Matanki ya Maji (Simtank)", "water tank, simtank, tanki la maji, pollytank, 1000l, 5000l"),
                                        s("Taps & Showers", "Bomba za Maji na Shower", "tap, koki, faucet, shower, showerhead, mixer"),
                                        s("Toilets & Sinks", "Vyoo na Masinki", "toilet, choo, wc, sink, basin, sinki, wash basin, flushing cistern"),
                                        s("Electrical Wires", "Waya za Umeme", "electrical wire, waya wa umeme, cable, conduit, trunking"),
                                        s("Switches", "Swichi", "switch, swichi, breaker, mcb, distribution board, main switch"),
                                        s("Sockets", "Soketi", "socket, soketi, plug, wall socket, double socket"),
                                        s("Bulbs & LED Lights", "Balbu na Taa za LED", "bulb, balbu, led light, taa, spotlight, tube light, solar flood light")
                                )),
                        t("Tools & Machinery", "Zana na Mashine",
                                "tools, zana, hammer, nyundo, drill, welding machine, wheelbarrow, toroli, ladder, safety gear",
                                List.of(
                                        s("Hammers", "Nyundo", "hammer, nyundo, chisel, pliers, screwdriver, spanner"),
                                        s("Drills", "Drili", "drill, drili, angle grinder, jigsaw, power tool"),
                                        s("Welding Machines", "Mashine za Kuchomelea", "welding machine, mashine ya kuchomelea, electrodes, welding rod"),
                                        s("Wheelbarrows (Toroli)", "Toroli", "wheelbarrow, toroli, spade, jembe, shovel, chepe"),
                                        s("Ladders", "Ngazi", "ladder, ngazi, aluminum ladder, scaffolding"),
                                        s("Safety Gear", "Vifaa vya Usalama", "safety gear, helmet, gloves, reflective vest, goggles, safety harness")
                                ))
                )));

        // 8. Health, Pharmacy & Beauty
        list.add(product(
                "Health, Pharmacy & Beauty", "Afya, Dawa na Urembo",
                "health, afya, pharmacy, duka la dawa, dawa, beauty, urembo, vipodozi, cosmetics, herbal, rasta, mawigi, pampers",
                List.of(
                        t("Pharmacy", "Duka la Dawa",
                                "pharmacy, duka la dawa, medicine, dawa, first aid, vitamins, bp monitor, masks, gloves",
                                List.of(
                                        s("Over-the-Counter Medicine", "Dawa za Kawaida (OTC)",
                                                "otc medicine, dawa, paracetamol, panadol, cough syrup, allergy, antacid, duka la dawa"),
                                        s("First Aid Kits", "Sanduku la Huduma ya Kwanza", "first aid, huduma ya kwanza, bandage, plaster, antiseptic, spirit"),
                                        s("Vitamins & Supplements", "Vitamini na Virutubisho", "vitamins, supplements, vitamini, multivitamin, zinc, omega 3"),
                                        s("Blood Pressure / Glucose Monitors", "Vipimo vya Presha na Sukari",
                                                "blood pressure monitor, glucose monitor, kipimo cha presha, kipimo cha sukari, thermometer"),
                                        s("Medical Masks & Gloves", "Barakoa na Glovu", "mask, barakoa, surgical gloves, glovu, sanitizer")
                                )),
                        t("Local & Natural Remedies", "Dawa za Asili",
                                "herbal, dawa za asili, natural remedies, black seed oil, moringa, shea butter, aloe vera",
                                List.of(
                                        s("Herbal Products (Dawa za Asili)", "Dawa za Asili / Miti Shamba", "herbal, dawa za asili, miti shamba, natural medicine"),
                                        s("Black Seed Oil", "Mafuta ya Habat Soda", "black seed oil, habat soda, nigella sativa"),
                                        s("Moringa", "Mlonge (Moringa)", "moringa, mlonge, moringa powder"),
                                        s("Raw Shea Butter", "Shea Butter Asilia", "shea butter, mafuta ya shea, natural butter"),
                                        s("Aloe Vera Products", "Bidhaa za Aloe Vera", "aloe vera, mshubiri, aloe gel")
                                )),
                        t("Beauty & Cosmetics", "Vipodozi",
                                "beauty, vipodozi, cosmetics, lotion, perfume, makeup, hair oil, rasta, mawigi, soap, pampers, diapers",
                                List.of(
                                        s("Lotions & Creams", "Lotion na Krimu", "lotion, cream, losheni, moisturizer, body butter, vaseline"),
                                        s("Perfumes & Body Sprays", "Manukato na Body Spray", "perfume, manukato, body spray, deodorant, cologne, oud"),
                                        s("Makeup", "Vipodozi vya Uso (Makeup)", "makeup, foundation, lipstick, powder, eyeliner, mascara"),
                                        s("Hair Oils", "Mafuta ya Nywele", "hair oil, mafuta ya nywele, castor oil, coconut oil, gel, shampoo"),
                                        s("Braids & Wigs (Rasta / Mawigi)", "Rasta na Mawigi", "braids, rasta, wigs, mawigi, weave, nywele za kusuka, darling"),
                                        s("Soaps & Shower Gels", "Sabuni na Shower Gel", "soap, sabuni, shower gel, body wash, facial cleanser"),
                                        s("Baby Diapers (Pampers) & Wipes", "Pampers na Wipes za Watoto", "baby diapers, pampers, diapers, wipes, nepi, baby lotion")
                                ))
                )));

        // 9. Vehicles, Motorcycles & Auto Parts
        list.add(product(
                "Vehicles, Motorcycles & Auto Parts", "Magari, Pikipiki na Vipuri",
                "vehicles, magari, motorcycles, pikipiki, bodaboda, bajaji, auto parts, vipuri, spea, tyres, battery",
                List.of(
                        t("Vehicles", "Magari na Pikipiki",
                                "cars, magari, pickup, truck, motorcycle, pikipiki, bodaboda, boxer, tvs, sanlg, haojue, bajaji, bicycle",
                                List.of(
                                        s("Cars (Magari)", "Magari", "car, magari, gari, toyota, nissan, subaru, ist, vitz, harrier, sedan, suv"),
                                        s("Pickups & Trucks", "Pickup na Malori", "pickup, truck, lori, hilux, canter, kirikuu, fuso, lorry"),
                                        s("Motorcycles (Bodaboda — Boxer, TVS, Sanlg, Haojue)", "Pikipiki (Bodaboda)",
                                                "motorcycle, pikipiki, bodaboda, boxer, tvs, sanlg, haojue, honda, fekon"),
                                        s("Tricycles (Bajaji)", "Bajaji", "tricycle, bajaji, bajaj, tvs king, piaggio"),
                                        s("Bicycles (Baiskeli)", "Baiskeli", "bicycle, baiskeli, mountain bike, kids bike, phoenix")
                                )),
                        t("Spare Parts", "Vipuri",
                                "spare parts, vipuri, spea, tyres, tairi, battery, betri, oil, filter, brake pads, mirrors, headlights",
                                List.of(
                                        s("Car Tyres & Rims", "Tairi na Rimu za Magari", "tyre, tire, tairi, rim, rimu, alloy rim, bridgestone, dunlop"),
                                        s("Car Batteries", "Betri za Magari", "car battery, betri ya gari, chloride exide, amaron, mf battery"),
                                        s("Engine Oil & Filters", "Oili na Filta", "engine oil, oili, oil filter, air filter, fuel filter, coolant, castrol, total"),
                                        s("Brake Pads", "Brake Pads", "brake pad, breki, brake disc, clutch plate, shock absorber"),
                                        s("Side Mirrors", "Vioo vya Pembeni", "side mirror, kioo cha pembeni, wing mirror, wiper"),
                                        s("Headlights", "Taa za Magari", "headlight, taa ya gari, tail light, led headlight, bumper"),
                                        s("Bodaboda & Bajaj Spare Parts", "Vipuri vya Bodaboda na Bajaji",
                                                "bodaboda spares, bajaji spares, vipuri vya pikipiki, chain, sprocket, piston, tube"),
                                        s("Car Stereos & Dashcams", "Redio za Magari na Dashcam", "car stereo, android radio, dashcam, subwoofer ya gari, car alarm")
                                ))
                )));

        // 10. Agriculture, Livestock & Inputs
        list.add(product(
                "Agriculture, Livestock & Inputs", "Kilimo na Mifugo",
                "agriculture, kilimo, livestock, mifugo, pembejeo, mbegu, mbolea, dawa za mimea, vifaranga, chakula cha kuku",
                List.of(
                        t("Farm Inputs", "Pembejeo",
                                "farm inputs, pembejeo, seeds, mbegu, fertilizer, mbolea, pesticide, sprayer, water pump, irrigation, greenhouse",
                                List.of(
                                        s("Seeds (Mbegu)", "Mbegu", "seeds, mbegu, maize seeds, vegetable seeds, mbegu za mahindi, nyanya"),
                                        s("Fertilizers (Mbolea)", "Mbolea", "fertilizer, mbolea, dap, urea, can, npk, organic fertilizer"),
                                        s("Pesticides (Dawa za Mimea)", "Dawa za Mimea / Viuatilifu", "pesticide, herbicide, fungicide, dawa za mimea, viuatilifu"),
                                        s("Sprayers", "Pampu za Kunyunyizia", "sprayer, knapsack sprayer, pampu ya dawa, mist blower"),
                                        s("Water Pumps", "Pampu za Maji", "water pump, pampu ya maji, solar pump, petrol pump"),
                                        s("Irrigation Pipes", "Mabomba ya Umwagiliaji", "irrigation pipe, drip kit, umwagiliaji, sprinkler"),
                                        s("Greenhouses", "Greenhouse / Vitalu", "greenhouse, kitalu, shade net, UV polythene")
                                )),
                        t("Livestock & Feeds", "Mifugo na Chakula",
                                "livestock, mifugo, vifaranga, day old chicks, chakula cha kuku, ng'ombe, veterinary, incubator, fingerlings",
                                List.of(
                                        s("Day-Old Chicks (Vifaranga)", "Vifaranga", "chicks, vifaranga, day-old chicks, kuku wa kienyeji, sasso, broiler chicks"),
                                        s("Chicken/Cattle/Pig Feeds (Chakula cha Kuku/Ng'ombe)", "Chakula cha Mifugo",
                                                "animal feed, chakula cha kuku, chakula cha ng'ombe, chakula cha nguruwe, pumba, starter, grower, layers mash"),
                                        s("Veterinary Medicine (Dawa za Mifugo)", "Dawa za Mifugo", "veterinary, dawa za mifugo, vaccine, chanjo, dewormer, acaricide"),
                                        s("Incubators", "Mashine za Kutotolesha (Incubator)", "incubator, mashine ya kutotolesha, egg tray, brooder"),
                                        s("Fish Fingerlings", "Vifaranga vya Samaki", "fingerlings, vifaranga vya samaki, tilapia, kambale, fish feed, ufugaji samaki")
                                ))
                )));

        // 11. Stationery, Books & Office
        list.add(product(
                "Stationery, Books & Office", "Vifaa vya Ofisi na Shule",
                "stationery, vifaa vya ofisi, vifaa vya shule, books, vitabu, madaftari, pens, ream paper, toner, packaging",
                List.of(
                        t("School Supplies", "Vifaa vya Shule",
                                "school supplies, vifaa vya shule, exercise books, madaftari, textbooks, vitabu, pens, kalamu, ream",
                                List.of(
                                        s("Exercise Books (Madaftari)", "Madaftari", "exercise book, daftari, madaftari, counter book, graph book"),
                                        s("Textbooks", "Vitabu vya Kiada", "textbook, vitabu, novel, dictionary, kamusi, curriculum books"),
                                        s("Pens & Pencils", "Kalamu na Penseli", "pen, kalamu, pencil, penseli, marker, highlighter, eraser, sharpener"),
                                        s("Mathematical Sets", "Mathematical Set", "mathematical set, oxford set, ruler, calculator, compass"),
                                        s("School Bags", "Mabegi ya Shule", "school bag, begi la shule, lunch bag"),
                                        s("Ream Papers", "Karatasi (Ream)", "ream paper, karatasi, a4 paper, photocopy paper, duplicate paper")
                                )),
                        t("Office & Packaging", "Vifaa vya Ofisi na Vifungashio",
                                "office supplies, toners, cartridges, files, receipt books, packaging boxes, kraft bags, stickers",
                                List.of(
                                        s("Toners & Cartridges", "Tona na Wino wa Printa", "toner, cartridge, ink, wino wa printa, hp toner, epson ink"),
                                        s("Files & Folders", "Mafaili na Folda", "file, folder, faili, box file, envelope, bahasha, stapler"),
                                        s("Receipt Books", "Vitabu vya Risiti", "receipt book, kitabu cha risiti, invoice book, delivery note"),
                                        s("Packaging Boxes", "Maboksi ya Kufungashia", "packaging box, boksi, carton, shipping box"),
                                        s("Polythene / Kraft Bags", "Mifuko ya Kufungashia (Kraft)", "kraft bag, paper bag, mifuko, packaging bag, ziplock"),
                                        s("Branding Stickers", "Stika za Biashara", "branding sticker, stika, label, barcode sticker")
                                ))
                )));

        // 12. Sports, Events & Baby Gear
        list.add(product(
                "Sports, Events & Baby Gear", "Michezo, Sherehe na Watoto",
                "sports, michezo, jersey, jezi, simba, yanga, football, gym, baby gear, toys, balloons, party supplies",
                List.of(
                        t("Sports", "Michezo",
                                "sports, michezo, jersey, jezi, simba, yanga, football, mpira, gym weights, yoga mat",
                                List.of(
                                        s("Football Jerseys (Jezi — Simba, Yanga, Ulaya)", "Jezi za Mpira (Simba, Yanga, Ulaya)",
                                                "jersey, jezi, simba, yanga, azam fc, ulaya, arsenal, man utd, chelsea, football shirt"),
                                        s("Footballs", "Mipira", "football, mpira, soccer ball, basketball, volleyball, boots, njuga"),
                                        s("Gym Weights & Mats", "Vifaa vya Gym", "gym, dumbbell, weights, yoga mat, kettlebell, resistance band"),
                                        s("Sneakers", "Raba za Michezo", "sports sneakers, running shoes, raba za michezo, cleats")
                                )),
                        t("Baby & Kids", "Watoto",
                                "baby, mtoto, watoto, stroller, baby walker, toys, vinyago, lunchbox",
                                List.of(
                                        s("Strollers", "Stroller / Vigari vya Watoto", "stroller, kigari cha mtoto, pram, baby carrier"),
                                        s("Baby Walkers", "Walker ya Mtoto", "baby walker, walker, high chair, baby cot"),
                                        s("Toys", "Vinyago vya Watoto", "toys, vinyago, dolls, rc car, puzzle, lego"),
                                        s("School Lunchboxes", "Vyombo vya Chakula vya Shule", "lunchbox, water bottle, chupa ya maji ya shule")
                                )),
                        t("Party Supplies", "Vifaa vya Sherehe",
                                "party, sherehe, balloons, maputo, gift wrap, disposable cups, plates",
                                List.of(
                                        s("Balloons", "Maputo", "balloon, maputo, party decor, birthday banner, confetti"),
                                        s("Gift Wraps", "Karatasi za Zawadi", "gift wrap, gift box, ribbon, kadi"),
                                        s("Disposable Cups & Plates", "Vikombe na Sahani za Kutupa", "disposable cups, disposable plates, takeaway boxes, napkins")
                                ))
                )));

        // ============================================================
        // B. SERVICES (12 Major Categories)
        // ============================================================

        // 1. Fundi & Home Repairs
        list.add(service(
                "Fundi & Home Repairs", "Mafundi na Matengenezo",
                "fundi, mafundi, repair, matengenezo, fundi bomba, plumber, fundi umeme, electrician, seremala, mjenzi, fundi friji, ac",
                List.of(
                        t("Plumbing (Fundi Bomba)", "Fundi Bomba",
                                "fundi bomba, plumber, plumbing, bomba, pipe, tank, drain, sink, toilet",
                                List.of(
                                        s("Pipe fitting", "Ufungaji wa Mabomba", "pipe fitting, fundi bomba, plumber, ppr, pvc, leak repair"),
                                        s("Water tank installation", "Ufungaji wa Matanki ya Maji", "water tank, simtank, tank installation, pump setup"),
                                        s("Blocked drains", "Kuzibua Mifereji na Vyoo", "blocked drain, kuzibua choo, sink blockage, plumber"),
                                        s("Sink/toilet repair", "Matengenezo ya Sinki na Choo", "sink repair, toilet repair, tap replacement, fundi bomba")
                                )),
                        t("Electrical (Fundi Umeme)", "Fundi Umeme",
                                "fundi umeme, electrician, electrical, wiring, luku, solar, generator",
                                List.of(
                                        s("House wiring", "Wiring ya Nyumba", "house wiring, fundi umeme, electrician, sockets, lights"),
                                        s("LUKU meter issues", "Matatizo ya LUKU", "luku, luku meter, token, breaker, tanesco issue, fundi umeme"),
                                        s("Solar installation", "Ufungaji wa Sola", "solar installation, sola, inverter setup, battery bank"),
                                        s("Generator repair", "Matengenezo ya Jenereta", "generator repair, fundi jenereta, changeover switch")
                                )),
                        t("Carpentry & Metal (Seremala & Mchomeleaji)", "Seremala na Mchomeleaji",
                                "seremala, carpenter, mchomeleaji, welder, furniture, sofa repair, gates, aluminum",
                                List.of(
                                        s("Custom furniture", "Kutengeneza Samani", "custom furniture, seremala, carpenter, beds, wardrobes, doors"),
                                        s("Sofa repair", "Matengenezo ya Makochi", "sofa repair, upholstery, kurekebisha makochi, cushion"),
                                        s("Welding gates/grills", "Kuchomelea Mageti na Grili", "welding, mchomeleaji, chomelea, gate, grill, truss"),
                                        s("Aluminum windows & doors", "Madirisha na Milango ya Aluminiamu", "aluminum, fundi aluminiamu, sliding window, partition")
                                )),
                        t("Construction & Finishing", "Ujenzi na Umaliziaji",
                                "construction, ujenzi, mason, mjenzi, painter, mpaka rangi, tiler, fundi vigae, gypsum, roofing, fundi bati",
                                List.of(
                                        s("Mason (Mjenzi)", "Mjenzi", "mason, mjenzi, bricklaying, plaster, foundation, concrete"),
                                        s("Painter (Mpaka Rangi)", "Mpaka Rangi", "painter, mpaka rangi, house painting, skimmer, waterproof"),
                                        s("Tiler (Fundi Vigae)", "Fundi Vigae", "tiler, fundi vigae, tiling, porcelain, terrazzo"),
                                        s("Gypsum & Ceiling", "Fundi Gypsum na Dari", "gypsum, ceiling, dari, skimming, gypsum design"),
                                        s("Roofing (Fundi Bati)", "Fundi Bati / Paa", "roofing, fundi bati, paa, roof leak, gutter, mabati")
                                )),
                        t("Appliance Repair", "Matengenezo ya Vifaa vya Umeme",
                                "appliance repair, ac, fundi friji, fridge repair, washing machine, tv repair, microwave",
                                List.of(
                                        s("AC Installation & Service", "Ufungaji na Huduma ya AC", "ac repair, ac installation, fundi ac, air conditioner, gas refill"),
                                        s("Fridge/Freezer Repair (Fundi Friji)", "Fundi Friji / Jokofu",
                                                "fundi friji, fridge repair, freezer repair, jokofu, gas charging, compressor"),
                                        s("Washing Machine", "Matengenezo ya Mashine ya Kufua", "washing machine repair, fundi mashine ya kufua"),
                                        s("TV & Microwave Repair", "Matengenezo ya TV na Microwave", "tv repair, fundi tv, microwave repair, decoder repair")
                                ))
                )));

        // 2. Financial, Mobile Money & Wakala
        list.add(service(
                "Financial, Mobile Money & Wakala", "Huduma za Kifedha",
                "financial, kifedha, wakala, mobile money, m-pesa, mpesa, mixx by yas, tigo pesa, airtel money, halopesa, crdb, nmb, bima",
                List.of(
                        t("Mobile Money Wakala", "Wakala wa Mitandao ya Simu",
                                "wakala, mobile money, m-pesa, mpesa, mixx by yas, tigo pesa, airtel money, halopesa, t-pesa, kutuma pesa, kutoa pesa",
                                List.of(
                                        s("M-Pesa", "M-Pesa (Vodacom)", "m-pesa, mpesa, vodacom, wakala mpesa, lipa namba"),
                                        s("Mixx by Yas (Tigo Pesa)", "Mixx by Yas (Tigo Pesa)", "mixx by yas, tigo pesa, tigopesa, yas, wakala tigo"),
                                        s("Airtel Money", "Airtel Money", "airtel money, airtel, wakala airtel"),
                                        s("HaloPesa", "HaloPesa (Halotel)", "halopesa, halotel, wakala halopesa"),
                                        s("T-Pesa", "T-Pesa (TTCL)", "t-pesa, tpesa, ttcl, wakala ttcl")
                                )),
                        t("Bank Agents (Wakala wa Benki)", "Wakala wa Benki",
                                "bank agent, wakala wa benki, crdb, nmb, nbc, stanbic, equity, selcom, simbanking",
                                List.of(
                                        s("CRDB Wakala", "CRDB Wakala", "crdb, crdb wakala, simbanking, deposit, withdraw"),
                                        s("NMB Wakala", "NMB Wakala", "nmb, nmb wakala, nmb mkononi"),
                                        s("NBC", "NBC Wakala", "nbc, nbc kiganjani, nbc wakala"),
                                        s("Stanbic", "Stanbic Bank", "stanbic, bank agent, atm"),
                                        s("Equity", "Equity Wakala", "equity, equity wakala, equitel"),
                                        s("Selcom", "Selcom Pay / Wakala", "selcom, selcom pay, lipa bills, luku")
                                )),
                        t("Business & Finance", "Biashara na Fedha",
                                "bureau de change, insurance, bima, microfinance, mikopo, tax, tra, brela, accounting, uhasibu",
                                List.of(
                                        s("Bureau de Change", "Duka la Kubadilisha Fedha", "bureau de change, forex, exchange rate, usd, eur, kes"),
                                        s("Insurance Agents (Bima ya Gari/Afya)", "Wakala wa Bima (Gari/Afya)",
                                                "insurance, bima, bima ya gari, bima ya afya, nhif, jubilee, britam"),
                                        s("Microfinance", "Mikopo / Taasisi za Fedha", "microfinance, loan, mkopo, mikopo, vicoba, saccos"),
                                        s("Tax & Accounting Consultants (TRA/BRELA)", "Washauri wa Kodi na Uhasibu (TRA/BRELA)",
                                                "tax, accounting, tra, brela, tin, efd, audit, uhasibu, kodi")
                                ))
                )));

        // 3. Health & Medical Services
        list.add(service(
                "Health & Medical Services", "Afya na Matibabu",
                "health, afya, medical, matibabu, pharmacy, duka la dawa, zahanati, hospitali, maabara, meno, macho, mifugo",
                List.of(
                        t("Facilities", "Vituo vya Afya",
                                "pharmacy, duka la dawa, dispensary, zahanati, health center, hospital, hospitali, lab, maabara",
                                List.of(
                                        s("Pharmacies (Duka la Dawa)", "Duka la Dawa / Famasi", "pharmacy, duka la dawa, famasi, chemist, prescription"),
                                        s("Dispensaries (Zahanati)", "Zahanati", "dispensary, zahanati, clinic, kliniki, outpatient"),
                                        s("Health Centers", "Vituo vya Afya", "health center, kituo cha afya, medical center"),
                                        s("Hospitals", "Hospitali", "hospital, hospitali, emergency, dharura, inpatient"),
                                        s("Medical Labs (Maabara)", "Maabara ya Afya", "medical lab, maabara, blood test, malaria, typhoid, ultrasound")
                                )),
                        t("Specialists", "Huduma za Kibingwa",
                                "specialist, dental, meno, optical, macho, physiotherapy, maternity, pediatric, veterinary, daktari wa mifugo",
                                List.of(
                                        s("Dental Clinics (Meno)", "Kliniki ya Meno", "dental, meno, dentist, daktari wa meno, braces, tooth extraction"),
                                        s("Optical / Eye Clinics (Macho)", "Kliniki ya Macho", "optical, eye clinic, macho, optician, miwani, daktari wa macho"),
                                        s("Physiotherapy", "Fiziotherapia / Mazoezi Tiba", "physiotherapy, physio, rehab, physical therapy, back pain"),
                                        s("Maternity & Pediatric Care", "Mama na Mtoto", "maternity, pediatric, uzazi, watoto, antenatal, daktari wa watoto"),
                                        s("Veterinary Clinics (Daktari wa Mifugo)", "Kliniki ya Mifugo",
                                                "veterinary, vet, daktari wa mifugo, pet care, dog vaccine, livestock clinic")
                                ))
                )));

        // 4. Auto Garage, Car Wash & Roadside
        list.add(service(
                "Auto Garage, Car Wash & Roadside", "Gereji na Magari",
                "garage, gereji, auto, car wash, kuosha gari, mechanic, fundi magari, fundi pacha, breakdown, towing, bodaboda garage",
                List.of(
                        t("Mechanics (Fundi Magari)", "Fundi Magari",
                                "mechanic, fundi magari, engine repair, diagnostics, auto electrical, wheel alignment, panel beating, welding",
                                List.of(
                                        s("Engine repair", "Matengenezo ya Injini", "engine repair, gearbox, overhaul, oil change, mechanic, fundi magari"),
                                        s("Computer Diagnostics", "Uchunguzi wa Kompyuta (Diagnostics)", "computer diagnostics, scan, check engine, obd"),
                                        s("Auto Electrical", "Fundi Umeme wa Magari", "auto electrical, fundi umeme wa gari, alternator, starter, wiring"),
                                        s("Wheel Alignment & Balancing", "Wheel Alignment na Balancing", "wheel alignment, balancing, suspension, camber, tyres"),
                                        s("Panel Beating & Painting", "Kunyoosha na Kupaka Rangi Gari", "panel beating, car painting, rangi ya gari, dent repair, body work"),
                                        s("Exhaust/Welding", "Ekzosi na Kuchomelea", "exhaust, muffler, welding, kuchomelea, silencer")
                                )),
                        t("Bodaboda & Bajaj Garage", "Gereji ya Bodaboda na Bajaji",
                                "bodaboda garage, bajaj garage, motorcycle service, fundi pacha, puncture, tairi",
                                List.of(
                                        s("Motorcycle service", "Matengenezo ya Pikipiki", "motorcycle service, fundi pikipiki, bodaboda mechanic, oil change"),
                                        s("Tyre puncture repair (Fundi Pacha)", "Fundi Pacha / Tairi",
                                                "fundi pacha, puncture, vulcanizing, panja, tyre patch, air pressure"),
                                        s("Bajaj body & engine repair", "Matengenezo ya Bajaji", "bajaj repair, fundi bajaji, tricycle mechanic")
                                )),
                        t("Car Care & Recovery", "Kuosha Gari na Breakdown",
                                "car wash, kuosha gari, detailing, vacuum, breakdown, towing, gari la kuvuta, tint, alarm",
                                List.of(
                                        s("Car Wash & Detailing", "Kuosha Gari na Polishing", "car wash, kuosha gari, detailing, wax, polish, engine wash"),
                                        s("Interior Vacuuming", "Kusafisha Ndani ya Gari", "interior vacuum, steam clean, seat wash, upholstery"),
                                        s("Breakdown / Towing (Gari la Kuvuta)", "Breakdown / Gari la Kuvuta",
                                                "breakdown, towing, gari la kuvuta, roadside assistance, recovery truck"),
                                        s("Car Tint & Alarm Installation", "Tint na Alarm za Magari",
                                                "car tint, tinted glass, car alarm, tracker, gps tracking, stereo install")
                                ))
                )));

        // 5. Beauty, Salon & Grooming
        list.add(service(
                "Beauty, Salon & Grooming", "Saluni na Urembo",
                "beauty, urembo, salon, saluni, kinyozi, barber, kusuka, braiding, makeup, hina, spa, fundi cherehani, tailoring",
                List.of(
                        t("Women's Salon", "Saluni ya Kike",
                                "womens salon, saluni ya kike, braiding, kusuka, weaves, wigs, manicure, pedicure, makeup, henna, hina, spa",
                                List.of(
                                        s("Braiding (Kusuka)", "Kusuka Nywele", "braiding, kusuka, twists, cornrows, dreadlocks, yebo yebo"),
                                        s("Weaves & Wigs", "Kushonea Weaving na Mawigi", "weave, wig, mawigi, frontal, closure, installation"),
                                        s("Hair Treatment", "Matibabu ya Nywele", "hair treatment, relaxer, steaming, blowdry, keratin"),
                                        s("Manicure & Pedicure", "Kucha (Manicure na Pedicure)", "manicure, pedicure, kucha, gel polish, acrylic nails"),
                                        s("Makeup Artist", "Mpambaji (Makeup Artist)", "makeup, bridal makeup, mpambaji, harusi, eyelashes"),
                                        s("Henna (Hina)", "Hina / Henna", "henna, hina, bridal henna, body art"),
                                        s("Massage & Spa", "Massage na Spa", "massage, spa, facial, sauna, relaxation, waxing")
                                )),
                        t("Men's Barbershop (Kinyozi)", "Kinyozi",
                                "barbershop, barber, kinyozi, haircut, kunyoa, beard trim, scrub, facial, home-call barber",
                                List.of(
                                        s("Haircut", "Kunyoa Nywele", "haircut, kinyozi, fade, kunyoa, kids haircut"),
                                        s("Beard Trim", "Kuweka Ndevu", "beard trim, ndevu, shave, lineup"),
                                        s("Scrub & Facial", "Scrub na Facial", "scrub, facial, steaming, black mask, head massage"),
                                        s("Home-Call Barber", "Kinyozi wa Nyumbani", "home-call barber, mobile barber, kinyozi wa nyumbani")
                                )),
                        t("Tailoring (Fundi Cherehani)", "Fundi Cherehani",
                                "tailoring, fundi cherehani, kushona, nguo, alterations, uniform, shoe repair, fundi viatu",
                                List.of(
                                        s("Custom clothes", "Kushona Nguo (Vitenge / Suti)", "custom clothes, fundi cherehani, kushona, kitenge design, suit"),
                                        s("Alterations", "Kurekebisha / Kupunguza Nguo", "alterations, zipper, hemming, kupunguza nguo, mending"),
                                        s("Uniform sewing", "Kushona Sare za Shule / Kazini", "uniform sewing, sare za shule, corporate wear, bulk tailoring"),
                                        s("Shoe repair (Fundi Viatu)", "Fundi Viatu", "shoe repair, fundi viatu, cobbler, sole replacement, polish")
                                ))
                )));

        // 6. Transport, Delivery & Logistics
        list.add(service(
                "Transport, Delivery & Logistics", "Usafiri na Usafirishaji",
                "transport, usafiri, delivery, usafirishaji, bodaboda, bajaji, kirikuu, canter, car rental, kutuma mizigo mkoani, clearing",
                List.of(
                        t("Local Delivery", "Usafirishaji wa Karibu",
                                "local delivery, bodaboda, bajaji, kirikuu, canter, kuhamisha mizigo, moving, courier",
                                List.of(
                                        s("Bodaboda Express Delivery", "Bodaboda Express / Mjumbe", "bodaboda, express delivery, courier, parcel, mjumbe, haraka"),
                                        s("Bajaj Transport", "Usafiri wa Bajaji", "bajaj, bajaji, ride, pickup, errand"),
                                        s("Kirikuu / Canter Moving (Kuhamisha Mizigo)", "Kirikuu / Canter (Kuhamisha Mizigo)",
                                                "kirikuu, canter, moving, kuhamisha mizigo, kuhama, truck hire, lorry")
                                )),
                        t("Passenger & Rental", "Usafiri na Kukodisha Gari",
                                "car rental, kukodisha gari, airport pickup, safari tour, driving school, shule ya udereva",
                                List.of(
                                        s("Car Rental (Kukodisha Gari)", "Kukodisha Gari", "car rental, kukodisha gari, self drive, chauffeur, wedding car"),
                                        s("Airport Pickup", "Usafiri wa Uwanja wa Ndege", "airport pickup, transfer, jnia, taxi, shuttle"),
                                        s("Safari Tour Vehicles", "Magari ya Utalii / Safari", "safari, tour vehicle, land cruiser, serengeti, tour operator"),
                                        s("Driving Schools (Shule ya Udereva)", "Shule ya Udereva",
                                                "driving school, shule ya udereva, udereva, driving license, leseni")
                                )),
                        t("Regional & Cargo", "Mizigo ya Mikoani na Forodha",
                                "regional cargo, kutuma mizigo mkoani, tuma mkoani, bus parcel, clearing, forwarding, bandari",
                                List.of(
                                        s("Bus Parcel Clearing (Kutuma Mizigo Mkoani)", "Kutuma Mizigo Mkoani (Basi)",
                                                "bus parcel, kutuma mizigo mkoani, tuma mkoani, courier, mkoani"),
                                        s("Clearing & Forwarding", "Forodha na Usafirishaji (Clearing)",
                                                "clearing, forwarding, forodha, port, bandari, customs, freight, import, export")
                                ))
                )));

        // 7. Phone, PC & Tech Repair
        list.add(service(
                "Phone, PC & Tech Repair", "Matengenezo ya Simu na Kompyuta",
                "phone repair, fundi simu, pc repair, laptop repair, fundi kompyuta, cctv, wifi, website, app, graphic design",
                List.of(
                        t("Phone Repair", "Matengenezo ya Simu",
                                "phone repair, fundi simu, screen, lcd, charging port, battery, flashing, unlocking",
                                List.of(
                                        s("Screen/LCD replacement", "Kubadilisha Kioo cha Simu (LCD)", "screen replacement, lcd, kioo cha simu, touch, fundi simu"),
                                        s("Charging port", "Matengenezo ya Charging Port", "charging port, chaji, connector, microphone, speaker"),
                                        s("Battery swap", "Kubadilisha Betri ya Simu", "battery swap, betri ya simu, iphone battery, android battery"),
                                        s("Software flashing/unlocking", "Software, Flashing na Unlock", "flashing, unlocking, icloud, frp, software, fundi simu")
                                )),
                        t("Computer & Printer", "Kompyuta na Printa",
                                "computer repair, laptop repair, fundi kompyuta, windows, software, printer repair, photocopy repair",
                                List.of(
                                        s("Laptop screen/keyboard repair", "Kioo na Kibodi ya Laptop", "laptop screen, laptop keyboard, hinge, motherboard, fundi laptop"),
                                        s("Windows/Software installation", "Kuweka Windows na Software", "windows, office, antivirus, drivers, format, data recovery"),
                                        s("Printer & Photocopy repair", "Matengenezo ya Printa na Fotokopi", "printer repair, photocopy repair, cartridge refill, fundi printa")
                                )),
                        t("Digital & IT", "TEHAMA na Mifumo",
                                "digital, it, cctv, wifi, network, website, app development, graphic design",
                                List.of(
                                        s("CCTV Camera Installation", "Ufungaji wa Kamera za CCTV", "cctv, security camera, dvr, nvr, kamera za ulinzi"),
                                        s("Wi-Fi & Network Setup", "Ufungaji wa Wi-Fi na Mtandao", "wifi, network, lan, router setup, starlink install, internet"),
                                        s("Website & App Development", "Utengenezaji wa Tovuti na App", "website, web design, app development, mobile app, software, pos"),
                                        s("Graphic Design", "Ubunifu wa Picha (Graphic Design)", "graphic design, logo, flyer, poster, social media, branding")
                                ))
                )));

        // 8. Printing, Stationery & Document Services
        list.add(service(
                "Printing, Stationery & Document Services", "Stationery na Nyaraka",
                "printing, stationery, nyaraka, photocopy, binding, lamination, passport photo, banner, nida, rita, tra tin, brela, heslb, cv",
                List.of(
                        t("Printing & Copying", "Uchapishaji na Fotokopi",
                                "printing, uchapishaji, photocopy, fotokopi, color print, binding, lamination, passport photo, banner, t-shirt",
                                List.of(
                                        s("Photocopy", "Fotokopi", "photocopy, fotokopi, copy, scanning, scan, stationery"),
                                        s("Color Printing", "Kuchapisha Rangi (Color Printing)", "color printing, print, document printing, flyer, invitation card"),
                                        s("Binding", "Kubaindi (Binding)", "binding, spiral binding, hard cover, thesis, dissertation"),
                                        s("Lamination", "Lamination", "lamination, id card, plastic cover, certificate"),
                                        s("Passport Photos", "Picha za Passport", "passport photo, picha ya pasipoti, instant photo, studio photo"),
                                        s("Large-Format Banners & T-Shirt Printing", "Mabango na Kuchapisha Tisheti",
                                                "banner, bango, large format, t-shirt printing, screen printing, embroidery, roll-up")
                                )),
                        t("Online Applications (Huduma za Mtandao)", "Huduma za Mtandao",
                                "online application, huduma za mtandao, internet cafe, nida, rita, tra tin, brela, heslb, cv writing",
                                List.of(
                                        s("NIDA", "Usajili na Maombi ya NIDA", "nida, kitambulisho cha taifa, nida online, maombi ya nida"),
                                        s("RITA (Birth Certificates)", "RITA (Vyeti vya Kuzaliwa)", "rita, cheti cha kuzaliwa, birth certificate, death certificate"),
                                        s("TRA TIN", "TRA TIN na Kodi", "tra tin, tin number, tax return, efd, tra online"),
                                        s("BRELA Business Registration", "Usajili wa Biashara (BRELA)", "brela, business registration, company registration, jina la biashara"),
                                        s("University/HESLB Applications", "Maombi ya Vyuo na HESLB", "heslb, tcu, nacte, university application, mkopo wa chuo, rita"),
                                        s("CV Writing", "Kuandika CV na Barua", "cv writing, resume, cover letter, job application, barua ya kazi")
                                ))
                )));

        // 9. Food, Catering & Hospitality
        list.add(service(
                "Food, Catering & Hospitality", "Chakula na Malazi",
                "food, chakula, catering, hospitality, mama ntilie, mgahawa, chips, nyama choma, cafe, bakery, keki, hotel, lodge, guest house",
                List.of(
                        t("Local Eateries", "Migahawa ya Kitaa",
                                "mama ntilie, restaurant, mgahawa, chips, nyama choma, cafe, bakery, juice, smoothie",
                                List.of(
                                        s("Mama Ntilie / Local Restaurants", "Mama Ntilie / Migahawa ya Kawaida",
                                                "mama ntilie, restaurant, mgahawa, chakula, wali, ugali, pilau, biriani, breakfast"),
                                        s("Chips & Nyama Choma Spots", "Chips na Nyama Choma",
                                                "chips, chipsi mayai, zege, nyama choma, mishkaki, kuku choma, kitimoto"),
                                        s("Cafes & Bakeries", "Mikahawa na Bakery", "cafe, coffee shop, kahawa, bakery, pastry, breakfast, brunch"),
                                        s("Juice & Smoothie Bars", "Juisi na Smoothie", "juice bar, juisi, smoothie, sugarcane juice, milkshake")
                                )),
                        t("Catering & Events", "Mapishi na Sherehe",
                                "catering, mapishi, wedding catering, office lunch, cake baking, keki, food delivery",
                                List.of(
                                        s("Wedding/Office Catering", "Upishi wa Harusi na Ofisi", "catering, wedding catering, office lunch, buffet, upishi"),
                                        s("Cake Baking", "Kuoka Keki", "cake, keki, birthday cake, wedding cake, cupcakes, pastries"),
                                        s("Food Delivery", "Usafirishaji wa Chakula", "food delivery, kuleta chakula, lunch delivery, meal prep")
                                )),
                        t("Accommodation", "Malazi",
                                "accommodation, malazi, hotel, hoteli, lodge, guest house, apartment, hostel",
                                List.of(
                                        s("Hotels", "Hoteli", "hotel, hoteli, boutique hotel, resort, conference hotel"),
                                        s("Lodges", "Loji (Lodge)", "lodge, loji, safari lodge, accommodation"),
                                        s("Guest Houses", "Nyumba za Wageni (Guest House)", "guest house, nyumba ya wageni, b&b, inn"),
                                        s("Apartments & Hostels", "Apartments na Hosteli", "apartment, airbnb, furnished apartment, hostel, student hostel")
                                ))
                )));

        // 10. Home, Cleaning & Laundry
        list.add(service(
                "Home, Cleaning & Laundry", "Usafi na Dobi",
                "home cleaning, usafi, laundry, dobi, dry cleaner, fumigation, gardening, fundi bustani, gari la maji taka, septic tank",
                List.of(
                        t("Laundry (Dobi / Dry Cleaner)", "Dobi / Dry Cleaner",
                                "dobi, laundry, dry cleaner, wash and iron, suit, duvet, carpet",
                                List.of(
                                        s("Wash & Iron", "Kufua na Kupiga Pasi", "wash and iron, dobi, laundry, kufua nguo, kupiga pasi"),
                                        s("Suit Dry Cleaning", "Dry Cleaning ya Suti", "dry cleaning, suit, suti, coat, wedding gown, dobi"),
                                        s("Duvet & Carpet Cleaning", "Kuosha Duvet na Zulia", "duvet cleaning, carpet cleaning, zulia, blanket, curtain wash")
                                )),
                        t("Cleaning & Pest Control", "Usafi na Fumigation",
                                "cleaning, usafi, pest control, fumigation, kunguni, mende, sofa wash, gardening, fundi bustani, septic, maji taka",
                                List.of(
                                        s("House/Office Deep Cleaning", "Usafi wa Nyumba na Ofisi",
                                                "deep cleaning, usafi wa nyumba, office cleaning, post construction cleaning, housekeeping"),
                                        s("Sofa/Mattress Washing", "Kuosha Makochi na Magodoro", "sofa washing, mattress cleaning, kuosha makochi, godoro"),
                                        s("Fumigation (Kupulizia Dawa ya Kunguni/Mende)", "Fumigation (Kunguni / Mende)",
                                                "fumigation, pest control, kupulizia dawa, kunguni, mende, mchwa, panya, termites"),
                                        s("Gardening (Fundi Bustani)", "Fundi Bustani", "gardening, fundi bustani, landscaping, lawn mowing, pruning"),
                                        s("Septic Tank Emptying (Gari la Maji Taka)", "Gari la Maji Taka (Septic)",
                                                "septic tank, gari la maji taka, exhauster, kunyonya maji taka, cesspit")
                                ))
                )));

        // 11. Events, Media & Entertainment
        list.add(service(
                "Events, Media & Entertainment", "Sherehe na Burudani",
                "events, sherehe, media, entertainment, burudani, mc, dj, sound, mahema, viti, decoration, hall, photography, video, drone, studio",
                List.of(
                        t("Events", "Huduma za Sherehe",
                                "events, sherehe, mc, dj, sound system, tent, mahema, chairs, viti, decoration, mapambo, hall, ukumbi",
                                List.of(
                                        s("MC (Master of Ceremonies)", "MC / Mshereheshaji", "mc, master of ceremonies, mshereheshaji, harusi, sendoff, host"),
                                        s("DJ & Sound Systems", "DJ na Muziki / Sound", "dj, sound system, pa system, speakers, muziki, event audio"),
                                        s("Tent, Chair & Table Rental (Kukodisha Mahema na Viti)", "Kukodisha Mahema, Viti na Meza",
                                                "tent rental, chair rental, table rental, kukodisha mahema, viti, meza, canopies"),
                                        s("Event Decoration", "Mapambo ya Sherehe", "decoration, mapambo, event decor, flowers, stage, lighting"),
                                        s("Event Venues / Halls", "Kumbi za Sherehe", "venue, hall, ukumbi, kumbi za harusi, conference hall, garden venue")
                                )),
                        t("Media", "Picha na Video",
                                "media, photography, mpiga picha, videography, drone, music studio, recording",
                                List.of(
                                        s("Photography & Videography", "Upigaji Picha na Video",
                                                "photography, videography, mpiga picha, video, wedding photo, studio portrait"),
                                        s("Drone Coverage", "Video za Drone", "drone, aerial video, drone coverage, event drone"),
                                        s("Music Studio Recording", "Studio ya Muziki / Kurekodi",
                                                "music studio, recording, producer, podcast, audio mixing, mastering")
                                ))
                )));

        // 12. Education, Real Estate & Professional
        list.add(service(
                "Education, Real Estate & Professional", "Elimu, Nyumba na Taaluma",
                "education, elimu, real estate, dalali, nyumba, viwanja, tuition, driving lessons, surveyor, architect, advocate, walinzi, electric fence",
                List.of(
                        t("Education", "Elimu na Mafunzo",
                                "education, elimu, tuition, mwalimu wa nyumbani, english, swahili, computer training, driving lessons, daycare",
                                List.of(
                                        s("Home Tuition (Mwalimu wa Nyumbani)", "Mwalimu wa Nyumbani / Tuition",
                                                "home tuition, mwalimu wa nyumbani, tutor, coaching, necta, igcse"),
                                        s("English/Swahili Courses", "Kozi za Kiingereza na Kiswahili",
                                                "english course, swahili course, kiingereza, kiswahili, language school"),
                                        s("Computer Training", "Mafunzo ya Kompyuta", "computer training, kozi ya kompyuta, excel, coding, ict"),
                                        s("Driving Lessons", "Mafunzo ya Udereva", "driving lessons, udereva, driving instructor, learner"),
                                        s("Nursery/Daycare", "Malezi ya Watoto / Daycare", "nursery, daycare, babysitter, chekechea, childcare")
                                )),
                        t("Real Estate (Nyumba na Viwanja)", "Nyumba na Viwanja",
                                "real estate, dalali, nyumba, viwanja, land surveyor, architect, ramani za nyumba",
                                List.of(
                                        s("Property Agents (Dalali wa Nyumba/Viwanja)", "Dalali wa Nyumba / Viwanja",
                                                "dalali, property agent, broker, real estate, kupanga nyumba, kuuza kiwanja, rent, plot"),
                                        s("Land Surveyors", "Mpima Ardhi (Surveyor)", "land surveyor, mpima ardhi, hati, title deed, plot mapping"),
                                        s("Architects (Ramani za Nyumba)", "Wasanifu Majengo (Ramani)",
                                                "architect, ramani za nyumba, building plan, quantity surveyor, structural design")
                                )),
                        t("Legal & Security", "Sheria na Ulinzi",
                                "legal, sheria, advocate, wakili, security guards, walinzi, electric fence",
                                List.of(
                                        s("Advocates / Legal Aid", "Mawakili na Msaada wa Kisheria",
                                                "advocate, lawyer, wakili, msaada wa kisheria, notary, contract, court"),
                                        s("Security Guards (Walinzi)", "Kampuni ya Ulinzi / Walinzi",
                                                "security guard, walinzi, ulinzi, security company, bodyguard"),
                                        s("Electric Fence Installation", "Ufungaji wa Fensi ya Umeme",
                                                "electric fence, fensi ya umeme, razor wire, alarm response, gate automation")
                                ))
                )));

        // ============================================================
        // C. PUBLIC / COMMUNITY SERVICES (Under SERVICE entity_type)
        // ============================================================

        // 13. Beaches, Leisure & Refreshment Areas
        list.add(service(
                "Beaches, Leisure & Refreshment Areas", "Fukwe, Starehe na Mapumziko",
                "beaches, fukwe, pwani, leisure, refreshment, baa, bar, lounge, park, bustani, gym, swimming pool, cinema, makumbusho",
                List.of(
                        t("Beaches & Water", "Fukwe na Bahari",
                                "beach, fukwe, pwani, resort, beach club, boat, island, bongoyo, mbudya, kigamboni",
                                List.of(
                                        s("Public Beaches (Fukwe za Umma)", "Fukwe za Umma",
                                                "public beach, fukwe, beach, coco beach, bahari, pwani, lakefront, ziwa"),
                                        s("Beach Resorts & Hotels", "Hoteli na Resorts za Pwani", "beach resort, beach hotel, seaside, waterfront"),
                                        s("Beach Clubs", "Beach Clubs", "beach club, sunset lounge, ocean club, weekend hangout"),
                                        s("Boat & Island Trips (Bongoyo, Mbudya, Kigamboni)", "Safari za Boti na Visiwa",
                                                "boat trip, island, bongoyo, mbudya, kigamboni, boti, kisiwa, snorkeling")
                                )),
                        t("Refreshment & Nightlife", "Vinywaji na Starehe",
                                "bars, pubs, baa, lounge, nightclub, sports bar, sehemu za mpira, coffee shop, ice cream, milkshake",
                                List.of(
                                        s("Bars & Pubs (Baa)", "Baa na Pub", "bar, pub, baa, beer, bia, drinks, nyama choma bar"),
                                        s("Lounges & Nightclubs", "Lounge na Klabu za Usiku", "lounge, nightclub, club, klabu, shisha, nightlife"),
                                        s("Sports Bars (Sehemu za Mpira)", "Sehemu za Mpira (Sports Bar)",
                                                "sports bar, sehemu za mpira, banda umiza, live match, premier league"),
                                        s("Coffee Shops", "Maduka ya Kahawa", "coffee shop, kahawa, espresso, cafe, hangout"),
                                        s("Ice Cream & Milkshake Parlors", "Ice Cream na Milkshake", "ice cream, milkshake, gelato, dessert parlor")
                                )),
                        t("Parks & Recreation", "Bustani na Michezo",
                                "park, bustani, swimming pool, gym, fitness, football pitch, viwanja vya mpira, cinema, playground, museum, makumbusho",
                                List.of(
                                        s("Public Parks & Gardens (Bustani)", "Bustani za Umma", "public park, garden, bustani, recreation, picnic"),
                                        s("Swimming Pools", "Bwawa la Kuogelea (Swimming Pool)", "swimming pool, kuogelea, pool, aquatic"),
                                        s("Gyms & Fitness Centers", "Gym na Mazoezi", "gym, fitness center, workout, aerobics, mazoezi"),
                                        s("Football Turfs & Pitches (Viwanja vya Mpira)", "Viwanja vya Mpira",
                                                "football turf, pitch, uwanja wa mpira, viwanja vya mpira, futsal, stadium"),
                                        s("Cinemas", "Sinema", "cinema, sinema, movie theater, century cinemax, film"),
                                        s("Kids Playgrounds", "Viwanja vya Michezo ya Watoto", "playground, kids play area, michezo ya watoto, amusement"),
                                        s("Museums & Cultural Centers (Makumbusho)", "Makumbusho na Utamaduni",
                                                "museum, makumbusho, cultural center, heritage, art gallery, kijiji cha makumbusho")
                                ))
                )));

        // 2. Schools, Colleges & Universities
        list.add(service(
                "Schools, Colleges & Universities", "Shule, Vyuo na Elimu",
                "schools, shule, college, chuo, university, chuo kikuu, chekechea, msingi, sekondari, veta, maktaba, udsm, udom",
                List.of(
                        t("Basic Education", "Elimu ya Msingi na Sekondari",
                                "daycare, nursery, chekechea, primary school, shule ya msingi, secondary, sekondari, international school",
                                List.of(
                                        s("Daycare & Nursery (Chekechea)", "Chekechea / Daycare", "daycare, nursery, chekechea, kindergarten, pre-school"),
                                        s("Primary Schools (Shule za Msingi)", "Shule za Msingi", "primary school, shule ya msingi, english medium, std 1-7"),
                                        s("Secondary Schools (Sekondari — O-Level & A-Level)", "Sekondari (O-Level na A-Level)",
                                                "secondary school, sekondari, o-level, a-level, high school, form 1-6"),
                                        s("International Schools", "Shule za Kimataifa", "international school, ib, cambridge, british curriculum")
                                )),
                        t("Higher & Technical Education", "Elimu ya Juu na Ufundi",
                                "university, chuo kikuu, college, chuo cha kati, veta, vocational, library, maktaba",
                                List.of(
                                        s("Universities (Vyuo Vikuu)", "Vyuo Vikuu",
                                                "university, chuo kikuu, vyuo vikuu, udsm, udom, ardhi, muhas, sua, mzumbe, campus"),
                                        s("Colleges & Institutes (Vyuo vya Kati)", "Vyuo vya Kati",
                                                "college, institute, chuo cha kati, dit, ifm, cbe, nit, diploma, certificate"),
                                        s("VETA & Vocational Centers (Vyuo vya Ufundi)", "VETA na Vyuo vya Ufundi",
                                                "veta, vocational, chuo cha ufundi, technical training, ufundi"),
                                        s("Libraries & Study Hubs (Maktaba)", "Maktaba na Maeneo ya Kusomea",
                                                "library, maktaba, study hub, reading room, co-working, books")
                                ))
                )));

        // 3. Places of Worship
        list.add(service(
                "Places of Worship", "Nyumba za Ibada",
                "places of worship, nyumba za ibada, ibada, church, kanisa, makanisa, mosque, msikiti, misikiti, madrasa, temple",
                List.of(
                        t("Churches (Makanisa)", "Makanisa",
                                "church, kanisa, makanisa, catholic, katoliki, lutheran, kkkt, anglican, pentecostal, sda",
                                List.of(
                                        s("Catholic", "Kanisa Katoliki", "catholic, katoliki, parokia, kanisa, cathedral, rc"),
                                        s("Lutheran (KKKT)", "KKKT (Lutheran)", "lutheran, kkkt, elct, kanisa, usharika"),
                                        s("Anglican", "Anglikana", "anglican, anglikana, kanisa, diocese"),
                                        s("Pentecostal / Assemblies of God", "Pentekoste / TAG", "pentecostal, pentekoste, tag, assemblies of god, fpct, kanisa"),
                                        s("Seventh-Day Adventist (SDA)", "Waadventista Wasabato (SDA)", "sda, wasabato, seventh day adventist, kanisa"),
                                        s("Other Denominations", "Madhehebu Mengine ya Kikristo", "church, kanisa, baptist, fellowship, gospel, chapel")
                                )),
                        t("Mosques (Misikiti)", "Misikiti",
                                "mosque, msikiti, misikiti, ijumaa, madrasa, islamic center, swala",
                                List.of(
                                        s("Friday Mosques (Msikiti wa Ijumaa)", "Msikiti wa Ijumaa", "friday mosque, msikiti wa ijumaa, juma mosque, msikiti mkuu"),
                                        s("Neighborhood Mosques", "Misikiti ya Mitaani", "mosque, msikiti, masjid, swala"),
                                        s("Madrasa & Islamic Centers", "Madrasa na Vituo vya Kiislamu", "madrasa, islamic center, bakwata, quran school")
                                )),
                        t("Other Faiths", "Madhehebu Mengine",
                                "temple, gurdwara, retreat center, hekalu, worship",
                                List.of(
                                        s("Temples", "Mahekalu (Temple)", "temple, hindu temple, hekalu, buddhism"),
                                        s("Gurdwaras", "Gurdwara", "gurdwara, sikh, temple"),
                                        s("Religious Retreat Centers", "Vituo vya Mafungo / Ibada", "retreat center, kituo cha mafungo, prayer house, convent")
                                ))
                )));

        // 4. Government & Public Services
        list.add(service(
                "Government & Public Services", "Huduma za Serikali na Umma",
                "government, serikali, public service, nida, tra, rita, uhamiaji, brela, mahakama, polisi, zimamoto, tanesco, dawasa, posta, stendi, sgr, airport",
                List.of(
                        t("Local Administration", "Serikali za Mitaa na Mikoa",
                                "street office, ward office, serikali ya mtaa, kata, halmashauri, municipal, dc, rc, mkuu wa wilaya, mkuu wa mkoa",
                                List.of(
                                        s("Street & Ward Offices (Ofisi ya Serikali ya Mtaa / Kata)", "Ofisi ya Serikali ya Mtaa / Kata",
                                                "street office, ward office, serikali ya mtaa, kata, mtendaji, mwenyekiti"),
                                        s("Municipal Councils (Halmashauri)", "Halmashauri", "municipal council, halmashauri, city council, jiji, town council"),
                                        s("District & Regional Offices (DC / RC)", "Ofisi za Mkuu wa Wilaya / Mkoa (DC/RC)",
                                                "district office, regional office, dc, rc, mkuu wa wilaya, mkuu wa mkoa, bomani")
                                )),
                        t("Documents, Tax & Legal", "Vitambulisho, Kodi na Mahakama",
                                "nida, tra, rita, immigration, uhamiaji, brela, court, mahakama, passport, tin, kodi",
                                List.of(
                                        s("NIDA", "NIDA (Vitambulisho vya Taifa)", "nida, kitambulisho cha taifa, national id, ofisi ya nida"),
                                        s("TRA", "TRA (Mamlaka ya Mapato)", "tra, mamlaka ya mapato, tax office, tin, kodi, ofisi ya tra"),
                                        s("RITA (Vyeti vya Kuzaliwa/Ndoa)", "RITA (Vyeti vya Kuzaliwa/Ndoa)",
                                                "rita, vyeti vya kuzaliwa, cheti cha ndoa, birth certificate, marriage"),
                                        s("Immigration (Uhamiaji)", "Uhamiaji (Immigration)", "immigration, uhamiaji, passport, pasipoti, visa, work permit"),
                                        s("BRELA", "BRELA (Usajili wa Biashara)", "brela, usajili wa biashara, business license, trademark"),
                                        s("Courts (Mahakama)", "Mahakama", "court, mahakama, mahakama kuu, primary court, magistrate")
                                )),
                        t("Safety & Utilities", "Usalama na Huduma za Jamii",
                                "police, kituo cha polisi, fire, zimamoto, tanesco, dawasa, water, post office, posta",
                                List.of(
                                        s("Police Stations & Posts (Kituo cha Polisi)", "Kituo cha Polisi",
                                                "police, kituo cha polisi, polisi, ocd, central police, police post"),
                                        s("Fire & Rescue (Zimamoto)", "Zimamoto na Uokoaji", "fire, rescue, zimamoto, uokoaji, fire station"),
                                        s("TANESCO", "TANESCO (Umeme)", "tanesco, umeme, electricity office, luku office, power utility"),
                                        s("Water Authorities (DAWASA)", "DAWASA / Mamlaka za Maji", "dawasa, maji, water authority, auwsa, mwauwasa, duwasa"),
                                        s("Post Office (Posta)", "Posta (Post Office)", "post office, posta, ems, mail, parcel pickup, tpc")
                                )),
                        t("Transport Hubs", "Vituo vya Usafiri",
                                "stendi, bus terminal, brt, mwendokasi, train station, sgr, tazara, ferry, kivuko, airport, uwanja wa ndege",
                                List.of(
                                        s("Main Bus Terminals (Stendi)", "Stendi Kuu za Mabasi",
                                                "stendi, stendi ya basi, bus terminal, magufuli bus terminal, msamvu, nyegezi, nanenane, stand"),
                                        s("BRT / Mwendokasi Stations", "Vituo vya Mwendokasi (BRT)",
                                                "brt, mwendokasi, dart, kituo cha mwendokasi, rapid transit"),
                                        s("Train Stations (SGR / TAZARA)", "Vituo vya Treni (SGR / TAZARA)",
                                                "train station, sgr, tazara, trc, kituo cha treni, reli, railway"),
                                        s("Ferry Terminals (Kivuko)", "Kivuko / Feri", "ferry, kivuko, magogoni, kigamboni ferry, azam marine, port, bandari"),
                                        s("Airports", "Viwanja vya Ndege", "airport, uwanja wa ndege, jnia, kia, arusha airport, mwanza airport, flight")
                                ))
                )));

        // 5. Markets & Shopping Centers
        list.add(service(
                "Markets & Shopping Centers", "Masoko na Maduka Makubwa",
                "markets, soko, masoko, soko kuu, soko la samaki, ferry, mnada, machinga complex, shopping mall, mlimani city, aura mall, gsm mall, supermarket",
                List.of(
                        t("Public & Local Markets", "Masoko ya Umma",
                                "soko, masoko, soko kuu, kariakoo, soko la vyakula, mboga, soko la samaki, ferry, soko la jumla, mitumba",
                                List.of(
                                        s("Main Markets (Soko Kuu)", "Soko Kuu", "soko kuu, main market, kariakoo market, soko, central market"),
                                        s("Fresh Produce & Food Markets (Soko la Vyakula/Mboga)", "Soko la Vyakula na Mboga",
                                                "soko la vyakula, soko la mboga, ilala market, kisutu, produce market, fruits, vegetables"),
                                        s("Fish & Meat Markets (Soko la Samaki / Ferry)", "Soko la Samaki / Nyama (Ferry)",
                                                "soko la samaki, ferry fish market, soko la nyama, kivukoni, fish market"),
                                        s("Wholesale Markets (Soko la Jumla)", "Soko la Jumla", "soko la jumla, wholesale market, mabibo, tandika, buguruni"),
                                        s("Mitumba & Clothes Markets", "Masoko ya Mitumba na Nguo", "mitumba market, karume, soko la nguo, second hand market")
                                )),
                        t("Weekly & Open Markets (Minada)", "Minada na Masoko ya Wazi",
                                "mnada, minada, weekly market, cattle market, night market, soko la usiku, machinga complex",
                                List.of(
                                        s("Weekly Cattle/Goods Markets (Mnada)", "Mnada (Mifugo / Bidhaa)",
                                                "mnada, cattle market, weekly market, mnada wa pugu, auction market"),
                                        s("Street/Night Markets (Soko la Usiku / Machinga Complex)", "Soko la Usiku / Machinga Complex",
                                                "night market, soko la usiku, machinga complex, street market, open market")
                                )),
                        t("Malls & Plazas", "Maduka Makubwa (Malls & Plazas)",
                                "mall, shopping mall, plaza, mlimani city, aura mall, gsm mall, supermarket, hypermarket",
                                List.of(
                                        s("Shopping Malls (Mlimani City, Aura Mall, GSM Mall)", "Maduka Makubwa (Shopping Malls)",
                                                "shopping mall, mlimani city, aura mall, gsm mall, slipway, palm village, rock city mall"),
                                        s("Supermarkets & Hypermarkets", "Supermarkets",
                                                "supermarket, hypermarket, shoprite, tsn, village supermarket, shoppers, mini mart")
                                ))
                )));

        return list;
    }
}
