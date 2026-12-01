import type { RouteObject } from 'react-router';
import { ErroTransferencia } from './ErroTransferencia';
export const rotasTransferencias: RouteObject[] = [
  {
    path: 'operacoesbancarias/transferencia/pesquisa',
    ErrorBoundary: ErroTransferencia,
    lazy: async () => {
      const p = await import('./ListaTransferencias');
      return { Component: p.ListaTransferencias, loader: p.loader };
    },
  },
  {
    path: 'operacoesbancarias/transferencia/inclusao',
    ErrorBoundary: ErroTransferencia,
    lazy: async () => {
      const p = await import('./NovaTransferencia');
      return { Component: p.NovaTransferencia, loader: p.loader };
    },
  },
  {
    path: 'operacoesbancarias/transferencia/:identificador/visualizacao',
    ErrorBoundary: ErroTransferencia,
    lazy: async () => {
      const p = await import('./DetalheTransferencia');
      return { Component: p.DetalheTransferencia, loader: p.loader };
    },
  },
  {
    path: 'operacoesbancarias/conta-bancaria/pesquisa',
    ErrorBoundary: ErroTransferencia,
    lazy: async () => {
      const p = await import('../contabancaria/ContasBancarias');
      return { Component: p.ContasBancarias, loader: p.loader };
    },
  },
];
