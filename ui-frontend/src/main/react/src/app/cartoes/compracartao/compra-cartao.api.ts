import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

/** Valores monetários chegam como número com 2 casas (BigDecimal do backend). */
export type Valor = number | string;
export type Canal = 'PRESENCIAL' | 'NAO_PRESENCIAL' | 'APROXIMACAO';

export interface CartaoResumo {
  identificador: string;
  conta: string;
  situacao: 'INATIVO' | 'ATIVO' | 'BLOQUEADO' | 'CANCELADO';
  validade: string;
  limiteTotal: Valor;
  limiteUtilizado: Valor;
  limiteDisponivel: Valor;
}

export interface DadosCompra {
  cartoes: CartaoResumo[];
  hoje: string;
  cicloAtual: string;
  dataFechamento: string;
  dataVencimento: string;
  quantidadeMaximaParcelas: number;
  tetoAproximacaoSemSenha: Valor;
}

export interface OpcaoParcelamento {
  quantidade: number;
  valorParcela: Valor;
  total: Valor;
  encargos: Valor;
}

export interface Parcela {
  numero: number;
  quantidade: number;
  valor: Valor;
  principal: Valor;
  encargos: Valor;
  ciclo: string;
  antecipada: boolean;
  antecipadaEm: string | null;
}

export interface Compra {
  identificador: string;
  cartaoCredito: string;
  estabelecimento: string;
  valor: Valor;
  taxaMensal: Valor;
  canal: Canal;
  dataCompra: string;
  total: Valor;
  quantidadeParcelas: number;
  parcelas: Parcela[];
  contestacao: string | null;
}

export interface NovaCompra {
  cartaoCredito: string;
  estabelecimento: string;
  valor: string;
  quantidadeParcelas: number;
  taxaMensal: string;
  canal: Canal;
}

const BASE = '/backend/cartoes/compra-cartao';

export const consultaCompra = queryOptions({
  queryKey: ['F11', 'compra'],
  queryFn: ({ signal }) => chamarApi<DadosCompra>(`${BASE}/compra`, { signal }),
  retry: false,
});

export const consultaCompras = queryOptions({
  queryKey: ['F11', 'compras'],
  queryFn: ({ signal }) =>
    chamarApi<{ resultado: { projecoes: Compra[]; total: number } }>(
      `${BASE}/pesquisa?ordenacao=DATA_COMPRA&descendente=true&tamanhoPagina=50`,
      { signal },
    ),
  retry: false,
});

export async function carregarCompra() {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaCompra),
    clienteConsultas.ensureQueryData(consultaCompras),
  ]);
  return null;
}

/** Aceita "1.234,56", "1234,56" ou "1234.56" e envia com ponto decimal. */
export function dinheiroEnvio(valor: string): string {
  const limpo = valor.trim();
  return limpo.includes(',') ? limpo.replace(/\./g, '').replace(',', '.') : limpo;
}

export const compraCartaoApi = {
  simular: (valor: string, taxaMensal: string) =>
    chamarApi<OpcaoParcelamento[]>(`${BASE}/simular`, {
      method: 'POST',
      corpo: { valor: dinheiroEnvio(valor), taxaMensal: dinheiroEnvio(taxaMensal || '0') },
    }),
  antecipar: (compra: string, parcela: number) =>
    chamarApi<Compra>(`${BASE}/antecipar`, { method: 'POST', corpo: { compra, parcela } }),
  comprar: (compra: NovaCompra) =>
    chamarApi<Compra>(`${BASE}/comprar`, {
      method: 'POST',
      corpo: {
        ...compra,
        valor: dinheiroEnvio(compra.valor),
        taxaMensal: dinheiroEnvio(compra.taxaMensal || '0'),
      },
    }),
};

/** Depois de uma compra ou antecipação, o limite, a lista e o saldo da conta (F002) mudam. */
export function atualizarCompras() {
  return Promise.all([
    clienteConsultas.invalidateQueries({ queryKey: ['F11'] }),
    clienteConsultas.invalidateQueries({ queryKey: ['F002'] }),
  ]);
}
