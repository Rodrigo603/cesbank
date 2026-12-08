import { useQuery, useSuspenseQuery } from '@tanstack/react-query';
import { consultaInclusao as consultaContas } from '../../operacoesbancarias/transferencia/transferencia.api';
import { Link } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { consultaInclusao, baseAgendamento } from './agendamento.api';
import { CadastroAgendamento } from './CadastroAgendamento';
import estilos from './agendamento.module.css';

export const loader = () =>
  Promise.all([
    clienteConsultas.ensureQueryData(consultaInclusao),
    clienteConsultas.ensureQueryData(consultaContas),
  ]);
export function NovoAgendamento() {
  const { data } = useSuspenseQuery(consultaInclusao);
  const { data: contas } = useQuery(consultaContas);
  return (
    <main className={estilos['tela']}>
      <h1>Novo agendamento</h1>
      <p>Programe pagamentos avulsos ou recorrentes.</p>
      <Link to={baseAgendamento + '/pesquisa'}>Meus agendamentos</Link>
      <CadastroAgendamento
        referencias={data}
        contas={contas?.contas?.projecoes.filter((c) => c.ativa && c.moeda === 'BRL')}
        abrirDetalhe
      />
    </main>
  );
}
