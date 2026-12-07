import { useRef, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { useNavigate } from 'react-router';
import { mensagemErro, useNotificacoes } from '../../../d5';
import type { Conta } from '../../operacoesbancarias/transferencia/transferencia.api';
import { agendamentoApi, atualizarAgendamentos, baseAgendamento } from './agendamento.api';
import type { Pedido, Referencias } from './agendamento.api';
import { FormularioPagamento } from './FormularioPagamento';
import estilos from './agendamento.module.css';

export function CadastroAgendamento({
  referencias,
  contas,
  abrirDetalhe = false,
}: {
  referencias: Referencias;
  contas?: Conta[];
  abrirDetalhe?: boolean;
}) {
  const requisicao = useRef(crypto.randomUUID());
  const [versao, reiniciar] = useState(0);
  const navegar = useNavigate();
  const { publicar } = useNotificacoes();
  const acao = useMutation({
    mutationFn: agendamentoApi.incluir,
    onSuccess: async (r) => {
      await atualizarAgendamentos();
      requisicao.current = crypto.randomUUID();
      reiniciar((v) => v + 1);
      publicar('sucesso', 'Agendamento criado');
      if (abrirDetalhe) await navegar(baseAgendamento + '/' + r.identificador + '/visualizacao');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <section className={estilos['cadastro']} aria-labelledby="titulo-cadastro-agendamento">
      <h2 id="titulo-cadastro-agendamento">Novo agendamento</h2>
      <FormularioPagamento
        key={versao}
        referencias={referencias}
        contas={contas}
        ocupado={acao.isPending}
        enviar={(d) => acao.mutate({ ...d, requisicao: requisicao.current } as Pedido)}
      />
      {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
    </section>
  );
}
