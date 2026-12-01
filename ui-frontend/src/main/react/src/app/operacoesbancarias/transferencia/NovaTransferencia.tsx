import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import type { DadosFormulario } from './FormularioTransferencia';
import { FormularioTransferencia } from './FormularioTransferencia';
import type { Previa } from './transferencia.api';
import {
  atualizarTransferencias,
  baseTransferencia,
  consultaInclusao,
  formatarValor,
  nomesForma,
  transferenciaApi,
  transferenciaRejeitada,
} from './transferencia.api';
import estilos from './transferencia.module.css';

export const loader = () => clienteConsultas.ensureQueryData(consultaInclusao);

interface Confirmacao {
  dados: DadosFormulario;
  previa: Previa;
  idRequisicao: string;
}

export function NovaTransferencia() {
  const { data } = useSuspenseQuery(consultaInclusao);
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const [confirmacao, setConfirmacao] = useState<Confirmacao | null>(null);

  const previa = useMutation({
    mutationFn: (dados: DadosFormulario) =>
      transferenciaApi
        .previsualizar({ contaOrigem: dados.contaOrigem, destino: dados.destino })
        .then((p) => ({ dados, previa: p, idRequisicao: crypto.randomUUID() })),
    onSuccess: setConfirmacao,
    onError: (e) => publicar('erro', mensagemErro(e)),
  });

  const transferir = useMutation({
    mutationFn: (c: Confirmacao) =>
      transferenciaApi.transferir({
        idRequisicao: c.idRequisicao,
        contaOrigem: c.dados.contaOrigem,
        destino: c.dados.destino,
        valor: { valor: c.dados.valor, moeda: 'BRL' },
        confirmado: true,
      }),
    onSuccess: async (r) => {
      await atualizarTransferencias();
      publicar('sucesso', 'Transferência efetivada');
      await navegar(baseTransferencia + '/' + encodeURIComponent(r.identificador) + '/visualizacao');
    },
    onError: async (e) => {
      publicar('erro', mensagemErro(e));
      const rejeitada = transferenciaRejeitada(e);
      if (rejeitada) {
        await atualizarTransferencias();
        await navegar(
          baseTransferencia + '/' + encodeURIComponent(rejeitada.identificador) + '/visualizacao',
        );
      }
    },
  });

  return (
    <main className={estilos['tela']}>
      <h1>Nova transferência</h1>
      <Link to={baseTransferencia + '/pesquisa'}>Minhas transferências</Link>
      {confirmacao === null ? (
        <FormularioTransferencia
          referencias={data}
          ocupado={previa.isPending}
          avancar={(d) => previa.mutate(d)}
        />
      ) : (
        <section className={estilos['cartao']} aria-labelledby="titulo-confirmacao">
          <h2 id="titulo-confirmacao">Confira os dados do recebedor</h2>
          <dl className={estilos['dados']}>
            <dt>Recebedor</dt>
            <dd>{confirmacao.previa.nomeRecebedor}</dd>
            <dt>Documento</dt>
            <dd>{confirmacao.previa.documentoRecebedor}</dd>
            <dt>Instituição</dt>
            <dd>{confirmacao.previa.instituicao}</dd>
            <dt>Tipo de conta</dt>
            <dd>{confirmacao.previa.tipoConta}</dd>
            <dt>Destino informado por</dt>
            <dd>{nomesForma[confirmacao.previa.forma]}</dd>
            <dt>Valor</dt>
            <dd>{formatarValor(confirmacao.dados.valor)}</dd>
          </dl>
          <div className={estilos['acoes']}>
            <button
              type="button"
              disabled={transferir.isPending}
              onClick={() => transferir.mutate(confirmacao)}
            >
              Confirmar transferência
            </button>
            <button
              type="button"
              className={estilos['secundario']}
              disabled={transferir.isPending}
              onClick={() => setConfirmacao(null)}
            >
              Alterar dados
            </button>
          </div>
          {transferir.isError && <p role="alert">{mensagemErro(transferir.error)}</p>}
        </section>
      )}
    </main>
  );
}
