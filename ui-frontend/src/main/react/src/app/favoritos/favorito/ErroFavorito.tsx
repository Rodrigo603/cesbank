import { Link, useRouteError } from 'react-router';
import { mensagemErro } from '../../../d5';
import { baseFavorito } from './favorito.api';
import estilos from './favorito.module.css';

export function ErroFavorito() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <h1>Favoritos indisponíveis</h1>
      <p role="alert">{mensagemErro(erro)}</p>
      <Link to={baseFavorito + '/pesquisa'}>Voltar aos favoritos</Link>
    </main>
  );
}
