import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
import type { Conta } from '../transferencia/transferencia.api';

export interface Limites {
  diario: string;
  porTransacao: string;
  noturno: string;
}
export const baseContaBancaria = '/operacoesbancarias/conta-bancaria';
const api = '/backend' + baseContaBancaria;

export const consultaContas = queryOptions({
  queryKey: ['F002', 'contas'],
  queryFn: ({ signal }) =>
    Promise.all([
      chamarApi<{ resultado: { projecoes: Conta[]; total: number } }>(
        api + '/pesquisa?indicePagina=0&tamanhoPagina=100',
        { signal },
      ),
      chamarApi<Limites>(api + '/tetos', { signal }),
    ]).then(([contas, tetos]) => ({ contas: contas.resultado.projecoes, tetos })),
  retry: false,
});
export const contaBancariaApi = {
  configurarLimites: (id: string, limites: Limites) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/configurar-limites', {
      method: 'POST',
      corpo: {
        diario: { valor: limites.diario, moeda: 'BRL' },
        porTransacao: { valor: limites.porTransacao, moeda: 'BRL' },
        noturno: { valor: limites.noturno, moeda: 'BRL' },
      },
    }),
};
export const atualizarContas = () => clienteConsultas.invalidateQueries({ queryKey: ['F002'] });
