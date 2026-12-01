import { Link, useRouteError } from 'react-router';
import { mensagemErro } from '../../d5';
import estilos from './investimento.module.css';
export function ErroInvestimento() {
  const erro = useRouteError();
  return (
    <main className={estilos['tela']}>
      <h1>Investimentos indisponíveis</h1>
      <p role="alert">{mensagemErro(erro)}</p>
      <Link to="/investimentos/aplicacao/pesquisa">Voltar aos investimentos</Link>
    </main>
  );
}
