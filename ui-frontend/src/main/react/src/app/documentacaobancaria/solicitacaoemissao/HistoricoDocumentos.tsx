import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaHistorico,
  atualizarDocumentos,
  baixarArquivo,
  baseDocumento,
  horarioBr,
} from './documento.api';
import estilos from './documento.module.css';

export const loader = () => clienteConsultas.ensureQueryData(consultaHistorico());

export function HistoricoDocumentos() {
  const [pagina, irPara] = useState(0);
  const { data } = useSuspenseQuery(consultaHistorico(pagina));
  const { publicar } = useNotificacoes();
  const baixar = useMutation({
    mutationFn: baixarArquivo,
    onError: async (e) => {
      publicar('erro', mensagemErro(e));
      await atualizarDocumentos();
    },
  });
  return (
    <main className={estilos['tela']}>
      <h1>Documentos gerados</h1>
      <Link to={baseDocumento + '/inclusao'}>Extrato e segunda via</Link>
      <p>{data.resultado.total} solicitação(ões). Arquivos expirados exigem nova emissão.</p>
      <section className={estilos['cartao']}>
        {data.resultado.projecoes.length === 0 ? (
          <p>Nenhuma solicitação nesta página.</p>
        ) : (
          <ul className={estilos['lista']}>
            {data.resultado.projecoes.map((s) => (
              <li key={s.identificador}>
                <div>
                  <strong>
                    {s.tipo === 'EXTRATO' ? 'Extrato' : 'Segunda via'} · {s.formato}
                  </strong>
                  <small>Protocolo: {s.protocolo}</small>
                  <small>
                    Conta: {s.conta} · Emissão: {horarioBr(s.solicitadoEm)}
                  </small>
                  <small>Disponível até: {horarioBr(s.expiraEm)}</small>
                  <span>{s.situacao === 'GERADA' && !s.disponivel ? 'EXPIRADA' : s.situacao}</span>
                  {s.falha && <p>{s.falha}</p>}
                </div>
                <div className={estilos['acoes']}>
                  <Link to={baseDocumento + '/' + s.identificador + '/visualizacao'}>Detalhes</Link>
                  <button
                    disabled={!s.disponivel || baixar.isPending}
                    onClick={() => baixar.mutate(s.identificador)}
                  >
                    Baixar arquivo
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
        <nav className={estilos['acoes']} aria-label="Paginação">
          <button disabled={pagina === 0} onClick={() => irPara(pagina - 1)}>
            Anterior
          </button>
          <span>Página {pagina + 1}</span>
          <button
            disabled={(pagina + 1) * 20 >= data.resultado.total}
            onClick={() => irPara(pagina + 1)}
          >
            Próxima
          </button>
        </nav>
      </section>
      {baixar.isError && <p role="alert">{mensagemErro(baixar.error)}</p>}
    </main>
  );
}
