package kh.edu.istad.platform.business.product;

import kh.edu.istad.platform.business.persistence.BusinessDocument;
import kh.edu.istad.platform.business.persistence.BusinessMongoRepository;
import kh.edu.istad.platform.business.persistence.ProductDocument;
import kh.edu.istad.platform.business.persistence.ProductMongoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class ProductCatalogSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ProductCatalogSeeder.class);

    public static final String DEFAULT_BUSINESS_ID = "11111111-1111-1111-1111-111111111111";

    private final BusinessMongoRepository businessRepo;
    private final ProductMongoRepository productRepo;

    public ProductCatalogSeeder(BusinessMongoRepository businessRepo, ProductMongoRepository productRepo) {
        this.businessRepo = businessRepo;
        this.productRepo = productRepo;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            var now = Instant.now();
            Boolean hasBusiness = businessRepo.existsById(DEFAULT_BUSINESS_ID).block(Duration.ofSeconds(5));
            if (Boolean.FALSE.equals(hasBusiness)) {
                businessRepo.save(new BusinessDocument(
                        DEFAULT_BUSINESS_ID,
                        "KhmerPayShop Flagship",
                        "store@khmerpayshop.local",
                        "Phnom Penh, Cambodia",
                        "ACTIVE",
                        now
                )).block(Duration.ofSeconds(5));
            }

            Long count = productRepo.count().block(Duration.ofSeconds(5));
            if (count != null && count > 0) {
                return;
            }

            List<ProductDocument> defaults = List.of(
                    new ProductDocument(
                            "22222222-2222-2222-2222-222222222201",
                            DEFAULT_BUSINESS_ID,
                            "TEST-KHQR-001",
                            "Live Bakong KHQR Test Pass",
                            "Testing",
                            new BigDecimal("0.01"),
                            "USD",
                            "Real KHQR Test",
                            "from-rose-500 to-red-600",
                            "Designed for scanning with a real Cambodian banking app (ABA, ACLEDA, Bakong, Wing) for just $0.01 USD or 100 KHR.",
                            List.of(
                                    "Verifies real Dynamic KHQR scan & exact $0.01 amount",
                                    "Instant Bakong Open API MD5 confirmation",
                                    "Safe micro-amount for live classroom demos"
                            ),
                            999,
                            true,
                            now
                    ),
                    new ProductDocument(
                            "22222222-2222-2222-2222-222222222202",
                            DEFAULT_BUSINESS_ID,
                            "KRM-SILK-002",
                            "Handwoven Phnom Penh Krama Scarf",
                            "Apparel",
                            new BigDecimal("18.50"),
                            "USD",
                            "Bestseller",
                            "from-amber-500 to-orange-600",
                            "100% organic Cambodian cotton woven by local artisans. Lightweight, breathable, and durable.",
                            List.of(
                                    "100% hand-loomed organic Cambodian cotton",
                                    "Natural indigo and saffron dyes",
                                    "Includes gift pouch and care instructions"
                            ),
                            45,
                            true,
                            now
                    ),
                    new ProductDocument(
                            "22222222-2222-2222-2222-222222222203",
                            DEFAULT_BUSINESS_ID,
                            "KMP-PEP-003",
                            "Organic Kampot Red Pepper (250g)",
                            "Pantry",
                            new BigDecimal("12.00"),
                            "USD",
                            "PGI Certified",
                            "from-emerald-500 to-teal-600",
                            "Single-origin late-harvest red peppercorns with fruity floral aroma and warm spice.",
                            List.of(
                                    "Certified Geographical Indication (PGI) Kampot harvest",
                                    "Sun-dried late-harvest red peppercorns",
                                    "Resealable vacuum-sealed aroma pouch"
                            ),
                            80,
                            true,
                            now
                    ),
                    new ProductDocument(
                            "22222222-2222-2222-2222-222222222204",
                            DEFAULT_BUSINESS_ID,
                            "MND-COF-004",
                            "Mondulkiri Highland Roast (500g)",
                            "Pantry",
                            new BigDecimal("14.50"),
                            "USD",
                            "Fresh Roast",
                            "from-stone-700 to-neutral-900",
                            "Medium-dark whole bean Arabica & Robusta blend roasted weekly in Phnom Penh.",
                            List.of(
                                    "Grown at 800m elevation in Mondulkiri province",
                                    "Notes of dark chocolate, roasted hazelnut, and caramel",
                                    "Roasted in small batches every week"
                            ),
                            60,
                            true,
                            now
                    ),
                    new ProductDocument(
                            "22222222-2222-2222-2222-222222222205",
                            DEFAULT_BUSINESS_ID,
                            "AUD-ANC-005",
                            "Wireless Studio ANC Headphones",
                            "Electronics",
                            new BigDecimal("49.00"),
                            "USD",
                            "Popular",
                            "from-indigo-500 to-violet-600",
                            "40-hour battery life, hybrid active noise cancellation, USB-C fast charging, and low-latency mode.",
                            List.of(
                                    "Hybrid ANC blocking up to 38dB ambient noise",
                                    "40-hour playback + 10-minute USB-C fast charge",
                                    "Multipoint Bluetooth 5.3 with travel case"
                            ),
                            25,
                            true,
                            now
                    ),
                    new ProductDocument(
                            "22222222-2222-2222-2222-222222222206",
                            DEFAULT_BUSINESS_ID,
                            "KIT-KTL-006",
                            "Minimalist Pour-Over Coffee Kettle",
                            "Electronics",
                            new BigDecimal("32.00"),
                            "USD",
                            null,
                            "from-sky-500 to-blue-600",
                            "Matte stainless steel gooseneck kettle with precision digital temperature control.",
                            List.of(
                                    "0.9L 304 food-grade stainless steel body",
                                    "1°C precision PID temperature hold",
                                    "Built-in brew stopwatch on base display"
                            ),
                            30,
                            true,
                            now
                    )
            );

            productRepo.saveAll(defaults).collectList().block(Duration.ofSeconds(5));
            log.info("Seeded {} default products for business {}", defaults.size(), DEFAULT_BUSINESS_ID);
        } catch (Exception ex) {
            log.warn("Skipping product catalog seeding: {}", ex.getMessage());
        }
    }
}
