package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.SaveSlot;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SaveSlotRepository extends JpaRepository<SaveSlot, Long> {

    /** 某账号的全部存档，最新的在前。 */
    List<SaveSlot> findByAccountIdOrderByCreatedAtDesc(Long accountId);

    Optional<SaveSlot> findByIdAndAccountId(Long id, Long accountId);
}
