import type { RouteObject } from 'react-router';
import { clienteConsultas } from '../../d5/cliente-consultas';
import { consultaBoletos, consultaInterposicao } from './boleto-api';

/** Rotas a registrar como filhas da rota protegida da aplicação. */
export const rotasBoleto: RouteObject[] = [
  {
    path: 'operacoesbancarias/boleto/pesquisa',
    loader: () => clienteConsultas.ensureQueryData(consultaBoletos),
    lazy: async () => ({ Component: (await import('./Boletos')).Boletos }),
  },
  {
    path: 'operacoesbancarias/boleto/:identificador/interposicao',
    loader: async ({ params }) => {
      const { identificador } = params;
      if (!identificador) throw new Response('Boleto não encontrado.', { status: 404 });
      await clienteConsultas.ensureQueryData(consultaInterposicao(identificador));
      return null;
    },
    lazy: async () => ({ Component: (await import('./InterposicaoRecurso')).InterposicaoRecurso }),
  },
];
