-- Promove o PRIMEIRO administrador da plataforma (execute uma vez, direto no banco).
-- Os próximos podem ser promovidos pela tela "Administração da plataforma".
-- Troque o e-mail pelo da sua conta já cadastrada no sistema.
-- Depois de executar, saia e entre de novo no sistema para o menu aparecer.
UPDATE USUARIO SET SUPER_ADMIN = 1 WHERE EMAIL = 'seu-email@exemplo.com';
SELECT ID_USUARIO, NOME, EMAIL, SUPER_ADMIN FROM USUARIO WHERE SUPER_ADMIN = 1;
