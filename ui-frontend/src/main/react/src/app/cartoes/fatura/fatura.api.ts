import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
import { dinheiroEnvio, type CartaoResumo, type Valor } from '../compracartao/compra-cartao.api';

export type SituacaoFatura = 'ABERTA' | 'FECHADA' | 'PAGA' | 'PAGA_PARCIALMENTE' | 'EM_ATRASO';

export interface LancamentoFatura {
  tipo: 'COMPRA' | 'SALDO_REMANESCENTE' | 'ENCARGO' | 'TARIFA' | 'CREDITO_ESTORNO';
  data: string;
  descricao: string;
  valor: Valor;
  compra: string | null;
  suspenso: boolean;
}

export interface MudancaSituacao {
  situacao: SituacaoFatura;
  momento: string;
  responsavel: string;
}

export type FormaPagamento = 'TOTAL' | 'MINIMO' | 'PARCIAL';

export interface PagamentoFatura {
  forma: FormaPagamento;
  valor: Valor;
  momentoRegistro: string;
  responsavel: string;
  momentoLiquidacao: string | null;
  liquidado: boolean;
  dataPrevistaLiquidacao: string;
}

export interface Fatura {
  identificador: string;
  cartaoCredito: string;
  ciclo: string;
  situacao: SituacaoFatura;
  dataFechamento: string;
  dataVencimento: string;
  disponivel: boolean;
  dataDisponibilizacao: string;
  diasAntecedencia: number;
  valorTotal: Valor;
  valorMinimo: Valor | null;
  lancamentos: LancamentoFatura[];
  historico: MudancaSituacao[];
  valorPago: Valor;
  valorEmProcessamento: Valor;
  valorAPagar: Valor;
  minimoAPagar: Valor;
  saldoTransferido: Valor | null;
  pagamentos: PagamentoFatura[];
  bloqueouCartao: boolean;
}

export interface DadosFaturas {
  cartoes: CartaoResumo[];
  hoje: string;
  abertas: Fatura[];
}

const BASE = '/backend/cartoes/fatura';

export const consultaFaturas = queryOptions({
  queryKey: ['F11', 'faturas'],
  queryFn: ({ signal }) => chamarApi<DadosFaturas>(`${BASE}/faturas`, { signal }),
  retry: false,
});

export const consultaFaturasFechadas = queryOptions({
  queryKey: ['F11', 'faturas-fechadas'],
  queryFn: ({ signal }) =>
    chamarApi<{ resultado: { projecoes: Fatura[]; total: number } }>(
      `${BASE}/pesquisa?ordenacao=CICLO&descendente=true&tamanhoPagina=24`,
      { signal },
    ),
  retry: false,
});

export async function carregarFaturas() {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaFaturas),
    clienteConsultas.ensureQueryData(consultaFaturasFechadas),
  ]);
  return null;
}

export const faturaApi = {
  pagar: (fatura: string, forma: FormaPagamento, valor?: string) =>
    chamarApi<Fatura>(`${BASE}/pagar`, {
      method: 'POST',
      corpo: { fatura, forma, valor: forma === 'PARCIAL' && valor ? dinheiroEnvio(valor) : null },
    }),
};

/** Pagar muda a fatura, o limite, as compras e o saldo da conta (F002). */
export function atualizarFaturas() {
  return Promise.all([
    clienteConsultas.invalidateQueries({ queryKey: ['F11'] }),
    clienteConsultas.invalidateQueries({ queryKey: ['F002'] }),
  ]);
}
