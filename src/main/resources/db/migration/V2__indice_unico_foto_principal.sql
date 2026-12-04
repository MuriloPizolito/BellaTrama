CREATE UNIQUE INDEX uk_foto_principal_por_produto
ON public.tb_foto (produto_id)
WHERE principal = TRUE;