package com.huellitas.veterinaria.repository;

import com.huellitas.veterinaria.entity.Mascota;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MascotaRepository
        extends JpaRepository<Mascota, Integer> {

    List<Mascota> findByIdPropietario(Integer idPropietario);

    boolean existsByIdPropietario(Integer idPropietario);

    @EntityGraph(attributePaths = "propietario")
    @Query("""
            select m from Mascota m
            where (:propietarioId is null or m.idPropietario = :propietarioId)
                and (:texto = ''
                    or locate(lower(:texto), lower(m.nombre)) > 0
                    or locate(lower(:texto), lower(m.propietario.nombre)) > 0
                    or locate(lower(:texto), lower(m.propietario.cedula)) > 0)
            order by m.nombre, m.idMascota
            """)
    List<Mascota> buscar(@Param("propietarioId") Integer propietarioId, @Param("texto") String texto);
}
