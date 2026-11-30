import type { RouteObject } from 'react-router';
import { ErroAgendamento } from './ErroAgendamento';
// Conectar como filhas de RotaProtegida em rotas.tsx pelo responsável pelo arquivo compartilhado.
export const rotasAgendamentos: RouteObject[] = [
  {
    path: 'agendamentos/agendamento/inclusao',
    ErrorBoundary: ErroAgendamento,
    lazy: async () => {
      const p = await import('./NovoAgendamento');
      return { Component: p.NovoAgendamento, loader: p.loader };
    },
  },
  {
    path: 'agendamentos/agendamento/pesquisa',
    ErrorBoundary: ErroAgendamento,
    lazy: async () => {
      const p = await import('./ListaAgendamentos');
      return { Component: p.ListaAgendamentos, loader: p.loader };
    },
  },
  {
    path: 'agendamentos/agendamento/:identificador/visualizacao',
    ErrorBoundary: ErroAgendamento,
    lazy: async () => {
      const p = await import('./DetalheAgendamento');
      return { Component: p.DetalheAgendamento, loader: p.loader };
    },
  },
  {
    path: 'agendamentos/agendamento/:identificador/ocorrencia/:ocorrencia/alteracao',
    ErrorBoundary: ErroAgendamento,
    lazy: async () => {
      const p = await import('./EditarOcorrencia');
      return { Component: p.EditarOcorrencia, loader: p.loader };
    },
  },
];
