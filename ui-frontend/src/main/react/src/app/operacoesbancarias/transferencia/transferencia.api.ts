import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas, ErroHttp } from '../../../d5';

export type FormaDestino = 'CHAVE_PIX' | 'DADOS_BANCARIOS';
export type TipoChavePix = 'CPF' | 'CNPJ' | 'PHONE' | 'EMAIL' | 'EVP';
export type Situacao = 'EM_PROCESSAMENTO' | 'EFETIVADA' | 'REJEITADA' | 'DEVOLVIDA';

export interface Conta {
  identificador: string;
  instituicao: string;
  agencia: string;
  numero: string;
  tipoConta: string;
  ativa: boolean;
  moeda: string;
  saldo: string;
  bloqueado: string;
  saldoDisponivel: string;
  limiteDiario: string;
  limitePorTransacao: string;
  limiteNoturno: string;
}
export interface Destino {
  forma: FormaDestino;
  tipoChave?: TipoChavePix;
  chave?: string;
  dadosBancarios?: { instituicao: string; agencia: string; numero: string };
}
export interface Previa {
  nomeRecebedor: string;
  documentoRecebedor: string;
  instituicao: string;
  tipoConta: string;
  forma: FormaDestino;
}
export interface PedidoTransferencia {
  idRequisicao: string;
  contaOrigem: string;
  destino: Destino;
  valor: { valor: string; moeda: string };
  confirmado: boolean;
}
export interface Inclusao {
  contas: { projecoes: Conta[]; total: number };
  tiposChave: TipoChavePix[];
  formas: FormaDestino[];
  tetos: { diario: string; porTransacao: string; noturno: string };
}
export interface ItemTransferencia {
  identificador: string;
  criadaEm: string;
  valor: string;
  moeda: string;
  situacao: Situacao;
  codigoRejeicao: string | null;
  forma: FormaDestino;
  destino: string;
  nomeRecebedor: string | null;
}
export interface ParteComprovante {
  nome: string;
  documento: string;
  instituicao: string;
  agencia: string;
  conta: string;
  tipoConta: string;
}
export interface Detalhe {
  identificador: string;
  idRequisicao: string;
  situacao: Situacao;
  valor: string;
  moeda: string;
  criadaEm: string;
  forma: FormaDestino;
  codigoRejeicao: string | null;
  motivoDevolucao: string | null;
  historico: { situacao: Situacao; instante: string }[];
  comprovante: {
    identificador: string;
    dataHora: string;
    valor: string;
    moeda: string;
    forma: FormaDestino;
    pagador: ParteComprovante;
    recebedor: ParteComprovante;
  } | null;
}
export interface Resultado {
  identificador: string;
  situacao: Situacao;
}

export const nomesChave: Record<TipoChavePix, string> = {
  CPF: 'CPF',
  CNPJ: 'CNPJ',
  PHONE: 'Telefone',
  EMAIL: 'E-mail',
  EVP: 'Aleatória',
};
export const nomesSituacao: Record<Situacao, string> = {
  EM_PROCESSAMENTO: 'Em processamento',
  EFETIVADA: 'Efetivada',
  REJEITADA: 'Rejeitada',
  DEVOLVIDA: 'Devolvida',
};
export const nomesForma: Record<FormaDestino, string> = {
  CHAVE_PIX: 'Chave Pix',
  DADOS_BANCARIOS: 'Agência e conta',
};
export const VALOR_MONETARIO = /^[0-9]{1,15}(\.[0-9]{1,2})?$/;

export function normalizarValor(texto: string): string | null {
  const limpo = texto.trim().replace(',', '.');
  if (!VALOR_MONETARIO.test(limpo)) return null;
  const [inteiro, decimal = ''] = limpo.split('.');
  return `${inteiro.replace(/^0+(?=\d)/, '')}.${decimal.padEnd(2, '0')}`;
}

export function formatarValor(valor: string, moeda = 'BRL'): string {
  const [inteiro, decimal = '00'] = valor.split('.');
  const milhar = inteiro.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return `${moeda === 'BRL' ? 'R$' : moeda} ${milhar},${decimal.padEnd(2, '0')}`;
}

export function formatarDataHora(instante: string): string {
  return new Date(instante).toLocaleString('pt-BR', { timeZone: 'America/Sao_Paulo' });
}

export function transferenciaRejeitada(erro: unknown): Resultado | null {
  if (!(erro instanceof ErroHttp) || erro.status !== 422) return null;
  const corpo = erro.corpo as Partial<Resultado> | null;
  return corpo?.identificador && corpo.situacao === 'REJEITADA'
    ? { identificador: corpo.identificador, situacao: 'REJEITADA' }
    : null;
}

export const baseTransferencia = '/operacoesbancarias/transferencia';
const api = '/backend' + baseTransferencia;

export const consultaInclusao = queryOptions({
  queryKey: ['F002', 'inclusao'],
  queryFn: ({ signal }) => chamarApi<Inclusao>(api + '/inclusao', { signal }),
  retry: false,
});
export const consultaTransferencias = (pagina = 0) =>
  queryOptions({
    queryKey: ['F002', 'pesquisa', pagina],
    queryFn: ({ signal }) =>
      chamarApi<{ resultado: { projecoes: ItemTransferencia[]; total: number } }>(
        api + '/pesquisa?indicePagina=' + pagina + '&tamanhoPagina=20',
        { signal },
      ),
    retry: false,
  });
export const consultaVisualizacao = (id: string) =>
  queryOptions({
    queryKey: ['F002', 'visualizacao', id],
    queryFn: ({ signal }) =>
      chamarApi<Detalhe>(api + '/' + encodeURIComponent(id) + '/visualizacao', { signal }),
    retry: false,
  });
export const transferenciaApi = {
  previsualizar: (pedido: { contaOrigem: string; destino: Destino }) =>
    chamarApi<Previa>(api + '/previsualizar', { method: 'POST', corpo: pedido }),
  transferir: (pedido: PedidoTransferencia) =>
    chamarApi<Resultado>(api + '/transferir', { method: 'POST', corpo: pedido }),
};
export const atualizarTransferencias = () =>
  clienteConsultas.invalidateQueries({ queryKey: ['F002'] });
