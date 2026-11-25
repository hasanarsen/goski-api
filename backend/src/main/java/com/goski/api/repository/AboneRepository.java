package com.goski.api.repository;

import com.goski.api.entity.Abone;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AboneRepository extends JpaRepository<Abone, Long> {

    boolean existsByAboneNo(String aboneNo);

    boolean existsByAboneNoAndIdNot(String aboneNo, Long id);

    List<Abone> findByKullaniciEmail(String email);
}
