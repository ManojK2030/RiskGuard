package com.riskguard.dto;

import com.riskguard.entity.User;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(@NotNull User.Role role) {
}
