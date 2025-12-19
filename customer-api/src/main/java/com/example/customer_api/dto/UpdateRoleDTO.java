package com.example.customer_api.dto;

import com.example.customer_api.entity.enums.Role;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class UpdateRoleDTO {
    @NotNull
    private Role role;
}
