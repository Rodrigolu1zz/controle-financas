INSERT INTO usuarios (id, nome, email)
VALUES ('00000000-0000-0000-0000-000000000001', 'Usuário Dev', 'dev@financas.local')
ON CONFLICT (id) DO NOTHING;