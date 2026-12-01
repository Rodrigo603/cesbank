import { createBrowserRouter, Navigate } from 'react-router';
import { exigirAutenticacao, RotaProtegida } from '../d5';
import { ErroRota } from '../d5/bootstrap/ErroRota';
import { App } from './App';

export const rotas = [
  {
    path: '/',
    Component: App,
    // Caminhos que não correspondem a nenhuma rota
    ErrorBoundary: ErroRota,
    children: [
      {
        path: 'cadastro/solicitacao-abertura-conta/inclusao',
        lazy: async () => {
          const pagina = await import('./cadastro/aberturaconta/AberturaConta');
          return {
            Component: pagina.AberturaConta,
            loader: pagina.loader,
            ErrorBoundary: pagina.ErroAberturaConta,
          };
        },
      },
      {
        path: 'login',
        lazy: async () => ({ Component: (await import('./login/Login')).Login }),
      },
      {
        // Adicione aqui as rotas de cada agregado, dentro desta rota protegida.
        Component: RotaProtegida,
        // Erros dos loaders das rotas filhas, exibidos dentro do layout, com o menu
        ErrorBoundary: ErroRota,
        loader: exigirAutenticacao,
        children: [
          {
            path: 'cartoes/cartao-credito/pesquisa',
            lazy: async () => {
              const pagina = await import('./cartoes/cartaocredito/Cartoes');
              return { Component: pagina.Cartoes, loader: pagina.loader };
            },
          },
          {
            path: 'cartoes/cartao-credito/:identificador/visualizacao',
            lazy: async () => {
              const pagina = await import('./cartoes/cartaocredito/DetalheCartao');
              return { Component: pagina.DetalheCartao, loader: pagina.loader };
            },
          },
          {
            path: 'credito/proposta-credito/inclusao',
            lazy: async () => {
              const pagina = await import('./credito/emprestimo/SimulacaoEmprestimo');
              return { Component: pagina.SimulacaoEmprestimo, loader: pagina.loader };
            },
          },
          {
            path: 'credito/contrato-emprestimo/pesquisa',
            lazy: async () => {
              const pagina = await import('./credito/emprestimo/ContratosEmprestimo');
              return { Component: pagina.ContratosEmprestimo, loader: pagina.loader };
            },
          },
          {
            path: 'credito/contrato-emprestimo/:identificador/visualizacao',
            lazy: async () => {
              const pagina = await import('./credito/emprestimo/DetalheContratoEmprestimo');
              return { Component: pagina.DetalheContratoEmprestimo, loader: pagina.loader };
            },
          },
          { index: true, element: <Navigate to="/inicio" replace /> },
          {
            path: 'inicio',
            lazy: async () => ({ Component: (await import('./inicio/Inicio')).Inicio }),
          },
        ],
      },
    ],
  },
];

export const roteador = createBrowserRouter(rotas);
