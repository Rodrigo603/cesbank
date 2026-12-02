import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
import type { Conta } from '../../operacoesbancarias/transferencia/transferencia.api';
import type { ItemProduto, TipoAtivo } from '../produtoinvestimento/produto.api';

export type SituacaoAplicacao = 'ATIVA' | 'RESGATADA_PARCIALMENTE' | 'RESGATADA';
export interface ItemAplicacao {
  identificador: string;
  produto: string;
  nomeProduto: string;
  tipoAtivo: TipoAtivo;
  dataAplicacao: string;
  situacao: SituacaoAplicacao;
  valorAplicado: string;
  saldo: string;
  quantidade: number;
  codigoNegociacao: string | null;
}
export interface Posicao {
  itens: {
    produto: string;
    nome: string;
    tipoAtivo: TipoAtivo;
    valorAplicado: string;
    resultado: string;
    valorAtual: string;
  }[];
  totalAplicado: string;
  totalAtual: string;
}
export interface Detalhe {
  identificador: string;
  produto: string;
  tipoAtivo: TipoAtivo;
  situacao: SituacaoAplicacao;
  dataAplicacao: string;
  apuradoAte: string;
  carenciaAte: string | null;
  tipoRentabilidade: string | null;
  taxa: string | null;
  valorAplicado: string;
  saldo: string;
  codigoNegociacao: string | null;
  quantidade: number;
  precoMedio: string | null;
  cotacao: string | null;
  resgates: {
    data: string;
    valorBruto: string;
    impostoRenda: string;
    iof: string;
    custos: string;
    valorLiquido: string;
    quantidade: number;
  }[];
}
export interface Simulacao {
  data: string;
  valorBruto: string;
  principal: string;
  resultado: string;
  impostoRenda: string;
  iof: string;
  custos: string;
  valorLiquido: string;
  diasDecorridos: number;
  aliquotaIr: string;
  aliquotaIof: string;
  quantidade: number;
}
export interface PedidoResgate {
  valor?: { valor: string; moeda: string };
  quantidade?: number;
}
export interface PedidoAplicacao {
  produto: string;
  conta: string;
  valor?: { valor: string; moeda: string };
  quantidade?: number;
}

export interface IndicadorMercado {
  nome: string;
  valor: string;
  unidade: string;
  data: string;
  fonte: string;
}
export interface CotacaoMercado {
  codigo: string;
  preco: string;
  variacaoPercentual: string;
  atualizadoEm: string;
  fonte: string;
  reserva: boolean;
}
export interface Mercado {
  indicadores: IndicadorMercado[];
  cotacoes: CotacaoMercado[];
  corretagem: string;
  consultadoEm: string;
}
export const INTERVALO_MERCADO = 30_000;

export function compararValores(a: string, b: string): number {
  const [ia, da = ''] = a.replace('-', '').split('.');
  const [ib, db = ''] = b.replace('-', '').split('.');
  const xa = BigInt(ia + da.padEnd(4, '0').slice(0, 4)) * (a.startsWith('-') ? -1n : 1n);
  const xb = BigInt(ib + db.padEnd(4, '0').slice(0, 4)) * (b.startsWith('-') ? -1n : 1n);
  return xa === xb ? 0 : xa > xb ? 1 : -1;
}

export function custoEstimado(preco: string, quantidade: number, corretagem: string): string {
  const centavos = (v: string) => {
    const [i, d = ''] = v.split('.');
    return BigInt(i + d.padEnd(2, '0').slice(0, 2));
  };
  const total = centavos(preco) * BigInt(quantidade) + centavos(corretagem);
  const texto = total.toString().padStart(3, '0');
  return texto.slice(0, -2) + '.' + texto.slice(-2);
}

export const formatarPercentual = (valor: string) => valor.replace('-', '').replace('.', ',');
export const formatarHora = (instante: string) =>
  new Date(instante).toLocaleTimeString('pt-BR', { timeZone: 'America/Sao_Paulo' });
export const formatarData = (data: string) => data.split('-').reverse().join('/');

export const nomesSituacao: Record<SituacaoAplicacao, string> = {
  ATIVA: 'Ativa',
  RESGATADA_PARCIALMENTE: 'Resgatada parcialmente',
  RESGATADA: 'Resgatada',
};

export const baseAplicacao = '/investimentos/aplicacao';
const api = '/backend' + baseAplicacao;

export const consultaInclusaoAplicacao = queryOptions({
  queryKey: ['F013', 'aplicacao', 'inclusao'],
  queryFn: ({ signal }) =>
    chamarApi<{
      contas: { projecoes: Conta[]; total: number };
      produtos: { projecoes: ItemProduto[]; total: number };
    }>(api + '/inclusao', { signal }),
  retry: false,
});
export const consultaInvestimentos = queryOptions({
  queryKey: ['F013', 'aplicacao', 'pesquisa'],
  queryFn: ({ signal }) =>
    Promise.all([
      chamarApi<{ resultado: { projecoes: ItemAplicacao[]; total: number } }>(
        api + '/pesquisa?indicePagina=0&tamanhoPagina=100',
        { signal },
      ),
      chamarApi<Posicao>(api + '/posicao', { signal }),
    ]).then(([lista, posicao]) => ({ aplicacoes: lista.resultado.projecoes, posicao })),
  refetchInterval: INTERVALO_MERCADO,
  retry: false,
});
export const consultaMercado = queryOptions({
  queryKey: ['F013', 'mercado'],
  queryFn: ({ signal }) => chamarApi<Mercado>(api + '/mercado', { signal }),
  refetchInterval: INTERVALO_MERCADO,
  refetchIntervalInBackground: false,
  staleTime: 0,
  retry: 1,
});
export const consultaVisualizacao = (id: string) =>
  queryOptions({
    queryKey: ['F013', 'aplicacao', 'visualizacao', id],
    queryFn: ({ signal }) =>
      chamarApi<Detalhe>(api + '/' + encodeURIComponent(id) + '/visualizacao', { signal }),
    retry: false,
  });
export const aplicacaoApi = {
  aplicar: (pedido: PedidoAplicacao) =>
    chamarApi<{ identificador: string }>(api + '/aplicar', { method: 'POST', corpo: pedido }),
  simular: (id: string, pedido: PedidoResgate) =>
    chamarApi<Simulacao>(api + '/' + encodeURIComponent(id) + '/simular-resgate', {
      method: 'POST',
      corpo: pedido,
    }),
  resgatar: (id: string, pedido: PedidoResgate) =>
    chamarApi<Simulacao>(api + '/' + encodeURIComponent(id) + '/resgatar', {
      method: 'POST',
      corpo: pedido,
    }),
};
export const atualizarInvestimentos = () =>
  clienteConsultas.invalidateQueries({ queryKey: ['F013'] });
