import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { formatarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import {
  atualizarProdutos,
  baseProduto,
  consultaInclusaoProduto,
  consultaProdutos,
  descreverRentabilidade,
  nomesTipoAtivo,
  produtoApi,
} from './produto.api';

export const loader = () =>
  Promise.all([
    clienteConsultas.ensureQueryData(consultaProdutos),
    clienteConsultas.ensureQueryData(consultaInclusaoProduto),
  ]);

export function ListaProdutos() {
  const { data } = useSuspenseQuery(consultaProdutos);
  const { data: inclusao } = useSuspenseQuery(consultaInclusaoProduto);
  const { publicar } = useNotificacoes();
  const administrador = inclusao.autorizacoes.incluir;
  const excluir = useMutation({
    mutationFn: produtoApi.excluir,
    onSuccess: async () => {
      await atualizarProdutos();
      publicar('sucesso', 'Produto excluído');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Produtos de investimento</h1>
      <div className={estilos['acoes']}>
        <Link to="/investimentos/aplicacao/pesquisa">Meus investimentos</Link>
        {administrador && <Link to={baseProduto + '/inclusao'}>Novo produto</Link>}
      </div>
      <table className={estilos['tabela']}>
        <thead>
          <tr>
            <th>Nome</th>
            <th>Tipo</th>
            <th>Rentabilidade</th>
            <th>Liquidez</th>
            <th className={estilos['valor']}>Mínimo</th>
            <th>Situação</th>
            {administrador && (
              <th>
                <span className="visually-hidden">Ações</span>
              </th>
            )}
          </tr>
        </thead>
        <tbody>
          {data.resultado.projecoes.map((p) => (
            <tr key={p.identificador}>
              <td>
                {p.nome}
                {p.codigoNegociacao && ` (${p.codigoNegociacao})`}
              </td>
              <td>{nomesTipoAtivo[p.tipoAtivo]}</td>
              <td>{descreverRentabilidade(p.tipoRentabilidade, p.taxa)}</td>
              <td>{p.liquidez === 'DIARIA' ? 'Diária' : `Carência de ${p.carenciaDias} dias`}</td>
              <td className={estilos['valor']}>{formatarValor(p.aplicacaoMinima)}</td>
              <td>{p.disponivel ? 'Disponível' : 'Indisponível'}</td>
              {administrador && (
                <td>
                  <Link
                    to={baseProduto + '/' + encodeURIComponent(p.identificador) + '/alteracao'}
                  >
                    Editar
                  </Link>{' '}
                  <button
                    type="button"
                    disabled={excluir.isPending}
                    onClick={() => excluir.mutate(p.identificador)}
                  >
                    Excluir
                  </button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </main>
  );
}
