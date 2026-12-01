import { useMutation } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router';
import { mensagemErro, useNotificacoes } from '../../../d5';
import estilos from '../investimento.module.css';
import { FormularioProduto } from './FormularioProduto';
import { atualizarProdutos, baseProduto, produtoApi } from './produto.api';

export function NovoProduto() {
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const acao = useMutation({
    mutationFn: produtoApi.incluir,
    onSuccess: async () => {
      await atualizarProdutos();
      publicar('sucesso', 'Produto cadastrado');
      await navegar(baseProduto + '/pesquisa');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Novo produto de investimento</h1>
      <Link to={baseProduto + '/pesquisa'}>Produtos</Link>
      <FormularioProduto ocupado={acao.isPending} enviar={(p) => acao.mutate(p)} />
    </main>
  );
}
