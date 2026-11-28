package com.huellitas.veterinaria.repository;

import com.huellitas.veterinaria.entity.Cita;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Integer> {
    List<Cita> findByIdVeterinarioAndEstado(Integer idVeterinario, String estado);

    boolean existsByIdMascota(Integer idMascota);

    @EntityGraph(attributePaths = {"mascota", "servicio", "veterinario"})
    List<Cita> findAllByOrderByFechaDescHoraDescIdCitaDesc();

    @EntityGraph(attributePaths = {"mascota", "servicio", "veterinario"})
    List<Cita> findByIdVeterinarioOrderByFechaDescHoraDescIdCitaDesc(Integer idVeterinario);

    @EntityGraph(attributePaths = {"mascota", "servicio", "veterinario"})
    @Query("""
            select c from Cita c
            left join c.veterinario v
            where (:veterinarioId is null or c.idVeterinario = :veterinarioId)
              and (:estado = '' or c.estado = :estado)
              and (:fecha is null or c.fecha = :fecha)
              and (:texto = ''
                   or locate(lower(:texto), lower(c.mascota.nombre)) > 0
                   or locate(lower(:texto), lower(c.servicio.nombre)) > 0
                   or (c.motivoConsulta is not null and locate(lower(:texto), lower(c.motivoConsulta)) > 0)
                   or (v.nombreCompleto is not null and locate(lower(:texto), lower(v.nombreCompleto)) > 0))
            order by c.fecha desc, c.hora desc, c.idCita desc
            """)
    List<Cita> buscarAgenda(@Param("veterinarioId") Integer veterinarioId,
                            @Param("estado") String estado,
                            @Param("fecha") LocalDate fecha,
                            @Param("texto") String texto);

    @EntityGraph(attributePaths = {"mascota", "servicio", "veterinario"})
    Optional<Cita> findOneByIdCita(Integer idCita);

    @Query("select c.idVeterinario from Cita c where c.idCita = :id")
    Integer buscarIdVeterinario(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cita c where c.idCita = :id")
    Optional<Cita> bloquearPorId(@Param("id") Integer id);
}
