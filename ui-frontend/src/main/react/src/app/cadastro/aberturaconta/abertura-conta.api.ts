import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';
export interface ReferenciasCadastro {
  documentosObrigatorios: string[];
  ocupacoes: { codigo: string; descricao: string }[];
  versaoTermos: string;
  versaoPrivacidade: string;
}
export interface InformacoesCadastro {
  versaoTermos: string;
  termosUso: string;
  versaoPrivacidade: string;
  privacidade: string;
  subtiposDisponiveis: string[];
  avisoSubtipos: string;
}
export const consultaInformacoes = queryOptions({
  queryKey: ['F5', 'informacoes'],
  queryFn: ({ signal }) =>
    chamarApi<InformacoesCadastro>('/backend/cadastro/solicitacao-abertura-conta/informacoes', {
      signal,
    }),
  retry: false,
});
export interface ResultadoAbertura {
  identificador: string;
  requisicao: string;
  situacao: string;
  nomeExibido: string;
  decisao?: { motivo: string; criterio: string };
  conta?: string;
}
export interface DadosAbertura {
  nomeCivil: string;
  nomeSocial: string;
  cpf: string;
  nascimento: string;
  endereco: {
    logradouro: string;
    bairro: string;
    municipio: string;
    uf: string;
    cep: string;
  };
  contatos: { categoria: string; tipo: string; ddd: string; valor: string; principal: boolean }[];
  qualificacao: {
    ocupacao: string;
    renda: { valor: string; periodicidade: string; referencia: string; descricao: string };
  };
  documentos: {
    tipo: string;
    numero: string;
    validade: string;
    nomeArquivo: string;
    conteudoBase64: string;
  }[];
  aceitouTermos: boolean;
  aceitouPrivacidade: boolean;
  tipoConta: string;
  subtipoConta: string;
  cpfsCotitulares?: string[];
}
export const consultaReferencias = queryOptions({
  queryKey: ['F5', 'referencias'],
  queryFn: ({ signal }) =>
    chamarApi<ReferenciasCadastro>('/backend/cadastro/solicitacao-abertura-conta/inclusao', {
      signal,
    }),
  retry: false,
});
export async function loader() {
  const [referencias] = await Promise.all([
    clienteConsultas.ensureQueryData(consultaReferencias),
    clienteConsultas.ensureQueryData(consultaInformacoes),
  ]);
  return referencias;
}
export function enviarCadastro(
  dados: DadosAbertura,
  referencias: ReferenciasCadastro,
  requisicao: string,
) {
  return chamarApi<ResultadoAbertura>('/backend/cadastro/solicitacao-abertura-conta/incluir', {
    method: 'POST',
    corpo: {
      ...dados,
      requisicao,
      nomeSocial: dados.nomeSocial.trim() || null,
      documentos: dados.documentos.map((documento) => ({ ...documento, cpf: dados.cpf })),
      qualificacao: {
        ...dados.qualificacao,
        renda: {
          ...dados.qualificacao.renda,
          valor: normalizarDinheiro(dados.qualificacao.renda.valor),
          descricao: dados.qualificacao.renda.descricao.trim() || null,
        },
      },
      versaoTermos: referencias.versaoTermos,
      versaoPrivacidade: referencias.versaoPrivacidade,
    },
  });
}
export function normalizarDinheiro(valor: string) {
  const texto = valor.replace(',', '.');
  if (!/^\d{1,15}(\.\d{1,2})?$/.test(texto)) throw new Error('Informe um valor monetário válido.');
  const [inteiro, decimal = ''] = texto.split('.');
  return `${inteiro}.${decimal.padEnd(2, '0')}`;
}
/** Validação de preenchimento para feedback; o servidor volta a validar o CPF. */
export function cpfValido(cpf: string) {
  if (!/^\d{11}$/.test(cpf) || new Set(cpf).size === 1) return false;
  for (let n = 9; n <= 10; n++) {
    let soma = 0;
    for (let i = 0; i < n; i++) soma += Number(cpf[i]) * (n + 1 - i);
    const resto = 11 - (soma % 11);
    if (Number(cpf[n]) !== (resto >= 10 ? 0 : resto)) return false;
  }
  return true;
}
export async function lerAnexo(arquivo: File): Promise<string> {
  if (arquivo.size === 0 || arquivo.size > 5 * 1024 * 1024)
    throw new Error('O anexo deve ter conteúdo e até 5 MiB.');
  return new Promise((resolve, reject) => {
    const leitor = new FileReader();
    leitor.onload = () => resolve(String(leitor.result).split(',')[1] ?? '');
    leitor.onerror = () => reject(new Error('Não foi possível ler o anexo.'));
    leitor.readAsDataURL(arquivo);
  });
}
