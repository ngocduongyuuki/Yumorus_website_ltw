package com.yumorus.wbh.config;

import com.yumorus.wbh.entity.*;
import com.yumorus.wbh.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * DU LIEU MAU cho phan he Guest + User (mo phong website ban nuoc hoa dang hoat dong).
 * - Bat mac dinh; tat bang app.storefront-seed.enabled=false trong application-secret.properties.
 * - Chi chay 1 lan: neu da co tai khoan shop mau dau tien thi bo qua. Khong xoa/sua du lieu co san.
 * Tao: 5 shop (vendor), ~100 san pham (anh trong static/images/perfumes), 10 khach hang + dia chi,
 * don hang DA GIAO (tao so luong da ban), danh gia (>= 50 ky tu), yeu thich, voucher cua shop.
 *
 * Tai khoan: shop.official@yumorus.local ... / Vendor@123 ; khach01@yumorus.local ... / Customer@123
 */
@Slf4j
@Component
@org.springframework.core.annotation.Order(200)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storefront-seed.enabled", havingValue = "true", matchIfMissing = true)
public class StorefrontDataSeeder implements ApplicationRunner {

    static final String MARKER_EMAIL = "shop.official@yumorus.local";
    static final String VENDOR_PASSWORD = "Vendor@123";
    static final String CUSTOMER_PASSWORD = "Customer@123";

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ProductReviewRepository productReviewRepository;
    private final WishlistRepository wishlistRepository;
    private final VoucherRepository voucherRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;

    private final Random rnd = new Random(20261218L);
    private final LocalDateTime now = LocalDateTime.now().withNano(0);

    // ------------------------------------------------------------------ du lieu goc

    /** {email, ten shop, mo ta, sdt, dia chi, ma voucher} */
    private static final String[][] SHOPS = {
            {"shop.official@yumorus.local", "YUMORUS Official Store",
                    "Cửa hàng chính hãng của YUMORUS – phân phối Dior, Chanel, YSL, Gucci, Versace. Đầy đủ hóa đơn, bảo hành đến giọt cuối cùng.",
                    "0862446828", "86 Lê Thánh Tôn, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh", "YUMO"},
            {"shop.niche@yumorus.local", "Maison Niche Sài Gòn",
                    "Chuyên nước hoa Niche cao cấp: Creed, MFK, Kilian, Le Labo, Roja, Tom Ford Private Blend. Tư vấn mùi hương 1-1.",
                    "0909123456", "12 Đồng Khởi, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh", "NICHE"},
            {"shop.nangtho@yumorus.local", "Nàng Thơ Perfume",
                    "Thế giới nước hoa nữ ngọt ngào, quyến rũ: Lancôme, Narciso Rodriguez, Gucci, Chanel, Armani.",
                    "0912345678", "45 Tràng Tiền, Phường Tràng Tiền, Quận Hoàn Kiếm, Hà Nội", "NANGTHO"},
            {"shop.gentleman@yumorus.local", "Gentleman Scent",
                    "Nước hoa nam lịch lãm cho quý ông công sở: Bvlgari, Armani, Hermès, Dolce & Gabbana, Versace.",
                    "0938765432", "210 Nguyễn Văn Linh, Phường Thạc Gián, Quận Thanh Khê, Đà Nẵng", "GENTLE"},
            {"shop.mini@yumorus.local", "Chiết & Mini Corner",
                    "Nước hoa chiết 10ml và mini size chính hãng – thử trước khi mua chai lớn, tiện mang theo mỗi ngày.",
                    "0977112233", "88 Nguyễn Trãi, Phường 3, Quận 5, TP. Hồ Chí Minh", "MINI"}
    };

    /** M=Nam, F=Nu, U=Unisex, N=Niche, C=Chiet & Mini */
    private static final Map<String, String> CATEGORY_NAMES = new LinkedHashMap<>();

    static {
        CATEGORY_NAMES.put("M", "Nước hoa Nam");
        CATEGORY_NAMES.put("F", "Nước hoa Nữ");
        CATEGORY_NAMES.put("U", "Nước hoa Unisex");
        CATEGORY_NAMES.put("N", "Nước hoa Niche");
        CATEGORY_NAMES.put("C", "Chiết & Mini");
    }

    /** {shopIndex, anh, ten, danh muc, gia, % giam} */
    private static final Object[][] PRODUCTS = {
            // ---- YUMORUS Official Store
            {0, "dior-sauvage-edp.jpg", "Dior Sauvage EDP 100ml", "M", 3650000, 5},
            {0, "dior-sauvage-edt.jpg", "Dior Sauvage EDT 100ml", "M", 3150000, 0},
            {0, "dior-sauvage-elixir.jpg", "Dior Sauvage Elixir 60ml", "M", 4250000, 0},
            {0, "dior-homme-intense-edp.webp", "Dior Homme Intense EDP 100ml", "M", 3550000, 10},
            {0, "dior-j-adore-edp.webp", "Dior J'adore EDP 100ml", "F", 3850000, 8},
            {0, "dior-miss-dior-edp.webp", "Dior Miss Dior EDP 100ml", "F", 3750000, 0},
            {0, "dior-miss-dior-blooming-bouquet.webp", "Dior Miss Dior Blooming Bouquet EDT 100ml", "F", 3250000, 12},
            {0, "chanel-bleu-de-chanel-edp.jpg", "Chanel Bleu de Chanel EDP 100ml", "M", 4150000, 0},
            {0, "chanel-bleu-de-chanel-parfum.jpg", "Chanel Bleu de Chanel Parfum 100ml", "M", 4650000, 5},
            {0, "chanel-coco-mademoiselle-edp.webp", "Chanel Coco Mademoiselle EDP 100ml", "F", 4250000, 0},
            {0, "chanel-no-5-edp.jpg", "Chanel N°5 EDP 100ml", "F", 4350000, 0},
            {0, "chanel-chance-eau-tendre-edp.jpg", "Chanel Chance Eau Tendre EDP 100ml", "F", 3950000, 7},
            {0, "chanel-allure-homme-sport.webp", "Chanel Allure Homme Sport EDT 100ml", "M", 3650000, 0},
            {0, "yves-saint-laurent-libre-edp.webp", "Yves Saint Laurent Libre EDP 90ml", "F", 3450000, 10},
            {0, "yves-saint-laurent-y-edp.jpg", "Yves Saint Laurent Y EDP 100ml", "M", 3250000, 6},
            {0, "yves-saint-laurent-black-opium.jpg", "Yves Saint Laurent Black Opium EDP 90ml", "F", 3350000, 0},
            {0, "yves-saint-laurent-la-nuit-de-lhomme-edt.jpg", "Yves Saint Laurent La Nuit de L'Homme EDT 100ml", "M", 2650000, 15},
            {0, "versace-eros-edt.webp", "Versace Eros EDT 100ml", "M", 2150000, 10},
            {0, "versace-bright-crystal.webp", "Versace Bright Crystal EDT 90ml", "F", 2050000, 0},
            {0, "gucci-guilty-pour-homme-edp.webp", "Gucci Guilty Pour Homme EDP 90ml", "M", 2750000, 0},
            {0, "gucci-bloom-edp.webp", "Gucci Bloom EDP 100ml", "F", 3050000, 5},
            // ---- Maison Niche Sai Gon
            {1, "creed-aventus.jpg", "Creed Aventus EDP 100ml", "M", 8950000, 0},
            {1, "creed-green-irish-tweed.jpg", "Creed Green Irish Tweed EDP 100ml", "M", 8250000, 5},
            {1, "creed-silver-mountain-water.jpg", "Creed Silver Mountain Water EDP 100ml", "U", 8150000, 0},
            {1, "creed-himalaya.jpg", "Creed Himalaya EDP 100ml", "M", 7850000, 10},
            {1, "creed-aventus-for-her.jpg", "Creed Aventus For Her EDP 75ml", "F", 7950000, 0},
            {1, "maison-francis-kurkdjian-mfk-baccarat-rouge-540-edp.webp", "Maison Francis Kurkdjian Baccarat Rouge 540 EDP 70ml", "N", 7650000, 0},
            {1, "maison-francis-kurkdjian-baccarat-rouge-540-extrait-de-parfum.jpg", "Maison Francis Kurkdjian Baccarat Rouge 540 Extrait 70ml", "N", 9850000, 5},
            {1, "maison-francis-kurkdjian-oud-satin-mood-edp.webp", "Maison Francis Kurkdjian Oud Satin Mood EDP 70ml", "N", 8450000, 0},
            {1, "maison-francis-kurkdjian-724-edp.webp", "Maison Francis Kurkdjian 724 EDP 70ml", "N", 6750000, 8},
            {1, "kilian-angels-share.jpg", "Kilian Angels' Share EDP 50ml", "N", 6950000, 0},
            {1, "kilian-good-girl-gone-bad.jpg", "Kilian Good Girl Gone Bad EDP 50ml", "F", 6850000, 0},
            {1, "kilian-black-phantom.jpg", "Kilian Black Phantom EDP 50ml", "N", 6950000, 10},
            {1, "kilian-roses-on-ice.jpg", "Kilian Roses On Ice EDP 50ml", "N", 6750000, 0},
            {1, "le-labo-santal-33.jpg", "Le Labo Santal 33 EDP 100ml", "N", 7250000, 0},
            {1, "le-labo-another-13.jpg", "Le Labo Another 13 EDP 100ml", "N", 7250000, 5},
            {1, "le-labo-the-noir-29.jpg", "Le Labo Thé Noir 29 EDP 100ml", "N", 7150000, 0},
            {1, "roja-elysium.jpg", "Roja Elysium Pour Homme Parfum 100ml", "M", 9450000, 0},
            {1, "roja-apex.jpg", "Roja Apex EDP 100ml", "N", 10500000, 7},
            {1, "roja-enigma-pour-homme.jpg", "Roja Enigma Pour Homme Parfum 100ml", "M", 9850000, 0},
            {1, "tom-ford-oud-wood.jpg", "Tom Ford Oud Wood EDP 100ml", "N", 7650000, 0},
            {1, "tom-ford-tobacco-vanille-edp.webp", "Tom Ford Tobacco Vanille EDP 100ml", "N", 7850000, 5},
            {1, "tom-ford-lost-cherry.jpg", "Tom Ford Lost Cherry EDP 50ml", "N", 7450000, 0},
            {1, "tom-ford-black-orchid.jpg", "Tom Ford Black Orchid EDP 100ml", "U", 4650000, 10},
            {1, "tom-ford-ombre-leather.jpg", "Tom Ford Ombré Leather EDP 100ml", "U", 4250000, 0},
            {1, "maison-margiela-replica-jazz-club-edt.jpg", "Maison Margiela Replica Jazz Club EDT 100ml", "U", 3450000, 10},
            {1, "maison-margiela-replica-by-the-fireplace-edt.webp", "Maison Margiela Replica By the Fireplace EDT 100ml", "U", 3450000, 0},
            // ---- Nang Tho Perfume
            {2, "lancome-la-vie-est-belle-edp.webp", "Lancôme La Vie Est Belle EDP 100ml", "F", 3150000, 12},
            {2, "lancome-idole-edp.webp", "Lancôme Idôle EDP 75ml", "F", 2950000, 0},
            {2, "lancome-tresor.jpg", "Lancôme Trésor EDP 100ml", "F", 2750000, 5},
            {2, "lancome-miracle-edp.webp", "Lancôme Miracle EDP 100ml", "F", 2450000, 0},
            {2, "lancome-la-nuit-tresor-edp.webp", "Lancôme La Nuit Trésor EDP 100ml", "F", 2850000, 10},
            {2, "narciso-rodriguez-for-her-edp.webp", "Narciso Rodriguez For Her EDP 100ml", "F", 2850000, 0},
            {2, "narciso-rodriguez-pure-musc-edp.webp", "Narciso Rodriguez Pure Musc For Her EDP 100ml", "F", 2950000, 8},
            {2, "narciso-poudree.webp", "Narciso Rodriguez Narciso Poudrée EDP 90ml", "F", 2850000, 0},
            {2, "narciso-rouge.webp", "Narciso Rodriguez Narciso Rouge EDP 90ml", "F", 2750000, 0},
            {2, "gucci-flora-gorgeous-gardenia-edp.webp", "Gucci Flora Gorgeous Gardenia EDP 100ml", "F", 2950000, 10},
            {2, "gucci-guilty-pour-femme-edp.webp", "Gucci Guilty Pour Femme EDP 90ml", "F", 2850000, 0},
            {2, "chanel-gabrielle-edp.webp", "Chanel Gabrielle EDP 100ml", "F", 3950000, 0},
            {2, "giorgio-armani-my-way-edp.webp", "Giorgio Armani My Way EDP 90ml", "F", 3150000, 5},
            {2, "giorgio-armani-si-edp.webp", "Giorgio Armani Sì EDP 100ml", "F", 3050000, 0},
            {2, "guerlain-mon-guerlain-edp.webp", "Guerlain Mon Guerlain EDP 100ml", "F", 2950000, 10},
            {2, "hermes-twilly-d-hermes-edp.webp", "Hermès Twilly d'Hermès EDP 85ml", "F", 3250000, 0},
            {2, "versace-crystal-noir-edp.webp", "Versace Crystal Noir EDP 90ml", "F", 2350000, 15},
            {2, "dolce-gabbana-d-g-light-blue-pour-femme-intense-edp.webp", "Dolce & Gabbana Light Blue Intense EDP 100ml", "F", 2650000, 0},
            // ---- Gentleman Scent
            {3, "bvlgari-man-in-black-edp.webp", "Bvlgari Man In Black EDP 100ml", "M", 2850000, 10},
            {3, "bvlgari-aqva-pour-homme-edt.webp", "Bvlgari Aqva Pour Homme EDT 100ml", "M", 2250000, 0},
            {3, "giorgio-armani-acqua-di-gio-profondo-edp.webp", "Giorgio Armani Acqua di Giò Profondo EDP 125ml", "M", 3150000, 5},
            {3, "giorgio-armani-code-parfum.webp", "Giorgio Armani Code Parfum 110ml", "M", 3350000, 0},
            {3, "hermes-terre-d-hermes-edt.webp", "Hermès Terre d'Hermès EDT 100ml", "M", 2950000, 0},
            {3, "hermes-h24-edt.webp", "Hermès H24 EDT 100ml", "M", 3050000, 8},
            {3, "dolce-gabbana-light-blue-eau-intense-pour-homme-edp.webp", "Dolce & Gabbana Light Blue Eau Intense Pour Homme EDP 100ml", "M", 2550000, 10},
            {3, "dolce-gabbana-k-edp-for-men.webp", "Dolce & Gabbana K EDP 100ml", "M", 2650000, 0},
            {3, "calvin-klein-ck-one-edt.webp", "Calvin Klein CK One EDT 200ml", "U", 1350000, 15},
            {3, "calvin-klein-eternity-for-men-edp.webp", "Calvin Klein Eternity For Men EDP 100ml", "M", 1650000, 0},
            {3, "versace-dylan-blue-pour-homme-edt.jpg", "Versace Dylan Blue Pour Homme EDT 100ml", "M", 2150000, 5},
            {3, "versace-pour-homme-edt.webp", "Versace Pour Homme EDT 100ml", "M", 1950000, 0},
            {3, "guerlain-l-homme-ideal-edp.webp", "Guerlain L'Homme Idéal EDP 100ml", "M", 2750000, 0},
            {3, "narciso-rodriguez-for-him-bleu-noir-edp.webp", "Narciso Rodriguez For Him Bleu Noir EDP 100ml", "M", 2650000, 12},
            {3, "dior-fahrenheit-edt.webp", "Dior Fahrenheit EDT 100ml", "M", 2950000, 0},
            {3, "chanel-egoiste-platinum-edt.webp", "Chanel Égoïste Platinum EDT 100ml", "M", 3350000, 0},
            {3, "yves-saint-laurent-ysl-kouros-edt.webp", "Yves Saint Laurent Kouros EDT 100ml", "M", 2450000, 10},
            {3, "gucci-guilty-black-pour-homme-edt.webp", "Gucci Guilty Black Pour Homme EDT 90ml", "M", 2350000, 0},
            // ---- Chiet & Mini Corner
            {4, "dior-sauvage-edp-chiet.webp", "Dior Sauvage EDP Chiết 10ml", "C", 450000, 0},
            {4, "chanel-bleu-de-chanel-edp-chiet.webp", "Chanel Bleu de Chanel EDP Chiết 10ml", "C", 480000, 0},
            {4, "creed-aventus-edp-chiet.jpg", "Creed Aventus EDP Chiết 10ml", "C", 950000, 5},
            {4, "maison-francis-kurkdjian-baccarat-rouge-540-extrait-de-parfum-chiet.webp", "Maison Francis Kurkdjian Baccarat Rouge 540 Extrait Chiết 10ml", "C", 1150000, 0},
            {4, "le-labo-santal-33-chiet.jpg", "Le Labo Santal 33 Chiết 10ml", "C", 890000, 0},
            {4, "tom-ford-oud-wood-chiet.jpg", "Tom Ford Oud Wood Chiết 10ml", "C", 850000, 10},
            {4, "kilian-angels-share-chiet.webp", "Kilian Angels' Share Chiết 10ml", "C", 990000, 0},
            {4, "yves-saint-laurent-libre-edp-chiet.webp", "Yves Saint Laurent Libre EDP Chiết 10ml", "C", 420000, 0},
            {4, "lancome-la-vie-est-belle-edp-chiet.webp", "Lancôme La Vie Est Belle EDP Chiết 10ml", "C", 390000, 5},
            {4, "versace-eros-edt-chiet.webp", "Versace Eros EDT Chiết 10ml", "C", 320000, 0},
            {4, "dior-sauvage-edp-mini.jpg", "Dior Sauvage EDP Mini 10ml", "C", 650000, 0},
            {4, "chanel-no-5-edp-mini.jpg", "Chanel N°5 EDP Mini 7.5ml", "C", 690000, 0},
            {4, "yves-saint-laurent-black-opium-edp-mini.jpg", "Yves Saint Laurent Black Opium Mini 7.5ml", "C", 550000, 8},
            {4, "gucci-bloom-mini.jpg", "Gucci Bloom Mini 5ml", "C", 490000, 0},
            {4, "narciso-rodriguez-for-her-edp-mini.jpg", "Narciso Rodriguez For Her EDP Mini 7.5ml", "C", 520000, 0},
            {4, "tom-ford-black-orchid-mini.jpg", "Tom Ford Black Orchid Mini 4ml", "C", 590000, 0},
            {4, "hermes-terre-d-hermes-edt-10ml.jpg", "Hermès Terre d'Hermès EDT 10ml", "C", 620000, 0},
            {4, "versace-bright-crystal-mini.jpg", "Versace Bright Crystal Mini 5ml", "C", 350000, 10},
    };

    /** {email, ho ten, sdt, tinh/thanh, quan/huyen, phuong/xa, dia chi chi tiet} */
    private static final String[][] CUSTOMERS = {
            {"khach01@yumorus.local", "Nguyễn Minh Anh", "0901111001", "TP. Hồ Chí Minh", "Quận 3", "Phường Võ Thị Sáu", "125 Nam Kỳ Khởi Nghĩa"},
            {"khach02@yumorus.local", "Trần Hoàng Long", "0901111002", "Hà Nội", "Quận Cầu Giấy", "Phường Dịch Vọng", "18 Trần Thái Tông"},
            {"khach03@yumorus.local", "Lê Thảo Vy", "0901111003", "Đà Nẵng", "Quận Hải Châu", "Phường Thạch Thang", "56 Bạch Đằng"},
            {"khach04@yumorus.local", "Phạm Quốc Bảo", "0901111004", "TP. Hồ Chí Minh", "TP. Thủ Đức", "Phường Linh Trung", "1 Võ Văn Ngân"},
            {"khach05@yumorus.local", "Võ Ngọc Hân", "0901111005", "Cần Thơ", "Quận Ninh Kiều", "Phường An Hòa", "33 Mậu Thân"},
            {"khach06@yumorus.local", "Đặng Gia Huy", "0901111006", "Hải Phòng", "Quận Lê Chân", "Phường An Biên", "77 Tô Hiệu"},
            {"khach07@yumorus.local", "Bùi Khánh Linh", "0901111007", "TP. Hồ Chí Minh", "Quận 7", "Phường Tân Phong", "15 Nguyễn Lương Bằng"},
            {"khach08@yumorus.local", "Hoàng Đức Thịnh", "0901111008", "Khánh Hòa", "TP. Nha Trang", "Phường Lộc Thọ", "20 Trần Phú"},
            {"khach09@yumorus.local", "Ngô Phương Thảo", "0901111009", "Hà Nội", "Quận Đống Đa", "Phường Láng Hạ", "90 Thái Hà"},
            {"khach10@yumorus.local", "Đỗ Thành Nam", "0901111010", "Bình Dương", "TP. Thủ Dầu Một", "Phường Phú Hòa", "250 Đại lộ Bình Dương"}
    };

    private static final String[] REVIEWS_5 = {
            "Mùi thơm cực kỳ sang, lưu hương trên da hơn 8 tiếng. Đóng gói kỹ, có hóa đơn đầy đủ, shop tư vấn nhiệt tình.",
            "Hàng chính hãng, check mã vạch chuẩn. Mình xịt đi làm được đồng nghiệp khen liên tục, chắc chắn sẽ mua lại.",
            "Giao hàng nhanh, hộp còn nguyên seal. Mùi hương đúng như mô tả, rất đáng tiền so với mua ở trung tâm thương mại.",
            "Lần thứ hai mua ở shop này, vẫn hài lòng như lần đầu. Chai đẹp, vòi xịt mịn, độ tỏa hương vừa phải rất dễ chịu.",
            "Mua làm quà sinh nhật cho người yêu, bạn ấy thích lắm. Shop gói quà miễn phí và viết thiệp tay rất tinh tế."
    };
    private static final String[] REVIEWS_4 = {
            "Mùi thơm dễ chịu, hợp đi làm văn phòng. Lưu hương khoảng 5-6 tiếng, hơi tiếc là độ tỏa không quá xa nhưng vẫn ổn.",
            "Sản phẩm chính hãng, đóng gói cẩn thận. Giao hàng chậm hơn dự kiến một ngày nhưng shop có nhắn tin báo trước.",
            "Hương đầu hơi gắt nhưng khoảng 15 phút sau dịu lại rất thơm. Giá tốt hơn nhiều nơi khác, sẽ ủng hộ shop tiếp."
    };
    private static final String[] REVIEWS_3 = {
            "Mùi khá ổn nhưng không hợp gu mình lắm, hơi ngọt so với mong đợi. Hàng thì chuẩn chính hãng, đóng gói tốt.",
            "Lưu hương trên da mình chỉ khoảng 3-4 tiếng, phải xịt lại vào buổi chiều. Shop hỗ trợ đổi trả nhanh chóng."
    };

    // ------------------------------------------------------------------

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail(MARKER_EMAIL)) {
            return;
        }
        long start = System.currentTimeMillis();

        Map<String, Category> categories = seedCategories();
        List<Shop> shops = seedShops();
        List<Product> products = seedProducts(shops, categories);
        List<User> customers = seedCustomers();
        int orders = seedDeliveredOrders(customers, products);
        seedWishlists(customers, products);
        seedVouchers(shops);

        log.info("[StorefrontDataSeeder] Đã tạo dữ liệu mẫu: {} shop, {} sản phẩm, {} khách hàng, {} đơn đã giao ({} ms). "
                        + "Vendor: {} / {} ; Khách: khach01@yumorus.local / {}",
                shops.size(), products.size(), customers.size(), orders, System.currentTimeMillis() - start,
                MARKER_EMAIL, VENDOR_PASSWORD, CUSTOMER_PASSWORD);
    }

    private Map<String, Category> seedCategories() {
        Map<String, Category> map = new HashMap<>();
        CATEGORY_NAMES.forEach((key, name) -> map.put(key, categoryRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> categoryRepository.save(Category.builder().name(name).build()))));
        return map;
    }

    private List<Shop> seedShops() {
        String hash = passwordEncoder.encode(VENDOR_PASSWORD);
        List<Shop> shops = new ArrayList<>();
        String[] owners = {"Ngô Thanh Tâm", "Lý Gia Bảo", "Trịnh Mai Phương", "Phan Đức Mạnh", "Châu Ngọc Trâm"};
        for (int i = 0; i < SHOPS.length; i++) {
            String[] s = SHOPS[i];
            User vendor = userRepository.save(User.builder().email(s[0]).password(hash).fullName(owners[i])
                    .phone(s[3]).role(Role.VENDOR).enabled(true).build());
            String name = shopRepository.existsByNameIgnoreCase(s[1]) ? s[1] + " " + (i + 1) : s[1];
            shops.add(shopRepository.save(Shop.builder().owner(vendor).name(name).description(s[2]).phone(s[3])
                    .address(s[4]).logoUrl("/images/yumorus-logo-transparent.png")
                    .bannerUrl(i % 2 == 0 ? "/images/perfumes/hero-banner.jpg" : "/images/perfumes/story-banner.jpg")
                    .status(ShopStatus.ACTIVE).build()));
        }
        return shops;
    }

    private List<Product> seedProducts(List<Shop> shops, Map<String, Category> categories) {
        List<Product> list = new ArrayList<>();
        for (int i = 0; i < PRODUCTS.length; i++) {
            Object[] it = PRODUCTS[i];
            int shopIdx = (int) it[0];
            String cat = (String) it[3];
            int stock = (i % 37 == 13) ? 0 : 12 + rnd.nextInt(110); // vai san pham het hang
            list.add(productRepository.save(Product.builder()
                    .shop(shops.get(shopIdx))
                    .category(categories.get(cat))
                    .name((String) it[2])
                    .description(describe((String) it[2], cat))
                    .sku(String.format("YM-%d-%03d", shopIdx + 1, i + 1))
                    .price(BigDecimal.valueOf(((Number) it[4]).longValue()))
                    .discount((Integer) it[5])
                    .quantity(stock)
                    .stockQuantity(stock)
                    .imageLocation("/images/perfumes/" + it[1])
                    .dateCreated(now.minusDays(2 + rnd.nextInt(200)).minusHours(rnd.nextInt(24)))
                    .build()));
        }
        return list;
    }

    private List<User> seedCustomers() {
        String hash = passwordEncoder.encode(CUSTOMER_PASSWORD);
        List<User> list = new ArrayList<>();
        for (String[] c : CUSTOMERS) {
            User u = userRepository.save(User.builder().email(c[0]).password(hash).fullName(c[1]).phone(c[2])
                    .role(Role.USER).enabled(true).build());
            addressRepository.save(Address.builder().user(u).receiverName(c[1]).phone(c[2]).province(c[3])
                    .district(c[4]).ward(c[5]).detailAddress(c[6]).defaultAddress(true).build());
            list.add(u);
        }
        // Khach 01 co them dia chi co quan (de test chon dia chi khi thanh toan)
        addressRepository.save(Address.builder().user(list.get(0)).receiverName(CUSTOMERS[0][1] + " (Công ty)")
                .phone(CUSTOMERS[0][2]).province("TP. Hồ Chí Minh").district("Quận 1").ward("Phường Bến Nghé")
                .detailAddress("Tầng 12, Bitexco, 2 Hải Triều").defaultAddress(false).build());
        return list;
    }

    /** Tao don DA GIAO de san pham co so luong da ban thuc te; kem danh gia cho san pham da mua. */
    private int seedDeliveredOrders(List<User> customers, List<Product> products) {
        Map<Long, Integer> remaining = new LinkedHashMap<>();
        for (Product p : products) {
            int target = (int) Math.round(Math.pow(rnd.nextDouble(), 1.5) * 85); // ~3/4 san pham ban > 10
            remaining.put(p.getId(), target);
        }
        Map<Long, Product> byId = new HashMap<>();
        products.forEach(p -> byId.put(p.getId(), p));
        Set<String> reviewed = new HashSet<>();
        Map<Long, BigDecimal> spent = new HashMap<>();
        BigDecimal fee = new BigDecimal("30000");
        int orderCount = 0;

        for (Product p : products) {
            while (remaining.get(p.getId()) > 0) {
                User customer = customers.get(rnd.nextInt(customers.size()));
                String[] info = CUSTOMERS[customers.indexOf(customer)];
                LocalDateTime ordered = randomAfter(p.getDateCreated());

                List<Product> lines = new ArrayList<>();
                lines.add(p);
                if (rnd.nextInt(10) < 3) { // 30% don mua them 1 san pham khac cua cung shop
                    products.stream()
                            .filter(o -> o != p && o.getShop() == p.getShop() && remaining.get(o.getId()) > 0
                                    && !o.getDateCreated().isAfter(ordered))
                            .findAny().ifPresent(lines::add);
                }

                String[] name = splitName(info[1]);
                Order order = Order.builder()
                        .user(customer).shop(p.getShop())
                        .firstName(name[1]).lastName(name[0]).email(customer.getEmail()).phone(info[2])
                        .address(info[6] + ", " + info[5] + ", " + info[4]).country("Việt Nam")
                        .province(info[3]).shippingProvince(info[3])
                        .dateOrdered(ordered).shippingFee(fee)
                        .paymentMethod(rnd.nextInt(3) == 0 ? "VNPAY" : "COD")
                        .orderStatus(OrderStatus.DELIVERED)
                        .completedDate(min(ordered.plusDays(2 + rnd.nextInt(3)), now.minusHours(1)))
                        .totalCost(BigDecimal.ZERO)
                        .build();

                BigDecimal subtotal = BigDecimal.ZERO;
                for (Product line : lines) {
                    int left = remaining.get(line.getId());
                    int qty = Math.min(left, 1 + rnd.nextInt(rnd.nextInt(4) == 0 ? 4 : 2));
                    remaining.put(line.getId(), left - qty);
                    BigDecimal unit = line.getPriceAfterDiscount();
                    subtotal = subtotal.add(unit.multiply(BigDecimal.valueOf(qty)));
                    order.getOrderDetails().add(OrderDetail.builder().order(order).product(byId.get(line.getId()))
                            .quantity(qty).unitPrice(unit).discount(line.getDiscount()).build());
                }
                order.setTotalCost(subtotal.add(fee));
                orderRepository.save(order);
                orderCount++;
                spent.merge(customer.getId(), order.getTotalCost(), BigDecimal::add);

                for (Product line : lines) {
                    String key = customer.getId() + "-" + line.getId();
                    if (rnd.nextInt(100) < 45 && reviewed.add(key)) {
                        seedReview(customer, line, order.getCompletedDate());
                    }
                }
            }
        }

        // Tong chi tieu -> hang thanh vien
        for (User u : customers) {
            BigDecimal total = spent.getOrDefault(u.getId(), BigDecimal.ZERO);
            u.setTotalOrderValue(total);
            u.setTier(total.compareTo(new BigDecimal("10000000")) >= 0 ? "VIP" : "Regular");
            userRepository.save(u);
        }
        return orderCount;
    }

    private void seedReview(User customer, Product product, LocalDateTime deliveredAt) {
        int roll = rnd.nextInt(100);
        int rating = roll < 58 ? 5 : (roll < 88 ? 4 : 3);
        String[] pool = rating == 5 ? REVIEWS_5 : (rating == 4 ? REVIEWS_4 : REVIEWS_3);
        productReviewRepository.save(ProductReview.builder()
                .product(product).user(customer)
                .userName(customer.getFullName()).userEmail(customer.getEmail())
                .rating(rating).comment(pool[rnd.nextInt(pool.length)])
                .verifiedPurchase(true)
                .createdAt(min(deliveredAt.plusDays(1 + rnd.nextInt(5)), now.minusMinutes(30)))
                .build());
    }

    private void seedWishlists(List<User> customers, List<Product> products) {
        for (User u : customers) {
            Set<Integer> picked = new HashSet<>();
            int n = 6 + rnd.nextInt(14);
            while (picked.size() < n) {
                // uu tien san pham dau danh sach (hang hot) de co chenh lech luot thich
                int idx = (int) (Math.pow(rnd.nextDouble(), 1.7) * products.size());
                if (picked.add(idx)) {
                    wishlistRepository.save(Wishlist.builder().user(u).product(products.get(idx))
                            .createdAt(now.minusDays(rnd.nextInt(60))).build());
                }
            }
        }
    }

    private void seedVouchers(List<Shop> shops) {
        for (int i = 0; i < shops.size(); i++) {
            Shop shop = shops.get(i);
            String prefix = SHOPS[i][5];
            voucherRepository.save(Voucher.builder().shop(shop).code(prefix + "10")
                    .description("Giảm 10% tối đa 300.000đ cho đơn từ 1.000.000đ")
                    .discountType(DiscountType.PERCENT).discountValue(BigDecimal.TEN)
                    .minOrderValue(new BigDecimal("1000000")).maxDiscount(new BigDecimal("300000"))
                    .quantity(500).usedCount(0).startDate(now.minusDays(10)).endDate(now.plusYears(1))
                    .active(true).build());
            voucherRepository.save(Voucher.builder().shop(shop).code(prefix + "50K")
                    .description("Giảm 50.000đ cho đơn từ 500.000đ")
                    .discountType(DiscountType.FIXED).discountValue(new BigDecimal("50000"))
                    .minOrderValue(new BigDecimal("500000")).maxDiscount(null)
                    .quantity(300).usedCount(0).startDate(now.minusDays(10)).endDate(now.plusMonths(6))
                    .active(true).build());
        }
    }

    // ------------------------------------------------------------------ tien ich

    private static String describe(String name, String cat) {
        String style = switch (cat) {
            case "M" -> "nam tính, lịch lãm với tầng hương gỗ và gia vị ấm, phù hợp đi làm, hẹn hò và các buổi tiệc tối";
            case "F" -> "nữ tính, quyến rũ với tầng hương hoa cỏ ngọt ngào, phù hợp dạo phố, hẹn hò và những dịp đặc biệt";
            case "U" -> "tinh tế, phi giới tính, dễ dùng cho cả nam và nữ trong mọi hoàn cảnh";
            case "N" -> "độc bản, sang trọng theo phong cách Niche, tạo dấu ấn riêng biệt khó trộn lẫn";
            default -> "được chiết/đóng mini từ chai chính hãng, tiện mang theo và lý tưởng để trải nghiệm trước khi mua chai lớn";
        };
        return name + " mang phong cách " + style + ". Độ lưu hương 6–8 tiếng, tỏa hương vừa phải. "
                + "Cam kết 100% chính hãng, đầy đủ hóa đơn và bảo hành đến giọt cuối cùng.";
    }

    private LocalDateTime randomAfter(LocalDateTime from) {
        long minutes = java.time.Duration.between(from, now.minusDays(1)).toMinutes();
        if (minutes <= 0) return now.minusDays(1);
        return from.plusMinutes((long) (rnd.nextDouble() * minutes));
    }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    /** "Nguyen Minh Anh" -> {"Nguyen Minh", "Anh"} */
    private static String[] splitName(String full) {
        int i = full.lastIndexOf(' ');
        return i < 0 ? new String[]{full, full} : new String[]{full.substring(0, i), full.substring(i + 1)};
    }
}
