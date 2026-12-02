import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
import { dinheiroEnvio } from '../../cartoes/compracartao/compra-cartao.api';

export type Valor = number | string;
export type TipoObjetoContestado = 'COMPRA_CARTAO' | 'TRANSACAO_CONTA';
export type SituacaoContestacao =
  'ABERTA' | 'EM_ANALISE' | 'PROCEDENTE' | 'IMPROCEDENTE' | 'ENCERRADA';

export interface ObjetoContestado {
  tipo: TipoObjetoContestado;
  referencia: string;
  titular: string;
  descricao: string;
  valor: Valor;
  data: string;
}

export interface TransacaoContestavel {
  objeto: ObjetoContestado;
  protocoloEmAberto: string | null;
}

export interface NotificacaoCliente {
  mensagem: string;
  momento: string;
}

export interface MudancaSituacao {
  situacao: SituacaoContestacao;
  momento: string;
  responsavel: string;
  detalhe: string;
}

export type MotivoDevolucao = 'MD06' | 'BE08' | 'FR01';

export interface DevolucaoContestacao {
  motivo: MotivoDevolucao;
  valor: Valor;
  solicitadaEm: string;
  iniciarAte: string;
  efetivarAte: string;
  efetivadaEm: string | null;
  efetivada: boolean;
}

export interface BloqueioCautelar {
  valor: Valor;
  bloqueadoEm: string;
  liberadoEm: string | null;
  liberado: boolean;
}

export interface Contestacao {
  protocolo: string;
  cliente: string;
  objeto: ObjetoContestado;
  motivo: string;
  indicioFraude: boolean;
  abertaEm: string;
  prazoResposta: string;
  situacao: SituacaoContestacao;
  historico: MudancaSituacao[];
  prorrogada: boolean;
  justificativaProrrogacao: string | null;
  justificativaDecisao: string | null;
  devolucao: DevolucaoContestacao | null;
  bloqueio: BloqueioCautelar | null;
}

export interface DadosAtendimento {
  hoje: string;
  motivos: { codigo: MotivoDevolucao; descricao: string }[];
}

export interface DadosContestacoes {
  contestaveis: TransacaoContestavel[];
  transacoes: TransacaoContestavel[];
  notificacoes: NotificacaoCliente[];
  hoje: string;
  prazoContestacaoDias: number;
  prazoAnaliseDiasUteis: number;
}

export interface NovaContestacao {
  tipo: TipoObjetoContestado;
  referencia: string;
  motivo: string;
  indicioFraude: boolean;
}

const BASE = '/backend/contestacoes/contestacao';

export const consultaContestacoes = queryOptions({
  queryKey: ['F12', 'contestacoes'],
  queryFn: ({ signal }) => chamarApi<DadosContestacoes>(`${BASE}/contestacoes`, { signal }),
  retry: false,
});

export const consultaMinhasContestacoes = queryOptions({
  queryKey: ['F12', 'minhas'],
  queryFn: ({ signal }) =>
    chamarApi<{ resultado: { projecoes: Contestacao[]; total: number } }>(
      `${BASE}/pesquisa?ordenacao=ABERTA_EM&descendente=true&tamanhoPagina=50`,
      { signal },
    ),
  retry: false,
});

export const consultaAtendimento = queryOptions({
  queryKey: ['F12', 'atendimento'],
  queryFn: ({ signal }) => chamarApi<DadosAtendimento>(`${BASE}/atendimento`, { signal }),
  retry: false,
});

export async function carregarAtendimento() {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaAtendimento),
    clienteConsultas.ensureQueryData(consultaMinhasContestacoes),
  ]);
  return null;
}

export async function carregarContestacoes() {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaContestacoes),
    clienteConsultas.ensureQueryData(consultaMinhasContestacoes),
  ]);
  return null;
}

export interface Decisao {
  procedente: boolean;
  motivo?: MotivoDevolucao;
  valor?: string;
  justificativa?: string;
}

export const contestacaoApi = {
  iniciarAnalise: (protocolo: string) =>
    chamarApi<Contestacao>(`${BASE}/iniciar-analise`, { method: 'POST', corpo: { protocolo } }),
  prorrogar: (protocolo: string, justificativa: string) =>
    chamarApi<Contestacao>(`${BASE}/prorrogar`, {
      method: 'POST',
      corpo: { protocolo, justificativa },
    }),
  decidir: (protocolo: string, decisao: Decisao) =>
    chamarApi<Contestacao>(`${BASE}/decidir`, {
      method: 'POST',
      corpo: {
        protocolo,
        ...decisao,
        valor: decisao.procedente && decisao.valor ? dinheiroEnvio(decisao.valor) : null,
      },
    }),
  encerrar: (protocolo: string) =>
    chamarApi<Contestacao>(`${BASE}/encerrar`, { method: 'POST', corpo: { protocolo } }),
  abrir: (nova: NovaContestacao) =>
    chamarApi<Contestacao>(`${BASE}/abrir`, { method: 'POST', corpo: nova }),
};

/** A abertura muda a contestação, os avisos, a cobrança do cartão e o saldo da conta. */
export function atualizarContestacoes() {
  return clienteConsultas.invalidateQueries({
    predicate: (consulta) =>
      consulta.queryKey[0] === 'F12' ||
      consulta.queryKey[0] === 'F11' ||
      consulta.queryKey[0] === 'F002',
  });
}
