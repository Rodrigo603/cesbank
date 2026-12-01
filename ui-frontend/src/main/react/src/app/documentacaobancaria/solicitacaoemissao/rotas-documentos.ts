import type { RouteObject } from 'react-router';
import { ErroDocumento } from './ErroDocumento';
// Conectar dentro de RotaProtegida pelo responsável pelo arquivo compartilhado.
export const rotasDocumentos: RouteObject[] = [
  {
    path: 'documentacaobancaria/solicitacao-emissao/inclusao',
    ErrorBoundary: ErroDocumento,
    lazy: async () => {
      const p = await import('./ExtratoBancario');
      return { Component: p.ExtratoBancario, loader: p.loader };
    },
  },
  {
    path: 'documentacaobancaria/solicitacao-emissao/pesquisa',
    ErrorBoundary: ErroDocumento,
    lazy: async () => {
      const p = await import('./HistoricoDocumentos');
      return { Component: p.HistoricoDocumentos, loader: p.loader };
    },
  },
  {
    path: 'documentacaobancaria/solicitacao-emissao/:identificador/visualizacao',
    ErrorBoundary: ErroDocumento,
    lazy: async () => {
      const p = await import('./DetalheDocumento');
      return { Component: p.DetalheDocumento, loader: p.loader };
    },
  },
];
