package com.learning.database.jdbc.dto;

import java.math.BigDecimal;

public record NewEmployee(String firstName, String lastName, BigDecimal salary, int deptId) {}
