import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaDocumento,
  baixarArquivo,
  atualizarDocumentos,
  baseDocumento,
  horarioBr,
  dataBr,
} from './documento.api';
import estilos from './documento.module.css';

export const loader = ({ params }: { params: Record<string, string | undefined> }) =>
  clienteConsultas.ensureQueryData(consultaDocumento(params['identificador']!));
export function DetalheDocumento() {
  const id = useParams()['identificador']!;
  const { data } = useSuspenseQuery(consultaDocumento(id));
  const { publicar } = useNotificacoes();
  const baixar = useMutation({
    mutationFn: () => baixarArquivo(id),
    onError: async (e) => {
      publicar('erro', mensagemErro(e));
      await atualizarDocumentos();
    },
  });
  return (
    <main className={estilos['tela']}>
      <h1>Solicitação de documento</h1>
      <Link to={baseDocumento + '/pesquisa'}>Documentos gerados</Link>
      <section className={estilos['cartao']}>
        <dl>
          <dt>Protocolo</dt>
          <dd>{data.protocolo}</dd>
          <dt>Tipo e formato</dt>
          <dd>
            {data.tipo === 'EXTRATO' ? 'Extrato' : 'Segunda via'} · {data.formato}
          </dd>
          <dt>Conta</dt>
          <dd>{data.conta}</dd>
          <dt>Solicitado em</dt>
          <dd>{horarioBr(data.solicitadoEm)}</dd>
          <dt>Disponível até</dt>
          <dd>{horarioBr(data.expiraEm)}</dd>
          <dt>Situação</dt>
          <dd>{data.situacao === 'GERADA' && !data.disponivel ? 'EXPIRADA' : data.situacao}</dd>
          {data.filtro && (
            <>
              <dt>Período</dt>
              <dd>
                {dataBr(data.filtro.periodo.inicio)} a {dataBr(data.filtro.periodo.fim)}
              </dd>
              <dt>Tipos e natureza</dt>
              <dd>
                {data.filtro.tipos.length ? data.filtro.tipos.join(', ') : 'Todos'} ·{' '}
                {data.filtro.natureza ?? 'Créditos e débitos'}
              </dd>
            </>
          )}
          {data.transacao && (
            <>
              <dt>Operação original</dt>
              <dd>{data.transacao}</dd>
            </>
          )}
        </dl>
        {data.falha && <p role="alert">{data.falha}</p>}
        {!data.disponivel && <p>Arquivo indisponível. Se necessário, faça uma nova solicitação.</p>}
        <button disabled={!data.disponivel || baixar.isPending} onClick={() => baixar.mutate()}>
          Baixar arquivo
        </button>
        {baixar.isError && <p role="alert">{mensagemErro(baixar.error)}</p>}
      </section>
    </main>
  );
}
