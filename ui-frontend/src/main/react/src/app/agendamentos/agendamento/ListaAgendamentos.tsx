import { useQuery, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router';
import { clienteConsultas, mensagemErro } from '../../../d5';
import { consultaInclusao as consultaContas } from '../../operacoesbancarias/transferencia/transferencia.api';
import { CadastroAgendamento } from './CadastroAgendamento';
import {
  consultaAgendamentos,
  consultaInclusao,
  baseAgendamento,
  nomesFrequencia,
  dataBrasileira,
} from './agendamento.api';
import estilos from './agendamento.module.css';

export const loader = ({ request }: { request: Request }) => {
  const pagina = Number(new URL(request.url).searchParams.get('pagina') ?? '0');
  return Promise.all([
    clienteConsultas.ensureQueryData(
      consultaAgendamentos(Number.isInteger(pagina) && pagina >= 0 ? pagina : 0),
    ),
    clienteConsultas.prefetchQuery(consultaInclusao),
    clienteConsultas.prefetchQuery(consultaContas),
  ]);
};

export function ListaAgendamentos() {
  const [parametros, definir] = useSearchParams();
  const numero = Number(parametros.get('pagina') ?? '0');
  const pagina = Number.isInteger(numero) && numero >= 0 ? numero : 0;
  const { data } = useSuspenseQuery(consultaAgendamentos(pagina));
  const referencias = useQuery(consultaInclusao);
  const contas = useQuery(consultaContas);
  return (
    <main className={estilos['tela']}>
      <h1>Agendamentos</h1>
      <p>Pagamentos avulsos e recorrentes</p>
      <nav className={estilos['acoes']}>
        <Link to={baseAgendamento + '/inclusao'}>Novo agendamento</Link>
        <Link to="/inicio">Início</Link>
      </nav>
      <div className={estilos['grade']}>
        {referencias.data && contas.data ? (
          <CadastroAgendamento
            referencias={referencias.data}
            contas={contas.data.contas.projecoes.filter((c) => c.ativa && c.moeda === 'BRL')}
          />
        ) : (
          <section className={estilos['cartao']} aria-label="Cadastro de agendamento">
            <p>
              {referencias.isError || contas.isError
                ? mensagemErro(referencias.error ?? contas.error)
                : 'Carregando formulário…'}
            </p>
          </section>
        )}
        <aside className={estilos['cartao']}>
          <h2>Antes de agendar</h2>
          <p>
            Escolha uma data futura. Dias não úteis são ajustados para o próximo dia útil ou para o
            anterior, conforme sua escolha.
          </p>
          <p>
            Para pagamentos recorrentes, informe uma data-limite ou a quantidade de ocorrências.
          </p>
          <p>Saldo e limites são verificados somente na execução de cada ocorrência.</p>
        </aside>
      </div>
      <section className={estilos['cartao']} aria-labelledby="titulo-meus-agendamentos">
        <h2 id="titulo-meus-agendamentos">Meus agendamentos</h2>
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
      </section>
    </main>
  );
}
