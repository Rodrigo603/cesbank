import type { RouteObject } from 'react-router';
import { ROTA_CARTAO } from './cartao-api';

const caminho = ROTA_CARTAO.slice(1);

export const rotasCartaoCredito: RouteObject[] = [
  {
    path: `${caminho}/pesquisa`,
    lazy: async () => {
      const pagina = await import('./Cartoes');
      return { Component: pagina.Cartoes, loader: pagina.loader };
    },
  },
  {
    path: `${caminho}/:identificador/visualizacao`,
    lazy: async () => {
      const pagina = await import('./DetalheCartao');
      return { Component: pagina.DetalheCartao, loader: pagina.loader };
    },
  },
];
