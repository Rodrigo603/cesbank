import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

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
}

export interface DadosContestacoes {
  contestaveis: TransacaoContestavel[];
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

export async function carregarContestacoes() {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaContestacoes),
    clienteConsultas.ensureQueryData(consultaMinhasContestacoes),
  ]);
  return null;
}

export const contestacaoApi = {
  abrir: (nova: NovaContestacao) =>
    chamarApi<Contestacao>(`${BASE}/abrir`, { method: 'POST', corpo: nova }),
};

/** A abertura muda a contestação, os avisos e a cobrança do cartão. */
export function atualizarContestacoes() {
  return clienteConsultas.invalidateQueries({
    predicate: (consulta) => consulta.queryKey[0] === 'F12' || consulta.queryKey[0] === 'F11',
  });
}
