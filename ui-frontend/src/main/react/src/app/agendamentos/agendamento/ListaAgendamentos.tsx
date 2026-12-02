import { useSuspenseQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router';
import { clienteConsultas } from '../../../d5';
import {
  consultaAgendamentos,
  baseAgendamento,
  nomesFrequencia,
  dataBrasileira,
} from './agendamento.api';
import estilos from './agendamento.module.css';
export const loader = ({ request }: { request: Request }) => {
  const pagina = Number(new URL(request.url).searchParams.get('pagina') ?? '0');
  return clienteConsultas.ensureQueryData(
    consultaAgendamentos(Number.isInteger(pagina) && pagina >= 0 ? pagina : 0),
  );
};
export function ListaAgendamentos() {
  const [parametros, definir] = useSearchParams();
  const numero = Number(parametros.get('pagina') ?? '0');
  const pagina = Number.isInteger(numero) && numero >= 0 ? numero : 0;
  const { data } = useSuspenseQuery(consultaAgendamentos(pagina));
  return (
    <main className={estilos['tela']}>
      <h1>Meus agendamentos</h1>
      <nav className={estilos['acoes']}>
        <Link to={baseAgendamento + '/inclusao'}>Novo agendamento</Link>
        <Link to="/inicio">Início</Link>
      </nav>
      {data.agendamentos.length === 0 ? (
        <p>Nenhum agendamento encontrado.</p>
      ) : (
        <div className={estilos['grade']}>
          {data.agendamentos.map((a) => (
            <article className={estilos['cartao']} key={a.identificador}>
              <h2>Agendamento {a.identificador}</h2>
              <p>
                Conta {a.conta} · {nomesFrequencia[a.frequencia]}
              </p>
              <p>
                Início: {dataBrasileira(a.inicio)} ·{' '}
                {a.encerrado ? 'Série encerrada' : 'Série registrada'}
              </p>
              <Link to={baseAgendamento + '/' + a.identificador + '/visualizacao'}>
                Ver ocorrências e histórico
              </Link>
            </article>
          ))}
        </div>
      )}
      <nav className={estilos['acoes']} aria-label="Paginação">
        <button disabled={pagina === 0} onClick={() => definir({ pagina: String(pagina - 1) })}>
          Anterior
        </button>
        <span>Página {pagina + 1}</span>
        <button
          disabled={(pagina + 1) * 20 >= data.total}
          onClick={() => definir({ pagina: String(pagina + 1) })}
        >
          Próxima
        </button>
      </nav>
    </main>
  );
}
