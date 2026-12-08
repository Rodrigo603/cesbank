import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

export type Frequencia = 'AVULSA' | 'DIARIA' | 'SEMANAL' | 'MENSAL';
export type TipoPagamento = 'PIX' | 'TRANSFERENCIA' | 'BOLETO';
export interface Referencias {
  hoje: string;
  frequencias: Frequencia[];
  tipos: TipoPagamento[];
}

export interface Agendamento {
  identificador: string;
  conta: string;
  frequencia: Frequencia;
  inicio: string;
  encerrado: boolean;
}

export interface Ocorrencia {
  identificador: string;
  numero: number;
  nominal: string;
  execucao: string;
  tipo: TipoPagamento;
  destino: string;
  valor: string;
  situacao: 'PENDENTE' | 'EXECUTADA' | 'FALHADA' | 'CANCELADA';
  tentativas: { instante: string; motivo: string }[];
  transacao: string | null;
  avisoConfirmado: boolean;
}

export interface Detalhe extends Agendamento {
  hoje: string;
  diaUtilAnterior: boolean;
  ocorrencias: Ocorrencia[];
}

export interface Pagamento {
  tipo: TipoPagamento;
  destino: string;
  valor: string;
  data: string;
}

export interface Pedido extends Pagamento {
  requisicao: string;
  conta: string;
  frequencia: Frequencia;
  quantidade?: number;
  fim?: string;
  diaUtilAnterior: boolean;
}

export const baseAgendamento = '/agendamentos/agendamento';
const api = '/backend' + baseAgendamento;
export const consultaInclusao = queryOptions({
  queryKey: ['F004', 'inclusao'],
  queryFn: ({ signal }) => chamarApi<Referencias>(api + '/inclusao', { signal }),
  retry: false,
});
export const consultaAgendamentos = (pagina = 0) =>
  queryOptions({
    queryKey: ['F004', 'pesquisa', pagina],
    queryFn: ({ signal }) =>
      chamarApi<{ resultado: { projecoes: Agendamento[]; total: number } }>(
        api + '/pesquisa?indicePagina=' + pagina + '&tamanhoPagina=20',
        { signal },
      ).then((r) => ({ agendamentos: r.resultado.projecoes, total: r.resultado.total })),
    retry: false,
  });
export const consultaDetalhe = (id: string) =>
  queryOptions({
    queryKey: ['F004', 'detalhe', id],
    queryFn: ({ signal }) =>
      chamarApi<Detalhe>(api + '/' + encodeURIComponent(id) + '/visualizacao', { signal }),
    retry: false,
  });
export const consultaAlteracao = (serie: string, ocorrencia: string) =>
  queryOptions({
    queryKey: ['F004', 'alteracao', serie, ocorrencia],
    queryFn: ({ signal }) =>
      chamarApi<Ocorrencia>(caminhoOcorrencia(serie, ocorrencia) + '/alteracao', { signal }),
    retry: false,
  });
function caminhoOcorrencia(serie: string, ocorrencia: string) {
  return api + '/' + encodeURIComponent(serie) + '/ocorrencia/' + encodeURIComponent(ocorrencia);
}
function post<T>(url: string, dados?: unknown) {
  return chamarApi<T>(url, { method: 'POST', ...(dados === undefined ? {} : { corpo: dados }) });
}

export const agendamentoApi = {
  incluir: (pedido: Pedido) => post<{ identificador: string }>(api + '/programar', pedido),
  alterar: (serie: string, ocorrencia: string, pagamento: Pagamento) =>
    post<void>(caminhoOcorrencia(serie, ocorrencia) + '/alterar', pagamento),
  cancelar: (serie: string, ocorrencia: string) =>
    post<void>(caminhoOcorrencia(serie, ocorrencia) + '/cancelar'),
  encerrar: (serie: string) => post<void>(api + '/' + encodeURIComponent(serie) + '/encerrar'),
};

export const atualizarAgendamentos = () =>
  clienteConsultas.invalidateQueries({ queryKey: ['F004'] });
export function reais(valor: string) {
  const [inteiro, centavos = '00'] = valor.split('.');
  return 'R$ ' + BigInt(inteiro).toLocaleString('pt-BR') + ',' + centavos.padEnd(2, '0');
}

export function dataBrasileira(data: string) {
  return data.split('-').reverse().join('/');
}

export const nomesFrequencia: Record<Frequencia, string> = {
  AVULSA: 'Avulsa',
  DIARIA: 'Diária',
  SEMANAL: 'Semanal',
  MENSAL: 'Mensal',
};

export const nomesTipo: Record<TipoPagamento, string> = {
  PIX: 'Pix',
  TRANSFERENCIA: 'Transferência bancária',
  BOLETO: 'Boleto',
};
