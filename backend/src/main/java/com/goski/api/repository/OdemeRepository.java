package com.goski.api.repository;

import com.goski.api.entity.Odeme;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OdemeRepository extends JpaRepository<Odeme, Long> {

    List<Odeme> findByFaturaIdOrderByOdemeZamaniDesc(Long faturaId);
}
