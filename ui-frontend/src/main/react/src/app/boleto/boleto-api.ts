import { queryOptions } from '@tanstack/react-query';
import { chamarApi, ErroHttp, mensagemErro } from '../../d5/api';

const BASE = '/backend/operacoesbancarias/boleto';

export interface Boleto {
  identificador: string;
  linhaDigitavel: string;
  beneficiario: string;
  valorNominal: string;
  vencimento: string;
  situacao: 'EM_ABERTO' | 'REJEITADO' | 'REJEITADO_RECORRIDO' | 'LIQUIDADO';
  rejeicao: string | null;
}

export interface Previa {
  dataLiquidacao: string;
  nominal: string;
  multa: string;
  juros: string;
  desconto: string;
  total: string;
}

export interface Resultado {
  situacao: 'LIQUIDADO' | 'PROGRAMADO';
  data: string;
  agendamento: string | null;
}

export interface Comprovante {
  codigoAutenticacao: string;
  linhaDigitavel: string;
  valorNominal: string;
  multa: string;
  juros: string;
  desconto: string;
  valorPago: string;
  dataLiquidacao: string;
}

interface Evidencias {
  justificativa: string;
  anexos: string[];
  data: string;
}

export const chaveBoletos = ['boletos'] as const;

export const consultaBoletos = queryOptions({
  queryKey: [...chaveBoletos, 'pesquisa'],
  queryFn: async ({ signal }) => {
    try {
      return {
        boletos: await chamarApi<Boleto[]>(`${BASE}/pesquisa`, { signal }),
        indisponivel: null,
      };
    } catch (erro) {
      if (erro instanceof ErroHttp && erro.status === 503) {
        return { boletos: [], indisponivel: mensagemErro(erro) };
      }
      throw erro;
    }
  },
});

export const consultaPorCodigo = (codigo: string) =>
  queryOptions({
    queryKey: [...chaveBoletos, 'codigo', codigo],
    queryFn: ({ signal }) =>
      chamarApi<Boleto>(`${BASE}/consulta?${new URLSearchParams({ codigo })}`, { signal }),
  });

const caminhoBoleto = (identificador: string) => `${BASE}/${encodeURIComponent(identificador)}`;

export const consultaRecursosPendentes = queryOptions({
  queryKey: [...chaveBoletos, 'recursos-pendentes'],
  queryFn: ({ signal }) => chamarApi<Boleto[]>(`${BASE}/recursos-pendentes`, { signal }),
  retry: false,
});

export const consultaPrevia = (boleto: Boleto) =>
  queryOptions({
    queryKey: [...chaveBoletos, boleto.identificador, 'previa', boleto.rejeicao],
    queryFn: ({ signal }) => {
      const busca = boleto.rejeicao ? `?${new URLSearchParams({ rejeicao: boleto.rejeicao })}` : '';
      return chamarApi<Previa>(`${caminhoBoleto(boleto.identificador)}/confirmacao${busca}`, {
        signal,
      });
    },
  });

export const consultaEvidencias = (identificador: string) =>
  queryOptions({
    queryKey: [...chaveBoletos, identificador, 'recurso'],
    queryFn: ({ signal }) =>
      chamarApi<Evidencias>(`${caminhoBoleto(identificador)}/recurso`, { signal }),
  });

export const consultaComprovante = (identificador: string) =>
  queryOptions({
    queryKey: [...chaveBoletos, identificador, 'comprovante'],
    queryFn: ({ signal }) =>
      chamarApi<Comprovante>(`${caminhoBoleto(identificador)}/comprovante`, { signal }),
  });

export const consultaInterposicao = (identificador: string) =>
  queryOptions({
    queryKey: [...chaveBoletos, identificador, 'interposicao'],
    queryFn: async ({ signal }) => {
      await chamarApi<void>(`${caminhoBoleto(identificador)}/interposicao`, { signal });
      return null;
    },
  });

export function confirmarBoleto(boleto: Boleto, conta: string, previa: Previa) {
  return chamarApi<Resultado>(`${caminhoBoleto(boleto.identificador)}/confirmar`, {
    method: 'POST',
    corpo: { requisicao: crypto.randomUUID(), conta, previa, rejeicao: boleto.rejeicao },
  });
}

export function agendarBoleto(identificador: string, conta: string, dataExecucao: string) {
  return chamarApi<Resultado>(`${caminhoBoleto(identificador)}/agendar`, {
    method: 'POST',
    corpo: { requisicao: crypto.randomUUID(), conta, dataExecucao },
  });
}

export function cancelarAgendamento(identificador: string) {
  return chamarApi(`${BASE}/agendamento/${encodeURIComponent(identificador)}/cancelar`, {
    method: 'POST',
  });
}

export function rejeitarBoleto(identificador: string, motivo: string) {
  return chamarApi(`${caminhoBoleto(identificador)}/rejeitar`, {
    method: 'POST',
    corpo: { motivo },
  });
}

export function manterRejeicao(identificador: string) {
  return chamarApi(`${caminhoBoleto(identificador)}/manter`, { method: 'POST' });
}

export function recorrerBoleto(identificador: string, justificativa: string, anexos: File[]) {
  const corpo = new FormData();
  corpo.append('justificativa', justificativa);
  anexos.forEach((arquivo) => corpo.append('anexos', arquivo));
  return chamarApi(`${caminhoBoleto(identificador)}/recorrer`, {
    method: 'POST',
    corpo,
  });
}

export function caminhoAnexo(identificador: string, anexo: string) {
  return `${caminhoBoleto(identificador)}/recurso/anexo/${encodeURIComponent(anexo)}`;
}
