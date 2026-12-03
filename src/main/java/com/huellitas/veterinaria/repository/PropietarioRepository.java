package com.huellitas.veterinaria.repository;

import com.huellitas.veterinaria.entity.Propietario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PropietarioRepository
        extends JpaRepository<Propietario, Integer> {

    Optional<Propietario> findByCedula(String cedula);

    List<Propietario> findByNombreContainingIgnoreCaseOrCedulaContainingIgnoreCaseOrderByNombreAscIdPropietarioAsc(
            String nombre, String cedula);
}
