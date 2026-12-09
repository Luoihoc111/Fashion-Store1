package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.Token;
import com.project.fashionstore.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TokenRepository extends JpaRepository<Token, Long> {
    List<Token> findByUser(User user);

    Optional<Token> findByToken(String token);
}