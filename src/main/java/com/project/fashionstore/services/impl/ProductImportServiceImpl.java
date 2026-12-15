package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.ProductRawData;
import com.project.fashionstore.entity.*;
import com.project.fashionstore.exceptions.InvalidExcelDataException;
import com.project.fashionstore.repositories.*;
import com.project.fashionstore.services.FileService;
import com.project.fashionstore.services.ProductImportService;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.utils.ExcelHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductImportServiceImpl implements ProductImportService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SizeProductRepository sizeProductRepository;
    private final ProductImageRepository productImageRepository;
    private final FileService fileService;
    private final ExcelHelper excelHelper;
    private final LocalizationUtils localizationUtils;

    private final ExecutorService executor = Executors.newFixedThreadPool(10);
    private final Set<String> processingProductNames = ConcurrentHashMap.newKeySet();

    @Override
    @Transactional
    // Import hang loat san pham tu file Excel (chay da luong 10 thread + upload anh len Cloudinary)
    public List<String> importProducts(MultipartFile file) throws IOException {
        processingProductNames.clear();

        Locale currentLocale = LocaleContextHolder.getLocale();

        // Doc du lieu tho va anh tu file Excel (goi parseExcel() o ExcelHelper.java dong 16)
        List<ProductRawData> rawDataList = excelHelper.parseExcel(file);
        // Lay hoac tao moi danh muc theo ten trong Excel (goi getOrCreateCategories() dong 152)
        Map<String, Category> categoryMap = getOrCreateCategories(rawDataList);
        List<String> errorReport = Collections.synchronizedList(new ArrayList<>());

        // Xu ly song song tung dong Excel bang ExecutorService (10 luong)
        List<CompletableFuture<ProductPair>> futures = rawDataList.stream()
                .map(raw -> CompletableFuture.supplyAsync(() -> {
                    LocaleContextHolder.setLocale(currentLocale);

                    try {
                        // Validate va upload anh cho tung san pham (goi processOneProduct() dong 98)
                        return processOneProduct(raw, categoryMap);
                    } catch (InvalidExcelDataException e) {
                        String msg = localizationUtils.getMessage("product.import.error.row", raw.getRowIndex(), e.getMessage());
                        errorReport.add(msg);
                        return null;
                    } catch (Exception e) {
                        String msg = localizationUtils.getMessage("product.import.error.system", raw.getRowIndex(), e.getMessage());
                        errorReport.add(msg);
                        return null;
                    } finally {
                        LocaleContextHolder.resetLocaleContext();
                    }
                }, executor))
                .toList();

        List<ProductPair> processedPairs = futures.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (!processedPairs.isEmpty()) {
            List<Product> products = processedPairs.stream().map(ProductPair::getProduct).toList();
            productRepository.saveAll(products);
            // Luu bang con SizeProduct va ProductImage (goi saveChildEntities() dong 171)
            saveChildEntities(processedPairs);
        }

        errorReport.sort((msg1, msg2) -> {
            try {
                int row1 = Integer.parseInt(msg1.replaceAll("[^0-9]", " ").trim().split("\\s+")[0]);
                int row2 = Integer.parseInt(msg2.replaceAll("[^0-9]", " ").trim().split("\\s+")[0]);
                return Integer.compare(row1, row2);
            } catch (Exception e) { return 0; }
        });

        return errorReport;
    }

    private ProductPair processOneProduct(ProductRawData raw, Map<String, Category> categoryMap) throws InvalidExcelDataException {
        if (raw.getName() == null || raw.getName().isBlank()) {
            throw new InvalidExcelDataException(localizationUtils.getMessage("product.import.error.name_required"));
        }

        String normalizedName = raw.getName().trim();
        if (!processingProductNames.add(normalizedName.toLowerCase())) {
            throw new InvalidExcelDataException(localizationUtils.getMessage("product.import.error.name_duplicate_file"));
        }
        if (productRepository.existsByName(normalizedName)) {
            throw new InvalidExcelDataException(localizationUtils.getMessage("product.import.error.name_duplicate_db"));
        }
        if (raw.getPrice() <= raw.getOriginalPrice() || raw.getOriginalPrice() <= raw.getCost()) {
            throw new InvalidExcelDataException(localizationUtils.getMessage("product.import.error.price_logic"));
        }

        try {
            Product product = new Product();
            product.setName(normalizedName);
            product.setPrice(raw.getPrice());
            product.setCost(raw.getCost());
            product.setDescription(raw.getDescription());
            product.setWeight(raw.getWeight());
            product.setOriginalPrice(raw.getOriginalPrice());

            if (!raw.getCategoryName().isBlank()) {
                Category cat = categoryMap.get(raw.getCategoryName().trim().toLowerCase());
                if (cat != null) product.setCategory(cat);
            }

            List<String> extraImageNames = new ArrayList<>();
            String thumbnailName = "";
            if (raw.getImagesInRow() != null) {
                for (ProductRawData.ImageInfo imgInfo : raw.getImagesInRow()) {
                    if (imgInfo.getColIndex() == 4 || imgInfo.getColIndex() == 9) {
                        try {
                            String url = fileService.uploadImageFromBytes(imgInfo.getImageData());
                            if (imgInfo.getColIndex() == 4) thumbnailName = url;
                            else if (imgInfo.getColIndex() == 9 && extraImageNames.size() < 5) extraImageNames.add(url);
                        } catch (Exception e) {
                            System.err.println("Warning: Lỗi upload ảnh dòng " + raw.getRowIndex());
                        }
                    }
                }
            }
            product.setThumbnail(thumbnailName);
            return new ProductPair(product, raw, extraImageNames);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    private Map<String, Category> getOrCreateCategories(List<ProductRawData> rawDataList) {
        Map<String, Category> categoryMap = new HashMap<>();
        categoryRepository.findAll().forEach(cat -> {
            if(cat.getName() != null) categoryMap.put(cat.getName().trim().toLowerCase(), cat);
        });
        for (ProductRawData raw : rawDataList) {
            String catName = raw.getCategoryName();
            if (catName != null && !catName.isBlank()) {
                String key = catName.trim().toLowerCase();
                if (!categoryMap.containsKey(key)) {
                    Category newCat = Category.builder().name(catName.trim()).active(true).build();
                    newCat = categoryRepository.save(newCat);
                    categoryMap.put(key, newCat);
                }
            }
        }
        return categoryMap;
    }

    private void saveChildEntities(List<ProductPair> pairs) {
        List<SizeProduct> sizes = new ArrayList<>();
        List<ProductImage> images = new ArrayList<>();
        for (ProductPair pair : pairs) {
            String qtyStr = pair.getRawData().getQuantityString();
            if (qtyStr != null && !qtyStr.isBlank()) {
                for (String part : qtyStr.split(",")) {
                    String[] sizeQty = part.trim().split("-");
                    if (sizeQty.length == 2) {
                        try {
                            SizeProduct sp = new SizeProduct();
                            sp.setProduct(pair.getProduct());
                            sp.setSizeName(sizeQty[0].trim().toUpperCase());
                            sp.setTotal(Long.parseLong(sizeQty[1].trim()));
                            sizes.add(sp);
                        } catch (NumberFormatException ignored) {}
                    } else if (sizeQty.length == 3) {
                        // Định dạng: Size-Màu-SốLượng (vd: M-Đen-10)
                        try {
                            SizeProduct sp = new SizeProduct();
                            sp.setProduct(pair.getProduct());
                            sp.setSizeName(sizeQty[0].trim().toUpperCase());
                            String color = sizeQty[1].trim();
                            sp.setColor(color.isEmpty() ? null : color);
                            sp.setTotal(Long.parseLong(sizeQty[2].trim()));
                            sizes.add(sp);
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
            if (pair.getExtraImageNames() != null) {
                for (String url : pair.getExtraImageNames()) {
                    ProductImage pi = new ProductImage();
                    pi.setProduct(pair.getProduct());
                    pi.setImageUrl(url);
                    images.add(pi);
                }
            }
        }
        if (!sizes.isEmpty()) sizeProductRepository.saveAll(sizes);
        if (!images.isEmpty()) productImageRepository.saveAll(images);
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class ProductPair {
        private Product product;
        private ProductRawData rawData;
        private List<String> extraImageNames;
    }
}