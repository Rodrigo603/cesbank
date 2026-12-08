import { queryOptions, useQueries } from '@tanstack/react-query';
import { NavLink } from 'react-router';
import { chamarApi, useAutenticacao } from '../../../d5';
import type { IAgregadoAutorizacoes } from '../../../d5/autenticacao';
import { Icone, type NomeIcone } from '../../Icone';

const itens = [
  {
    agregado: 'agendamento',
    base: '/agendamentos/agendamento',
    rota: '/pesquisa',
    texto: 'Agendamentos',
    icone: 'agendamento' as NomeIcone,
  },
  {
    agregado: 'favorito',
    base: '/favoritos/favorito',
    rota: '/pesquisa',
    texto: 'Favoritos',
    icone: 'favorito' as NomeIcone,
  },
  {
    agregado: 'solicitacaoEmissao',
    base: '/documentacaobancaria/solicitacao-emissao',
    rota: '/inclusao',
    texto: 'Extrato e comprovantes',
    icone: 'documento' as NomeIcone,
  },
];

export function MenuIntegrante5() {
  const { autenticado, usuario, autorizacoesDe } = useAutenticacao();
  const centrais = itens.map((item) => autorizacoesDe(item.agregado));
  const consultas = useQueries({
    queries: itens.map((item, i) =>
      queryOptions({
        queryKey: ['Integrante5', 'autorizacoes', item.agregado, usuario],
        queryFn: ({ signal }: { signal: AbortSignal }) =>
          chamarApi<IAgregadoAutorizacoes>('/backend' + item.base + '/autorizacoes', { signal }),
        enabled: autenticado && centrais[i] === undefined,
        retry: false,
        staleTime: 60_000,
      }),
    ),
  });
  return (
    <>
      {itens.map((item, i) =>
        autenticado && (centrais[i]?.buscar ?? consultas[i].data?.buscar ?? false) ? (
          <li className="nav-item" key={item.agregado}>
            <NavLink className="nav-link" to={item.base + item.rota}>
              <Icone nome={item.icone} />
              {item.texto}
            </NavLink>
          </li>
        ) : null,
      )}
    </>
  );
}
