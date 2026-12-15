package com.project.fashionstore.components;

import com.project.fashionstore.entity.Category;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.enums.ProductType;
import com.project.fashionstore.repositories.CategoryRepository;
import com.project.fashionstore.repositories.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Chuẩn hóa 3 danh mục chính (Áo, Quần, Giày) và gán phân loại/thương hiệu
 * cho các sản phẩm giày hiện có khi ứng dụng khởi động.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogDataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public void run(String... args) {
        // Khi server khoi dong, chuan hoa 3 danh muc chinh (Ao, Quan, Giay) va gan hang/phan loai cho giay
        ensureThreeCoreCategories(); // Goi ham ensureThreeCoreCategories() o CatalogDataSeeder.java (dong 37)
        enrichExistingShoeMetadata(); // Goi ham enrichExistingShoeMetadata() o CatalogDataSeeder.java (dong 71)
    }

    // Dam bao DB luon co du 3 danh muc goc: Ao, Quan, Giay
    private void ensureThreeCoreCategories() {
        List<Category> all = categoryRepository.findAll();

        Optional<Category> aoOpt = findByNameIgnoreCase(all, "Áo"); // Goi findByNameIgnoreCase() dong 106
        Optional<Category> quanAoOpt = findByNameIgnoreCase(all, "Quần áo"); // Goi findByNameIgnoreCase() dong 106

        // Neu DB cu co "Quan ao" rong thi doi ten thanh "Ao"
        if (aoOpt.isEmpty() && quanAoOpt.isPresent()) {
            Category cat = quanAoOpt.get();
            if (!categoryRepository.existsActiveProductsByCategoryId(cat.getId())) {
                cat.setName("Áo");
                cat.setActive(true);
                categoryRepository.save(cat);
                aoOpt = Optional.of(cat);
                log.info("✅ Renamed empty category 'Quần áo' -> 'Áo'");
            }
        }

        // Neu thieu danh muc nao trong 3 danh muc thi tu dong tao moi
        if (aoOpt.isEmpty()) {
            categoryRepository.save(Category.builder().name("Áo").active(true).build());
            log.info("✅ Created core category 'Áo'");
        }

        if (findByNameIgnoreCase(all, "Quần").isEmpty()) {
            categoryRepository.save(Category.builder().name("Quần").active(true).build());
            log.info("✅ Created core category 'Quần'");
        }

        if (findByNameIgnoreCase(all, "Giày").isEmpty()) {
            categoryRepository.save(Category.builder().name("Giày").active(true).build());
            log.info("✅ Created core category 'Giày'");
        }
    }

    // Tu dong bo sung thong tin brand/subCategory cho cac doi giay cu neu con trong
    private void enrichExistingShoeMetadata() {
        List<Product> products = productRepository.findAll();
        int updated = 0;

        for (Product p : products) {
            if (p.getCategory() == null || !"giày".equalsIgnoreCase(p.getCategory().getName())) {
                continue;
            }

            boolean changed = false;
            if (p.getProductType() == null) {
                p.setProductType(ProductType.SHOES);
                changed = true;
            }
            if (p.getBrand() == null || p.getBrand().isBlank()) {
                p.setBrand(inferShoeBrand(p.getName())); // Goi inferShoeBrand() dong 113
                changed = true;
            }
            if (p.getSubCategory() == null || p.getSubCategory().isBlank()) {
                p.setSubCategory(inferShoeSubCategory(p.getName())); // Goi inferShoeSubCategory() dong 135
                changed = true;
            }
            if (changed) {
                updated++;
            }
        }

        if (updated > 0) {
            productRepository.saveAll(products);
            log.info("✅ Enriched brand/sub_category metadata for {} shoes.", updated);
        }
    }

    private Optional<Category> findByNameIgnoreCase(List<Category> list, String target) {
        return list.stream()
                .filter(c -> c.getName() != null && c.getName().trim().equalsIgnoreCase(target))
                .findFirst();
    }

    private String inferShoeBrand(String rawName) {
        String n = rawName == null ? "" : rawName.toLowerCase();
        if (n.contains("nike") || n.contains("air force") || n.contains("jordan")
                || n.contains("vomero") || n.contains("dunk") || n.contains("v2k")
                || n.contains("p-6000") || n.contains("killshot") || n.contains("huarache")
                || n.contains("v5 rnr") || n.contains("court lite")) {
            return "Nike";
        }
        if (n.contains("adidas") || n.contains("gazelle") || n.contains("samba")
                || n.contains("campus") || n.contains("spezial") || n.contains("adizero")
                || n.contains("dropset") || n.contains("barreda")) {
            return "Adidas";
        }
        if (n.contains("puma") || n.contains("ferrari speedcat")) {
            return "Puma";
        }
        if (n.contains("novablast")) {
            return "Asics";
        }
        return "Nike";
    }

    private String inferShoeSubCategory(String rawName) {
        String n = rawName == null ? "" : rawName.toLowerCase();
        if (n.contains("adizero") || n.contains("deviate") || n.contains("velocity")
                || n.contains("novablast") || n.contains("vomero") || n.contains("v5 rnr")
                || n.contains("c25k")) {
            return "Giày Chạy bộ";
        }
        if (n.contains("gamecourt") || n.contains("dropset") || n.contains("court lite")
                || n.contains("future") || n.contains("ultra") || n.contains("tackle")
                || n.contains("pwr")) {
            return "Giày Thể thao & Sân tập";
        }
        return "Giày Sneaker & Thời trang";
    }
}

