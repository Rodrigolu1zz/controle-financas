package com.financas.cofrinho;

import java.math.BigDecimal;
import java.util.UUID;

public interface SaldoCofrinhoProjection {
    UUID getCofrinhoId();
    BigDecimal getSaldo();
}