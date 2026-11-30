import { Link } from 'react-router';
import type { ResultadoAbertura } from './abertura-conta.api';
import estilos from './abertura-conta.module.css';
export function ResultadoAberturaConta({
  resultado,
  aoNovo,
}: {
  resultado: ResultadoAbertura;
  aoNovo: () => void;
}) {
  const recusado = resultado.situacao === 'RECUSADA';
  return (
    <main className={estilos['tela']}>
      <h1>{recusado ? 'Cadastro recusado' : 'Resultado do cadastro'}</h1>
      <section className={estilos['cartao']}>
        <p className={recusado ? estilos['erro'] : estilos['sucesso']}>
          {recusado
            ? 'Não foi possível aprovar o cadastro.'
            : resultado.situacao === 'CONTA_CONFIRMADA'
              ? 'A criação da sua conta foi confirmada.'
              : 'Cadastro aprovado; a criação da conta ainda não foi confirmada.'}
        </p>
        <dl>
          <dt>Protocolo</dt>
          <dd>{resultado.identificador}</dd>
          <dt>Nome de exibição</dt>
          <dd>{resultado.nomeExibido}</dd>
          <dt>Situação</dt>
          <dd>{resultado.situacao.replaceAll('_', ' ')}</dd>
          {resultado.decisao && (
            <>
              <dt>Motivo</dt>
              <dd>{resultado.decisao.motivo}</dd>
              <dt>Critério</dt>
              <dd>{resultado.decisao.criterio}</dd>
            </>
          )}
          {resultado.conta && (
            <>
              <dt>Conta confirmada</dt>
              <dd>{resultado.conta}</dd>
            </>
          )}
        </dl>
        {recusado && (
          <p>
            Uma solicitação recusada não pode ser reaberta. Para tentar novamente, envie uma nova
            solicitação.
          </p>
        )}
        <div className={estilos['acoes']}>
          {recusado && (
            <button type="button" onClick={aoNovo}>
              Nova solicitação
            </button>
          )}
          <Link to="/inicio">Voltar ao início</Link>
        </div>
      </section>
    </main>
  );
}
