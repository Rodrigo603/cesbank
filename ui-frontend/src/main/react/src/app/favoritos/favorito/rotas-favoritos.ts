import type { RouteObject } from 'react-router';
import { ErroFavorito } from './ErroFavorito';
// O responsável pelo arquivo compartilhado conecta estas rotas dentro de RotaProtegida.
export const rotasFavoritos: RouteObject[] = [
  {
    path: 'favoritos/favorito/:identificador/transferencia',
    ErrorBoundary: ErroFavorito,
    lazy: async () => {
      const p = await import('./TransferirFavorito');
      return { Component: p.TransferirFavorito, loader: p.loader };
    },
  },
  {
    path: 'favoritos/favorito/pesquisa',
    ErrorBoundary: ErroFavorito,
    lazy: async () => {
      const p = await import('./ListaFavoritos');
      return { Component: p.ListaFavoritos, loader: p.loader };
    },
  },
  {
    path: 'favoritos/favorito/inclusao',
    ErrorBoundary: ErroFavorito,
    lazy: async () => {
      const p = await import('./NovoFavorito');
      return { Component: p.NovoFavorito, loader: p.loader };
    },
  },
  {
    path: 'favoritos/favorito/:identificador/alteracao',
    ErrorBoundary: ErroFavorito,
    lazy: async () => {
      const p = await import('./EditarFavorito');
      return { Component: p.EditarFavorito, loader: p.loader };
    },
  },
];
