import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
export interface PoliticaCredito {
  valorMinimo: string;
  valorMaximo: string;
  mesesMinimos: number;
  mesesMaximos: number;
  jurosMensais: string;
  comprometimentoMaximo: string;
  validadeMinutos: number;
  carenciaDias: number;
}
export interface ContaLiberacao {
  identificador: string;
  instituicao: string;
  agencia: string;
  numero: string;
  ativa: boolean;
}
export const consultaContasLiberacao = queryOptions({
  queryKey: ['F9', 'contas-liberacao'],
  queryFn: async ({ signal }) => {
    const contas: ContaLiberacao[] = [];
    let pagina = 0;
    let total: number;
    do {
      const resposta = await chamarApi<{
        resultado: { projecoes: ContaLiberacao[]; total: number };
      }>(
        `/backend/operacoesbancarias/conta-bancaria/pesquisa?indicePagina=${pagina}&tamanhoPagina=100`,
        { signal },
      );
      total = resposta.resultado.total;
      if (resposta.resultado.projecoes.length === 0 && contas.length < total)
        throw new Error('A consulta de contas retornou uma página incompleta. Tente novamente.');
      contas.push(...resposta.resultado.projecoes);
      pagina++;
    } while (contas.length < total);
    return contas.filter((conta) => conta.ativa && conta.instituicao === '12345678');
  },
  retry: false,
});
export interface Parcela {
  numero: number;
  vencimento: string;
  valor: string;
  juros: string;
  amortizacao: string;
  situacao: string;
}
export interface Proposta {
  contratoAssociado?: string;
  situacaoContrato?: string;
  identificador: string;
  situacao: string;
  valor: string;
  meses: number;
  jurosMensais: string;
  parcela: string;
  total: string;
  tarifa: string;
  tributo: string;
  liquido: string;
  cetMensal: string;
  cetAnual: string;
  expiraEm: string;
  decisao?: { resultado: string; motivo: string };
  parcelas: Parcela[];
}
export interface Contrato {
  identificador: string;
  situacao: string;
  conta?: string;
  valor: string;
  saldoPrincipal: string;
  parcelas: Parcela[];
  historico: { situacao: string; motivo: string; instante: string }[];
}
export type ModalidadeQuitacao = 'TOTAL' | 'REDUZIR_PARCELA' | 'REDUZIR_PRAZO';
export interface SimulacaoQuitacao {
  modalidade: ModalidadeQuitacao;
  principal: string;
  encargos: string;
  descontoJuros: string;
  valorPagar: string;
  data: string;
}
export const consultaPolitica = queryOptions({
  queryKey: ['F9', 'politica'],
  queryFn: ({ signal }) =>
    chamarApi<PoliticaCredito>('/backend/credito/proposta-credito/inclusao', { signal }),
  retry: false,
});
export const consultaContratos = (pagina = 0) =>
  queryOptions({
    queryKey: ['F9', 'contratos', pagina],
    queryFn: ({ signal }) =>
      chamarApi<{ contratos: Contrato[]; total: number }>(
        `/backend/credito/contrato-emprestimo/pesquisa?pagina=${pagina}`,
        { signal },
      ),
    retry: false,
  });
export const consultaContrato = (id: string) =>
  queryOptions({
    queryKey: ['F9', 'contrato', id],
    queryFn: ({ signal }) =>
      chamarApi<Contrato>(
        `/backend/credito/contrato-emprestimo/${encodeURIComponent(id)}/visualizacao`,
        { signal },
      ),
    retry: false,
  });
export async function loaderSimulacao() {
  return clienteConsultas.ensureQueryData(consultaPolitica);
}
export async function loaderContratos() {
  return clienteConsultas.ensureQueryData(consultaContratos());
}
export async function loaderContrato({ params }: { params: Record<string, string | undefined> }) {
  if (!params['identificador']) throw new Error('Contrato não informado.');
  return clienteConsultas.ensureQueryData(consultaContrato(params['identificador']));
}
function dinheiroEnvio(valor: string) {
  const texto = valor.replace(',', '.');
  if (!/^\d{1,15}(\.\d{1,2})?$/.test(texto)) throw new Error('Informe um valor monetário válido.');
  const [inteiro, decimal = ''] = texto.split('.');
  return `${inteiro}.${decimal.padEnd(2, '0')}`;
}
export const emprestimoApi = {
  cancelar: (id: string, motivo: string) =>
    chamarApi<Contrato>(`/backend/credito/contrato-emprestimo/${id}/cancelar`, {
      method: 'POST',
      corpo: { motivo },
    }),
  simular: (dados: { valor: string; meses: number; primeiroVencimento: string }) =>
    chamarApi<Proposta>('/backend/credito/proposta-credito/simular', {
      method: 'POST',
      corpo: { ...dados, valor: dinheiroEnvio(dados.valor) },
    }),
  analisar: (id: string) =>
    chamarApi<Proposta>(`/backend/credito/proposta-credito/${id}/analisar`, { method: 'POST' }),
  contratar: (id: string, conta: string, valorAceito: string) =>
    chamarApi<Contrato>(`/backend/credito/proposta-credito/${id}/contratar`, {
      method: 'POST',
      corpo: { conta, valorAceito: dinheiroEnvio(valorAceito) },
    }),
  simularQuitacao: (id: string, modalidade: ModalidadeQuitacao, valor: string, comando: string) =>
    chamarApi<SimulacaoQuitacao>(`/backend/credito/contrato-emprestimo/${id}/simular-quitacao`, {
      method: 'POST',
      corpo: { modalidade, valor: dinheiroEnvio(valor), comando },
    }),
  quitar: (
    id: string,
    modalidade: ModalidadeQuitacao,
    valor: string,
    comando: string,
    valorEsperado: string,
  ) =>
    chamarApi<Contrato>(`/backend/credito/contrato-emprestimo/${id}/quitar`, {
      method: 'POST',
      corpo: {
        modalidade,
        valor: dinheiroEnvio(valor),
        comando,
        valorEsperado: dinheiroEnvio(valorEsperado),
      },
    }),
};
export function reais(valor: string) {
  const texto = String(valor);
  if (!/^\d+([.]\d{1,2})?$/.test(texto)) throw new Error('Valor monetário inválido recebido.');
  const [inteiro = '0', decimal = ''] = texto.split('.');
  return `R$\u00a0${new Intl.NumberFormat('pt-BR').format(BigInt(inteiro))},${decimal.padEnd(2, '0')}`;
}
export const percentual = (valor: string) =>
  `${(Number(valor) * 100).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}%`;
export const situacaoLegivel = (valor: string) =>
  ({
    EM_ATRASO: 'Em atraso',
    ATIVO: 'Ativo',
    LIQUIDADO: 'Liquidado',
    APROVADO: 'Aprovado',
    RECUSADO: 'Recusado',
    CANCELADO: 'Cancelado',
    EM_ANALISE: 'Em análise',
    PENDENTE: 'Pendente',
    PAGA: 'Paga',
    ANTECIPADA: 'Antecipada',
  })[valor] ?? valor;
export const dataLegivel = (valor: string) =>
  new Date(`${valor}T12:00:00`).toLocaleDateString('pt-BR');

export function primeiroVencimentoMinimo(carenciaDias: number, agora = new Date()) {
  const partes = new Intl.DateTimeFormat('en', {
    timeZone: 'America/Sao_Paulo',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(agora);
  const parte = (tipo: string) => Number(partes.find((p) => p.type === tipo)?.value);
  return new Date(Date.UTC(parte('year'), parte('month') - 1, parte('day') + carenciaDias))
    .toISOString()
    .slice(0, 10);
}
