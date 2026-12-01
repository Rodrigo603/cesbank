import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

export type TipoChavePix = 'CPF' | 'CNPJ' | 'EMAIL' | 'TELEFONE' | 'ALEATORIA';
export type SituacaoVinculo = 'PENDENTE_CONFIRMACAO' | 'ATIVA' | 'EXCLUIDA';
export type FiltroSituacao = SituacaoVinculo | 'VIGENTES';
export type MotivoOperacao =
  | 'SOLICITADO_PELO_USUARIO'
  | 'PORTABILIDADE'
  | 'REIVINDICACAO_DE_POSSE'
  | 'ENCERRAMENTO_DE_CONTA'
  | 'FRAUDE_OU_SUSPEITA'
  | 'INATIVIDADE_OU_IRREGULARIDADE_CADASTRAL';

export interface Inclusao {
  conta: string;
  resumo: { tipoPessoa: 'PF' | 'PJ'; limite: number; ativas: number };
  tipos: TipoChavePix[];
  motivos: MotivoOperacao[];
}
export interface Vinculo {
  identificador: string;
  cliente: string;
  conta: string;
  chave: { tipo: TipoChavePix; valor: string };
  situacao: SituacaoVinculo;
  criadoEm: string;
  ativadoEm: string | null;
  excluidoEm: string | null;
  motivoCadastro: MotivoOperacao;
  motivoExclusao: MotivoOperacao | null;
}
export interface ProjecaoVinculo {
  identificador: string;
  tipo: TipoChavePix;
  valor: string;
  situacao: SituacaoVinculo;
  criadoEm: string;
  ativadoEm: string | null;
  excluidoEm: string | null;
  motivoCadastro: MotivoOperacao;
  motivoExclusao: MotivoOperacao | null;
}
export interface ResultadoRequisicao {
  situacao: 'EM_PROCESSAMENTO' | 'CONCLUIDA' | 'RECUSADA';
  vinculo: string | null;
  resultado: string | null;
}
export interface ResultadoConsulta {
  nomeMascarado: string;
  documentoMascarado: string;
  instituicao: string;
  tipoConta: string;
}
export interface PedidoCadastro {
  requestId: string;
  conta: string;
  tipo: TipoChavePix;
  valor: string | null;
  motivo: MotivoOperacao;
}
export const motivos: { valor: MotivoOperacao; texto: string }[] = [
  { valor: 'SOLICITADO_PELO_USUARIO', texto: 'Solicitado pelo usuário' },
  { valor: 'PORTABILIDADE', texto: 'Portabilidade de chave' },
  { valor: 'REIVINDICACAO_DE_POSSE', texto: 'Reivindicação de posse' },
  { valor: 'ENCERRAMENTO_DE_CONTA', texto: 'Encerramento de conta' },
  { valor: 'FRAUDE_OU_SUSPEITA', texto: 'Suspeita de fraude' },
  {
    valor: 'INATIVIDADE_OU_IRREGULARIDADE_CADASTRAL',
    texto: 'Irregularidade cadastral na Receita Federal',
  },
];
export const nomesTipo: Record<TipoChavePix, string> = {
  CPF: 'CPF',
  CNPJ: 'CNPJ',
  EMAIL: 'E-mail',
  TELEFONE: 'Telefone',
  ALEATORIA: 'Chave aleatória',
};
export const baseChaves = '/chavespix/vinculo-chave-pix';
const api = '/backend' + baseChaves;

export const consultaInclusao = (conta: string) =>
  queryOptions({
    queryKey: ['F1', 'inclusao', conta],
    queryFn: ({ signal }) =>
      chamarApi<Inclusao>(api + '/inclusao?conta=' + encodeURIComponent(conta), { signal }),
    retry: false,
  });

export const consultaVinculos = (conta: string, situacao?: FiltroSituacao, pagina = 0) =>
  queryOptions({
    queryKey: ['F1', 'pesquisa', conta, situacao ?? 'TODAS', pagina],
    queryFn: ({ signal }) => {
      const parametros = new URLSearchParams({ conta, indicePagina: String(pagina), tamanhoPagina: '20' });
      if (situacao) parametros.set('situacao', situacao);
      return chamarApi<{ resultado: { projecoes: ProjecaoVinculo[]; total: number } }>(
        api + '/pesquisa?' + parametros.toString(),
        { signal },
      );
    },
    retry: false,
  });

export const consultaVinculo = (identificador: string) =>
  queryOptions({
    queryKey: ['F1', 'visualizacao', identificador],
    queryFn: ({ signal }) =>
      chamarApi<Vinculo>(api + '/' + encodeURIComponent(identificador) + '/visualizacao', { signal }),
    retry: false,
  });

export const chavesApi = {
  cadastrar: (pedido: PedidoCadastro) =>
    chamarApi<ResultadoRequisicao>(api + '/cadastrar', { method: 'POST', corpo: pedido }),
  confirmar: (id: string, codigo: string) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/confirmar', {
      method: 'POST',
      corpo: { codigo },
    }),
  reenviar: (id: string) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/reenviar', { method: 'POST' }),
  excluir: (id: string, requestId: string, motivo: MotivoOperacao) =>
    chamarApi<ResultadoRequisicao>(api + '/' + encodeURIComponent(id) + '/excluir', {
      method: 'POST',
      corpo: { requestId, motivo },
    }),
  consultar: (tipo: TipoChavePix, valor: string) =>
    chamarApi<ResultadoConsulta>(api + '/consultar-terceiro', {
      method: 'POST',
      corpo: { tipo, valor },
    }),
};

export const atualizarChaves = () => clienteConsultas.invalidateQueries({ queryKey: ['F1'] });

export function valorMascarado(tipo: TipoChavePix, valor: string) {
  if (tipo !== 'CPF' && tipo !== 'CNPJ') return valor;
  return '*'.repeat(Math.max(0, valor.length - 2)) + valor.slice(-2);
}

export function dataHoraLegivel(valor: string) {
  return new Date(valor).toLocaleString('pt-BR', { timeZone: 'America/Sao_Paulo' });
}