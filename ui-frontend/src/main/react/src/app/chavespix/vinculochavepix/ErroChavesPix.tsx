import { Link, useRouteError } from 'react-router';
import { mensagemErro } from '../../../d5';
import { baseChaves } from './chaves-pix.api';
import estilos from './chaves-pix.module.css';

export function ErroChavesPix() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <header className={estilos['cabecalho']}><h1>Chaves Pix indisponíveis</h1></header>
      <p className={estilos['alerta']} role="alert">{mensagemErro(erro)}</p>
      <Link className={estilos['link']} to={baseChaves + '/pesquisa'}>Voltar às chaves</Link>
    </main>
  );
}