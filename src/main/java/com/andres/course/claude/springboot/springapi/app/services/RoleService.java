package com.andres.course.claude.springboot.springapi.app.services;

import com.andres.course.claude.springboot.springapi.app.dto.RoleDto;

import java.util.List;

public interface RoleService {

    /** Todos los roles por nombre: son pocos, no se paginan. */
    List<RoleDto> findAll();

    RoleDto findById(Long id);

    RoleDto create(RoleDto dto);

    /** Cambia la descripción y los permisos. Si cambian los permisos, cierra las sesiones de sus usuarios. */
    RoleDto update(Long id, RoleDto dto);

    void delete(Long id);
}
