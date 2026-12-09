import { queryOptions, useSuspenseQuery } from '@tanstack/react-query';
import { useNavigate, useParams } from 'react-router';
import { chamarApi, clienteConsultas } from '../../../d5';
import type { ResultadoAbertura } from './abertura-conta.api';
import { ResultadoAberturaConta } from './ResultadoAberturaConta';

const consulta = (requisicao: string) =>
  queryOptions({
    queryKey: ['F5', 'acompanhamento', requisicao],
    queryFn: ({ signal }) =>
      chamarApi<ResultadoAbertura>(
        `/backend/cadastro/solicitacao-abertura-conta/${encodeURIComponent(requisicao)}/acompanhamento`,
        { signal },
      ),
    retry: false,
  });
export async function loader({ params }: { params: Record<string, string | undefined> }) {
  if (!params['requisicao']) throw new Error('Solicitação não informada.');
  return clienteConsultas.ensureQueryData(consulta(params['requisicao']));
}
export function AcompanhamentoAberturaConta() {
  const { requisicao = '' } = useParams();
  const { data } = useSuspenseQuery(consulta(requisicao));
  const navegar = useNavigate();
  return (
    <ResultadoAberturaConta
      resultado={data}
      aoNovo={() => navegar('/cadastro/solicitacao-abertura-conta/inclusao')}
    />
  );
}
