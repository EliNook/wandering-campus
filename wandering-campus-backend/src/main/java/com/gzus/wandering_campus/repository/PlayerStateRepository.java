package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.PlayerState;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerStateRepository extends JpaRepository<PlayerState, Long> {
    Optional<PlayerState> findByAccountId(Long accountId);
}
