import { Link, useRouteError } from 'react-router';
import { mensagemErro } from '../../../d5';
import { baseDocumento } from './documento.api';
import estilos from './documento.module.css';

export function ErroDocumento() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <h1>Documentos indisponíveis</h1>
      <p role="alert">{mensagemErro(erro)}</p>
      <Link to={baseDocumento + '/pesquisa'}>Voltar ao histórico</Link>
    </main>
  );
}
