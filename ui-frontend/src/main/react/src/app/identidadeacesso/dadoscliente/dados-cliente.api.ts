import { chamarApi } from '../../../d5';

export type DadosCliente = { identificador: string; cliente: string; cpf: string; nascimento: string; nomeCivil: string; nomeSocial?: string; contato: { email: string; telefone: string }; auditoria: { tipo: string; canal: string; detalhe: string; instante: string }[] };
const base = '/backend/identidadeacesso/dados-cliente';
export const consultaDados = () => ({ queryKey: ['dados-cliente', 'me'], queryFn: () => chamarApi<DadosCliente>(`${base}/me`) });
export const dadosApi = { senha: (pedido: object) => chamarApi(`${base}/me/senha`, { method: 'POST', corpo: pedido }), contato: (pedido: object) => chamarApi(`${base}/me/contato`, { method: 'POST', corpo: pedido }), confirmar: (codigo: string) => chamarApi(`${base}/me/contato/confirmacao`, { method: 'POST', corpo: { codigo } }), correcao: (documentos: string) => chamarApi(`${base}/me/correcao`, { method: 'POST', corpo: { documentos } }) };
