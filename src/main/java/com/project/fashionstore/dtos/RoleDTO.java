package com.project.fashionstore.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RoleDTO {
    @NotBlank(message = "Role name is required")
    private String name;

    private List<String> permissionNames;
}
