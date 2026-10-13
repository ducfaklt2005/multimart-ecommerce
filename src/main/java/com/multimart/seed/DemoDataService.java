package com.multimart.seed;

import com.multimart.model.*;
import com.multimart.model.enums.*;
import com.multimart.repository.*;
import com.multimart.service.SettingService;
import com.multimart.util.CodeGenerator;
import com.multimart.util.SlugUtil;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Sinh dữ liệu demo cho sàn: 1 admin, 8 shop, 6 khách, ~70 sản phẩm, voucher, banner, ~45 đơn hàng trong 30 ngày gần nhất.
 */
@Service
@RequiredArgsConstructor
public class DemoDataService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ShopRepository shopRepository;
    private final ProductRepository productRepository;
    private final VoucherRepository voucherRepository;
    private final BannerRepository bannerRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final CustomerWalletTransactionRepository customerWalletTransactionRepository;
    private final ShopFollowRepository shopFollowRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final NotificationRepository notificationRepository;
    private final SettingService settingService;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    private final Random random = new Random(20260921);
    private final Map<String, Category> categories = new HashMap<>();
    private final Map<String, Shop> shops = new LinkedHashMap<>();
    private final List<Product> products = new ArrayList<>();
    private final List<User> customers = new ArrayList<>();

    @Transactional
    public void seed() {
        seedSettings();
        User admin = user("admin@multimart.vn", "admin123", "Quản trị viên MultiMart", "0900000001", Role.ADMIN, Role.CUSTOMER);
        seedCategories();
        seedShops();
        seedProducts();
        seedVouchers();
        seedBanners();
        seedCustomers();
        seedOrdersAndReviews();
        seedSocial();
        refreshStats();
        notificationRepository.save(notif(admin, NotificationType.SYSTEM, "Chào mừng quản trị viên",
                "Dữ liệu demo đã được khởi tạo. Hãy khám phá dashboard!", "/admin"));
        entityManager.flush();
    }

    // ------------------------------------------------------------------ settings

    private void seedSettings() {
        settingService.set(SettingService.SITE_NAME, "MultiMart");
        settingService.set(SettingService.COMMISSION_RATE, "5");
        settingService.set(SettingService.SHIPPING_FEE, "30000");
        settingService.set(SettingService.FREE_SHIP_THRESHOLD, "500000");
        settingService.set(SettingService.HOTLINE, "1900 6868");
        settingService.set(SettingService.SUPPORT_EMAIL, "hotro@multimart.vn");
        settingService.set(SettingService.ADDRESS, "Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội");
    }

    // ------------------------------------------------------------------ users

    private User user(String email, String password, String fullName, String phone, Role... roles) {
        User u = new User();
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(password));
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setEnabled(true);
        u.getRoles().addAll(Arrays.asList(roles));
        return userRepository.save(u);
    }

    private void seedCustomers() {
        String[][] data = {
                {"customer@multimart.vn", "Nguyễn Minh Anh", "0912345678", "Hà Nội", "Phường Bách Khoa", "Số 12 ngõ 30 Tạ Quang Bửu"},
                {"customer2@multimart.vn", "Trần Quốc Bảo", "0987654321", "TP. Hồ Chí Minh", "Phường Bến Thành", "45 Lê Lợi"},
                {"customer3@multimart.vn", "Lê Thu Hà", "0905123456", "Đà Nẵng", "Phường Hải Châu", "120 Nguyễn Văn Linh"},
                {"customer4@multimart.vn", "Phạm Đức Long", "0978112233", "Hải Phòng", "Phường Lê Chân", "88 Tô Hiệu"},
                {"customer5@multimart.vn", "Hoàng Yến Nhi", "0966554433", "Cần Thơ", "Phường Ninh Kiều", "23 Trần Hưng Đạo"},
                {"customer6@multimart.vn", "Vũ Thành Đạt", "0933221100", "Huế", "Phường Thuận Hóa", "5 Lê Lợi"},
        };
        for (String[] d : data) {
            User u = user(d[0], "123456", d[1], d[2], Role.CUSTOMER);
            BigDecimal initTopUp = "customer@multimart.vn".equals(d[0])
                    ? BigDecimal.valueOf(15000000)
                    : BigDecimal.valueOf(5000000);
            u.setWalletBalance(initTopUp);
            userRepository.save(u);

            CustomerWalletTransaction topupTx = new CustomerWalletTransaction();
            topupTx.setUser(u);
            topupTx.setType(CustomerWalletTxType.TOPUP);
            topupTx.setAmount(initTopUp);
            topupTx.setBalanceAfter(initTopUp);
            topupTx.setBankName("Vietcombank");
            topupTx.setBankAccount("****9900");
            topupTx.setDescription("Nạp tiền từ ngân hàng Vietcombank (****9900)");
            topupTx.setReference("NAP" + CodeGenerator.checkoutGroup().substring(0, 8).toUpperCase());
            topupTx = customerWalletTransactionRepository.save(topupTx);
            topupTx.setCreatedAt(LocalDateTime.now().minusDays(35));

            Address a = new Address();
            a.setUser(u);
            a.setRecipientName(d[1]);
            a.setPhone(d[2]);
            a.setProvince(d[3]);
            a.setWard(d[4]);
            a.setDetail(d[5]);
            a.setDefaultAddress(true);
            addressRepository.save(a);
            customers.add(u);
        }
        // Thêm địa chỉ thứ 2 cho khách hàng chính
        Address office = new Address();
        office.setUser(customers.get(0));
        office.setRecipientName("Nguyễn Minh Anh (Văn phòng)");
        office.setPhone("0912345678");
        office.setProvince("Hà Nội");
        office.setWard("Phường Cửa Nam");
        office.setDetail("Tầng 8, Tòa nhà 25T2 Hoàng Đạo Thúy");
        addressRepository.save(office);
    }

    // ------------------------------------------------------------------ categories

    private void seedCategories() {
        Object[][] roots = {
                {"Điện thoại & Phụ kiện", "bi-phone", new String[]{"Điện thoại", "Tai nghe", "Sạc & Cáp", "Ốp lưng"}},
                {"Máy tính & Laptop", "bi-laptop", new String[]{"Laptop", "Màn hình", "Bàn phím & Chuột", "Linh kiện"}},
                {"Thời trang nam", "bi-person", new String[]{"Áo nam", "Quần nam", "Phụ kiện nam"}},
                {"Thời trang nữ", "bi-bag-heart", new String[]{"Váy đầm", "Áo nữ", "Quần nữ", "Túi xách"}},
                {"Giày dép", "bi-bag", new String[]{"Giày thể thao", "Giày da", "Dép & Sandal"}},
                {"Đồng hồ & Trang sức", "bi-watch", new String[]{"Đồng hồ thông minh", "Đồng hồ thời trang", "Trang sức"}},
                {"Nhà cửa & Đời sống", "bi-house-heart", new String[]{"Đồ gia dụng", "Nội thất", "Trang trí", "Chăn ga gối"}},
                {"Sắc đẹp", "bi-droplet-half", new String[]{"Chăm sóc da", "Trang điểm", "Nước hoa", "Chăm sóc tóc"}},
                {"Sách & Văn phòng phẩm", "bi-book", new String[]{"Sách kỹ năng", "Sách văn học", "Sách công nghệ", "Văn phòng phẩm"}},
                {"Thể thao & Du lịch", "bi-bicycle", new String[]{"Dụng cụ thể thao", "Vali & Balo", "Xe đạp"}},
                {"Mẹ & Bé", "bi-emoji-smile", new String[]{"Đồ chơi", "Đồ dùng cho bé", "Thời trang trẻ em"}},
                {"Thực phẩm & Đặc sản", "bi-cup-hot", new String[]{"Cà phê & Trà", "Bánh kẹo", "Đặc sản vùng miền"}},
        };
        int order = 0;
        for (Object[] r : roots) {
            Category root = new Category();
            root.setName((String) r[0]);
            root.setSlug(SlugUtil.toSlug((String) r[0]));
            root.setIcon((String) r[1]);
            root.setSortOrder(order++);
            root = categoryRepository.save(root);
            categories.put(root.getName(), root);
            int childOrder = 0;
            for (String childName : (String[]) r[2]) {
                Category c = new Category();
                c.setName(childName);
                c.setSlug(SlugUtil.uniqueSlug(childName, categoryRepository::existsBySlug));
                c.setParent(root);
                c.setSortOrder(childOrder++);
                categories.put(childName, categoryRepository.save(c));
            }
        }
    }

    // ------------------------------------------------------------------ shops

    private void seedShops() {
        Object[][] data = {
                {"techzone", "seller1@multimart.vn", "Trần Văn Kỹ", "TechZone Store", "Chuyên điện thoại, laptop, phụ kiện công nghệ chính hãng. Bảo hành 12 tháng, đổi mới 30 ngày.", "0281234567", "Quận 1, TP. Hồ Chí Minh", 4820L, 2150},
                {"fashionista", "seller2@multimart.vn", "Ngô Thị Mai", "Fashionista", "Thời trang nam nữ hiện đại, cập nhật xu hướng mỗi tuần. Freeship đơn từ 500k.", "0241234567", "Hoàn Kiếm, Hà Nội", 3210L, 1740},
                {"homeliving", "seller3@multimart.vn", "Lý Hoàng Nam", "HomeLiving", "Đồ gia dụng, nội thất và trang trí nhà cửa – nâng tầm không gian sống.", "0236123456", "Hải Châu, Đà Nẵng", 1560L, 860},
                {"bookworm", "seller4@multimart.vn", "Đỗ Thu Trang", "BookWorm", "Nhà sách online: sách kỹ năng, văn học, công nghệ, văn phòng phẩm. Giao nhanh 2h nội thành.", "0243456789", "Đống Đa, Hà Nội", 2890L, 1230},
                {"sportmax", "seller5@multimart.vn", "Bùi Anh Tuấn", "SportMax", "Dụng cụ thể thao, phụ kiện gym, xe đạp và đồ du lịch chính hãng.", "0287654321", "Quận 7, TP. Hồ Chí Minh", 980L, 540},
                {"beautyhouse", "seller6@multimart.vn", "Phan Ngọc Linh", "Beauty House", "Mỹ phẩm chính hãng Hàn – Nhật – Âu Mỹ, tem phụ đầy đủ, hoàn tiền 200% nếu phát hiện hàng giả.", "0244567890", "Cầu Giấy, Hà Nội", 2670L, 1980},
                {"kidsfamily", "seller7@multimart.vn", "Trịnh Văn Hòa", "Kids & Family", "Đồ chơi, đồ dùng và thời trang cho bé – an toàn, được kiểm định.", "0225123456", "Lê Chân, Hải Phòng", 720L, 410},
                {"dacsanviet", "seller8@multimart.vn", "Huỳnh Kim Ngân", "Đặc Sản Việt", "Cà phê, trà, bánh kẹo và đặc sản ba miền – chuẩn vị quê nhà.", "0292123456", "Ninh Kiều, Cần Thơ", 1330L, 690},
        };
        for (Object[] d : data) {
            User owner = user((String) d[1], "123456", (String) d[2], (String) d[5], Role.SELLER, Role.CUSTOMER);
            Shop s = new Shop();
            s.setOwner(owner);
            s.setName((String) d[3]);
            s.setSlug(SlugUtil.toSlug((String) d[3]));
            s.setDescription((String) d[4]);
            s.setPhone((String) d[5]);
            s.setEmail((String) d[1]);
            s.setAddress((String) d[6]);
            s.setBanner("/images/demo/shops/" + d[0] + ".jpg");
            s.setStatus(ShopStatus.ACTIVE);
            s.setApprovedAt(LocalDateTime.now().minusDays(120));
            s.setSoldCount((Long) d[7]);
            s.setFollowerCount((Integer) d[8]);
            s.setBankName("Vietcombank");
            s.setBankAccountNumber("00110" + (1000000 + random.nextInt(9000000)));
            s.setBankAccountName(((String) d[2]).toUpperCase());
            s = shopRepository.save(s);
            s.setCreatedAt(LocalDateTime.now().minusDays(120 + random.nextInt(60)));
            shops.put((String) d[0], s);
        }
        // Một shop chờ duyệt để demo chức năng duyệt
        User pendingOwner = user("seller9@multimart.vn", "123456", "Lương Thị Hồng", "0912000999", Role.CUSTOMER);
        Shop pending = new Shop();
        pending.setOwner(pendingOwner);
        pending.setName("Hồng Phát Mobile");
        pending.setSlug("hong-phat-mobile");
        pending.setDescription("Cửa hàng điện thoại xách tay, phụ kiện giá tốt.");
        pending.setPhone("0912000999");
        pending.setAddress("Thanh Xuân, Hà Nội");
        pending.setStatus(ShopStatus.PENDING);
        shopRepository.save(pending);
    }

    // ------------------------------------------------------------------ products

    private void seedProducts() {
        // shopKey | category | name | brand | price | salePrice | stock | sold | imageKey | featured
        Object[][] data = {
                {"techzone", "Điện thoại", "iPhone 15 Pro Max 256GB - Chính hãng VN/A", "Apple", 29990000, 27490000, 25, 412, "iphone-15-pro-max", true},
                {"techzone", "Điện thoại", "Samsung Galaxy S24 Ultra 12GB/256GB", "Samsung", 26990000, 23990000, 18, 268, "samsung-galaxy-s24-ultra", true},
                {"techzone", "Điện thoại", "Xiaomi Redmi Note 13 Pro 8GB/256GB", "Xiaomi", 6990000, 5990000, 60, 731, "xiaomi-redmi-note-13-pro", false},
                {"techzone", "Tai nghe", "Tai nghe chống ồn Sony WH-1000XM5", "Sony", 7490000, 6290000, 30, 189, "sony-wh-1000xm5", true},
                {"techzone", "Tai nghe", "Tai nghe Apple AirPods Pro 2 (USB-C)", "Apple", 5990000, 5490000, 45, 356, "apple-airpods-pro-2", false},
                {"techzone", "Sạc & Cáp", "Củ sạc nhanh Anker 65W GaN 3 cổng", "Anker", 890000, null, 120, 540, "anker-65w-gan", false},
                {"techzone", "Sạc & Cáp", "Cáp sạc USB-C to USB-C Baseus 100W 2m", "Baseus", 149000, 99000, 300, 1875, "baseus-usb-c-100w", false},
                {"techzone", "Ốp lưng", "Ốp lưng iPhone 15 Pro Max Spigen Ultra Hybrid", "Spigen", 350000, null, 80, 264, "spigen-case-iphone", false},
                {"techzone", "Laptop", "MacBook Air M3 13 inch 16GB/512GB", "Apple", 32990000, 30490000, 12, 97, "macbook-air-m3", true},
                {"techzone", "Laptop", "Laptop Dell XPS 13 9340 Core Ultra 7", "Dell", 39990000, null, 6, 21, "dell-xps-13", false},
                {"techzone", "Laptop", "Laptop gaming ASUS TUF F15 i7 RTX 4060", "ASUS", 27490000, 24990000, 9, 64, "asus-tuf-gaming-f15", false},
                {"techzone", "Màn hình", "Màn hình LG UltraGear 27\" 2K 165Hz", "LG", 7990000, 6890000, 15, 142, "lg-ultragear-27", false},
                {"techzone", "Bàn phím & Chuột", "Bàn phím cơ Keychron K2 Pro RGB", "Keychron", 2590000, null, 40, 233, "keychron-k2-pro", false},
                {"techzone", "Bàn phím & Chuột", "Chuột không dây Logitech MX Master 3S", "Logitech", 2490000, 1990000, 35, 318, "logitech-mx-master-3s", false},
                {"techzone", "Linh kiện", "Ổ cứng SSD Samsung 980 Pro 1TB NVMe", "Samsung", 2890000, 2390000, 50, 402, "samsung-980-pro-1tb", false},
                {"techzone", "Đồng hồ thông minh", "Apple Watch Series 9 GPS 45mm", "Apple", 10990000, 9490000, 20, 156, "apple-watch-series-9", true},
                {"techzone", "Đồng hồ thông minh", "Đồng hồ Garmin Forerunner 265", "Garmin", 11490000, null, 10, 48, "garmin-forerunner-265", false},

                {"fashionista", "Áo nam", "Áo thun nam cotton basic Coolmate", "Coolmate", 199000, 149000, 200, 2340, "ao-thun-nam-cotton", true},
                {"fashionista", "Áo nam", "Áo sơ mi nam Oxford dài tay Routine", "Routine", 389000, 299000, 90, 612, "ao-so-mi-nam-oxford", false},
                {"fashionista", "Quần nam", "Quần jeans nam slim fit Levi's 511", "Levi's", 1290000, 990000, 70, 431, "quan-jeans-nam-slim", false},
                {"fashionista", "Áo nam", "Áo khoác bomber nam Uniqlo", "Uniqlo", 690000, 549000, 55, 287, "ao-khoac-bomber-nam", false},
                {"fashionista", "Váy đầm", "Váy đầm nữ dáng xòe hoa nhí Elise", "Elise", 420000, 329000, 65, 528, "vay-dam-hoa-nhi", true},
                {"fashionista", "Áo nữ", "Áo blouse nữ tay bồng Zara", "Zara", 289000, null, 85, 376, "ao-blouse-nu", false},
                {"fashionista", "Quần nữ", "Quần culottes nữ ống rộng H&M", "H&M", 319000, 259000, 75, 402, "quan-culottes-nu", false},
                {"fashionista", "Túi xách", "Túi xách nữ da PU công sở Charles & Keith", "Charles & Keith", 590000, 449000, 40, 219, "tui-xach-nu-cong-so", true},
                {"fashionista", "Giày thể thao", "Giày Nike Air Force 1 '07 White", "Nike", 2929000, 2490000, 45, 683, "nike-air-force-1", true},
                {"fashionista", "Giày thể thao", "Giày chạy bộ Adidas Ultraboost Light", "Adidas", 4200000, 3290000, 30, 214, "adidas-ultraboost-light", false},
                {"fashionista", "Giày da", "Giày da nam Oxford công sở Đông Hải", "Đông Hải", 1290000, null, 25, 97, "giay-da-nam-oxford", false},
                {"fashionista", "Dép & Sandal", "Dép sandal nữ quai ngang Juno", "Juno", 259000, 199000, 110, 566, "dep-sandal-nu", false},
                {"fashionista", "Đồng hồ thời trang", "Đồng hồ nam Casio MTP-VD01 dây da", "Casio", 1150000, 950000, 35, 188, "casio-mtp-vd01", false},
                {"fashionista", "Trang sức", "Vòng tay bạc nữ đính đá PNJ", "PNJ", 690000, null, 50, 143, "vong-tay-bac-nu", false},

                {"homeliving", "Đồ gia dụng", "Nồi chiên không dầu Philips 6.2L HD9270", "Philips", 3490000, 2790000, 28, 391, "philips-airfryer", true},
                {"homeliving", "Đồ gia dụng", "Máy xay sinh tố Sunhouse 1.5L 600W", "Sunhouse", 890000, 690000, 60, 512, "sunhouse-blender", false},
                {"homeliving", "Đồ gia dụng", "Bộ nồi inox 3 đáy 5 món Elmich", "Elmich", 1290000, 990000, 40, 276, "bo-noi-inox-elmich", false},
                {"homeliving", "Đồ gia dụng", "Robot hút bụi lau nhà Xiaomi Vacuum S10", "Xiaomi", 6990000, 5490000, 15, 128, "xiaomi-robot-vacuum-s10", true},
                {"homeliving", "Nội thất", "Ghế công thái học Ergohuman Elite", "Ergohuman", 4990000, 3990000, 12, 84, "ghe-ergohuman", false},
                {"homeliving", "Nội thất", "Bàn làm việc gỗ 120x60cm Hòa Phát", "Hòa Phát", 1590000, null, 20, 156, "ban-lam-viec-go", false},
                {"homeliving", "Trang trí", "Đèn ngủ LED cảm ứng 3 chế độ Rạng Đông", "Rạng Đông", 259000, 189000, 150, 734, "den-ngu-led", false},
                {"homeliving", "Chăn ga gối", "Bộ chăn ga gối cotton Hàn Quốc 1m8 Everon", "Everon", 1190000, 890000, 45, 298, "chan-ga-goi-everon", false},
                {"homeliving", "Đồ gia dụng", "Bình giữ nhiệt Lock&Lock 500ml", "Lock&Lock", 320000, 249000, 200, 1120, "binh-giu-nhiet-locklock", false},
                {"homeliving", "Trang trí", "Cây kim tiền mini để bàn kèm chậu sứ", "Vườn Xanh", 149000, null, 80, 245, "cay-kim-tien-mini", false},

                {"bookworm", "Sách kỹ năng", "Đắc Nhân Tâm (Bìa mềm, tái bản 2025)", "First News", 86000, 69000, 500, 3120, "dac-nhan-tam", true},
                {"bookworm", "Sách văn học", "Nhà Giả Kim - Paulo Coelho", "Nhã Nam", 79000, 63000, 400, 2410, "nha-gia-kim", true},
                {"bookworm", "Sách kỹ năng", "Atomic Habits - Thay Đổi Tí Hon, Hiệu Quả Bất Ngờ", "Alphabooks", 189000, 149000, 300, 1876, "atomic-habits", false},
                {"bookworm", "Sách công nghệ", "Clean Code - Mã Sạch và Con Đường Trở Thành Lập Trình Viên Giỏi", "NXB Trẻ", 250000, 210000, 120, 645, "clean-code", false},
                {"bookworm", "Sách văn học", "Sapiens: Lược Sử Loài Người", "Omega Plus", 299000, 239000, 150, 987, "sapiens", false},
                {"bookworm", "Văn phòng phẩm", "Bút bi Thiên Long TL-027 (Hộp 20 cây)", "Thiên Long", 60000, null, 1000, 4210, "but-bi-thien-long", false},
                {"bookworm", "Văn phòng phẩm", "Sổ tay bìa da A5 Crabit Notebuck", "Crabit", 120000, 95000, 250, 833, "so-tay-bia-da-a5", false},

                {"sportmax", "Dụng cụ thể thao", "Thảm tập Yoga TPE 8mm 2 lớp Fitwell", "Fitwell", 350000, 259000, 120, 892, "tham-yoga-tpe", true},
                {"sportmax", "Dụng cụ thể thao", "Tạ tay cao su 5kg (cặp)", "Adidas Training", 390000, null, 60, 214, "ta-tay-5kg", false},
                {"sportmax", "Dụng cụ thể thao", "Vợt cầu lông Yonex Astrox 88D Pro", "Yonex", 3290000, 2890000, 15, 96, "yonex-astrox-88d", false},
                {"sportmax", "Xe đạp", "Xe đạp địa hình Giant ATX 27.5 2025", "Giant", 9900000, 8900000, 8, 37, "giant-atx-27-5", true},
                {"sportmax", "Vali & Balo", "Vali kéo Larita 24 inch khóa TSA", "Larita", 1890000, 1290000, 30, 178, "vali-larita-24", false},
                {"sportmax", "Vali & Balo", "Balo laptop chống nước 15.6\" Tomtoc", "Tomtoc", 450000, 349000, 90, 467, "balo-laptop-tomtoc", false},
                {"sportmax", "Dụng cụ thể thao", "Bóng đá Động Lực UHV 2.05 size 5", "Động Lực", 420000, null, 40, 153, "bong-da-dong-luc", false},

                {"beautyhouse", "Chăm sóc da", "Kem chống nắng La Roche-Posay Anthelios SPF50+ 50ml", "La Roche-Posay", 520000, 439000, 100, 1534, "la-roche-posay-spf50", true},
                {"beautyhouse", "Chăm sóc da", "Serum Vitamin C Klairs Freshly Juiced 35ml", "Klairs", 390000, 329000, 80, 1102, "klairs-vitamin-c", false},
                {"beautyhouse", "Trang điểm", "Son môi 3CE Velvet Lip Tint - Taupe", "3CE", 260000, 199000, 150, 2043, "3ce-velvet-lip-tint", true},
                {"beautyhouse", "Nước hoa", "Nước hoa Dior Sauvage EDT 100ml", "Dior", 3150000, 2790000, 20, 187, "dior-sauvage-edt", false},
                {"beautyhouse", "Chăm sóc da", "Sữa rửa mặt CeraVe Foaming Cleanser 236ml", "CeraVe", 310000, 265000, 130, 1698, "cerave-foaming-cleanser", false},
                {"beautyhouse", "Chăm sóc tóc", "Máy sấy tóc Dyson Supersonic HD08", "Dyson", 11990000, null, 8, 42, "dyson-supersonic", false},

                {"kidsfamily", "Đồ chơi", "Bộ xếp hình LEGO Classic 11021 - 90 Years of Play", "LEGO", 1290000, 1090000, 30, 214, "lego-classic-11021", true},
                {"kidsfamily", "Đồ dùng cho bé", "Xe đẩy em bé gấp gọn Joie Pact", "Joie", 4590000, 3990000, 10, 58, "xe-day-em-be-joie", false},
                {"kidsfamily", "Đồ dùng cho bé", "Bỉm quần Pampers size L 54 miếng", "Pampers", 389000, 329000, 200, 1360, "bim-pampers-size-l", false},
                {"kidsfamily", "Đồ chơi", "Gấu bông Teddy 1m lông mịn", "Teddy House", 350000, 249000, 60, 412, "gau-bong-teddy-1m", false},
                {"kidsfamily", "Thời trang trẻ em", "Bộ đồ bé gái cotton in hoa (2-8 tuổi)", "Kids Wear", 159000, 129000, 120, 587, "bo-do-be-gai-cotton", false},

                {"dacsanviet", "Cà phê & Trà", "Cà phê Trung Nguyên Sáng Tạo 5 (340g)", "Trung Nguyên", 129000, 109000, 300, 1745, "ca-phe-trung-nguyen", true},
                {"dacsanviet", "Bánh kẹo", "Bánh pía Sóc Trăng sầu riêng trứng muối (hộp 4)", "Tân Huê Viên", 85000, null, 200, 962, "banh-pia-soc-trang", false},
                {"dacsanviet", "Đặc sản vùng miền", "Hạt điều rang muối Bình Phước 500g", "Hạt Điều Việt", 165000, 139000, 150, 1218, "hat-dieu-rang-muoi", false},
                {"dacsanviet", "Cà phê & Trà", "Trà Ô Long Thái Nguyên thượng hạng 200g", "Trà Việt", 145000, 119000, 180, 734, "tra-o-long-thai-nguyen", false},
                {"dacsanviet", "Đặc sản vùng miền", "Mật ong rừng U Minh nguyên chất 500ml", "Ong Việt", 220000, 189000, 90, 456, "mat-ong-rung-u-minh", false},
        };
        int day = 100;
        for (Object[] d : data) {
            Shop shop = shops.get((String) d[0]);
            Category category = categories.get((String) d[1]);
            if (category == null) throw new IllegalStateException("Thiếu danh mục: " + d[1]);
            Product p = new Product();
            p.setShop(shop);
            p.setCategory(category);
            p.setName((String) d[2]);
            p.setSlug(SlugUtil.uniqueSlug((String) d[2], productRepository::existsBySlug));
            p.setBrand((String) d[3]);
            p.setPrice(BigDecimal.valueOf((Integer) d[4]));
            p.setSalePrice(d[5] == null ? null : BigDecimal.valueOf((Integer) d[5]));
            p.setStock((Integer) d[6]);
            p.setSoldCount((Integer) d[7]);
            p.setViewCount(((Integer) d[7]) * (8 + random.nextInt(12)));
            p.setFeatured((Boolean) d[9]);
            p.setSku(((String) d[8]).toUpperCase().replace('-', '_'));
            p.setShortDescription(shortDesc(p));
            p.setDescription(longDesc(p));
            p.setStatus(ProductStatus.ACTIVE);
            String img = "/images/demo/products/" + d[8] + ".jpg";
            p.setThumbnail(img);
            p.addImage(new ProductImage(img, 0));
            p.addImage(new ProductImage("/images/demo/products/" + d[8] + "-2.jpg", 1));
            p = productRepository.save(p);
            p.setCreatedAt(LocalDateTime.now().minusDays(day-- % 100 + 1).minusHours(random.nextInt(20)));
            products.add(p);
        }
    }

    private String shortDesc(Product p) {
        return p.getName() + " chính hãng " + p.getBrand() + ", bảo hành và đổi trả theo chính sách của " + p.getShop().getName() + ".";
    }

    private String longDesc(Product p) {
        return "✨ " + p.getName() + "\n\n"
                + "Sản phẩm chính hãng thương hiệu " + p.getBrand() + ", được phân phối bởi " + p.getShop().getName()
                + " – đối tác uy tín trên MultiMart. Thuộc danh mục " + p.getCategory().getName() + ".\n\n"
                + "🎁 Cam kết từ shop:\n"
                + "• Hàng chính hãng 100%, đầy đủ tem, hóa đơn.\n"
                + "• Kiểm tra hàng trước khi thanh toán (COD).\n"
                + "• Đổi trả miễn phí trong 7 ngày nếu lỗi nhà sản xuất.\n"
                + "• Giao hàng toàn quốc, miễn phí vận chuyển cho đơn từ 500.000₫.\n\n"
                + "📦 Thông tin thêm:\n"
                + "• Mã sản phẩm: " + p.getSku() + "\n"
                + "• Tồn kho: cập nhật theo thời gian thực.\n"
                + "• Hỗ trợ tư vấn 24/7 qua kênh chat của shop.";
    }

    // ------------------------------------------------------------------ vouchers

    private void seedVouchers() {
        LocalDateTime now = LocalDateTime.now();
        voucher(null, "WELCOME10", "Giảm 10% cho khách hàng mới", DiscountType.PERCENT, 10, 50000, 200000, 500, 1, now.minusDays(10), now.plusDays(60));
        voucher(null, "FREESHIP30", "Hỗ trợ phí vận chuyển 30.000₫", DiscountType.FIXED, 30000, null, 150000, 1000, 3, now.minusDays(5), now.plusDays(30));
        voucher(null, "MEGA50K", "Giảm 50.000₫ cho đơn từ 500.000₫", DiscountType.FIXED, 50000, null, 500000, 300, 1, now.minusDays(1), now.plusDays(15));
        voucher(null, "SALE20", "Siêu sale giảm 20% tối đa 200.000₫", DiscountType.PERCENT, 20, 200000, 1000000, 100, 1, now.minusDays(2), now.plusDays(7));
        voucher(shops.get("techzone"), "TECH5", "TechZone giảm 5% tối đa 300.000₫", DiscountType.PERCENT, 5, 300000, 1000000, 200, 2, now.minusDays(7), now.plusDays(45));
        voucher(shops.get("fashionista"), "FASHION20", "Fashionista giảm 20% tối đa 100.000₫", DiscountType.PERCENT, 20, 100000, 300000, 300, 1, now.minusDays(3), now.plusDays(20));
        voucher(shops.get("homeliving"), "HOME100K", "HomeLiving giảm 100.000₫ đơn từ 1 triệu", DiscountType.FIXED, 100000, null, 1000000, 100, 1, now.minusDays(3), now.plusDays(30));
        voucher(shops.get("bookworm"), "BOOK15", "BookWorm giảm 15% đơn từ 150.000₫", DiscountType.PERCENT, 15, 60000, 150000, 500, 5, now.minusDays(1), now.plusDays(60));
        voucher(shops.get("beautyhouse"), "BEAUTY50", "Beauty House giảm 50.000₫ đơn từ 400.000₫", DiscountType.FIXED, 50000, null, 400000, 200, 1, now.minusDays(1), now.plusDays(25));
        Voucher expired = voucher(null, "TET2026", "Voucher Tết đã hết hạn", DiscountType.PERCENT, 15, 100000, 300000, 100, 1, now.minusDays(240), now.minusDays(200));
        expired.setUsedCount(87);
    }

    private Voucher voucher(Shop shop, String code, String desc, DiscountType type, int value, Integer max, int min,
                            int qty, int perUser, LocalDateTime start, LocalDateTime end) {
        Voucher v = new Voucher();
        v.setShop(shop);
        v.setCode(code);
        v.setDescription(desc);
        v.setDiscountType(type);
        v.setDiscountValue(BigDecimal.valueOf(value));
        v.setMaxDiscount(max == null ? null : BigDecimal.valueOf(max));
        v.setMinOrderValue(BigDecimal.valueOf(min));
        v.setQuantity(qty);
        v.setUsedCount(random.nextInt(Math.max(1, qty / 5)));
        v.setPerUserLimit(perUser);
        v.setStartAt(start);
        v.setEndAt(end);
        v.setActive(true);
        return voucherRepository.save(v);
    }

    // ------------------------------------------------------------------ banners

    private void seedBanners() {
        banner("Siêu sale công nghệ – giảm đến 30%", "iPhone, MacBook, tai nghe chính hãng từ TechZone. Trả góp 0%, bảo hành 12 tháng.", "/images/demo/banners/hero-1.jpg", "/categories/dien-thoai-phu-kien", "Mua ngay", 0);
        banner("Thời trang thu đông 2026", "Bộ sưu tập mới từ Fashionista – freeship cho đơn từ 500.000₫.", "/images/demo/banners/hero-2.jpg", "/categories/thoi-trang-nu", "Khám phá", 1);
        banner("Nhà đẹp, sống chất", "Gia dụng thông minh, nội thất hiện đại – giảm đến 40% tại HomeLiving.", "/images/demo/banners/hero-3.jpg", "/categories/nha-cua-doi-song", "Xem ưu đãi", 2);
    }

    private void banner(String title, String subtitle, String image, String link, String button, int order) {
        Banner b = new Banner();
        b.setTitle(title);
        b.setSubtitle(subtitle);
        b.setImageUrl(image);
        b.setLink(link);
        b.setButtonText(button);
        b.setSortOrder(order);
        b.setActive(true);
        bannerRepository.save(b);
    }

    // ------------------------------------------------------------------ orders & reviews

    private static final String[] COMMENTS = {
            "Sản phẩm đúng như mô tả, đóng gói cẩn thận, giao hàng nhanh. Rất hài lòng!",
            "Chất lượng tốt so với giá tiền. Shop tư vấn nhiệt tình.",
            "Hàng đẹp, dùng ổn. Sẽ ủng hộ shop lần sau.",
            "Giao hơi chậm nhưng sản phẩm ok, đáng tiền.",
            "Mình đã mua lần 2, chất lượng ổn định. Recommend!",
            "Đóng gói chắc chắn, hàng chính hãng, có tem đầy đủ.",
            "Tạm ổn, đúng mô tả. Mong shop có thêm nhiều khuyến mãi.",
            "Tuyệt vời, vượt mong đợi. 5 sao cho shop!",
    };

    private static final String[] REPLIES = {
            "Cảm ơn bạn đã tin tưởng shop! Hẹn gặp lại bạn ở đơn hàng tiếp theo ❤️",
            "Shop cảm ơn đánh giá của bạn. Mọi thắc mắc cứ nhắn shop nhé!",
            "Rất vui vì bạn hài lòng. Shop sẽ cố gắng giao nhanh hơn nữa ạ.",
    };

    private void seedOrdersAndReviews() {
        BigDecimal commissionRate = settingService.getCommissionRate();
        BigDecimal shippingFee = settingService.getShippingFee();
        BigDecimal freeShip = settingService.getFreeShipThreshold();
        List<Shop> shopList = new ArrayList<>(shops.values());
        int orderCount = 48;
        for (int i = 0; i < orderCount; i++) {
            User customer = customers.get(random.nextInt(customers.size()));
            Shop shop = shopList.get(random.nextInt(shopList.size()));
            List<Product> shopProducts = products.stream().filter(p -> p.getShop().getId().equals(shop.getId())).toList();
            int itemCount = 1 + random.nextInt(3);
            Set<Product> chosen = new LinkedHashSet<>();
            while (chosen.size() < Math.min(itemCount, shopProducts.size())) {
                chosen.add(shopProducts.get(random.nextInt(shopProducts.size())));
            }
            // Đơn mới nhất là hôm nay, các đơn còn lại rải trong 30 ngày
            int daysAgo = i < 6 ? 0 : random.nextInt(30);
            LocalDateTime createdAt = LocalDateTime.now().minusDays(daysAgo).minusHours(random.nextInt(14)).minusMinutes(random.nextInt(60));
            OrderStatus status = pickStatus(daysAgo);
            int pmRoll = random.nextInt(10);
            PaymentMethod method = pmRoll < 4 ? PaymentMethod.COD : (pmRoll < 7 ? PaymentMethod.WALLET : PaymentMethod.ONLINE);

            Address address = addressRepository.findFirstByUserAndDefaultAddressTrue(customer).orElseThrow();
            Order o = new Order();
            o.setCode(CodeGenerator.orderCode());
            o.setCheckoutGroup(CodeGenerator.checkoutGroup());
            o.setCustomer(customer);
            o.setShop(shop);
            o.setPaymentMethod(method);
            o.setRecipientName(address.getRecipientName());
            o.setPhone(address.getPhone());
            o.setShippingAddress(address.getFullAddress());
            o.setCommissionRate(commissionRate);
            BigDecimal subtotal = BigDecimal.ZERO;
            for (Product p : chosen) {
                int qty = 1 + random.nextInt(2);
                OrderItem it = new OrderItem();
                it.setProduct(p);
                it.setProductName(p.getName());
                it.setProductSlug(p.getSlug());
                it.setProductThumbnail(p.getThumbnail());
                it.setUnitPrice(p.getEffectivePrice());
                it.setQuantity(qty);
                it.setLineTotal(p.getEffectivePrice().multiply(BigDecimal.valueOf(qty)));
                o.addItem(it);
                subtotal = subtotal.add(it.getLineTotal());
            }
            o.setSubtotal(subtotal);
            o.setShippingFee(subtotal.compareTo(freeShip) >= 0 ? BigDecimal.ZERO : shippingFee);
            o.setDiscount(BigDecimal.ZERO);
            o.setTotal(subtotal.add(o.getShippingFee()));
            BigDecimal commission = subtotal.multiply(commissionRate).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            o.setCommissionAmount(commission);
            o.setSellerEarnings(subtotal.subtract(commission));
            o.setStatus(status);
            applyStatusTimeline(o, status, createdAt, customer, shop);
            o = orderRepository.save(o);
            o.setCreatedAt(createdAt);
            int h = 0;
            for (OrderStatusHistory hist : o.getStatusHistory()) {
                hist.setCreatedAt(createdAt.plusHours(h * 9L));
                h++;
            }

            if (status == OrderStatus.COMPLETED) {
                walletCredit(shop, o);
                for (OrderItem it : o.getItems()) {
                    if (random.nextInt(10) < 7) {
                        Review r = new Review();
                        r.setUser(customer);
                        r.setProduct(it.getProduct());
                        r.setOrder(o);
                        r.setRating(random.nextInt(10) < 7 ? 5 : 3 + random.nextInt(2));
                        r.setComment(COMMENTS[random.nextInt(COMMENTS.length)]);
                        if (random.nextInt(10) < 5) {
                            r.setSellerReply(REPLIES[random.nextInt(REPLIES.length)]);
                            r.setRepliedAt(o.getCompletedAt().plusHours(5));
                        }
                        r = reviewRepository.save(r);
                        r.setCreatedAt(o.getCompletedAt().plusHours(2));
                        it.setReviewed(true);
                    }
                }
            }
            if (status == OrderStatus.PENDING) {
                notificationRepository.save(notif(shop.getOwner(), NotificationType.ORDER, "Đơn hàng mới #" + o.getCode(),
                        customer.getFullName() + " vừa đặt " + o.getItemCount() + " sản phẩm", "/seller/orders/" + o.getCode()));
            }
            if (customer.equals(customers.get(0))) {
                notificationRepository.save(notif(customer, NotificationType.ORDER, "Đơn #" + o.getCode() + ": " + status.getLabel(),
                        "Đơn hàng từ " + shop.getName() + " đang ở trạng thái " + status.getLabel().toLowerCase(), "/orders/" + o.getCode()));
            }
        }
    }

    private OrderStatus pickStatus(int daysAgo) {
        int r = random.nextInt(100);
        if (daysAgo == 0) return r < 60 ? OrderStatus.PENDING : (r < 85 ? OrderStatus.CONFIRMED : OrderStatus.SHIPPING);
        if (daysAgo < 3) return r < 30 ? OrderStatus.CONFIRMED : (r < 65 ? OrderStatus.SHIPPING : (r < 90 ? OrderStatus.DELIVERED : OrderStatus.CANCELLED));
        if (r < 78) return OrderStatus.COMPLETED;
        if (r < 88) return OrderStatus.DELIVERED;
        return OrderStatus.CANCELLED;
    }

    private void applyStatusTimeline(Order o, OrderStatus status, LocalDateTime createdAt, User customer, Shop shop) {
        PaymentMethod pm = o.getPaymentMethod();
        boolean prepaid = pm == PaymentMethod.ONLINE || pm == PaymentMethod.WALLET;
        if (pm == PaymentMethod.ONLINE) {
            o.addHistory(OrderStatus.PENDING, "Đơn hàng được tạo, chờ quét mã QR VietPay thanh toán", customer.getFullName());
            o.setPaymentStatus(PaymentStatus.PAID);
            o.setPaidAt(createdAt.plusMinutes(3));
            o.addHistory(OrderStatus.PENDING, "Đã thanh toán trực tuyến qua mã QR VietPay thành công", customer.getFullName());
        } else if (pm == PaymentMethod.WALLET) {
            o.setPaymentStatus(PaymentStatus.PAID);
            o.setPaidAt(createdAt);
            o.addHistory(OrderStatus.PENDING, "Đơn hàng được tạo và đã thanh toán qua Ví MultiMart", customer.getFullName());
        } else {
            o.addHistory(OrderStatus.PENDING, "Đơn hàng được tạo (Thanh toán tiền mặt COD)", customer.getFullName());
        }
        if (status == OrderStatus.CANCELLED) {
            o.setCancelledAt(createdAt.plusHours(5));
            o.setCancelledBy(random.nextBoolean() ? "CUSTOMER" : "SELLER");
            o.setCancelReason("CUSTOMER".equals(o.getCancelledBy()) ? "Khách hàng đổi ý" : "Shop tạm hết hàng");
            if (prepaid) o.setPaymentStatus(PaymentStatus.REFUNDED);
            o.addHistory(OrderStatus.CANCELLED, "Hủy đơn: " + o.getCancelReason(), "CUSTOMER".equals(o.getCancelledBy()) ? customer.getFullName() : shop.getName());
            return;
        }
        if (status.ordinal() >= OrderStatus.CONFIRMED.ordinal()) {
            o.setConfirmedAt(createdAt.plusHours(6));
            o.addHistory(OrderStatus.CONFIRMED, "Shop đã xác nhận đơn hàng", shop.getName());
        }
        if (status.ordinal() >= OrderStatus.SHIPPING.ordinal()) {
            o.setShippedAt(createdAt.plusHours(20));
            o.addHistory(OrderStatus.SHIPPING, "Đơn hàng đã được bàn giao cho đơn vị vận chuyển", shop.getName());
        }
        if (status.ordinal() >= OrderStatus.DELIVERED.ordinal()) {
            o.setDeliveredAt(createdAt.plusDays(2));
            if (!prepaid) {
                o.setPaymentStatus(PaymentStatus.PAID);
                o.setPaidAt(o.getDeliveredAt());
            }
            o.addHistory(OrderStatus.DELIVERED, "Giao hàng thành công", shop.getName());
        }
        if (status == OrderStatus.COMPLETED) {
            o.setCompletedAt(createdAt.plusDays(3));
            o.addHistory(OrderStatus.COMPLETED, "Khách hàng xác nhận đã nhận hàng", customer.getFullName());
        }
    }

    private void walletCredit(Shop shop, Order o) {
        shop.setBalance(shop.getBalance().add(o.getSellerEarnings()));
        WalletTransaction tx = new WalletTransaction();
        tx.setShop(shop);
        tx.setType(WalletTxType.ORDER_EARNING);
        tx.setAmount(o.getSellerEarnings());
        tx.setBalanceAfter(shop.getBalance());
        tx.setDescription("Doanh thu đơn hàng #" + o.getCode() + " (đã trừ hoa hồng " + o.getCommissionRate().stripTrailingZeros().toPlainString() + "%)");
        tx.setReference(o.getCode());
        tx = walletTransactionRepository.save(tx);
        tx.setCreatedAt(o.getCompletedAt());
    }

    // ------------------------------------------------------------------ social

    private void seedSocial() {
        User main = customers.get(0);
        for (String key : List.of("techzone", "fashionista", "bookworm")) {
            ShopFollow f = new ShopFollow();
            f.setUser(main);
            f.setShop(shops.get(key));
            shopFollowRepository.save(f);
        }
        for (int i = 0; i < 6; i++) {
            Product p = products.get(random.nextInt(products.size()));
            if (wishlistItemRepository.existsByUserAndProduct(main, p)) continue;
            WishlistItem w = new WishlistItem();
            w.setUser(main);
            w.setProduct(p);
            wishlistItemRepository.save(w);
        }
        notificationRepository.save(notif(main, NotificationType.PROMO, "Voucher WELCOME10 dành cho bạn",
                "Giảm 10% tối đa 50.000₫ cho đơn từ 200.000₫. Nhập mã khi thanh toán!", "/vouchers"));
        notificationRepository.save(notif(shops.get("techzone").getOwner(), NotificationType.SHOP, "Chào mừng đến kênh người bán",
                "Hãy cập nhật thông tin ngân hàng để rút tiền từ ví shop.", "/seller/shop"));
    }

    private Notification notif(User user, NotificationType type, String title, String message, String link) {
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLink(link);
        return n;
    }

    // ------------------------------------------------------------------ stats

    private void refreshStats() {
        entityManager.flush();
        for (Product p : products) {
            double avg = reviewRepository.averageRating(p);
            long count = reviewRepository.countByProduct(p);
            if (count == 0) {
                // Sản phẩm chưa có đánh giá trong đơn demo: gán điểm mẫu để giao diện sinh động
                p.setAvgRating(Math.round((3.8 + random.nextDouble() * 1.2) * 10) / 10.0);
                p.setReviewCount(5 + random.nextInt(120));
            } else {
                p.setAvgRating(Math.round(avg * 10) / 10.0);
                p.setReviewCount((int) count);
            }
        }
        for (Shop s : shops.values()) {
            List<Product> ps = products.stream().filter(p -> p.getShop().getId().equals(s.getId())).toList();
            s.setProductCount((int) ps.stream().filter(Product::isActive).count());
            double weighted = ps.stream().mapToDouble(p -> p.getAvgRating() * p.getReviewCount()).sum();
            int total = ps.stream().mapToInt(Product::getReviewCount).sum();
            s.setRating(total == 0 ? 0 : Math.round(weighted / total * 10) / 10.0);
            s.setReviewCount(total);
        }
    }
}
