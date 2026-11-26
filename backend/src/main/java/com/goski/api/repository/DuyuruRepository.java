package com.goski.api.repository;

import com.goski.api.entity.Duyuru;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DuyuruRepository extends JpaRepository<Duyuru, Long> {

    List<Duyuru> findByYayindaTrueOrderByBaslangicZamaniDesc();

    List<Duyuru> findAllByOrderByBaslangicZamaniDesc();
}
