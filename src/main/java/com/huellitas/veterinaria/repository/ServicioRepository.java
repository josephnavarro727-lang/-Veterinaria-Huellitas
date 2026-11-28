package com.huellitas.veterinaria.repository;

import com.huellitas.veterinaria.entity.Servicio;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository
        extends JpaRepository<Servicio, Integer> {

    List<Servicio> findByActivoTrue();

    @EntityGraph(attributePaths = "categoria")
    List<Servicio> findByActivoTrueOrderByNombreAsc();

    @EntityGraph(attributePaths = "categoria")
    List<Servicio> findTop3ByActivoTrueOrderByNombreAsc();

    long countByActivoTrue();

    @EntityGraph(attributePaths = "categoria")
    List<Servicio> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = "categoria")
    Optional<Servicio> findByIdServicio(Integer idServicio);

    boolean existsByCategoria_Id(Long categoriaId);
}
