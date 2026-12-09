package com.project.fashionstore.dtos;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AssignUserRolesDTO {
    @NotEmpty(message = "At least one role is required")
    private List<String> roleNames;
}
