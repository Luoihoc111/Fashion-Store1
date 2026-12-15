package com.project.fashionstore.components;

import com.project.fashionstore.entity.Permission;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.repositories.PermissionRepository;
import com.project.fashionstore.repositories.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Khởi tạo dữ liệu RBAC (Permissions & Roles mặc định) khi ứng dụng khởi động.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RbacDataSeeder implements CommandLineRunner {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    private static final Map<String, String> DEFAULT_PERMISSIONS = new LinkedHashMap<>() {{
        put("PRODUCT_CREATE", "Tạo mới sản phẩm");
        put("PRODUCT_UPDATE", "Cập nhật thông tin & tồn kho sản phẩm");
        put("PRODUCT_DELETE", "Xóa mềm sản phẩm");
        put("PRODUCT_IMPORT", "Import sản phẩm từ file Excel");
        put("CATEGORY_MANAGE", "Quản lý danh mục sản phẩm");
        put("ORDER_VIEW_ALL", "Xem toàn bộ đơn hàng");
        put("ORDER_UPDATE", "Cập nhật thông tin đơn hàng");
        put("ORDER_UPDATE_STATUS", "Cập nhật trạng thái đơn hàng");
        put("ORDER_UPDATE_PAYMENT", "Cập nhật trạng thái thanh toán đơn COD");
        put("COUPON_MANAGE", "Quản lý mã giảm giá");
        put("USER_MANAGE", "Xem danh sách & khóa/mở khóa tài khoản");
        put("REVENUE_VIEW", "Xem báo cáo doanh thu, RFM, Retention & xuất Excel");
        put("COMMENT_MODERATE", "Xóa bình luận vi phạm");
        put("PAYMENT_VIEW", "Xem lịch sử giao dịch thanh toán");
        put("ROLE_MANAGE", "Quản lý vai trò và phân quyền RBAC");
    }};

    @Override
    @Transactional
    public void run(String... args) {
        // Khi app vua khoi dong, tu dong kiem tra va tao du 15 quyen (Permission) mac dinh trong DB
        Set<Permission> allPermissions = new HashSet<>();

        for (Map.Entry<String, String> entry : DEFAULT_PERMISSIONS.entrySet()) {
            // Neu quyen chua co trong bang permissions thi tao moi
            Permission permission = permissionRepository.findByName(entry.getKey())
                    .orElseGet(() -> permissionRepository.save(
                            Permission.builder()
                                    .name(entry.getKey())
                                    .description(entry.getValue())
                                    .build()
                    ));
            allPermissions.add(permission);
        }

        // ADMIN: luon duoc cap toan bo 15 quyen quan tri
        Role adminRole = roleRepository.findByName(Role.ADMIN)
                .orElseGet(() -> roleRepository.save(Role.builder().name(Role.ADMIN).build()));
        adminRole.setPermissions(new HashSet<>(allPermissions));
        roleRepository.save(adminRole);

        // Đồng bộ quyền cho ROLE_ADMIN nếu database đã có role này sẵn
        roleRepository.findByName("ROLE_ADMIN").ifPresent(legacyAdminRole -> {
            legacyAdminRole.setPermissions(new HashSet<>(allPermissions));
            roleRepository.save(legacyAdminRole);
        });

        // USER: vai trò khách hàng mặc định (0 quyen quan tri - nguyen tac Least Privilege)
        roleRepository.findByName(Role.USER)
                .orElseGet(() -> roleRepository.save(Role.builder().name(Role.USER).build()));

        log.info("✅ RBAC initialized: {} permissions ready.", allPermissions.size());
    }
}
