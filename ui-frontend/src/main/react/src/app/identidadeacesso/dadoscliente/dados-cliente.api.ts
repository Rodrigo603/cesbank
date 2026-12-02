import { chamarApi } from '../../../d5';

export type DadosCliente = { identificador: string; cliente: string; cpf: string; nascimento: string; nomeCivil: string; nomeSocial?: string; contato: { email: string; telefone: string }; auditoria: { tipo: string; canal: string; detalhe: string; instante: string }[] };
const base = '/backend/identidadeacesso/dados-cliente';
export const consultaDados = (cliente: string) => ({ queryKey: ['dados-cliente', cliente], queryFn: () => chamarApi<DadosCliente>(`${base}/${encodeURIComponent(cliente)}`) });
export const dadosApi = { senha: (cliente: string, pedido: object) => chamarApi(`${base}/${encodeURIComponent(cliente)}/senha`, { method: 'POST', corpo: pedido }), contato: (cliente: string, pedido: object) => chamarApi(`${base}/${encodeURIComponent(cliente)}/contato`, { method: 'POST', corpo: pedido }), confirmar: (cliente: string, codigo: string) => chamarApi(`${base}/${encodeURIComponent(cliente)}/contato/confirmacao`, { method: 'POST', corpo: { codigo } }), correcao: (cliente: string, documentos: string) => chamarApi(`${base}/${encodeURIComponent(cliente)}/correcao`, { method: 'POST', corpo: { documentos } }) };
