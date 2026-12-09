package com.financas.conta;

import java.math.BigDecimal;
import java.util.UUID;

public interface SaldoContaProjection {
    UUID getContaId();
    BigDecimal getSaldoAtual();
}