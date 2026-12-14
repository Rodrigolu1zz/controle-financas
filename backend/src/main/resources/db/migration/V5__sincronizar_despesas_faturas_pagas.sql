UPDATE despesas d
SET status = 'CONCLUIDA'
FROM faturas f
WHERE d.fatura_id = f.id
  AND f.status = 'PAGA'
  AND d.status <> 'CANCELADA';

UPDATE despesas d
SET status = 'PARCIAL'
FROM faturas f
WHERE d.fatura_id = f.id
  AND f.status = 'PARCIAL'
  AND d.status = 'PENDENTE';