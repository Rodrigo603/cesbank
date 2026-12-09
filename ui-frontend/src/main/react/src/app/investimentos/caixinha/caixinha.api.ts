import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
import type { Conta } from '../../operacoesbancarias/transferencia/transferencia.api';

export interface MovimentoCaixinha {
  tipo: 'GUARDAR' | 'RETIRAR';
  valor: number | string;
  instante: string;
}
export interface Caixinha {
  identificador: string;
  conta: string;
  nome: string;
  meta: number | string | null;
  saldo: number | string;
  rendimento: number | string;
  criadaEm: string;
  apuradoAte: string;
  encerrada: boolean;
  movimentos: MovimentoCaixinha[];
}

const api = '/backend/investimentos/caixinha';

export const consultaCaixinhas = queryOptions({
  queryKey: ['F013', 'caixinha'],
  queryFn: ({ signal }) =>
    chamarApi<{ caixinhas: Caixinha[]; contas: { projecoes: Conta[] } }>(api, { signal }),
  retry: false,
});

export const atualizarCaixinhas = () => clienteConsultas.invalidateQueries({ queryKey: ['F013'] });

export const caixinhaApi = {
  criar: (pedido: { conta: string; nome: string; meta: string | null }) =>
    chamarApi<Caixinha>(api, { method: 'POST', corpo: pedido }),
  guardar: (id: string, valor: string) =>
    chamarApi<Caixinha>(`${api}/${encodeURIComponent(id)}/guardar`, {
      method: 'POST',
      corpo: { valor },
    }),
  retirar: (id: string, valor: string) =>
    chamarApi<Caixinha>(`${api}/${encodeURIComponent(id)}/retirar`, {
      method: 'POST',
      corpo: { valor },
    }),
  encerrar: (id: string) =>
    chamarApi<{ valor: number | string }>(`${api}/${encodeURIComponent(id)}/encerrar`, {
      method: 'POST',
    }),
};

export const valorTexto = (v: number | string) => Number(v).toFixed(2);

export function progressoMeta(c: Caixinha): number | null {
  if (c.meta === null) return null;
  return Math.min(100, Math.round((Number(c.saldo) / Number(c.meta)) * 100));
}
