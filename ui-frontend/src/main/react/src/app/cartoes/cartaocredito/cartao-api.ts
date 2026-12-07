import { queryOptions } from '@tanstack/react-query';
import { chamarApi } from '../../../d5/api';

export const ROTA_CARTAO = '/cartoes/cartao-credito';
const BASE = '/backend' + ROTA_CARTAO;
export const chaveCartoes = ['cartoes', 'credito'] as const;

export type Canal = 'PRESENCIAL' | 'NAO_PRESENCIAL' | 'APROXIMACAO';
export type Situacao = 'INATIVO' | 'ATIVO' | 'BLOQUEADO' | 'CANCELADO';
export interface Cartao {
  identificador: string;
  conta: string;
  situacao: Situacao;
  validade: string;
  criterioEmissao: string;
  limiteTotal: string;
  limiteDisponivel: string;
  limitesPorCanal: { presencial: string; naoPresencial: string; aproximacao: string };
  virtuais: { identificador: string; numeroMascarado: string; descartado: boolean }[];
  compras: {
    identificador: string;
    valor: string;
    canal: Canal;
    situacao: 'RESERVADA' | 'CONFIRMADA' | 'EXPIRADA';
    expiraEm: string;
  }[];
}

interface Painel {
  contas: { identificador: string; numero: string }[];
  cartoes: Cartao[];
}

interface Decisao {
  aprovada: boolean;
  limite: string;
  criterio: string;
}

export const consultaCartoes = queryOptions({
  queryKey: [...chaveCartoes, 'pesquisa'],
  queryFn: ({ signal }) => chamarApi<Painel>(BASE + '/pesquisa', { signal }),
});

const caminho = (id: string) => BASE + '/' + encodeURIComponent(id);

export const consultaCartao = (id: string) =>
  queryOptions({
    queryKey: [...chaveCartoes, 'visualizacao', id],
    queryFn: ({ signal }) => chamarApi<Cartao>(caminho(id) + '/visualizacao', { signal }),
    refetchInterval: 15_000,
  });

export function analisarCartao(conta: string) {
  return chamarApi<Decisao>(BASE + '/analise?' + new URLSearchParams({ conta }));
}

export function emitirCartao(conta: string) {
  return chamarApi<Cartao>(BASE + '/emitir', { method: 'POST', corpo: { conta } });
}

export type Acao = 'ativar' | 'bloquear' | 'desbloquear' | 'cancelar' | 'configurar-limites'
  | 'criar-virtual' | 'descartar-virtual' | 'autorizar-compra' | 'confirmar-compra';

export function operarCartao(id: string, acao: Acao, corpo?: unknown) {
  return chamarApi<Cartao>(caminho(id) + '/' + acao, { method: 'POST', corpo });
}

export const reais = (valor: string) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(Number(valor));

export const situacoes: Record<Situacao, string> = {
  INATIVO: 'Aguardando ativação',
  ATIVO: 'Ativo',
  BLOQUEADO: 'Bloqueado',
  CANCELADO: 'Cancelado',
};

export const canais: Record<Canal, string> = {
  PRESENCIAL: 'Presencial',
  NAO_PRESENCIAL: 'Não presencial',
  APROXIMACAO: 'Aproximação',
};
