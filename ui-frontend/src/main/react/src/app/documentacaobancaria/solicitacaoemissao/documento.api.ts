import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

export type Formato = 'PDF' | 'CSV';
export type Natureza = 'CREDITO' | 'DEBITO';
export interface PedidoExtrato {
  conta: string;
  inicio?: string;
  fim?: string;
  tipos: string[];
  natureza?: Natureza;
  formato: Formato;
}

export interface PedidoSegundaVia {
  conta: string;
  transacao: string;
  formato: Formato;
}

export interface Referencias {
  tipos: string[];
  naturezas: Natureza[];
  formatos: Formato[];
  hoje: string;
  prazoDias: number;
}

export interface Filtro {
  periodo: { inicio: string; fim: string };
  tipos: string[];
  natureza: Natureza | null;
}

export interface Lancamento {
  identificador: string;
  instante: string;
  tipo: string;
  natureza: Natureza;
  descricao: string;
  situacao: string;
  valor: string;
  contraparte: { nome: string; documento: string; conta: string } | null;
  autenticacao: string | null;
}

export interface Previa {
  conta: { identificador: string; agencia: string; numero: string; titular: string };
  filtro: Filtro;
  emitidoEm: string;
  lancamentos: Lancamento[];
}

export interface Solicitacao {
  identificador: string;
  protocolo: string;
  conta: string;
  tipo: 'EXTRATO' | 'SEGUNDA_VIA';
  formato: Formato;
  solicitadoEm: string;
  expiraEm: string;
  situacao: 'SOLICITADA' | 'GERADA' | 'FALHADA' | 'EXPIRADA';
  disponivel: boolean;
  falha: string | null;
  filtro?: Filtro | null;
  transacao?: string | null;
}

export interface Arquivo {
  nome: string;
  tipoConteudo: string;
  conteudoBase64: string;
}

export const baseDocumento = '/documentacaobancaria/solicitacao-emissao';
const api = '/backend' + baseDocumento;
export const consultaInclusao = queryOptions({
  queryKey: ['F014', 'inclusao'],
  queryFn: ({ signal }) => chamarApi<Referencias>(api + '/inclusao', { signal }),
  retry: false,
});
export const consultaHistorico = (pagina = 0) =>
  queryOptions({
    queryKey: ['F014', 'pesquisa', pagina],
    queryFn: ({ signal }) =>
      chamarApi<{ resultado: { projecoes: Solicitacao[]; total: number } }>(
        api + '/pesquisa?indicePagina=' + pagina + '&tamanhoPagina=20',
        { signal },
      ),
    retry: false,
  });
export const consultaDocumento = (id: string) =>
  queryOptions({
    queryKey: ['F014', 'visualizacao', id],
    queryFn: ({ signal }) =>
      chamarApi<Solicitacao>(api + '/' + encodeURIComponent(id) + '/visualizacao', { signal }),
    retry: false,
  });
export const documentoApi = {
  visualizar: (pedido: PedidoExtrato) =>
    chamarApi<Previa>(api + '/visualizar-extrato', { method: 'POST', corpo: pedido }),
  exportar: (pedido: PedidoExtrato) =>
    chamarApi<Solicitacao>(api + '/exportar', { method: 'POST', corpo: pedido }),
  segundaVia: (pedido: PedidoSegundaVia) =>
    chamarApi<Solicitacao>(api + '/segunda-via', { method: 'POST', corpo: pedido }),
  arquivo: (id: string) => chamarApi<Arquivo>(api + '/' + encodeURIComponent(id) + '/arquivo'),
};

export const atualizarDocumentos = () => clienteConsultas.invalidateQueries({ queryKey: ['F014'] });

export function pedidoAplicado(previa: Previa, formato: Formato): PedidoExtrato {
  return {
    conta: previa.conta.identificador,
    inicio: previa.filtro.periodo.inicio,
    fim: previa.filtro.periodo.fim,
    tipos: previa.filtro.tipos,
    ...(previa.filtro.natureza ? { natureza: previa.filtro.natureza } : {}),
    formato,
  };
}

export function arquivoParaBlob(arquivo: Arquivo) {
  const texto = atob(arquivo.conteudoBase64);
  const bytes = new Uint8Array(texto.length);
  for (let i = 0; i < texto.length; i++) bytes[i] = texto.charCodeAt(i);
  return new Blob([bytes.buffer], { type: arquivo.tipoConteudo });
}

export async function baixarArquivo(id: string) {
  const arquivo = await documentoApi.arquivo(id);
  const url = URL.createObjectURL(arquivoParaBlob(arquivo));
  const a = document.createElement('a');
  a.href = url;
  a.download = arquivo.nome;
  document.body.append(a);
  a.click();
  a.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function reais(valor: string) {
  const [i, c = '00'] = valor.split('.');
  return 'R$ ' + BigInt(i ?? '0').toLocaleString('pt-BR') + ',' + c.padEnd(2, '0');
}

export function dataBr(data: string) {
  return data.split('-').reverse().join('/');
}

export function rotuloTipoLancamento(tipo: string) {
  switch (tipo) {
    case 'BOLETO':
      return 'Boleto';
    case 'EMPRESTIMO':
      return 'Empréstimo';
    case 'TRANSFERENCIA_MESMA_INSTITUICAO':
      return 'Transferência';
    case 'OUTROS':
      return 'Outros';
    default:
      return tipo;
  }
}

export function horarioBr(data: string) {
  return new Intl.DateTimeFormat('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'short',
    timeZone: 'America/Sao_Paulo',
  }).format(new Date(data));
}

export function haDozeMeses(data: string) {
  const ano = Number(data.slice(0, 4)) - 1,
    mes = Number(data.slice(5, 7)),
    dia = Number(data.slice(8, 10));
  const ultimo = new Date(Date.UTC(ano, mes, 0)).getUTCDate();
  return (
    String(ano).padStart(4, '0') +
    '-' +
    String(mes).padStart(2, '0') +
    '-' +
    String(Math.min(dia, ultimo)).padStart(2, '0')
  );
}
