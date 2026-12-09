import type { RouteObject } from 'react-router';
import { ErroInvestimento } from './ErroInvestimento';
export const rotasInvestimentos: RouteObject[] = [
  {
    path: 'investimentos/produto-investimento/pesquisa',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./produtoinvestimento/ListaProdutos');
      return { Component: p.ListaProdutos, loader: p.loader };
    },
  },
  {
    path: 'investimentos/produto-investimento/inclusao',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./produtoinvestimento/NovoProduto');
      return { Component: p.NovoProduto };
    },
  },
  {
    path: 'investimentos/produto-investimento/:identificador/alteracao',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./produtoinvestimento/EditarProduto');
      return { Component: p.EditarProduto, loader: p.loader };
    },
  },
  {
    path: 'investimentos/caixinha/pesquisa',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./caixinha/Caixinhas');
      return { Component: p.Caixinhas, loader: p.loader };
    },
  },
  {
    path: 'investimentos/aplicacao/pesquisa',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./aplicacao/Investimentos');
      return { Component: p.Investimentos, loader: p.loader };
    },
  },
  {
    path: 'investimentos/aplicacao/inclusao',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./aplicacao/NovaAplicacao');
      return { Component: p.NovaAplicacao, loader: p.loader };
    },
  },
  {
    path: 'investimentos/aplicacao/:identificador/visualizacao',
    ErrorBoundary: ErroInvestimento,
    lazy: async () => {
      const p = await import('./aplicacao/DetalheAplicacao');
      return { Component: p.DetalheAplicacao, loader: p.loader };
    },
  },
];
