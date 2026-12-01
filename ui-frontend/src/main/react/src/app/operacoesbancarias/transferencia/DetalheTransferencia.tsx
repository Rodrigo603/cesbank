import { useSuspenseQuery } from '@tanstack/react-query';
import type { LoaderFunctionArgs } from 'react-router';
import { Link, useParams } from 'react-router';
import { clienteConsultas } from '../../../d5';
import type { ParteComprovante } from './transferencia.api';
import {
  baseTransferencia,
  consultaVisualizacao,
  formatarDataHora,
  formatarValor,
  nomesForma,
  nomesSituacao,
} from './transferencia.api';
import estilos from './transferencia.module.css';

export const loader = ({ params }: LoaderFunctionArgs) =>
  clienteConsultas.ensureQueryData(consultaVisualizacao(params['identificador'] ?? ''));

function Parte({ titulo, parte }: { titulo: string; parte: ParteComprovante }) {
  return (
    <section>
      <h3>{titulo}</h3>
      <dl className={estilos['dados']}>
        <dt>Nome</dt>
        <dd>{parte.nome}</dd>
        <dt>Documento</dt>
        <dd>{parte.documento}</dd>
        <dt>Instituição</dt>
        <dd>{parte.instituicao}</dd>
        <dt>Agência e conta</dt>
        <dd>
          {parte.agencia} / {parte.conta} ({parte.tipoConta})
        </dd>
      </dl>
    </section>
  );
}

export function DetalheTransferencia() {
  const { identificador = '' } = useParams();
  const { data } = useSuspenseQuery(consultaVisualizacao(identificador));
  const c = data.comprovante;
  return (
    <main className={estilos['tela']}>
      <h1>{c ? 'Comprovante de transferência' : 'Transferência'}</h1>
      <Link to={baseTransferencia + '/pesquisa'}>Minhas transferências</Link>
      <section className={estilos['cartao']}>
        <dl className={estilos['dados']}>
          <dt>Identificador</dt>
          <dd className={estilos['identificador']}>{data.identificador}</dd>
          <dt>Situação</dt>
          <dd>
            <span className={estilos['situacao']} data-situacao={data.situacao}>
              {nomesSituacao[data.situacao]}
            </span>
            {data.codigoRejeicao && <> — {data.codigoRejeicao}</>}
            {data.motivoDevolucao && <> — motivo {data.motivoDevolucao}</>}
          </dd>
          <dt>Valor</dt>
          <dd>{formatarValor(data.valor, data.moeda)}</dd>
          <dt>Data e hora</dt>
          <dd>{formatarDataHora(c?.dataHora ?? data.criadaEm)}</dd>
          <dt>Destino informado por</dt>
          <dd>{nomesForma[data.forma]}</dd>
        </dl>
        {c && (
          <>
            <Parte titulo="Pagador" parte={c.pagador} />
            <Parte titulo="Recebedor" parte={c.recebedor} />
          </>
        )}
        <h3>Histórico</h3>
        <ol>
          {data.historico.map((h) => (
            <li key={h.situacao + h.instante}>
              {nomesSituacao[h.situacao]} em {formatarDataHora(h.instante)}
            </li>
          ))}
        </ol>
      </section>
    </main>
  );
}
