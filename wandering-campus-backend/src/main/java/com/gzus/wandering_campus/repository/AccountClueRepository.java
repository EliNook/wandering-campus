package com.gzus.wandering_campus.repository;

import com.gzus.wandering_campus.entity.AccountClue;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountClueRepository extends JpaRepository<AccountClue, Long> {

    /** 某账号已收集的全部线索记录。 */
    List<AccountClue> findByAccountId(Long accountId);

    boolean existsByAccountIdAndClueId(Long accountId, Long clueId);

    Optional<AccountClue> findByAccountIdAndClueId(Long accountId, Long clueId);
}
