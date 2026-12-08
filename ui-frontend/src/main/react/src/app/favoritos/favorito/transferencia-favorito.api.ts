import { chamarApi } from '../../../d5';
import type { Previa } from '../../operacoesbancarias/transferencia/transferencia.api';
import type { Favorito } from './favorito.api';
import { baseFavorito } from './favorito.api';

export interface PreviaFavorito {
  destino: Favorito['destino'];
  recebedor: Previa | null;
  invalido: boolean;
}

export interface ResultadoFavorito {
  identificador?: string;
  situacao?: string;
  invalido: boolean;
  mensagem: string;
}
const base = (id: string) =>
  '/backend' + baseFavorito + '/' + encodeURIComponent(id) + '/transferencia';
export const transferenciaFavoritoApi = {
  previsualizar: (id: string, contaOrigem: string) =>
    chamarApi<PreviaFavorito>(base(id) + '/previsualizar', {
      method: 'POST',
      corpo: { contaOrigem },
    }),
  confirmar: (
    id: string,
    pedido: {
      idRequisicao: string;
      contaOrigem: string;
      valor: { valor: string; moeda: 'BRL' };
      destinoConfirmado: Favorito['destino'];
      confirmado: true;
    },
  ) => chamarApi<ResultadoFavorito>(base(id) + '/confirmar', { method: 'POST', corpo: pedido }),
};
