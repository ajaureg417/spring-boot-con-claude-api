package com.andres.course.claude.springboot.springapi.app.mappers;

import com.andres.course.claude.springboot.springapi.app.dto.RoleDto;
import com.andres.course.claude.springboot.springapi.app.models.Permission;
import com.andres.course.claude.springboot.springapi.app.models.Role;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class RoleMapper {

    /** entity -> dto; userCount no está en la entity: lo cuenta el service. */
    public RoleDto toDto(Role entity, long userCount) {
        if (entity == null) {
            return null;
        }
        return new RoleDto(entity.getId(), entity.getName(), entity.getDescription(), entity.getGrantedPermissions(),
                entity.isSystemRole(), userCount, entity.getCreatedAt(), entity.getUpdatedAt());
    }

    /** dto -> entity nueva: el único momento en que se asigna el nombre. */
    public Role toEntity(RoleDto dto) {
        if (dto == null) {
            return null;
        }
        Role entity = new Role();
        entity.setName(dto.name());
        updateEntity(dto, entity);
        return entity;
    }

    /** Copia los campos editables; el nombre no lo es. */
    public void updateEntity(RoleDto dto, Role entity) {
        entity.setDescription(StringUtils.hasText(dto.description()) ? dto.description().strip() : null);
        entity.setPermissions(Permission.withImplied(dto.permissions()));
    }
}
