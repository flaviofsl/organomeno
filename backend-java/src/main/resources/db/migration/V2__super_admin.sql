-- Administrador da plataforma (super admin): acesso à área /admin para gerenciar todas as famílias.
alter table USUARIO add column SUPER_ADMIN bit not null default 0;
