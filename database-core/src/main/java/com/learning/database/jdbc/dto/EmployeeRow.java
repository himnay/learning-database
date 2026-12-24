package com.learning.database.jdbc.dto;

import java.math.BigDecimal;

public record EmployeeRow(int id, String firstName, String lastName, BigDecimal salary) {}
