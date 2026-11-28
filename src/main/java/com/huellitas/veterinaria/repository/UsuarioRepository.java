package com.huellitas.veterinaria.repository;

import com.huellitas.veterinaria.entity.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByUsuario(String usuario);
    Optional<Usuario> findByUsuarioIgnoreCase(String usuario);
    List<Usuario> findByActivoTrueAndRolNombre(String nombre);
    long countByActivoTrue();

    @EntityGraph(attributePaths = "rol")
    @Query("""
            select u from Usuario u
            where :texto = ''
               or locate(lower(:texto), lower(u.nombreCompleto)) > 0
               or locate(lower(:texto), lower(u.usuario)) > 0
               or (u.correo is not null and locate(lower(:texto), lower(u.correo)) > 0)
            order by u.nombreCompleto asc, u.idUsuario asc
            """)
    List<Usuario> buscar(@Param("texto") String texto);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.idUsuario = :id")
    Optional<Usuario> bloquearPorId(@Param("id") Integer id);

}