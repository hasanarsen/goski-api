package com.goski.api.repository;

import com.goski.api.entity.TarifeKademe;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TarifeKademeRepository extends JpaRepository<TarifeKademe, Long> {

    List<TarifeKademe> findByTarifeIdOrderByAltLimitM3Asc(Long tarifeId);

    void deleteByTarifeId(Long tarifeId);
}
