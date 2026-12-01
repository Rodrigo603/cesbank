import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import type { LoaderFunctionArgs } from 'react-router';
import { Link, useNavigate, useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { normalizarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import { FormularioProduto } from './FormularioProduto';
import type { Produto } from './produto.api';
import { atualizarProdutos, baseProduto, consultaAlteracaoProduto, produtoApi } from './produto.api';

export const loader = ({ params }: LoaderFunctionArgs) =>
  clienteConsultas.ensureQueryData(consultaAlteracaoProduto(params['identificador'] ?? ''));

export function EditarProduto() {
  const { identificador = '' } = useParams();
  const { data } = useSuspenseQuery(consultaAlteracaoProduto(identificador));
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const a = data.agregado;
  const existente: Produto = {
    ...a,
    rentabilidade: a.rentabilidade
      ? { tipo: a.rentabilidade.tipo, taxa: String(a.rentabilidade.taxa) }
      : null,
    aplicacaoMinima: {
      valor: normalizarValor(String(a.aplicacaoMinima.valor)) ?? String(a.aplicacaoMinima.valor),
      moeda: a.aplicacaoMinima.moeda,
    },
  };
  const acao = useMutation({
    mutationFn: (p: Produto) => produtoApi.alterar(identificador, p),
    onSuccess: async () => {
      await atualizarProdutos();
      publicar('sucesso', 'Produto alterado');
      await navegar(baseProduto + '/pesquisa');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Editar produto de investimento</h1>
      <Link to={baseProduto + '/pesquisa'}>Produtos</Link>
      <FormularioProduto
        existente={existente}
        ocupado={acao.isPending}
        enviar={(p) => acao.mutate(p)}
      />
    </main>
  );
}
