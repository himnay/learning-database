package com.learning.database.jdbc.dto;

import java.math.BigDecimal;

public record ProductUpsertRow(String name, BigDecimal price, String category) {}
