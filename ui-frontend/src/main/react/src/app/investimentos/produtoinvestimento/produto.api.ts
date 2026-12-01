import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

export type TipoAtivo = 'CDB' | 'FUNDO' | 'ACAO';
export type TipoRentabilidade = 'PREFIXADO' | 'POS_FIXADO_CDI' | 'HIBRIDO_IPCA';
export type Liquidez = 'DIARIA' | 'CARENCIA';

export interface Produto {
  identificador?: string | null;
  nome: string;
  tipoAtivo: TipoAtivo;
  rentabilidade: { tipo: TipoRentabilidade; taxa: string } | null;
  liquidez: Liquidez;
  carenciaDias: number;
  aplicacaoMinima: { valor: string; moeda: string };
  codigoNegociacao: string | null;
  disponivel: boolean;
}
export interface ItemProduto {
  identificador: string;
  nome: string;
  tipoAtivo: TipoAtivo;
  tipoRentabilidade: TipoRentabilidade | null;
  taxa: string | null;
  liquidez: Liquidez;
  carenciaDias: number;
  aplicacaoMinima: string;
  codigoNegociacao: string | null;
  disponivel: boolean;
}
interface Autorizacoes {
  incluir: boolean;
  buscar: boolean;
  alterar: boolean;
  excluir: boolean;
}

export const nomesTipoAtivo: Record<TipoAtivo, string> = {
  CDB: 'CDB',
  FUNDO: 'Fundo',
  ACAO: 'Ação',
};
export const nomesRentabilidade: Record<TipoRentabilidade, string> = {
  PREFIXADO: 'Prefixado (% a.a.)',
  POS_FIXADO_CDI: 'Pós-fixado (% do CDI)',
  HIBRIDO_IPCA: 'Híbrido (IPCA + % a.a.)',
};

export function descreverRentabilidade(tipo: TipoRentabilidade | null, taxa: string | null) {
  if (!tipo || !taxa) return 'Renda variável';
  const valor = taxa.replace(/\.?0+$/, '').replace('.', ',');
  if (tipo === 'PREFIXADO') return `${valor}% a.a.`;
  if (tipo === 'POS_FIXADO_CDI') return `${valor}% do CDI`;
  return `IPCA + ${valor}% a.a.`;
}

export const baseProduto = '/investimentos/produto-investimento';
const api = '/backend' + baseProduto;

export const consultaInclusaoProduto = queryOptions({
  queryKey: ['F013', 'produto', 'inclusao'],
  queryFn: ({ signal }) =>
    chamarApi<{ autorizacoes: Autorizacoes }>(api + '/inclusao', { signal }),
  retry: false,
});
export const consultaProdutos = queryOptions({
  queryKey: ['F013', 'produto', 'pesquisa'],
  queryFn: ({ signal }) =>
    chamarApi<{ resultado: { projecoes: ItemProduto[]; total: number } }>(
      api + '/pesquisa?indicePagina=0&tamanhoPagina=100',
      { signal },
    ),
  retry: false,
});
export const consultaAlteracaoProduto = (id: string) =>
  queryOptions({
    queryKey: ['F013', 'produto', 'alteracao', id],
    queryFn: ({ signal }) =>
      chamarApi<{
        agregado: Omit<Produto, 'rentabilidade' | 'aplicacaoMinima'> & {
          rentabilidade: { tipo: TipoRentabilidade; taxa: number | string } | null;
          aplicacaoMinima: { valor: number | string; moeda: string };
        };
        autorizacoes: Autorizacoes;
      }>(api + '/' + encodeURIComponent(id) + '/alteracao', { signal }),
    retry: false,
  });
export const produtoApi = {
  incluir: (produto: Produto) =>
    chamarApi<void>(api + '/incluir', { method: 'POST', corpo: produto }),
  alterar: (id: string, produto: Produto) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/alterar', {
      method: 'POST',
      corpo: { ...produto, identificador: id },
    }),
  excluir: (id: string) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/excluir', { method: 'POST' }),
};
export const atualizarProdutos = () =>
  clienteConsultas.invalidateQueries({ queryKey: ['F013'] });
