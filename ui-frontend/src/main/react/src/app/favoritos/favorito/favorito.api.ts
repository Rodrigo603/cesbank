import { queryOptions } from '@tanstack/react-query';
import { chamarApi, clienteConsultas } from '../../../d5';

export type TipoDestino = 'PIX' | 'CONTA';
export interface Destino {
  tipo: TipoDestino;
  tipoChave?: string | null;
  chave?: string | null;
  instituicao?: string | null;
  agencia?: string | null;
  conta?: string | null;
  documento?: string | null;
}

export interface Pedido {
  apelido: string;
  destino: Destino;
}

export interface Favorito {
  apelido: string;
  identificador: string;
  destino: { destino: Destino; identificadorDestino: string; nomeTitular: string | null };
  invalido: boolean;
}

export interface ItemFavorito {
  identificador: string;
  apelido: string;
  tipo: TipoDestino;
  tipoChave: string | null;
  chave: string | null;
  agencia: string | null;
  conta: string | null;
  nomeTitular: string | null;
  invalido: boolean;
}

export interface Referencias {
  tipos: TipoDestino[];
  tiposChave: string[];
}

export const tiposChave = ['CPF', 'CNPJ', 'EMAIL', 'TELEFONE', 'ALEATORIA'];

export const nomesChave: Record<string, string> = {
  CPF: 'CPF',
  CNPJ: 'CNPJ',
  EMAIL: 'E-mail',
  TELEFONE: 'Telefone',
  ALEATORIA: 'Aleatória',
};

export const baseFavorito = '/favoritos/favorito';
const api = '/backend' + baseFavorito;
export const consultaInclusao = queryOptions({
  queryKey: ['F008', 'inclusao'],
  queryFn: ({ signal }) => chamarApi<Referencias>(api + '/inclusao', { signal }),
  retry: false,
});
export const consultaFavoritos = (pagina = 0) =>
  queryOptions({
    queryKey: ['F008', 'pesquisa', pagina],
    queryFn: ({ signal }) =>
      chamarApi<{ resultado: { projecoes: ItemFavorito[]; total: number } }>(
        api + '/pesquisa?indicePagina=' + pagina + '&tamanhoPagina=20',
        { signal },
      ),
    retry: false,
  });
export const consultaAlteracao = (id: string) =>
  queryOptions({
    queryKey: ['F008', 'alteracao', id],
    queryFn: ({ signal }) =>
      chamarApi<{ agregado: Favorito }>(api + '/' + encodeURIComponent(id) + '/alteracao', {
        signal,
      }),
    retry: false,
  });
export const favoritoApi = {
  cadastrar: (pedido: Pedido) =>
    chamarApi<{ identificador: string }>(api + '/cadastrar', { method: 'POST', corpo: pedido }),
  editar: (id: string, pedido: Pedido) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/editar', {
      method: 'POST',
      corpo: pedido,
    }),
  remover: (id: string) =>
    chamarApi<void>(api + '/' + encodeURIComponent(id) + '/remover', { method: 'POST' }),
  revalidar: (id: string) =>
    chamarApi<{ invalido: boolean }>(api + '/' + encodeURIComponent(id) + '/revalidar', {
      method: 'POST',
    }),
};

export const atualizarFavoritos = () => clienteConsultas.invalidateQueries({ queryKey: ['F008'] });
