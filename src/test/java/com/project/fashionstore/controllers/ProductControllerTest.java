package com.project.fashionstore.controllers;

import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.exceptions.GlobalExceptionHandle;
import com.project.fashionstore.responses.ProductResponse;
import com.project.fashionstore.services.FileService;
import com.project.fashionstore.services.ProductService;
import com.project.fashionstore.utils.LocalizationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;
    @Mock
    private FileService fileService;
    @Mock
    private LocalizationUtils localizationUtils;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ProductController controller = new ProductController(productService, fileService, localizationUtils);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandle(new StaticMessageSource()))
                .addPlaceholderValue("api.prefix", "/api/v1")
                .build();
    }

    @Test
    void getProductDetail_sanPhamTonTai_traVe200Ok() throws Exception {
        // Arrange
        ProductResponse product = ProductResponse.builder()
                .id(12L)
                .name("Giày Adidas Gamecourt 3")
                .price(1290000.0)
                .inStock(true)
                .build();
        when(productService.getProductDetail(12L)).thenReturn(product);

        // Act & Assert
        mockMvc.perform(get("/api/v1/products/public/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.name").value("Giày Adidas Gamecourt 3"))
                .andExpect(jsonPath("$.price").value(1290000.0));
        verify(productService, times(1)).getProductDetail(12L);
    }

    @Test
    void getProductDetail_sanPhamKhongTonTai_traVe404NotFound() throws Exception {
        // Arrange
        when(productService.getProductDetail(999L))
                .thenThrow(new AppException(ErrorCode.PRODUCT_NOT_FOUND, "product.error.not_found"));

        // Act & Assert
        mockMvc.perform(get("/api/v1/products/public/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("product.error.not_found"));
    }

    @Test
    void searchProducts_thamSoHopLe_traVe200OkVaDanhSachPhanTrang() throws Exception {
        // Arrange
        ProductResponse item = ProductResponse.builder()
                .id(1L)
                .name("Áo Polo Coolmate")
                .price(299000.0)
                .build();
        Page<ProductResponse> page = new PageImpl<>(List.of(item));
        when(productService.searchProducts(eq("Polo"), eq(0L), eq(0.0), eq(0.0), isNull(), any(Pageable.class)))
                .thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/v1/products/public/search")
                        .param("keyword", "Polo")
                        .param("page", "0")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Áo Polo Coolmate"))
                .andExpect(jsonPath("$.total_elements").value(1));
        verify(productService, times(1))
                .searchProducts(eq("Polo"), eq(0L), eq(0.0), eq(0.0), isNull(), any(Pageable.class));
    }

    @Test
    void loadImage_anhKhongTonTai_traVe404NotFound() throws Exception {
        // Arrange
        when(fileService.loadImage("missing.jpg")).thenReturn(null);

        // Act & Assert
        mockMvc.perform(get("/api/v1/products/public/images/missing.jpg"))
                .andExpect(status().isNotFound());
    }
}
