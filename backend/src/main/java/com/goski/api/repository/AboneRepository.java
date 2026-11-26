package com.goski.api.repository;

import com.goski.api.entity.Abone;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AboneRepository extends JpaRepository<Abone, Long> {

    boolean existsByAboneNo(String aboneNo);

    boolean existsByAboneNoAndIdNot(String aboneNo, Long id);

    @EntityGraph(attributePaths = "kullanici")
    Optional<Abone> findByAboneNoIgnoreCase(String aboneNo);

    List<Abone> findByKullaniciEmail(String email);
}
