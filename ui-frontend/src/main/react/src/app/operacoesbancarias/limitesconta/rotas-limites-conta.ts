import type { RouteObject } from 'react-router';

export const rotasLimitesConta: RouteObject[] = [
  {
    path: 'operacoesbancarias/limites-conta/:conta/visualizacao',
    lazy: async () => {
      const pagina = await import('./LimitesConta');
      return { Component: pagina.LimitesConta, loader: pagina.loader };
    },
  },
];
