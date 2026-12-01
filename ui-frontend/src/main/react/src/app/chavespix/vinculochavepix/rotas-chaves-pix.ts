import type { RouteObject } from 'react-router';
import { ErroChavesPix } from './ErroChavesPix';

export const rotasChavesPix: RouteObject[] = [
  {
    path: 'chavespix/vinculo-chave-pix/pesquisa',
    ErrorBoundary: ErroChavesPix,
    lazy: async () => {
      const pagina = await import('./ListaChavesPix');
      return { Component: pagina.ListaChavesPix, loader: pagina.loader };
    },
  },
  {
    path: 'chavespix/vinculo-chave-pix/inclusao',
    ErrorBoundary: ErroChavesPix,
    lazy: async () => {
      const pagina = await import('./NovaChavePix');
      return { Component: pagina.NovaChavePix, loader: pagina.loader };
    },
  },
];