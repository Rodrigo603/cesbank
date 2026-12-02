import type { RouteObject } from 'react-router';

export const rotasDadosCliente: RouteObject[] = [
  {
    path: 'identidadeacesso/dados-cliente/:cliente',
    lazy: async () => {
      const pagina = await import('./DadosCliente');
      return { Component: pagina.DadosCliente, loader: pagina.loader };
    },
  },
];
