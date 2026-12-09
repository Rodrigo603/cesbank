import { useState } from 'react';
import { useMutation, useQuery, useSuspenseQuery } from '@tanstack/react-query';
import { consultaInclusao as consultaContas } from '../../operacoesbancarias/transferencia/transferencia.api';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaInclusao,
  documentoApi,
  atualizarDocumentos,
  baixarArquivo,
  pedidoAplicado,
  baseDocumento,
  dataBr,
  horarioBr,
  reais,
  rotuloTipoLancamento,
} from './documento.api';
import type { Formato, Previa, Solicitacao } from './documento.api';
import { FormularioExtrato } from './FormularioExtrato';
import { FormularioSegundaVia } from './FormularioSegundaVia';
import estilos from './documento.module.css';

export const loader = () =>
  Promise.all([
    clienteConsultas.ensureQueryData(consultaInclusao),
    clienteConsultas.ensureQueryData(consultaContas),
  ]);
export function ExtratoBancario() {
  const { data: referencias } = useSuspenseQuery(consultaInclusao);
  const { data: contas } = useQuery(consultaContas);
  const [previa, mostrar] = useState<Previa>();
  const { publicar } = useNotificacoes();
  const erro = (e: unknown) => publicar('erro', mensagemErro(e));
  const consultar = useMutation({
    mutationFn: documentoApi.visualizar,
    onSuccess: mostrar,
    onError: erro,
  });
  const concluir = async (s: Solicitacao) => {
    await atualizarDocumentos();
    if (s.situacao !== 'GERADA') {
      publicar('erro', s.falha ?? 'A emissão não foi concluída. Consulte o histórico.');
      return;
    }
    await baixarArquivo(s.identificador);
    publicar('sucesso', 'Arquivo gerado e salvo no histórico.');
  };
  const exportar = useMutation({
    mutationFn: async (formato: Formato) => {
      if (!previa) return;
      await concluir(await documentoApi.exportar(pedidoAplicado(previa, formato)));
    },
    onError: erro,
  });
  const segunda = useMutation({
    mutationFn: async (p: Parameters<typeof documentoApi.segundaVia>[0]) =>
      concluir(await documentoApi.segundaVia(p)),
    onError: erro,
  });
  const ocupado = consultar.isPending || exportar.isPending || segunda.isPending;
  return (
    <main className={estilos['tela']}>
      <h1>Extrato e comprovantes</h1>
      <Link to={baseDocumento + '/pesquisa'}>Documentos gerados</Link>
      <p>
        Arquivos ficam disponíveis por {referencias.prazoDias} dias. O histórico das solicitações é
        preservado.
      </p>
      <FormularioExtrato
        contas={contas?.contas?.projecoes.filter((c) => c.moeda === 'BRL')}
        referencias={referencias}
        ocupado={ocupado}
        enviar={(p) => consultar.mutate(p)}
      />
      {consultar.isError && <p role="alert">{mensagemErro(consultar.error)}</p>}
      {previa && (
        <section className={estilos['cartao']}>
          <h2>Movimentações</h2>
          <p>
            Agência {previa.conta.agencia} · Conta {previa.conta.numero} · {previa.conta.titular}
          </p>
          <p>
            Filtros aplicados: {dataBr(previa.filtro.periodo.inicio)} a{' '}
            {dataBr(previa.filtro.periodo.fim)} ·{' '}
            {previa.filtro.tipos.length
              ? previa.filtro.tipos.map(rotuloTipoLancamento).join(', ')
              : 'Todos os tipos'}{' '}
            ·{' '}
            {previa.filtro.natureza === 'CREDITO'
              ? 'Crédito'
              : previa.filtro.natureza === 'DEBITO'
                ? 'Débito'
                : 'Créditos e débitos'}
          </p>
          <p>
            {previa.lancamentos.length} lançamento(s). A exportação usa estes filtros aplicados.
          </p>
          <div className={estilos['acoes']}>
            {referencias.formatos.map((f) => (
              <button key={f} disabled={ocupado} onClick={() => exportar.mutate(f)}>
                Exportar {f}
              </button>
            ))}
          </div>
          {previa.lancamentos.length === 0 ? (
            <p>Nenhum lançamento para os filtros informados.</p>
          ) : (
            <div className={estilos['rolagem']}>
              <table>
                <thead>
                  <tr>
                    <th>Data e hora</th>
                    <th>Descrição</th>
                    <th>Situação</th>
                    <th>Valor</th>
                    <th>Comprovante</th>
                  </tr>
                </thead>
                <tbody>
                  {previa.lancamentos.map((l) => (
                    <tr key={l.identificador}>
                      <td>{horarioBr(l.instante)}</td>
                      <td>
                        {l.descricao}
                        <small>
                          {rotuloTipoLancamento(l.tipo)} · {l.identificador}
                        </small>
                        {l.contraparte && (
                          <small>
                            {l.contraparte.nome} · {l.contraparte.documento} · {l.contraparte.conta}
                          </small>
                        )}
                      </td>
                      <td>{l.situacao}</td>
                      <td>
                        {l.natureza === 'DEBITO' ? '− ' : '+ '}
                        {reais(l.valor)}
                      </td>
                      <td>
                        <button
                          disabled={ocupado}
                          onClick={() =>
                            segunda.mutate({
                              conta: previa.conta.identificador,
                              transacao: l.identificador,
                              formato: 'PDF',
                            })
                          }
                        >
                          Segunda via PDF
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
      {(exportar.isError || segunda.isError) && (
        <p role="alert">{mensagemErro(exportar.error ?? segunda.error)}</p>
      )}
      <FormularioSegundaVia
        contas={contas?.contas?.projecoes.filter((c) => c.moeda === 'BRL')}
        formatos={referencias.formatos}
        ocupado={ocupado}
        enviar={(p) => segunda.mutate(p)}
      />
    </main>
  );
}
