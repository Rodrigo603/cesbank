import { useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas } from '../../../d5';
import {
  baseTransferencia,
  consultaTransferencias,
  formatarDataHora,
  formatarValor,
  nomesSituacao,
} from './transferencia.api';
import estilos from './transferencia.module.css';

export const loader = () => clienteConsultas.ensureQueryData(consultaTransferencias());

export function ListaTransferencias() {
  const { data } = useSuspenseQuery(consultaTransferencias());
  const itens = data.resultado.projecoes;
  return (
    <main className={estilos['tela']}>
      <h1>Minhas transferências</h1>
      <div className={estilos['acoes']}>
        <Link to={baseTransferencia + '/inclusao'}>Nova transferência</Link>
        <Link to="/operacoesbancarias/conta-bancaria/pesquisa">Minhas contas e limites</Link>
      </div>
      {itens.length === 0 ? (
        <p>Nenhuma transferência realizada.</p>
      ) : (
        <table className={estilos['tabela']}>
          <thead>
            <tr>
              <th>Data e hora</th>
              <th>Destino</th>
              <th className={estilos['valor']}>Valor</th>
              <th>Situação</th>
              <th>
                <span className="visually-hidden">Ações</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {itens.map((t) => (
              <tr key={t.identificador}>
                <td>{formatarDataHora(t.criadaEm)}</td>
                <td>{t.nomeRecebedor ?? t.destino}</td>
                <td className={estilos['valor']}>{formatarValor(t.valor, t.moeda)}</td>
                <td>
                  <span className={estilos['situacao']} data-situacao={t.situacao}>
                    {nomesSituacao[t.situacao]}
                  </span>
                  {t.codigoRejeicao && <small> ({t.codigoRejeicao})</small>}
                </td>
                <td>
                  <Link
                    to={
                      baseTransferencia +
                      '/' +
                      encodeURIComponent(t.identificador) +
                      '/visualizacao'
                    }
                  >
                    {t.situacao === 'REJEITADA' ? 'Detalhes' : 'Comprovante'}
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  );
}
