import { Link, useRouteError } from 'react-router';
import { mensagemErro } from '../../../d5';
import { baseAgendamento } from './agendamento.api';
import estilos from './agendamento.module.css';

export function ErroAgendamento() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <h1>Agendamentos indisponíveis</h1>
      <p role="alert">{mensagemErro(erro)}</p>
      <Link to={baseAgendamento + '/pesquisa'}>Voltar aos agendamentos</Link>
    </main>
  );
}
