import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

export interface Dinheiro { valor: string; moeda: string }
export interface ValoresLimites {
  diario: Dinheiro;
  porTransacao: Dinheiro;
  noturno: Dinheiro;
  saque: Dinheiro;
}
export interface AlteracaoLimites {
  limite: string;
  valorAnterior: Dinheiro;
  valorSolicitado: Dinheiro;
  solicitadaEm: string;
  vigenciaEm?: string;
  situacao: string;
  confirmada?: boolean;
}
export interface RecursoLimites {
  identificador: string;
  conta: string;
  valoresVigentes: ValoresLimites;
  alteracoes: AlteracaoLimites[];
}
const base = '/backend/operacoesbancarias/limites-conta';
export const consultaLimites = (conta: string) => queryOptions({
  queryKey: ['F7', 'limites', conta],
  queryFn: ({ signal }) => chamarApi<RecursoLimites>(`${base}/${encodeURIComponent(conta)}/visualizacao`, { signal }),
  retry: false,
});
export const consultaHistorico = (conta: string, indicePagina = 0, tamanhoPagina = 20) => queryOptions<AlteracaoLimites[]>({
  queryKey: ['F7', 'historico', conta, indicePagina, tamanhoPagina],
  queryFn: ({ signal }) => chamarApi<AlteracaoLimites[]>(`${base}/${encodeURIComponent(conta)}/historico?indicePagina=${indicePagina}&tamanhoPagina=${tamanhoPagina}`, { signal }),
  retry: false,
});
export const limitesApi = {
  solicitar: (conta: string, valores: ValoresLimites) =>
    chamarApi<RecursoLimites>(`${base}/${encodeURIComponent(conta)}/solicitar`, { method: 'POST', corpo: valores }),
  confirmar: (id: string, codigo: string) =>
    chamarApi<RecursoLimites>(`${base}/${encodeURIComponent(id)}/confirmar`, {
      method: 'POST', corpo: { codigo },
    }),
};
export const atualizarLimites = (conta: string) =>
  clienteConsultas.invalidateQueries({ queryKey: ['F7', 'limites', conta] });
