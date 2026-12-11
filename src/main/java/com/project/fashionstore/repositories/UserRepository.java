package com.project.fashionstore.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import com.project.fashionstore.entity.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;


import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByPhoneNumber(String phoneNumber);
    Optional<User> findByPhoneNumber(String phoneNumber);

    long countByRoleId(Long roleId);

    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE r.id = :roleId")
    long countAssignedUsersByRoleId(@Param("roleId") Long roleId);

    @Query("SELECT u FROM User u WHERE " +
            "(:keyword IS NULL OR :keyword = '' OR " +
            "LOWER(u.fullName) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "LOWER(u.fullName) LIKE LOWER(CONCAT('% ', :keyword, '%')) OR " +
            "u.phoneNumber LIKE CONCAT(:keyword, '%')) " +
            "AND (:active IS NULL OR u.active = :active) " +
            "ORDER BY u.fullName ASC")
    Page<User> findAllUsers(
            @Param("keyword") String keyword,
            @Param("active") Boolean active,
            Pageable pageable
    );
}

