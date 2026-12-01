import { Link, useRouteError } from 'react-router';
import { mensagemErro } from '../../../d5';
import { baseTransferencia } from './transferencia.api';
import estilos from './transferencia.module.css';
export function ErroTransferencia() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <h1>Transferências indisponíveis</h1>
      <p role="alert">{mensagemErro(erro)}</p>
      <Link to={baseTransferencia + '/pesquisa'}>Voltar às transferências</Link>
    </main>
  );
}
