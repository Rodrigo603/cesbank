import { createBrowserRouter, Navigate } from 'react-router';
import { exigirAutenticacao, RotaProtegida } from '../d5';
import { ErroRota } from '../d5/bootstrap/ErroRota';
import { App } from './App';
import { rotasInvestimentos } from './investimentos/rotas-investimentos';
import { rotasTransferencias } from './operacoesbancarias/transferencia/rotas-transferencias';
import { rotasAgendamentos } from './agendamentos/agendamento/rotas-agendamentos';
import { rotasFavoritos } from './favoritos/favorito/rotas-favoritos';
import { rotasDocumentos } from './documentacaobancaria/solicitacaoemissao/rotas-documentos';
import { rotasChavesPix } from './chavespix/vinculochavepix/rotas-chaves-pix';
import { rotasDadosCliente } from './identidadeacesso/dadoscliente/rotas-dados-cliente';
import { rotasLimitesConta } from './operacoesbancarias/limitesconta/rotas-limites-conta';
import { rotasBoleto } from './boleto/rotas-boleto';
import { rotasCartaoCredito } from './cartoes/cartaocredito/rotas-cartao-credito';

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
        path: 'cadastro/solicitacao-abertura-conta/:requisicao/acompanhamento',
        lazy: async () => {
          const pagina = await import('./cadastro/aberturaconta/AcompanhamentoAberturaConta');
          return {
            Component: pagina.AcompanhamentoAberturaConta,
            loader: pagina.loader,
            ErrorBoundary: ErroRota,
          };
        },
      },
      {
        // Adicione aqui as rotas de cada agregado, dentro desta rota protegida.
        Component: RotaProtegida,
        // Erros dos loaders das rotas filhas, exibidos dentro do layout, com o menu
        ErrorBoundary: ErroRota,
        loader: exigirAutenticacao,
        children: [
          {
            path: 'cadastro/conta-conjunta/pesquisa',
            lazy: async () => {
              const p = await import('./cadastro/aberturaconta/ContasConjuntas');
              return { Component: p.ContasConjuntas, loader: p.loader };
            },
          },
          ...rotasBoleto,
          ...rotasCartaoCredito,
          {
            path: 'cadastro/solicitacao-abertura-conta/revisao',
            lazy: async () => {
              const pagina = await import('./cadastro/aberturaconta/RevisaoCadastro');
              return { Component: pagina.RevisaoCadastro, loader: pagina.loader };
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
          {
            path: 'contestacoes/contestacao/atendimento',
            lazy: async () => {
              const pagina = await import('./contestacoes/contestacao/Atendimento');
              return { Component: pagina.Atendimento, loader: pagina.loader };
            },
          },
          {
            path: 'contestacoes/contestacao/contestacoes',
            lazy: async () => {
              const pagina = await import('./contestacoes/contestacao/Contestacoes');
              return { Component: pagina.Contestacoes, loader: pagina.loader };
            },
          },
          {
            path: 'cartoes/fatura/faturas',
            lazy: async () => {
              const pagina = await import('./cartoes/fatura/Faturas');
              return { Component: pagina.Faturas, loader: pagina.loader };
            },
          },
          {
            path: 'cartoes/compra-cartao/compra',
            lazy: async () => {
              const pagina = await import('./cartoes/compracartao/CompraCartao');
              return { Component: pagina.CompraCartao, loader: pagina.loader };
            },
          },
          ...rotasTransferencias,
          ...rotasInvestimentos,
          ...rotasAgendamentos,
          ...rotasFavoritos,
          ...rotasDocumentos,
          ...rotasChavesPix,
          ...rotasDadosCliente,
          ...rotasLimitesConta,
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
