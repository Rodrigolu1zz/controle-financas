package com.financas.cofrinho;

import java.math.BigDecimal;
import java.util.UUID;

public interface TotalCofrinhoContaProjection {
    UUID getContaId();
    BigDecimal getTotal();
}